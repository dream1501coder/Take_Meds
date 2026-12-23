
package com.example.take_meds.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface IntakeRecordDao {

    @Query(
        """
        SELECT * FROM intake_records
        WHERE patientId = :patientId
        ORDER BY scheduledAt DESC
        """
    )
    fun getPatientHistory(
        patientId: Int
    ): Flow<List<IntakeRecord>>

    @Query(
        """
        SELECT * FROM intake_records
        ORDER BY scheduledAt DESC
        """
    )
    fun getAllHistory(): Flow<List<IntakeRecord>>

    @Insert
    suspend fun insertRecord(record: IntakeRecord)

    @Update
    suspend fun updateRecord(record: IntakeRecord)
}
