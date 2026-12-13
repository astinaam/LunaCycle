package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object for local menstrual period records.
 * Queries expose [Flow] for reactive updates and mutations are suspendable.
 */
@Dao
interface PeriodLogDao {

    @Query("SELECT * FROM period_logs ORDER BY start_date ASC")
    fun observeAllPeriods(): Flow<List<PeriodLogEntity>>

    @Query("SELECT * FROM period_logs ORDER BY start_date ASC")
    suspend fun getAllPeriods(): List<PeriodLogEntity>

    @Query("SELECT * FROM period_logs WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): PeriodLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(period: PeriodLogEntity): Long

    @Update
    suspend fun update(period: PeriodLogEntity)

    @Query("DELETE FROM period_logs WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM period_logs")
    suspend fun deleteAll()
}
