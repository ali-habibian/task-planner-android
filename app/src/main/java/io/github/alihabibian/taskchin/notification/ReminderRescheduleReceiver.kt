package io.github.alihabibian.taskchin.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import io.github.alihabibian.taskchin.data.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class ReminderRescheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action !in RESCHEDULE_ACTIONS) return
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val database = AppDatabase.get(context)
                val scheduler = ReminderScheduler(context)
                database.taskDao().findReminderTasks().forEach { task ->
                    val result = scheduler.schedule(task)
                    database.taskDao().setReminderScheduled(
                        task.id,
                        result == ReminderScheduleResult.SCHEDULED,
                    )
                }
            } catch (_: Exception) {
                // A later app launch will retry scheduling if the database was unavailable.
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        private val RESCHEDULE_ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED",
        )
    }
}
