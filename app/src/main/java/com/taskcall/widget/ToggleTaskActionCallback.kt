package com.taskcall.widget

import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import com.taskcall.core.model.TaskStatus
import dagger.hilt.android.EntryPointAccessors
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

class ToggleTaskActionCallback : ActionCallback {

    companion object {
        val taskIdKey = ActionParameters.Key<Long>("toggle_task_id")
    }

    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val taskId = parameters[taskIdKey] ?: return
        val entryPoint = EntryPointAccessors.fromApplication(
            context.applicationContext,
            WidgetEntryPoint::class.java
        )
        val repository = entryPoint.taskRepository()
        val alarmScheduler = entryPoint.alarmScheduler()
        val task = repository.getTaskByIdSync(taskId) ?: return

        if (task.isCompleted) {
            // Plan of Action: Reopen task
            // If the scheduled time has already passed, smart-snooze/reschedule to 15m from now
            val now = LocalDateTime.now()
            val hasPassed = task.scheduledDateTime.isBefore(now)

            if (hasPassed) {
                val newDate = LocalDate.now()
                val newTime = LocalTime.now().plusMinutes(15).withSecond(0).withNano(0)
                repository.rescheduleTask(taskId, newDate, newTime)
                val rescheduled = repository.getTaskByIdSync(taskId)
                if (rescheduled != null && rescheduled.reminderEnabled) {
                    alarmScheduler.scheduleTaskAlarm(rescheduled)
                }
            } else {
                val updated = task.copy(
                    status = TaskStatus.UPCOMING,
                    completedAt = null,
                    updatedAt = System.currentTimeMillis()
                )
                repository.updateTask(updated)
                if (updated.reminderEnabled) {
                    alarmScheduler.scheduleTaskAlarm(updated)
                }
            }
        } else {
            // Complete task
            alarmScheduler.cancelTaskAlarm(taskId)
            val nextOccurrence = repository.completeTask(taskId)
            if (nextOccurrence != null && nextOccurrence.reminderEnabled) {
                alarmScheduler.scheduleTaskAlarm(nextOccurrence)
            }
        }

        val widgetHelper = WidgetUpdateHelper(context)
        widgetHelper.updateAllWidgets()
    }
}

