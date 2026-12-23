package com.example.take_meds.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface DoseTaskDao {
    @Query("""
        SELECT * FROM dose_tasks
        WHERE patientId = :patientId
        AND status = 'PENDING'
        ORDER BY scheduledAt ASC
    """)
    fun getPendingTasks(patientId: Int): Flow<List<DoseTask>>

    @Query("""
        SELECT * FROM dose_tasks
        WHERE patientId = :patientId
        ORDER BY originalScheduledAt DESC
    """)
    fun getPatientTasks(patientId: Int): Flow<List<DoseTask>>

    @Query("""
        SELECT * FROM dose_tasks
        WHERE scheduledAt <= :currentTime
        AND status = 'PENDING'
        ORDER BY scheduledAt ASC
    """)
    suspend fun getDueTasks(currentTime: Long): List<DoseTask>

    @Insert
    suspend fun insertTask(task: DoseTask): Long

    @Insert
    suspend fun insertTasks(tasks: List<DoseTask>)

    @Update
    suspend fun updateTask(task: DoseTask)

    @Query("SELECT * FROM dose_tasks WHERE id = :taskId LIMIT 1")
    suspend fun getTask(taskId: Int): DoseTask?

    @Query("""
        SELECT COUNT(*) FROM dose_tasks
        WHERE patientId = :patientId AND status = 'PENDING'
    """)
    fun getPendingCount(patientId: Int): Flow<Int>

    @Query("""
        SELECT * FROM dose_tasks
        WHERE patientId = :patientId
        AND originalScheduledAt >= :startOfDay
        AND originalScheduledAt < :endOfDay
    """)
    suspend fun getTasksForDay(patientId: Int, startOfDay: Long, endOfDay: Long): List<DoseTask>

    @Query("SELECT * FROM dose_tasks WHERE status = 'PENDING' ORDER BY scheduledAt ASC")
    suspend fun getAllPendingTasks(): List<DoseTask>

    @Query("SELECT * FROM dose_tasks WHERE status = 'PENDING' ORDER BY scheduledAt ASC")
    fun observeAllPendingTasks(): Flow<List<DoseTask>>

    @Query("""
    SELECT * FROM dose_tasks
    WHERE patientId = :patientId
""")
    suspend fun getTasksForPatientOnce(patientId: Int): List<DoseTask>

    @Query("""
    DELETE FROM dose_tasks
    WHERE patientId = :patientId
""")
    suspend fun deleteTasksForPatient(patientId: Int)
}
