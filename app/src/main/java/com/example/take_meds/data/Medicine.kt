
package com.example.take_meds.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "medicines",
    foreignKeys = [
        ForeignKey(
            entity = Patient::class,
            parentColumns = ["id"],
            childColumns = ["patientId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("patientId")]
)
data class Medicine(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,

    val patientId: Int,

    val bottleName: String,

    val medicineName: String = "",

    val bottleColor: Long,

    val globulesPerDose: Int,

    val instructions: String = "",

    val createdAt: Long = System.currentTimeMillis()
)
