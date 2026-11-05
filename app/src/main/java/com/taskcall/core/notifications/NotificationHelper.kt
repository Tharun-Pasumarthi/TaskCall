package com.taskcall.core.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.taskcall.R
import com.taskcall.core.alarm.ReminderActionReceiver
import com.taskcall.core.model.Priority
import com.taskcall.core.model.Task
import com.taskcall.core.util.DateTimeUtils
import com.taskcall.core.util.PermissionUtils
import com.taskcall.feature.reminders.ReminderActivity
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NotificationHelper @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        const val CHANNEL_REMINDERS_ID = "task_reminders_channel"
        const val CHANNEL_GENERAL_ID = "task_general_channel"
        const val NOTIFICATION_ID_BASE = 10000
    }

    private val notificationManager = NotificationManagerCompat.from(context)

    init {
        createNotificationChannels()
    }

    fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val systemNotificationManager =
                context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                    ?: return

            // High-importance channel for incoming-call reminders
            val reminderChannel = NotificationChannel(
                CHANNEL_REMINDERS_ID,
                context.getString(R.string.channel_reminders_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.channel_reminders_desc)
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 800, 500, 800)
                lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
                val alarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                setSound(
                    alarmSound,
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
            }

            // Default-importance channel for general alerts
            val generalChannel = NotificationChannel(
                CHANNEL_GENERAL_ID,
                context.getString(R.string.channel_general_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.channel_general_desc)
            }

            systemNotificationManager.createNotificationChannel(reminderChannel)
            systemNotificationManager.createNotificationChannel(generalChannel)
        }
    }

    fun showReminderNotification(task: Task) {
        if (!PermissionUtils.hasNotificationPermission(context)) return

        val reminderActivityIntent = Intent(context, ReminderActivity::class.java).apply {
            putExtra(ReminderActivity.EXTRA_TASK_ID, task.id)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

        val fullScreenPendingIntent = PendingIntent.getActivity(
            context,
            task.id.toInt(),
            reminderActivityIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val answerAction = NotificationCompat.Action.Builder(
            R.drawable.ic_launcher_foreground,
            context.getString(R.string.action_answer),
            fullScreenPendingIntent
        ).build()

        val snoozeIntent = ReminderActionReceiver.createSnoozeIntent(context, task.id, 10)
        val snoozePendingIntent = PendingIntent.getBroadcast(
            context,
            (task.id + 100000).toInt(),
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val snoozeAction = NotificationCompat.Action.Builder(
            R.drawable.ic_launcher_foreground,
            "${context.getString(R.string.action_snooze)} (10m)",
            snoozePendingIntent
        ).build()

        val completeIntent = ReminderActionReceiver.createCompleteIntent(context, task.id)
        val completePendingIntent = PendingIntent.getBroadcast(
            context,
            (task.id + 200000).toInt(),
            completeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val completeAction = NotificationCompat.Action.Builder(
            R.drawable.ic_launcher_foreground,
            context.getString(R.string.action_complete),
            completePendingIntent
        ).build()

        val dismissIntent = ReminderActionReceiver.createDismissIntent(context, task.id)
        val dismissPendingIntent = PendingIntent.getBroadcast(
            context,
            (task.id + 300000).toInt(),
            dismissIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val dismissAction = NotificationCompat.Action.Builder(
            R.drawable.ic_launcher_foreground,
            context.getString(R.string.action_dismiss),
            dismissPendingIntent
        ).build()

        val priorityText = when (task.priority) {
            Priority.URGENT -> "🚨 URGENT"
            Priority.HIGH -> "⚡ HIGH"
            Priority.MEDIUM -> "🔹 Medium"
            Priority.LOW -> "⚪ Low"
        }

        val formattedTime = DateTimeUtils.formatTime(task.scheduledTime)
        val subtitle = buildString {
            append("$priorityText • $formattedTime • ${task.category}")
            if (task.description.isNotBlank()) {
                append("\n${task.description.take(120)}")
            }
        }

        val builder = NotificationCompat.Builder(context, CHANNEL_REMINDERS_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Task Reminder: ${task.title}")
            .setContentText(subtitle)
            .setStyle(NotificationCompat.BigTextStyle().bigText(subtitle))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setContentIntent(fullScreenPendingIntent)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .addAction(answerAction)
            .addAction(snoozeAction)
            .addAction(completeAction)
            .addAction(dismissAction)

        try {
            notificationManager.notify(NOTIFICATION_ID_BASE + task.id.toInt(), builder.build())
        } catch (e: SecurityException) {
            e.printStackTrace()
        }
    }

    fun showMaxSnoozeNotification(task: Task) {
        if (!PermissionUtils.hasNotificationPermission(context)) return

        val reminderActivityIntent = Intent(context, ReminderActivity::class.java).apply {
            putExtra(ReminderActivity.EXTRA_TASK_ID, task.id)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            (task.id + 400000).toInt(),
            reminderActivityIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_GENERAL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Max Snoozes Reached: ${task.title}")
            .setContentText("This task has reached its maximum snooze limit and remains pending.")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)

        try {
            notificationManager.notify((NOTIFICATION_ID_BASE + 50000 + task.id).toInt(), builder.build())
        } catch (e: SecurityException) {
            e.printStackTrace()
        }
    }

    fun cancelReminderNotification(taskId: Long) {
        try {
            notificationManager.cancel(NOTIFICATION_ID_BASE + taskId.toInt())
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}

