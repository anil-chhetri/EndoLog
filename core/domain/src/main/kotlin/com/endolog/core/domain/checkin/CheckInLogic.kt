package com.endolog.core.domain.checkin

import com.endolog.core.domain.model.CheckIn
import com.endolog.core.domain.model.CheckInSource
import com.endolog.core.domain.model.FunctionImpact
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit
import java.util.UUID

object CheckInOptions {
  const val SYMPTOM_UNABLE_TO_PASS_STOOL = "Unable to pass stool"
  const val SYMPTOM_UNABLE_TO_PASS_URINE = "Unable to pass urine"

  val PAIN_LOCATIONS: List<String> =
    listOf(
      "Lower abdomen",
      "Pelvis",
      "Lower back",
      "Left side",
      "Right side",
      "Bowel / rectal",
      "Bladder",
    )

  val PAIN_QUALITIES: List<String> =
    listOf(
      "Cramping",
      "Stabbing",
      "Aching",
      "Burning",
      "Pulling / tearing",
      "Throbbing",
    )

  val GI_SYMPTOMS: List<String> =
    listOf(
      "Bloating",
      "Nausea",
      "Diarrhoea",
      "Constipation",
      "Bowel pain",
      SYMPTOM_UNABLE_TO_PASS_STOOL,
    )

  val BLADDER_SYMPTOMS: List<String> =
    listOf(
      "Frequency",
      "Urgency",
      "Pain passing urine",
      SYMPTOM_UNABLE_TO_PASS_URINE,
    )
}

object CheckInPartialEvaluator {
  fun isPartial(checkIn: CheckIn): Boolean =
    checkIn.overallPain == null ||
      checkIn.painLocations.isEmpty() ||
      checkIn.functionImpact == null ||
      checkIn.goodDay == null
}

/**
 * M2 T08 §2.3 rule:
 * - "Same as yesterday" COPIES yesterday's non-null / non-empty Tier 1A & 1B values into today's entry (never references yesterday).
 * - If today's check-in has already started, ONLY null/empty fields are filled; existing today entries are NEVER overwritten.
 */
object SameAsYesterdayMerger {
  fun merge(
    today: CheckIn?,
    yesterday: CheckIn,
    targetDate: LocalDate,
    now: LocalDateTime,
  ): CheckIn {
    val base =
      today ?: CheckIn(
        id = UUID.randomUUID().toString(),
        date = targetDate,
        source = CheckInSource.SAME_AS_YESTERDAY,
        isPartial = true,
        createdAt = now,
        updatedAt = now,
      )

    val merged =
      base.copy(
        date = targetDate,
        overallPain = base.overallPain ?: yesterday.overallPain,
        painLocations = base.painLocations.ifEmpty { yesterday.painLocations.toList() },
        functionImpact = base.functionImpact ?: yesterday.functionImpact,
        goodDay = base.goodDay ?: yesterday.goodDay,
        source = if (today == null) CheckInSource.SAME_AS_YESTERDAY else base.source,
        painQuality = base.painQuality.ifEmpty { yesterday.painQuality.toList() },
        painPattern = base.painPattern ?: yesterday.painPattern,
        fatigue = base.fatigue ?: yesterday.fatigue,
        brainFog = base.brainFog ?: yesterday.brainFog,
        bleeding = base.bleeding ?: yesterday.bleeding,
        giSymptoms = base.giSymptoms.ifEmpty { yesterday.giSymptoms.toList() },
        bladderSymptoms = base.bladderSymptoms.ifEmpty { yesterday.bladderSymptoms.toList() },
        sleepQuality = base.sleepQuality ?: yesterday.sleepQuality,
        mood = base.mood ?: yesterday.mood,
        anxiety = base.anxiety ?: yesterday.anxiety,
        sexualPain = base.sexualPain ?: yesterday.sexualPain,
        updatedAt = now,
      )

    return merged.copy(isPartial = CheckInPartialEvaluator.isPartial(merged))
  }
}

/**
 * M2 T08 rule for "Log a bad day":
 * Pre-fills pain (last logged pain or 7), Function Impact = STAYED_HOME (editable to BEDBOUND),
 * Good Day = No, source = FLARE_QUICK, isPartial = true (until locations are added if empty).
 */
object FlareQuickBuilder {
  const val DEFAULT_FLARE_PAIN = 7

  fun buildBadDayDraft(
    existingToday: CheckIn?,
    lastLoggedPain: Int?,
    targetDate: LocalDate,
    now: LocalDateTime,
  ): CheckIn {
    val base =
      existingToday ?: CheckIn(
        id = UUID.randomUUID().toString(),
        date = targetDate,
        source = CheckInSource.FLARE_QUICK,
        isPartial = true,
        createdAt = now,
        updatedAt = now,
      )

    val draft =
      base.copy(
        overallPain = base.overallPain ?: lastLoggedPain ?: DEFAULT_FLARE_PAIN,
        functionImpact = base.functionImpact ?: FunctionImpact.STAYED_HOME,
        goodDay = false,
        source = CheckInSource.FLARE_QUICK,
        updatedAt = now,
      )

    return draft.copy(isPartial = CheckInPartialEvaluator.isPartial(draft))
  }
}

/**
 * UX-UI-GUIDE §0 & §3 zero-guilt copy formatter:
 * Never says "You missed X days" or renders streaks.
 */
object LastLoggedFormatter {
  fun format(lastLoggedDate: LocalDate?, today: LocalDate): String {
    if (lastLoggedDate == null) return "Last logged: not yet started"
    val days = ChronoUnit.DAYS.between(lastLoggedDate, today)
    return when {
      days <= 0L -> "Last logged: today"
      days == 1L -> "Last logged: 1 day ago"
      else -> "Last logged: $days days ago"
    }
  }
}

data class CalendarDayStatus(
  val date: LocalDate,
  val overallPain: Int?,
  val isPartial: Boolean,
  val isFlare: Boolean,
)

object CheckInCalendarSummarizer {
  fun summarize(checkIns: List<CheckIn>): Map<LocalDate, CalendarDayStatus> =
    checkIns.associate { entry ->
      val isFlare =
        entry.source == CheckInSource.FLARE_QUICK ||
          (entry.overallPain ?: 0) >= FlareQuickBuilder.DEFAULT_FLARE_PAIN ||
          entry.redFlagTriggered
      entry.date to
        CalendarDayStatus(
          date = entry.date,
          overallPain = entry.overallPain,
          isPartial = entry.isPartial,
          isFlare = isFlare,
        )
    }
}

