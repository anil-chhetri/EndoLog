package com.example.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.endolog.core.data.security.EncryptedAudioStorage
import com.endolog.core.domain.checkin.CalendarDayStatus
import com.endolog.core.domain.checkin.CheckInCalendarSummarizer
import com.endolog.core.domain.checkin.CheckInOptions
import com.endolog.core.domain.checkin.CheckInPartialEvaluator
import com.endolog.core.domain.checkin.LastLoggedFormatter
import com.endolog.core.domain.config.EmergencyGuidanceConfig
import com.endolog.core.domain.model.BleedingLevel
import com.endolog.core.domain.model.CheckIn
import com.endolog.core.domain.model.CheckInSource
import com.endolog.core.domain.model.CustomAnswer
import com.endolog.core.domain.model.CustomAnswerType
import com.endolog.core.domain.model.CustomQuestion
import com.endolog.core.domain.model.FunctionImpact
import com.endolog.core.domain.model.LifeEventType
import com.endolog.core.domain.model.PainPattern
import com.endolog.core.domain.model.TrackerDayEntry
import com.endolog.core.domain.model.TrackerStatus
import com.endolog.core.domain.model.TranscriptStatus
import com.endolog.core.domain.model.VoiceNote
import com.endolog.core.domain.redflag.RedFlagAssessment
import com.endolog.core.domain.redflag.RedFlagCase
import com.endolog.core.domain.redflag.RedFlagEvaluator
import com.endolog.core.domain.redflag.RedFlagSymptoms
import com.endolog.core.domain.repository.CustomQuestionSaveResult
import com.endolog.core.domain.repository.LongitudinalSaveResult
import com.endolog.core.domain.repository.TopQuestionSaveResult
import com.endolog.core.domain.state.VisibilityState
import com.endolog.core.domain.tier2.AutoTagExtractor
import com.endolog.core.domain.tier2.RotatingPrompt
import com.endolog.core.domain.tier2.RotatingPromptProvider
import com.endolog.core.domain.tier2.SuggestedTag
import com.endolog.core.domain.tier2.VoiceTranscriptResult
import com.endolog.core.domain.time.AppDispatchers
import com.endolog.core.domain.usecase.AddCustomQuestionUseCase
import com.endolog.core.domain.usecase.ApplySameAsYesterdayUseCase
import com.endolog.core.domain.usecase.DeactivateCustomQuestionUseCase
import com.endolog.core.domain.usecase.DeleteVoiceNoteUseCase
import com.endolog.core.domain.usecase.DismissRedFlagPromptUseCase
import com.endolog.core.domain.usecase.GetCheckInByDateUseCase
import com.endolog.core.domain.usecase.ObserveActiveCustomQuestionsUseCase
import com.endolog.core.domain.usecase.ObserveAllCheckInsUseCase
import com.endolog.core.domain.usecase.ObserveAppPreferencesUseCase
import com.endolog.core.domain.usecase.ObserveCheckInByDateUseCase
import com.endolog.core.domain.usecase.ObserveCustomAnswersUseCase
import com.endolog.core.domain.usecase.ObserveMostRecentCheckInUseCase
import com.endolog.core.domain.usecase.ObserveTrackersForDateUseCase
import com.endolog.core.domain.usecase.ObserveVisibilityStateUseCase
import com.endolog.core.domain.usecase.ObserveVoiceNotesUseCase
import com.endolog.core.domain.usecase.SameAsYesterdayOutcome
import com.endolog.core.domain.usecase.SaveCheckInAndEvaluateRedFlagsUseCase
import com.endolog.core.domain.usecase.SaveCheckInOutcome
import com.endolog.core.domain.usecase.SaveCustomAnswerUseCase
import com.endolog.core.domain.usecase.SaveLifeEventUseCase
import com.endolog.core.domain.usecase.SaveVoiceNoteUseCase
import com.endolog.core.domain.usecase.SetFlareModeUseCase
import com.endolog.core.domain.usecase.SetTopQuestionUseCase
import com.endolog.core.domain.usecase.SetTrackerStatusForDateUseCase
import com.endolog.core.domain.usecase.StartFlareBadDayCheckInUseCase
import com.example.audio.OnDeviceSpeechTranscriber
import com.example.audio.VoiceAudioPlayer
import com.example.audio.VoiceAudioRecorder
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

enum class Tier1BSection {
  PAIN_DETAILS,
  FATIGUE_BRAIN_FOG,
  BLEEDING,
  GI_BLADDER,
  SLEEP,
  MOOD_SEXUAL_PAIN,
  SAFETY_CHECK,
}

data class CheckInUiState(
  val todayDate: LocalDate,
  val selectedDate: LocalDate = todayDate,
  val visibleMonth: YearMonth = YearMonth.from(todayDate),
  val isCheckInWindowVisible: Boolean = true,
  val loggedDaysByDate: Map<LocalDate, CalendarDayStatus> = emptyMap(),
  val selectedCheckIn: CheckIn? = null,
  val hasYesterdayCheckIn: Boolean = false,
  val lastLoggedLabel: String = "Last logged: not yet started",
  val visibilityState: VisibilityState? = null,
  val isFlareModeEnabled: Boolean = false,
  val shouldSuggestFlareMode: Boolean = false,
  val expandedSections: Set<Tier1BSection> = emptySet(),
  val redFlagSymptoms: RedFlagSymptoms = RedFlagSymptoms(),
  val activeRedFlagAssessment: RedFlagAssessment? = null,
  val emergencyGuidanceConfig: EmergencyGuidanceConfig = EmergencyGuidanceConfig.ukDefault(),
  val feedbackBannerMessage: String? = null,
  // Tier 2 state (M3 T12–T14)
  val voiceNotes: List<VoiceNote> = emptyList(),
  val isRecordingVoice: Boolean = false,
  val recordingElapsedSeconds: Int = 0,
  val playingVoiceNoteId: String? = null,
  val voiceFeedbackMessage: String? = null,
  val micPermissionDeniedPermanently: Boolean = false,
  val activePrompt: RotatingPrompt = RotatingPromptProvider.PROMPTS.first(),
  val freeTextNoteInput: String = "",
  val confirmedTags: List<String> = emptyList(),
  val suggestedTags: List<SuggestedTag> = emptyList(),
  val activeCustomQuestions: List<CustomQuestion> = emptyList(),
  val customAnswers: Map<String, String> = emptyMap(),
  val customQuestionError: String? = null,
  val topQuestionBannerMessage: String? = null,
  val topQuestionValidationError: String? = null,
  val lifeEventValidationError: String? = null,
  val lifeEventBannerMessage: String? = null,
  val explicitSaveBannerMessage: String? = null,
  val lastExplicitSaveTimeLabel: String? = null,
  val hasUnsavedChangesSinceExplicitSave: Boolean = false,
  val trackersForSelectedDate: List<TrackerDayEntry> = emptyList(),
)

private data class LocalCheckInState(
  val expandedSections: Set<Tier1BSection> = emptySet(),
  val redFlagSymptoms: RedFlagSymptoms = RedFlagSymptoms(),
  val activeRedFlagAssessment: RedFlagAssessment? = null,
  val dismissedRedFlagCases: Set<RedFlagCase> = emptySet(),
  val flareSuggestionDismissed: Boolean = false,
  val feedbackBannerMessage: String? = null,
  val voiceFeedbackMessage: String? = null,
  val micPermissionDeniedPermanently: Boolean = false,
  val selectedPromptId: String? = null,
  val draftFreeText: String? = null,
  val dismissedTags: Set<String> = emptySet(),
  val draftCustomAnswers: Map<String, String> = emptyMap(),
  val customQuestionError: String? = null,
  val topQuestionBannerMessage: String? = null,
  val topQuestionValidationError: String? = null,
  val lifeEventValidationError: String? = null,
  val lifeEventBannerMessage: String? = null,
  val explicitSaveBannerMessage: String? = null,
  val lastExplicitSaveTimeLabel: String? = null,
  val hasUnsavedChangesSinceExplicitSave: Boolean = false,
)

private data class ObservedCalendarBundle(
  val selectedDate: LocalDate,
  val visibleMonth: YearMonth,
  val isCheckInWindowVisible: Boolean,
  val loggedDaysByDate: Map<LocalDate, CalendarDayStatus>,
)

private data class ObservedCheckInBundle(
  val selectedEntry: CheckIn?,
  val hasYesterday: Boolean,
  val mostRecentEntry: CheckIn?,
  val visibilityState: VisibilityState?,
  val isFlareModeEnabled: Boolean,
)

private data class ObservedTier2Bundle(
  val voiceNotes: List<VoiceNote>,
  val customQuestions: List<CustomQuestion>,
  val customAnswers: List<CustomAnswer>,
  val trackersForSelectedDate: List<TrackerDayEntry>,
)

private data class AudioRuntimeBundle(
  val isRecording: Boolean,
  val elapsedSeconds: Int,
  val playingNoteId: String?,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class CheckInViewModel @Inject constructor(
  observeCheckInByDateUseCase: ObserveCheckInByDateUseCase,
  private val getCheckInByDateUseCase: GetCheckInByDateUseCase,
  observeAllCheckInsUseCase: ObserveAllCheckInsUseCase,
  observeMostRecentCheckInUseCase: ObserveMostRecentCheckInUseCase,
  observeVisibilityStateUseCase: ObserveVisibilityStateUseCase,
  observeAppPreferencesUseCase: ObserveAppPreferencesUseCase,
  private val observeVoiceNotesUseCase: ObserveVoiceNotesUseCase,
  private val saveVoiceNoteUseCase: SaveVoiceNoteUseCase,
  private val deleteVoiceNoteUseCase: DeleteVoiceNoteUseCase,
  private val observeActiveCustomQuestionsUseCase: ObserveActiveCustomQuestionsUseCase,
  private val addCustomQuestionUseCase: AddCustomQuestionUseCase,
  private val deactivateCustomQuestionUseCase: DeactivateCustomQuestionUseCase,
  private val observeCustomAnswersUseCase: ObserveCustomAnswersUseCase,
  private val saveCustomAnswerUseCase: SaveCustomAnswerUseCase,
  private val setTopQuestionUseCase: SetTopQuestionUseCase,
  private val saveLifeEventUseCase: SaveLifeEventUseCase,
  private val observeTrackersForDateUseCase: ObserveTrackersForDateUseCase,
  private val setTrackerStatusForDateUseCase: SetTrackerStatusForDateUseCase,
  private val encryptedAudioStorage: EncryptedAudioStorage,
  private val voiceAudioRecorder: VoiceAudioRecorder,
  private val voiceAudioPlayer: VoiceAudioPlayer,
  private val onDeviceSpeechTranscriber: OnDeviceSpeechTranscriber,
  private val saveCheckInAndEvaluateRedFlagsUseCase: SaveCheckInAndEvaluateRedFlagsUseCase,
  private val applySameAsYesterdayUseCase: ApplySameAsYesterdayUseCase,
  private val startFlareBadDayCheckInUseCase: StartFlareBadDayCheckInUseCase,
  private val dismissRedFlagPromptUseCase: DismissRedFlagPromptUseCase,
  private val setFlareModeUseCase: SetFlareModeUseCase,
  private val redFlagEvaluator: RedFlagEvaluator,
  private val emergencyGuidanceConfig: EmergencyGuidanceConfig,
  private val appDispatchers: AppDispatchers,
  private val clock: Clock,
  private val savedStateHandle: SavedStateHandle,
) : ViewModel() {

  private val todayDate: LocalDate
    get() = LocalDate.now(clock)

  private val selectedDateState = MutableStateFlow(todayDate)
  private val visibleMonthState = MutableStateFlow(YearMonth.from(todayDate))
  private val isCheckInWindowVisibleState = MutableStateFlow(true)

  private val checkInMutationMutex = Mutex()
  private val lastPersistedCheckIns = ConcurrentHashMap<LocalDate, CheckIn>()
  private var freeTextSaveJob: Job? = null
  private val customAnswerSaveJobs = mutableMapOf<String, Job>()
  private val transcriptionJobs = mutableMapOf<String, Job>()

  private val localState =
    MutableStateFlow(
      LocalCheckInState(
        expandedSections = restoreExpandedSections(savedStateHandle.get<String>(KEY_EXPANDED_SECTIONS)),
      ),
    )

  private val selectedCheckInFlow =
    selectedDateState.flatMapLatest { date ->
      observeCheckInByDateUseCase(date)
    }

  private val previousDayCheckInFlow =
    selectedDateState.flatMapLatest { date ->
      observeCheckInByDateUseCase(date.minusDays(1))
    }

  private val calendarBundle =
    combine(
      selectedDateState,
      visibleMonthState,
      isCheckInWindowVisibleState,
      observeAllCheckInsUseCase(),
    ) { selectedDate, visibleMonth, isWindowVisible, allCheckIns ->
      allCheckIns.forEach { entry ->
        lastPersistedCheckIns[entry.date] = entry
      }
      ObservedCalendarBundle(
        selectedDate = selectedDate,
        visibleMonth = visibleMonth,
        isCheckInWindowVisible = isWindowVisible,
        loggedDaysByDate = CheckInCalendarSummarizer.summarize(allCheckIns),
      )
    }

  private val observedBundle =
    combine(
      selectedCheckInFlow,
      previousDayCheckInFlow,
      observeMostRecentCheckInUseCase(),
      observeVisibilityStateUseCase(),
      observeAppPreferencesUseCase(),
    ) { selectedEntry, previousEntry, mostRecentEntry, visibility, prefs ->
      if (selectedEntry != null) {
        lastPersistedCheckIns[selectedEntry.date] = selectedEntry
      }
      ObservedCheckInBundle(
        selectedEntry = selectedEntry,
        hasYesterday = previousEntry != null,
        mostRecentEntry = mostRecentEntry,
        visibilityState = visibility,
        isFlareModeEnabled = prefs.isFlareModeEnabled,
      )
    }

  private val observedVoiceNotesFlow =
    selectedCheckInFlow.flatMapLatest { entry ->
      if (entry == null) flowOf(emptyList()) else observeVoiceNotesUseCase(entry.id)
    }

  private val observedCustomAnswersFlow =
    selectedCheckInFlow.flatMapLatest { entry ->
      if (entry == null) flowOf(emptyList()) else observeCustomAnswersUseCase(entry.id)
    }

  private val observedTrackersFlow =
    selectedDateState.flatMapLatest { date ->
      observeTrackersForDateUseCase(date)
    }

  private val observedTier2Bundle =
    combine(
      observedVoiceNotesFlow,
      observeActiveCustomQuestionsUseCase(),
      observedCustomAnswersFlow,
      observedTrackersFlow,
    ) { voiceNotes, customQuestions, customAnswers, trackers ->
      ObservedTier2Bundle(
        voiceNotes = voiceNotes,
        customQuestions = customQuestions,
        customAnswers = customAnswers,
        trackersForSelectedDate = trackers,
      )
    }

  private val audioRuntimeBundle =
    combine(
      voiceAudioRecorder.isRecording,
      voiceAudioRecorder.elapsedSeconds,
      voiceAudioPlayer.playingNoteId,
    ) { isRecording, elapsedSeconds, playingNoteId ->
      AudioRuntimeBundle(
        isRecording = isRecording,
        elapsedSeconds = elapsedSeconds,
        playingNoteId = playingNoteId,
      )
    }

  val uiState: StateFlow<CheckInUiState> =
    combine(
      calendarBundle,
      observedBundle,
      observedTier2Bundle,
      audioRuntimeBundle,
      localState,
    ) { calendar, bundle, tier2, audio, local ->
      val currentToday = todayDate
      val selectedDate = calendar.selectedDate
      val selectedEntry = bundle.selectedEntry?.takeIf { it.date == selectedDate }
      val pain = selectedEntry?.overallPain ?: 0
      val suggestFlare =
        pain >= 7 && !bundle.isFlareModeEnabled && !local.flareSuggestionDismissed
      val observedAssessment =
        if (selectedEntry != null && selectedEntry.redFlagTriggered && selectedEntry.redFlagDismissedAt == null) {
          redFlagEvaluator.evaluate(selectedEntry, local.redFlagSymptoms)
        } else {
          null
        }
      val effectiveAssessment =
        local.activeRedFlagAssessment
          ?: observedAssessment?.takeIf { assessment ->
            assessment.isTriggered &&
              !local.dismissedRedFlagCases.containsAll(assessment.matches.map { it.caseType })
          }

      val activePrompt =
        RotatingPromptProvider.findById(local.selectedPromptId ?: selectedEntry?.rotatingPromptId)
          ?: RotatingPromptProvider.promptForDate(selectedDate)
      val effectiveFreeText = local.draftFreeText ?: selectedEntry?.freeTextNote.orEmpty()
      val confirmedTags = selectedEntry?.confirmedTags.orEmpty()
      val filteredVoiceNotes =
        if (selectedEntry == null) {
          emptyList()
        } else {
          tier2.voiceNotes.filter { it.checkInId == selectedEntry.id }
        }
      val completedTranscripts =
        filteredVoiceNotes
          .filter { it.transcriptStatus == TranscriptStatus.DONE }
          .mapNotNull { it.transcript }
      val suggestedTags =
        AutoTagExtractor.suggestTags(
          freeTextNote = effectiveFreeText,
          transcripts = completedTranscripts,
          confirmedTags = confirmedTags,
          dismissedTags = local.dismissedTags,
        )
      val filteredAnswers =
        if (selectedEntry == null) {
          emptyList()
        } else {
          tier2.customAnswers.filter { it.checkInId == selectedEntry.id }
        }
      val mergedCustomAnswers =
        buildMap {
          filteredAnswers.forEach { put(it.questionId, it.answerValue) }
          putAll(local.draftCustomAnswers)
        }

      CheckInUiState(
        todayDate = currentToday,
        selectedDate = selectedDate,
        visibleMonth = calendar.visibleMonth,
        isCheckInWindowVisible = calendar.isCheckInWindowVisible,
        loggedDaysByDate = calendar.loggedDaysByDate,
        selectedCheckIn = selectedEntry,
        hasYesterdayCheckIn = bundle.hasYesterday,
        lastLoggedLabel = LastLoggedFormatter.format(bundle.mostRecentEntry?.date, currentToday),
        visibilityState = bundle.visibilityState,
        isFlareModeEnabled = bundle.isFlareModeEnabled,
        shouldSuggestFlareMode = suggestFlare,
        expandedSections = local.expandedSections,
        redFlagSymptoms = local.redFlagSymptoms,
        activeRedFlagAssessment = effectiveAssessment,
        emergencyGuidanceConfig = emergencyGuidanceConfig,
        feedbackBannerMessage = local.feedbackBannerMessage,
        voiceNotes = filteredVoiceNotes,
        isRecordingVoice = audio.isRecording,
        recordingElapsedSeconds = audio.elapsedSeconds,
        playingVoiceNoteId = audio.playingNoteId,
        voiceFeedbackMessage = local.voiceFeedbackMessage,
        micPermissionDeniedPermanently = local.micPermissionDeniedPermanently,
        activePrompt = activePrompt,
        freeTextNoteInput = effectiveFreeText,
        confirmedTags = confirmedTags,
        suggestedTags = suggestedTags,
        activeCustomQuestions = tier2.customQuestions,
        customAnswers = mergedCustomAnswers,
        customQuestionError = local.customQuestionError,
        topQuestionBannerMessage = local.topQuestionBannerMessage,
        topQuestionValidationError = local.topQuestionValidationError,
        lifeEventValidationError = local.lifeEventValidationError,
        lifeEventBannerMessage = local.lifeEventBannerMessage,
        explicitSaveBannerMessage = local.explicitSaveBannerMessage,
        lastExplicitSaveTimeLabel = local.lastExplicitSaveTimeLabel,
        hasUnsavedChangesSinceExplicitSave = local.hasUnsavedChangesSinceExplicitSave,
        trackersForSelectedDate = tier2.trackersForSelectedDate.filter { it.date == selectedDate },
      )
    }.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5_000),
      initialValue =
        CheckInUiState(
          todayDate = todayDate,
          expandedSections = localState.value.expandedSections,
          emergencyGuidanceConfig = emergencyGuidanceConfig,
          activePrompt = RotatingPromptProvider.promptForDate(todayDate),
        ),
    )

  override fun onCleared() {
    freeTextSaveJob?.cancel()
    customAnswerSaveJobs.values.forEach { it.cancel() }
    transcriptionJobs.values.forEach { it.cancel() }
    if (voiceAudioRecorder.isRecording.value) {
      voiceAudioRecorder.cancelRecording()
    }
    voiceAudioPlayer.stop()
    super.onCleared()
  }

  fun selectDate(date: LocalDate) {
    val currentToday = todayDate
    if (date.isAfter(currentToday)) return

    val previousDate = selectedDateState.value
    visibleMonthState.value = YearMonth.from(date)
    isCheckInWindowVisibleState.value = true

    if (date == previousDate) {
      return
    }

    val pendingFreeText = localState.value.draftFreeText
    val pendingCustomAnswers = localState.value.draftCustomAnswers
    val pendingPrompt = uiState.value.activePrompt
    val pendingRedFlags = localState.value.redFlagSymptoms

    freeTextSaveJob?.cancel()
    freeTextSaveJob = null
    customAnswerSaveJobs.values.forEach { it.cancel() }
    customAnswerSaveJobs.clear()

    if (voiceAudioRecorder.isRecording.value) {
      voiceAudioRecorder.cancelRecording()
    }
    voiceAudioPlayer.stop()

    localState.update { current ->
      current.copy(
        redFlagSymptoms = RedFlagSymptoms(),
        activeRedFlagAssessment = null,
        dismissedRedFlagCases = emptySet(),
        flareSuggestionDismissed = false,
        feedbackBannerMessage = null,
        voiceFeedbackMessage = null,
        selectedPromptId = null,
        draftFreeText = null,
        dismissedTags = emptySet(),
        draftCustomAnswers = emptyMap(),
        customQuestionError = null,
        topQuestionBannerMessage = null,
        topQuestionValidationError = null,
        lifeEventValidationError = null,
        lifeEventBannerMessage = null,
        explicitSaveBannerMessage = null,
        lastExplicitSaveTimeLabel = null,
        hasUnsavedChangesSinceExplicitSave = false,
      )
    }

    selectedDateState.value = date

    if (pendingFreeText != null || pendingCustomAnswers.isNotEmpty()) {
      viewModelScope.launch {
        if (pendingFreeText != null) {
          persistAndEvaluateSuspend(
            targetDate = previousDate,
            symptoms = pendingRedFlags,
            draftFreeTextOverride = pendingFreeText,
          ) { base ->
            base.copy(
              freeTextNote = pendingFreeText.ifBlank { null },
              rotatingPromptId = base.rotatingPromptId ?: pendingPrompt.id,
              rotatingPromptText = base.rotatingPromptText ?: pendingPrompt.text,
            )
          }
        }
        if (pendingCustomAnswers.isNotEmpty()) {
          val checkIn = ensureCheckInPersisted(previousDate)
          pendingCustomAnswers.forEach { (questionId, answerValue) ->
            saveCustomAnswerUseCase(
              questionId = questionId,
              checkInId = checkIn.id,
              date = previousDate,
              answerValue = answerValue,
            )
          }
        }
      }
    }
  }

  fun selectToday() {
    selectDate(todayDate)
  }

  fun previousMonth() {
    visibleMonthState.update { it.minusMonths(1) }
  }

  fun nextMonth() {
    val maxMonth = YearMonth.from(todayDate)
    visibleMonthState.update { current ->
      if (current.isBefore(maxMonth)) current.plusMonths(1) else current
    }
  }

  fun setCheckInWindowVisible(visible: Boolean) {
    isCheckInWindowVisibleState.value = visible
  }

  fun toggleSection(section: Tier1BSection) {
    localState.update { current ->
      val updated =
        if (section in current.expandedSections) {
          current.expandedSections - section
        } else {
          current.expandedSections + section
        }
      savedStateHandle[KEY_EXPANDED_SECTIONS] = updated.joinToString(",") { it.name }
      current.copy(expandedSections = updated)
    }
  }

  fun selectOverallPain(score: Int) {
    val clamped = score.coerceIn(0, 10)
    updateAndSaveDraft { base -> base.copy(overallPain = clamped) }
  }

  fun togglePainLocation(location: String) {
    updateAndSaveDraft { base ->
      val nextLocations =
        if (location in base.painLocations) base.painLocations - location else base.painLocations + location
      base.copy(painLocations = nextLocations)
    }
  }

  fun selectFunctionImpact(impact: FunctionImpact) {
    updateAndSaveDraft { base ->
      base.copy(functionImpact = if (base.functionImpact == impact) null else impact)
    }
  }

  fun selectGoodDay(goodDay: Boolean) {
    updateAndSaveDraft { base -> base.copy(goodDay = goodDay) }
  }

  fun togglePainQuality(quality: String) {
    updateAndSaveDraft { base ->
      val next =
        if (quality in base.painQuality) base.painQuality - quality else base.painQuality + quality
      base.copy(painQuality = next)
    }
  }

  fun selectPainPattern(pattern: PainPattern) {
    updateAndSaveDraft { base ->
      base.copy(painPattern = if (base.painPattern == pattern) null else pattern)
    }
  }

  fun selectFatigue(score: Int) {
    val clamped = score.coerceIn(0, 10)
    updateAndSaveDraft { base -> base.copy(fatigue = clamped) }
  }

  fun selectBrainFog(hasBrainFog: Boolean) {
    updateAndSaveDraft { base ->
      base.copy(brainFog = if (base.brainFog == hasBrainFog) null else hasBrainFog)
    }
  }

  fun selectBleeding(level: BleedingLevel) {
    updateAndSaveDraft { base ->
      base.copy(bleeding = if (base.bleeding == level) null else level)
    }
  }

  fun toggleGiSymptom(symptom: String) {
    updateAndSaveDraft { base ->
      val next =
        if (symptom in base.giSymptoms) base.giSymptoms - symptom else base.giSymptoms + symptom
      base.copy(giSymptoms = next)
    }
  }

  fun toggleBladderSymptom(symptom: String) {
    updateAndSaveDraft { base ->
      val next =
        if (symptom in base.bladderSymptoms) {
          base.bladderSymptoms - symptom
        } else {
          base.bladderSymptoms + symptom
        }
      base.copy(bladderSymptoms = next)
    }
  }

  fun selectSleepQuality(score: Int) {
    val clamped = score.coerceIn(0, 10)
    updateAndSaveDraft { base -> base.copy(sleepQuality = clamped) }
  }

  fun selectMood(score: Int) {
    val clamped = score.coerceIn(0, 10)
    updateAndSaveDraft { base ->
      base.copy(mood = if (base.mood == clamped) null else clamped)
    }
  }

  fun selectAnxiety(score: Int) {
    val clamped = score.coerceIn(0, 10)
    updateAndSaveDraft { base ->
      base.copy(anxiety = if (base.anxiety == clamped) null else clamped)
    }
  }

  fun selectSexualPain(score: Int) {
    val clamped = score.coerceIn(0, 10)
    updateAndSaveDraft { base ->
      base.copy(sexualPain = if (base.sexualPain == clamped) null else clamped)
    }
  }

  fun toggleRedFlagSymptom(
    suddenOnsetPain: Boolean? = null,
    faintingOrLossOfConsciousness: Boolean? = null,
    fever: Boolean? = null,
    inabilityToPassUrineOrStool: Boolean? = null,
    dizziness: Boolean? = null,
    positivePregnancyTest: Boolean? = null,
  ) {
    val updatedSymptoms =
      localState.value.redFlagSymptoms.let { cur ->
        cur.copy(
          suddenOnsetPain = suddenOnsetPain ?: cur.suddenOnsetPain,
          faintingOrLossOfConsciousness =
            faintingOrLossOfConsciousness ?: cur.faintingOrLossOfConsciousness,
          fever = fever ?: cur.fever,
          inabilityToPassUrineOrStool =
            inabilityToPassUrineOrStool ?: cur.inabilityToPassUrineOrStool,
          dizziness = dizziness ?: cur.dizziness,
          positivePregnancyTest = positivePregnancyTest ?: cur.positivePregnancyTest,
        )
      }
    localState.update { it.copy(redFlagSymptoms = updatedSymptoms) }
    persistAndEvaluate(updatedSymptoms) { it }
  }

  fun applySameAsYesterday() {
    val targetDate = selectedDateState.value
    val isToday = targetDate == todayDate
    val symptoms = localState.value.redFlagSymptoms
    viewModelScope.launch {
      checkInMutationMutex.withLock {
        when (val result = applySameAsYesterdayUseCase(targetDate, symptoms)) {
          SameAsYesterdayOutcome.NoYesterdayEntry -> {
            if (selectedDateState.value == targetDate) {
              localState.update {
                it.copy(
                  feedbackBannerMessage =
                    if (isToday) {
                      "No entry recorded for yesterday to copy."
                    } else {
                      "No entry recorded for the previous day to copy."
                    },
                )
              }
            }
          }
          is SameAsYesterdayOutcome.Applied -> {
            lastPersistedCheckIns[targetDate] = result.outcome.savedCheckIn
            if (selectedDateState.value == targetDate) {
              val feedback =
                if (isToday) {
                  "Copied non-empty fields from yesterday into today's entry."
                } else {
                  "Copied non-empty fields from ${targetDate.minusDays(1).format(SHORT_DATE_FORMATTER)} into ${targetDate.format(SHORT_DATE_FORMATTER)}."
                }
              handleSaveOutcome(
                outcome = result.outcome,
                feedbackMessage = feedback,
              )
            }
          }
        }
      }
    }
  }

  fun logBadDay() {
    val targetDate = selectedDateState.value
    val symptoms = localState.value.redFlagSymptoms
    viewModelScope.launch {
      checkInMutationMutex.withLock {
        val outcome =
          startFlareBadDayCheckInUseCase(
            targetDate = targetDate,
            redFlagSymptoms = symptoms,
          )
        lastPersistedCheckIns[targetDate] = outcome.savedCheckIn
        if (selectedDateState.value == targetDate) {
          handleSaveOutcome(outcome = outcome, feedbackMessage = null)
        }
      }
    }
  }

  fun dismissRedFlagPrompt() {
    val targetDate = selectedDateState.value
    val currentCases =
      localState.value.activeRedFlagAssessment
        ?.matches
        ?.map { it.caseType }
        ?.toSet()
        .orEmpty()
    localState.update {
      it.copy(
        activeRedFlagAssessment = null,
        dismissedRedFlagCases = it.dismissedRedFlagCases + currentCases,
      )
    }
    viewModelScope.launch {
      checkInMutationMutex.withLock {
        dismissRedFlagPromptUseCase(targetDate)
        getCheckInByDateUseCase(targetDate)?.let { lastPersistedCheckIns[targetDate] = it }
      }
    }
  }

  fun acceptFlareSuggestion() {
    localState.update { it.copy(flareSuggestionDismissed = true) }
    viewModelScope.launch { setFlareModeUseCase(true) }
  }

  fun dismissFlareSuggestion() {
    localState.update { it.copy(flareSuggestionDismissed = true) }
  }

  fun clearFeedbackBanner() {
    localState.update { it.copy(feedbackBannerMessage = null) }
  }

  fun saveCheckInExplicitly() {
    val targetDate = selectedDateState.value
    val pendingFreeText = localState.value.draftFreeText
    val pendingCustomAnswers = localState.value.draftCustomAnswers.toMap()
    val prompt = uiState.value.activePrompt
    val symptoms = localState.value.redFlagSymptoms
    val hasVoiceNotes = uiState.value.voiceNotes.isNotEmpty()

    freeTextSaveJob?.cancel()
    freeTextSaveJob = null
    customAnswerSaveJobs.values.forEach { it.cancel() }
    customAnswerSaveJobs.clear()

    viewModelScope.launch {
      checkInMutationMutex.withLock {
        val existing =
          getCheckInByDateUseCase(targetDate)?.also { lastPersistedCheckIns[targetDate] = it }
            ?: lastPersistedCheckIns[targetDate]
            ?: uiState.value.selectedCheckIn?.takeIf { it.date == targetDate }

        val hasAnyActivity =
          existing != null ||
            !pendingFreeText.isNullOrBlank() ||
            pendingCustomAnswers.values.any { it.isNotBlank() } ||
            symptoms.hasAny() ||
            hasVoiceNotes

        if (!hasAnyActivity) {
          if (selectedDateState.value == targetDate) {
            localState.update {
              it.copy(
                explicitSaveBannerMessage =
                  "No activity entered yet — choose any symptom or note above to log.",
                hasUnsavedChangesSinceExplicitSave = false,
              )
            }
          }
          return@withLock
        }

        val base = existing ?: newEmptyDraft(targetDate)
        val updated =
          if (pendingFreeText != null) {
            base.copy(
              freeTextNote = pendingFreeText.ifBlank { null },
              rotatingPromptId = base.rotatingPromptId ?: prompt.id,
              rotatingPromptText = base.rotatingPromptText ?: prompt.text,
            )
          } else {
            base
          }
        val now = LocalDateTime.now(clock)
        val prepared =
          updated.copy(
            date = targetDate,
            isPartial = CheckInPartialEvaluator.isPartial(updated),
            updatedAt = now,
          )
        val outcome = saveCheckInAndEvaluateRedFlagsUseCase(prepared, symptoms)
        lastPersistedCheckIns[targetDate] = outcome.savedCheckIn

        if (pendingCustomAnswers.isNotEmpty()) {
          pendingCustomAnswers.forEach { (questionId, answerValue) ->
            saveCustomAnswerUseCase(
              questionId = questionId,
              checkInId = outcome.savedCheckIn.id,
              date = targetDate,
              answerValue = answerValue,
            )
          }
        }

        val timeFormatted = now.format(SAVE_TIME_FORMATTER)
        val dateLabel =
          if (targetDate == todayDate) {
            "Today"
          } else {
            targetDate.format(SHORT_DATE_FORMATTER)
          }
        val confirmation =
          if (outcome.savedCheckIn.isPartial) {
            "All entered activity saved for $dateLabel at $timeFormatted (partial — add more anytime)."
          } else {
            "All activity saved for $dateLabel at $timeFormatted."
          }

        if (selectedDateState.value == targetDate) {
          localState.update {
            it.copy(
              draftFreeText = null,
              draftCustomAnswers = emptyMap(),
              explicitSaveBannerMessage = confirmation,
              lastExplicitSaveTimeLabel = timeFormatted,
              hasUnsavedChangesSinceExplicitSave = false,
            )
          }
          handleSaveOutcome(outcome = outcome, feedbackMessage = null)
        }
      }
    }
  }

  // ---- T12 Voice Notes + On-Device Transcription ----

  fun onMicPermissionDenied(permanentlyDenied: Boolean) {
    localState.update {
      it.copy(
        micPermissionDeniedPermanently = permanentlyDenied,
        voiceFeedbackMessage =
          if (permanentlyDenied) {
            "Microphone access was permanently denied. Open App Settings to enable voice notes, or use text below."
          } else {
            "Microphone access declined — you can keep logging by typing below."
          },
      )
    }
  }

  fun onUseTextInsteadOfVoice() {
    localState.update {
      it.copy(voiceFeedbackMessage = "Using text note instead — microphone permission is not needed.")
    }
  }

  fun startVoiceRecording() {
    voiceAudioPlayer.stop()
    val result = voiceAudioRecorder.startRecording()
    if (result.isFailure) {
      localState.update {
        it.copy(
          voiceFeedbackMessage =
            "Microphone is unavailable right now — your check-in and text note still save normally.",
        )
      }
    } else {
      localState.update {
        it.copy(voiceFeedbackMessage = null, micPermissionDeniedPermanently = false)
      }
    }
  }

  fun cancelVoiceRecording() {
    voiceAudioRecorder.cancelRecording()
    localState.update { it.copy(voiceFeedbackMessage = "Voice recording discarded.") }
  }

  fun stopAndSaveVoiceRecording() {
    val recorded = voiceAudioRecorder.stopRecording()
    if (recorded == null) {
      localState.update {
        it.copy(voiceFeedbackMessage = "No audio captured — you can record again or type below.")
      }
      return
    }
    val targetDate = selectedDateState.value
    viewModelScope.launch {
      val checkIn = ensureCheckInPersisted(targetDate)
      val encryptedFileName =
        withContext(appDispatchers.io) {
          encryptedAudioStorage.saveEncryptedAudio(recorded.pcmBytes)
        }
      val pendingNote =
        saveVoiceNoteUseCase.createPendingNote(
          checkInId = checkIn.id,
          date = targetDate,
          encryptedAudioFileName = encryptedFileName,
          durationSeconds = recorded.durationSeconds,
        )
      if (selectedDateState.value == targetDate) {
        localState.update {
          it.copy(voiceFeedbackMessage = "Encrypted voice note saved. Running offline transcription...")
        }
      }
      launchTranscriptionJob(note = pendingNote, pcmBytes = recorded.pcmBytes)
    }
  }

  fun retryVoiceTranscription(note: VoiceNote) {
    viewModelScope.launch {
      val pcmBytes =
        withContext(appDispatchers.io) {
          encryptedAudioStorage.readDecryptedAudio(note.encryptedAudioFileName)
        }
      if (pcmBytes == null || pcmBytes.isEmpty()) {
        saveVoiceNoteUseCase.updateTranscription(note, TranscriptStatus.FAILED, null)
        localState.update {
          it.copy(voiceFeedbackMessage = "Encrypted audio could not be decrypted for retry.")
        }
        return@launch
      }
      val pending =
        saveVoiceNoteUseCase.updateTranscription(
          voiceNote = note,
          status = TranscriptStatus.PENDING,
          transcript = note.transcript,
        )
      launchTranscriptionJob(note = pending, pcmBytes = pcmBytes)
    }
  }

  private fun launchTranscriptionJob(
    note: VoiceNote,
    pcmBytes: ByteArray,
  ) {
    transcriptionJobs.remove(note.id)?.cancel()
    val job =
      viewModelScope.launch {
        when (val result = onDeviceSpeechTranscriber.transcribePcm16kMono(pcmBytes)) {
          is VoiceTranscriptResult.Done -> {
            saveVoiceNoteUseCase.updateTranscription(note, TranscriptStatus.DONE, result.transcript)
            localState.update { it.copy(voiceFeedbackMessage = null) }
          }
          VoiceTranscriptResult.Unavailable -> {
            saveVoiceNoteUseCase.updateTranscription(note, TranscriptStatus.FAILED, null)
            localState.update { it.copy(voiceFeedbackMessage = null) }
          }
          VoiceTranscriptResult.Declined -> {
            saveVoiceNoteUseCase.updateTranscription(note, TranscriptStatus.DECLINED, null)
            localState.update { it.copy(voiceFeedbackMessage = null) }
          }
        }
      }
    transcriptionJobs[note.id] = job
  }

  fun playOrStopVoiceNote(note: VoiceNote) {
    if (voiceAudioPlayer.playingNoteId.value == note.id) {
      voiceAudioPlayer.stop()
      return
    }
    viewModelScope.launch {
      val pcmBytes =
        withContext(appDispatchers.io) {
          encryptedAudioStorage.readDecryptedAudio(note.encryptedAudioFileName)
        }
      if (pcmBytes == null || pcmBytes.isEmpty()) {
        localState.update {
          it.copy(voiceFeedbackMessage = "Unable to decrypt audio for playback.")
        }
      } else {
        voiceAudioPlayer.play(note.id, pcmBytes)
      }
    }
  }

  fun stopAudioPlayback() {
    voiceAudioPlayer.stop()
  }

  fun deleteVoiceNote(noteId: String) {
    if (voiceAudioPlayer.playingNoteId.value == noteId) {
      voiceAudioPlayer.stop()
    }
    transcriptionJobs.remove(noteId)?.cancel()
    viewModelScope.launch {
      deleteVoiceNoteUseCase(noteId)
      localState.update { it.copy(voiceFeedbackMessage = null) }
    }
  }

  // ---- T13 Rotating Prompts + Free Text + Editable Auto-Tags ----

  fun onFreeTextChanged(newText: String) {
    val targetDate = selectedDateState.value
    val prompt = uiState.value.activePrompt
    val symptoms = localState.value.redFlagSymptoms
    localState.update {
      it.copy(
        draftFreeText = newText,
        explicitSaveBannerMessage = null,
        hasUnsavedChangesSinceExplicitSave = true,
      )
    }
    freeTextSaveJob?.cancel()
    freeTextSaveJob =
      viewModelScope.launch {
        delay(250L)
        persistFreeTextNow(
          targetDate = targetDate,
          text = newText,
          prompt = prompt,
          symptoms = symptoms,
        )
      }
  }

  fun flushFreeTextNote() {
    val pendingText = localState.value.draftFreeText ?: return
    val targetDate = selectedDateState.value
    val prompt = uiState.value.activePrompt
    val symptoms = localState.value.redFlagSymptoms
    freeTextSaveJob?.cancel()
    viewModelScope.launch {
      persistFreeTextNow(
        targetDate = targetDate,
        text = pendingText,
        prompt = prompt,
        symptoms = symptoms,
      )
    }
  }

  private suspend fun persistFreeTextNow(
    targetDate: LocalDate,
    text: String,
    prompt: RotatingPrompt,
    symptoms: RedFlagSymptoms,
  ) {
    persistAndEvaluateSuspend(
      targetDate = targetDate,
      symptoms = symptoms,
      draftFreeTextOverride = text,
    ) { base ->
      base.copy(
        freeTextNote = text.ifBlank { null },
        rotatingPromptId = base.rotatingPromptId ?: prompt.id,
        rotatingPromptText = base.rotatingPromptText ?: prompt.text,
      )
    }
  }

  fun rotatePrompt() {
    val nextPrompt = RotatingPromptProvider.nextPromptAfter(uiState.value.activePrompt.id)
    localState.update { it.copy(selectedPromptId = nextPrompt.id) }
    updateAndSaveDraft { base ->
      base.copy(
        rotatingPromptId = nextPrompt.id,
        rotatingPromptText = nextPrompt.text,
      )
    }
  }

  fun confirmSuggestedTag(label: String) {
    val clean = label.trim()
    if (clean.isEmpty()) return
    localState.update { it.copy(dismissedTags = it.dismissedTags - clean) }
    updateAndSaveDraft { base ->
      if (base.confirmedTags.any { it.equals(clean, ignoreCase = true) }) {
        base
      } else {
        base.copy(confirmedTags = base.confirmedTags + clean)
      }
    }
  }

  fun dismissSuggestedTag(label: String) {
    val clean = label.trim()
    if (clean.isEmpty()) return
    localState.update { it.copy(dismissedTags = it.dismissedTags + clean) }
  }

  fun removeConfirmedTag(label: String) {
    updateAndSaveDraft { base ->
      base.copy(confirmedTags = base.confirmedTags.filterNot { it.equals(label, ignoreCase = true) })
    }
  }

  // ---- T14 Custom Pinned Questions (1–3) + Top Question Action ----

  fun pinCustomQuestion(
    promptText: String,
    answerType: CustomAnswerType,
    onSuccess: () -> Unit = {},
  ) {
    viewModelScope.launch {
      when (val result = addCustomQuestionUseCase(promptText, answerType)) {
        is CustomQuestionSaveResult.Saved -> {
          localState.update { it.copy(customQuestionError = null) }
          onSuccess()
        }
        CustomQuestionSaveResult.MaxActiveLimitReached -> {
          localState.update {
            it.copy(
              customQuestionError =
                "Maximum 3 custom questions pinned. Unpin an active question first.",
            )
          }
        }
        is CustomQuestionSaveResult.ValidationError -> {
          localState.update { it.copy(customQuestionError = result.reason) }
        }
      }
    }
  }

  fun unpinCustomQuestion(questionId: String) {
    viewModelScope.launch {
      deactivateCustomQuestionUseCase(questionId)
      localState.update { it.copy(customQuestionError = null) }
    }
  }

  fun clearCustomQuestionError() {
    localState.update { it.copy(customQuestionError = null) }
  }

  fun saveCustomAnswer(
    questionId: String,
    answerValue: String,
  ) {
    val targetDate = selectedDateState.value
    localState.update {
      it.copy(
        draftCustomAnswers = it.draftCustomAnswers + (questionId to answerValue),
        explicitSaveBannerMessage = null,
        hasUnsavedChangesSinceExplicitSave = true,
      )
    }
    customAnswerSaveJobs.remove(questionId)?.cancel()
    customAnswerSaveJobs[questionId] =
      viewModelScope.launch {
        if (answerValue.isNotBlank()) {
          delay(150L)
        }
        val checkIn = ensureCheckInPersisted(targetDate)
        saveCustomAnswerUseCase(
          questionId = questionId,
          checkInId = checkIn.id,
          date = targetDate,
          answerValue = answerValue,
        )
        if (selectedDateState.value == targetDate) {
          localState.update {
            it.copy(draftCustomAnswers = it.draftCustomAnswers - questionId)
          }
        }
      }
  }

  fun setTopQuestionFromPrompt(
    questionText: String,
    onSuccess: () -> Unit = {},
  ) {
    viewModelScope.launch {
      when (val result = setTopQuestionUseCase(questionText)) {
        is TopQuestionSaveResult.Saved -> {
          localState.update {
            it.copy(
              topQuestionValidationError = null,
              topQuestionBannerMessage = "Saved as your active Top Question on Home.",
            )
          }
          onSuccess()
        }
        is TopQuestionSaveResult.ValidationError -> {
          localState.update {
            it.copy(
              topQuestionValidationError = result.reason,
              topQuestionBannerMessage = null,
            )
          }
        }
      }
    }
  }

  fun clearTopQuestionFeedback() {
    localState.update {
      it.copy(topQuestionBannerMessage = null, topQuestionValidationError = null)
    }
  }

  // ---- T20 Life Event Overflow Entry Point ----

  fun saveLifeEventFromOverflow(
    date: LocalDate,
    title: String,
    eventType: LifeEventType,
    note: String?,
    onSuccess: () -> Unit = {},
  ) {
    viewModelScope.launch {
      when (
        val result =
          saveLifeEventUseCase(
            date = date,
            title = title,
            eventType = eventType,
            note = note,
          )
      ) {
        is LongitudinalSaveResult.Saved -> {
          localState.update {
            it.copy(
              lifeEventValidationError = null,
              lifeEventBannerMessage = "Life event saved to Timeline.",
            )
          }
          onSuccess()
        }
        is LongitudinalSaveResult.ValidationError -> {
          localState.update {
            it.copy(
              lifeEventValidationError = result.reason,
              lifeEventBannerMessage = null,
            )
          }
        }
      }
    }
  }

  fun clearLifeEventFeedback() {
    localState.update {
      it.copy(lifeEventValidationError = null, lifeEventBannerMessage = null)
    }
  }

  // ---- ISSUE-004 Three-State Tracker Logging per Selected Date ----

  fun markTrackerTaken(trackerId: String) {
    setTrackerStatus(trackerId = trackerId, status = TrackerStatus.TAKEN)
  }

  fun setTrackerStatus(
    trackerId: String,
    status: TrackerStatus,
  ) {
    val targetDate = selectedDateState.value
    viewModelScope.launch {
      setTrackerStatusForDateUseCase(
        trackerId = trackerId,
        date = targetDate,
        status = status,
      )
    }
  }

  private suspend fun ensureCheckInPersisted(targetDate: LocalDate): CheckIn =
    checkInMutationMutex.withLock {
      val existing =
        getCheckInByDateUseCase(targetDate)?.also { lastPersistedCheckIns[targetDate] = it }
          ?: lastPersistedCheckIns[targetDate]
          ?: uiState.value.selectedCheckIn?.takeIf { it.date == targetDate }
      if (existing != null) {
        existing
      } else {
        val draft = newEmptyDraft(targetDate)
        val outcome = saveCheckInAndEvaluateRedFlagsUseCase(draft, localState.value.redFlagSymptoms)
        lastPersistedCheckIns[targetDate] = outcome.savedCheckIn
        if (selectedDateState.value == targetDate) {
          handleSaveOutcome(outcome = outcome, feedbackMessage = null)
        }
        outcome.savedCheckIn
      }
    }

  private fun updateAndSaveDraft(transform: (CheckIn) -> CheckIn) {
    persistAndEvaluate(localState.value.redFlagSymptoms, transform)
  }

  private fun persistAndEvaluate(
    symptoms: RedFlagSymptoms,
    transform: (CheckIn) -> CheckIn,
  ) {
    val targetDate = selectedDateState.value
    localState.update {
      it.copy(
        explicitSaveBannerMessage = null,
        hasUnsavedChangesSinceExplicitSave = true,
      )
    }
    val currentDraftFreeText = localState.value.draftFreeText
    val snapshotBase =
      lastPersistedCheckIns[targetDate]
        ?: uiState.value.selectedCheckIn?.takeIf { it.date == targetDate }
        ?: newEmptyDraft(targetDate)
    val snapshotUpdated =
      transform(snapshotBase).let { base ->
        if (currentDraftFreeText != null) {
          base.copy(freeTextNote = currentDraftFreeText.ifBlank { null })
        } else {
          base
        }
      }
    val immediateAssessment = redFlagEvaluator.evaluate(snapshotUpdated, symptoms)
    if (immediateAssessment.isTriggered) {
      maybeShowRedFlagAssessment(immediateAssessment)
    }

    viewModelScope.launch {
      persistAndEvaluateSuspend(targetDate, symptoms, transform = transform)
    }
  }

  private suspend fun persistAndEvaluateSuspend(
    targetDate: LocalDate,
    symptoms: RedFlagSymptoms,
    draftFreeTextOverride: String? = null,
    transform: (CheckIn) -> CheckIn,
  ) {
    checkInMutationMutex.withLock {
      val base =
        getCheckInByDateUseCase(targetDate)?.also { lastPersistedCheckIns[targetDate] = it }
          ?: lastPersistedCheckIns[targetDate]
          ?: uiState.value.selectedCheckIn?.takeIf { it.date == targetDate }
          ?: newEmptyDraft(targetDate)
      val draftText =
        draftFreeTextOverride
          ?: if (selectedDateState.value == targetDate) localState.value.draftFreeText else null
      val updated =
        transform(base).let { candidate ->
          if (draftText != null) {
            candidate.copy(freeTextNote = draftText.ifBlank { null })
          } else {
            candidate
          }
        }
      val prepared =
        updated.copy(
          date = targetDate,
          isPartial = CheckInPartialEvaluator.isPartial(updated),
          updatedAt = LocalDateTime.now(clock),
        )
      val outcome = saveCheckInAndEvaluateRedFlagsUseCase(prepared, symptoms)
      lastPersistedCheckIns[targetDate] = outcome.savedCheckIn
      if (selectedDateState.value == targetDate) {
        handleSaveOutcome(outcome = outcome, feedbackMessage = null)
      }
    }
  }

  private fun handleSaveOutcome(
    outcome: SaveCheckInOutcome,
    feedbackMessage: String?,
  ) {
    if (feedbackMessage != null) {
      localState.update { it.copy(feedbackBannerMessage = feedbackMessage) }
    }
    if (outcome.redFlagAssessment.isTriggered) {
      maybeShowRedFlagAssessment(outcome.redFlagAssessment)
    } else {
      localState.update { it.copy(activeRedFlagAssessment = null) }
    }
  }

  private fun maybeShowRedFlagAssessment(assessment: RedFlagAssessment) {
    val cases = assessment.matches.map { it.caseType }.toSet()
    localState.update { current ->
      val hasNewCase = !current.dismissedRedFlagCases.containsAll(cases)
      if (hasNewCase) {
        current.copy(activeRedFlagAssessment = assessment)
      } else {
        current
      }
    }
  }

  private fun newEmptyDraft(targetDate: LocalDate): CheckIn {
    val now = LocalDateTime.now(clock)
    return CheckIn(
      id = UUID.randomUUID().toString(),
      date = targetDate,
      source = CheckInSource.NORMAL,
      isPartial = true,
      createdAt = now,
      updatedAt = now,
    )
  }

  private fun restoreExpandedSections(serialized: String?): Set<Tier1BSection> {
    if (serialized.isNullOrBlank()) return emptySet()
    return serialized.split(",")
      .mapNotNull { token -> runCatching { Tier1BSection.valueOf(token) }.getOrNull() }
      .toSet()
  }

  companion object {
    private const val KEY_EXPANDED_SECTIONS = "expanded_tier1b_sections"
    private val SHORT_DATE_FORMATTER = DateTimeFormatter.ofPattern("d MMM")
    private val SAVE_TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm")
    val SUPPORTED_GI_OPTIONS = CheckInOptions.GI_SYMPTOMS
    val SUPPORTED_BLADDER_OPTIONS = CheckInOptions.BLADDER_SYMPTOMS
  }
}
