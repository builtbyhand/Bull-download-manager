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

    val ALL: Array<Migration> = arrayOf(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
}
