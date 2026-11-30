package com.endolog.core.domain.tier2

enum class TagCategory(val displayLabel: String) {
  TRIGGER("Trigger"),
  TREATMENT("Treatment"),
  LOCATION("Location"),
  SYMPTOM("Symptom"),
}

data class SuggestedTag(
  val label: String,
  val category: TagCategory,
)

/**
 * M3 T13 deterministic, non-diagnostic auto-tag extractor.
 * Scans free text + completed voice transcripts and returns suggestions ONLY;
 * tags are never auto-applied without explicit user confirmation.
 */
object AutoTagExtractor {

  private data class TagRule(
    val label: String,
    val category: TagCategory,
    val keywords: List<String>,
  )

  private val RULES: List<TagRule> =
    listOf(
      // Triggers
      TagRule("Stress", TagCategory.TRIGGER, listOf("stress", "stressed", "stressful", "overwhelmed")),
      TagRule("Poor sleep", TagCategory.TRIGGER, listOf("poor sleep", "bad sleep", "insomnia", "no sleep", "sleepless")),
      TagRule("Exercise", TagCategory.TRIGGER, listOf("exercise", "workout", "gym", "running", "jogging", "pilates")),
      TagRule("Walking", TagCategory.TRIGGER, listOf("walking", "walked", "long walk")),
      TagRule("Long sitting", TagCategory.TRIGGER, listOf("sitting", "desk", "sat all day")),
      TagRule("Lifting", TagCategory.TRIGGER, listOf("lifting", "lifted", "heavy bag")),
      TagRule("Travel", TagCategory.TRIGGER, listOf("travel", "flight", "commute", "long drive")),
      TagRule("Cold weather", TagCategory.TRIGGER, listOf("cold weather", "freezing", "chilly")),
      TagRule("Caffeine", TagCategory.TRIGGER, listOf("caffeine", "coffee", "espresso", "energy drink")),
      TagRule("Alcohol", TagCategory.TRIGGER, listOf("alcohol", "wine", "beer", "cocktail")),
      TagRule("Ovulation", TagCategory.TRIGGER, listOf("ovulation", "ovulating")),
      TagRule("Period", TagCategory.TRIGGER, listOf("period", "menstruation", "menstrual")),
      // Treatments
      TagRule("Heat pad", TagCategory.TREATMENT, listOf("heat pad", "heating pad", "hot water bottle", "heatpack")),
      TagRule("Ibuprofen", TagCategory.TREATMENT, listOf("ibuprofen", "nurofen", "advil")),
      TagRule("Paracetamol", TagCategory.TREATMENT, listOf("paracetamol", "acetaminophen", "tylenol")),
      TagRule("Naproxen", TagCategory.TREATMENT, listOf("naproxen")),
      TagRule("Codeine", TagCategory.TREATMENT, listOf("codeine", "co-codamol")),
      TagRule("TENS machine", TagCategory.TREATMENT, listOf("tens", "tens machine")),
      TagRule("Pelvic physio", TagCategory.TREATMENT, listOf("physio", "pelvic floor", "physiotherapy")),
      TagRule("Rest", TagCategory.TREATMENT, listOf("rest", "rested", "lying down", "nap")),
      TagRule("Warm bath", TagCategory.TREATMENT, listOf("warm bath", "hot bath", "epsom")),
      TagRule("Stretching", TagCategory.TREATMENT, listOf("stretch", "stretching", "yoga")),
      TagRule("Magnesium", TagCategory.TREATMENT, listOf("magnesium")),
      TagRule("Hormone therapy", TagCategory.TREATMENT, listOf("progesterone", "dienogest", "mirena", "pill", "hrt")),
      // Locations
      TagRule("Pelvis", TagCategory.LOCATION, listOf("pelvis", "pelvic")),
      TagRule("Lower abdomen", TagCategory.LOCATION, listOf("lower abdomen", "abdomen", "belly", "tummy")),
      TagRule("Lower back", TagCategory.LOCATION, listOf("lower back", "back pain", "spine")),
      TagRule("Left side", TagCategory.LOCATION, listOf("left side", "left ovary", "lower left")),
      TagRule("Right side", TagCategory.LOCATION, listOf("right side", "right ovary", "lower right")),
      TagRule("Bowel / rectal", TagCategory.LOCATION, listOf("bowel", "rectal", "rectum")),
      TagRule("Bladder", TagCategory.LOCATION, listOf("bladder")),
      TagRule("Hip / leg", TagCategory.LOCATION, listOf("hip", "sciatica", "radiating down leg")),
      // Symptoms
      TagRule("Cramping", TagCategory.SYMPTOM, listOf("cramp", "cramps", "cramping")),
      TagRule("Bloating", TagCategory.SYMPTOM, listOf("bloat", "bloated", "bloating", "endo belly")),
      TagRule("Nausea", TagCategory.SYMPTOM, listOf("nausea", "nauseous", "queasy")),
      TagRule("Fatigue", TagCategory.SYMPTOM, listOf("fatigue", "fatigued", "exhausted", "exhaustion", "drained")),
      TagRule("Brain fog", TagCategory.SYMPTOM, listOf("brain fog", "foggy", "can't concentrate")),
      TagRule("Headache", TagCategory.SYMPTOM, listOf("headache", "migraine")),
      TagRule("Dizziness", TagCategory.SYMPTOM, listOf("dizzy", "dizziness", "lightheaded")),
      TagRule("Spotting", TagCategory.SYMPTOM, listOf("spotting")),
      TagRule("Heavy bleeding", TagCategory.SYMPTOM, listOf("heavy bleeding", "clots", "flooding")),
      TagRule("Constipation", TagCategory.SYMPTOM, listOf("constipation", "constipated")),
      TagRule("Diarrhoea", TagCategory.SYMPTOM, listOf("diarrhoea", "diarrhea")),
      TagRule("Painful urination", TagCategory.SYMPTOM, listOf("painful urination", "stinging urine", "pain passing urine")),
      TagRule("Shooting pain", TagCategory.SYMPTOM, listOf("shooting pain", "stabbing", "nerve pain")),
    )

  fun suggestTags(
    freeTextNote: String?,
    transcripts: List<String> = emptyList(),
    confirmedTags: List<String> = emptyList(),
    dismissedTags: Set<String> = emptySet(),
  ): List<SuggestedTag> {
    val combined =
      (listOfNotNull(freeTextNote) + transcripts)
        .filter { it.isNotBlank() }
        .joinToString("\n")
        .lowercase()
    if (combined.isBlank()) return emptyList()

    val excluded =
      (confirmedTags + dismissedTags)
        .map { it.trim().lowercase() }
        .toSet()

    return RULES.filter { rule ->
      rule.label.lowercase() !in excluded &&
        rule.keywords.any { keyword -> containsKeyword(combined, keyword) }
    }.map { rule ->
      SuggestedTag(label = rule.label, category = rule.category)
    }
  }

  private fun containsKeyword(
    normalizedText: String,
    keyword: String,
  ): Boolean {
    val escaped = Regex.escape(keyword.lowercase())
    val pattern = Regex("(?<![a-z0-9])$escaped(?![a-z0-9])")
    return pattern.containsMatchIn(normalizedText)
  }
}
