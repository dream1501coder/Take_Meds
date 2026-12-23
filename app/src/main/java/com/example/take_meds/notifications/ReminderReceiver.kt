
package com.example.take_meds.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log

class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {

        Log.d("MED_REMINDER", "ReminderReceiver triggered!")

        val title = intent.getStringExtra("title")
            ?: "Medicine Reminder"

        val message = intent.getStringExtra("message")
            ?: "It's time to take your medicine."

        val notificationId = intent.getIntExtra("notificationId", 1001)

        Log.d("MED_REMINDER", "Title: $title")
        Log.d("MED_REMINDER", "Message: $message")

        NotificationHelper.showReminder(
            context = context,
            title = title,
            message = message,
            notificationId = notificationId
        )

        Log.d("MED_REMINDER", "Notification display function called!")
    }
}