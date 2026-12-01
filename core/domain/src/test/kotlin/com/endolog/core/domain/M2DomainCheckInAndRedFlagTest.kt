package com.endolog.core.domain

import com.endolog.core.domain.checkin.CheckInCalendarSummarizer
import com.endolog.core.domain.checkin.CheckInOptions
import com.endolog.core.domain.checkin.CheckInPartialEvaluator
import com.endolog.core.domain.checkin.FlareQuickBuilder
import com.endolog.core.domain.checkin.LastLoggedFormatter
import com.endolog.core.domain.checkin.SameAsYesterdayMerger
import com.endolog.core.domain.model.BleedingLevel
import com.endolog.core.domain.model.CheckIn
import com.endolog.core.domain.model.CheckInSource
import com.endolog.core.domain.model.DatabaseDiagnostics
import com.endolog.core.domain.model.FunctionImpact
import com.endolog.core.domain.model.PainPattern
import com.endolog.core.domain.model.Treatment
import com.endolog.core.domain.redflag.RedFlagCase
import com.endolog.core.domain.redflag.RedFlagEvaluator
import com.endolog.core.domain.redflag.RedFlagSymptoms
import com.endolog.core.domain.repository.ClinicalDataRepository
import com.endolog.core.domain.usecase.ApplySameAsYesterdayUseCase
import com.endolog.core.domain.usecase.DismissRedFlagPromptUseCase
import com.endolog.core.domain.usecase.SameAsYesterdayOutcome
import com.endolog.core.domain.usecase.SaveCheckInAndEvaluateRedFlagsUseCase
import com.endolog.core.domain.usecase.StartFlareBadDayCheckInUseCase
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneOffset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class M2DomainCheckInAndRedFlagTest {

  private val fixedClock = Clock.fixed(Instant.parse("2026-11-30T09:00:00Z"), ZoneOffset.UTC)
  private val today = LocalDate.now(fixedClock)
  private val yesterday = today.minusDays(1)
  private val now = LocalDateTime.now(fixedClock)
  private val evaluator = RedFlagEvaluator()

  @Test
  fun partialEvaluator_returnsTrueWhenAnyTier1AFieldMissing_andFalseWhenComplete() {
    val base = emptyCheckIn(today)
    assertTrue(CheckInPartialEvaluator.isPartial(base))
    assertTrue(CheckInPartialEvaluator.isPartial(base.copy(overallPain = 5)))
    assertTrue(
      CheckInPartialEvaluator.isPartial(
        base.copy(overallPain = 5, painLocations = listOf("Pelvis"), functionImpact = FunctionImpact.NONE),
      ),
    )
    assertFalse(
      CheckInPartialEvaluator.isPartial(
        base.copy(
          overallPain = 5,
          painLocations = listOf("Pelvis"),
          functionImpact = FunctionImpact.NONE,
          goodDay = true,
        ),
      ),
    )
  }

  @Test
  fun sameAsYesterdayMerger_copiesWithoutReferencing_andFillsOnlyEmptyFieldsWhenTodayStarted() {
    val yesterdayEntry =
      CheckIn(
        id = "yesterday-id",
        date = yesterday,
        overallPain = 6,
        painLocations = listOf("Pelvis", "Lower back"),
        functionImpact = FunctionImpact.LIMITED_HOME,
        goodDay = false,
        source = CheckInSource.NORMAL,
        isPartial = false,
        painQuality = listOf("Cramping"),
        painPattern = PainPattern.CYCLIC,
        fatigue = 7,
        brainFog = true,
        bleeding = BleedingLevel.MODERATE,
        giSymptoms = listOf("Bloating"),
        bladderSymptoms = listOf("Frequency"),
        sleepQuality = 4,
        mood = 5,
        anxiety = 6,
        sexualPain = 3,
        freeTextNote = "Should not copy yesterday text",
        redFlagTriggered = true,
        createdAt = now.minusDays(1),
        updatedAt = now.minusDays(1),
      )

    // Case 1: Empty today -> copies yesterday Tier 1A/1B cleanly with new ID & date
    val copied = SameAsYesterdayMerger.merge(today = null, yesterday = yesterdayEntry, targetDate = today, now = now)
    assertNotEquals(yesterdayEntry.id, copied.id)
    assertEquals(today, copied.date)
    assertEquals(CheckInSource.SAME_AS_YESTERDAY, copied.source)
    assertEquals(6, copied.overallPain)
    assertEquals(listOf("Pelvis", "Lower back"), copied.painLocations)
    assertEquals(BleedingLevel.MODERATE, copied.bleeding)
    assertEquals(null, copied.freeTextNote)
    assertFalse(copied.redFlagTriggered)
    assertFalse(copied.isPartial)

    // Case 2: Started today (pain=3, bleeding=SPOTTING) -> NEVER overwrites entered fields, fills only nulls
    val partialToday =
      emptyCheckIn(today).copy(
        id = "today-id",
        overallPain = 3,
        bleeding = BleedingLevel.SPOTTING,
      )
    val merged = SameAsYesterdayMerger.merge(today = partialToday, yesterday = yesterdayEntry, targetDate = today, now = now)
    assertEquals("today-id", merged.id)
    assertEquals(3, merged.overallPain)
    assertEquals(BleedingLevel.SPOTTING, merged.bleeding)
    assertEquals(listOf("Pelvis", "Lower back"), merged.painLocations)
    assertEquals(FunctionImpact.LIMITED_HOME, merged.functionImpact)
    assertEquals(false, merged.goodDay)
    assertEquals(7, merged.fatigue)
  }

  @Test
  fun flareQuickBuilder_usesLastPainOrDefault7_andCreatesPartialFlareQuickEntry() {
    val withLastPain =
      FlareQuickBuilder.buildBadDayDraft(
        existingToday = null,
        lastLoggedPain = 8,
        targetDate = today,
        now = now,
      )
    assertEquals(8, withLastPain.overallPain)
    assertEquals(FunctionImpact.STAYED_HOME, withLastPain.functionImpact)
    assertEquals(false, withLastPain.goodDay)
    assertEquals(CheckInSource.FLARE_QUICK, withLastPain.source)
    assertTrue(withLastPain.isPartial)

    val fallbackDefault =
      FlareQuickBuilder.buildBadDayDraft(
        existingToday = null,
        lastLoggedPain = null,
        targetDate = today,
        now = now,
      )
    assertEquals(7, fallbackDefault.overallPain)
  }

  @Test
  fun lastLoggedFormatter_producesZeroGuiltCopy() {
    assertEquals("Last logged: not yet started", LastLoggedFormatter.format(null, today))
    assertEquals("Last logged: today", LastLoggedFormatter.format(today, today))
    assertEquals("Last logged: 1 day ago", LastLoggedFormatter.format(today.minusDays(1), today))
    assertEquals("Last logged: 5 days ago", LastLoggedFormatter.format(today.minusDays(5), today))
  }

  @Test
  fun redFlagEvaluator_triggersAll6ExactCases() {
    // 1. Severe sudden pelvic pain
    val case1 =
      evaluator.evaluate(
        emptyCheckIn(today).copy(overallPain = 8, painLocations = listOf("Pelvis")),
        RedFlagSymptoms(suddenOnsetPain = true),
      )
    assertTrue(case1.isTriggered)
    assertTrue(case1.matches.any { it.caseType == RedFlagCase.SEVERE_SUDDEN_PELVIC_PAIN })

    // 2. Fainting / loss of consciousness
    val case2 =
      evaluator.evaluate(
        emptyCheckIn(today),
        RedFlagSymptoms(faintingOrLossOfConsciousness = true),
      )
    assertEquals(listOf(RedFlagCase.FAINTING_OR_LOC), case2.matches.map { it.caseType })

    // 3. Fever paired with pelvic pain
    val case3 =
      evaluator.evaluate(
        emptyCheckIn(today).copy(overallPain = 5, painLocations = listOf("Lower abdomen")),
        RedFlagSymptoms(fever = true),
      )
    assertEquals(listOf(RedFlagCase.FEVER_WITH_PELVIC_PAIN), case3.matches.map { it.caseType })

    // 4. Inability to pass urine or stool (via Bladder/GI chips OR safety flag)
    val case4ViaChip =
      evaluator.evaluate(
        emptyCheckIn(today).copy(bladderSymptoms = listOf(CheckInOptions.SYMPTOM_UNABLE_TO_PASS_URINE)),
        RedFlagSymptoms(),
      )
    assertEquals(listOf(RedFlagCase.INABILITY_PASS_URINE_OR_STOOL), case4ViaChip.matches.map { it.caseType })

    val case4ViaStool =
      evaluator.evaluate(
        emptyCheckIn(today).copy(giSymptoms = listOf(CheckInOptions.SYMPTOM_UNABLE_TO_PASS_STOOL)),
        RedFlagSymptoms(),
      )
    assertEquals(listOf(RedFlagCase.INABILITY_PASS_URINE_OR_STOOL), case4ViaStool.matches.map { it.caseType })

    // 5. Heavy bleeding with dizziness
    val case5 =
      evaluator.evaluate(
        emptyCheckIn(today).copy(bleeding = BleedingLevel.HEAVY),
        RedFlagSymptoms(dizziness = true),
      )
    assertEquals(listOf(RedFlagCase.HEAVY_BLEEDING_WITH_DIZZINESS), case5.matches.map { it.caseType })

    // 6. Heavy bleeding after positive pregnancy test
    val case6 =
      evaluator.evaluate(
        emptyCheckIn(today).copy(bleeding = BleedingLevel.CLOTS),
        RedFlagSymptoms(positivePregnancyTest = true),
      )
    assertEquals(listOf(RedFlagCase.HEAVY_BLEEDING_WITH_POSITIVE_PREGNANCY), case6.matches.map { it.caseType })
  }

  @Test
  fun redFlagEvaluator_doesNotTriggerOnNearMisses() {
    // Near-miss 1: Gradual severe pain >= 7 without sudden onset
    assertFalse(
      evaluator.evaluate(
        emptyCheckIn(today).copy(overallPain = 9, painLocations = listOf("Pelvis")),
        RedFlagSymptoms(suddenOnsetPain = false),
      ).isTriggered,
    )

    // Near-miss 2: Sudden onset mild pain (< 7)
    assertFalse(
      evaluator.evaluate(
        emptyCheckIn(today).copy(overallPain = 3, painLocations = listOf("Pelvis")),
        RedFlagSymptoms(suddenOnsetPain = true),
      ).isTriggered,
    )

    // Near-miss 3: Fever WITHOUT pelvic pain
    assertFalse(
      evaluator.evaluate(
        emptyCheckIn(today).copy(overallPain = 0),
        RedFlagSymptoms(fever = true),
      ).isTriggered,
    )

    // Near-miss 4: Heavy bleeding WITHOUT dizziness or positive pregnancy test
    assertFalse(
      evaluator.evaluate(
        emptyCheckIn(today).copy(bleeding = BleedingLevel.HEAVY),
        RedFlagSymptoms(),
      ).isTriggered,
    )

    // Near-miss 5: Light bleeding WITH dizziness (not heavy)
    assertFalse(
      evaluator.evaluate(
        emptyCheckIn(today).copy(bleeding = BleedingLevel.LIGHT),
        RedFlagSymptoms(dizziness = true),
      ).isTriggered,
    )

    // Near-miss 6: Positive pregnancy test with NO bleeding
    assertFalse(
      evaluator.evaluate(
        emptyCheckIn(today).copy(bleeding = BleedingLevel.NONE),
        RedFlagSymptoms(positivePregnancyTest = true),
      ).isTriggered,
    )

    // Near-miss 7: Constipation / pain passing urine (not inability to pass)
    assertFalse(
      evaluator.evaluate(
        emptyCheckIn(today).copy(
          giSymptoms = listOf("Constipation", "Bloating"),
          bladderSymptoms = listOf("Pain passing urine", "Urgency"),
        ),
        RedFlagSymptoms(),
      ).isTriggered,
    )
  }

  @Test
  fun redFlagPrompt_neverBlocksSave_runsOnFlareQuick_andDismissPreservesSavedCheckIn() = runTest {
    val repo = FakeClinicalDataRepository()
    val saveUseCase = SaveCheckInAndEvaluateRedFlagsUseCase(repo, evaluator, fixedClock)
    val flareQuickUseCase = StartFlareBadDayCheckInUseCase(repo, saveUseCase, fixedClock)
    val dismissUseCase = DismissRedFlagPromptUseCase(repo, fixedClock)
    val sameAsYesterdayUseCase = ApplySameAsYesterdayUseCase(repo, saveUseCase, fixedClock)

    // No yesterday entry returns NoYesterdayEntry
    assertEquals(SameAsYesterdayOutcome.NoYesterdayEntry, sameAsYesterdayUseCase(today))

    // Flare quick with sudden onset triggers red flag AND saves check-in immediately
    val flareOutcome =
      flareQuickUseCase(
        targetDate = today,
        redFlagSymptoms = RedFlagSymptoms(suddenOnsetPain = true),
      )
    assertTrue(flareOutcome.redFlagAssessment.isTriggered)
    val persisted = repo.getCheckInByDate(today)
    assertNotNull(persisted)
    assertTrue(persisted!!.redFlagTriggered)
    assertEquals(CheckInSource.FLARE_QUICK, persisted.source)

    // Dismissing sets redFlagDismissedAt and preserves entry
    dismissUseCase(today)
    val afterDismiss = repo.getCheckInByDate(today)
    assertNotNull(afterDismiss)
    assertNotNull(afterDismiss!!.redFlagDismissedAt)
    assertEquals(7, afterDismiss.overallPain)
  }

  @Test
  fun calendarSummarizer_marksSavedPartialAndFlareDaysAccurately() {
    val calmDay =
      emptyCheckIn(today.minusDays(2)).copy(
        overallPain = 3,
        painLocations = listOf("Pelvis"),
        functionImpact = FunctionImpact.NONE,
        goodDay = true,
        isPartial = false,
      )
    val partialDay =
      emptyCheckIn(yesterday).copy(
        overallPain = 5,
        isPartial = true,
      )
    val flareDay =
      emptyCheckIn(today).copy(
        overallPain = 7,
        source = CheckInSource.FLARE_QUICK,
        isPartial = true,
      )

    val summarized = CheckInCalendarSummarizer.summarize(listOf(calmDay, partialDay, flareDay))
    assertEquals(3, summarized.size)
    assertFalse(summarized[today.minusDays(2)]!!.isPartial)
    assertFalse(summarized[today.minusDays(2)]!!.isFlare)
    assertTrue(summarized[yesterday]!!.isPartial)
    assertFalse(summarized[yesterday]!!.isFlare)
    assertTrue(summarized[today]!!.isPartial)
    assertTrue(summarized[today]!!.isFlare)
  }

  private fun emptyCheckIn(date: LocalDate): CheckIn =
    CheckIn(
      id = "chk-${date}",
      date = date,
      createdAt = now,
      updatedAt = now,
    )

  private class FakeClinicalDataRepository : ClinicalDataRepository {
    private val checkIns = MutableStateFlow<Map<LocalDate, CheckIn>>(emptyMap())

    override fun observeDatabaseDiagnostics(): Flow<DatabaseDiagnostics> =
      MutableStateFlow(DatabaseDiagnostics(2, false, false, emptyMap()))

    override fun observeTreatments(): Flow<List<Treatment>> = MutableStateFlow(emptyList())

    override fun observeAllCheckIns(): Flow<List<CheckIn>> =
      checkIns.map { it.values.sortedByDescending { entry -> entry.date } }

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
      val current = checkIns.value.toMutableMap()
      current[checkIn.date] = checkIn
      checkIns.value = current
      return checkIn
    }

    override suspend fun recordRedFlagDismissal(date: LocalDate, dismissedAt: LocalDateTime) {
      val existing = checkIns.value[date] ?: return
      upsertCheckIn(existing.copy(redFlagTriggered = true, redFlagDismissedAt = dismissedAt))
    }

    override suspend fun insertSampleVerificationFixture(): Int = 0
  }
}
