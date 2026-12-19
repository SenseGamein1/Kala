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
    version = 3,
    exportSchema = true
)
abstract class KalaDatabase : RoomDatabase() {
    abstract fun cycleDao(): CycleDao
    abstract fun dailyLogDao(): DailyLogDao
    abstract fun contextProfileDao(): ContextProfileDao
    abstract fun backupRestoreDao(): BackupRestoreDao

    companion object {
        const val DATABASE_NAME = "kala_lunar.db"

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE context_profile ADD COLUMN exactAge INTEGER NOT NULL DEFAULT 21")
                db.execSQL("ALTER TABLE context_profile ADD COLUMN rawContextStory TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE context_profile ADD COLUMN aiContextSummary TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE context_profile ADD COLUMN weightKg REAL NOT NULL DEFAULT 55.0")
                db.execSQL("ALTER TABLE context_profile ADD COLUMN heightCm INTEGER NOT NULL DEFAULT 160")
            }
        }
    }
}
