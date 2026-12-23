
package com.example.take_meds.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import com.example.take_meds.data.AppDatabase

class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {

        if (intent.action != Intent.ACTION_BOOT_COMPLETED) {
            return
        }

        val pendingResult = goAsync()
        val appContext = context.applicationContext

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val database =
                    AppDatabase.getDatabase(appContext)

                val pendingTasks =
                    database.doseTaskDao().getAllPendingTasks()

                val currentTime = System.currentTimeMillis()

                pendingTasks.forEach { task ->

                    if (task.scheduledAt > currentTime) {

                        AlarmScheduler.scheduleTaskReminder(
                            context = appContext,
                            task = task
                        )
                    }
                }

            } finally {
                pendingResult.finish()
            }
        }
    }
}
