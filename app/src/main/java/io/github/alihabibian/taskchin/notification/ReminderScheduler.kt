package io.github.alihabibian.taskchin.notification

import android.Manifest
import android.app.AlarmManager
import android.app.PendingIntent
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import io.github.alihabibian.taskchin.data.TaskEntity
import java.time.ZoneId

enum class ReminderScheduleResult {
    SCHEDULED,
    NOT_REQUESTED,
    MISSING_DATE_OR_TIME,
    NOTIFICATION_PERMISSION_REQUIRED,
    EXACT_ALARM_PERMISSION_REQUIRED,
    TIME_HAS_PASSED,
    FAILED,
}

class ReminderScheduler(context: Context) {
    private val appContext = context.applicationContext
    private val alarmManager = appContext.getSystemService(AlarmManager::class.java)
    private val notificationManager = appContext.getSystemService(NotificationManager::class.java)

    fun hasNotificationPermission(): Boolean = Build.VERSION.SDK_INT < 33 ||
        appContext.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    fun areNotificationsEnabled(): Boolean {
        if (!notificationManager.areNotificationsEnabled()) return false
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return true
        val channel = notificationManager.getNotificationChannel(ReminderReceiver.CHANNEL_ID)
        return channel == null || channel.importance != NotificationManager.IMPORTANCE_NONE
    }

    fun canScheduleExactAlarms(): Boolean = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
        alarmManager.canScheduleExactAlarms()

    fun schedule(task: TaskEntity): ReminderScheduleResult {
        if (!task.reminderEnabled) return ReminderScheduleResult.NOT_REQUESTED
        val reminderDateTime = task.reminderDateTime() ?: return ReminderScheduleResult.MISSING_DATE_OR_TIME
        if (!hasNotificationPermission() || !areNotificationsEnabled()) {
            return ReminderScheduleResult.NOTIFICATION_PERMISSION_REQUIRED
        }
        if (!canScheduleExactAlarms()) return ReminderScheduleResult.EXACT_ALARM_PERMISSION_REQUIRED

        val triggerAtMillis = reminderDateTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        if (triggerAtMillis <= System.currentTimeMillis()) return ReminderScheduleResult.TIME_HAS_PASSED

        return try {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent(task),
            )
            ReminderScheduleResult.SCHEDULED
        } catch (_: SecurityException) {
            ReminderScheduleResult.EXACT_ALARM_PERMISSION_REQUIRED
        } catch (_: RuntimeException) {
            ReminderScheduleResult.FAILED
        }
    }

    fun cancel(taskId: String) {
        alarmManager.cancel(pendingIntent(taskId, title = ""))
    }

    private fun pendingIntent(task: TaskEntity) = pendingIntent(task.id, task.title)

    private fun pendingIntent(taskId: String, title: String): PendingIntent {
        val intent = Intent(appContext, ReminderReceiver::class.java)
            .setAction(ReminderReceiver.ACTION_SHOW_REMINDER)
            .setData(Uri.parse("taskchin://reminder/$taskId"))
            .putExtra(ReminderReceiver.EXTRA_TASK_ID, taskId)
            .putExtra(ReminderReceiver.EXTRA_TITLE, title)
        return PendingIntent.getBroadcast(
            appContext,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
