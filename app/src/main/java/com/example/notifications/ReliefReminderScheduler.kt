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
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Clock
import javax.inject.Inject
import javax.inject.Singleton

object ReliefReminderConstants {
  const val CHANNEL_ID = "endolog_relief_reminders"
  const val CHANNEL_NAME = "Dose Check-In Reminders"
  const val NOTIFICATION_TITLE = "EndoLog"
  const val NOTIFICATION_BODY = "EndoLog: how are you feeling after your dose?"
  const val DEFAULT_DELAY_MINUTES = 90L
  const val MIN_DELAY_MINUTES = 60L
  const val MAX_DELAY_MINUTES = 120L
  const val ACTION_RELIEF_REMINDER = "com.example.ACTION_RELIEF_REMINDER"
  const val EXTRA_REMINDER_SLOT = "extra_reminder_slot"
}

interface ReliefReminderScheduler {
  fun scheduleReminder(
    doseId: String,
    delayMinutes: Long = ReliefReminderConstants.DEFAULT_DELAY_MINUTES,
  ): Boolean

  fun cancelReminder(doseId: String)
}

@Singleton
class AndroidReliefReminderScheduler @Inject constructor(
  @ApplicationContext private val context: Context,
  private val clock: Clock,
) : ReliefReminderScheduler {

  override fun scheduleReminder(
    doseId: String,
    delayMinutes: Long,
  ): Boolean {
    if (!hasNotificationPermission(context)) {
      return false
    }
    ensureNotificationChannel(context)
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return false
    val clampedDelay =
      delayMinutes.coerceIn(
        ReliefReminderConstants.MIN_DELAY_MINUTES,
        ReliefReminderConstants.MAX_DELAY_MINUTES,
      )
    val triggerAtMillis = clock.millis() + clampedDelay * 60_000L
    val pendingIntent = buildReceiverPendingIntent(context, doseId)

    return try {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
      } else {
        alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
      }
      true
    } catch (_: SecurityException) {
      try {
        alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
        true
      } catch (_: Exception) {
        false
      }
    } catch (_: Exception) {
      false
    }
  }

  override fun cancelReminder(doseId: String) {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    val pendingIntent = buildReceiverPendingIntent(context, doseId)
    alarmManager.cancel(pendingIntent)
    pendingIntent.cancel()
  }

  companion object {
    fun hasNotificationPermission(context: Context): Boolean =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
          PackageManager.PERMISSION_GRANTED
      } else {
        true
      }

    fun ensureNotificationChannel(context: Context) {
      val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
      val existing = manager.getNotificationChannel(ReliefReminderConstants.CHANNEL_ID)
      if (existing == null) {
        val channel =
          NotificationChannel(
            ReliefReminderConstants.CHANNEL_ID,
            ReliefReminderConstants.CHANNEL_NAME,
            NotificationManager.IMPORTANCE_DEFAULT,
          ).apply {
            lockscreenVisibility = NotificationCompat.VISIBILITY_PRIVATE
            setShowBadge(false)
          }
        manager.createNotificationChannel(channel)
      }
    }

    fun buildReceiverPendingIntent(
      context: Context,
      doseId: String,
    ): PendingIntent {
      val requestCode = doseId.hashCode()
      // Neutral intent only: never attach drug name, dose text, or pain score to PendingIntent extras.
      val intent =
        Intent(context, ReliefReminderReceiver::class.java).apply {
          action = ReliefReminderConstants.ACTION_RELIEF_REMINDER
          putExtra(ReliefReminderConstants.EXTRA_REMINDER_SLOT, requestCode)
        }
      return PendingIntent.getBroadcast(
        context,
        requestCode,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )
    }
  }
}

class ReliefReminderReceiver : BroadcastReceiver() {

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
    AndroidReliefReminderScheduler.ensureNotificationChannel(context)

    val launchIntent =
      Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
      }
    val slot = intent?.getIntExtra(ReliefReminderConstants.EXTRA_REMINDER_SLOT, 1001) ?: 1001
    val contentIntent =
      PendingIntent.getActivity(
        context,
        slot,
        launchIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    // Privacy invariant (Security Guide §5 & M4 T17): neutral lock-screen copy with zero drug or pain text.
    val notification =
      NotificationCompat.Builder(context, ReliefReminderConstants.CHANNEL_ID)
        .setSmallIcon(R.mipmap.ic_launcher)
        .setContentTitle(ReliefReminderConstants.NOTIFICATION_TITLE)
        .setContentText(ReliefReminderConstants.NOTIFICATION_BODY)
        .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
        .setPriority(NotificationCompat.PRIORITY_DEFAULT)
        .setAutoCancel(true)
        .setContentIntent(contentIntent)
        .build()

    try {
      NotificationManagerCompat.from(context).notify(slot, notification)
    } catch (_: SecurityException) {
      // Gracefully ignore if notification permission was revoked before alarm fired.
    }
  }
}
