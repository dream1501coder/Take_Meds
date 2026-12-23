
package com.example.take_meds.data

class PatientRepository(
    private val patientDao: PatientDao
) {
    val allPatients = patientDao.getAllPatients()

    suspend fun addPatient(patient: Patient) {
        patientDao.insertPatient(patient)
    }

    suspend fun updatePatient(patient: Patient) {
        patientDao.updatePatient(patient)
    }

    suspend fun deletePatient(patient: Patient) {
        patientDao.deletePatient(patient)
    }
}
