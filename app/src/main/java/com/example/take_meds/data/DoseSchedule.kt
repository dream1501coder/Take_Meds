
    package com.example.take_meds.data

    import androidx.room.Entity
    import androidx.room.ForeignKey
    import androidx.room.Index
    import androidx.room.PrimaryKey
    import androidx.room.ColumnInfo

    @Entity(
        tableName = "dose_schedules",
        foreignKeys = [
            ForeignKey(
                entity = Patient::class,
                parentColumns = ["id"],
                childColumns = ["patientId"],
                onDelete = ForeignKey.CASCADE
            )
        ],
        indices = [Index(value = ["patientId"], unique = true)]
    )
    data class DoseSchedule(

        @PrimaryKey(autoGenerate = true)
        val id: Int = 0,

        val patientId: Int,

        val timesPerDay: Int = 2,

        // Interval between consecutive bottles
        val intervalMinutes: Int = 10,

        // Retained for compatibility with existing schedules
        val startTimeMinutes: Int = 480,

        // Custom round times, stored as comma-separated HH:mm values
        @ColumnInfo(defaultValue = "'08:00,20:00'")
        val roundTimes: String = "08:00,20:00",

        val enabled: Boolean = true,

        val createdAt: Long = System.currentTimeMillis()
    )
