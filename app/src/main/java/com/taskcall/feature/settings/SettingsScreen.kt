package com.taskcall.feature.settings

import android.content.Context
import android.content.Intent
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhoneInTalk
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Snooze
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.taskcall.core.datastore.AppTheme
import com.taskcall.core.datastore.UserSettings
import com.taskcall.core.model.ReminderType
import com.taskcall.feature.reminders.ReminderActivity
import com.taskcall.ui.theme.CallAcceptGreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val settings by viewModel.userSettings.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // Modal state controllers
    var showCallCustomizationSheet by remember { mutableStateOf(false) }
    var showUrgencySheet by remember { mutableStateOf(false) }
    var showVoiceSheet by remember { mutableStateOf(false) }
    var showDurationSheet by remember { mutableStateOf(false) }
    var showSnoozeSheet by remember { mutableStateOf(false) }
    var showThemeDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Settings & Preferences",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Personalize reminders, voice assistant & behavior",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp)
        ) {
            // Group 1: Reminders & Call Experience
            SettingsGroup(title = "Reminders & Call Screen") {
                SettingsCardItem(
                    title = "Call Screen Customization",
                    subtitle = "${settings.callerName} • ${settings.callAnimation.replaceFirstChar { it.titlecase() }} • ${if (settings.defaultReminderType == ReminderType.CALL_STYLE) "Full Screen" else "Compact"}",
                    icon = Icons.Default.PhoneInTalk,
                    iconBgColor = MaterialTheme.colorScheme.primaryContainer,
                    iconTint = MaterialTheme.colorScheme.primary,
                    onClick = { showCallCustomizationSheet = true }
                )

                SettingsCardItem(
                    title = "Dynamic Urgency Engine",
                    subtitle = if (settings.urgencyEscalationEnabled) "Active • Gentle to Crimson Urgent Alert" else "Standard Alerts Only",
                    icon = Icons.Default.Psychology,
                    iconBgColor = MaterialTheme.colorScheme.secondaryContainer,
                    iconTint = MaterialTheme.colorScheme.secondary,
                    onClick = { showUrgencySheet = true }
                )

                SettingsCardItem(
                    title = "Snooze & Interval Rules",
                    subtitle = "${settings.defaultSnoozeMinutes} mins default • Max ${settings.maxSnoozeCount} snoozes allowed",
                    icon = Icons.Default.Snooze,
                    iconBgColor = MaterialTheme.colorScheme.tertiaryContainer,
                    iconTint = MaterialTheme.colorScheme.tertiary,
                    onClick = { showSnoozeSheet = true }
                )
            }

            // Group 2: Voice & Scheduling Intelligence
            SettingsGroup(title = "Voice & Intelligence") {
                SettingsCardItem(
                    title = "Voice Task Creation",
                    subtitle = if (settings.buddyWakePhraseEnabled) "Listening active • 'Hey, Buddy!'" else "Manual microphone button only",
                    icon = Icons.Default.Mic,
                    iconBgColor = Color(0xFF0284C7).copy(alpha = 0.2f),
                    iconTint = Color(0xFF0284C7),
                    onClick = { showVoiceSheet = true }
                )

                SettingsCardItem(
                    title = "Task Duration Intelligence",
                    subtitle = if (settings.durationIntelligenceEnabled) "Active • Historical completion learning & conflict warnings" else "Disabled",
                    icon = Icons.Default.Timer,
                    iconBgColor = MaterialTheme.colorScheme.primaryContainer,
                    iconTint = MaterialTheme.colorScheme.primary,
                    onClick = { showDurationSheet = true }
                )
            }

            // Group 3: Appearance & Security
            SettingsGroup(title = "Appearance & System") {
                SettingsCardItem(
                    title = "App Theme",
                    subtitle = settings.theme.name.lowercase().replaceFirstChar { it.titlecase() },
                    icon = Icons.Default.Palette,
                    iconBgColor = MaterialTheme.colorScheme.surfaceVariant,
                    iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
                    onClick = { showThemeDialog = true }
                )

                SettingsCardItem(
                    title = "Local Privacy & Storage",
                    subtitle = "100% On-Device • Encrypted Room SQLite • Zero Tracking",
                    icon = Icons.Default.Security,
                    iconBgColor = Color(0xFF10B981).copy(alpha = 0.18f),
                    iconTint = Color(0xFF10B981),
                    onClick = {}
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    // Modal 1: Call Screen Customization
    if (showCallCustomizationSheet) {
        ModalBottomSheet(
            onDismissRequest = { showCallCustomizationSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            CallCustomizationSheetContent(
                settings = settings,
                context = context,
                viewModel = viewModel,
                onDismiss = { showCallCustomizationSheet = false }
            )
        }
    }

    // Modal 2: Dynamic Urgency Engine
    if (showUrgencySheet) {
        ModalBottomSheet(
            onDismissRequest = { showUrgencySheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            UrgencyEngineSheetContent(
                settings = settings,
                viewModel = viewModel
            )
        }
    }

    // Modal 3: Voice Task Assistant
    if (showVoiceSheet) {
        ModalBottomSheet(
            onDismissRequest = { showVoiceSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            VoiceSettingsSheetContent(
                settings = settings,
                viewModel = viewModel
            )
        }
    }

    // Modal 4: Duration Intelligence
    if (showDurationSheet) {
        ModalBottomSheet(
            onDismissRequest = { showDurationSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            DurationIntelligenceSheetContent(
                settings = settings,
                viewModel = viewModel
            )
        }
    }

    // Modal 5: Snooze Configuration
    if (showSnoozeSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSnoozeSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            SnoozeRulesSheetContent(
                settings = settings,
                viewModel = viewModel
            )
        }
    }

    // Dialog: App Theme Selector
    if (showThemeDialog) {
        AlertDialog(
            onDismissRequest = { showThemeDialog = false },
            title = { Text("Choose App Theme", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        AppTheme.SYSTEM to "System Default",
                        AppTheme.LIGHT to "Light Theme",
                        AppTheme.DARK to "Dark Theme"
                    ).forEach { (theme, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.setTheme(theme)
                                    showThemeDialog = false
                                }
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = settings.theme == theme,
                                onClick = {
                                    viewModel.setTheme(theme)
                                    showThemeDialog = false
                                }
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(label, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showThemeDialog = false }) {
                    Text("Close")
                }
            }
        )
    }
}

@Composable
private fun SettingsGroup(
    title: String,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.5.sp,
            modifier = Modifier.padding(start = 4.dp, bottom = 2.dp)
        )
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column {
                content()
            }
        }
    }
}

@Composable
private fun SettingsCardItem(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconBgColor: Color,
    iconTint: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(iconBgColor),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(22.dp)
            )
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.outline
            )
        }

        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = "Open",
            tint = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun CallCustomizationSheetContent(
    settings: UserSettings,
    context: Context,
    viewModel: SettingsViewModel,
    onDismiss: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .padding(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Text(
            text = "Call Screen Customization",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )

        // Test Call Preview Button
        Button(
            onClick = {
                val intent = Intent(context, ReminderActivity::class.java).apply {
                    putExtra(ReminderActivity.EXTRA_IS_PREVIEW, true)
                    putExtra(ReminderActivity.EXTRA_TASK_ID, -99L)
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
                context.startActivity(intent)
            },
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("📞 Test Call Preview Experience", fontWeight = FontWeight.Bold)
        }

        // Caller Identity Persona
        Column {
            Text("Caller Identity Persona", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("TaskCall Assistant", "Buddy", "Focus Boss", "Coach").forEach { persona ->
                    FilterChip(
                        selected = settings.callerName == persona,
                        onClick = { viewModel.setCallerName(persona) },
                        label = { Text(persona, fontSize = 11.sp) }
                    )
                }
            }
        }

        // Caller Avatar Icon
        Column {
            Text("Caller Avatar Icon", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                listOf(
                    "phone" to Icons.Default.PhoneInTalk,
                    "shield" to Icons.Default.Security,
                    "star" to Icons.Default.Star,
                    "fire" to Icons.Default.LocalFireDepartment,
                    "robot" to Icons.Default.Android
                ).forEach { (id, icon) ->
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(
                                if (settings.callerAvatar == id) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceVariant
                            )
                            .border(
                                width = if (settings.callerAvatar == id) 2.dp else 0.dp,
                                color = MaterialTheme.colorScheme.primary,
                                shape = CircleShape
                            )
                            .clickable { viewModel.setCallerAvatar(id) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = id,
                            tint = if (settings.callerAvatar == id) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        }

        // Incoming Call Animation
        Column {
            Text("Incoming Call Animation", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    "sonar" to "Sonar Ripple",
                    "pulse" to "Classic Pulse",
                    "radar" to "Radar Scan"
                ).forEach { (id, label) ->
                    FilterChip(
                        selected = settings.callAnimation == id,
                        onClick = { viewModel.setCallAnimation(id) },
                        label = { Text(label, fontSize = 11.sp) }
                    )
                }
            }
        }

        // Reminder Presentation
        Column {
            Text("Reminder Presentation", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = settings.defaultReminderType == ReminderType.CALL_STYLE,
                    onClick = { viewModel.setDefaultReminderType(ReminderType.CALL_STYLE) },
                    label = { Text("Full-Screen Call") },
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    selected = settings.defaultReminderType == ReminderType.NOTIFICATION_ONLY,
                    onClick = { viewModel.setDefaultReminderType(ReminderType.NOTIFICATION_ONLY) },
                    label = { Text("Compact Notification") },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Ringtone Sound
        Column {
            Text("Ringtone Sound", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    "classic" to "Classic",
                    "urgent_chime" to "Urgent Chime",
                    "zen" to "Zen / Gentle"
                ).forEach { (id, label) ->
                    FilterChip(
                        selected = settings.ringtonePreset == id,
                        onClick = { viewModel.setRingtonePreset(id) },
                        label = { Text(label, fontSize = 11.sp) }
                    )
                }
            }
        }

        // Vibration Cadence
        Column {
            Text("Vibration Cadence", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    "heartbeat" to "Heartbeat",
                    "urgent" to "Urgent",
                    "continuous" to "Continuous",
                    "gentle" to "Gentle"
                ).forEach { (id, label) ->
                    FilterChip(
                        selected = settings.vibrationPattern == id,
                        onClick = { viewModel.setVibrationPattern(id) },
                        label = { Text(label, fontSize = 11.sp) }
                    )
                }
            }
        }

        // Call Duration (Auto-snooze)
        Column {
            Text("Call Duration (Auto-snooze if ignored)", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(15, 30, 45, 60).forEach { seconds ->
                    FilterChip(
                        selected = settings.autoSnoozeTimeoutSeconds == seconds,
                        onClick = { viewModel.setAutoSnoozeTimeoutSeconds(seconds) },
                        label = { Text("${seconds}s") }
                    )
                }
            }
        }
    }
}

@Composable
private fun UrgencyEngineSheetContent(
    settings: UserSettings,
    viewModel: SettingsViewModel
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .padding(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Dynamic Urgency Engine", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Auto Urgency Escalation", fontWeight = FontWeight.SemiBold)
                Text("Progressively adjusts alert intensity based on task timeline and snooze count.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
            }
            Switch(
                checked = settings.urgencyEscalationEnabled,
                onCheckedChange = { viewModel.setAutoUrgencyEscalation(it) }
            )
        }

        // Dynamic Urgency Breakdown Matrix
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                UrgencyRow(condition = "Task is far away", style = "Gentle notification", color = Color(0xFF38BDF8))
                UrgencyRow(condition = "Task time arrives", style = "Normal incoming call", color = Color(0xFF34D399))
                UrgencyRow(condition = "Task snoozed repeatedly", style = "Escalated call (Urgent aura)", color = Color(0xFFFB923C))
                UrgencyRow(condition = "Deadline approaching", style = "Critical alarm (<15m)", color = Color(0xFFEF4444))
                UrgencyRow(condition = "Task completed", style = "Stop all reminders", color = Color(0xFF94A3B8))
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Gentle Pre-Reminder", fontWeight = FontWeight.SemiBold)
                Text("Quiet heads-up alert 15 minutes before scheduled call.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
            }
            Switch(
                checked = settings.gentlePreReminderEnabled,
                onCheckedChange = { viewModel.setGentlePreReminderEnabled(it) }
            )
        }
    }
}

@Composable
private fun UrgencyRow(condition: String, style: String, color: Color) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(condition, style = MaterialTheme.typography.bodySmall)
        Text(style, style = MaterialTheme.typography.bodySmall, color = color, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun VoiceSettingsSheetContent(
    settings: UserSettings,
    viewModel: SettingsViewModel
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .padding(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Voice Task Creation & Wake Phrase", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Wake Phrase: \"Hey, Buddy!\"", fontWeight = FontWeight.SemiBold)
                Text("Detects \"Hey, Buddy!\" in background to launch voice assistant directly.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
            }
            Switch(
                checked = settings.buddyWakePhraseEnabled,
                onCheckedChange = { viewModel.setBuddyWakePhraseEnabled(it) }
            )
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("💡 Example Voice Commands:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                Text("• \"Remind me tomorrow at 7 PM to revise Java for one hour.\"", style = MaterialTheme.typography.bodySmall)
                Text("• \"Hey, Buddy! Urgent call client at 4:30 pm for 45 minutes.\"", style = MaterialTheme.typography.bodySmall)
                Text("• \"Show today's agenda\"", style = MaterialTheme.typography.bodySmall)
                Text("• \"Snooze reminder\" or \"Mark done\"", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun DurationIntelligenceSheetContent(
    settings: UserSettings,
    viewModel: SettingsViewModel
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .padding(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Task Duration Intelligence", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Duration Learning & Conflict Warnings", fontWeight = FontWeight.SemiBold)
                Text("Tracks completion duration history and warns if available time is shorter than usual task duration.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
            }
            Switch(
                checked = settings.durationIntelligenceEnabled,
                onCheckedChange = { viewModel.setDurationIntelligenceEnabled(it) }
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Warn on Overlapping Tasks", fontWeight = FontWeight.SemiBold)
                Text("Show timeline warning when two tasks conflict on your schedule.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
            }
            Switch(
                checked = settings.durationIntelligenceEnabled,
                onCheckedChange = { viewModel.setDurationIntelligenceEnabled(it) }
            )
        }
    }
}

@Composable
private fun SnoozeRulesSheetContent(
    settings: UserSettings,
    viewModel: SettingsViewModel
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .padding(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Text("Snooze Configuration", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

        Column {
            Text("Default Snooze Interval", fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(5, 10, 15, 30).forEach { minutes ->
                    FilterChip(
                        selected = settings.defaultSnoozeMinutes == minutes,
                        onClick = { viewModel.setDefaultSnoozeMinutes(minutes) },
                        label = { Text("${minutes}m") },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        Column {
            Text("Maximum Snooze Count", fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(1, 2, 3, 5, 10).forEach { count ->
                    FilterChip(
                        selected = settings.maxSnoozeCount == count,
                        onClick = { viewModel.setMaxSnoozeCount(count) },
                        label = { Text("$count times") }
                    )
                }
            }
        }
    }
}
