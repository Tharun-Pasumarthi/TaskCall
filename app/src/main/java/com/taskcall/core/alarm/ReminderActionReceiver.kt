package com.taskcall.core.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.taskcall.core.datastore.UserPreferencesRepository
import com.taskcall.core.notifications.NotificationHelper
import com.taskcall.data.repository.TaskRepository
import com.taskcall.widget.WidgetUpdateHelper
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class ReminderActionReceiver : BroadcastReceiver() {

    companion object {
        const val ACTION_SNOOZE = "com.taskcall.action.ACTION_SNOOZE"
        const val ACTION_COMPLETE = "com.taskcall.action.ACTION_COMPLETE"
        const val ACTION_DISMISS = "com.taskcall.action.ACTION_DISMISS"

        const val EXTRA_TASK_ID = "extra_task_id"
        const val EXTRA_SNOOZE_MINUTES = "extra_snooze_minutes"

        fun createSnoozeIntent(context: Context, taskId: Long, minutes: Int): Intent =
            Intent(context, ReminderActionReceiver::class.java).apply {
                action = ACTION_SNOOZE
                putExtra(EXTRA_TASK_ID, taskId)
                putExtra(EXTRA_SNOOZE_MINUTES, minutes)
            }

        fun createCompleteIntent(context: Context, taskId: Long): Intent =
            Intent(context, ReminderActionReceiver::class.java).apply {
                action = ACTION_COMPLETE
                putExtra(EXTRA_TASK_ID, taskId)
            }

        fun createDismissIntent(context: Context, taskId: Long): Intent =
            Intent(context, ReminderActionReceiver::class.java).apply {
                action = ACTION_DISMISS
                putExtra(EXTRA_TASK_ID, taskId)
            }
    }

    @Inject
    lateinit var taskRepository: TaskRepository

    @Inject
    lateinit var alarmScheduler: AlarmScheduler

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

        val action = intent.action ?: return

        // Always stop alerts and clear the active notification
        reminderPlayer.stopAlert()
        notificationHelper.cancelReminderNotification(taskId)

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                when (action) {
                    ACTION_SNOOZE -> {
                        val minutes = intent.getIntExtra(EXTRA_SNOOZE_MINUTES, 10)
                        val settings = preferencesRepository.userSettingsFlow.first()
                        val success = taskRepository.snoozeTask(taskId, minutes, settings.maxSnoozeCount)
                        if (success) {
                            alarmScheduler.snoozeTaskAlarm(taskId, minutes)
                        } else {
                            val task = taskRepository.getTaskByIdSync(taskId)
                            if (task != null) {
                                notificationHelper.showMaxSnoozeNotification(task)
                            }
                        }
                    }

                    ACTION_COMPLETE -> {
                        alarmScheduler.cancelTaskAlarm(taskId)
                        val nextTask = taskRepository.completeTask(taskId)
                        if (nextTask != null && nextTask.reminderEnabled) {
                            alarmScheduler.scheduleTaskAlarm(nextTask)
                        }
                    }

                    ACTION_DISMISS -> {
                        taskRepository.dismissTask(taskId)
                    }
                }

                widgetUpdateHelper.updateAllWidgets()
            } finally {
                pendingResult.finish()
            }
        }
    }
}

