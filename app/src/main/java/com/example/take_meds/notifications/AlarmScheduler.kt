
package com.example.take_meds.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.take_meds.data.DoseTask

object AlarmScheduler {

    fun canScheduleExactAlarms(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            return true
        }

        val alarmManager = context.getSystemService(
            Context.ALARM_SERVICE
        ) as AlarmManager

        return alarmManager.canScheduleExactAlarms()
    }

    /**
     * Register an exact alarm for a DoseTask.
     * The task ID is also used as the unique alarm ID.
     */
    fun scheduleTaskReminder(
        context: Context,
        task: DoseTask
    ): Boolean {

        return scheduleReminder(
            context = context,
            reminderId = task.id,
            triggerAtMillis = task.scheduledAt,
            title = "Medicine Reminder",
            message = "${task.globulesRequired} globules of " +
                    "${task.scheduledBottleName} are due."
        )
    }

    /**
     * General-purpose exact alarm registration.
     */
    fun scheduleReminder(
        context: Context,
        reminderId: Int,
        triggerAtMillis: Long,
        title: String,
        message: String
    ): Boolean {

        if (triggerAtMillis <= System.currentTimeMillis()) {
            return false
        }

        if (!canScheduleExactAlarms(context)) {
            return false
        }

        val alarmManager = context.getSystemService(
            Context.ALARM_SERVICE
        ) as AlarmManager

        val intent = Intent(
            context,
            ReminderReceiver::class.java
        ).apply {
            putExtra("title", title)
            putExtra("message", message)
            putExtra("notificationId", reminderId)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            reminderId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or
                    PendingIntent.FLAG_IMMUTABLE
        )

        alarmManager.setExactAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            triggerAtMillis,
            pendingIntent
        )

        return true
    }

    /**
     * Cancel an alarm using its DoseTask ID.
     */
    fun cancelReminder(
        context: Context,
        reminderId: Int
    ) {
        val intent = Intent(
            context,
            ReminderReceiver::class.java
        )

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            reminderId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or
                    PendingIntent.FLAG_IMMUTABLE
        )

        val alarmManager = context.getSystemService(
            Context.ALARM_SERVICE
        ) as AlarmManager

        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
    }
}
