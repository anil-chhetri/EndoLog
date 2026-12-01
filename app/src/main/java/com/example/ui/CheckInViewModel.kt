package com.example.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.endolog.core.data.security.EncryptedAudioStorage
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
import com.endolog.core.domain.usecase.ObserveActiveCustomQuestionsUseCase
import com.endolog.core.domain.usecase.ObserveAppPreferencesUseCase
import com.endolog.core.domain.usecase.ObserveCheckInByDateUseCase
import com.endolog.core.domain.usecase.ObserveCustomAnswersUseCase
import com.endolog.core.domain.usecase.ObserveMostRecentCheckInUseCase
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
import com.endolog.core.domain.usecase.StartFlareBadDayCheckInUseCase
import com.example.audio.OnDeviceSpeechTranscriber
import com.example.audio.VoiceAudioPlayer
import com.example.audio.VoiceAudioRecorder
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID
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
  val todayCheckIn: CheckIn? = null,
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
)

private data class ObservedCheckInBundle(
  val todayEntry: CheckIn?,
  val hasYesterday: Boolean,
  val mostRecentEntry: CheckIn?,
  val visibilityState: VisibilityState?,
  val isFlareModeEnabled: Boolean,
)

private data class ObservedTier2Bundle(
  val voiceNotes: List<VoiceNote>,
  val customQuestions: List<CustomQuestion>,
  val customAnswers: List<CustomAnswer>,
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

  private val yesterdayDate: LocalDate
    get() = todayDate.minusDays(1)

  private val checkInMutationMutex = Mutex()
  private var lastPersistedTodayCheckIn: CheckIn? = null
  private var freeTextSaveJob: Job? = null
  private val customAnswerSaveJobs = mutableMapOf<String, Job>()
  private val transcriptionJobs = mutableMapOf<String, Job>()

  private val localState =
    MutableStateFlow(
      LocalCheckInState(
        expandedSections = restoreExpandedSections(savedStateHandle.get<String>(KEY_EXPANDED_SECTIONS)),
      ),
    )

  private val todayCheckInFlow = observeCheckInByDateUseCase(todayDate)

  private val observedBundle =
    combine(
      todayCheckInFlow,
      observeCheckInByDateUseCase(yesterdayDate),
      observeMostRecentCheckInUseCase(),
      observeVisibilityStateUseCase(),
      observeAppPreferencesUseCase(),
    ) { todayEntry, yesterdayEntry, mostRecentEntry, visibility, prefs ->
      if (todayEntry != null) {
        lastPersistedTodayCheckIn = todayEntry
      }
      ObservedCheckInBundle(
        todayEntry = todayEntry,
        hasYesterday = yesterdayEntry != null,
        mostRecentEntry = mostRecentEntry,
        visibilityState = visibility,
        isFlareModeEnabled = prefs.isFlareModeEnabled,
      )
    }

  private val observedVoiceNotesFlow =
    todayCheckInFlow.flatMapLatest { entry ->
      if (entry == null) flowOf(emptyList()) else observeVoiceNotesUseCase(entry.id)
    }

  private val observedCustomAnswersFlow =
    todayCheckInFlow.flatMapLatest { entry ->
      if (entry == null) flowOf(emptyList()) else observeCustomAnswersUseCase(entry.id)
    }

  private val observedTier2Bundle =
    combine(
      observedVoiceNotesFlow,
      observeActiveCustomQuestionsUseCase(),
      observedCustomAnswersFlow,
    ) { voiceNotes, customQuestions, customAnswers ->
      ObservedTier2Bundle(
        voiceNotes = voiceNotes,
        customQuestions = customQuestions,
        customAnswers = customAnswers,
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
      observedBundle,
      observedTier2Bundle,
      audioRuntimeBundle,
      localState,
    ) { bundle, tier2, audio, local ->
      val todayEntry = bundle.todayEntry
      val pain = todayEntry?.overallPain ?: 0
      val suggestFlare =
        pain >= 7 && !bundle.isFlareModeEnabled && !local.flareSuggestionDismissed
      val observedAssessment =
        if (todayEntry != null && todayEntry.redFlagTriggered && todayEntry.redFlagDismissedAt == null) {
          redFlagEvaluator.evaluate(todayEntry, local.redFlagSymptoms)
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
        RotatingPromptProvider.findById(local.selectedPromptId ?: todayEntry?.rotatingPromptId)
          ?: RotatingPromptProvider.promptForDate(todayDate)
      val effectiveFreeText = local.draftFreeText ?: todayEntry?.freeTextNote.orEmpty()
      val confirmedTags = todayEntry?.confirmedTags.orEmpty()
      val completedTranscripts =
        tier2.voiceNotes
          .filter { it.transcriptStatus == TranscriptStatus.DONE }
          .mapNotNull { it.transcript }
      val suggestedTags =
        AutoTagExtractor.suggestTags(
          freeTextNote = effectiveFreeText,
          transcripts = completedTranscripts,
          confirmedTags = confirmedTags,
          dismissedTags = local.dismissedTags,
        )
      val mergedCustomAnswers =
        buildMap {
          tier2.customAnswers.forEach { put(it.questionId, it.answerValue) }
          putAll(local.draftCustomAnswers)
        }

      CheckInUiState(
        todayDate = todayDate,
        todayCheckIn = todayEntry,
        hasYesterdayCheckIn = bundle.hasYesterday,
        lastLoggedLabel = LastLoggedFormatter.format(bundle.mostRecentEntry?.date, todayDate),
        visibilityState = bundle.visibilityState,
        isFlareModeEnabled = bundle.isFlareModeEnabled,
        shouldSuggestFlareMode = suggestFlare,
        expandedSections = local.expandedSections,
        redFlagSymptoms = local.redFlagSymptoms,
        activeRedFlagAssessment = effectiveAssessment,
        emergencyGuidanceConfig = emergencyGuidanceConfig,
        feedbackBannerMessage = local.feedbackBannerMessage,
        voiceNotes = tier2.voiceNotes,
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
    viewModelScope.launch {
      when (val result = applySameAsYesterdayUseCase(todayDate, localState.value.redFlagSymptoms)) {
        SameAsYesterdayOutcome.NoYesterdayEntry -> {
          localState.update {
            it.copy(feedbackBannerMessage = "No entry recorded for yesterday to copy.")
          }
        }
        is SameAsYesterdayOutcome.Applied -> {
          lastPersistedTodayCheckIn = result.outcome.savedCheckIn
          handleSaveOutcome(
            outcome = result.outcome,
            feedbackMessage = "Copied non-empty fields from yesterday into today's entry.",
          )
        }
      }
    }
  }

  fun logBadDay() {
    viewModelScope.launch {
      val outcome =
        startFlareBadDayCheckInUseCase(
          targetDate = todayDate,
          redFlagSymptoms = localState.value.redFlagSymptoms,
        )
      lastPersistedTodayCheckIn = outcome.savedCheckIn
      handleSaveOutcome(outcome = outcome, feedbackMessage = null)
    }
  }

  fun dismissRedFlagPrompt() {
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
    viewModelScope.launch { dismissRedFlagPromptUseCase(todayDate) }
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
    viewModelScope.launch {
      val checkIn = ensureTodayCheckInPersisted()
      val encryptedFileName =
        withContext(appDispatchers.io) {
          encryptedAudioStorage.saveEncryptedAudio(recorded.pcmBytes)
        }
      val pendingNote =
        saveVoiceNoteUseCase.createPendingNote(
          checkInId = checkIn.id,
          date = todayDate,
          encryptedAudioFileName = encryptedFileName,
          durationSeconds = recorded.durationSeconds,
        )
      localState.update {
        it.copy(voiceFeedbackMessage = "Encrypted voice note saved. Running offline transcription...")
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
    localState.update { it.copy(draftFreeText = newText) }
    freeTextSaveJob?.cancel()
    freeTextSaveJob =
      viewModelScope.launch {
        delay(250L)
        persistFreeTextNow(newText)
      }
  }

  fun flushFreeTextNote() {
    val pendingText = localState.value.draftFreeText ?: return
    freeTextSaveJob?.cancel()
    viewModelScope.launch {
      persistFreeTextNow(pendingText)
    }
  }

  private suspend fun persistFreeTextNow(text: String) {
    val prompt = uiState.value.activePrompt
    persistAndEvaluateSuspend(localState.value.redFlagSymptoms) { base ->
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
    localState.update {
      it.copy(draftCustomAnswers = it.draftCustomAnswers + (questionId to answerValue))
    }
    customAnswerSaveJobs.remove(questionId)?.cancel()
    customAnswerSaveJobs[questionId] =
      viewModelScope.launch {
        if (answerValue.isNotBlank()) {
          delay(150L)
        }
        val checkIn = ensureTodayCheckInPersisted()
        saveCustomAnswerUseCase(
          questionId = questionId,
          checkInId = checkIn.id,
          date = todayDate,
          answerValue = answerValue,
        )
        localState.update {
          it.copy(draftCustomAnswers = it.draftCustomAnswers - questionId)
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

  private suspend fun ensureTodayCheckInPersisted(): CheckIn =
    checkInMutationMutex.withLock {
      val existing =
        uiState.value.todayCheckIn ?: lastPersistedTodayCheckIn?.takeIf { it.date == todayDate }
      if (existing != null) {
        existing
      } else {
        val draft = newEmptyDraft()
        val outcome = saveCheckInAndEvaluateRedFlagsUseCase(draft, localState.value.redFlagSymptoms)
        lastPersistedTodayCheckIn = outcome.savedCheckIn
        handleSaveOutcome(outcome = outcome, feedbackMessage = null)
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
    val currentDraftFreeText = localState.value.draftFreeText
    val snapshotBase = uiState.value.todayCheckIn ?: lastPersistedTodayCheckIn ?: newEmptyDraft()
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
      persistAndEvaluateSuspend(symptoms, transform)
    }
  }

  private suspend fun persistAndEvaluateSuspend(
    symptoms: RedFlagSymptoms,
    transform: (CheckIn) -> CheckIn,
  ) {
    checkInMutationMutex.withLock {
      val base =
        uiState.value.todayCheckIn ?: lastPersistedTodayCheckIn?.takeIf { it.date == todayDate }
          ?: newEmptyDraft()
      val draftText = localState.value.draftFreeText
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
          isPartial = CheckInPartialEvaluator.isPartial(updated),
          updatedAt = LocalDateTime.now(clock),
        )
      val outcome = saveCheckInAndEvaluateRedFlagsUseCase(prepared, symptoms)
      lastPersistedTodayCheckIn = outcome.savedCheckIn
      handleSaveOutcome(outcome = outcome, feedbackMessage = null)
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

  private fun newEmptyDraft(): CheckIn {
    val now = LocalDateTime.now(clock)
    return CheckIn(
      id = UUID.randomUUID().toString(),
      date = todayDate,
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
    val SUPPORTED_GI_OPTIONS = CheckInOptions.GI_SYMPTOMS
    val SUPPORTED_BLADDER_OPTIONS = CheckInOptions.BLADDER_SYMPTOMS
  }
}
