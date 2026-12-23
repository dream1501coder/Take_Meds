
package com.example.take_meds.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "intake_records")
data class IntakeRecord(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,

    val patientId: Int,

    // Expected medicine
    val scheduledMedicineId: Int?,
    val scheduledBottleName: String,

    // Medicine actually taken
    val actualMedicineId: Int?,
    val actualBottleName: String,

    val globulesTaken: Int,

    // Scheduled reminder time
    val scheduledAt: Long,

    // Actual intake time
    val takenAt: Long? = null,

    // TAKEN_AS_SCHEDULED, TOOK_ANOTHER,
    // SKIPPED, MISSED
    val status: String,

    val notes: String = "",

    val createdAt: Long = System.currentTimeMillis()
)
