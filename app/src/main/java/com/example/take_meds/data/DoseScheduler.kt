package com.example.take_meds.data

import androidx.room.withTransaction
import java.util.Calendar

class DoseScheduler(
    private val database: AppDatabase,
    private val medicineDao: MedicineDao,
    private val scheduleDao: DoseScheduleDao,
    private val taskDao: DoseTaskDao,
    private val intakeRecordDao: IntakeRecordDao
) {
    suspend fun generateTasks(patientId: Int, dateMillis: Long = System.currentTimeMillis()) {
        val schedule = scheduleDao.getScheduleOnce(patientId) ?: return
        if (!schedule.enabled) return
        val medicines = medicineDao.getMedicinesOnce(patientId)
        if (medicines.isEmpty()) return

        val roundTimes = schedule.roundTimes.split(",").map { it.trim() }.filter { it.isNotBlank() }
        val dayStart = Calendar.getInstance().apply {
            timeInMillis = dateMillis
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }
        val startOfDay = dayStart.timeInMillis
        val endOfDay = Calendar.getInstance().apply {
            timeInMillis = startOfDay
            add(Calendar.DAY_OF_YEAR, 1)
        }.timeInMillis
        val existingTasks = taskDao.getTasksForDay(patientId, startOfDay, endOfDay)

        roundTimes.forEachIndexed { index, time ->
            val parts = time.split(":")
            if (parts.size != 2) return@forEachIndexed
            val hour = parts[0].toIntOrNull() ?: return@forEachIndexed
            val minute = parts[1].toIntOrNull() ?: return@forEachIndexed
            if (hour !in 0..23 || minute !in 0..59) return@forEachIndexed
            val roundTime = Calendar.getInstance().apply {
                timeInMillis = startOfDay
                set(Calendar.HOUR_OF_DAY, hour); set(Calendar.MINUTE, minute)
                set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            val roundNumber = index + 1
            if (existingTasks.any { it.roundNumber == roundNumber && it.sequenceNumber == 1 }) return@forEachIndexed
            val firstMedicine = medicines.first()
            taskDao.insertTask(
                DoseTask(
                    patientId = patientId,
                    scheduledMedicineId = firstMedicine.id,
                    scheduledBottleName = firstMedicine.bottleName,
                    globulesRequired = firstMedicine.globulesPerDose,
                    originalScheduledAt = roundTime,
                    scheduledAt = roundTime,
                    roundNumber = roundNumber,
                    sequenceNumber = 1
                )
            )
        }
    }

    /** Marks the task taken and writes its actual intake record atomically. */
    suspend fun recordTakenAndScheduleNext(
        taskId: Int,
        actualMedicineId: Int,
        actualBottleName: String,
        globulesTaken: Int,
        takenAt: Long = System.currentTimeMillis()
    ): DoseTask? {
        require(globulesTaken > 0) { "Globules taken must be greater than zero." }

        return database.withTransaction {
            val task = taskDao.getTask(taskId) ?: return@withTransaction null
            if (task.status != "PENDING") return@withTransaction null

            val actualMedicine = medicineDao.getMedicinesOnce(task.patientId)
                .firstOrNull { it.id == actualMedicineId }
            if (actualMedicine == null || actualMedicine.bottleName != actualBottleName) {
                // Do not write an intake against a medicine that is not assigned to this patient.
                return@withTransaction null
            }

            val historyStatus = if (actualMedicineId == task.scheduledMedicineId) {
                "TAKEN_AS_SCHEDULED"
            } else {
                "TOOK_ANOTHER"
            }

            taskDao.updateTask(
                task.copy(
                    actualMedicineId = actualMedicineId,
                    actualBottleName = actualBottleName,
                    globulesTaken = globulesTaken,
                    takenAt = takenAt,
                    status = "TAKEN"
                )
            )

            intakeRecordDao.insertRecord(
                IntakeRecord(
                    patientId = task.patientId,
                    scheduledMedicineId = task.scheduledMedicineId,
                    scheduledBottleName = task.scheduledBottleName,
                    actualMedicineId = actualMedicineId,
                    actualBottleName = actualBottleName,
                    globulesTaken = globulesTaken,
                    scheduledAt = task.scheduledAt,
                    takenAt = takenAt,
                    status = historyStatus
                )
            )

            val schedule = scheduleDao.getScheduleOnce(task.patientId)
                ?: return@withTransaction null
            if (!schedule.enabled) return@withTransaction null
            val medicines = medicineDao.getMedicinesOnce(task.patientId)
            val nextIndex = task.sequenceNumber
            if (nextIndex >= medicines.size) return@withTransaction null

            val startOfDay = Calendar.getInstance().apply {
                timeInMillis = task.originalScheduledAt
                set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            val endOfDay = Calendar.getInstance().apply {
                timeInMillis = startOfDay
                add(Calendar.DAY_OF_YEAR, 1)
            }.timeInMillis
            val existing = taskDao.getTasksForDay(task.patientId, startOfDay, endOfDay)
            val nextSequence = task.sequenceNumber + 1
            val alreadyCreated = existing.firstOrNull {
                it.roundNumber == task.roundNumber && it.sequenceNumber == nextSequence
            }
            if (alreadyCreated != null) return@withTransaction alreadyCreated.takeIf { it.status == "PENDING" }

            val nextMedicine = medicines[nextIndex]
            val nextTask = DoseTask(
                patientId = task.patientId,
                scheduledMedicineId = nextMedicine.id,
                scheduledBottleName = nextMedicine.bottleName,
                globulesRequired = nextMedicine.globulesPerDose,
                originalScheduledAt = task.originalScheduledAt,
                scheduledAt = takenAt + schedule.intervalMinutes * 60_000L,
                roundNumber = task.roundNumber,
                sequenceNumber = nextSequence
            )
            val newId = taskDao.insertTask(nextTask)
            nextTask.copy(id = newId.toInt())
        }
    }
}
