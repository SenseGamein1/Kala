package com.kala.lunar.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.kala.lunar.data.local.entity.ContextProfileEntity
import com.kala.lunar.data.local.entity.CycleEntity
import com.kala.lunar.data.local.entity.DailyLogEntity
import com.kala.lunar.data.local.entity.FlowChangeEntity
import com.kala.lunar.data.local.entity.RemedyLogEntity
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
interface FlowChangeDao {
    @Query("SELECT * FROM flow_changes ORDER BY timestampMs DESC")
    fun observeAll(): Flow<List<FlowChangeEntity>>

    @Query("SELECT * FROM flow_changes ORDER BY timestampMs DESC")
    suspend fun getAllOnce(): List<FlowChangeEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: FlowChangeEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<FlowChangeEntity>)

    @Query("DELETE FROM flow_changes WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM flow_changes")
    suspend fun deleteAll()
}

@Dao
interface RemedyLogDao {
    @Query("SELECT * FROM remedy_logs ORDER BY timestampMs DESC")
    fun observeAll(): Flow<List<RemedyLogEntity>>

    @Query("SELECT * FROM remedy_logs ORDER BY timestampMs DESC")
    suspend fun getAllOnce(): List<RemedyLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: RemedyLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<RemedyLogEntity>)

    @Query("DELETE FROM remedy_logs WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM remedy_logs")
    suspend fun deleteAll()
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
        profile: ContextProfileEntity,
        flowChangeDao: FlowChangeDao? = null,
        remedyLogDao: RemedyLogDao? = null,
        flowChanges: List<FlowChangeEntity> = emptyList(),
        remedyLogs: List<RemedyLogEntity> = emptyList()
    ) {
        cycleDao.deleteAll()
        dailyLogDao.deleteAll()
        cycleDao.insertAll(cycles)
        dailyLogDao.insertAll(logs)
        profileDao.upsert(profile)
        if (flowChangeDao != null) {
            flowChangeDao.deleteAll()
            flowChangeDao.insertAll(flowChanges)
        }
        if (remedyLogDao != null) {
            remedyLogDao.deleteAll()
            remedyLogDao.insertAll(remedyLogs)
        }
    }
}
