
package com.example.take_meds.data

class MedicineRepository(
    private val medicineDao: MedicineDao
) {

    fun getMedicinesForPatient(patientId: Int) =
        medicineDao.getMedicinesForPatient(patientId)

    fun getAllMedicines() =
        medicineDao.getAllMedicines()

    suspend fun addMedicine(medicine: Medicine) {
        medicineDao.insertMedicine(medicine)
    }

    suspend fun updateMedicine(medicine: Medicine) {
        medicineDao.updateMedicine(medicine)
    }

    suspend fun deleteMedicine(medicine: Medicine) {
        medicineDao.deleteMedicine(medicine)
    }
}
