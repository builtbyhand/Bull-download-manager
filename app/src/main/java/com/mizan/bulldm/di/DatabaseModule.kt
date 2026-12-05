package com.mizan.bulldm.di

import android.content.Context
import androidx.room.Room
import com.mizan.bulldm.core.database.BullDatabase
import com.mizan.bulldm.core.database.DownloadDao
import com.mizan.bulldm.core.database.Migrations
import com.mizan.bulldm.core.database.SegmentDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun provideDatabase(
        @ApplicationContext context: Context,
    ): BullDatabase {
        return Room.databaseBuilder(
            context,
            BullDatabase::class.java,
            "bull_dm.db",
        )
            .addMigrations(*Migrations.ALL)
            .build()
    }

    @Provides
    fun provideDownloadDao(database: BullDatabase): DownloadDao = database.downloadDao()

    @Provides
    fun provideSegmentDao(database: BullDatabase): SegmentDao = database.segmentDao()
}
