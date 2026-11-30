package com.example.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.endolog.core.domain.checkin.CheckInOptions
import com.endolog.core.domain.checkin.CheckInPartialEvaluator
import com.endolog.core.domain.checkin.LastLoggedFormatter
import com.endolog.core.domain.config.EmergencyGuidanceConfig
import com.endolog.core.domain.model.BleedingLevel
import com.endolog.core.domain.model.CheckIn
import com.endolog.core.domain.model.CheckInSource
import com.endolog.core.domain.model.FunctionImpact
import com.endolog.core.domain.model.PainPattern
import com.endolog.core.domain.redflag.RedFlagAssessment
import com.endolog.core.domain.redflag.RedFlagCase
import com.endolog.core.domain.redflag.RedFlagEvaluator
import com.endolog.core.domain.redflag.RedFlagSymptoms
import com.endolog.core.domain.state.VisibilityState
import com.endolog.core.domain.usecase.ApplySameAsYesterdayUseCase
import com.endolog.core.domain.usecase.DismissRedFlagPromptUseCase
import com.endolog.core.domain.usecase.ObserveAppPreferencesUseCase
import com.endolog.core.domain.usecase.ObserveCheckInByDateUseCase
import com.endolog.core.domain.usecase.ObserveMostRecentCheckInUseCase
import com.endolog.core.domain.usecase.ObserveVisibilityStateUseCase
import com.endolog.core.domain.usecase.SameAsYesterdayOutcome
import com.endolog.core.domain.usecase.SaveCheckInAndEvaluateRedFlagsUseCase
import com.endolog.core.domain.usecase.SetFlareModeUseCase
import com.endolog.core.domain.usecase.StartFlareBadDayCheckInUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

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
)

private data class LocalCheckInState(
  val expandedSections: Set<Tier1BSection> = emptySet(),
  val redFlagSymptoms: RedFlagSymptoms = RedFlagSymptoms(),
  val activeRedFlagAssessment: RedFlagAssessment? = null,
  val dismissedRedFlagCases: Set<RedFlagCase> = emptySet(),
  val flareSuggestionDismissed: Boolean = false,
  val feedbackBannerMessage: String? = null,
)

@HiltViewModel
class CheckInViewModel @Inject constructor(
  observeCheckInByDateUseCase: ObserveCheckInByDateUseCase,
  observeMostRecentCheckInUseCase: ObserveMostRecentCheckInUseCase,
  observeVisibilityStateUseCase: ObserveVisibilityStateUseCase,
  observeAppPreferencesUseCase: ObserveAppPreferencesUseCase,
  private val saveCheckInAndEvaluateRedFlagsUseCase: SaveCheckInAndEvaluateRedFlagsUseCase,
  private val applySameAsYesterdayUseCase: ApplySameAsYesterdayUseCase,
  private val startFlareBadDayCheckInUseCase: StartFlareBadDayCheckInUseCase,
  private val dismissRedFlagPromptUseCase: DismissRedFlagPromptUseCase,
  private val setFlareModeUseCase: SetFlareModeUseCase,
  private val redFlagEvaluator: RedFlagEvaluator,
  private val emergencyGuidanceConfig: EmergencyGuidanceConfig,
  private val clock: Clock,
  private val savedStateHandle: SavedStateHandle,
) : ViewModel() {

  private val todayDate: LocalDate
    get() = LocalDate.now(clock)

  private val yesterdayDate: LocalDate
    get() = todayDate.minusDays(1)

  private val localState =
    MutableStateFlow(
      LocalCheckInState(
        expandedSections = restoreExpandedSections(savedStateHandle.get<String>(KEY_EXPANDED_SECTIONS)),
      ),
    )

  private val observedBundle =
    combine(
      observeCheckInByDateUseCase(todayDate),
      observeCheckInByDateUseCase(yesterdayDate),
      observeMostRecentCheckInUseCase(),
      observeVisibilityStateUseCase(),
      observeAppPreferencesUseCase(),
    ) { todayEntry, yesterdayEntry, mostRecentEntry, visibility, prefs ->
      ObservedCheckInBundle(
        todayEntry = todayEntry,
        hasYesterday = yesterdayEntry != null,
        mostRecentEntry = mostRecentEntry,
        visibilityState = visibility,
        isFlareModeEnabled = prefs.isFlareModeEnabled,
      )
    }

  val uiState: StateFlow<CheckInUiState> =
    combine(observedBundle, localState) { bundle, local ->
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
      )
    }.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5_000),
      initialValue =
        CheckInUiState(
          todayDate = todayDate,
          expandedSections = localState.value.expandedSections,
          emergencyGuidanceConfig = emergencyGuidanceConfig,
        ),
    )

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
    updateAndSaveDraft { base ->
      base.copy(overallPain = clamped)
    }
  }

  fun togglePainLocation(location: String) {
    updateAndSaveDraft { base ->
      val nextLocations =
        if (location in base.painLocations) {
          base.painLocations - location
        } else {
          base.painLocations + location
        }
      base.copy(painLocations = nextLocations)
    }
  }

  fun selectFunctionImpact(impact: FunctionImpact) {
    updateAndSaveDraft { base ->
      val nextImpact = if (base.functionImpact == impact) null else impact
      base.copy(functionImpact = nextImpact)
    }
  }

  fun selectGoodDay(goodDay: Boolean) {
    updateAndSaveDraft { base ->
      base.copy(goodDay = goodDay)
    }
  }

  fun togglePainQuality(quality: String) {
    updateAndSaveDraft { base ->
      val next =
        if (quality in base.painQuality) {
          base.painQuality - quality
        } else {
          base.painQuality + quality
        }
      base.copy(painQuality = next)
    }
  }

  fun selectPainPattern(pattern: PainPattern) {
    updateAndSaveDraft { base ->
      val next = if (base.painPattern == pattern) null else pattern
      base.copy(painPattern = next)
    }
  }

  fun selectFatigue(score: Int) {
    val clamped = score.coerceIn(0, 10)
    updateAndSaveDraft { base ->
      base.copy(fatigue = clamped)
    }
  }

  fun selectBrainFog(hasBrainFog: Boolean) {
    updateAndSaveDraft { base ->
      base.copy(brainFog = if (base.brainFog == hasBrainFog) null else hasBrainFog)
    }
  }

  fun selectBleeding(level: BleedingLevel) {
    updateAndSaveDraft { base ->
      val next = if (base.bleeding == level) null else level
      base.copy(bleeding = next)
    }
  }

  fun toggleGiSymptom(symptom: String) {
    updateAndSaveDraft { base ->
      val next =
        if (symptom in base.giSymptoms) {
          base.giSymptoms - symptom
        } else {
          base.giSymptoms + symptom
        }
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
    updateAndSaveDraft { base ->
      base.copy(sleepQuality = clamped)
    }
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

    val base = uiState.value.todayCheckIn ?: newEmptyDraft()
    persistAndEvaluate(base, updatedSymptoms)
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
      handleSaveOutcome(
        outcome = outcome,
        feedbackMessage = null,
      )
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
    viewModelScope.launch {
      dismissRedFlagPromptUseCase(todayDate)
    }
  }

  fun acceptFlareSuggestion() {
    localState.update { it.copy(flareSuggestionDismissed = true) }
    viewModelScope.launch {
      setFlareModeUseCase(true)
    }
  }

  fun dismissFlareSuggestion() {
    localState.update { it.copy(flareSuggestionDismissed = true) }
  }

  fun clearFeedbackBanner() {
    localState.update { it.copy(feedbackBannerMessage = null) }
  }

  private fun updateAndSaveDraft(transform: (CheckIn) -> CheckIn) {
    val base = uiState.value.todayCheckIn ?: newEmptyDraft()
    val updated = transform(base)
    val prepared =
      updated.copy(
        isPartial = CheckInPartialEvaluator.isPartial(updated),
        updatedAt = LocalDateTime.now(clock),
      )
    persistAndEvaluate(prepared, localState.value.redFlagSymptoms)
  }

  private fun persistAndEvaluate(
    draft: CheckIn,
    symptoms: RedFlagSymptoms,
  ) {
    // Run pure evaluator immediately so UI responsiveness is instant while Room saves asynchronously.
    val immediateAssessment = redFlagEvaluator.evaluate(draft, symptoms)
    viewModelScope.launch {
      val outcome = saveCheckInAndEvaluateRedFlagsUseCase(draft, symptoms)
      handleSaveOutcome(outcome = outcome, feedbackMessage = null)
    }
    if (immediateAssessment.isTriggered) {
      maybeShowRedFlagAssessment(immediateAssessment)
    }
  }

  private fun handleSaveOutcome(
    outcome: com.endolog.core.domain.usecase.SaveCheckInOutcome,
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

  private data class ObservedCheckInBundle(
    val todayEntry: CheckIn?,
    val hasYesterday: Boolean,
    val mostRecentEntry: CheckIn?,
    val visibilityState: VisibilityState?,
    val isFlareModeEnabled: Boolean,
  )

  companion object {
    private const val KEY_EXPANDED_SECTIONS = "expanded_tier1b_sections"
    val SUPPORTED_GI_OPTIONS = CheckInOptions.GI_SYMPTOMS
    val SUPPORTED_BLADDER_OPTIONS = CheckInOptions.BLADDER_SYMPTOMS
  }
}
