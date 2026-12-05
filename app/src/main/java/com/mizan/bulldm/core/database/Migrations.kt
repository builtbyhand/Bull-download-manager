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

    val ALL: Array<Migration> = arrayOf(MIGRATION_1_2)
}
