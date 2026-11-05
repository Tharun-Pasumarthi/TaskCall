package com.taskcall.core.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.taskcall.core.datastore.UserPreferencesRepository
import com.taskcall.core.model.ReminderType
import com.taskcall.core.notifications.NotificationHelper
import com.taskcall.data.repository.TaskRepository
import com.taskcall.feature.reminders.ReminderActivity
import com.taskcall.widget.WidgetUpdateHelper
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class AlarmReceiver : BroadcastReceiver() {

    companion object {
        const val ACTION_TRIGGER_REMINDER = "com.taskcall.action.TRIGGER_REMINDER"
        const val EXTRA_TASK_ID = "extra_task_id"
    }

    @Inject
    lateinit var taskRepository: TaskRepository

    @Inject
    lateinit var notificationHelper: NotificationHelper

    @Inject
    lateinit var reminderPlayer: ReminderPlayer

    @Inject
    lateinit var preferencesRepository: UserPreferencesRepository

    @Inject
    lateinit var widgetUpdateHelper: WidgetUpdateHelper

    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getLongExtra(EXTRA_TASK_ID, -1L)
        if (taskId == -1L) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val task = taskRepository.getTaskByIdSync(taskId)
                if (task == null || task.isCompleted || !task.reminderEnabled) {
                    return@launch
                }

                val settings = preferencesRepository.userSettingsFlow.first()

                // Always post notification with fullScreenIntent so system can show HUD or full-screen
                notificationHelper.showReminderNotification(task)

                // Start alert sounds and vibrations if incoming-call style
                if (task.reminderType == ReminderType.CALL_STYLE) {
                    reminderPlayer.startAlert(
                        soundEnabled = settings.soundEnabled,
                        vibrationEnabled = settings.vibrationEnabled
                    )

                    // Also attempt to start ReminderActivity directly for responsive call screen
                    try {
                        val activityIntent = Intent(context, ReminderActivity::class.java).apply {
                            putExtra(ReminderActivity.EXTRA_TASK_ID, task.id)
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                        }
                        context.startActivity(activityIntent)
                    } catch (e: Exception) {
                        // Background activity start may be restricted on some devices;
                        // FullScreenIntent in Notification handles lock screen display
                    }
                }

                // Refresh widgets
                widgetUpdateHelper.updateAllWidgets()
            } finally {
                pendingResult.finish()
            }
        }
    }
}

