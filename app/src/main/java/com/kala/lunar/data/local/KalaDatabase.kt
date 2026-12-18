package com.kala.lunar.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.kala.lunar.data.local.dao.BackupRestoreDao
import com.kala.lunar.data.local.dao.ContextProfileDao
import com.kala.lunar.data.local.dao.CycleDao
import com.kala.lunar.data.local.dao.DailyLogDao
import com.kala.lunar.data.local.entity.ContextProfileEntity
import com.kala.lunar.data.local.entity.CycleEntity
import com.kala.lunar.data.local.entity.DailyLogEntity

@Database(
    entities = [
        CycleEntity::class,
        DailyLogEntity::class,
        ContextProfileEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class KalaDatabase : RoomDatabase() {
    abstract fun cycleDao(): CycleDao
    abstract fun dailyLogDao(): DailyLogDao
    abstract fun contextProfileDao(): ContextProfileDao
    abstract fun backupRestoreDao(): BackupRestoreDao

    companion object {
        const val DATABASE_NAME = "kala_lunar.db"

        // Explicit no-op scaffold illustrating zero-data-loss migration discipline for future versions
        val MIGRATION_1_1 = object : Migration(1, 1) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Schema v1 baseline
            }
        }
    }
}
