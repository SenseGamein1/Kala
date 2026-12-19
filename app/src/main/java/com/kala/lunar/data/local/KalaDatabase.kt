package com.kala.lunar.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.kala.lunar.data.local.dao.BackupRestoreDao
import com.kala.lunar.data.local.dao.ContextProfileDao
import com.kala.lunar.data.local.dao.CycleDao
import com.kala.lunar.data.local.dao.DailyLogDao
import com.kala.lunar.data.local.dao.FlowChangeDao
import com.kala.lunar.data.local.dao.RemedyLogDao
import com.kala.lunar.data.local.entity.ContextProfileEntity
import com.kala.lunar.data.local.entity.CycleEntity
import com.kala.lunar.data.local.entity.DailyLogEntity
import com.kala.lunar.data.local.entity.FlowChangeEntity
import com.kala.lunar.data.local.entity.RemedyLogEntity

@Database(
    entities = [
        CycleEntity::class,
        DailyLogEntity::class,
        ContextProfileEntity::class,
        FlowChangeEntity::class,
        RemedyLogEntity::class
    ],
    version = 4,
    exportSchema = true
)
abstract class KalaDatabase : RoomDatabase() {
    abstract fun cycleDao(): CycleDao
    abstract fun dailyLogDao(): DailyLogDao
    abstract fun contextProfileDao(): ContextProfileDao
    abstract fun flowChangeDao(): FlowChangeDao
    abstract fun remedyLogDao(): RemedyLogDao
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

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `flow_changes` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `epochDay` INTEGER NOT NULL,
                        `timestampMs` INTEGER NOT NULL,
                        `productType` TEXT NOT NULL,
                        `fullness` TEXT NOT NULL,
                        `notes` TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `remedy_logs` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `epochDay` INTEGER NOT NULL,
                        `timestampMs` INTEGER NOT NULL,
                        `remedyType` TEXT NOT NULL,
                        `effectiveness` INTEGER NOT NULL,
                        `notes` TEXT NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }
    }
}
