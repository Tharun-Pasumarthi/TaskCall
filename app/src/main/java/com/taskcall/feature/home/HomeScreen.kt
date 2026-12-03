package com.taskcall.feature.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import com.taskcall.core.voice.BuddyVoiceState
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Mic
import com.taskcall.feature.voice.VoiceAssistantSheet
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.HourglassEmpty
import androidx.compose.material.icons.outlined.PhoneInTalk
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Snooze
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.taskcall.core.model.Priority
import com.taskcall.core.model.Task
import com.taskcall.core.util.DateTimeUtils
import com.taskcall.ui.components.CategoryChip
import com.taskcall.ui.components.EmptyState
import com.taskcall.ui.components.PriorityBadge
import com.taskcall.ui.components.TaskCard
import com.taskcall.ui.theme.CallAcceptGreen
import com.taskcall.ui.theme.CallSnoozeAmber
import com.taskcall.widget.WidgetPinHelper

@Composable
fun HomeScreen(
    onNavigateToCreateTask: () -> Unit,
    onNavigateToTaskDetail: (Long) -> Unit,
    onNavigateToStats: () -> Unit,
    onNavigateToSchedule: () -> Unit,
    externalOpenVoiceAssistant: Boolean = false,
    externalInitialVoiceText: String? = null,
    onVoiceAssistantConsumed: () -> Unit = {},
    viewModel: HomeViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var selectedCategoryFilter by remember { mutableStateOf<String?>(null) }
    var showVoiceAssistant by remember { mutableStateOf(false) }
    val context = LocalContext.current

    androidx.compose.runtime.LaunchedEffect(externalOpenVoiceAssistant) {
        if (externalOpenVoiceAssistant) {
            showVoiceAssistant = true
            onVoiceAssistantConsumed()
        }
    }

    val filteredTodayTasks = if (selectedCategoryFilter == null) {
        uiState.todayTasks
    } else {
        uiState.todayTasks.filter { it.category.equals(selectedCategoryFilter, ignoreCase = true) }
    }

    Scaffold(
        floatingActionButton = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Voice Task Assistant Button
                FloatingActionButton(
                    onClick = { showVoiceAssistant = true },
                    containerColor = Color(0xFF0284C7),
                    contentColor = Color.White,
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Icon(imageVector = Icons.Default.Mic, contentDescription = "Voice Task Creation")
                }

                // Standard Task Creation Button
                FloatingActionButton(
                    onClick = onNavigateToCreateTask,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = "Add Task")
                }
            }
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Spacer(modifier = Modifier.height(6.dp))
                // Contextual Header: Greeting, Date, and Stats Navigation
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = uiState.greeting,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "${DateTimeUtils.formatDayOfWeek(uiState.currentDate)} • ${uiState.pendingToday} tasks remaining",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }

                    IconButton(
                        onClick = onNavigateToStats,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.BarChart,
                            contentDescription = "Productivity Stats",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Enterprise Buddy Voice Hearing Sign & Dynamic Animation
            if (uiState.buddyWakePhraseEnabled) {
                item {
                    EnterpriseBuddyHearingCard(
                        onClick = { showVoiceAssistant = true }
                    )
                }
            }

            // Next Reminder Interactive Card
            item {
                AnimatedVisibility(visible = uiState.nextReminderTask != null) {
                    uiState.nextReminderTask?.let { task ->
                        InteractiveNextReminderCard(
                            task = task,
                            onClick = { onNavigateToTaskDetail(task.id) },
                            onQuickComplete = { viewModel.toggleTaskComplete(task) }
                        )
                    }
                }
            }

            // Interactive Radial Progress & Productivity Overview Card
            item {
                InteractiveProgressCard(
                    progress = uiState.completionProgress,
                    completed = uiState.completedToday,
                    total = uiState.totalToday,
                    pending = uiState.pendingToday
                )
            }

            // 4 Status Metrics Grid
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatusMetricPill(
                        icon = Icons.Outlined.CheckCircle,
                        label = "Done",
                        count = uiState.completedToday,
                        color = CallAcceptGreen,
                        modifier = Modifier.weight(1f)
                    )
                    StatusMetricPill(
                        icon = Icons.Outlined.HourglassEmpty,
                        label = "Pending",
                        count = uiState.pendingToday,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    StatusMetricPill(
                        icon = Icons.Outlined.Snooze,
                        label = "Snoozed",
                        count = uiState.snoozedToday,
                        color = CallSnoozeAmber,
                        modifier = Modifier.weight(1f)
                    )
                    StatusMetricPill(
                        icon = Icons.Outlined.Schedule,
                        label = "Missed",
                        count = uiState.missedToday,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Interactive Category Filter Bar
            item {
                val availableCategories = (listOf("All") + uiState.todayTasks.map { it.category }.distinct())
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    availableCategories.forEach { categoryName ->
                        val isSelected = (categoryName == "All" && selectedCategoryFilter == null) ||
                                (selectedCategoryFilter == categoryName)
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                selectedCategoryFilter = if (categoryName == "All") null else categoryName
                            },
                            label = { Text(categoryName) },
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                }
            }

            // Today's Agenda Header
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Today's Schedule",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "View Agenda →",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable(onClick = onNavigateToSchedule)
                    )
                }
            }

            // Today's Tasks
            if (filteredTodayTasks.isEmpty()) {
                item {
                    EmptyState(
                        title = "No tasks in this view",
                        message = if (selectedCategoryFilter != null) {
                            "No tasks in category \"$selectedCategoryFilter\" today."
                        } else {
                            "Your schedule is clear! Create a task to get incoming-call reminders."
                        },
                        actionLabel = "Add a Task",
                        onActionClick = onNavigateToCreateTask
                    )
                }
            } else {
                items(filteredTodayTasks, key = { it.id }) { task ->
                    TaskCard(
                        task = task,
                        onClick = { onNavigateToTaskDetail(task.id) },
                        onCompleteToggle = { viewModel.toggleTaskComplete(task) }
                    )
                }
            }

            // Home Screen Widget Quick Pin Card
            item {
                Spacer(modifier = Modifier.height(4.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Widgets,
                                contentDescription = "Widgets",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Home Screen Widget",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Keep today's schedule visible with 1-tap completion on your launcher.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.outline
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                WidgetPinHelper.pinAgendaWidget(context)
                            },
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("📌 Add", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(72.dp))
            }
        }

        if (showVoiceAssistant) {
            VoiceAssistantSheet(
                initialText = externalInitialVoiceText,
                onDismiss = { showVoiceAssistant = false },
                onConfirmTask = { task ->
                    viewModel.createVoiceTask(task)
                },
                onNavigateToSchedule = onNavigateToSchedule,
                onNavigateToEditTask = {
                    onNavigateToCreateTask()
                }
            )
        }
    }
}

@Composable
fun InteractiveNextReminderCard(
    task: Task,
    onClick: () -> Unit,
    onQuickComplete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "radarPulse")
    val radarScale by infiniteTransition.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "radarScale"
    )

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            // Header Badge with Radar Pulse
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .scale(radarScale)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PhoneInTalk,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "UPCOMING CALL REMINDER",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        letterSpacing = 0.5.sp
                    )
                }

                Text(
                    text = DateTimeUtils.formatTimeRemaining(task.scheduledDateTime),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = task.title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )

            if (task.description.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = task.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                    maxLines = 2
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Action row inside card
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PriorityBadge(priority = task.priority)
                    CategoryChip(category = task.category)
                }

                // Quick Complete Action
                Button(
                    onClick = onQuickComplete,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CallAcceptGreen
                    ),
                    modifier = Modifier.height(34.dp)
                ) {
                    Icon(imageVector = Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Done", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun InteractiveProgressCard(
    progress: Float,
    completed: Int,
    total: Int,
    pending: Int,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Today's Focus",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                val motivationalText = when {
                    total == 0 -> "No tasks scheduled for today"
                    progress >= 1f -> "🎉 All tasks completed! Great work."
                    progress >= 0.5f -> "🔥 Over halfway done, keep pushing!"
                    else -> "⚡ $pending tasks awaiting action"
                }
                Text(
                    text = motivationalText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.outline
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "$completed of $total finished",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            // Canvas Radial Donut Indicator
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(74.dp)
            ) {
                val primaryColor = MaterialTheme.colorScheme.primary
                val trackColor = MaterialTheme.colorScheme.surfaceVariant

                Canvas(modifier = Modifier.size(74.dp)) {
                    val strokeWidth = 8.dp.toPx()
                    // Background track
                    drawCircle(
                        color = trackColor,
                        style = Stroke(width = strokeWidth)
                    )
                    // Progress sweep arc
                    drawArc(
                        color = primaryColor,
                        startAngle = -90f,
                        sweepAngle = progress * 360f,
                        useCenter = false,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                }

                Text(
                    text = "${(progress * 100).toInt()}%",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
fun StatusMetricPill(
    icon: ImageVector,
    label: String,
    count: Int,
    color: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.outline
            )
        }
    }
}

@Composable
fun EnterpriseBuddyHearingCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isListening by BuddyVoiceState.isListening.collectAsStateWithLifecycle()
    val isHearingSound by BuddyVoiceState.isHearingSound.collectAsStateWithLifecycle()
    val lastHeardText by BuddyVoiceState.lastHeardText.collectAsStateWithLifecycle()

    val infiniteTransition = rememberInfiniteTransition(label = "buddyHearingSign")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )

    // Animated equalizers simulating acoustic hearing
    val bar1 by infiniteTransition.animateFloat(
        initialValue = 6f, targetValue = 22f,
        animationSpec = infiniteRepeatable(tween(420, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "b1"
    )
    val bar2 by infiniteTransition.animateFloat(
        initialValue = 12f, targetValue = 30f,
        animationSpec = infiniteRepeatable(tween(560, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "b2"
    )
    val bar3 by infiniteTransition.animateFloat(
        initialValue = 8f, targetValue = 26f,
        animationSpec = infiniteRepeatable(tween(380, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "b3"
    )
    val bar4 by infiniteTransition.animateFloat(
        initialValue = 14f, targetValue = 32f,
        animationSpec = infiniteRepeatable(tween(600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "b4"
    )

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        ),
        border = BorderStroke(
            1.dp,
            Brush.horizontalGradient(
                listOf(
                    if (isHearingSound) Color(0xFF38BDF8) else Color(0xFF0284C7).copy(alpha = 0.55f),
                    Color(0xFF38BDF8).copy(alpha = 0.15f)
                )
            )
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Animated Pulse & Mic Avatar
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .scale(if (isHearingSound) pulseScale else 1f)
                    .background(
                        brush = Brush.radialGradient(
                            colors = if (isHearingSound) {
                                listOf(Color(0xFF38BDF8), Color(0xFF0284C7).copy(alpha = 0.45f))
                            } else {
                                listOf(Color(0xFF0284C7), Color(0xFF0369A1).copy(alpha = 0.45f))
                            }
                        ),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Mic,
                    contentDescription = "Hearing Active",
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }

            // Status Text and Equalizer Bars
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(
                                color = if (isHearingSound) Color(0xFF38BDF8) else Color(0xFF10B981),
                                shape = CircleShape
                            )
                    )
                    Text(
                        text = if (isHearingSound) "Hearing Sound..." else "Buddy Hearing Sign: Active",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isHearingSound) Color(0xFF38BDF8) else MaterialTheme.colorScheme.onSurface
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = if (isHearingSound && lastHeardText.isNotBlank()) {
                        "\"$lastHeardText\""
                    } else {
                        "Say \"Hey, Buddy!\" or tap to speak task"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline,
                    maxLines = 1
                )
            }

            // Real-time animated audio visualizer waves
            Row(
                modifier = Modifier.height(28.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(bar1, bar2, bar3, bar4).forEach { height ->
                    Box(
                        modifier = Modifier
                            .width(3.5.dp)
                            .height(if (isListening) height.dp else 4.dp)
                            .background(
                                brush = Brush.verticalGradient(
                                    colors = listOf(Color(0xFF38BDF8), Color(0xFF0284C7))
                                ),
                                shape = RoundedCornerShape(2.dp)
                            )
                    )
                }
            }
        }
    }
}
