
package com.example.take_meds.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface MedicineDao {

    @Query(
        "SELECT * FROM medicines WHERE patientId = :patientId ORDER BY createdAt ASC"
    )
    fun getMedicinesForPatient(patientId: Int): Flow<List<Medicine>>

    @Query("SELECT * FROM medicines ORDER BY createdAt ASC")
    fun getAllMedicines(): Flow<List<Medicine>>

    @Query("SELECT * FROM medicines WHERE id = :id")
    suspend fun getMedicineById(id: Int): Medicine?

    @Insert
    suspend fun insertMedicine(medicine: Medicine)

    @Update
    suspend fun updateMedicine(medicine: Medicine)

    @Delete
    suspend fun deleteMedicine(medicine: Medicine)

    @Query("SELECT * FROM medicines WHERE patientId = :patientId ORDER BY id ASC")
    suspend fun getMedicinesOnce(patientId: Int): List<Medicine>
}
