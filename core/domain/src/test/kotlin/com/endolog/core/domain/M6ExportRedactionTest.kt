package com.endolog.core.domain

import com.endolog.core.domain.export.ClinicianExportFormatter
import com.endolog.core.domain.export.ExportDateRangePreset
import com.endolog.core.domain.export.ExportTimelineMarkerType
import com.endolog.core.domain.export.RedactionConfig
import com.endolog.core.domain.export.RedactionEngine
import com.endolog.core.domain.model.BleedingLevel
import com.endolog.core.domain.model.CareTeamMember
import com.endolog.core.domain.model.CareTeamRole
import com.endolog.core.domain.model.CheckIn
import com.endolog.core.domain.model.DoseEventStatus
import com.endolog.core.domain.model.FertilityStatus
import com.endolog.core.domain.model.FunctionImpact
import com.endolog.core.domain.model.LifeEvent
import com.endolog.core.domain.model.LifeEventType
import com.endolog.core.domain.model.MedicationDose
import com.endolog.core.domain.model.MedicationTiming
import com.endolog.core.domain.model.OnboardingStatePreset
import com.endolog.core.domain.model.Profile
import com.endolog.core.domain.model.RegimenType
import com.endolog.core.domain.model.ScanReview
import com.endolog.core.domain.model.ScanReviewType
import com.endolog.core.domain.model.SideEffectEvent
import com.endolog.core.domain.model.SideEffectType
import com.endolog.core.domain.model.Surgery
import com.endolog.core.domain.model.TopQuestion
import com.endolog.core.domain.model.TranscriptStatus
import com.endolog.core.domain.model.Treatment
import com.endolog.core.domain.model.TreatmentDoseEvent
import com.endolog.core.domain.model.VoiceNote
import com.endolog.core.domain.signal.SignalEngine
import com.endolog.core.domain.state.StateResolver
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class M6ExportRedactionTest {

  private val today = LocalDate.of(2026, 12, 1)
  private val fixedClock = Clock.fixed(Instant.parse("2026-12-01T10:00:00Z"), ZoneOffset.UTC)
  private val engine = RedactionEngine(StateResolver(), SignalEngine())

  private fun seedProfile(
    preset: OnboardingStatePreset = OnboardingStatePreset.STANDARD_CYCLIC,
    fertility: FertilityStatus = FertilityStatus.ACTIVELY_TRYING,
  ): Profile {
    val ts = LocalDateTime.of(today.minusDays(90), LocalTime.of(9, 0))
    return Profile(
      onboardingStatePreset = preset,
      menstruationState = preset.defaultMenstruationState,
      fertilityStatus = fertility,
      onHrt = false,
      suppressionTherapy = true,
      topGoals = listOf("Reduce flare downtime", "Discuss fertility window and IVF plan"),
      createdAt = ts,
      updatedAt = ts,
    )
  }

  private fun seedCheckIns(): List<CheckIn> {
    val list = mutableListOf<CheckIn>()
    (20L downTo 15L).forEach { offset ->
      val d = today.minusDays(offset)
      val ts = LocalDateTime.of(d, LocalTime.of(9, 0))
      list +=
        CheckIn(
          id = "good-$offset",
          date = d,
          overallPain = 2,
          painLocations = listOf("Lower abdomen"),
          functionImpact = FunctionImpact.NONE,
          goodDay = true,
          isPartial = false,
          bleeding = BleedingLevel.LIGHT,
          giSymptoms = listOf("Bloating"),
          createdAt = ts,
          updatedAt = ts,
        )
    }
    val d = today.minusDays(2)
    val ts = LocalDateTime.of(d, LocalTime.of(9, 0))
    list +=
      CheckIn(
        id = "sensitive-day",
        date = d,
        overallPain = 8,
        painLocations = listOf("Pelvis"),
        functionImpact = FunctionImpact.STAYED_HOME,
        goodDay = false,
        isPartial = false,
        bleeding = BleedingLevel.AFTER_SEX,
        giSymptoms = listOf("Nausea"),
        mood = 3,
        anxiety = 8,
        sexualPain = 9,
        freeTextNote = "PRIVATE_JOURNAL_NOTE_XYZ",
        confirmedTags = listOf("Sexual intimacy pain", "High anxiety", "IVF consult", "Heat pad"),
        createdAt = ts,
        updatedAt = ts,
      )
    return list
  }

  @Test
  fun redactionReleaseGate_allFiveTogglesOff_stripsAllRedactedStringsMetadataAndFilename() {
    val nowTs = LocalDateTime.of(today, LocalTime.of(9, 0))
    val profile = seedProfile()
    val checkIns = seedCheckIns()
    val voiceNotes =
      listOf(
        VoiceNote(
          id = "vn-1",
          checkInId = "sensitive-day",
          date = today.minusDays(2),
          encryptedAudioFileName = "vn_1.enc",
          durationSeconds = 45,
          transcript = "PRIVATE_VOICE_TRANSCRIPT_ABC",
          transcriptStatus = TranscriptStatus.DONE,
          createdAt = LocalDateTime.of(today.minusDays(2), LocalTime.of(9, 15)),
          updatedAt = LocalDateTime.of(today.minusDays(2), LocalTime.of(9, 15)),
        ),
      )
    val tx =
      Treatment(
        id = "tx-1",
        name = "Dienogest",
        dose = "2 mg daily",
        regimen = RegimenType.CONTINUOUS,
        cycleActiveDays = null,
        cycleGapDays = null,
        startDate = today.minusDays(40),
        endDate = today.minusDays(1),
        changeReason = "PRIVATE_STOP_REASON_QRS",
        isActive = false,
        createdAt = LocalDateTime.of(today.minusDays(40), LocalTime.of(8, 0)),
        updatedAt = LocalDateTime.of(today.minusDays(1), LocalTime.of(8, 0)),
      )
    val doseEvents =
      listOf(
        TreatmentDoseEvent("de-1", "tx-1", today.minusDays(5), DoseEventStatus.TAKEN, nowTs),
        TreatmentDoseEvent("de-2", "tx-1", today.minusDays(4), DoseEventStatus.MISSED, nowTs),
      )
    val sideEffects =
      listOf(
        SideEffectEvent(
          id = "se-1",
          treatmentId = "tx-1",
          sideEffectType = SideEffectType.MOOD_CHANGE,
          severity = 4,
          date = today.minusDays(10),
          note = "Mood dipped",
          createdAt = LocalDateTime.of(today.minusDays(10), LocalTime.of(9, 0)),
        ),
        SideEffectEvent(
          id = "se-2",
          treatmentId = "tx-1",
          sideEffectType = SideEffectType.HEADACHE,
          severity = 3,
          date = today.minusDays(9),
          createdAt = LocalDateTime.of(today.minusDays(9), LocalTime.of(9, 0)),
        ),
      )
    val careTeam =
      listOf(
        CareTeamMember(
          id = "ct-1",
          role = CareTeamRole.SPECIALIST_CENTRE,
          clinicianOrClinicName = "BSGE Endometriosis Centre",
          lastContactDate = today.minusDays(12),
          createdAt = nowTs,
          updatedAt = nowTs,
        ),
        CareTeamMember(
          id = "ct-2",
          role = CareTeamRole.FERTILITY_TEAM,
          clinicianOrClinicName = "SECRET_FERTILITY_CLINIC_99",
          lastContactDate = today.minusDays(10),
          createdAt = nowTs,
          updatedAt = nowTs,
        ),
      )
    val surgeries =
      listOf(
        Surgery(
          id = "sx-1",
          date = today.minusDays(60),
          procedureName = "Diagnostic laparoscopy",
          findings = "PRIVATE_SURGERY_FINDINGS_777",
          baselinePain = 7,
          createdAt = nowTs,
          updatedAt = nowTs,
        ),
      )
    val lifeEvents =
      listOf(
        LifeEvent(
          id = "le-1",
          date = today.minusDays(4),
          title = "SECRET_LIFE_EVENT_TITLE",
          eventType = LifeEventType.LIFE,
          note = "SECRET_LIFE_EVENT_NOTE",
          createdAt = nowTs,
        ),
      )

    val snapshot =
      engine.buildSnapshot(
        profile = profile,
        activeTopQuestion = null,
        checkIns = checkIns,
        voiceNotes = voiceNotes,
        treatments = listOf(tx),
        doseEvents = doseEvents,
        sideEffectEvents = sideEffects,
        medicationDoses = listOf(
          MedicationDose(
            id = "md-1",
            date = today.minusDays(2),
            drugName = "Ibuprofen",
            doseText = "400 mg",
            takenAt = LocalDateTime.of(today.minusDays(2), LocalTime.of(10, 0)),
            timing = MedicationTiming.BEFORE_PEAK,
            reliefScore = 7,
            createdAt = nowTs,
          ),
        ),
        surgeries = surgeries,
        scanReviews = listOf(
          ScanReview(
            id = "sr-1",
            date = today.minusDays(20),
            reviewType = ScanReviewType.MRI,
            cystSizeMm = 32,
            findingsNotes = "Deep nodule",
            createdAt = nowTs,
            updatedAt = nowTs,
          ),
        ),
        careTeamMembers = careTeam,
        lifeEvents = lifeEvents,
        rangePreset = ExportDateRangePreset.LAST_90_DAYS,
        redaction = RedactionConfig(), // All 5 default false
        clock = fixedClock,
      )

    val planA = ClinicianExportFormatter.formatVersionASections(snapshot)
    val planB = ClinicianExportFormatter.formatVersionBPlan(snapshot)

    val combinedText =
      (listOf(planA.title, planA.topQuestionText, planB.title, planB.subtitle, planB.topQuestionLine) +
        planA.headerLines +
        planA.symptomLines +
        planA.treatmentLines +
        planA.optionalLines +
        planB.eventRows)
        .joinToString("\n")

    val forbiddenTerms =
      listOf(
        "Sexual pain",
        "Sexual intimacy",
        "After sex",
        "Actively trying",
        "IVF",
        "SECRET_FERTILITY_CLINIC_99",
        "Mood avg",
        "Anxiety avg",
        "Mood change",
        "High anxiety",
        "PRIVATE_JOURNAL_NOTE_XYZ",
        "PRIVATE_VOICE_TRANSCRIPT_ABC",
        "PRIVATE_STOP_REASON_QRS",
        "PRIVATE_SURGERY_FINDINGS_777",
        "SECRET_LIFE_EVENT_TITLE",
        "SECRET_LIFE_EVENT_NOTE",
      )
    forbiddenTerms.forEach { term ->
      assertFalse("Expected '$term' to be stripped when all toggles are OFF", combinedText.contains(term, ignoreCase = true))
    }

    assertEquals("No top question set", planA.topQuestionText)

    assertNull(snapshot.metadata.author)
    assertNull(snapshot.metadata.subject)
    assertTrue(snapshot.metadata.keywords.isEmpty())
    assertEquals("EndoLog_2026-12-01_Summary.pdf", snapshot.summaryFilename)
    assertEquals("EndoLog_2026-12-01_Timeline.pdf", snapshot.timelineFilename)

    val sensitiveDayCheckIn = snapshot.dailyCheckIns.first { it.date == today.minusDays(2) }
    assertNull(sensitiveDayCheckIn.bleedingLevel)

    val txSummary = snapshot.treatments.single()
    assertTrue(txSummary.adherenceText.contains("/") || txSummary.adherenceText.contains("missed"))
    assertFalse(planB.showLifeEventsTrack)
  }

  @Test
  fun redactionTogglesOn_includeOnlyEnabledCategories_andPostHysterectomyHidesBleedingTrack() {
    val snapshot =
      engine.buildSnapshot(
        profile = seedProfile(preset = OnboardingStatePreset.POST_HYSTERECTOMY, fertility = FertilityStatus.NOT_APPLICABLE),
        activeTopQuestion =
          TopQuestion(
            id = "tq-1",
            questionText = "Should we adjust pain management?",
            isActive = true,
            createdAt = LocalDateTime.of(today, LocalTime.of(8, 0)),
            updatedAt = LocalDateTime.of(today, LocalTime.of(8, 0)),
          ),
        checkIns = seedCheckIns(),
        voiceNotes =
          listOf(
            VoiceNote(
              id = "vn-1",
              checkInId = "sensitive-day",
              date = today.minusDays(2),
              encryptedAudioFileName = "vn_1.enc",
              durationSeconds = 30,
              transcript = "INCLUDED_TRANSCRIPT_123",
              transcriptStatus = TranscriptStatus.DONE,
              createdAt = LocalDateTime.of(today.minusDays(2), LocalTime.of(9, 15)),
              updatedAt = LocalDateTime.of(today.minusDays(2), LocalTime.of(9, 15)),
            ),
          ),
        treatments = emptyList(),
        doseEvents = emptyList(),
        sideEffectEvents = emptyList(),
        medicationDoses = emptyList(),
        surgeries = emptyList(),
        scanReviews = emptyList(),
        careTeamMembers = emptyList(),
        lifeEvents = emptyList(),
        rangePreset = ExportDateRangePreset.LAST_90_DAYS,
        redaction =
          RedactionConfig(
            includeSexualPain = false,
            includeFertility = false,
            includeMoodAndAnxiety = true,
            includeFreeTextAndVoice = true,
            includeLifeEvents = true,
          ),
        clock = fixedClock,
      )

    assertFalse(snapshot.showBleedingTrack)
    assertTrue(snapshot.dailyCheckIns.all { it.bleedingLevel == null })

    assertTrue(snapshot.symptomSnapshot.moodAnxietySummary?.contains("Mood avg") == true)
    assertNull(snapshot.symptomSnapshot.sexualPainSummary)
    assertNull(snapshot.fertilityStatusLabel)
    assertEquals(2, snapshot.includedNotes.size)
    assertTrue(snapshot.includedNotes.any { it.text == "INCLUDED_TRANSCRIPT_123" })
    assertTrue(snapshot.includedNotes.any { it.text == "PRIVATE_JOURNAL_NOTE_XYZ" })

    assertTrue(snapshot.timelineMarkers.none { it.type == ExportTimelineMarkerType.LIFE_EVENT })

    val planA = ClinicianExportFormatter.formatVersionASections(snapshot)
    assertEquals("Should we adjust pain management?", planA.topQuestionText)
  }

  @Test
  fun snapshotIdsRemainDistinctAcrossBuilds_preservingImmutabilityForEarlierSnapshots() {
    val first =
      engine.buildSnapshot(
        profile = seedProfile(),
        activeTopQuestion = null,
        checkIns = seedCheckIns(),
        voiceNotes = emptyList(),
        treatments = emptyList(),
        doseEvents = emptyList(),
        sideEffectEvents = emptyList(),
        medicationDoses = emptyList(),
        surgeries = emptyList(),
        scanReviews = emptyList(),
        careTeamMembers = emptyList(),
        lifeEvents = emptyList(),
        rangePreset = ExportDateRangePreset.LAST_90_DAYS,
        redaction = RedactionConfig(),
        clock = fixedClock,
      )

    val second =
      engine.buildSnapshot(
        profile = seedProfile(),
        activeTopQuestion = null,
        checkIns = emptyList(),
        voiceNotes = emptyList(),
        treatments = emptyList(),
        doseEvents = emptyList(),
        sideEffectEvents = emptyList(),
        medicationDoses = emptyList(),
        surgeries = emptyList(),
        scanReviews = emptyList(),
        careTeamMembers = emptyList(),
        lifeEvents = emptyList(),
        rangePreset = ExportDateRangePreset.LAST_90_DAYS,
        redaction = RedactionConfig(),
        clock = fixedClock,
      )

    assertNotEquals(first.snapshotId, second.snapshotId)
    assertTrue(first.symptomSnapshot.totalLoggedDays > 0)
    assertEquals(0, second.symptomSnapshot.totalLoggedDays)
  }
}
