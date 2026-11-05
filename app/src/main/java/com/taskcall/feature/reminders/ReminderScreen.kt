package com.taskcall.feature.reminders

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PhoneInTalk
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Snooze
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.taskcall.core.datastore.UserSettings
import com.taskcall.core.model.Priority
import com.taskcall.core.model.Task
import com.taskcall.core.util.DateTimeUtils
import com.taskcall.domain.usecase.DynamicUrgencyEngine
import com.taskcall.domain.usecase.DynamicUrgencyLevel
import com.taskcall.domain.usecase.SnoozeCalculator
import com.taskcall.ui.components.CategoryChip
import com.taskcall.ui.components.PriorityBadge
import com.taskcall.ui.theme.CallAcceptGreen
import com.taskcall.ui.theme.CallDeclineRed
import com.taskcall.ui.theme.CallSnoozeAmber
import com.taskcall.ui.theme.PriorityHigh
import com.taskcall.ui.theme.PriorityUrgent
import kotlinx.coroutines.delay

@Composable
fun ReminderScreen(
    task: Task,
    userSettings: UserSettings = UserSettings(),
    isPreview: Boolean = false,
    onAnswer: () -> Unit,
    onComplete: () -> Unit,
    onSnooze: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    var showSnoozeSheet by remember { mutableStateOf(false) }

    // Dynamic Urgency Evaluation
    val dynamicUrgency = remember(task, userSettings.autoUrgencyEscalation) {
        DynamicUrgencyEngine.evaluateUrgency(
            task = task,
            escalationEnabled = userSettings.autoUrgencyEscalation
        )
    }

    // Auto-snooze countdown
    var remainingSeconds by remember {
        mutableIntStateOf(userSettings.autoSnoozeTimeoutSeconds.coerceAtLeast(15))
    }

    LaunchedEffect(Unit) {
        while (remainingSeconds > 0) {
            delay(1000L)
            remainingSeconds--
        }
        if (!isPreview) {
            onSnooze(userSettings.defaultSnoozeMinutes)
        }
    }

    // Call animation transitions
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseScale1 by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (userSettings.callAnimation == "pulse") 1.2f else 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (dynamicUrgency == DynamicUrgencyLevel.ESCALATED_CALL) 700 else 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale1"
    )
    val pulseScale2 by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (userSettings.callAnimation == "pulse") 1.35f else 1.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (dynamicUrgency == DynamicUrgencyLevel.ESCALATED_CALL) 900 else 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale2"
    )
    val radarRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(2500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "radarRotation"
    )

    val auraColor = when {
        dynamicUrgency == DynamicUrgencyLevel.ESCALATED_CALL || dynamicUrgency == DynamicUrgencyLevel.URGENT_DEADLINE_ALERT -> PriorityUrgent
        task.priority == Priority.URGENT -> PriorityUrgent
        task.priority == Priority.HIGH -> PriorityHigh
        task.priority == Priority.MEDIUM -> Color(0xFF0284C7)
        else -> CallAcceptGreen
    }

    val callerAvatarIcon: ImageVector = when (userSettings.callerAvatar.lowercase()) {
        "shield" -> Icons.Default.Security
        "star" -> Icons.Default.Star
        "fire" -> Icons.Default.LocalFireDepartment
        "robot" -> Icons.Default.Android
        else -> Icons.Default.PhoneInTalk
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = if (dynamicUrgency == DynamicUrgencyLevel.ESCALATED_CALL) {
                        listOf(Color(0xFF2B0B0E), Color(0xFF1F0D16), Color(0xFF171333))
                    } else {
                        listOf(Color(0xFF070B16), Color(0xFF0D1426), Color(0xFF171333))
                    }
                )
            )
            .padding(24.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Section: Header Badge & Task Identity
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(top = 28.dp)
            ) {
                // Incoming Call Badge Pill
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color(0xFF1E293B).copy(alpha = 0.85f))
                        .border(1.dp, auraColor.copy(alpha = 0.4f), RoundedCornerShape(24.dp))
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                ) {
                    Icon(
                        imageVector = callerAvatarIcon,
                        contentDescription = null,
                        tint = auraColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isPreview) "PREVIEW: ${userSettings.callerName.uppercase()}" else userSettings.callerName.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        letterSpacing = 1.2.sp
                    )
                }

                if (dynamicUrgency == DynamicUrgencyLevel.ESCALATED_CALL) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "🔥 ESCALATED ALERT (Repeated Snooze)",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = PriorityUrgent
                    )
                } else if (dynamicUrgency == DynamicUrgencyLevel.URGENT_DEADLINE_ALERT) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "⚠️ DEADLINE CRITICAL (Due in <15m)",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = PriorityUrgent
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PriorityBadge(priority = task.priority)
                    CategoryChip(category = task.category)
                }

                Spacer(modifier = Modifier.height(18.dp))

                Text(
                    text = task.title,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )

                if (task.description.isNotBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = task.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFF94A3B8),
                        textAlign = TextAlign.Center,
                        maxLines = 3
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "Scheduled: ${DateTimeUtils.formatTime(task.scheduledTime)}",
                    style = MaterialTheme.typography.titleMedium,
                    color = auraColor,
                    fontWeight = FontWeight.SemiBold
                )

                if (task.estimatedDurationMinutes != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "⏳ Duration: ${task.estimatedDurationMinutes} mins",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFFBBF24)
                    )
                }

                if (task.snoozeCount > 0) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Previously snoozed ${task.snoozeCount} time(s)",
                        style = MaterialTheme.typography.labelSmall,
                        color = CallSnoozeAmber
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Auto-snoozing in ${remainingSeconds}s",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF64748B)
                )
            }

            // Center: Animated Pulsing Call Avatar with Concentric Ripples
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(190.dp)
            ) {
                // Outermost ripple
                Box(
                    modifier = Modifier
                        .size(180.dp)
                        .scale(pulseScale2)
                        .clip(CircleShape)
                        .background(auraColor.copy(alpha = 0.12f))
                )

                // Middle ripple
                Box(
                    modifier = Modifier
                        .size(140.dp)
                        .scale(pulseScale1)
                        .clip(CircleShape)
                        .background(auraColor.copy(alpha = 0.22f))
                )

                // Radar sweep overlay if animation is radar
                if (userSettings.callAnimation == "radar") {
                    Box(
                        modifier = Modifier
                            .size(150.dp)
                            .rotate(radarRotation)
                            .background(
                                Brush.sweepGradient(
                                    listOf(Color.Transparent, auraColor.copy(alpha = 0.4f), Color.Transparent)
                                ),
                                shape = CircleShape
                            )
                    )
                }

                // Inner core avatar circle
                Box(
                    modifier = Modifier
                        .size(96.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(auraColor, auraColor.copy(alpha = 0.7f))
                            )
                        )
                        .border(3.dp, Color.White.copy(alpha = 0.9f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = callerAvatarIcon,
                        contentDescription = "Caller Avatar",
                        tint = Color.White,
                        modifier = Modifier.size(46.dp)
                    )
                }
            }

            // Bottom Section: Immediate Call Actions
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp)
            ) {
                // Quick Snooze Chips Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 20.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    SnoozeQuickChip(label = "+5m Snooze", minutes = 5, onClick = { onSnooze(5) })
                    SnoozeQuickChip(label = "+10m Snooze", minutes = 10, onClick = { onSnooze(10) })
                    SnoozeQuickChip(label = "+15m Snooze", minutes = 15, onClick = { onSnooze(15) })
                    SnoozeQuickChip(label = "+30m Snooze", minutes = 30, onClick = { onSnooze(30) })
                }

                // Secondary Actions: Snooze Options & Complete
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 28.dp),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    ActionButtonSmall(
                        icon = Icons.Default.Snooze,
                        label = "Snooze Menu",
                        color = CallSnoozeAmber,
                        onClick = { showSnoozeSheet = true }
                    )

                    ActionButtonSmall(
                        icon = Icons.Default.Check,
                        label = "Mark Done",
                        color = CallAcceptGreen,
                        onClick = onComplete
                    )
                }

                // Primary Large Incoming Call Controls: Dismiss vs Answer
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Decline / Dismiss Button
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.clickable(onClick = onDismiss)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(76.dp)
                                .clip(CircleShape)
                                .background(CallDeclineRed),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.CallEnd,
                                contentDescription = "Dismiss",
                                tint = Color.White,
                                modifier = Modifier.size(38.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Dismiss",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }

                    // Answer Button
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.clickable(onClick = onAnswer)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(76.dp)
                                .clip(CircleShape)
                                .background(CallAcceptGreen),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Call,
                                contentDescription = "Answer",
                                tint = Color.White,
                                modifier = Modifier.size(38.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Answer",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }

    if (showSnoozeSheet) {
        AlertDialog(
            onDismissRequest = { showSnoozeSheet = false },
            title = { Text("Choose Snooze Duration") },
            text = {
                Column {
                    listOf(5, 10, 15, 30).forEach { mins ->
                        TextButton(
                            onClick = {
                                showSnoozeSheet = false
                                onSnooze(mins)
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Snooze for $mins minutes",
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showSnoozeSheet = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun SnoozeQuickChip(
    label: String,
    minutes: Int,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF1E293B).copy(alpha = 0.6f))
            .border(1.dp, CallSnoozeAmber.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = CallSnoozeAmber
        )
    }
}

@Composable
private fun ActionButtonSmall(
    icon: ImageVector,
    label: String,
    color: Color,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(color.copy(alpha = 0.22f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = color,
                modifier = Modifier.size(26.dp)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            color = Color.White
        )
    }
}
