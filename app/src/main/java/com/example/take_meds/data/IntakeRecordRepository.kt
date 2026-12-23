
package com.example.take_meds.data

class IntakeRecordRepository(
    private val dao: IntakeRecordDao
) {
    fun getPatientHistory(patientId: Int) =
        dao.getPatientHistory(patientId)

    fun getAllHistory() =
        dao.getAllHistory()

    suspend fun recordIntake(record: IntakeRecord) {
        dao.insertRecord(record)
    }

    suspend fun updateIntake(record: IntakeRecord) {
        dao.updateRecord(record)
    }
}
