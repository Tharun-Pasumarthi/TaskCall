package com.taskcall.feature.reminders

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.taskcall.core.alarm.AlarmScheduler
import com.taskcall.core.alarm.ReminderPlayer
import com.taskcall.core.datastore.UserPreferencesRepository
import com.taskcall.core.datastore.UserSettings
import com.taskcall.core.model.Priority
import com.taskcall.core.model.Task
import com.taskcall.core.notifications.NotificationHelper
import com.taskcall.data.repository.TaskRepository
import com.taskcall.widget.WidgetUpdateHelper
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import javax.inject.Inject

sealed interface ReminderUiState {
    data object Loading : ReminderUiState
    data class Success(
        val task: Task,
        val settings: UserSettings = UserSettings(),
        val isPreview: Boolean = false
    ) : ReminderUiState
    data object Closed : ReminderUiState
}

@HiltViewModel
class ReminderViewModel @Inject constructor(
    private val taskRepository: TaskRepository,
    private val alarmScheduler: AlarmScheduler,
    private val notificationHelper: NotificationHelper,
    private val reminderPlayer: ReminderPlayer,
    private val preferencesRepository: UserPreferencesRepository,
    private val widgetUpdateHelper: WidgetUpdateHelper
) : ViewModel() {

    private val _uiState = MutableStateFlow<ReminderUiState>(ReminderUiState.Loading)
    val uiState: StateFlow<ReminderUiState> = _uiState

    fun loadTask(taskId: Long) {
        if (taskId == -99L) {
            loadPreview()
            return
        }
        viewModelScope.launch {
            val settings = preferencesRepository.userSettingsFlow.first()
            val task = taskRepository.getTaskByIdSync(taskId)
            if (task == null || task.isCompleted) {
                _uiState.value = ReminderUiState.Closed
            } else {
                reminderPlayer.startAlert(
                    soundEnabled = settings.soundEnabled,
                    vibrationEnabled = settings.vibrationEnabled,
                    vibrationPattern = settings.vibrationPattern,
                    ringtonePreset = settings.ringtonePreset
                )
                _uiState.value = ReminderUiState.Success(
                    task = task,
                    settings = settings,
                    isPreview = false
                )
            }
        }
    }

    fun loadPreview() {
        viewModelScope.launch {
            val settings = preferencesRepository.userSettingsFlow.first()
            val dummyTask = Task(
                id = -99L,
                title = "Revise Java Frameworks",
                description = "Complete Module 4 review and concurrency concepts",
                scheduledDate = LocalDate.now(),
                scheduledTime = LocalTime.now(),
                priority = Priority.URGENT,
                category = "Study",
                estimatedDurationMinutes = 60
            )
            reminderPlayer.startAlert(
                soundEnabled = settings.soundEnabled,
                vibrationEnabled = settings.vibrationEnabled,
                vibrationPattern = settings.vibrationPattern,
                ringtonePreset = settings.ringtonePreset
            )
            _uiState.value = ReminderUiState.Success(
                task = dummyTask,
                settings = settings,
                isPreview = true
            )
        }
    }

    fun answerTask(taskId: Long) {
        reminderPlayer.stopAlert()
        if (taskId != -99L) {
            notificationHelper.cancelReminderNotification(taskId)
        }
    }

    fun completeTask(taskId: Long, onDone: () -> Unit) {
        reminderPlayer.stopAlert()
        if (taskId == -99L) {
            _uiState.value = ReminderUiState.Closed
            onDone()
            return
        }
        viewModelScope.launch {
            notificationHelper.cancelReminderNotification(taskId)
            alarmScheduler.cancelTaskAlarm(taskId)

            val nextTask = taskRepository.completeTask(taskId)
            if (nextTask != null && nextTask.reminderEnabled) {
                alarmScheduler.scheduleTaskAlarm(nextTask)
            }

            widgetUpdateHelper.updateAllWidgets()
            _uiState.value = ReminderUiState.Closed
            onDone()
        }
    }

    fun snoozeTask(taskId: Long, minutes: Int, onDone: () -> Unit) {
        reminderPlayer.stopAlert()
        if (taskId == -99L) {
            _uiState.value = ReminderUiState.Closed
            onDone()
            return
        }
        viewModelScope.launch {
            notificationHelper.cancelReminderNotification(taskId)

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

            widgetUpdateHelper.updateAllWidgets()
            _uiState.value = ReminderUiState.Closed
            onDone()
        }
    }

    fun dismissTask(taskId: Long, onDone: () -> Unit) {
        reminderPlayer.stopAlert()
        if (taskId == -99L) {
            _uiState.value = ReminderUiState.Closed
            onDone()
            return
        }
        viewModelScope.launch {
            notificationHelper.cancelReminderNotification(taskId)
            taskRepository.dismissTask(taskId)
            widgetUpdateHelper.updateAllWidgets()
            _uiState.value = ReminderUiState.Closed
            onDone()
        }
    }

    override fun onCleared() {
        super.onCleared()
        reminderPlayer.stopAlert()
    }
}
