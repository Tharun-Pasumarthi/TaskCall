package com.taskcall.feature.schedule

import android.app.DatePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.taskcall.core.util.DateTimeUtils
import com.taskcall.ui.components.EmptyState
import com.taskcall.ui.components.TaskCard
import com.taskcall.ui.theme.CallAcceptGreen
import java.time.LocalDate
import java.time.LocalTime

@Composable
fun ScheduleScreen(
    onNavigateToCreateTask: () -> Unit,
    onNavigateToTaskDetail: (Long) -> Unit,
    viewModel: ScheduleViewModel = hiltViewModel()
) {
    val viewMode by viewModel.viewMode.collectAsStateWithLifecycle()
    val dailyState by viewModel.dailyUiState.collectAsStateWithLifecycle()
    val weeklyState by viewModel.weeklyUiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val today = LocalDate.now()
    val now = LocalTime.now()

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = onNavigateToCreateTask,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(18.dp)
            ) {
                Icon(imageVector = Icons.Default.Add, contentDescription = "Add Task")
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // View Mode Tab: Daily vs Weekly
            TabRow(
                selectedTabIndex = viewMode.ordinal,
                modifier = Modifier.fillMaxWidth()
            ) {
                Tab(
                    selected = viewMode == ScheduleViewMode.DAILY,
                    onClick = { viewModel.setViewMode(ScheduleViewMode.DAILY) },
                    text = { Text("Daily Timeline", fontWeight = FontWeight.SemiBold) }
                )
                Tab(
                    selected = viewMode == ScheduleViewMode.WEEKLY,
                    onClick = { viewModel.setViewMode(ScheduleViewMode.WEEKLY) },
                    text = { Text("Weekly Calendar", fontWeight = FontWeight.SemiBold) }
                )
            }

            if (viewMode == ScheduleViewMode.DAILY) {
                // Interactive 7-Day Day Selector Strip
                val weekStart = DateTimeUtils.getStartOfWeek(dailyState.selectedDate)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    (0..6).forEach { offset ->
                        val date = weekStart.plusDays(offset.toLong())
                        val isSelected = date.isEqual(dailyState.selectedDate)
                        val isToday = date.isEqual(today)

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.primary
                                    else if (isToday) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                                    else MaterialTheme.colorScheme.surface
                                )
                                .border(
                                    width = if (isToday && !isSelected) 1.5.dp else 0.dp,
                                    color = MaterialTheme.colorScheme.primary,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable { viewModel.setSelectedDate(date) }
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = date.dayOfWeek.name.take(3),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.outline
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = date.dayOfMonth.toString(),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                // Date Navigator Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { viewModel.prevDay() }) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous Day")
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                            .clickable {
                                DatePickerDialog(
                                    context,
                                    { _, year, month, dayOfMonth ->
                                        viewModel.setSelectedDate(LocalDate.of(year, month + 1, dayOfMonth))
                                    },
                                    dailyState.selectedDate.year,
                                    dailyState.selectedDate.monthValue - 1,
                                    dailyState.selectedDate.dayOfMonth
                                ).show()
                            }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(imageVector = Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${DateTimeUtils.formatRelativeDate(dailyState.selectedDate)}, ${DateTimeUtils.formatDate(dailyState.selectedDate)}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    IconButton(onClick = { viewModel.nextDay() }) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next Day")
                    }
                }

                // Non-blocking Overlapping Task Conflict Banner
                if (dailyState.conflicts.isNotEmpty()) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = "Warning",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Overlapping Task Warning",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                                dailyState.conflicts.forEach { conflict ->
                                    Text(
                                        text = "• \"${conflict.task1.title}\" & \"${conflict.task2.title}\" (${conflict.minutesApart}m apart)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                            }
                        }
                    }
                }

                // Daily Tasks Timeline
                if (dailyState.tasks.isEmpty()) {
                    EmptyState(
                        title = "No tasks for this day",
                        message = "Your schedule is free on ${DateTimeUtils.formatDate(dailyState.selectedDate)}.",
                        actionLabel = "Schedule Task",
                        onActionClick = onNavigateToCreateTask
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item { Spacer(modifier = Modifier.height(4.dp)) }

                        items(dailyState.tasks, key = { it.id }) { task ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top
                            ) {
                                // Time Column with Glowing Dot
                                Column(
                                    modifier = Modifier.width(66.dp),
                                    horizontalAlignment = Alignment.End
                                ) {
                                    Text(
                                        text = DateTimeUtils.formatTime(task.scheduledTime),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Box(
                                        modifier = Modifier
                                            .padding(top = 4.dp, end = 2.dp)
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (task.isCompleted) CallAcceptGreen
                                                else MaterialTheme.colorScheme.primary
                                            )
                                    )
                                }

                                Spacer(modifier = Modifier.width(10.dp))

                                // Task Card
                                TaskCard(
                                    task = task,
                                    onClick = { onNavigateToTaskDetail(task.id) },
                                    onCompleteToggle = { viewModel.toggleTaskComplete(task) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        item { Spacer(modifier = Modifier.height(80.dp)) }
                    }
                }
            } else {
                // Weekly Schedule View
                val currentWeekStart = weeklyState.weekStartDate
                val currentWeekEnd = currentWeekStart.plusDays(6)

                // Week Navigator
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { viewModel.prevWeek() }) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous Week")
                    }

                    Text(
                        text = "${DateTimeUtils.formatDate(currentWeekStart)} – ${DateTimeUtils.formatDate(currentWeekEnd)}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    IconButton(onClick = { viewModel.nextWeek() }) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next Week")
                    }
                }

                // Weekly Summary Card
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = weeklyState.totalWeekTasks.toString(),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(text = "Total Tasks", style = MaterialTheme.typography.labelSmall)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = weeklyState.completedWeekTasks.toString(),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = CallAcceptGreen
                            )
                            Text(text = "Completed", style = MaterialTheme.typography.labelSmall)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            val rate = if (weeklyState.totalWeekTasks > 0) {
                                (weeklyState.completedWeekTasks * 100) / weeklyState.totalWeekTasks
                            } else 0
                            Text(
                                text = "$rate%",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Text(text = "Completion", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }

                // 7 Days List with Day Click navigation
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    weeklyState.tasksByDay.forEach { (date, tasksForDay) ->
                        item(key = date.toString()) {
                            val isCurrentDay = date.isEqual(today)
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        viewModel.setSelectedDate(date)
                                        viewModel.setViewMode(ScheduleViewMode.DAILY)
                                    },
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isCurrentDay) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                                    } else {
                                        MaterialTheme.colorScheme.surface
                                    }
                                ),
                                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = "${DateTimeUtils.formatDayOfWeek(date)}${if (isCurrentDay) " • Today" else ""}",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isCurrentDay) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        Text(
                                            text = "${tasksForDay.count { it.isCompleted }}/${tasksForDay.size} done",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.outline
                                        )
                                    }

                                    if (tasksForDay.isEmpty()) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "No tasks scheduled • Tap to open daily timeline",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.outline
                                        )
                                    } else {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            tasksForDay.forEach { task ->
                                                TaskCard(
                                                    task = task,
                                                    onClick = { onNavigateToTaskDetail(task.id) },
                                                    onCompleteToggle = { viewModel.toggleTaskComplete(task) }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item { Spacer(modifier = Modifier.height(80.dp)) }
                }
            }
        }
    }
}
