package com.endolog.core.domain

import com.endolog.core.domain.config.SignalEngineConfig
import com.endolog.core.domain.model.CheckIn
import com.endolog.core.domain.model.FunctionImpact
import com.endolog.core.domain.model.PainPattern
import com.endolog.core.domain.model.RegimenType
import com.endolog.core.domain.model.SideEffectEvent
import com.endolog.core.domain.model.SideEffectType
import com.endolog.core.domain.model.Surgery
import com.endolog.core.domain.model.Treatment
import com.endolog.core.domain.signal.BaselineAndFlareAnalyzer
import com.endolog.core.domain.signal.BaselineSignal
import com.endolog.core.domain.signal.FlareEpisode
import com.endolog.core.domain.signal.FlareTriggerReason
import com.endolog.core.domain.signal.InsightsSnapshot
import com.endolog.core.domain.signal.RecurrenceIndicatorType
import com.endolog.core.domain.signal.SignalEngine
import com.endolog.core.domain.signal.TreatmentComparisonSignal
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class M5SignalEngineTest {

  private val asOfDate = LocalDate.of(2026, 12, 1)
  private val asOfTime = LocalDateTime.of(2026, 12, 1, 12, 0)
  private val fixedClock = Clock.fixed(Instant.parse("2026-12-01T12:00:00Z"), ZoneOffset.UTC)
  private val engine = SignalEngine()
  private val defaultConfig = SignalEngineConfig()

  private fun checkIn(
    date: LocalDate,
    pain: Int? = 3,
    impact: FunctionImpact? = FunctionImpact.NONE,
    goodDay: Boolean? = false,
    pattern: PainPattern? = null,
    tags: List<String> = emptyList(),
    hour: Int = 9,
  ): CheckIn {
    val ts = LocalDateTime.of(date, java.time.LocalTime.of(hour, 0))
    return CheckIn(
      id = "ci-$date",
      date = date,
      overallPain = pain,
      painLocations = if (pain != null) listOf("Pelvis") else emptyList(),
      functionImpact = impact,
      goodDay = goodDay,
      isPartial = pain == null || impact == null || goodDay == null,
      painPattern = pattern,
      confirmedTags = tags,
      createdAt = ts,
      updatedAt = ts,
    )
  }

  private fun treatment(
    id: String,
    name: String,
    startDate: LocalDate,
    endDate: LocalDate? = null,
    isActive: Boolean = endDate == null,
  ): Treatment =
    Treatment(
      id = id,
      name = name,
      dose = "Daily",
      regimen = RegimenType.CONTINUOUS,
      startDate = startDate,
      endDate = endDate,
      isActive = isActive,
      createdAt = asOfTime,
      updatedAt = asOfTime,
    )

  // ---- T22: Baseline ----

  @Test
  fun emptyAndPartialData_shouldNotCrash_andShouldReturnNotEnoughGoodDays() {
    val partialOnly = listOf(checkIn(asOfDate, pain = null, impact = null, goodDay = null))

    val emptySnapshot = engine.evaluate(emptyList(), emptyList(), emptyList(), emptyList(), fixedClock)
    val partialSnapshot = engine.evaluate(partialOnly, emptyList(), emptyList(), emptyList(), fixedClock)

    assertTrue(emptySnapshot.baseline is BaselineSignal.NotEnoughGoodDays)
    assertEquals(
      BaselineSignal.LABEL_NOT_ENOUGH_GOOD_DAYS,
      (emptySnapshot.baseline as BaselineSignal.NotEnoughGoodDays).message,
    )
    assertTrue(emptySnapshot.flares.isEmpty())

    assertTrue(partialSnapshot.baseline is BaselineSignal.NotEnoughGoodDays)
    assertTrue(partialSnapshot.flares.isEmpty())
  }

  @Test
  fun baseline_withFourGoodDaysInRolling30Days_shouldReturnNotEnoughGoodDaysYet() {
    val checkIns =
      (1L..4L).map { d ->
        checkIn(asOfDate.minusDays(d), pain = 2, goodDay = true)
      } + listOf(
        // Older than 30-day rolling window -> excluded
        checkIn(asOfDate.minusDays(35), pain = 1, goodDay = true),
        // Non-good day -> excluded
        checkIn(asOfDate.minusDays(5), pain = 2, goodDay = false),
      )

    val result = BaselineAndFlareAnalyzer.calculateBaseline(checkIns, asOfDate, defaultConfig)
    assertTrue(result is BaselineSignal.NotEnoughGoodDays)
    assertEquals(4, (result as BaselineSignal.NotEnoughGoodDays).goodDaysCount)
  }

  @Test
  fun baseline_withFiveGoodDaysInRolling30Days_shouldComputeAveragePain() {
    val checkIns =
      listOf(
        checkIn(asOfDate.minusDays(29), pain = 2, goodDay = true),
        checkIn(asOfDate.minusDays(20), pain = 3, goodDay = true),
        checkIn(asOfDate.minusDays(10), pain = 1, goodDay = true),
        checkIn(asOfDate.minusDays(5), pain = 2, goodDay = true),
        checkIn(asOfDate, pain = 2, goodDay = true),
        // Outside window (>30 days)
        checkIn(asOfDate.minusDays(30), pain = 9, goodDay = true),
        // Null pain good day ignored
        checkIn(asOfDate.minusDays(2), pain = null, goodDay = true),
      )

    val result = BaselineAndFlareAnalyzer.calculateBaseline(checkIns, asOfDate, defaultConfig)
    assertTrue(result is BaselineSignal.Available)
    val available = result as BaselineSignal.Available
    assertEquals(5, available.goodDaysCount)
    assertEquals(2.0, available.averagePain, 0.01)
  }

  @Test
  fun baseline_respectsCustomConfigThresholdWithoutMigration() {
    val customConfig = SignalEngineConfig(minGoodDaysForBaseline = 3, baselineRollingWindowDays = 14)
    val checkIns =
      listOf(
        checkIn(asOfDate.minusDays(10), pain = 2, goodDay = true),
        checkIn(asOfDate.minusDays(5), pain = 3, goodDay = true),
        checkIn(asOfDate.minusDays(1), pain = 4, goodDay = true),
      )

    val result = BaselineAndFlareAnalyzer.calculateBaseline(checkIns, asOfDate, customConfig)
    assertTrue(result is BaselineSignal.Available)
    assertEquals(3.0, (result as BaselineSignal.Available).averagePain, 0.01)
  }

  // ---- T22: Flare detection + Recovery + 14-day cap ----

  @Test
  fun flareDetection_pain2AboveBaseline_triggersAndEndsAfter24hWithin1Point() {
    // 5 good days with pain 2 -> baseline 2.0
    val goodDays =
      (20L downTo 16L).map { d -> checkIn(asOfDate.minusDays(d), pain = 2, goodDay = true) }
    val flareDays =
      listOf(
        // Flare starts on -10 (pain 5 >= 2.0 + 2)
        checkIn(asOfDate.minusDays(10), pain = 5, impact = FunctionImpact.LIMITED_HOME),
        checkIn(asOfDate.minusDays(9), pain = 6, impact = FunctionImpact.STAYED_HOME),
        // Drops within 1 point of baseline (<= 3.0) on -8 at 09:00
        checkIn(asOfDate.minusDays(8), pain = 3, goodDay = false),
        // Remains within 1 point on -7 at 09:00 -> >=24h confirmed
        checkIn(asOfDate.minusDays(7), pain = 2, goodDay = true),
      )

    val flares =
      BaselineAndFlareAnalyzer.detectFlares(
        checkIns = goodDays + flareDays,
        asOfDate = asOfDate,
        asOfTimestamp = asOfTime,
        config = defaultConfig,
      )

    assertEquals(1, flares.size)
    val flare = flares.first()
    assertEquals(asOfDate.minusDays(10), flare.startDate)
    assertEquals(asOfDate.minusDays(8), flare.endDate)
    assertEquals(6, flare.peakPain)
    assertEquals(FlareTriggerReason.ABOVE_BASELINE, flare.triggerReason)
    assertFalse(flare.isOngoing)
    assertEquals(48L, flare.recoveryHours)
    assertEquals("2 days", flare.statusLabel)
  }

  @Test
  fun flareDetection_briefDipUnder24hFollowedBySpike_remainsSingleFlareEpisode() {
    val goodDays =
      (25L downTo 21L).map { d -> checkIn(asOfDate.minusDays(d), pain = 2, goodDay = true) }
    val sequence =
      listOf(
        checkIn(asOfDate.minusDays(12), pain = 6, impact = FunctionImpact.STAYED_HOME),
        // Brief dip at -11 (only 1 reading, not sustained for 24h)
        checkIn(asOfDate.minusDays(11), pain = 3, goodDay = false),
        // Spikes again at -10
        checkIn(asOfDate.minusDays(10), pain = 7, impact = FunctionImpact.BEDBOUND),
        // Calm on -9 and -8 (>=24h sustained)
        checkIn(asOfDate.minusDays(9), pain = 2, goodDay = false),
        checkIn(asOfDate.minusDays(8), pain = 2, goodDay = true),
      )

    val flares =
      BaselineAndFlareAnalyzer.detectFlares(goodDays + sequence, asOfDate, asOfTime, defaultConfig)

    assertEquals(1, flares.size)
    assertEquals(asOfDate.minusDays(12), flares.first().startDate)
    assertEquals(asOfDate.minusDays(9), flares.first().endDate)
    assertEquals(72L, flares.first().recoveryHours)
  }

  @Test
  fun flareDetection_noBaselineYet_pain7WithImpairedFunctionTriggers_butPain7WithNoneDoesNot() {
    val checkIns =
      listOf(
        checkIn(asOfDate.minusDays(5), pain = 7, impact = FunctionImpact.NONE, goodDay = false),
        checkIn(asOfDate.minusDays(3), pain = 8, impact = FunctionImpact.STAYED_HOME, goodDay = false),
        checkIn(asOfDate.minusDays(2), pain = 2, impact = FunctionImpact.NONE, goodDay = true),
        checkIn(asOfDate.minusDays(1), pain = 2, impact = FunctionImpact.NONE, goodDay = true),
      )

    val flares = BaselineAndFlareAnalyzer.detectFlares(checkIns, asOfDate, asOfTime, defaultConfig)
    assertEquals(1, flares.size)
    assertEquals(asOfDate.minusDays(3), flares.first().startDate)
    assertEquals(FlareTriggerReason.SEVERE_PAIN_IMPAIRED_FUNCTION, flares.first().triggerReason)
    assertEquals("24 hours", flares.first().statusLabel)
  }

  @Test
  fun flareDetection_over14DaysWithoutRecovery_capsAtFlareOngoing() {
    val goodDays =
      (26L downTo 22L).map { d -> checkIn(asOfDate.minusDays(d), pain = 2, goodDay = true) }
    val longFlare =
      (16L downTo 0L).map { d ->
        checkIn(asOfDate.minusDays(d), pain = 7, impact = FunctionImpact.STAYED_HOME, goodDay = false)
      }

    val flares =
      BaselineAndFlareAnalyzer.detectFlares(goodDays + longFlare, asOfDate, asOfTime, defaultConfig)

    assertEquals(1, flares.size)
    val flare = flares.first()
    assertTrue(flare.isOngoing)
    assertTrue(flare.isOver14DayCap)
    assertNull(flare.recoveryHours)
    assertEquals(FlareEpisode.LABEL_FLARE_ONGOING, flare.statusLabel)
  }

  @Test
  fun flareDetection_uses24hTimestampStability_evenWithinAdjacentDates() {
    val goodDays =
      (20L downTo 16L).map { d -> checkIn(asOfDate.minusDays(d), pain = 2, goodDay = true) }
    val lateDropEarlyNextMorning =
      listOf(
        checkIn(asOfDate.minusDays(5), pain = 7, impact = FunctionImpact.STAYED_HOME, hour = 9),
        // First calm log at 22:00 on -4
        checkIn(asOfDate.minusDays(4), pain = 2, goodDay = false, hour = 22),
        // Next log at 08:00 on -3 is only 10h later -> NOT 24h yet!
        checkIn(asOfDate.minusDays(3), pain = 2, goodDay = false, hour = 8),
        // Next log at 08:00 on -2 is 34h later -> >=24h confirmed!
        checkIn(asOfDate.minusDays(2), pain = 2, goodDay = true, hour = 8),
      )

    val flares =
      BaselineAndFlareAnalyzer.detectFlares(
        goodDays + lateDropEarlyNextMorning,
        asOfDate,
        asOfTime,
        defaultConfig,
      )

    assertEquals(1, flares.size)
    assertEquals(asOfDate.minusDays(4), flares.first().endDate)
    assertFalse(flares.first().isOngoing)
  }

  // ---- T23: Treatment Response + Overlap + Recurrence Watch ----

  @Test
  fun treatmentComparison_computes30dPreVs30To90dPost_withExactSampleSizesAndThinData() {
    val txStart = asOfDate.minusDays(65)
    val tx = treatment("tx-1", "Dienogest", startDate = txStart)

    val preDays =
      (1L..10L).map { d ->
        checkIn(
          date = txStart.minusDays(d),
          pain = 7,
          impact = FunctionImpact.STAYED_HOME,
          goodDay = false,
        )
      }
    val postDays =
      (30L..51L).map { d ->
        checkIn(
          date = txStart.plusDays(d),
          pain = 3,
          impact = FunctionImpact.NONE,
          goodDay = true,
        )
      }

    val snapshot =
      engine.evaluate(
        checkIns = preDays + postDays,
        treatments = listOf(tx),
        sideEffectEvents = emptyList(),
        surgeries = emptyList(),
        clock = fixedClock,
      )

    assertEquals(1, snapshot.treatmentComparisons.size)
    val cmp = snapshot.treatmentComparisons.first()
    assertEquals(10, cmp.preWindow.loggedDays)
    assertEquals("Based on 10 logged days", cmp.preWindow.sampleSizeLabel)
    assertEquals(7.0, cmp.preWindow.avgPain ?: 0.0, 0.01)
    assertEquals(10, cmp.preWindow.lostFunctionDays)
    assertEquals(0, cmp.preWindow.goodDays)

    assertEquals(22, cmp.postWindow.loggedDays)
    assertEquals("Based on 22 logged days", cmp.postWindow.sampleSizeLabel)
    assertEquals(3.0, cmp.postWindow.avgPain ?: 0.0, 0.01)
    assertEquals(0, cmp.postWindow.lostFunctionDays)
    assertEquals(22, cmp.postWindow.goodDays)
    assertFalse(cmp.hasOverlappingTreatmentChange)
  }

  @Test
  fun treatmentComparison_flagsOverlappingTreatmentChangeInWindow() {
    val txA = treatment("tx-a", "Progestin", startDate = asOfDate.minusDays(70))
    val txB = treatment("tx-b", "Pelvic Physio Adjunct", startDate = asOfDate.minusDays(20))

    val snapshot =
      engine.evaluate(
        checkIns = emptyList(),
        treatments = listOf(txA, txB),
        sideEffectEvents = emptyList(),
        surgeries = emptyList(),
        clock = fixedClock,
      )

    val cmpA = snapshot.treatmentComparisons.first { it.treatmentId == "tx-a" }
    assertTrue(cmpA.hasOverlappingTreatmentChange)
    assertEquals(TreatmentComparisonSignal.OVERLAP_WARNING_TEXT, cmpA.overlapWarning)
    assertTrue(cmpA.overlappingTreatmentNames.contains("Pelvic Physio Adjunct"))
  }

  @Test
  fun treatmentComparison_doesNotFlagNonOverlappingOldTreatment() {
    val oldTx =
      treatment(
        id = "tx-old",
        name = "Old Pill",
        startDate = asOfDate.minusDays(200),
        endDate = asOfDate.minusDays(130),
      )
    val newTx = treatment("tx-new", "New Regimen", startDate = asOfDate.minusDays(60))

    val snapshot =
      engine.evaluate(
        checkIns = emptyList(),
        treatments = listOf(oldTx, newTx),
        sideEffectEvents = emptyList(),
        surgeries = emptyList(),
        clock = fixedClock,
      )

    val cmpNew = snapshot.treatmentComparisons.first { it.treatmentId == "tx-new" }
    assertFalse(cmpNew.hasOverlappingTreatmentChange)
    assertNull(cmpNew.overlapWarning)
  }

  @Test
  fun treatmentComparison_beforeDay30_showsZeroPostDaysAndPostWindowNotStarted() {
    val recentTx = treatment("tx-recent", "GnRH", startDate = asOfDate.minusDays(10))
    val checkIns = (1L..5L).map { checkIn(asOfDate.minusDays(10 + it), pain = 6) }

    val snapshot =
      engine.evaluate(checkIns, listOf(recentTx), emptyList(), emptyList(), fixedClock)

    val cmp = snapshot.treatmentComparisons.first()
    assertFalse(cmp.isPostWindowStarted)
    assertEquals(0, cmp.postWindow.loggedDays)
    assertEquals("Based on 0 logged days", cmp.postWindow.sampleSizeLabel)
    assertEquals(5, cmp.preWindow.loggedDays)
  }

  @Test
  fun recurrenceWatch_detectsPainTrendingToPreSurgeryBaseline() {
    val surgery =
      Surgery(
        id = "sx-1",
        date = asOfDate.minusDays(90),
        procedureName = "Excision laparoscopy",
        baselinePain = 7,
        baselineFunctionImpact = FunctionImpact.STAYED_HOME,
        baselineGoodDayRate = 0.2f,
        createdAt = asOfTime,
        updatedAt = asOfTime,
      )
    // Early post-op low pain (avg 2.0), recent 30 days rising toward pre-op 7 (avg 6.6)
    val earlyPostOp = (60L..50L).map { checkIn(asOfDate.minusDays(it), pain = 2, goodDay = true) }
    val recentPostOp =
      listOf(
        checkIn(asOfDate.minusDays(12), pain = 6, goodDay = false),
        checkIn(asOfDate.minusDays(8), pain = 7, goodDay = false),
        checkIn(asOfDate.minusDays(4), pain = 7, goodDay = false),
        checkIn(asOfDate.minusDays(1), pain = 7, goodDay = false),
      )

    val snapshot =
      engine.evaluate(
        checkIns = earlyPostOp + recentPostOp,
        treatments = emptyList(),
        sideEffectEvents = emptyList(),
        surgeries = listOf(surgery),
        clock = fixedClock,
      )

    val painIndicator =
      snapshot.recurrenceWatch.indicators.first {
        it.type == RecurrenceIndicatorType.PAIN_TRENDING_TO_PRE_SURGERY_BASELINE
      }
    assertTrue(painIndicator.isObserved)
    assertTrue(snapshot.recurrenceWatch.hasAnyObservedIndicator)
    assertEquals(7, snapshot.recurrenceWatch.preSurgeryBaselinePain)
  }

  @Test
  fun recurrenceWatch_detectsGoodDayFalling_recoveryLengthening_andCyclicToConstantShift() {
    // Prior 30d: 8/10 good days (80%), cyclic pattern, quick 1-day (24h) flare
    val priorWindow =
      listOf(
        checkIn(asOfDate.minusDays(55), pain = 2, goodDay = true, pattern = PainPattern.CYCLIC),
        checkIn(asOfDate.minusDays(54), pain = 2, goodDay = true, pattern = PainPattern.CYCLIC),
        checkIn(asOfDate.minusDays(53), pain = 2, goodDay = true, pattern = PainPattern.CYCLIC),
        checkIn(asOfDate.minusDays(52), pain = 2, goodDay = true, pattern = PainPattern.CYCLIC),
        checkIn(asOfDate.minusDays(51), pain = 2, goodDay = true, pattern = PainPattern.CYCLIC),
        // Short flare 1 (-48): resolved at -47 (24h)
        checkIn(asOfDate.minusDays(48), pain = 7, impact = FunctionImpact.STAYED_HOME, goodDay = false),
        checkIn(asOfDate.minusDays(47), pain = 2, goodDay = true),
        checkIn(asOfDate.minusDays(46), pain = 2, goodDay = true),
        checkIn(asOfDate.minusDays(45), pain = 2, goodDay = true),
        checkIn(asOfDate.minusDays(44), pain = 2, goodDay = true),
      )
    // Recent 30d: 2/9 good days (~22%), constant pattern, longer 4-day (96h) flare
    val recentWindow =
      listOf(
        checkIn(asOfDate.minusDays(25), pain = 2, goodDay = true),
        checkIn(asOfDate.minusDays(24), pain = 2, goodDay = true),
        checkIn(asOfDate.minusDays(23), pain = 2, goodDay = true),
        checkIn(asOfDate.minusDays(22), pain = 2, goodDay = true),
        checkIn(asOfDate.minusDays(21), pain = 2, goodDay = true),
        // Longer flare 2 (-14..-11), calm on -10 and -9 => 96h recovery
        checkIn(asOfDate.minusDays(14), pain = 7, impact = FunctionImpact.STAYED_HOME, goodDay = false, pattern = PainPattern.CONSTANT),
        checkIn(asOfDate.minusDays(13), pain = 7, impact = FunctionImpact.STAYED_HOME, goodDay = false, pattern = PainPattern.CONSTANT),
        checkIn(asOfDate.minusDays(12), pain = 6, impact = FunctionImpact.LIMITED_HOME, goodDay = false, pattern = PainPattern.CONSTANT),
        checkIn(asOfDate.minusDays(11), pain = 6, impact = FunctionImpact.LIMITED_HOME, goodDay = false, pattern = PainPattern.CONSTANT),
        checkIn(asOfDate.minusDays(10), pain = 2, goodDay = false),
        checkIn(asOfDate.minusDays(9), pain = 2, goodDay = false),
      )

    val snapshot =
      engine.evaluate(priorWindow + recentWindow, emptyList(), emptyList(), emptyList(), fixedClock)

    val indicators = snapshot.recurrenceWatch.indicators.associateBy { it.type }
    assertTrue(indicators.getValue(RecurrenceIndicatorType.GOOD_DAY_RATIO_FALLING).isObserved)
    assertTrue(indicators.getValue(RecurrenceIndicatorType.RECOVERY_LENGTHENING).isObserved)
    assertTrue(indicators.getValue(RecurrenceIndicatorType.PATTERN_SHIFT_CYCLIC_TO_CONSTANT).isObserved)
  }

  // ---- T24: Triggers (72h) + Side-Effect Ranking ----

  @Test
  fun triggers_tagWithin72hBeforeFlareCounted_tag96hBeforeOrOnOrAfterFlareNotCounted() {
    val goodDays =
      (25L downTo 21L).map { d -> checkIn(asOfDate.minusDays(d), pain = 2, goodDay = true) }
    val flare1Date = asOfDate.minusDays(10)
    val flare2Date = asOfDate.minusDays(3)

    val entries =
      listOf(
        // 96h before flare 1 -> outside 72h window, NOT counted
        checkIn(flare1Date.minusDays(4), pain = 2, tags = listOf("Cold weather")),
        // 72h boundary before flare 1 -> COUNTED
        checkIn(flare1Date.minusDays(3), pain = 2, tags = listOf("Poor sleep")),
        // 24h before flare 1 -> COUNTED
        checkIn(flare1Date.minusDays(1), pain = 3, tags = listOf("Stress")),
        // Flare 1 day itself -> same-day tag NOT counted as "before flare"
        checkIn(flare1Date, pain = 7, impact = FunctionImpact.STAYED_HOME, tags = listOf("Exercise")),
        // Day after flare 1 -> AFTER flare, NOT counted for flare 1 (and 6 days before flare 2)
        checkIn(flare1Date.plusDays(1), pain = 2, goodDay = true, tags = listOf("Caffeine")),
        checkIn(flare1Date.plusDays(2), pain = 2, goodDay = true),
        // 48h before flare 2 -> COUNTED
        checkIn(flare2Date.minusDays(2), pain = 2, tags = listOf("Stress")),
        // Flare 2
        checkIn(flare2Date, pain = 8, impact = FunctionImpact.BEDBOUND),
        checkIn(flare2Date.plusDays(1), pain = 2, goodDay = true),
        // Day after flare 2 -> AFTER flare, NOT counted
        checkIn(flare2Date.plusDays(2), pain = 2, goodDay = true, tags = listOf("Alcohol")),
      )

    val snapshot =
      engine.evaluate(goodDays + entries, emptyList(), emptyList(), emptyList(), fixedClock)

    val byTag = snapshot.triggerCoOccurrences.associateBy { it.tag }
    assertEquals(2, byTag["Stress"]?.preFlareCount)
    assertEquals(1, byTag["Poor sleep"]?.preFlareCount)
    assertNull(byTag["Cold weather"])
    assertNull(byTag["Exercise"])
    assertNull(byTag["Caffeine"])
    assertNull(byTag["Alcohol"])
    assertEquals("Stress", snapshot.triggerCoOccurrences.first().tag)
    assertTrue(snapshot.triggerCoOccurrences.first().summaryText.contains("Often seen before flares"))
  }

  @Test
  fun sideEffects_rankedByFrequencyAndPersistenceSinceTreatmentStart() {
    val tx = treatment("tx-1", "Dienogest", startDate = asOfDate.minusDays(30))
    val events =
      listOf(
        // Before treatment start -> excluded
        SideEffectEvent("se-pre", "tx-1", SideEffectType.NAUSEA, severity = 5, date = asOfDate.minusDays(35), createdAt = asOfTime),
        // Headache: 4 logs across 20 days -> high frequency + high persistence -> Rank #1
        SideEffectEvent("se-h1", "tx-1", SideEffectType.HEADACHE, severity = 3, date = asOfDate.minusDays(25), createdAt = asOfTime),
        SideEffectEvent("se-h2", "tx-1", SideEffectType.HEADACHE, severity = 4, date = asOfDate.minusDays(18), createdAt = asOfTime),
        SideEffectEvent("se-h3", "tx-1", SideEffectType.HEADACHE, severity = 3, date = asOfDate.minusDays(12), createdAt = asOfTime),
        SideEffectEvent("se-h4", "tx-1", SideEffectType.HEADACHE, severity = 4, date = asOfDate.minusDays(6), createdAt = asOfTime),
        // Mood change: 2 logs across 12 days -> Rank #2
        SideEffectEvent("se-m1", "tx-1", SideEffectType.MOOD_CHANGE, severity = 3, date = asOfDate.minusDays(15), createdAt = asOfTime),
        SideEffectEvent("se-m2", "tx-1", SideEffectType.MOOD_CHANGE, severity = 3, date = asOfDate.minusDays(4), createdAt = asOfTime),
        // Nausea: 2 logs across 2 days -> Rank #3 (same count as mood, lower persistence)
        SideEffectEvent("se-n1", "tx-1", SideEffectType.NAUSEA, severity = 3, date = asOfDate.minusDays(3), createdAt = asOfTime),
        SideEffectEvent("se-n2", "tx-1", SideEffectType.NAUSEA, severity = 3, date = asOfDate.minusDays(2), createdAt = asOfTime),
      )

    val snapshot =
      engine.evaluate(emptyList(), listOf(tx), events, emptyList(), fixedClock)

    assertEquals(3, snapshot.sideEffectBurdens.size)
    assertEquals(SideEffectType.HEADACHE, snapshot.sideEffectBurdens[0].sideEffectType)
    assertEquals(4, snapshot.sideEffectBurdens[0].eventCount)
    assertEquals(20, snapshot.sideEffectBurdens[0].persistenceSpanDays)
    assertEquals(SideEffectType.MOOD_CHANGE, snapshot.sideEffectBurdens[1].sideEffectType)
    assertEquals(SideEffectType.NAUSEA, snapshot.sideEffectBurdens[2].sideEffectType)
  }

  // ---- T25: 5 Fixture Datasets & Non-Causal / Non-Diagnostic Copy Audit ----

  @Test
  fun fiveFixtureDatasets_produceValidInsights_andNeverContainCausalOrDiagnosticCopy() {
    val fixtures =
      listOf(
        // Dataset 1: Empty user
        Fixture(emptyList(), emptyList(), emptyList(), emptyList()),
        // Dataset 2: Thin <5 good days with severe acute flare
        Fixture(
          checkIns = listOf(
            checkIn(asOfDate.minusDays(2), pain = 2, goodDay = true),
            checkIn(asOfDate.minusDays(1), pain = 8, impact = FunctionImpact.BEDBOUND),
          ),
          treatments = emptyList(),
          sideEffects = emptyList(),
          surgeries = emptyList(),
        ),
        // Dataset 3: 30+ days with treatment comparison & overlap
        Fixture(
          checkIns = (40L downTo 1L).map { d ->
            checkIn(asOfDate.minusDays(d), pain = if (d > 25) 7 else 3, goodDay = d <= 20, tags = listOf("Stress"))
          },
          treatments = listOf(
            treatment("t1", "Desogestrel", asOfDate.minusDays(35)),
            treatment("t2", "Naproxen", asOfDate.minusDays(10)),
          ),
          sideEffects = listOf(
            SideEffectEvent("s1", "t1", SideEffectType.BLEEDING_SPOTTING, 3, asOfDate.minusDays(15), createdAt = asOfTime),
          ),
          surgeries = emptyList(),
        ),
        // Dataset 4: Post-surgery recurrence watch
        Fixture(
          checkIns = (15L downTo 0L).map { d ->
            checkIn(asOfDate.minusDays(d), pain = 6, impact = FunctionImpact.LIMITED_HOME, goodDay = false, pattern = PainPattern.CONSTANT)
          },
          treatments = emptyList(),
          sideEffects = emptyList(),
          surgeries = listOf(
            Surgery(
              id = "sx",
              date = asOfDate.minusDays(100),
              procedureName = "Laparoscopy",
              baselinePain = 7,
              baselineGoodDayRate = 0.25f,
              createdAt = asOfTime,
              updatedAt = asOfTime,
            ),
          ),
        ),
        // Dataset 5: Ongoing 14+ day flare
        Fixture(
          checkIns = (24L downTo 20L).map { checkIn(asOfDate.minusDays(it), pain = 2, goodDay = true) } +
            (16L downTo 0L).map { checkIn(asOfDate.minusDays(it), pain = 6, impact = FunctionImpact.STAYED_HOME) },
          treatments = emptyList(),
          sideEffects = emptyList(),
          surgeries = emptyList(),
        ),
      )

    fixtures.forEachIndexed { idx, fixture ->
      val snapshot =
        engine.evaluate(
          checkIns = fixture.checkIns,
          treatments = fixture.treatments,
          sideEffectEvents = fixture.sideEffects,
          surgeries = fixture.surgeries,
          clock = fixedClock,
        )
      assertNotNull("Dataset $idx should evaluate cleanly", snapshot)
      assertNoCausalOrDiagnosticLanguage(snapshot)
    }
  }

  private fun assertNoCausalOrDiagnosticLanguage(snapshot: InsightsSnapshot) {
    val allStrings = buildList {
      (snapshot.baseline as? BaselineSignal.NotEnoughGoodDays)?.let { add(it.message) }
      snapshot.flares.forEach { add(it.statusLabel) }
      snapshot.treatmentComparisons.forEach {
        add(it.preWindow.sampleSizeLabel)
        add(it.postWindow.sampleSizeLabel)
        it.overlapWarning?.let(::add)
      }
      snapshot.recurrenceWatch.indicators.forEach {
        add(it.title)
        add(it.detail)
      }
      snapshot.triggerCoOccurrences.forEach { add(it.summaryText) }
      snapshot.sideEffectBurdens.forEach { add(it.summaryText) }
    }

    val banned = listOf("causes", "caused by", "diagnos", "cured", "proves")
    allStrings.forEach { text ->
      val lower = text.lowercase()
      banned.forEach { word ->
        assertFalse("Copy '$text' must not contain '$word'", lower.contains(word))
      }
    }
  }

  @Test
  fun flareDetection_customConfigThresholds_changesTriggerWithoutMigration() {
    val customConfig =
      SignalEngineConfig(
        flarePainDeltaAboveBaseline = 3,
        flareAbsolutePainThreshold = 8,
        ongoingFlareCapDays = 7,
      )
    val goodDays =
      (20L downTo 16L).map { d -> checkIn(asOfDate.minusDays(d), pain = 2, goodDay = true) }
    val checkIns =
      goodDays +
        listOf(
          // Pain 4 is +2 above baseline (2.0), which does NOT trigger with delta=3
          checkIn(asOfDate.minusDays(10), pain = 4, impact = FunctionImpact.NONE),
          // Pain 5 is +3 above baseline -> triggers!
          checkIn(asOfDate.minusDays(9), pain = 5, impact = FunctionImpact.LIMITED_HOME),
          checkIn(asOfDate.minusDays(8), pain = 2, goodDay = true),
          checkIn(asOfDate.minusDays(7), pain = 2, goodDay = true),
        )

    val flares =
      BaselineAndFlareAnalyzer.detectFlares(checkIns, asOfDate, asOfTime, customConfig)
    assertEquals(1, flares.size)
    assertEquals(asOfDate.minusDays(9), flares.first().startDate)
  }

  @Test
  fun flareDetection_cappedOver14DaysFollowedByCalmDays_allowsLaterFlareDetection() {
    val goodDays =
      (55L downTo 51L).map { d -> checkIn(asOfDate.minusDays(d), pain = 2, goodDay = true) }
    val firstLongFlare =
      (45L downTo 29L).map { d -> checkIn(asOfDate.minusDays(d), pain = 7, impact = FunctionImpact.STAYED_HOME) }
    val calmBetween =
      (28L downTo 15L).map { d -> checkIn(asOfDate.minusDays(d), pain = 2, goodDay = true) }
    val secondShortFlare =
      listOf(
        checkIn(asOfDate.minusDays(5), pain = 7, impact = FunctionImpact.STAYED_HOME),
        checkIn(asOfDate.minusDays(4), pain = 2, goodDay = true),
        checkIn(asOfDate.minusDays(3), pain = 2, goodDay = true),
      )

    val flares =
      BaselineAndFlareAnalyzer.detectFlares(
        goodDays + firstLongFlare + calmBetween + secondShortFlare,
        asOfDate,
        asOfTime,
        defaultConfig,
      )

    assertEquals(2, flares.size)
    // Sorted most recent first
    assertEquals(asOfDate.minusDays(5), flares[0].startDate)
    assertFalse(flares[0].isOngoing)
    assertEquals(asOfDate.minusDays(45), flares[1].startDate)
    assertTrue(flares[1].isOver14DayCap)
    assertEquals(FlareEpisode.LABEL_FLARE_ONGOING, flares[1].statusLabel)
  }

  @Test
  fun recurrenceWatch_noSurgeryRecorded_doesNotCrash_andEvaluatesOtherIndicators() {
    val snapshot =
      engine.evaluate(
        checkIns = listOf(checkIn(asOfDate, pain = 3, goodDay = true)),
        treatments = emptyList(),
        sideEffectEvents = emptyList(),
        surgeries = emptyList(),
        clock = fixedClock,
      )

    assertNull(snapshot.recurrenceWatch.latestSurgeryDate)
    assertFalse(snapshot.recurrenceWatch.hasAnyObservedIndicator)
    assertFalse(
      snapshot.recurrenceWatch.indicators.any {
        it.type == RecurrenceIndicatorType.PAIN_TRENDING_TO_PRE_SURGERY_BASELINE
      },
    )
  }

  @Test
  fun recurrenceWatch_stableLowPainAfterSurgery_doesNotTriggerBaselineIndicator() {
    val surgery =
      Surgery(
        id = "sx-stable",
        date = asOfDate.minusDays(60),
        procedureName = "Laparoscopy",
        baselinePain = 8,
        baselineGoodDayRate = 0.2f,
        createdAt = asOfTime,
        updatedAt = asOfTime,
      )
    val postOp = (10L downTo 1L).map { checkIn(asOfDate.minusDays(it), pain = 2, goodDay = true) }

    val snapshot =
      engine.evaluate(postOp, emptyList(), emptyList(), listOf(surgery), fixedClock)

    val indicator =
      snapshot.recurrenceWatch.indicators.first {
        it.type == RecurrenceIndicatorType.PAIN_TRENDING_TO_PRE_SURGERY_BASELINE
      }
    assertFalse(indicator.isObserved)
    assertFalse(snapshot.recurrenceWatch.hasAnyObservedIndicator)
  }

  @Test
  fun treatmentComparison_computesAvgFlareRecoveryHoursWithinWindows() {
    val txStart = asOfDate.minusDays(50)
    val tx = treatment("tx-rec", "Hormone", startDate = txStart)
    val goodDays =
      (80L downTo 76L).map { checkIn(asOfDate.minusDays(it), pain = 2, goodDay = true) } +
        (10L downTo 6L).map { checkIn(asOfDate.minusDays(it), pain = 2, goodDay = true) }
    val preFlare =
      listOf(
        checkIn(txStart.minusDays(10), pain = 7, impact = FunctionImpact.STAYED_HOME),
        checkIn(txStart.minusDays(9), pain = 7, impact = FunctionImpact.STAYED_HOME),
        checkIn(txStart.minusDays(8), pain = 2, goodDay = true),
        checkIn(txStart.minusDays(7), pain = 2, goodDay = true),
      )
    val postFlare =
      listOf(
        checkIn(txStart.plusDays(35), pain = 7, impact = FunctionImpact.STAYED_HOME),
        checkIn(txStart.plusDays(36), pain = 2, goodDay = true),
        checkIn(txStart.plusDays(37), pain = 2, goodDay = true),
      )

    val snapshot =
      engine.evaluate(goodDays + preFlare + postFlare, listOf(tx), emptyList(), emptyList(), fixedClock)

    val cmp = snapshot.treatmentComparisons.first()
    assertEquals(48.0, cmp.preWindow.avgFlareRecoveryHours ?: 0.0, 0.1)
    assertEquals(24.0, cmp.postWindow.avgFlareRecoveryHours ?: 0.0, 0.1)
  }

  @Test
  fun triggers_whenNoFlaresDetected_returnsEmptyList() {
    val calmDays = (10L downTo 1L).map { checkIn(asOfDate.minusDays(it), pain = 2, goodDay = true, tags = listOf("Stress")) }
    val snapshot = engine.evaluate(calmDays, emptyList(), emptyList(), emptyList(), fixedClock)
    assertTrue(snapshot.triggerCoOccurrences.isEmpty())
  }

  @Test
  fun sideEffects_excludesEventsBeforeTreatmentStartOrForUnknownTreatments() {
    val tx = treatment("tx-1", "Dienogest", startDate = asOfDate.minusDays(10))
    val events =
      listOf(
        SideEffectEvent("e1", "tx-1", SideEffectType.NAUSEA, 3, asOfDate.minusDays(11), createdAt = asOfTime),
        SideEffectEvent("e2", "missing-tx", SideEffectType.HEADACHE, 4, asOfDate.minusDays(2), createdAt = asOfTime),
        SideEffectEvent("e3", "tx-1", SideEffectType.FATIGUE, 2, asOfDate.minusDays(2), createdAt = asOfTime),
      )

    val snapshot = engine.evaluate(emptyList(), listOf(tx), events, emptyList(), fixedClock)
    assertEquals(1, snapshot.sideEffectBurdens.size)
    assertEquals(SideEffectType.FATIGUE, snapshot.sideEffectBurdens.first().sideEffectType)
  }

  private data class Fixture(
    val checkIns: List<CheckIn>,
    val treatments: List<Treatment>,
    val sideEffects: List<SideEffectEvent>,
    val surgeries: List<Surgery>,
  )
}
