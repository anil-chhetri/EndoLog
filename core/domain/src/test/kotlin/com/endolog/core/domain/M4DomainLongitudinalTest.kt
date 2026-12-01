package com.endolog.core.domain

import com.endolog.core.domain.m4.AdherenceCalculator
import com.endolog.core.domain.m4.TimelineBuilder
import com.endolog.core.domain.m4.TimelineItemType
import com.endolog.core.domain.m4.TreatmentAdherenceSummary
import com.endolog.core.domain.model.Comorbidity
import com.endolog.core.domain.model.ComorbidityType
import com.endolog.core.domain.model.DoseEventStatus
import com.endolog.core.domain.model.FunctionImpact
import com.endolog.core.domain.model.LifeEvent
import com.endolog.core.domain.model.LifeEventType
import com.endolog.core.domain.model.MedicationDose
import com.endolog.core.domain.model.MedicationTiming
import com.endolog.core.domain.model.RegimenType
import com.endolog.core.domain.model.ScanReview
import com.endolog.core.domain.model.ScanReviewType
import com.endolog.core.domain.model.Surgery
import com.endolog.core.domain.model.Treatment
import com.endolog.core.domain.model.TreatmentDoseEvent
import java.time.LocalDate
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class M4DomainLongitudinalTest {

  private val today = LocalDate.of(2026, 11, 30)
  private val now = LocalDateTime.of(2026, 11, 30, 10, 0)

  @Test
  fun continuousAdherence_25of28_showsExactDenominatorAndNeverBarePercentage() {
    val start = today.minusDays(27) // 28 inclusive calendar days
    val treatment =
      Treatment(
        id = "tx-1",
        name = "Desogestrel",
        dose = "75 mcg daily",
        regimen = RegimenType.CONTINUOUS,
        startDate = start,
        isActive = true,
        createdAt = now,
        updatedAt = now,
      )
    val events =
      (0L until 25L).map { offset ->
        TreatmentDoseEvent(
          id = "ev-$offset",
          treatmentId = "tx-1",
          date = start.plusDays(offset),
          status = DoseEventStatus.TAKEN,
          recordedAt = now,
        )
      }

    val summary = AdherenceCalculator.calculate(treatment, events, today)
    assertTrue(summary is TreatmentAdherenceSummary.ExpectedRegimen)
    val regimenSummary = summary as TreatmentAdherenceSummary.ExpectedRegimen
    assertEquals(25, regimenSummary.takenCount)
    assertEquals(3, regimenSummary.missedCount)
    assertEquals(28, regimenSummary.expectedCount)
    assertTrue(regimenSummary.summaryText.contains("3 missed of 28 expected"))
    assertFalse(regimenSummary.summaryText.contains("%"))
  }

  @Test
  fun cyclicRegimen_gapDaysAreExcludedFromExpectedAndNeverCountedAsMissed() {
    // 21 active + 7 gap starting 28 days ago => 21 expected active days, 7 scheduled gap days
    val start = today.minusDays(27)
    val treatment =
      Treatment(
        id = "tx-cyc",
        name = "Combined pill",
        dose = "1 tablet daily",
        regimen = RegimenType.CYCLIC,
        cycleActiveDays = 21,
        cycleGapDays = 7,
        startDate = start,
        isActive = true,
        createdAt = now,
        updatedAt = now,
      )
    val takenEvents =
      (0L until 21L).map { offset ->
        TreatmentDoseEvent(
          id = "ev-taken-$offset",
          treatmentId = "tx-cyc",
          date = start.plusDays(offset),
          status = DoseEventStatus.TAKEN,
          recordedAt = now,
        )
      }
    val gapEvents =
      (21L until 28L).map { offset ->
        TreatmentDoseEvent(
          id = "ev-gap-$offset",
          treatmentId = "tx-cyc",
          date = start.plusDays(offset),
          status = DoseEventStatus.CYCLIC_GAP,
          recordedAt = now,
        )
      }

    val summary =
      AdherenceCalculator.calculate(treatment, takenEvents + gapEvents, today)
        as TreatmentAdherenceSummary.ExpectedRegimen
    assertEquals(21, summary.expectedCount)
    assertEquals(21, summary.takenCount)
    assertEquals(0, summary.missedCount)
    assertEquals(7, summary.cyclicGapCount)
    assertTrue(summary.summaryText.contains("0 missed of 21 expected"))
  }

  @Test
  fun sameDayTakenAndMissedEvents_threeTakenOneMissed_shows1MissedOf4Expected() {
    val treatment =
      Treatment(
        id = "tx-same-day",
        name = "Dienogest",
        dose = "2 mg",
        regimen = RegimenType.CONTINUOUS,
        startDate = today,
        isActive = true,
        createdAt = now,
        updatedAt = now,
      )
    val events =
      listOf(
        TreatmentDoseEvent("e1", "tx-same-day", today, DoseEventStatus.TAKEN, now),
        TreatmentDoseEvent("e2", "tx-same-day", today, DoseEventStatus.TAKEN, now),
        TreatmentDoseEvent("e3", "tx-same-day", today, DoseEventStatus.TAKEN, now),
        TreatmentDoseEvent("e4", "tx-same-day", today, DoseEventStatus.MISSED, now),
      )

    val summary =
      AdherenceCalculator.calculate(treatment, events, today)
        as TreatmentAdherenceSummary.ExpectedRegimen
    assertEquals(3, summary.takenCount)
    assertEquals(1, summary.missedCount)
    assertEquals(4, summary.expectedCount)
    assertTrue(summary.summaryText.contains("1 missed of 4 expected"))
    assertFalse(summary.summaryText.contains("%"))
  }

  @Test
  fun prnRegimen_returnsCountOnlyWithoutAdherencePercentageOrExpectedDenominator() {
    val treatment =
      Treatment(
        id = "tx-prn",
        name = "Buscopan",
        dose = "10 mg PRN",
        regimen = RegimenType.PRN,
        startDate = today.minusDays(10),
        isActive = true,
        createdAt = now,
        updatedAt = now,
      )
    val events =
      listOf(
        TreatmentDoseEvent("p1", "tx-prn", today.minusDays(2), DoseEventStatus.TAKEN, now),
        TreatmentDoseEvent("p2", "tx-prn", today, DoseEventStatus.TAKEN, now),
      )

    val summary = AdherenceCalculator.calculate(treatment, events, today)
    assertTrue(summary is TreatmentAdherenceSummary.PrnOnly)
    assertEquals(2, (summary as TreatmentAdherenceSummary.PrnOnly).takenCount)
    assertTrue(summary.summaryText.contains("2 doses logged"))
    assertFalse(summary.summaryText.contains("%"))
    assertFalse(summary.summaryText.contains("missed"))
  }

  @Test
  fun lifeEvent_rejectsTitleOver120Chars() {
    try {
      LifeEvent(
        id = "le-over",
        date = today,
        title = "x".repeat(121),
        eventType = LifeEventType.WORK,
        createdAt = now,
      )
      fail("Expected IllegalArgumentException for >120 chars")
    } catch (_: IllegalArgumentException) {
      // Expected
    }
  }

  @Test
  fun timelineBuilder_sortsChronologically_andOmitsNonFlaringComorbiditiesAndPlaceholderLifeEvents() {
    val surgery =
      Surgery(
        id = "s1",
        date = today.minusDays(5),
        procedureName = "Excision laparoscopy",
        lesionLocations = listOf("Left uterosacral"),
        baselinePain = 8,
        baselineFunctionImpact = FunctionImpact.LIMITED_HOME,
        baselineGoodDayRate = 0.25f,
        createdAt = now,
        updatedAt = now,
      )
    val scan =
      ScanReview(
        id = "sc1",
        date = today.minusDays(2),
        reviewType = ScanReviewType.MRI,
        cystSizeMm = 32,
        escalationPlan = "Return if pain worsens",
        createdAt = now,
        updatedAt = now,
      )
    val med1 =
      MedicationDose(
        id = "m1",
        date = today,
        drugName = "Ibuprofen",
        doseText = "400 mg",
        takenAt = now.minusHours(2),
        timing = MedicationTiming.BEFORE_PEAK,
        reliefScore = 7,
        createdAt = now.minusHours(2),
      )
    val med2 =
      MedicationDose(
        id = "m2",
        date = today,
        drugName = "Paracetamol",
        doseText = "1000 mg",
        takenAt = now,
        timing = MedicationTiming.AFTER_PEAK,
        reliefScore = null,
        createdAt = now,
      )
    val nonFlaring =
      Comorbidity(
        id = "c1",
        date = today,
        conditionType = ComorbidityType.MIGRAINE,
        isFlaring = false,
        createdAt = now,
      )

    val entries =
      TimelineBuilder.build(
        checkIns = emptyList(),
        treatments = emptyList(),
        medicationDoses = listOf(med1, med2),
        surgeries = listOf(surgery),
        scanReviews = listOf(scan),
        physioLogs = emptyList(),
        comorbidities = listOf(nonFlaring),
        lifeEvents = emptyList(),
      )

    // No placeholder life events & non-flaring comorbidities are excluded
    assertEquals(4, entries.size)
    assertFalse(entries.any { it.type == TimelineItemType.LIFE_EVENT })
    assertFalse(entries.any { it.type == TimelineItemType.COMORBIDITY })

    // Chronological descending order: med2 (today 10:00), med1 (today 08:00), scan (-2d), surgery (-5d)
    assertEquals("med_m2", entries[0].id)
    assertEquals("med_m1", entries[1].id)
    assertEquals("scan_sc1", entries[2].id)
    assertEquals("surgery_s1", entries[3].id)
  }
}
