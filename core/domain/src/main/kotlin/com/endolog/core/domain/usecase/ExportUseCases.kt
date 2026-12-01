package com.endolog.core.domain.usecase

import com.endolog.core.domain.export.ClinicianExportRepository
import com.endolog.core.domain.export.ClinicianPdfResult
import com.endolog.core.domain.export.ExportDateRangePreset
import com.endolog.core.domain.export.ExportSnapshot
import com.endolog.core.domain.export.RedactionConfig
import com.endolog.core.domain.export.RedactionEngine
import com.endolog.core.domain.model.CareTeamMember
import com.endolog.core.domain.model.CheckIn
import com.endolog.core.domain.model.LifeEvent
import com.endolog.core.domain.model.MedicationDose
import com.endolog.core.domain.model.Profile
import com.endolog.core.domain.model.ScanReview
import com.endolog.core.domain.model.SideEffectEvent
import com.endolog.core.domain.model.Surgery
import com.endolog.core.domain.model.TopQuestion
import com.endolog.core.domain.model.Treatment
import com.endolog.core.domain.model.TreatmentDoseEvent
import com.endolog.core.domain.model.VoiceNote
import com.endolog.core.domain.repository.LongitudinalRepository
import com.endolog.core.domain.repository.ProfileRepository
import com.endolog.core.domain.repository.Tier2Repository
import com.endolog.core.domain.time.AppDispatchers
import java.time.Clock
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn

private data class ExportCoreSources(
  val profile: Profile?,
  val topQuestion: TopQuestion?,
  val checkIns: List<CheckIn>,
  val voiceNotes: List<VoiceNote>,
  val treatments: List<Treatment>,
)

private data class ExportLongitudinalSources(
  val doseEvents: List<TreatmentDoseEvent>,
  val sideEffectEvents: List<SideEffectEvent>,
  val medicationDoses: List<MedicationDose>,
  val surgeries: List<Surgery>,
  val scanReviews: List<ScanReview>,
)

private data class ExportContextSources(
  val careTeamMembers: List<CareTeamMember>,
  val lifeEvents: List<LifeEvent>,
)

class ObserveExportSnapshotUseCase(
  private val profileRepository: ProfileRepository,
  private val tier2Repository: Tier2Repository,
  private val longitudinalRepository: LongitudinalRepository,
  private val redactionEngine: RedactionEngine,
  private val clock: Clock,
  private val dispatchers: AppDispatchers,
) {
  operator fun invoke(
    rangePresetFlow: Flow<ExportDateRangePreset>,
    redactionConfigFlow: Flow<RedactionConfig>,
  ): Flow<ExportSnapshot> {
    val coreFlow =
      combine(
        profileRepository.observeProfile(),
        tier2Repository.observeActiveTopQuestion(),
        longitudinalRepository.observeAllCheckIns(),
        tier2Repository.observeAllVoiceNotes(),
        longitudinalRepository.observeTreatments(),
      ) { profile, topQuestion, checkIns, voiceNotes, treatments ->
        ExportCoreSources(
          profile = profile,
          topQuestion = topQuestion,
          checkIns = checkIns,
          voiceNotes = voiceNotes,
          treatments = treatments,
        )
      }

    val longitudinalFlow =
      combine(
        longitudinalRepository.observeAllTreatmentDoseEvents(),
        longitudinalRepository.observeAllSideEffectEvents(),
        longitudinalRepository.observeMedicationDoses(),
        longitudinalRepository.observeSurgeries(),
        longitudinalRepository.observeScanReviews(),
      ) { doseEvents, sideEffects, medicationDoses, surgeries, scanReviews ->
        ExportLongitudinalSources(
          doseEvents = doseEvents,
          sideEffectEvents = sideEffects,
          medicationDoses = medicationDoses,
          surgeries = surgeries,
          scanReviews = scanReviews,
        )
      }

    val contextFlow =
      combine(
        longitudinalRepository.observeCareTeamMembers(),
        longitudinalRepository.observeLifeEvents(),
      ) { careTeam, lifeEvents ->
        ExportContextSources(
          careTeamMembers = careTeam,
          lifeEvents = lifeEvents,
        )
      }

    return combine(
      coreFlow,
      longitudinalFlow,
      contextFlow,
      rangePresetFlow,
      redactionConfigFlow,
    ) { core, longitudinal, ctx, rangePreset, redaction ->
      redactionEngine.buildSnapshot(
        profile = core.profile,
        activeTopQuestion = core.topQuestion,
        checkIns = core.checkIns,
        voiceNotes = core.voiceNotes,
        treatments = core.treatments,
        doseEvents = longitudinal.doseEvents,
        sideEffectEvents = longitudinal.sideEffectEvents,
        medicationDoses = longitudinal.medicationDoses,
        surgeries = longitudinal.surgeries,
        scanReviews = longitudinal.scanReviews,
        careTeamMembers = ctx.careTeamMembers,
        lifeEvents = ctx.lifeEvents,
        rangePreset = rangePreset,
        redaction = redaction,
        clock = clock,
      )
    }.flowOn(dispatchers.default)
  }
}

class GenerateClinicianPdfUseCase(
  private val exportRepository: ClinicianExportRepository,
) {
  suspend fun generateOnePageSummary(snapshot: ExportSnapshot): ClinicianPdfResult =
    exportRepository.generateOnePageSummaryPdf(snapshot)

  suspend fun generateTimeline(snapshot: ExportSnapshot): ClinicianPdfResult =
    exportRepository.generateTimelinePdf(snapshot)

  suspend fun copyToSafUri(
    sourceUriString: String,
    targetUriString: String,
  ): Boolean = exportRepository.copyPdfToSafUri(sourceUriString, targetUriString)
}
