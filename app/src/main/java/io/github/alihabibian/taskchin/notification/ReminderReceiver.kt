package io.github.alihabibian.taskchin.notification

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.content.pm.PackageManager
import android.os.Build
import io.github.alihabibian.taskchin.R
import io.github.alihabibian.taskchin.data.AppPreferences
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_SHOW_REMINDER) return
        if (Build.VERSION.SDK_INT >= 33 &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return

        val taskId = intent.getStringExtra(EXTRA_TASK_ID).orEmpty()
        val title = intent.getStringExtra(EXTRA_TITLE).orEmpty()
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                showNotification(context, taskId, title)
            } catch (_: Exception) {
                // A later reminder can retry if the notification service is temporarily unavailable.
            } finally {
                pendingResult.finish()
            }
        }
    }

    private suspend fun showNotification(context: Context, taskId: String, title: String) {
        val configuredLanguage = runCatching { AppPreferences(context).language.first() }.getOrNull()
        val language = when (configuredLanguage) {
            "fa", "en" -> configuredLanguage
            else -> context.resources.configuration.locales[0]?.language
                ?.takeIf { it == "fa" || it == "en" }
                ?: Locale.getDefault().language.takeIf { it == "fa" || it == "en" }
                ?: "en"
        }
        val configuration = Configuration(context.resources.configuration).apply {
            setLocale(Locale.forLanguageTag(language))
        }
        val localizedContext = context.createConfigurationContext(configuration)
        val notificationManager = context.getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            notificationManager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    localizedContext.getString(R.string.reminder_channel_name),
                    NotificationManager.IMPORTANCE_DEFAULT,
                ),
            )
        }

        @Suppress("DEPRECATION")
        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(localizedContext, CHANNEL_ID)
        } else {
            Notification.Builder(localizedContext)
        }

        val notification = builder.setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title.ifBlank { localizedContext.getString(R.string.reminder_default_title) })
            .setContentText(localizedContext.getString(R.string.reminder_notification_text))
            .setCategory(Notification.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .build()

        notificationManager.notify(taskId.hashCode(), notification)
    }

    companion object {
        const val ACTION_SHOW_REMINDER = "io.github.alihabibian.taskchin.SHOW_REMINDER"
        const val EXTRA_TASK_ID = "task_id"
        const val EXTRA_TITLE = "task_title"
        const val CHANNEL_ID = "task_reminders"
    }
}
