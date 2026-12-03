package com.taskcall.widget

import com.taskcall.core.alarm.AlarmScheduler
import com.taskcall.data.repository.TaskRepository
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@EntryPoint
@InstallIn(SingletonComponent::class)
interface WidgetEntryPoint {
    fun taskRepository(): TaskRepository
    fun alarmScheduler(): AlarmScheduler
}

