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

  val MIGRATION_2_3 =
    object : Migration(2, 3) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `tracker_items` (
            `id` TEXT NOT NULL,
            `title` TEXT NOT NULL,
            `scheduledTime` TEXT NOT NULL,
            `daysOfWeek` TEXT NOT NULL,
            `reminderEnabled` INTEGER NOT NULL,
            `showDetailsInNotification` INTEGER NOT NULL,
            `isActive` INTEGER NOT NULL,
            `createdAt` TEXT NOT NULL,
            `updatedAt` TEXT NOT NULL,
            PRIMARY KEY(`id`)
          )
          """.trimIndent(),
        )
        db.execSQL(
          "CREATE INDEX IF NOT EXISTS `index_tracker_items_isActive` ON `tracker_items` (`isActive`)",
        )
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `tracker_logs` (
            `id` TEXT NOT NULL,
            `trackerId` TEXT NOT NULL,
            `date` TEXT NOT NULL,
            `status` TEXT NOT NULL,
            `updatedAt` TEXT NOT NULL,
            PRIMARY KEY(`id`),
            FOREIGN KEY(`trackerId`) REFERENCES `tracker_items`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
          )
          """.trimIndent(),
        )
        db.execSQL(
          "CREATE UNIQUE INDEX IF NOT EXISTS `index_tracker_logs_trackerId_date` ON `tracker_logs` (`trackerId`, `date`)",
        )
        db.execSQL(
          "CREATE INDEX IF NOT EXISTS `index_tracker_logs_date` ON `tracker_logs` (`date`)",
        )
      }
    }

  val ALL_MIGRATIONS: Array<Migration> = arrayOf(MIGRATION_1_2, MIGRATION_2_3)
}
