package com.example.take_meds.data

class DoseScheduleRepository(
    private val dao: DoseScheduleDao
) {
    fun getSchedule(patientId: Int) =
        dao.getSchedule(patientId)

    fun getAllSchedules() =
        dao.getAllSchedules()

    suspend fun saveSchedule(schedule: DoseSchedule) {
        dao.saveSchedule(schedule)
    }

    suspend fun deleteSchedule(schedule: DoseSchedule) {
        dao.deleteSchedule(schedule)
    }
}