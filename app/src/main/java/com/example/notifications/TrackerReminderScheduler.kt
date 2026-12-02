package com.example.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.endolog.core.domain.model.TrackerItem
import com.endolog.core.domain.repository.AppPreferencesRepository
import com.endolog.core.domain.repository.TrackerRepository
import com.example.MainActivity
import com.example.R
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dagger.hilt.internal.GeneratedComponentManager
import java.time.Clock
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

object TrackerReminderConstants {
  const val CHANNEL_ID = "endolog_tracker_reminders"
  const val CHANNEL_NAME = "Daily Tracker Reminders"
  const val ACTION_TRACKER_REMINDER = "com.example.ACTION_TRACKER_REMINDER"
  const val EXTRA_TRACKER_ID = "extra_tracker_id"
  const val EXTRA_DAY_OF_WEEK = "extra_day_of_week"
  const val EXTRA_SHOW_DETAILS = "extra_show_details"
  const val EXTRA_TRACKER_TITLE = "extra_tracker_title"
  const val EXTRA_TRACKER_TIME_LABEL = "extra_tracker_time_label"
  const val EXTRA_NOTIFICATION_SLOT = "extra_notification_slot"
  const val EXTRA_NAV_DESTINATION = "extra_nav_destination"
  const val NAV_DESTINATION_CHECKIN_TODAY = "checkin_today"
  const val NEUTRAL_TITLE = "EndoLog"
  const val NEUTRAL_BODY = "Scheduled reminder — tap to open today's Check-In"
  val TIME_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("h:mm a")
}

data class TrackerScheduleOutcome(
  val scheduledCount: Int,
  val usedExactAlarms: Boolean,
  val missingNotificationPermission: Boolean,
  val missingExactAlarmPermission: Boolean,
)

interface TrackerReminderScheduler {
  fun syncTracker(
    tracker: TrackerItem,
    showDetailsGlobally: Boolean,
  ): TrackerScheduleOutcome

  fun cancelTracker(trackerId: String)

  suspend fun rescheduleAllActiveTrackers()

  fun hasNotificationPermission(): Boolean

  fun canScheduleExactAlarms(): Boolean
}

@Singleton
class AndroidTrackerReminderScheduler @Inject constructor(
  @ApplicationContext private val context: Context,
  private val trackerRepository: TrackerRepository,
  private val preferencesRepository: AppPreferencesRepository,
  private val clock: Clock,
) : TrackerReminderScheduler {

  override fun syncTracker(
    tracker: TrackerItem,
    showDetailsGlobally: Boolean,
  ): TrackerScheduleOutcome {
    // Always clear previous slots for this tracker so removed days or disabled reminders don't fire.
    cancelTracker(tracker.id)

    if (!tracker.isActive || !tracker.reminderEnabled || tracker.daysOfWeek.isEmpty()) {
      return TrackerScheduleOutcome(
        scheduledCount = 0,
        usedExactAlarms = canScheduleExactAlarms(),
        missingNotificationPermission = false,
        missingExactAlarmPermission = false,
      )
    }

    val hasNotifPerm = hasNotificationPermission()
    if (!hasNotifPerm) {
      return TrackerScheduleOutcome(
        scheduledCount = 0,
        usedExactAlarms = canScheduleExactAlarms(),
        missingNotificationPermission = true,
        missingExactAlarmPermission = !canScheduleExactAlarms(),
      )
    }

    ensureNotificationChannel(context)
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
      ?: return TrackerScheduleOutcome(
        scheduledCount = 0,
        usedExactAlarms = false,
        missingNotificationPermission = false,
        missingExactAlarmPermission = true,
      )

    val now = ZonedDateTime.now(clock)
    val showDetails = tracker.showDetailsInNotification && showDetailsGlobally
    val canExact = canScheduleExactAlarms()
    var scheduled = 0
    var usedExact = canExact

    tracker.daysOfWeek.forEach { day ->
      val triggerAtMillis = computeNextTriggerMillis(tracker.scheduledTime, day, now)
      val pendingIntent =
        buildPendingIntent(
          context = context,
          trackerId = tracker.id,
          dayOfWeek = day,
          title = tracker.title,
          timeLabel = tracker.scheduledTime.format(TrackerReminderConstants.TIME_FORMATTER),
          showDetails = showDetails,
        )
      val ok =
        scheduleAlarmWithFallback(
          alarmManager = alarmManager,
          triggerAtMillis = triggerAtMillis,
          pendingIntent = pendingIntent,
          preferExact = canExact,
        )
      if (ok.scheduled) {
        scheduled++
        usedExact = usedExact && ok.usedExact
      }
    }

    return TrackerScheduleOutcome(
      scheduledCount = scheduled,
      usedExactAlarms = usedExact,
      missingNotificationPermission = false,
      missingExactAlarmPermission = !canExact,
    )
  }

  override fun cancelTracker(trackerId: String) {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    DayOfWeek.entries.forEach { day ->
      val existing =
        buildExistingPendingIntent(
          context = context,
          trackerId = trackerId,
          dayOfWeek = day,
        )
      if (existing != null) {
        alarmManager.cancel(existing)
        existing.cancel()
      }
    }
  }

  override suspend fun rescheduleAllActiveTrackers() {
    val trackers = trackerRepository.getActiveTrackers()
    val showDetailsGlobally = preferencesRepository.preferences.first().showTrackerNotificationDetails
    trackers.forEach { tracker ->
      syncTracker(tracker, showDetailsGlobally)
    }
  }

  override fun hasNotificationPermission(): Boolean =
    Companion.hasNotificationPermission(context)

  override fun canScheduleExactAlarms(): Boolean =
    Companion.canScheduleExactAlarms(context)

  private data class AlarmAttempt(
    val scheduled: Boolean,
    val usedExact: Boolean,
  )

  private fun scheduleAlarmWithFallback(
    alarmManager: AlarmManager,
    triggerAtMillis: Long,
    pendingIntent: PendingIntent,
    preferExact: Boolean,
  ): AlarmAttempt {
    if (preferExact) {
      try {
        alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
        return AlarmAttempt(scheduled = true, usedExact = true)
      } catch (_: SecurityException) {
        // Fall through to inexact/windowed fallback.
      } catch (_: Exception) {
        // Fall through to inexact/windowed fallback.
      }
    }

    return try {
      alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
      AlarmAttempt(scheduled = true, usedExact = false)
    } catch (_: SecurityException) {
      try {
        alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
        AlarmAttempt(scheduled = true, usedExact = false)
      } catch (_: Exception) {
        AlarmAttempt(scheduled = false, usedExact = false)
      }
    } catch (_: Exception) {
      AlarmAttempt(scheduled = false, usedExact = false)
    }
  }

  companion object {
    fun requestCodeFor(
      trackerId: String,
      dayOfWeek: DayOfWeek,
    ): Int {
      val base = (trackerId.hashCode() and 0x07FFFFFF) * 10
      return base + dayOfWeek.value
    }

    fun computeNextTriggerMillis(
      scheduledTime: LocalTime,
      dayOfWeek: DayOfWeek,
      now: ZonedDateTime,
    ): Long {
      val candidate =
        if (now.dayOfWeek == dayOfWeek && now.toLocalTime().isBefore(scheduledTime)) {
          now.with(scheduledTime)
        } else {
          now.with(TemporalAdjusters.next(dayOfWeek)).with(scheduledTime)
        }
      return candidate.toInstant().toEpochMilli()
    }

    fun hasNotificationPermission(context: Context): Boolean =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
          PackageManager.PERMISSION_GRANTED
      } else {
        true
      }

    fun canScheduleExactAlarms(context: Context): Boolean {
      if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
      val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return false
      return alarmManager.canScheduleExactAlarms()
    }

    fun ensureNotificationChannel(context: Context) {
      val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
      val existing = manager.getNotificationChannel(TrackerReminderConstants.CHANNEL_ID)
      if (existing == null) {
        val channel =
          NotificationChannel(
            TrackerReminderConstants.CHANNEL_ID,
            TrackerReminderConstants.CHANNEL_NAME,
            NotificationManager.IMPORTANCE_HIGH,
          ).apply {
            lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
            setShowBadge(true)
          }
        manager.createNotificationChannel(channel)
      }
    }

    private fun buildAlarmIntent(
      context: Context,
      trackerId: String,
      dayOfWeek: DayOfWeek,
    ): Intent =
      Intent(context, TrackerReminderReceiver::class.java).apply {
        action = TrackerReminderConstants.ACTION_TRACKER_REMINDER
        data = Uri.parse("endolog://tracker/$trackerId/${dayOfWeek.value}")
      }

    fun buildPendingIntent(
      context: Context,
      trackerId: String,
      dayOfWeek: DayOfWeek,
      title: String,
      timeLabel: String,
      showDetails: Boolean,
    ): PendingIntent {
      val requestCode = requestCodeFor(trackerId, dayOfWeek)
      val intent =
        buildAlarmIntent(context, trackerId, dayOfWeek).apply {
          putExtra(TrackerReminderConstants.EXTRA_TRACKER_ID, trackerId)
          putExtra(TrackerReminderConstants.EXTRA_DAY_OF_WEEK, dayOfWeek.value)
          putExtra(TrackerReminderConstants.EXTRA_SHOW_DETAILS, showDetails)
          putExtra(TrackerReminderConstants.EXTRA_NOTIFICATION_SLOT, requestCode)
          if (showDetails) {
            putExtra(TrackerReminderConstants.EXTRA_TRACKER_TITLE, title)
            putExtra(TrackerReminderConstants.EXTRA_TRACKER_TIME_LABEL, timeLabel)
          }
        }
      return PendingIntent.getBroadcast(
        context,
        requestCode,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )
    }

    private fun buildExistingPendingIntent(
      context: Context,
      trackerId: String,
      dayOfWeek: DayOfWeek,
    ): PendingIntent? {
      val requestCode = requestCodeFor(trackerId, dayOfWeek)
      return PendingIntent.getBroadcast(
        context,
        requestCode,
        buildAlarmIntent(context, trackerId, dayOfWeek),
        PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
      )
    }
  }
}

@EntryPoint
@InstallIn(SingletonComponent::class)
interface TrackerSchedulerEntryPoint {
  fun trackerReminderScheduler(): TrackerReminderScheduler
}

class TrackerReminderReceiver : BroadcastReceiver() {

  override fun onReceive(
    context: Context,
    intent: Intent?,
  ) {
    if (
      Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
      ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
      PackageManager.PERMISSION_GRANTED
    ) {
      return
    }
    AndroidTrackerReminderScheduler.ensureNotificationChannel(context)

    val showDetails = intent?.getBooleanExtra(TrackerReminderConstants.EXTRA_SHOW_DETAILS, true) ?: true
    val trackerTitle = intent?.getStringExtra(TrackerReminderConstants.EXTRA_TRACKER_TITLE)
    val timeLabel = intent?.getStringExtra(TrackerReminderConstants.EXTRA_TRACKER_TIME_LABEL)
    val slot = intent?.getIntExtra(TrackerReminderConstants.EXTRA_NOTIFICATION_SLOT, 2001) ?: 2001

    val title =
      if (showDetails && !trackerTitle.isNullOrBlank()) {
        trackerTitle
      } else {
        TrackerReminderConstants.NEUTRAL_TITLE
      }
    val body =
      if (showDetails && !trackerTitle.isNullOrBlank()) {
        val whenText = if (!timeLabel.isNullOrBlank()) " ($timeLabel)" else ""
        "Scheduled tracker$whenText — tap to log in Check-In"
      } else {
        TrackerReminderConstants.NEUTRAL_BODY
      }

    val launchIntent =
      Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        putExtra(
          TrackerReminderConstants.EXTRA_NAV_DESTINATION,
          TrackerReminderConstants.NAV_DESTINATION_CHECKIN_TODAY,
        )
      }
    val contentIntent =
      PendingIntent.getActivity(
        context,
        slot,
        launchIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val visibility =
      if (showDetails) {
        NotificationCompat.VISIBILITY_PUBLIC
      } else {
        NotificationCompat.VISIBILITY_PRIVATE
      }

    val notification =
      NotificationCompat.Builder(context, TrackerReminderConstants.CHANNEL_ID)
        .setSmallIcon(R.mipmap.ic_launcher)
        .setContentTitle(title)
        .setContentText(body)
        .setVisibility(visibility)
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setAutoCancel(true)
        .setContentIntent(contentIntent)
        .build()

    try {
      NotificationManagerCompat.from(context).notify(slot, notification)
    } catch (_: SecurityException) {
      // Gracefully ignore if notification permission was revoked before alarm fired.
    }

    // Reschedule the next weekly occurrence if Hilt component is available.
    val appCtx = context.applicationContext
    if (appCtx is GeneratedComponentManager<*>) {
      val pendingResult: PendingResult? = goAsync()
      CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
        try {
          val entryPoint = EntryPointAccessors.fromApplication(appCtx, TrackerSchedulerEntryPoint::class.java)
          entryPoint.trackerReminderScheduler().rescheduleAllActiveTrackers()
        } catch (t: Throwable) {
          if (t is kotlinx.coroutines.CancellationException) throw t
        } finally {
          pendingResult?.finish()
        }
      }
    }
  }
}

class TrackerRescheduleReceiver : BroadcastReceiver() {

  override fun onReceive(
    context: Context,
    intent: Intent?,
  ) {
    val action = intent?.action ?: return
    if (
      action != Intent.ACTION_BOOT_COMPLETED &&
      action != Intent.ACTION_MY_PACKAGE_REPLACED &&
      action != Intent.ACTION_TIME_CHANGED &&
      action != Intent.ACTION_TIMEZONE_CHANGED
    ) {
      return
    }
    val appCtx = context.applicationContext
    if (appCtx is GeneratedComponentManager<*>) {
      val pendingResult: PendingResult? = goAsync()
      CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
        try {
          val entryPoint = EntryPointAccessors.fromApplication(appCtx, TrackerSchedulerEntryPoint::class.java)
          entryPoint.trackerReminderScheduler().rescheduleAllActiveTrackers()
        } catch (t: Throwable) {
          if (t is kotlinx.coroutines.CancellationException) throw t
        } finally {
          pendingResult?.finish()
        }
      }
    }
  }
}
