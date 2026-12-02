package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.endolog.core.domain.model.TrackerDayEntry
import com.endolog.core.domain.model.TrackerItem
import com.endolog.core.domain.model.TrackerStatus
import com.endolog.core.domain.usecase.DeleteTrackerUseCase
import com.endolog.core.domain.usecase.ObserveAllTrackersUseCase
import com.endolog.core.domain.usecase.ObserveAppPreferencesUseCase
import com.endolog.core.domain.usecase.ObserveTrackersForDateUseCase
import com.endolog.core.domain.usecase.SaveTrackerResult
import com.endolog.core.domain.usecase.SaveTrackerUseCase
import com.endolog.core.domain.usecase.SetShowTrackerNotificationDetailsUseCase
import com.endolog.core.domain.usecase.SetTrackerStatusForDateUseCase
import com.endolog.core.domain.usecase.ToggleTrackerActiveUseCase
import com.example.notifications.TrackerReminderScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HomeTrackerUiState(
  val todayDate: LocalDate,
  val todayTrackers: List<TrackerDayEntry> = emptyList(),
  val allTrackers: List<TrackerItem> = emptyList(),
  val showTrackerNotificationDetails: Boolean = true,
  val hasNotificationPermission: Boolean = true,
  val canScheduleExactAlarms: Boolean = true,
  val editorValidationError: String? = null,
  val scheduleNoticeMessage: String? = null,
)

private data class HomeTrackerLocalState(
  val editorValidationError: String? = null,
  val scheduleNoticeMessage: String? = null,
  val permissionRefreshTick: Int = 0,
)

@HiltViewModel
class HomeTrackerViewModel @Inject constructor(
  observeTrackersForDateUseCase: ObserveTrackersForDateUseCase,
  observeAllTrackersUseCase: ObserveAllTrackersUseCase,
  private val observeAppPreferencesUseCase: ObserveAppPreferencesUseCase,
  private val saveTrackerUseCase: SaveTrackerUseCase,
  private val setTrackerStatusForDateUseCase: SetTrackerStatusForDateUseCase,
  private val toggleTrackerActiveUseCase: ToggleTrackerActiveUseCase,
  private val deleteTrackerUseCase: DeleteTrackerUseCase,
  private val setShowTrackerNotificationDetailsUseCase: SetShowTrackerNotificationDetailsUseCase,
  private val trackerReminderScheduler: TrackerReminderScheduler,
  private val clock: Clock,
) : ViewModel() {

  private val today: LocalDate
    get() = LocalDate.now(clock)

  private val localState = MutableStateFlow(HomeTrackerLocalState())

  val uiState: StateFlow<HomeTrackerUiState> =
    combine(
      observeTrackersForDateUseCase(today),
      observeAllTrackersUseCase(),
      observeAppPreferencesUseCase(),
      localState,
    ) { todayTrackers, allTrackers, prefs, local ->
      HomeTrackerUiState(
        todayDate = today,
        todayTrackers = todayTrackers,
        allTrackers = allTrackers,
        showTrackerNotificationDetails = prefs.showTrackerNotificationDetails,
        hasNotificationPermission = trackerReminderScheduler.hasNotificationPermission(),
        canScheduleExactAlarms = trackerReminderScheduler.canScheduleExactAlarms(),
        editorValidationError = local.editorValidationError,
        scheduleNoticeMessage = local.scheduleNoticeMessage,
      )
    }.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5_000),
      initialValue =
        HomeTrackerUiState(
          todayDate = today,
          hasNotificationPermission = trackerReminderScheduler.hasNotificationPermission(),
          canScheduleExactAlarms = trackerReminderScheduler.canScheduleExactAlarms(),
        ),
    )

  fun markTrackerTaken(trackerId: String) {
    setTrackerStatus(trackerId = trackerId, status = TrackerStatus.TAKEN)
  }

  fun setTrackerStatus(
    trackerId: String,
    status: TrackerStatus,
  ) {
    val targetDate = today
    viewModelScope.launch {
      setTrackerStatusForDateUseCase(
        trackerId = trackerId,
        date = targetDate,
        status = status,
      )
    }
  }

  fun saveTracker(
    existingId: String? = null,
    title: String,
    scheduledTime: LocalTime,
    daysOfWeek: Set<DayOfWeek>,
    reminderEnabled: Boolean,
    showDetailsInNotification: Boolean,
    isActive: Boolean = true,
    onSaved: () -> Unit = {},
  ) {
    viewModelScope.launch {
      when (
        val result =
          saveTrackerUseCase(
            existingId = existingId,
            title = title,
            scheduledTime = scheduledTime,
            daysOfWeek = daysOfWeek,
            reminderEnabled = reminderEnabled,
            showDetailsInNotification = showDetailsInNotification,
            isActive = isActive,
          )
      ) {
        is SaveTrackerResult.Saved -> {
          val showDetailsGlobally = observeAppPreferencesUseCase().first().showTrackerNotificationDetails
          val outcome = trackerReminderScheduler.syncTracker(result.tracker, showDetailsGlobally)
          val notice =
            when {
              !result.tracker.isActive || !result.tracker.reminderEnabled ->
                "Tracker saved (reminders paused)."
              outcome.missingNotificationPermission ->
                "Tracker saved. Allow notifications so scheduled reminders can appear."
              outcome.missingExactAlarmPermission ->
                "Tracker saved with fallback reminder timing. Allow exact alarms for to-the-minute delivery."
              else ->
                "Tracker saved with exact scheduled reminder."
            }
          localState.update {
            it.copy(
              editorValidationError = null,
              scheduleNoticeMessage = notice,
              permissionRefreshTick = it.permissionRefreshTick + 1,
            )
          }
          onSaved()
        }
        is SaveTrackerResult.ValidationError -> {
          localState.update { it.copy(editorValidationError = result.reason) }
        }
      }
    }
  }

  fun toggleTrackerActive(
    trackerId: String,
    isActive: Boolean,
  ) {
    viewModelScope.launch {
      toggleTrackerActiveUseCase(trackerId = trackerId, isActive = isActive)
      if (!isActive) {
        trackerReminderScheduler.cancelTracker(trackerId)
      }
      trackerReminderScheduler.rescheduleAllActiveTrackers()
      localState.update {
        it.copy(permissionRefreshTick = it.permissionRefreshTick + 1)
      }
    }
  }

  fun deleteTracker(
    trackerId: String,
    onDeleted: () -> Unit = {},
  ) {
    viewModelScope.launch {
      trackerReminderScheduler.cancelTracker(trackerId)
      deleteTrackerUseCase(trackerId)
      localState.update {
        it.copy(
          editorValidationError = null,
          scheduleNoticeMessage = "Tracker deleted.",
        )
      }
      onDeleted()
    }
  }

  fun setShowTrackerNotificationDetails(showDetails: Boolean) {
    viewModelScope.launch {
      setShowTrackerNotificationDetailsUseCase(showDetails)
      trackerReminderScheduler.rescheduleAllActiveTrackers()
      localState.update {
        it.copy(
          scheduleNoticeMessage =
            if (showDetails) {
              "Tracker reminders will show tracker names and times."
            } else {
              "Tracker reminders will use neutral private wording."
            },
        )
      }
    }
  }

  fun refreshPermissionStatusAndReschedule() {
    viewModelScope.launch {
      trackerReminderScheduler.rescheduleAllActiveTrackers()
      localState.update {
        it.copy(permissionRefreshTick = it.permissionRefreshTick + 1)
      }
    }
  }

  fun clearEditorValidationError() {
    localState.update { it.copy(editorValidationError = null) }
  }

  fun clearScheduleNotice() {
    localState.update { it.copy(scheduleNoticeMessage = null) }
  }
}
