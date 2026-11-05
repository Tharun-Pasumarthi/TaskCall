package com.taskcall.feature.reminders

import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PhoneInTalk
import androidx.compose.material.icons.filled.Snooze
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.taskcall.core.model.Priority
import com.taskcall.core.model.Task
import com.taskcall.core.util.DateTimeUtils
import com.taskcall.domain.usecase.SnoozeCalculator
import com.taskcall.ui.components.CategoryChip
import com.taskcall.ui.components.PriorityBadge
import com.taskcall.ui.theme.CallAcceptGreen
import com.taskcall.ui.theme.CallDeclineRed
import com.taskcall.ui.theme.CallSnoozeAmber
import com.taskcall.ui.theme.PriorityHigh
import com.taskcall.ui.theme.PriorityUrgent

@Composable
fun ReminderScreen(
    task: Task,
    onAnswer: () -> Unit,
    onComplete: () -> Unit,
    onSnooze: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    var showSnoozeSheet by remember { mutableStateOf(false) }

    // Pulsing animations for call ripple
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseScale1 by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale1"
    )
    val pulseScale2 by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale2"
    )

    val auraColor = when (task.priority) {
        Priority.URGENT -> PriorityUrgent
        Priority.HIGH -> PriorityHigh
        Priority.MEDIUM -> Color(0xFF0284C7)
        Priority.LOW -> CallAcceptGreen
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF070B16),
                        Color(0xFF0D1426),
                        Color(0xFF171333)
                    )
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
                modifier = Modifier.padding(top = 36.dp)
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
                        imageVector = Icons.Default.PhoneInTalk,
                        contentDescription = null,
                        tint = auraColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "TASKCALL ALERT",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        letterSpacing = 1.2.sp
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PriorityBadge(priority = task.priority)
                    CategoryChip(category = task.category)
                }

                Spacer(modifier = Modifier.height(22.dp))

                Text(
                    text = task.title,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )

                if (task.description.isNotBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = task.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFF94A3B8),
                        textAlign = TextAlign.Center,
                        maxLines = 3
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Scheduled: ${DateTimeUtils.formatTime(task.scheduledTime)}",
                    style = MaterialTheme.typography.titleMedium,
                    color = auraColor,
                    fontWeight = FontWeight.SemiBold
                )

                if (task.snoozeCount > 0) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Previously snoozed ${task.snoozeCount} time(s)",
                        style = MaterialTheme.typography.labelSmall,
                        color = CallSnoozeAmber
                    )
                }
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
                // Mid ripple
                Box(
                    modifier = Modifier
                        .size(140.dp)
                        .scale(pulseScale1)
                        .clip(CircleShape)
                        .background(auraColor.copy(alpha = 0.22f))
                )
                // Core glowing button
                Box(
                    modifier = Modifier
                        .size(96.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(auraColor, auraColor.copy(alpha = 0.7f))
                            )
                        )
                        .border(3.dp, Color.White.copy(alpha = 0.6f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.PhoneInTalk,
                        contentDescription = "Incoming Alert",
                        tint = Color.White,
                        modifier = Modifier.size(46.dp)
                    )
                }
            }

            // Bottom Section: Actions
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Quick Snooze Pill Buttons
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    listOf(5, 10, 15, 30).forEach { minutes ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color(0xFF1E293B).copy(alpha = 0.8f))
                                .border(1.dp, CallSnoozeAmber.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                                .clickable { onSnooze(minutes) }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "+${minutes}m Snooze",
                                style = MaterialTheme.typography.labelSmall,
                                color = CallSnoozeAmber,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Secondary Row: Complete and Custom Snooze
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 32.dp),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    // Snooze Menu Button
                    CallActionCircle(
                        icon = Icons.Default.Snooze,
                        label = "Snooze Menu",
                        bgColor = CallSnoozeAmber.copy(alpha = 0.25f),
                        iconColor = CallSnoozeAmber,
                        onClick = { showSnoozeSheet = true }
                    )

                    // Complete Button
                    CallActionCircle(
                        icon = Icons.Default.Check,
                        label = "Mark Done",
                        bgColor = CallAcceptGreen.copy(alpha = 0.25f),
                        iconColor = CallAcceptGreen,
                        onClick = onComplete
                    )
                }

                Spacer(modifier = Modifier.height(28.dp))

                // Primary Incoming Call Buttons: Dismiss vs Answer
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 32.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Decline / Dismiss
                    CallBigButton(
                        icon = Icons.Default.CallEnd,
                        label = "Dismiss",
                        bgColor = CallDeclineRed,
                        onClick = onDismiss
                    )

                    // Answer / View details
                    CallBigButton(
                        icon = Icons.Default.Call,
                        label = "Answer",
                        bgColor = CallAcceptGreen,
                        onClick = onAnswer
                    )
                }
            }
        }
    }

    // Snooze Selection Dialog
    if (showSnoozeSheet) {
        AlertDialog(
            onDismissRequest = { showSnoozeSheet = false },
            title = { Text("Choose Snooze Duration") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SnoozeCalculator.SNOOZE_OPTIONS_MINUTES.forEach { minutes ->
                        Button(
                            onClick = {
                                showSnoozeSheet = false
                                onSnooze(minutes)
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Snooze for $minutes minutes")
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
private fun CallActionCircle(
    icon: ImageVector,
    label: String,
    bgColor: Color,
    iconColor: Color,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .size(54.dp)
                .clip(CircleShape)
                .background(bgColor),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = iconColor,
                modifier = Modifier.size(26.dp)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFFCBD5E1),
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun CallBigButton(
    icon: ImageVector,
    label: String,
    bgColor: Color,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .size(76.dp)
                .clip(CircleShape)
                .background(bgColor)
                .border(2.dp, Color.White.copy(alpha = 0.4f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = Color.White,
                modifier = Modifier.size(36.dp)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            color = Color.White,
            fontWeight = FontWeight.Bold
        )
    }
}
