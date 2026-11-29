package com.endolog.core.data.db

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

object EndoLogMigrations {
  val MIGRATION_1_2 =
    object : Migration(1, 2) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
          "ALTER TABLE profiles ADD COLUMN preferredEmergencyRegionCode TEXT NOT NULL DEFAULT 'GB'",
        )
      }
    }

  val ALL_MIGRATIONS: Array<Migration> = arrayOf(MIGRATION_1_2)
}
