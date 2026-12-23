
package com.example.take_meds.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface DoseScheduleDao {

    @Query("SELECT * FROM dose_schedules WHERE patientId = :patientId")
    fun getSchedule(patientId: Int): Flow<DoseSchedule?>

    @Query("SELECT * FROM dose_schedules")
    fun getAllSchedules(): Flow<List<DoseSchedule>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveSchedule(schedule: DoseSchedule)

    @Delete
    suspend fun deleteSchedule(schedule: DoseSchedule)

    @Query("SELECT * FROM dose_schedules WHERE patientId = :patientId LIMIT 1")
    suspend fun getScheduleOnce(patientId: Int): DoseSchedule?
}
