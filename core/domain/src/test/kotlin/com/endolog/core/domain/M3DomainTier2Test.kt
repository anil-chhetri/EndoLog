package com.endolog.core.domain

import com.endolog.core.domain.model.CustomAnswer
import com.endolog.core.domain.model.CustomAnswerType
import com.endolog.core.domain.model.CustomQuestion
import com.endolog.core.domain.model.TopQuestion
import com.endolog.core.domain.model.VoiceNote
import com.endolog.core.domain.repository.CustomQuestionSaveResult
import com.endolog.core.domain.repository.Tier2Repository
import com.endolog.core.domain.repository.TopQuestionSaveResult
import com.endolog.core.domain.tier2.AutoTagExtractor
import com.endolog.core.domain.tier2.RotatingPromptProvider
import com.endolog.core.domain.tier2.TagCategory
import com.endolog.core.domain.usecase.AddCustomQuestionUseCase
import com.endolog.core.domain.usecase.SetTopQuestionUseCase
import java.time.LocalDate
import java.time.LocalDateTime
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class M3DomainTier2Test {

  @Test
  fun rotatingPromptProvider_hasFivePrompts_andConsecutiveDaysDoNotRepeat() {
    assertEquals(5, RotatingPromptProvider.PROMPTS.size)
    val start = LocalDate.of(2026, 11, 1)
    for (offset in 0..10L) {
      val today = RotatingPromptProvider.promptForDate(start.plusDays(offset))
      val tomorrow = RotatingPromptProvider.promptForDate(start.plusDays(offset + 1))
      assertNotEquals("Prompt repeated on consecutive days", today.id, tomorrow.id)
    }

    val rememberPrompt =
      RotatingPromptProvider.PROMPTS.first { it.id == RotatingPromptProvider.PROMPT_REMEMBER_ID }
    assertEquals("What do you want to remember?", rememberPrompt.text)
    assertTrue(rememberPrompt.supportsTopQuestionAction)
  }

  @Test
  fun autoTagExtractor_suggestsKnownCategoriesDeterministically_andNeverSuggestsUnknownOrExcluded() {
    val unknownOnly =
      AutoTagExtractor.suggestTags(
        freeTextNote = "Read a book and watched clouds today",
        transcripts = emptyList(),
      )
    assertTrue(unknownOnly.isEmpty())

    val suggestions =
      AutoTagExtractor.suggestTags(
        freeTextNote = "High stress at desk; used heat pad on lower abdomen.",
        transcripts = listOf("Woke up with cramping and fatigue after coffee."),
        confirmedTags = listOf("Stress"),
        dismissedTags = setOf("Long sitting"),
      )

    val byLabel = suggestions.associateBy { it.label }
    assertTrue("Stress" !in byLabel)
    assertTrue("Long sitting" !in byLabel)
    assertEquals(TagCategory.TREATMENT, byLabel["Heat pad"]?.category)
    assertEquals(TagCategory.LOCATION, byLabel["Lower abdomen"]?.category)
    assertEquals(TagCategory.SYMPTOM, byLabel["Cramping"]?.category)
    assertEquals(TagCategory.SYMPTOM, byLabel["Fatigue"]?.category)
    assertEquals(TagCategory.TRIGGER, byLabel["Caffeine"]?.category)
  }

  @Test
  fun topQuestionAndCustomQuestionUseCases_enforceValidationLimits() = runTest {
    val fakeRepo = FakeDomainTier2Repository()
    val setTopQuestion = SetTopQuestionUseCase(fakeRepo)
    val addCustomQuestion = AddCustomQuestionUseCase(fakeRepo)

    assertTrue(setTopQuestion("   ") is TopQuestionSaveResult.ValidationError)
    assertTrue(setTopQuestion("a".repeat(281)) is TopQuestionSaveResult.ValidationError)

    val valid280 = "q".repeat(280)
    val saved = setTopQuestion(valid280)
    assertTrue(saved is TopQuestionSaveResult.Saved)
    assertEquals(valid280, (saved as TopQuestionSaveResult.Saved).topQuestion.questionText)

    assertTrue(
      addCustomQuestion("   ", CustomAnswerType.YES_NO) is CustomQuestionSaveResult.ValidationError,
    )
    assertTrue(
      addCustomQuestion("Magnesium taken", CustomAnswerType.YES_NO) is CustomQuestionSaveResult.Saved,
    )
  }

  private class FakeDomainTier2Repository : Tier2Repository {
    private val activeTopQuestion = MutableStateFlow<TopQuestion?>(null)

    override fun observeVoiceNotesByCheckIn(checkInId: String): Flow<List<VoiceNote>> =
      MutableStateFlow(emptyList())

    override fun observeAllVoiceNotes(): Flow<List<VoiceNote>> =
      MutableStateFlow(emptyList())

    override suspend fun upsertVoiceNote(voiceNote: VoiceNote) = Unit
    override suspend fun deleteVoiceNote(voiceNoteId: String) = Unit
    override fun observeActiveCustomQuestions(): Flow<List<CustomQuestion>> =
      MutableStateFlow(emptyList())

    override suspend fun addCustomQuestion(
      promptText: String,
      answerType: CustomAnswerType,
    ): CustomQuestionSaveResult =
      CustomQuestionSaveResult.Saved(
        CustomQuestion(
          id = "cq-1",
          promptText = promptText,
          answerType = answerType,
          displayOrder = 1,
          isActive = true,
          createdAt = LocalDateTime.of(2026, 11, 30, 10, 0),
        ),
      )

    override suspend fun deactivateCustomQuestion(questionId: String) = Unit
    override fun observeCustomAnswersByCheckIn(checkInId: String): Flow<List<CustomAnswer>> =
      MutableStateFlow(emptyList())

    override suspend fun upsertCustomAnswer(
      questionId: String,
      checkInId: String,
      date: LocalDate,
      answerValue: String,
    ) = Unit

    override suspend fun deleteCustomAnswer(questionId: String, checkInId: String) = Unit
    override fun observeActiveTopQuestion(): Flow<TopQuestion?> = activeTopQuestion

    override suspend fun setTopQuestion(questionText: String): TopQuestionSaveResult {
      val now = LocalDateTime.of(2026, 11, 30, 10, 0)
      val tq = TopQuestion("tq-1", questionText, true, now, now)
      activeTopQuestion.value = tq
      return TopQuestionSaveResult.Saved(tq)
    }

    override suspend fun clearTopQuestion() {
      activeTopQuestion.value = null
    }
  }
}
