
package com.example.take_meds.data

class DoseTaskRepository(
    private val dao: DoseTaskDao
) {
    fun getPendingTasks(patientId: Int) =
        dao.getPendingTasks(patientId)

    fun getPatientTasks(patientId: Int) =
        dao.getPatientTasks(patientId)

    suspend fun getDueTasks(currentTime: Long) =
        dao.getDueTasks(currentTime)

    suspend fun insertTask(task: DoseTask) =
        dao.insertTask(task)

    suspend fun insertTasks(tasks: List<DoseTask>) {
        dao.insertTasks(tasks)
    }

    suspend fun updateTask(task: DoseTask) {
        dao.updateTask(task)
    }

    suspend fun getTask(taskId: Int) =
        dao.getTask(taskId)

    fun getPendingCount(patientId: Int) =
        dao.getPendingCount(patientId)
}

