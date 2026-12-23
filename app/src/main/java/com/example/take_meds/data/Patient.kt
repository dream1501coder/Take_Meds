
package com.example.take_meds.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "patients")
data class Patient(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val name: String,
    val age: Int? = null,
    val relationship: String = "",
    val createdAt: Long = System.currentTimeMillis()
)
