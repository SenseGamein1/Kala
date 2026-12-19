package com.kala.lunar.di

import android.content.Context
import androidx.room.Room
import com.kala.lunar.data.local.KalaDatabase
import com.kala.lunar.data.local.dao.BackupRestoreDao
import com.kala.lunar.data.local.dao.ContextProfileDao
import com.kala.lunar.data.local.dao.CycleDao
import com.kala.lunar.data.local.dao.DailyLogDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): KalaDatabase {
        return Room.databaseBuilder(
            context,
            KalaDatabase::class.java,
            KalaDatabase.DATABASE_NAME
        )
            .addMigrations(KalaDatabase.MIGRATION_1_2, KalaDatabase.MIGRATION_2_3)
            .build()
    }

    @Provides
    fun provideCycleDao(db: KalaDatabase): CycleDao = db.cycleDao()

    @Provides
    fun provideDailyLogDao(db: KalaDatabase): DailyLogDao = db.dailyLogDao()

    @Provides
    fun provideContextProfileDao(db: KalaDatabase): ContextProfileDao = db.contextProfileDao()

    @Provides
    fun provideBackupRestoreDao(db: KalaDatabase): BackupRestoreDao = db.backupRestoreDao()
}
