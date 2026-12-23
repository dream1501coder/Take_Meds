
package com.example.take_meds.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        Patient::class,
        Medicine::class,
        DoseSchedule::class,
        IntakeRecord::class,
        DoseTask::class
    ],
    version = 5,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun patientDao(): PatientDao
    abstract fun medicineDao(): MedicineDao
    abstract fun doseScheduleDao(): DoseScheduleDao
    abstract fun intakeRecordDao(): IntakeRecordDao

    abstract fun doseTaskDao(): DoseTaskDao

    companion object {

        @Volatile
        private var INSTANCE: AppDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS medicines (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        patientId INTEGER NOT NULL,
                        bottleName TEXT NOT NULL,
                        medicineName TEXT NOT NULL,
                        bottleColor INTEGER NOT NULL,
                        globulesPerDose INTEGER NOT NULL,
                        instructions TEXT NOT NULL,
                        createdAt INTEGER NOT NULL,
                        FOREIGN KEY(patientId) REFERENCES patients(id)
                        ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_medicines_patientId ON medicines(patientId)"
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS dose_schedules (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        patientId INTEGER NOT NULL,
                        timesPerDay INTEGER NOT NULL,
                        intervalMinutes INTEGER NOT NULL,
                        startTimeMinutes INTEGER NOT NULL,
                        enabled INTEGER NOT NULL,
                        createdAt INTEGER NOT NULL,
                        FOREIGN KEY(patientId) REFERENCES patients(id)
                        ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE UNIQUE INDEX IF NOT EXISTS
                    index_dose_schedules_patientId
                    ON dose_schedules(patientId)
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS intake_records (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        patientId INTEGER NOT NULL,
                        scheduledMedicineId INTEGER,
                        scheduledBottleName TEXT NOT NULL,
                        actualMedicineId INTEGER,
                        actualBottleName TEXT NOT NULL,
                        globulesTaken INTEGER NOT NULL,
                        scheduledAt INTEGER NOT NULL,
                        takenAt INTEGER,
                        status TEXT NOT NULL,
                        notes TEXT NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }


        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {

                db.execSQL("""
            CREATE TABLE IF NOT EXISTS dose_tasks (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                patientId INTEGER NOT NULL,
                scheduledMedicineId INTEGER NOT NULL,
                scheduledBottleName TEXT NOT NULL,
                globulesRequired INTEGER NOT NULL,
                originalScheduledAt INTEGER NOT NULL,
                scheduledAt INTEGER NOT NULL,
                roundNumber INTEGER NOT NULL,
                sequenceNumber INTEGER NOT NULL,
                actualMedicineId INTEGER,
                actualBottleName TEXT,
                globulesTaken INTEGER NOT NULL,
                takenAt INTEGER,
                status TEXT NOT NULL,
                createdAt INTEGER NOT NULL
            )
        """.trimIndent())

                db.execSQL("""
            CREATE INDEX IF NOT EXISTS
            index_dose_tasks_patientId_scheduledAt
            ON dose_tasks(patientId, scheduledAt)
        """.trimIndent())
            }
        }


        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
            ALTER TABLE dose_schedules
            ADD COLUMN roundTimes TEXT NOT NULL DEFAULT '08:00,20:00'
            """.trimIndent()
                )
            }
        }


        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "take_meds_database"
                )
                    .addMigrations(
                        MIGRATION_1_2,
                        MIGRATION_2_3,
                        MIGRATION_3_4,
                        MIGRATION_4_5

                    )
                    .build()

                INSTANCE = instance
                instance
            }
        }
    }
}
