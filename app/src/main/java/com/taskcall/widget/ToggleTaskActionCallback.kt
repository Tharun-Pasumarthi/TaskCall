package com.taskcall.widget

import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import com.taskcall.core.model.TaskStatus
import dagger.hilt.android.EntryPointAccessors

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
        val task = repository.getTaskByIdSync(taskId) ?: return

        if (task.isCompleted) {
            val updated = task.copy(
                status = TaskStatus.UPCOMING,
                completedAt = null,
                updatedAt = System.currentTimeMillis()
            )
            repository.updateTask(updated)
        } else {
            repository.completeTask(taskId)
        }

        val widgetHelper = WidgetUpdateHelper(context)
        widgetHelper.updateAllWidgets()
    }
}

