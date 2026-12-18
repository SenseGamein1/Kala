package com.kala.lunar.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.kala.lunar.data.local.entity.ContextProfileEntity
import com.kala.lunar.data.local.entity.CycleEntity
import com.kala.lunar.data.local.entity.DailyLogEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CycleDao {
    @Query("SELECT * FROM cycles ORDER BY startEpochDay ASC")
    fun observeAll(): Flow<List<CycleEntity>>

    @Query("SELECT * FROM cycles ORDER BY startEpochDay ASC")
    suspend fun getAllOnce(): List<CycleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(cycle: CycleEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(cycles: List<CycleEntity>)

    @Query("DELETE FROM cycles WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM cycles")
    suspend fun deleteAll()
}

@Dao
interface DailyLogDao {
    @Query("SELECT * FROM daily_logs ORDER BY epochDay ASC")
    fun observeAll(): Flow<List<DailyLogEntity>>

    @Query("SELECT * FROM daily_logs ORDER BY epochDay ASC")
    suspend fun getAllOnce(): List<DailyLogEntity>

    @Query("SELECT * FROM daily_logs WHERE epochDay = :epochDay LIMIT 1")
    suspend fun getByDay(epochDay: Long): DailyLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(log: DailyLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(logs: List<DailyLogEntity>)

    @Query("DELETE FROM daily_logs WHERE epochDay = :epochDay")
    suspend fun deleteByDay(epochDay: Long)

    @Query("DELETE FROM daily_logs")
    suspend fun deleteAll()
}

@Dao
interface ContextProfileDao {
    @Query("SELECT * FROM context_profile WHERE id = 1 LIMIT 1")
    fun observeProfile(): Flow<ContextProfileEntity?>

    @Query("SELECT * FROM context_profile WHERE id = 1 LIMIT 1")
    suspend fun getProfileOnce(): ContextProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(profile: ContextProfileEntity)
}

@Dao
interface BackupRestoreDao {
    @Transaction
    suspend fun replaceAll(
        cycleDao: CycleDao,
        dailyLogDao: DailyLogDao,
        profileDao: ContextProfileDao,
        cycles: List<CycleEntity>,
        logs: List<DailyLogEntity>,
        profile: ContextProfileEntity
    ) {
        cycleDao.deleteAll()
        dailyLogDao.deleteAll()
        cycleDao.insertAll(cycles)
        dailyLogDao.insertAll(logs)
        profileDao.upsert(profile)
    }
}
