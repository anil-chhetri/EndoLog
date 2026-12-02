package com.example

import android.Manifest
import android.app.AlarmManager
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.endolog.core.domain.model.AppPreferences
import com.endolog.core.domain.model.TrackerItem
import com.endolog.core.domain.model.TrackerLog
import com.endolog.core.domain.model.TrackerStatus
import com.endolog.core.domain.repository.AppPreferencesRepository
import com.endolog.core.domain.repository.TrackerRepository
import com.endolog.core.domain.usecase.DeleteTrackerUseCase
import com.endolog.core.domain.usecase.ObserveAllTrackersUseCase
import com.endolog.core.domain.usecase.ObserveAppPreferencesUseCase
import com.endolog.core.domain.usecase.ObserveTrackersForDateUseCase
import com.endolog.core.domain.usecase.SaveTrackerUseCase
import com.endolog.core.domain.usecase.SetShowTrackerNotificationDetailsUseCase
import com.endolog.core.domain.usecase.SetTrackerStatusForDateUseCase
import com.endolog.core.domain.usecase.ToggleTrackerActiveUseCase
import com.example.notifications.AndroidTrackerReminderScheduler
import com.example.notifications.TrackerReminderConstants
import com.example.notifications.TrackerReminderReceiver
import com.example.notifications.TrackerReminderScheduler
import com.example.notifications.TrackerRescheduleReceiver
import com.example.notifications.TrackerScheduleOutcome
import com.example.ui.HomeTrackerViewModel
import java.time.Clock
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneOffset
import java.time.ZonedDateTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowAlarmManager

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class HomeTrackerAndSchedulerTest {

  private val testDispatcher = StandardTestDispatcher()
  private val fixedClock = Clock.fixed(Instant.parse("2026-11-30T10:00:00Z"), ZoneOffset.UTC)
  private val now = LocalDateTime.now(fixedClock)

  @Before
  fun setUp() {
    Dispatchers.setMain(testDispatcher)
  }

  @After
  fun tearDown() {
    Dispatchers.resetMain()
  }

  @Test
  fun scheduler_usesUniqueRequestCodesPerTrackerAndDay_andFallsBackWhenExactDenied() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
    val alarmManager = app.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    val shadowAlarm = shadowOf(alarmManager)

    val trackerRepo = InMemoryTrackerRepo()
    val prefsRepo = InMemoryPrefsRepo()
    val scheduler = AndroidTrackerReminderScheduler(app, trackerRepo, prefsRepo, fixedClock)

    // Unique request codes across trackers and days of week
    val codeA1 = AndroidTrackerReminderScheduler.requestCodeFor("tracker-a", DayOfWeek.MONDAY)
    val codeA2 = AndroidTrackerReminderScheduler.requestCodeFor("tracker-a", DayOfWeek.TUESDAY)
    val codeB1 = AndroidTrackerReminderScheduler.requestCodeFor("tracker-b", DayOfWeek.MONDAY)
    assertNotEquals(codeA1, codeA2)
    assertNotEquals(codeA1, codeB1)

    // Trigger time calculation: today before 8 PM -> today at 8 PM; past 8 PM -> next week
    val morningNow = ZonedDateTime.of(2026, 11, 30, 10, 0, 0, 0, ZoneOffset.UTC) // Monday
    val eveningNow = ZonedDateTime.of(2026, 11, 30, 21, 0, 0, 0, ZoneOffset.UTC) // Monday after 8 PM
    val sameDayTrigger = AndroidTrackerReminderScheduler.computeNextTriggerMillis(
      LocalTime.of(20, 0),
      DayOfWeek.MONDAY,
      morningNow,
    )
    val nextWeekTrigger = AndroidTrackerReminderScheduler.computeNextTriggerMillis(
      LocalTime.of(20, 0),
      DayOfWeek.MONDAY,
      eveningNow,
    )
    assertEquals(ZonedDateTime.of(2026, 11, 30, 20, 0, 0, 0, ZoneOffset.UTC).toInstant().toEpochMilli(), sameDayTrigger)
    assertEquals(ZonedDateTime.of(2026, 12, 7, 20, 0, 0, 0, ZoneOffset.UTC).toInstant().toEpochMilli(), nextWeekTrigger)

    // Grant exact alarms -> schedules two distinct trackers across days without overwriting
    ShadowAlarmManager.setCanScheduleExactAlarms(true)
    val trackerA =
      TrackerItem(
        id = "tracker-a",
        title = "Vitamin B",
        scheduledTime = LocalTime.of(20, 0),
        daysOfWeek = setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY),
        createdAt = now,
        updatedAt = now,
      )
    val trackerB =
      TrackerItem(
        id = "tracker-b",
        title = "Magnesium",
        scheduledTime = LocalTime.of(8, 30),
        daysOfWeek = setOf(DayOfWeek.MONDAY),
        createdAt = now,
        updatedAt = now,
      )

    val outcomeA = scheduler.syncTracker(trackerA, showDetailsGlobally = true)
    val outcomeB = scheduler.syncTracker(trackerB, showDetailsGlobally = true)
    assertEquals(2, outcomeA.scheduledCount)
    assertTrue(outcomeA.usedExactAlarms)
    assertEquals(1, outcomeB.scheduledCount)
    assertEquals(3, shadowAlarm.scheduledAlarms.size)

    // Cancelling trackerA leaves trackerB's alarm intact
    scheduler.cancelTracker("tracker-a")
    assertEquals(1, shadowAlarm.scheduledAlarms.size)

    // Deny exact alarms -> falls back gracefully to inexact scheduling without failing
    ShadowAlarmManager.setCanScheduleExactAlarms(false)
    val fallbackOutcome = scheduler.syncTracker(trackerA, showDetailsGlobally = true)
    assertEquals(2, fallbackOutcome.scheduledCount)
    assertFalse(fallbackOutcome.usedExactAlarms)
    assertTrue(fallbackOutcome.missingExactAlarmPermission)
    assertEquals(3, shadowAlarm.scheduledAlarms.size)
  }

  @Test
  fun receiver_respectsPrivacySetting_andAddsCheckInTodayLaunchExtra() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
    val notifManager = app.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    val receiver = TrackerReminderReceiver()

    // 1. Default full details enabled -> shows tracker title and time
    receiver.onReceive(
      app,
      Intent(TrackerReminderConstants.ACTION_TRACKER_REMINDER).apply {
        putExtra(TrackerReminderConstants.EXTRA_TRACKER_ID, "vit-b")
        putExtra(TrackerReminderConstants.EXTRA_SHOW_DETAILS, true)
        putExtra(TrackerReminderConstants.EXTRA_TRACKER_TITLE, "Vitamin B")
        putExtra(TrackerReminderConstants.EXTRA_TRACKER_TIME_LABEL, "8:00 PM")
        putExtra(TrackerReminderConstants.EXTRA_NOTIFICATION_SLOT, 501)
      },
    )

    val notifications = shadowOf(notifManager).allNotifications
    assertTrue(notifications.isNotEmpty())
    val detailed = notifications.last()
    assertEquals("Vitamin B", detailed.extras.getCharSequence(Notification.EXTRA_TITLE)?.toString())
    assertTrue(detailed.extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty().contains("8:00 PM"))
    val detailedLaunchIntent = shadowOf(detailed.contentIntent).savedIntent
    assertEquals(
      TrackerReminderConstants.NAV_DESTINATION_CHECKIN_TODAY,
      detailedLaunchIntent.getStringExtra(TrackerReminderConstants.EXTRA_NAV_DESTINATION),
    )

    // 2. Private/neutral mode -> conceals tracker name & time
    receiver.onReceive(
      app,
      Intent(TrackerReminderConstants.ACTION_TRACKER_REMINDER).apply {
        putExtra(TrackerReminderConstants.EXTRA_TRACKER_ID, "vit-b")
        putExtra(TrackerReminderConstants.EXTRA_SHOW_DETAILS, false)
        putExtra(TrackerReminderConstants.EXTRA_NOTIFICATION_SLOT, 502)
      },
    )
    val neutral = shadowOf(notifManager).allNotifications.last()
    assertEquals(TrackerReminderConstants.NEUTRAL_TITLE, neutral.extras.getCharSequence(Notification.EXTRA_TITLE)?.toString())
    assertEquals(TrackerReminderConstants.NEUTRAL_BODY, neutral.extras.getCharSequence(Notification.EXTRA_TEXT)?.toString())
    assertFalse(neutral.extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty().contains("Vitamin B"))

    // 3. Boot / package / time receivers handle standard system broadcasts safely
    val rescheduleReceiver = TrackerRescheduleReceiver()
    rescheduleReceiver.onReceive(app, Intent(Intent.ACTION_BOOT_COMPLETED))
    rescheduleReceiver.onReceive(app, Intent(Intent.ACTION_MY_PACKAGE_REPLACED))
    rescheduleReceiver.onReceive(app, Intent(Intent.ACTION_TIME_CHANGED))
    rescheduleReceiver.onReceive(app, Intent(Intent.ACTION_TIMEZONE_CHANGED))
  }

  @Test
  fun homeTrackerViewModel_validatesSchedulesSyncsLogsAndTogglesPrivacy() = runTest {
    val trackerRepo = InMemoryTrackerRepo()
    val prefsRepo = InMemoryPrefsRepo()
    val fakeScheduler = RecordingTrackerScheduler()

    val vm =
      HomeTrackerViewModel(
        observeTrackersForDateUseCase = ObserveTrackersForDateUseCase(trackerRepo, fixedClock),
        observeAllTrackersUseCase = ObserveAllTrackersUseCase(trackerRepo),
        observeAppPreferencesUseCase = ObserveAppPreferencesUseCase(prefsRepo),
        saveTrackerUseCase = SaveTrackerUseCase(trackerRepo, fixedClock),
        setTrackerStatusForDateUseCase = SetTrackerStatusForDateUseCase(trackerRepo, fixedClock),
        toggleTrackerActiveUseCase = ToggleTrackerActiveUseCase(trackerRepo, fixedClock),
        deleteTrackerUseCase = DeleteTrackerUseCase(trackerRepo),
        setShowTrackerNotificationDetailsUseCase = SetShowTrackerNotificationDetailsUseCase(prefsRepo),
        trackerReminderScheduler = fakeScheduler,
        clock = fixedClock,
      )

    val job = launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect() }
    advanceUntilIdle()

    // Rejects blank title
    vm.saveTracker(
      title = "   ",
      scheduledTime = LocalTime.of(20, 0),
      daysOfWeek = DayOfWeek.entries.toSet(),
      reminderEnabled = true,
      showDetailsInNotification = true,
    )
    advanceUntilIdle()
    assertNotNull(vm.uiState.value.editorValidationError)
    assertTrue(vm.uiState.value.todayTrackers.isEmpty())

    // Saves valid Vitamin B tracker -> appears on Home as NOT_TAKEN by default
    var savedCalled = false
    vm.saveTracker(
      title = "Vitamin B",
      scheduledTime = LocalTime.of(20, 0),
      daysOfWeek = DayOfWeek.entries.toSet(),
      reminderEnabled = true,
      showDetailsInNotification = true,
      onSaved = { savedCalled = true },
    )
    advanceUntilIdle()
    assertTrue(savedCalled)
    assertNull(vm.uiState.value.editorValidationError)
    assertEquals(1, fakeScheduler.syncedIds.size)
    val initialEntry = vm.uiState.value.todayTrackers.single()
    assertEquals("Vitamin B", initialEntry.tracker.title)
    assertEquals(TrackerStatus.NOT_TAKEN, initialEntry.status)

    // Tap row -> TAKEN; dropdown -> BLANK -> NOT_TAKEN
    vm.markTrackerTaken(initialEntry.tracker.id)
    advanceUntilIdle()
    assertEquals(TrackerStatus.TAKEN, vm.uiState.value.todayTrackers.single().status)

    vm.setTrackerStatus(initialEntry.tracker.id, TrackerStatus.BLANK)
    advanceUntilIdle()
    assertEquals(TrackerStatus.BLANK, vm.uiState.value.todayTrackers.single().status)

    // Privacy setting defaults to true; toggling to false reschedules all active trackers
    assertTrue(vm.uiState.value.showTrackerNotificationDetails)
    vm.setShowTrackerNotificationDetails(false)
    advanceUntilIdle()
    assertFalse(vm.uiState.value.showTrackerNotificationDetails)
    assertEquals(1, fakeScheduler.rescheduleAllCount)

    // Pausing & deleting cancels tracker alarms; unlogged trackers hide from today while logged ones preserve history
    vm.saveTracker(
      title = "Magnesium",
      scheduledTime = LocalTime.of(9, 0),
      daysOfWeek = DayOfWeek.entries.toSet(),
      reminderEnabled = true,
      showDetailsInNotification = true,
    )
    advanceUntilIdle()
    val magnesium = vm.uiState.value.allTrackers.first { it.title == "Magnesium" }
    vm.toggleTrackerActive(magnesium.id, isActive = false)
    advanceUntilIdle()
    assertTrue(vm.uiState.value.todayTrackers.none { it.tracker.id == magnesium.id })
    assertTrue(magnesium.id in fakeScheduler.cancelledIds)

    vm.toggleTrackerActive(initialEntry.tracker.id, isActive = false)
    advanceUntilIdle()
    assertTrue(vm.uiState.value.todayTrackers.any { it.tracker.id == initialEntry.tracker.id })
    assertTrue(initialEntry.tracker.id in fakeScheduler.cancelledIds)

    vm.deleteTracker(magnesium.id)
    vm.deleteTracker(initialEntry.tracker.id)
    advanceUntilIdle()
    assertTrue(vm.uiState.value.allTrackers.isEmpty())

    job.cancel()
  }

  private class InMemoryPrefsRepo : AppPreferencesRepository {
    private val state = MutableStateFlow(AppPreferences())
    override val preferences: Flow<AppPreferences> = state
    override suspend fun setFlareModeEnabled(enabled: Boolean) = Unit
    override suspend fun setOnboardingCompleted(completed: Boolean) = Unit
    override suspend fun setBiometricLockEnabled(enabled: Boolean) = Unit
    override suspend fun recordBackgroundTimestamp(timestampMillis: Long?) = Unit
    override suspend fun setLastBackupDateIso(dateIso: String?) = Unit
    override suspend fun setShowTrackerNotificationDetails(showDetails: Boolean) {
      state.value = state.value.copy(showTrackerNotificationDetails = showDetails)
    }
  }

  private class InMemoryTrackerRepo : TrackerRepository {
    private val trackers = MutableStateFlow<List<TrackerItem>>(emptyList())
    private val logs = MutableStateFlow<List<TrackerLog>>(emptyList())

    override fun observeAllTrackers(): Flow<List<TrackerItem>> = trackers
    override fun observeActiveTrackers(): Flow<List<TrackerItem>> =
      trackers.map { list -> list.filter { it.isActive } }
    override suspend fun getActiveTrackers(): List<TrackerItem> = trackers.value.filter { it.isActive }
    override suspend fun getTrackerById(id: String): TrackerItem? = trackers.value.firstOrNull { it.id == id }
    override suspend fun upsertTracker(tracker: TrackerItem) {
      trackers.value = trackers.value.filterNot { it.id == tracker.id } + tracker
    }

    override suspend fun setTrackerActive(trackerId: String, isActive: Boolean, updatedAt: LocalDateTime) {
      trackers.value =
        trackers.value.map {
          if (it.id == trackerId) it.copy(isActive = isActive, updatedAt = updatedAt) else it
        }
    }

    override suspend fun deleteTracker(trackerId: String) {
      trackers.value = trackers.value.filterNot { it.id == trackerId }
      logs.value = logs.value.filterNot { it.trackerId == trackerId }
    }

    override fun observeLogsByDate(date: LocalDate): Flow<List<TrackerLog>> =
      logs.map { list -> list.filter { it.date == date } }

    override suspend fun setTrackerStatusForDate(
      trackerId: String,
      date: LocalDate,
      status: TrackerStatus,
      updatedAt: LocalDateTime,
    ) {
      val next =
        TrackerLog(
          id = "${trackerId}_$date",
          trackerId = trackerId,
          date = date,
          status = status,
          updatedAt = updatedAt,
        )
      logs.value = logs.value.filterNot { it.trackerId == trackerId && it.date == date } + next
    }
  }

  private class RecordingTrackerScheduler : TrackerReminderScheduler {
    val syncedIds = mutableListOf<String>()
    val cancelledIds = mutableListOf<String>()
    var rescheduleAllCount = 0

    override fun syncTracker(tracker: TrackerItem, showDetailsGlobally: Boolean): TrackerScheduleOutcome {
      syncedIds += tracker.id
      return TrackerScheduleOutcome(
        scheduledCount = tracker.daysOfWeek.size,
        usedExactAlarms = true,
        missingNotificationPermission = false,
        missingExactAlarmPermission = false,
      )
    }

    override fun cancelTracker(trackerId: String) {
      cancelledIds += trackerId
    }

    override suspend fun rescheduleAllActiveTrackers() {
      rescheduleAllCount++
    }

    override fun hasNotificationPermission(): Boolean = true
    override fun canScheduleExactAlarms(): Boolean = true
  }
}
