package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.Timeline
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.EndoLogCard
import com.example.ui.components.EndoLogExpandableCard
import com.example.ui.components.EndoLogFilterBar
import com.example.ui.components.EndoLogFilterOption
import com.example.ui.components.EndoLogSecondaryButton
import com.example.ui.components.EndoLogSectionHeader
import com.example.ui.theme.EndoLogTheme
import com.example.ui.theme.LocalEndoLogColors
import com.example.ui.theme.LocalEndoLogSpacing

private enum class HelpFocusFilter {
  ALL,
  ABOUT,
  QUESTIONS,
  INSIGHTS_EXPORT,
}

private data class QuestionGuideItem(
  val title: String,
  val answerFormat: String,
  val description: String,
)

@Composable
fun HelpScreen(
  onBackToSettings: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val spacing = LocalEndoLogSpacing.current
  var focusFilter by rememberSaveable { mutableStateOf(HelpFocusFilter.ALL) }
  var expandedTopics by rememberSaveable {
    mutableStateOf(setOf("quick_log"))
  }

  val showAbout = focusFilter == HelpFocusFilter.ALL || focusFilter == HelpFocusFilter.ABOUT
  val showQuestions = focusFilter == HelpFocusFilter.ALL || focusFilter == HelpFocusFilter.QUESTIONS
  val showInsightsExport =
    focusFilter == HelpFocusFilter.ALL || focusFilter == HelpFocusFilter.INSIGHTS_EXPORT

  fun toggleTopic(id: String) {
    expandedTopics =
      if (id in expandedTopics) expandedTopics - id else expandedTopics + id
  }

  AdaptiveScreenContainer(modifier = modifier) {
    LazyColumn(
      modifier = Modifier.testTag("help_lazy_column"),
      contentPadding = PaddingValues(horizontal = spacing.screenHorizontal, vertical = 16.dp),
      verticalArrangement = Arrangement.spacedBy(spacing.itemGap),
    ) {
      item(key = "help_hero") {
        EndoLogCard(isHero = true) {
          EndoLogSectionHeader(
            title = stringResource(R.string.help_hero_title),
            icon = Icons.AutoMirrored.Outlined.HelpOutline,
          )
          Text(
            text = stringResource(R.string.help_hero_body),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      item(key = "help_filter_bar") {
        EndoLogFilterBar(
          options =
            listOf(
              EndoLogFilterOption(
                value = HelpFocusFilter.ALL,
                label = stringResource(R.string.help_filter_all),
                tag = "help_filter_all",
              ),
              EndoLogFilterOption(
                value = HelpFocusFilter.ABOUT,
                label = stringResource(R.string.help_filter_about),
                tag = "help_filter_about",
              ),
              EndoLogFilterOption(
                value = HelpFocusFilter.QUESTIONS,
                label = stringResource(R.string.help_filter_questions),
                tag = "help_filter_questions",
              ),
              EndoLogFilterOption(
                value = HelpFocusFilter.INSIGHTS_EXPORT,
                label = stringResource(R.string.help_filter_insights_export),
                tag = "help_filter_insights_export",
              ),
            ),
          selectedValue = focusFilter,
          onSelect = { focusFilter = it },
        )
      }

      if (showAbout) {
        item(key = "help_about_tabs") {
          HelpExpandableTopic(
            title = "App Tabs & Navigation",
            summary = "Home, Check-In Calendar, Timeline, Insights, and Settings",
            icon = Icons.Outlined.EditNote,
            expanded = "about_tabs" in expandedTopics,
            onToggle = { toggleTopic("about_tabs") },
            headerTag = "help_topic_about_tabs",
            items =
              listOf(
                QuestionGuideItem(
                  title = "Home",
                  answerFormat = "Today summary & 1-tap shortcuts",
                  description =
                    "Shows today's log status, your Overall Pain bar, active Top Question for your next appointment, and a 1-tap \"Log a bad day\" shortcut.",
                ),
                QuestionGuideItem(
                  title = "Check-In",
                  answerFormat = "Calendar + Focus Filters",
                  description =
                    "Tap any date up to today on the calendar to review or log symptoms. Use the focus pills (Quick Log, More Details, Notes & Voice) to reduce screen clutter.",
                ),
                QuestionGuideItem(
                  title = "Timeline",
                  answerFormat = "Longitudinal care log",
                  description =
                    "Chronological record of check-ins, treatments & adherence doses, rescue pain doses, surgeries, scans, care team contacts, pelvic physio, comorbidities, and life events.",
                ),
                QuestionGuideItem(
                  title = "Insights",
                  answerFormat = "On-device deterministic patterns",
                  description =
                    "Summarizes your Good-Day baseline, flares, 30-day before vs 30–90-day after treatment comparisons, recurrence watch, 72h pre-flare tags, and side-effect burden.",
                ),
              ),
          )
        }

        item(key = "help_about_flare_privacy") {
          HelpExpandableTopic(
            title = "Flare Mode & Offline Privacy",
            summary = "Low-glare #121212 dark surfaces + SQLCipher AES-256",
            icon = Icons.Outlined.Lock,
            expanded = "about_privacy" in expandedTopics,
            onToggle = { toggleTopic("about_privacy") },
            headerTag = "help_topic_about_privacy",
            items =
              listOf(
                QuestionGuideItem(
                  title = "Flare Mode",
                  answerFormat = "Opt-in only",
                  description =
                    "Uses low-glare dark surfaces (#121212, never pure white), wider card padding, and larger spacing for light-sensitive or painful days. EndoLog suggests it when pain is 7+ but never switches automatically.",
                ),
                QuestionGuideItem(
                  title = "Encrypted Offline Storage",
                  answerFormat = "SQLCipher + Android Keystore",
                  description =
                    "All entries and voice recordings are encrypted locally with keys in Android Keystore. Screenshots are blocked via FLAG_SECURE, and there is zero cloud sync or tracking.",
                ),
                QuestionGuideItem(
                  title = "Backups & Permanent Delete",
                  answerFormat = "Settings -> Backup, Export & Delete",
                  description =
                    "Create Argon2id + AES-256-GCM passphrase backups, export full GDPR JSON/PDF archives, or permanently erase all local data and encryption keys.",
                ),
              ),
          )
        }
      }

      if (showQuestions) {
        item(key = "help_questions_header") {
          EndoLogSectionHeader(
            title = stringResource(R.string.help_questions_section_title),
            subtitle = stringResource(R.string.help_questions_section_subtitle),
            icon = Icons.Outlined.Tune,
          )
        }

        item(key = "help_questions_quick_log") {
          HelpExpandableTopic(
            title = "Quick Log (Under 60 Seconds)",
            summary = "4 core fields — every tap auto-saves immediately",
            icon = Icons.Outlined.Bolt,
            expanded = "quick_log" in expandedTopics,
            onToggle = { toggleTopic("quick_log") },
            headerTag = "help_topic_quick_log",
            items =
              listOf(
                QuestionGuideItem(
                  title = "Overall Pain",
                  answerFormat = "0–10 scale",
                  description =
                    "Your overall pain intensity for the selected day (0 = no pain, 10 = worst imaginable). Scores of 7+ surface an optional Flare Mode prompt.",
                ),
                QuestionGuideItem(
                  title = "Top Pain Locations",
                  answerFormat = "Multi-select chips",
                  description =
                    "Lower abdomen, Pelvis, Lower back, Left side, Right side, Bowel / rectal, and Bladder. Helps identify pain distribution over time.",
                ),
                QuestionGuideItem(
                  title = "Function Impact",
                  answerFormat = "Single choice",
                  description =
                    "None, Mild / work affected, Limited at home, Stayed home, or Bedbound. Used alongside pain to recognize severe flare days and lost-function trends.",
                ),
                QuestionGuideItem(
                  title = "Good Day",
                  answerFormat = "Yes / No",
                  description =
                    "Personal anchor for your baseline. Once you log at least 5 Good Days in a rolling 30-day window, Insights computes your Personal Baseline.",
                ),
                QuestionGuideItem(
                  title = "Same as yesterday & Bad-day quick start",
                  answerFormat = "1-tap helpers",
                  description =
                    "\"Same as yesterday\" copies only blank fields from yesterday without overwriting anything you already tapped today. \"Log a bad day\" pre-fills pain, function impact, and Good Day = No.",
                ),
              ),
          )
        }

        item(key = "help_questions_optional_details") {
          HelpExpandableTopic(
            title = "More Details (Optional)",
            summary = "6 collapsible symptom cards adapted to your profile",
            icon = Icons.Outlined.Tune,
            expanded = "more_details" in expandedTopics,
            onToggle = { toggleTopic("more_details") },
            headerTag = "help_topic_more_details",
            items =
              listOf(
                QuestionGuideItem(
                  title = "Pain Quality & Pain Pattern",
                  answerFormat = "Multi-select qualities + single pattern",
                  description =
                    "Qualities: Cramping, Stabbing, Aching, Burning, Pulling / tearing, Throbbing. Patterns: Cyclic, Constant, Intermittent, Post-activity.",
                ),
                QuestionGuideItem(
                  title = "Fatigue & Brain Fog",
                  answerFormat = "0–10 Fatigue + Yes/No Brain fog",
                  description =
                    "Captures systemic fatigue severity (0 None to 10 Exhausted) and cognitive brain fog alongside pain.",
                ),
                QuestionGuideItem(
                  title = "Bleeding (State-Aware)",
                  answerFormat = "Adapts to your Tracking Setup",
                  description =
                    "None, Spotting, Light, Moderate, Heavy, Clots, After sex, or Not applicable. Hidden automatically for post-hysterectomy profiles and adapted for continuous hormones.",
                ),
                QuestionGuideItem(
                  title = "GI & Bladder Symptoms",
                  answerFormat = "Multi-select chips",
                  description =
                    "GI: Bloating, Nausea, Diarrhoea, Constipation, Bowel pain, Unable to pass stool. Bladder: Frequency, Urgency, Pain passing urine, Unable to pass urine.",
                ),
                QuestionGuideItem(
                  title = "Sleep Quality",
                  answerFormat = "0–10 scale",
                  description =
                    "How restorative your sleep was (0 Unrested to 10 Restorative).",
                ),
                QuestionGuideItem(
                  title = "Mood, Anxiety & Sexual Pain (Strictly Optional)",
                  answerFormat = "0–10 scales · redacted by default",
                  description =
                    "Never tied to streaks or scores. Mood, Anxiety, and Sexual Pain are excluded from clinician PDFs unless you explicitly enable them in Export Prep.",
                ),
              ),
          )
        }

        item(key = "help_questions_safety") {
          HelpExpandableTopic(
            title = "Urgent Symptom Check (Safety)",
            summary = "6 urgent warning signs — check-in always saves first",
            icon = Icons.Outlined.WarningAmber,
            expanded = "safety_check" in expandedTopics,
            onToggle = { toggleTopic("safety_check") },
            headerTag = "help_topic_safety_check",
            items =
              listOf(
                QuestionGuideItem(
                  title = "What it checks",
                  answerFormat = "6 optional safety flags",
                  description =
                    "Sudden severe pelvic onset, Fainting / lost consciousness, Fever, Unable to pass urine or stool, Dizziness, and Positive pregnancy test.",
                ),
                QuestionGuideItem(
                  title = "How it behaves",
                  answerFormat = "Non-diagnostic dialer prompt",
                  description =
                    "Your check-in saves safely first. EndoLog then shows regional urgent-advice and emergency dialer buttons (never auto-calling) so you stay in control.",
                ),
              ),
          )
        }

        item(key = "help_questions_tier2") {
          HelpExpandableTopic(
            title = "Notes, Voice & Custom Questions",
            summary = "Offline audio, prompts, confirmed tags & Top Question",
            icon = Icons.Outlined.RecordVoiceOver,
            expanded = "tier2_notes" in expandedTopics,
            onToggle = { toggleTopic("tier2_notes") },
            headerTag = "help_topic_tier2_notes",
            items =
              listOf(
                QuestionGuideItem(
                  title = "Voice Notes (Encrypted Offline)",
                  answerFormat = "Local audio + offline transcript",
                  description =
                    "Records encrypted audio when microphone permission is granted, with on-device transcription when available. You can always type text notes instead.",
                ),
                QuestionGuideItem(
                  title = "Today's Prompt & Suggested Tags",
                  answerFormat = "User-confirmed tags only",
                  description =
                    "Rotates gentle reflection prompts. Local keyword matching may suggest tags from your notes, but tags are only applied if you tap to confirm.",
                ),
                QuestionGuideItem(
                  title = "Custom Pinned Questions (1–3)",
                  answerFormat = "Yes/No, 0–10, or short answer",
                  description =
                    "Pin up to 3 personal tracking questions (e.g., magnesium taken or pelvic physio exercises) so they appear right inside Check-In.",
                ),
                QuestionGuideItem(
                  title = "Top Question",
                  answerFormat = "1 active appointment question (max 280 chars)",
                  description =
                    "Pin your single most important clinical question on Home and include it at the top of clinician PDF summaries.",
                ),
              ),
          )
        }
      }

      if (showInsightsExport) {
        item(key = "help_timeline_insights") {
          HelpExpandableTopic(
            title = "Timeline, Signals & Clinician Export",
            summary = "Honest denominators, no fabricated baselines & fail-closed PDFs",
            icon = Icons.Outlined.Analytics,
            expanded = "insights_export" in expandedTopics,
            onToggle = { toggleTopic("insights_export") },
            headerTag = "help_topic_insights_export",
            items =
              listOf(
                QuestionGuideItem(
                  title = "Treatments & Rescue Medications",
                  answerFormat = "Timeline care modules",
                  description =
                    "Cyclic and paused-to-try regimens adjust adherence denominators so paused days never look like missed doses. Rescue pain doses support optional neutral lock-screen relief reminders.",
                ),
                QuestionGuideItem(
                  title = "Surgeries & Recurrence Watch",
                  answerFormat = "Frozen pre-op baseline anchor",
                  description =
                    "Saving a surgery freezes a pre-op pain/function/good-day baseline so Insights can surface descriptive trends to discuss with your clinician — never a diagnosis.",
                ),
                QuestionGuideItem(
                  title = "72h Pre-Flare Tags & Side Effects",
                  answerFormat = "Co-occurrence only",
                  description =
                    "Lists confirmed tags logged in the 72 hours before flares started (co-occurrence only, never causation) and ranks treatment side effects by persistence and severity.",
                ),
                QuestionGuideItem(
                  title = "Clinician PDFs & 5 Redaction Categories",
                  answerFormat = "Fail-closed (all 5 start Off)",
                  description =
                    "Sexual pain, Fertility, Mood/Anxiety, Free-text/Voice notes, and Life events all start excluded from Version A (1-page summary) and Version B (90-day timeline) PDFs, metadata, and neutral filenames.",
                ),
              ),
          )
        }
      }

      item(key = "help_back_button") {
        EndoLogSecondaryButton(
          text = stringResource(R.string.cd_navigate_back),
          onClick = onBackToSettings,
          tag = "help_back_button",
        )
      }
    }
  }
}

@Composable
private fun HelpExpandableTopic(
  title: String,
  summary: String,
  icon: ImageVector,
  expanded: Boolean,
  onToggle: () -> Unit,
  headerTag: String,
  items: List<QuestionGuideItem>,
) {
  val extendedColors = LocalEndoLogColors.current
  EndoLogExpandableCard(
    title = title,
    summary = summary,
    expanded = expanded,
    onToggleExpand = onToggle,
    headerTag = headerTag,
    icon = icon,
  ) {
    items.forEachIndexed { index, item ->
      if (index > 0) {
        HorizontalDivider(color = extendedColors.cardBorder)
      }
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Text(
          text = item.title,
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = item.answerFormat,
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.primary,
        )
        Text(
          text = item.description,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Preview(showBackground = true, name = "Help - Light")
@Composable
private fun HelpScreenLightPreview() {
  EndoLogTheme(flareMode = false) {
    Surface(color = MaterialTheme.colorScheme.background) {
      HelpScreen(onBackToSettings = {})
    }
  }
}

@Preview(showBackground = true, fontScale = 1.3f, name = "Help - 1.3x Font")
@Composable
private fun HelpScreenLargeFontPreview() {
  EndoLogTheme(flareMode = false) {
    Surface(color = MaterialTheme.colorScheme.background) {
      HelpScreen(onBackToSettings = {})
    }
  }
}
