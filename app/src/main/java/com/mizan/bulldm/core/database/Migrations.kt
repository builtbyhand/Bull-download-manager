package com.mizan.bulldm.core.database

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

object Migrations {
    val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE downloads ADD COLUMN infoHash TEXT")
            db.execSQL("ALTER TABLE downloads ADD COLUMN selectedFilesJson TEXT")
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS torrent_resume (" +
                    "downloadId TEXT NOT NULL PRIMARY KEY, " +
                    "resumeData BLOB NOT NULL, " +
                    "FOREIGN KEY(downloadId) REFERENCES downloads(id) ON DELETE CASCADE" +
                    ")",
            )
        }
    }

    val MIGRATION_2_3 = object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE downloads ADD COLUMN hlsVariantUrl TEXT")
            db.execSQL("ALTER TABLE downloads ADD COLUMN hlsTotalSegments INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE downloads ADD COLUMN hlsDoneSegments INTEGER NOT NULL DEFAULT 0")
        }
    }

    val MIGRATION_3_4 = object : Migration(3, 4) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE downloads ADD COLUMN startedBySchedule INTEGER NOT NULL DEFAULT 0")
        }
    }

    val MIGRATION_4_5 = object : Migration(4, 5) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS host_limits (" +
                    "host TEXT NOT NULL PRIMARY KEY, " +
                    "maxConnections INTEGER NOT NULL, " +
                    "updatedAt INTEGER NOT NULL" +
                    ")",
            )
        }
    }

    val MIGRATION_5_6 = object : Migration(5, 6) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE downloads ADD COLUMN ftpUsername TEXT")
            db.execSQL("ALTER TABLE downloads ADD COLUMN ftpPassword TEXT")
        }
    }

    val MIGRATION_6_7 = object : Migration(6, 7) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE downloads ADD COLUMN dashVideoRepId TEXT")
            db.execSQL("ALTER TABLE downloads ADD COLUMN dashAudioRepId TEXT")
        }
    }

    val ALL: Array<Migration> = arrayOf(
        MIGRATION_1_2,
        MIGRATION_2_3,
        MIGRATION_3_4,
        MIGRATION_4_5,
        MIGRATION_5_6,
        MIGRATION_6_7,
    )
}
