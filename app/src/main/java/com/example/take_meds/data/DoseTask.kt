
package com.example.take_meds.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "dose_tasks",
    indices = [
        Index(value = ["patientId", "scheduledAt"])
    ]
)
data class DoseTask(

    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,

    val patientId: Int,
    val scheduledMedicineId: Int,
    val scheduledBottleName: String,
    val globulesRequired: Int,

    val originalScheduledAt: Long,
    val scheduledAt: Long,

    val roundNumber: Int,
    val sequenceNumber: Int,

    val actualMedicineId: Int? = null,
    val actualBottleName: String? = null,
    val globulesTaken: Int = 0,
    val takenAt: Long? = null,

    val status: String = "PENDING",
    val createdAt: Long = System.currentTimeMillis()
)
