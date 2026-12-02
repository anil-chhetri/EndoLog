package com.endolog.core.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.endolog.core.data.db.dao.CareTeamMemberDao
import com.endolog.core.data.db.dao.CheckInDao
import com.endolog.core.data.db.dao.ComorbidityDao
import com.endolog.core.data.db.dao.CustomAnswerDao
import com.endolog.core.data.db.dao.CustomQuestionDao
import com.endolog.core.data.db.dao.LifeEventDao
import com.endolog.core.data.db.dao.MedicationDoseDao
import com.endolog.core.data.db.dao.PhysioLogDao
import com.endolog.core.data.db.dao.ProfileDao
import com.endolog.core.data.db.dao.ScanReviewDao
import com.endolog.core.data.db.dao.SideEffectEventDao
import com.endolog.core.data.db.dao.SurgeryDao
import com.endolog.core.data.db.dao.TopQuestionDao
import com.endolog.core.data.db.dao.TrackerItemDao
import com.endolog.core.data.db.dao.TrackerLogDao
import com.endolog.core.data.db.dao.TreatmentDao
import com.endolog.core.data.db.dao.TreatmentDoseEventDao
import com.endolog.core.data.db.dao.VoiceNoteDao
import com.endolog.core.data.db.entity.CareTeamMemberEntity
import com.endolog.core.data.db.entity.CheckInEntity
import com.endolog.core.data.db.entity.ComorbidityEntity
import com.endolog.core.data.db.entity.CustomAnswerEntity
import com.endolog.core.data.db.entity.CustomQuestionEntity
import com.endolog.core.data.db.entity.LifeEventEntity
import com.endolog.core.data.db.entity.MedicationDoseEntity
import com.endolog.core.data.db.entity.PhysioLogEntity
import com.endolog.core.data.db.entity.ProfileEntity
import com.endolog.core.data.db.entity.ScanReviewEntity
import com.endolog.core.data.db.entity.SideEffectEventEntity
import com.endolog.core.data.db.entity.SurgeryEntity
import com.endolog.core.data.db.entity.TopQuestionEntity
import com.endolog.core.data.db.entity.TrackerItemEntity
import com.endolog.core.data.db.entity.TrackerLogEntity
import com.endolog.core.data.db.entity.TreatmentDoseEventEntity
import com.endolog.core.data.db.entity.TreatmentEntity
import com.endolog.core.data.db.entity.VoiceNoteEntity

@Database(
  entities = [
    ProfileEntity::class,
    CheckInEntity::class,
    TreatmentEntity::class,
    TreatmentDoseEventEntity::class,
    SideEffectEventEntity::class,
    MedicationDoseEntity::class,
    SurgeryEntity::class,
    ScanReviewEntity::class,
    CareTeamMemberEntity::class,
    PhysioLogEntity::class,
    ComorbidityEntity::class,
    VoiceNoteEntity::class,
    CustomQuestionEntity::class,
    CustomAnswerEntity::class,
    LifeEventEntity::class,
    TopQuestionEntity::class,
    TrackerItemEntity::class,
    TrackerLogEntity::class,
  ],
  version = EndoLogDatabase.CURRENT_VERSION,
  exportSchema = true,
)
@TypeConverters(EndoLogTypeConverters::class)
abstract class EndoLogDatabase : RoomDatabase() {
  abstract fun profileDao(): ProfileDao

  abstract fun checkInDao(): CheckInDao

  abstract fun treatmentDao(): TreatmentDao

  abstract fun treatmentDoseEventDao(): TreatmentDoseEventDao

  abstract fun sideEffectEventDao(): SideEffectEventDao

  abstract fun medicationDoseDao(): MedicationDoseDao

  abstract fun surgeryDao(): SurgeryDao

  abstract fun scanReviewDao(): ScanReviewDao

  abstract fun careTeamMemberDao(): CareTeamMemberDao

  abstract fun physioLogDao(): PhysioLogDao

  abstract fun comorbidityDao(): ComorbidityDao

  abstract fun voiceNoteDao(): VoiceNoteDao

  abstract fun customQuestionDao(): CustomQuestionDao

  abstract fun customAnswerDao(): CustomAnswerDao

  abstract fun lifeEventDao(): LifeEventDao

  abstract fun topQuestionDao(): TopQuestionDao

  abstract fun trackerItemDao(): TrackerItemDao

  abstract fun trackerLogDao(): TrackerLogDao

  companion object {
    const val DATABASE_NAME = "endolog_encrypted.db"
    const val CURRENT_VERSION = 3
  }
}
