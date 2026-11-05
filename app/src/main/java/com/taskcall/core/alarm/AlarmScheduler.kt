package com.taskcall.core.alarm

import com.taskcall.core.model.Task

interface AlarmScheduler {
    fun scheduleTaskAlarm(task: Task)
    fun cancelTaskAlarm(taskId: Long)
    fun snoozeTaskAlarm(taskId: Long, minutes: Int)
    suspend fun rescheduleAllAlarms()
}

