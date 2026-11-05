package com.taskcall.feature.settings

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.taskcall.core.alarm.AlarmScheduler
import com.taskcall.core.database.toDomain
import com.taskcall.core.database.toEntity
import com.taskcall.core.datastore.AppTheme
import com.taskcall.core.datastore.UserPreferencesRepository
import com.taskcall.core.datastore.UserSettings
import com.taskcall.core.model.Priority
import com.taskcall.core.model.RecurrenceType
import com.taskcall.core.model.ReminderType
import com.taskcall.core.model.Task
import com.taskcall.core.model.TaskStatus
import com.taskcall.core.util.PermissionUtils
import com.taskcall.data.repository.TaskRepository
import com.taskcall.widget.WidgetUpdateHelper
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.LocalTime
import javax.inject.Inject

data class PermissionStatuses(
    val hasNotificationPermission: Boolean = true,
    val canScheduleExactAlarms: Boolean = true,
    val canUseFullScreenIntent: Boolean = true,
    val isIgnoringBatteryOptimizations: Boolean = true
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val preferencesRepository: UserPreferencesRepository,
    private val taskRepository: TaskRepository,
    private val alarmScheduler: AlarmScheduler,
    private val widgetUpdateHelper: WidgetUpdateHelper
) : ViewModel() {

    val userSettings: StateFlow<UserSettings> = preferencesRepository.userSettingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = UserSettings()
    )

    private val _permissionStatuses = MutableStateFlow(checkPermissions())
    val permissionStatuses: StateFlow<PermissionStatuses> = _permissionStatuses.asStateFlow()

    private val _backupStatus = MutableStateFlow<String?>(null)
    val backupStatus: StateFlow<String?> = _backupStatus.asStateFlow()

    fun refreshPermissions() {
        _permissionStatuses.value = checkPermissions()
    }

    private fun checkPermissions(): PermissionStatuses {
        return PermissionStatuses(
            hasNotificationPermission = PermissionUtils.hasNotificationPermission(context),
            canScheduleExactAlarms = PermissionUtils.canScheduleExactAlarms(context),
            canUseFullScreenIntent = PermissionUtils.canUseFullScreenIntent(context),
            isIgnoringBatteryOptimizations = PermissionUtils.isIgnoringBatteryOptimizations(context)
        )
    }

    fun setTheme(theme: AppTheme) {
        viewModelScope.launch { preferencesRepository.setTheme(theme) }
    }

    fun setDefaultReminderType(type: ReminderType) {
        viewModelScope.launch { preferencesRepository.setDefaultReminderType(type) }
    }

    fun setDefaultSnoozeMinutes(minutes: Int) {
        viewModelScope.launch { preferencesRepository.setDefaultSnoozeMinutes(minutes) }
    }

    fun setMaxSnoozeCount(count: Int) {
        viewModelScope.launch { preferencesRepository.setMaxSnoozeCount(count) }
    }

    fun setVibrationEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setVibrationEnabled(enabled) }
    }

    fun setSoundEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setSoundEnabled(enabled) }
    }

    fun setWarnOverlapping(warn: Boolean) {
        viewModelScope.launch { preferencesRepository.setWarnOverlapping(warn) }
    }

    fun exportBackup(onExportReady: (String) -> Unit) {
        viewModelScope.launch {
            try {
                val tasks = taskRepository.getAllActiveRemindersSync()
                val jsonArray = JSONArray()
                for (task in tasks) {
                    val obj = JSONObject()
                    obj.put("title", task.title)
                    obj.put("description", task.description)
                    obj.put("scheduledDate", task.scheduledDate.toString())
                    obj.put("scheduledTime", task.scheduledTime.toString())
                    obj.put("priority", task.priority.name)
                    obj.put("category", task.category)
                    obj.put("reminderEnabled", task.reminderEnabled)
                    obj.put("reminderType", task.reminderType.name)
                    obj.put("recurrence", task.recurrence.name)
                    jsonArray.put(obj)
                }
                val result = jsonArray.toString(2)
                _backupStatus.value = "Exported ${tasks.size} tasks"
                onExportReady(result)
            } catch (e: Exception) {
                _backupStatus.value = "Export failed: ${e.message}"
            }
        }
    }

    fun importBackup(jsonString: String) {
        viewModelScope.launch {
            try {
                val array = JSONArray(jsonString)
                var count = 0
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val task = Task(
                        title = obj.getString("title"),
                        description = obj.optString("description", ""),
                        scheduledDate = LocalDate.parse(obj.getString("scheduledDate")),
                        scheduledTime = LocalTime.parse(obj.getString("scheduledTime")),
                        priority = Priority.valueOf(obj.optString("priority", "MEDIUM")),
                        category = obj.optString("category", Task.DEFAULT_CATEGORY),
                        reminderEnabled = obj.optBoolean("reminderEnabled", true),
                        reminderType = ReminderType.valueOf(obj.optString("reminderType", "CALL_STYLE")),
                        recurrence = RecurrenceType.valueOf(obj.optString("recurrence", "NONE"))
                    )
                    val newId = taskRepository.createTask(task)
                    if (task.reminderEnabled) {
                        alarmScheduler.scheduleTaskAlarm(task.copy(id = newId))
                    }
                    count++
                }
                widgetUpdateHelper.updateAllWidgets()
                _backupStatus.value = "Successfully imported $count tasks!"
            } catch (e: Exception) {
                _backupStatus.value = "Import error: ${e.message}"
            }
        }
    }

    fun clearBackupStatus() {
        _backupStatus.value = null
    }
}

