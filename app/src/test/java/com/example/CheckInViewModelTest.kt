package com.example

import androidx.lifecycle.SavedStateHandle
import com.endolog.core.domain.config.EmergencyGuidanceConfig
import com.endolog.core.domain.model.AppPreferences
import com.endolog.core.domain.model.BleedingLevel
import com.endolog.core.domain.model.CheckIn
import com.endolog.core.domain.model.CheckInSource
import com.endolog.core.domain.model.DatabaseDiagnostics
import com.endolog.core.domain.model.FertilityStatus
import com.endolog.core.domain.model.FunctionImpact
import com.endolog.core.domain.model.LifeEventType
import com.endolog.core.domain.model.OnboardingStatePreset
import com.endolog.core.domain.model.Profile
import com.endolog.core.domain.model.TrackerItem
import com.endolog.core.domain.model.TrackerLog
import com.endolog.core.domain.model.TrackerStatus
import com.endolog.core.domain.model.Treatment
import com.endolog.core.data.security.EncryptedAudioStorage
import com.endolog.core.domain.model.CustomAnswerType
import com.endolog.core.domain.model.TranscriptStatus
import com.endolog.core.domain.redflag.RedFlagCase
import com.endolog.core.domain.redflag.RedFlagEvaluator
import com.endolog.core.domain.repository.AppPreferencesRepository
import com.endolog.core.domain.repository.ClinicalDataRepository
import com.endolog.core.domain.repository.ProfileRepository
import com.endolog.core.domain.repository.TrackerRepository
import com.endolog.core.domain.state.StateResolver
import com.endolog.core.domain.tier2.RotatingPromptProvider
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
import com.endolog.core.domain.usecase.SaveCheckInAndEvaluateRedFlagsUseCase
import com.endolog.core.domain.usecase.SaveCustomAnswerUseCase
import com.endolog.core.domain.usecase.SaveLifeEventUseCase
import com.endolog.core.domain.usecase.SaveVoiceNoteUseCase
import com.endolog.core.domain.usecase.SetFlareModeUseCase
import com.endolog.core.domain.usecase.SetTopQuestionUseCase
import com.endolog.core.domain.usecase.SetTrackerStatusForDateUseCase
import com.endolog.core.domain.usecase.StartFlareBadDayCheckInUseCase
import com.example.audio.RecordedAudio
import com.example.ui.CheckInViewModel
import com.example.ui.Tier1BSection
import java.io.File
import java.time.Clock
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneOffset
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

@OptIn(ExperimentalCoroutinesApi::class)
class CheckInViewModelTest {

  @get:Rule
  val tempFolder = TemporaryFolder()

  private val testDispatcher = StandardTestDispatcher()
  private val fixedClock = Clock.fixed(Instant.parse("2026-11-30T10:00:00Z"), ZoneOffset.UTC)
  private val today = LocalDate.now(fixedClock)
  private val yesterday = today.minusDays(1)
  private val now = LocalDateTime.now(fixedClock)

  @Before
  fun setUp() {
    Dispatchers.setMain(testDispatcher)
  }

  @After
  fun tearDown() {
    Dispatchers.resetMain()
  }

  private fun createViewModel(
    clinicalRepo: FakeClinicalRepo,
    prefsRepo: FakePrefsRepo,
    profileRepo: FakeProfileRepo,
    tier2Repo: FakeTier2Repository = FakeTier2Repository(fixedClock),
    longitudinalRepo: FakeLongitudinalRepository = FakeLongitudinalRepository(fixedClock),
    trackerRepo: FakeTrackerRepo = FakeTrackerRepo(),
    audioStorage: EncryptedAudioStorage =
      EncryptedAudioStorage(
        audioDirectoryProvider = { tempFolder.root },
        masterKeyCipher = JvmTestMasterKeyCipher(),
      ),
    recorder: JvmFakeVoiceRecorder = JvmFakeVoiceRecorder(),
    player: JvmFakeVoicePlayer = JvmFakeVoicePlayer(),
    transcriber: JvmFakeSpeechTranscriber = JvmFakeSpeechTranscriber(),
    savedStateHandle: SavedStateHandle = SavedStateHandle(),
  ): CheckInViewModel {
    val redFlagEvaluator = RedFlagEvaluator()
    val saveUseCase = SaveCheckInAndEvaluateRedFlagsUseCase(clinicalRepo, redFlagEvaluator, fixedClock)
    val dispatchers =
      AppDispatchers(
        io = testDispatcher,
        default = testDispatcher,
        main = testDispatcher,
      )
    return CheckInViewModel(
      observeCheckInByDateUseCase = ObserveCheckInByDateUseCase(clinicalRepo),
      getCheckInByDateUseCase = GetCheckInByDateUseCase(clinicalRepo),
      observeAllCheckInsUseCase = ObserveAllCheckInsUseCase(clinicalRepo),
      observeMostRecentCheckInUseCase = ObserveMostRecentCheckInUseCase(clinicalRepo),
      observeVisibilityStateUseCase = ObserveVisibilityStateUseCase(profileRepo, StateResolver()),
      observeAppPreferencesUseCase = ObserveAppPreferencesUseCase(prefsRepo),
      observeVoiceNotesUseCase = ObserveVoiceNotesUseCase(tier2Repo),
      saveVoiceNoteUseCase = SaveVoiceNoteUseCase(tier2Repo, fixedClock),
      deleteVoiceNoteUseCase = DeleteVoiceNoteUseCase(tier2Repo),
      observeActiveCustomQuestionsUseCase = ObserveActiveCustomQuestionsUseCase(tier2Repo),
      addCustomQuestionUseCase = AddCustomQuestionUseCase(tier2Repo),
      deactivateCustomQuestionUseCase = DeactivateCustomQuestionUseCase(tier2Repo),
      observeCustomAnswersUseCase = ObserveCustomAnswersUseCase(tier2Repo),
      saveCustomAnswerUseCase = SaveCustomAnswerUseCase(tier2Repo),
      setTopQuestionUseCase = SetTopQuestionUseCase(tier2Repo),
      saveLifeEventUseCase = SaveLifeEventUseCase(longitudinalRepo),
      observeTrackersForDateUseCase = ObserveTrackersForDateUseCase(trackerRepo, fixedClock),
      setTrackerStatusForDateUseCase = SetTrackerStatusForDateUseCase(trackerRepo, fixedClock),
      encryptedAudioStorage = audioStorage,
      voiceAudioRecorder = recorder,
      voiceAudioPlayer = player,
      onDeviceSpeechTranscriber = transcriber,
      saveCheckInAndEvaluateRedFlagsUseCase = saveUseCase,
      applySameAsYesterdayUseCase = ApplySameAsYesterdayUseCase(clinicalRepo, saveUseCase, fixedClock),
      startFlareBadDayCheckInUseCase = StartFlareBadDayCheckInUseCase(clinicalRepo, saveUseCase, fixedClock),
      dismissRedFlagPromptUseCase = DismissRedFlagPromptUseCase(clinicalRepo, fixedClock),
      setFlareModeUseCase = SetFlareModeUseCase(prefsRepo),
      redFlagEvaluator = redFlagEvaluator,
      emergencyGuidanceConfig = EmergencyGuidanceConfig.ukDefault(),
      appDispatchers = dispatchers,
      clock = fixedClock,
      savedStateHandle = savedStateHandle,
    )
  }

  @Test
  fun tier1aImmediatePartialSave_sameAsYesterdayFillEmptyOnly_andFlareSuggestionBehavior() = runTest {
    val clinicalRepo = FakeClinicalRepo()
    val prefsRepo = FakePrefsRepo()
    val profileRepo = FakeProfileRepo(OnboardingStatePreset.STANDARD_CYCLIC)
    val vm = createViewModel(clinicalRepo, prefsRepo, profileRepo)

    val collectJob = launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect() }
    advanceUntilIdle()

    // Seed yesterday check-in
    clinicalRepo.upsertCheckIn(
      CheckIn(
        id = "yday",
        date = yesterday,
        overallPain = 5,
        painLocations = listOf("Pelvis"),
        functionImpact = FunctionImpact.LIMITED_HOME,
        goodDay = false,
        fatigue = 6,
        bleeding = BleedingLevel.LIGHT,
        createdAt = now.minusDays(1),
        updatedAt = now.minusDays(1),
      ),
    )
    advanceUntilIdle()
    assertTrue(vm.uiState.value.hasYesterdayCheckIn)

    // User taps Pain = 8 today -> immediately saved partial, suggests Flare without auto-switching!
    vm.selectOverallPain(8)
    advanceUntilIdle()
    val afterPain = vm.uiState.value
    assertEquals(8, afterPain.selectedCheckIn?.overallPain)
    assertTrue(afterPain.selectedCheckIn?.isPartial == true)
    assertTrue(afterPain.shouldSuggestFlareMode)
    assertFalse(afterPain.isFlareModeEnabled)

    // User dismisses Flare suggestion once -> stays dismissed
    vm.dismissFlareSuggestion()
    advanceUntilIdle()
    assertFalse(vm.uiState.value.shouldSuggestFlareMode)

    // Tapping "Same as yesterday" fills ONLY empty fields, keeping today's Pain = 8
    vm.applySameAsYesterday()
    advanceUntilIdle()
    val afterYesterdayCopy = vm.uiState.value.selectedCheckIn!!
    assertEquals(8, afterYesterdayCopy.overallPain)
    assertEquals(listOf("Pelvis"), afterYesterdayCopy.painLocations)
    assertEquals(FunctionImpact.LIMITED_HOME, afterYesterdayCopy.functionImpact)
    assertEquals(false, afterYesterdayCopy.goodDay)
    assertEquals(6, afterYesterdayCopy.fatigue)
    assertFalse(afterYesterdayCopy.isPartial)

    // Toggling Tier 1B section stores expanded state in SavedStateHandle
    vm.toggleSection(Tier1BSection.BLEEDING)
    advanceUntilIdle()
    assertTrue(Tier1BSection.BLEEDING in vm.uiState.value.expandedSections)

    collectJob.cancel()
  }

  @Test
  fun redFlagTriggerOnFlareQuick_savesFirst_andDismissKeepsEntryWithoutRetriggeringSameCase() = runTest {
    val clinicalRepo = FakeClinicalRepo()
    val prefsRepo = FakePrefsRepo()
    val profileRepo = FakeProfileRepo(OnboardingStatePreset.POST_HYSTERECTOMY)
    val vm = createViewModel(clinicalRepo, prefsRepo, profileRepo)

    val collectJob = launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect() }
    advanceUntilIdle()

    // Post-hysterectomy hides bleeding tracking via StateResolver
    assertEquals(false, vm.uiState.value.visibilityState?.showBleedingTracking)

    // Log a bad day -> pain 7, FLARE_QUICK
    vm.logBadDay()
    advanceUntilIdle()
    assertEquals(CheckInSource.FLARE_QUICK, vm.uiState.value.selectedCheckIn?.source)
    assertNull(vm.uiState.value.activeRedFlagAssessment)

    // User toggles Fever -> pain 7 + Fever triggers FEVER_WITH_PELVIC_PAIN
    vm.toggleRedFlagSymptom(null, null, true, null, null, null)
    advanceUntilIdle()
    val assessment = vm.uiState.value.activeRedFlagAssessment
    assertNotNull(assessment)
    assertEquals(listOf(RedFlagCase.FEVER_WITH_PELVIC_PAIN), assessment!!.matches.map { it.caseType })

    // Saved entry exists with redFlagTriggered = true
    assertTrue(clinicalRepo.getCheckInByDate(today)!!.redFlagTriggered)

    // Dismissing preserves saved check-in & writes redFlagDismissedAt
    vm.dismissRedFlagPrompt()
    advanceUntilIdle()
    assertNull(vm.uiState.value.activeRedFlagAssessment)
    val afterDismiss = clinicalRepo.getCheckInByDate(today)!!
    assertNotNull(afterDismiss.redFlagDismissedAt)
    assertEquals(7, afterDismiss.overallPain)

    // Editing another field does NOT annoyingly re-pop same dismissed fever warning
    vm.selectFatigue(6)
    advanceUntilIdle()
    assertNull(vm.uiState.value.activeRedFlagAssessment)

    // New red-flag symptom (Fainting) DOES pop urgent care prompt again
    vm.toggleRedFlagSymptom(null, true, null, null, null, null)
    advanceUntilIdle()
    assertNotNull(vm.uiState.value.activeRedFlagAssessment)

    collectJob.cancel()
  }

  @Test
  fun tier2_voiceNoteEncryptionAndTranscription_promptsAndUserConfirmedTags_andCustomQuestionLimits() = runTest {
    val clinicalRepo = FakeClinicalRepo()
    val prefsRepo = FakePrefsRepo()
    val profileRepo = FakeProfileRepo(OnboardingStatePreset.STANDARD_CYCLIC)
    val audioStorage =
      EncryptedAudioStorage(
        audioDirectoryProvider = { tempFolder.root },
        masterKeyCipher = JvmTestMasterKeyCipher(),
      )
    val tier2Repo =
      FakeTier2Repository(fixedClock) { fileName ->
        audioStorage.deleteAudioFile(fileName)
      }
    val recorder = JvmFakeVoiceRecorder().apply {
      nextAudio = RecordedAudio("VOICE_BYTES_72S".encodeToByteArray(), durationSeconds = 72)
    }
    val player = JvmFakeVoicePlayer()
    val transcriber = JvmFakeSpeechTranscriber().apply {
      nextResult = VoiceTranscriptResult.Done("Pelvic cramping eased with heat pad")
    }

    val vm =
      createViewModel(
        clinicalRepo = clinicalRepo,
        prefsRepo = prefsRepo,
        profileRepo = profileRepo,
        tier2Repo = tier2Repo,
        audioStorage = audioStorage,
        recorder = recorder,
        player = player,
        transcriber = transcriber,
      )

    val collectJob = launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect() }
    advanceUntilIdle()

    // 1. Voice recording > 60s saves encrypted audio + DONE transcript -> tags appear ONLY as suggestions
    vm.startVoiceRecording()
    advanceUntilIdle()
    assertTrue(vm.uiState.value.isRecordingVoice)
    assertEquals(72, vm.uiState.value.recordingElapsedSeconds)

    vm.stopAndSaveVoiceRecording()
    advanceUntilIdle()
    assertFalse(vm.uiState.value.isRecordingVoice)
    assertEquals(1, vm.uiState.value.voiceNotes.size)
    val savedNote = vm.uiState.value.voiceNotes.first()
    assertEquals(72, savedNote.durationSeconds)
    assertEquals(TranscriptStatus.DONE, savedNote.transcriptStatus)
    assertTrue(File(tempFolder.root, savedNote.encryptedAudioFileName).exists())

    // Playback decrypts audio cleanly
    vm.playOrStopVoiceNote(savedNote)
    advanceUntilIdle()
    assertEquals(savedNote.id, vm.uiState.value.playingVoiceNoteId)
    assertEquals("VOICE_BYTES_72S", player.lastPlayedBytes?.decodeToString())

    // Auto-tags suggested from voice transcript MUST NOT be auto-applied to CheckIn.confirmedTags
    assertTrue(vm.uiState.value.suggestedTags.any { it.label == "Heat pad" })
    assertTrue(vm.uiState.value.confirmedTags.isEmpty())

    // Explicit user confirm saves tag; remove removes it
    vm.confirmSuggestedTag("Heat pad")
    advanceUntilIdle()
    assertEquals(listOf("Heat pad"), vm.uiState.value.confirmedTags)
    assertTrue(vm.uiState.value.suggestedTags.none { it.label == "Heat pad" })

    vm.removeConfirmedTag("Heat pad")
    advanceUntilIdle()
    assertTrue(vm.uiState.value.confirmedTags.isEmpty())

    // Transcription failure falls back cleanly and keeps encrypted audio
    transcriber.nextResult = VoiceTranscriptResult.Unavailable
    vm.startVoiceRecording()
    vm.stopAndSaveVoiceRecording()
    advanceUntilIdle()
    assertEquals(2, vm.uiState.value.voiceNotes.size)
    assertTrue(vm.uiState.value.voiceNotes.any { it.transcriptStatus == TranscriptStatus.FAILED })

    // Deleting a voice note removes DB row AND encrypted file from disk
    vm.deleteVoiceNote(savedNote.id)
    advanceUntilIdle()
    assertFalse(File(tempFolder.root, savedNote.encryptedAudioFileName).exists())

    // 2. Rotating prompts rotate across 5 and support Set as Top Question on PROMPT_REMEMBER_ID
    var safetyCount = 0
    while (vm.uiState.value.activePrompt.id != RotatingPromptProvider.PROMPT_REMEMBER_ID && safetyCount < 10) {
      vm.rotatePrompt()
      advanceUntilIdle()
      safetyCount++
    }
    assertEquals(RotatingPromptProvider.PROMPT_REMEMBER_ID, vm.uiState.value.activePrompt.id)
    vm.setTopQuestionFromPrompt("Ask about pelvic floor physio referral")
    advanceUntilIdle()
    assertEquals(
      "Ask about pelvic floor physio referral",
      tier2Repo.observeActiveTopQuestion().first()?.questionText,
    )

    // 3. Custom pinned questions enforce max 3 and persist answers
    vm.pinCustomQuestion("Magnesium taken", CustomAnswerType.YES_NO)
    vm.pinCustomQuestion("Pelvic floor exercises", CustomAnswerType.YES_NO)
    vm.pinCustomQuestion("Pain during intimacy", CustomAnswerType.SCALE_0_10)
    advanceUntilIdle()
    assertEquals(3, vm.uiState.value.activeCustomQuestions.size)

    vm.pinCustomQuestion("4th extra question", CustomAnswerType.SHORT_TEXT)
    advanceUntilIdle()
    assertNotNull(vm.uiState.value.customQuestionError)
    assertEquals(3, vm.uiState.value.activeCustomQuestions.size)

    val q1Id = vm.uiState.value.activeCustomQuestions.first().id
    vm.saveCustomAnswer(q1Id, "Yes")
    advanceUntilIdle()
    assertEquals("Yes", vm.uiState.value.customAnswers[q1Id])

    collectJob.cancel()
  }

  @Test
  fun saveLifeEventFromOverflow_validatesMax120Chars_andSavesValidEvent() = runTest {
    val longitudinalRepo = FakeLongitudinalRepository(fixedClock)
    val vm =
      createViewModel(
        clinicalRepo = FakeClinicalRepo(),
        prefsRepo = FakePrefsRepo(),
        profileRepo = FakeProfileRepo(OnboardingStatePreset.STANDARD_CYCLIC),
        longitudinalRepo = longitudinalRepo,
      )
    val collectJob = launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect() }
    advanceUntilIdle()

    vm.saveLifeEventFromOverflow(
      date = today,
      title = "x".repeat(121),
      eventType = LifeEventType.WORK,
      note = null,
    )
    advanceUntilIdle()
    assertNotNull(vm.uiState.value.lifeEventValidationError)
    assertTrue(longitudinalRepo.observeLifeEvents().first().isEmpty())

    var savedCallbackRan = false
    vm.saveLifeEventFromOverflow(
      date = today,
      title = "Long work conference trip",
      eventType = LifeEventType.TRAVEL,
      note = "Lots of walking",
      onSuccess = { savedCallbackRan = true },
    )
    advanceUntilIdle()
    assertTrue(savedCallbackRan)
    assertNull(vm.uiState.value.lifeEventValidationError)
    assertEquals(1, longitudinalRepo.observeLifeEvents().first().size)

    collectJob.cancel()
  }

  @Test
  fun calendarSelection_defaultsToToday_savesPerDate_flushesDraftsOnSwitch_andGuardsFutureDates() = runTest {
    val clinicalRepo = FakeClinicalRepo()
    val prefsRepo = FakePrefsRepo()
    val profileRepo = FakeProfileRepo(OnboardingStatePreset.STANDARD_CYCLIC)
    val vm = createViewModel(clinicalRepo, prefsRepo, profileRepo)

    val collectJob = launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect() }
    advanceUntilIdle()

    // Defaults to today with visible check-in window
    assertEquals(today, vm.uiState.value.selectedDate)
    assertEquals(YearMonth.from(today), vm.uiState.value.visibleMonth)
    assertTrue(vm.uiState.value.isCheckInWindowVisible)

    // Future date selection is ignored
    vm.selectDate(today.plusDays(1))
    advanceUntilIdle()
    assertEquals(today, vm.uiState.value.selectedDate)

    // Seed two days earlier (Nov 28) so Nov 29 can copy from Nov 28
    val twoDaysAgo = today.minusDays(2)
    val threeDaysAgo = today.minusDays(3)
    clinicalRepo.upsertCheckIn(
      CheckIn(
        id = "three-days-ago",
        date = threeDaysAgo,
        overallPain = 4,
        painLocations = listOf("Lower back"),
        functionImpact = FunctionImpact.MILD_WORK_AFFECTED,
        goodDay = true,
        createdAt = now.minusDays(3),
        updatedAt = now.minusDays(3),
      ),
    )
    advanceUntilIdle()

    // Collapse window, then select twoDaysAgo -> clicking a date ensures window becomes visible
    vm.setCheckInWindowVisible(false)
    advanceUntilIdle()
    assertFalse(vm.uiState.value.isCheckInWindowVisible)

    vm.selectDate(twoDaysAgo)
    advanceUntilIdle()
    assertEquals(twoDaysAgo, vm.uiState.value.selectedDate)
    assertTrue(vm.uiState.value.isCheckInWindowVisible)
    assertTrue(vm.uiState.value.hasYesterdayCheckIn)

    // Use Same as yesterday on past date -> copies threeDaysAgo into twoDaysAgo
    vm.applySameAsYesterday()
    advanceUntilIdle()
    val savedPast = clinicalRepo.getCheckInByDate(twoDaysAgo)!!
    assertEquals(4, savedPast.overallPain)
    assertEquals(listOf("Lower back"), savedPast.painLocations)
    assertFalse(savedPast.isPartial)
    assertEquals(4, vm.uiState.value.loggedDaysByDate[twoDaysAgo]?.overallPain)

    // Type free text before debounce finishes, then switch back to today -> note flushes to twoDaysAgo only
    vm.onFreeTextChanged("Quiet afternoon after heat pad")
    vm.selectToday()
    advanceUntilIdle()

    assertEquals(today, vm.uiState.value.selectedDate)
    assertEquals("", vm.uiState.value.freeTextNoteInput)
    assertEquals("Quiet afternoon after heat pad", clinicalRepo.getCheckInByDate(twoDaysAgo)?.freeTextNote)
    assertNull(clinicalRepo.getCheckInByDate(today))

    // Month navigation allows past months but stops at current month
    vm.previousMonth()
    advanceUntilIdle()
    assertEquals(YearMonth.from(today).minusMonths(1), vm.uiState.value.visibleMonth)
    vm.nextMonth()
    vm.nextMonth()
    advanceUntilIdle()
    assertEquals(YearMonth.from(today), vm.uiState.value.visibleMonth)

    collectJob.cancel()
  }

  @Test
  fun coldCacheBackDateUpdate_preservesExistingFields_withoutOverwriting() = runTest {
    val clinicalRepo = FakeClinicalRepo()
    val prefsRepo = FakePrefsRepo()
    val profileRepo = FakeProfileRepo(OnboardingStatePreset.STANDARD_CYCLIC)
    val fiveDaysAgo = today.minusDays(5)

    clinicalRepo.upsertCheckIn(
      CheckIn(
        id = "existing-backdate",
        date = fiveDaysAgo,
        overallPain = 8,
        painLocations = listOf("Pelvis", "Lower back"),
        functionImpact = FunctionImpact.LIMITED_HOME,
        goodDay = false,
        fatigue = 7,
        freeTextNote = "Needed heat pad",
        isPartial = false,
        createdAt = now.minusDays(5),
        updatedAt = now.minusDays(5),
      ),
    )

    // Construct VM fresh so lastPersistedCheckIns is completely cold, then mutate immediately before collection emits
    val vm = createViewModel(clinicalRepo, prefsRepo, profileRepo)
    vm.selectDate(fiveDaysAgo)
    vm.selectOverallPain(4)
    vm.selectGoodDay(true)
    advanceUntilIdle()

    val updated = clinicalRepo.getCheckInByDate(fiveDaysAgo)!!
    assertEquals("existing-backdate", updated.id)
    assertEquals(4, updated.overallPain)
    assertEquals(true, updated.goodDay)
    assertEquals(listOf("Pelvis", "Lower back"), updated.painLocations)
    assertEquals(FunctionImpact.LIMITED_HOME, updated.functionImpact)
    assertEquals(7, updated.fatigue)
    assertEquals("Needed heat pad", updated.freeTextNote)
    assertFalse(updated.isPartial)
  }

  @Test
  fun backDateUpdate_modifiesFieldsAndClearsFreeText_recomputingPartialAndPersisting() = runTest {
    val clinicalRepo = FakeClinicalRepo()
    val prefsRepo = FakePrefsRepo()
    val profileRepo = FakeProfileRepo(OnboardingStatePreset.STANDARD_CYCLIC)
    val vm = createViewModel(clinicalRepo, prefsRepo, profileRepo)

    val collectJob = launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect() }
    advanceUntilIdle()

    val tenDaysAgo = today.minusDays(10)
    vm.selectDate(tenDaysAgo)
    vm.selectOverallPain(7)
    advanceUntilIdle()
    assertTrue(clinicalRepo.getCheckInByDate(tenDaysAgo)!!.isPartial)

    // Complete Tier 1A fields + add note
    vm.togglePainLocation("Pelvis")
    vm.selectFunctionImpact(FunctionImpact.STAYED_HOME)
    vm.selectGoodDay(false)
    vm.onFreeTextChanged("Initial note")
    advanceUntilIdle()
    var saved = clinicalRepo.getCheckInByDate(tenDaysAgo)!!
    assertFalse(saved.isPartial)
    assertEquals("Initial note", saved.freeTextNote)

    // Leave for Today, come back, edit & clear note -> note clears cleanly and updated values persist
    vm.selectToday()
    advanceUntilIdle()
    vm.selectDate(tenDaysAgo)
    advanceUntilIdle()

    vm.selectOverallPain(3)
    vm.selectGoodDay(true)
    vm.onFreeTextChanged("")
    vm.flushFreeTextNote()
    advanceUntilIdle()

    saved = clinicalRepo.getCheckInByDate(tenDaysAgo)!!
    assertEquals(3, saved.overallPain)
    assertEquals(true, saved.goodDay)
    assertNull(saved.freeTextNote)
    assertFalse(saved.isPartial)

    collectJob.cancel()
  }

  @Test
  fun saveCheckInExplicitly_flushesPendingDraftsAndEmitsAllActivitySavedBanner() = runTest {
    val clinicalRepo = FakeClinicalRepo()
    val prefsRepo = FakePrefsRepo()
    val profileRepo = FakeProfileRepo(OnboardingStatePreset.STANDARD_CYCLIC)
    val tier2Repo = FakeTier2Repository(fixedClock)
    val vm = createViewModel(clinicalRepo, prefsRepo, profileRepo, tier2Repo = tier2Repo)

    val collectJob = launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect() }
    advanceUntilIdle()

    // Pin a custom question first
    vm.pinCustomQuestion("Did magnesium help?", CustomAnswerType.YES_NO)
    advanceUntilIdle()
    val questionId = vm.uiState.value.activeCustomQuestions.single().id

    // Make Tier 1A selections + pending debounced note/custom answer, then tap explicit Save
    vm.selectOverallPain(4)
    vm.togglePainLocation("Pelvis")
    vm.selectFunctionImpact(FunctionImpact.MILD_WORK_AFFECTED)
    vm.selectGoodDay(true)
    vm.onFreeTextChanged("Feeling steadier today")
    vm.saveCustomAnswer(questionId, "Yes")
    vm.saveCheckInExplicitly()
    advanceUntilIdle()

    val savedState = vm.uiState.value
    assertEquals("10:00", savedState.lastExplicitSaveTimeLabel)
    assertFalse(savedState.hasUnsavedChangesSinceExplicitSave)
    assertEquals("All activity saved for Today at 10:00.", savedState.explicitSaveBannerMessage)
    assertEquals("Feeling steadier today", clinicalRepo.getCheckInByDate(today)?.freeTextNote)
    assertEquals("Yes", savedState.customAnswers[questionId])

    // Editing after explicit save clears the banner and marks pending changes until saved again
    vm.selectOverallPain(5)
    advanceUntilIdle()
    assertNull(vm.uiState.value.explicitSaveBannerMessage)
    assertTrue(vm.uiState.value.hasUnsavedChangesSinceExplicitSave)

    collectJob.cancel()
  }

  @Test
  fun trackerThreeState_todayDefaultsNotTaken_pastDatesDefaultBlank_andEditsAreDateIsolated() = runTest {
    val trackerRepo = FakeTrackerRepo()
    trackerRepo.upsertTracker(
      TrackerItem(
        id = "vit-b",
        title = "Vitamin B",
        scheduledTime = LocalTime.of(20, 0),
        daysOfWeek = DayOfWeek.entries.toSet(),
        createdAt = now.minusDays(10),
        updatedAt = now.minusDays(10),
      ),
    )
    val vm =
      createViewModel(
        clinicalRepo = FakeClinicalRepo(),
        prefsRepo = FakePrefsRepo(),
        profileRepo = FakeProfileRepo(OnboardingStatePreset.STANDARD_CYCLIC),
        trackerRepo = trackerRepo,
      )
    val collectJob = launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect() }
    advanceUntilIdle()

    // Today defaults to NOT_TAKEN
    val todayEntry = vm.uiState.value.trackersForSelectedDate.single()
    assertEquals(TrackerStatus.NOT_TAKEN, todayEntry.status)

    // Tapping row marks TAKEN on today only
    vm.markTrackerTaken("vit-b")
    advanceUntilIdle()
    assertEquals(TrackerStatus.TAKEN, vm.uiState.value.trackersForSelectedDate.single().status)

    // Older date without logs renders BLANK (not carried over from today)
    val fiveDaysAgo = today.minusDays(5)
    vm.selectDate(fiveDaysAgo)
    advanceUntilIdle()
    val pastEntry = vm.uiState.value.trackersForSelectedDate.single()
    assertEquals(fiveDaysAgo, pastEntry.date)
    assertEquals(TrackerStatus.BLANK, pastEntry.status)

    // Backdated edit to NOT_TAKEN or TAKEN persists strictly to fiveDaysAgo
    vm.setTrackerStatus("vit-b", TrackerStatus.NOT_TAKEN)
    advanceUntilIdle()
    assertEquals(TrackerStatus.NOT_TAKEN, vm.uiState.value.trackersForSelectedDate.single().status)

    // Another unlogged date remains BLANK; today stays TAKEN
    vm.selectDate(today.minusDays(6))
    advanceUntilIdle()
    assertEquals(TrackerStatus.BLANK, vm.uiState.value.trackersForSelectedDate.single().status)

    vm.selectToday()
    advanceUntilIdle()
    assertEquals(TrackerStatus.TAKEN, vm.uiState.value.trackersForSelectedDate.single().status)

    collectJob.cancel()
  }

  private class FakePrefsRepo : AppPreferencesRepository {
    private val state = MutableStateFlow(AppPreferences(hasCompletedOnboarding = true))
    override val preferences: Flow<AppPreferences> = state

    override suspend fun setFlareModeEnabled(enabled: Boolean) {
      state.value = state.value.copy(isFlareModeEnabled = enabled)
    }

    override suspend fun setOnboardingCompleted(completed: Boolean) {
      state.value = state.value.copy(hasCompletedOnboarding = completed)
    }

    override suspend fun setBiometricLockEnabled(enabled: Boolean) {
      state.value = state.value.copy(isBiometricLockEnabled = enabled)
    }

    override suspend fun recordBackgroundTimestamp(timestampMillis: Long?) = Unit
    override suspend fun setLastBackupDateIso(dateIso: String?) = Unit
    override suspend fun setShowTrackerNotificationDetails(showDetails: Boolean) {
      state.value = state.value.copy(showTrackerNotificationDetails = showDetails)
    }
  }

  private class FakeProfileRepo(preset: OnboardingStatePreset) : ProfileRepository {
    private val profileFlow =
      MutableStateFlow<Profile?>(
        StateResolver().presetToProfile(
          preset = preset,
          clock = Clock.fixed(Instant.parse("2026-11-30T10:00:00Z"), ZoneOffset.UTC),
        ),
      )

    override fun observeProfile(): Flow<Profile?> = profileFlow
    override suspend fun getProfile(): Profile? = profileFlow.value
    override suspend fun upsertProfile(profile: Profile) {
      profileFlow.value = profile
    }

    override suspend fun updateFertilityStatus(fertilityStatus: FertilityStatus, updatedAt: LocalDateTime) {
      profileFlow.value = profileFlow.value?.copy(fertilityStatus = fertilityStatus, updatedAt = updatedAt)
    }
  }

  private class FakeClinicalRepo : ClinicalDataRepository {
    private val checkIns = MutableStateFlow<Map<LocalDate, CheckIn>>(emptyMap())

    override fun observeDatabaseDiagnostics(): Flow<DatabaseDiagnostics> =
      MutableStateFlow(DatabaseDiagnostics(2, false, false, emptyMap()))

    override fun observeTreatments(): Flow<List<Treatment>> = MutableStateFlow(emptyList())

    override fun observeAllCheckIns(): Flow<List<CheckIn>> =
      checkIns.map { map -> map.values.sortedByDescending { it.date } }

    override fun observeCheckInByDate(date: LocalDate): Flow<CheckIn?> =
      checkIns.map { it[date] }

    override fun observeMostRecentCheckIn(): Flow<CheckIn?> =
      checkIns.map { map -> map.values.maxByOrNull { it.date } }

    override suspend fun getCheckInByDate(date: LocalDate): CheckIn? = checkIns.value[date]

    override suspend fun getMostRecentPainBefore(date: LocalDate): Int? =
      checkIns.value.values
        .filter { it.date.isBefore(date) && it.overallPain != null }
        .maxByOrNull { it.date }
        ?.overallPain

    override suspend fun upsertCheckIn(checkIn: CheckIn): CheckIn {
      val map = checkIns.value.toMutableMap()
      map[checkIn.date] = checkIn
      checkIns.value = map
      return checkIn
    }

    override suspend fun recordRedFlagDismissal(date: LocalDate, dismissedAt: LocalDateTime) {
      val existing = checkIns.value[date] ?: return
      upsertCheckIn(existing.copy(redFlagTriggered = true, redFlagDismissedAt = dismissedAt))
    }

    override suspend fun insertSampleVerificationFixture(): Int = 0
  }

  private class FakeTrackerRepo : TrackerRepository {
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
      val existing = logs.value.firstOrNull { it.trackerId == trackerId && it.date == date }
      val next =
        TrackerLog(
          id = existing?.id ?: "${trackerId}_$date",
          trackerId = trackerId,
          date = date,
          status = status,
          updatedAt = updatedAt,
        )
      logs.value = logs.value.filterNot { it.trackerId == trackerId && it.date == date } + next
    }
  }
}
