package com.endolog.core.domain.tier2

import java.time.LocalDate

data class RotatingPrompt(
  val id: String,
  val text: String,
  val supportsTopQuestionAction: Boolean = false,
)

/**
 * M3 T13 rotating check-in prompts.
 * Deterministic by LocalDate so consecutive days rotate without repeating on the same day.
 */
object RotatingPromptProvider {
  const val PROMPT_REMEMBER_ID = "prompt_remember_review"

  val PROMPTS: List<RotatingPrompt> =
    listOf(
      RotatingPrompt(
        id = "prompt_different_today",
        text = "What felt different today?",
      ),
      RotatingPrompt(
        id = "prompt_helped_or_worsened",
        text = "Did anything seem to help or worsen symptoms today?",
      ),
      RotatingPrompt(
        id = "prompt_daily_impact",
        text = "What did pain or fatigue get in the way of today?",
      ),
      RotatingPrompt(
        id = "prompt_body_pattern",
        text = "Have you noticed any new pattern in timing, triggers, or recovery?",
      ),
      RotatingPrompt(
        id = PROMPT_REMEMBER_ID,
        text = "What do you want to remember?",
        supportsTopQuestionAction = true,
      ),
    )

  fun promptForDate(date: LocalDate): RotatingPrompt {
    val index = Math.floorMod(date.toEpochDay(), PROMPTS.size.toLong()).toInt()
    return PROMPTS[index]
  }

  fun nextPromptAfter(currentPromptId: String?): RotatingPrompt {
    val currentIndex = PROMPTS.indexOfFirst { it.id == currentPromptId }
    if (currentIndex < 0) return PROMPTS.first()
    return PROMPTS[(currentIndex + 1) % PROMPTS.size]
  }

  fun findById(promptId: String?): RotatingPrompt? =
    if (promptId == null) null else PROMPTS.firstOrNull { it.id == promptId }
}
