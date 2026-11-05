package com.taskcall.feature.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.taskcall.core.model.Priority
import com.taskcall.core.model.Task
import com.taskcall.data.repository.TaskRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class StatsUiState(
    val totalTasks: Int = 0,
    val completedTasks: Int = 0,
    val pendingTasks: Int = 0,
    val snoozedTasks: Int = 0,
    val completionRatePercentage: Int = 0,
    val totalSnoozesTriggered: Int = 0,
    val categoryBreakdown: Map<String, Int> = emptyMap(),
    val priorityBreakdown: Map<Priority, Int> = emptyMap(),
    val isLoading: Boolean = false
)

@HiltViewModel
class StatsViewModel @Inject constructor(
    taskRepository: TaskRepository
) : ViewModel() {

    val uiState: StateFlow<StatsUiState> = taskRepository.getAllTasks().map { tasks ->
        val total = tasks.size
        val completed = tasks.count { it.isCompleted }
        val pending = tasks.count { !it.isCompleted }
        val snoozed = tasks.count { it.snoozeCount > 0 }
        val rate = if (total > 0) (completed * 100) / total else 0
        val totalSnoozes = tasks.sumOf { it.snoozeCount }

        val categoryMap = tasks.groupBy { it.category }.mapValues { it.value.size }
        val priorityMap = Priority.entries.associateWith { p -> tasks.count { it.priority == p } }

        StatsUiState(
            totalTasks = total,
            completedTasks = completed,
            pendingTasks = pending,
            snoozedTasks = snoozed,
            completionRatePercentage = rate,
            totalSnoozesTriggered = totalSnoozes,
            categoryBreakdown = categoryMap,
            priorityBreakdown = priorityMap,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = StatsUiState(isLoading = true)
    )
}

