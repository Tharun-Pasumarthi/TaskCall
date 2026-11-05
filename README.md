# TaskCall — Native Android Task Manager with Call-Style Reminders

**TaskCall** is a full-featured, production-ready native Android task manager built with **Kotlin**, **Jetpack Compose**, and **Material 3**. It features an incoming-call-style scheduled reminder experience designed to ensure critical deadlines and daily agendas are never overlooked.

---

## 🌟 Key Features

1. **Incoming-Call-Style Full-Screen Reminders**:
   - Full-screen incoming-call UI over lock screen with pulsing animation, caller-style avatar, and audio/vibration ringtone alerts.
   - 4 Instant Actions: **Answer** (opens task details), **Snooze** (5, 10, 15, or 30 min), **Dismiss** (keeps task pending), and **Complete** (marks task done).
   - High-priority Heads-Up Notification fallback with embedded action buttons when full-screen presentation is restricted.

2. **Idempotent Snooze System**:
   - Configurable snooze intervals: **5, 10, 15, 30 minutes**.
   - Maximum snooze limit rules (1, 2, 3, 5, or unlimited). Once reached, tasks remain pending with a summary notification and manual rescheduling.
   - Protection against duplicate alarms and duplicate action triggers.

3. **Recurring Tasks Engine**:
   - Built-in recurrence rules: **Daily**, **Weekdays (Mon–Fri)**, **Weekly**, **Monthly**, and **Custom selected days**.
   - Automatically generates and schedules the next occurrence upon completing a recurring task while resetting the checklist and status.

4. **Interactive Task Management**:
   - Detailed task descriptions, scheduled date and time pickers, optional hard deadlines.
   - Priority levels: **Low**, **Medium**, **High**, **Urgent** with visual and color indicators.
   - Default categories (*Personal, Work, Study, Health, Shopping, Other*) plus custom category creation.
   - Interactive checklist with live progress indicators.

5. **Schedule & Conflict Detection**:
   - **Daily Agenda**: Chronological timeline with overlapping-task detection banner alerting when two tasks are scheduled within 30 minutes of each other.
   - **Weekly Calendar**: Week navigation, daily breakdown, and completion rate summaries.

6. **Home Screen Widgets (Jetpack Glance)**:
   - **Compact Widget**: Shows today's date, next upcoming task, scheduled time, app shortcut, and quick-add button.
   - **Daily Agenda Widget**: Scrollable list of today's tasks with priority chips, time markers, and direct task launcher.
   - Automatic database-backed updates on task create, edit, complete, snooze, and reschedule.

7. **100% Offline & Private**:
   - Room SQLite local persistence and DataStore preferences.
   - No internet connection, account registration, or cloud servers required.
   - Built-in JSON local backup export and restore.

8. **Reliability & System Recovery**:
   - `AlarmManager.setAlarmClock()` and exact alarm scheduling.
   - System broadcast receivers recover all active reminders after **device reboot**, **app updates**, **manual time adjustments**, and **timezone changes**.

---

## 🏗️ Architecture & Technology Stack

The project follows the official Android Architecture Guidelines with clear layer separation (**MVVM + Repository Pattern + Clean Architecture**):

```
app/
 ├── core/
 │    ├── alarm/           # AlarmScheduler, AlarmReceiver, ReminderActionReceiver, BootReceiver, ReminderPlayer
 │    ├── database/        # Room Database, TaskEntity, TaskDao, TypeConverters, Hilt DatabaseModule
 │    ├── datastore/       # Jetpack DataStore Preferences, UserSettings, Theme repository
 │    ├── model/           # Domain models: Task, Priority, RecurrenceType, TaskStatus, ChecklistItem
 │    ├── notifications/   # NotificationHelper, Notification Channels (High & Default)
 │    └── util/            # DateTimeUtils, PermissionUtils
 ├── data/
 │    └── repository/      # TaskRepository, TaskRepositoryImpl, RepositoryModule
 ├── domain/
 │    └── usecase/         # RecurrenceCalculator, SnoozeCalculator, ScheduleConflictDetector
 ├── feature/
 │    ├── home/            # HomeScreen, HomeViewModel, Metric cards, Next Reminder preview
 │    ├── tasks/           # TaskListScreen, TaskCreateEditScreen, TaskDetailScreen, TaskViewModel
 │    ├── schedule/        # Daily & Weekly ScheduleScreen, ScheduleViewModel
 │    ├── reminders/       # ReminderActivity, ReminderScreen, ReminderViewModel
 │    ├── settings/        # SettingsScreen, SettingsViewModel, Permissions Hub, Backup/Restore
 │    └── stats/           # ProductivityStatsScreen, StatsViewModel
 ├── navigation/           # Screen definitions, Navigation Compose NavHost, Bottom Navigation
 ├── ui/
 │    ├── components/      # Reusable TaskCard, PriorityBadge, CategoryChip, EmptyState
 │    └── theme/           # Adaptive Material 3 Light/Dark/System Theme, Typography, Colors
 └── widget/               # Jetpack Glance Compact Widget, Daily Agenda Widget, WidgetUpdateHelper
```

### Dependencies
- **Language**: Kotlin 2.0.21
- **UI Toolkit**: Jetpack Compose BOM 2024.10.00 & Material 3 1.3.0
- **Database**: Room 2.6.1 (with Kotlin Symbol Processing `ksp`)
- **Dependency Injection**: Dagger Hilt 2.51.1
- **Widgets**: Jetpack Glance 1.1.1 (`glance-appwidget`, `glance-material3`)
- **Settings**: Jetpack DataStore Preferences 1.1.1
- **Navigation**: Navigation Compose 2.8.3
- **Build**: Gradle 8.9 & Android Gradle Plugin 8.5.2

---

## 🛠️ Build & Installation

### Prerequisites
- JDK 21 (or JDK 17)
- Android SDK with platform `android-35` (or `android-34`) and build-tools `35.0.0`

### Build the Project
To assemble the debug APK:
```bash
./gradlew assembleDebug
```
The resulting APK is generated at:
```
app/build/outputs/apk/debug/app-debug.apk
```

### Run Unit Tests
```bash
./gradlew testDebugUnitTest
```
Test results and HTML reports are written to:
```
app/build/reports/tests/testDebugUnitTest/index.html
```

---

## 📱 Permissions & Platform Limitations

TaskCall utilizes modern Android permissions to ensure reminders trigger reliably:

| Permission | Purpose | Limitation / Fallback |
|---|---|---|
| `POST_NOTIFICATIONS` | Delivers reminder notifications on Android 13+ | If denied, reminders cannot display notifications or lockscreen banners. Settings hub provides a 1-tap grant button. |
| `SCHEDULE_EXACT_ALARM` | Ensures exact alarm execution via `AlarmManager.setAlarmClock()` | If revoked by user in system settings, TaskCall falls back to inexact alarms (`setAndAllowWhileIdle`) without crashing. |
| `USE_FULL_SCREEN_INTENT` | Allows full-screen call-style activity over lock screen on Android 14+ | If background start is restricted, high-priority heads-up notification with action buttons is displayed. |
| `RECEIVE_BOOT_COMPLETED` | Reschedules active alarms automatically after device reboot | Runs in `BootReceiver` directly on device startup. |
| `VIBRATE` | Call-style pulsing vibration cadence | Can be toggled on/off in TaskCall Settings. |

---

## 🧩 Widget Installation

TaskCall provides two Android home screen widgets:
1. **TaskCall Quick (Compact)**: Long press on the home screen, select **Widgets**, locate **TaskCall**, and drag **TaskCall Quick** to your home screen.
2. **TaskCall Daily Agenda**: Drag the **Daily Agenda** widget to view your entire day's agenda. Resize horizontally or vertically to fit your desired layout.

Widgets automatically update whenever tasks are created, modified, completed, snoozed, or rescheduled.

---

## 🧪 Testing Verification

The project includes unit tests for critical business logic:
- `TaskModelTest`: Validates date/time calculation, completion state, and priority ordering.
- `RecurrenceCalculatorTest`: Tests daily, weekday (Fri -> Mon), weekly, monthly, and custom day calculations, plus recurring task cloning and state resets.
- `SnoozeCalculatorTest`: Verifies snooze duration math, maximum snooze thresholds, and input sanitization.
- `ScheduleConflictDetectorTest`: Confirms non-blocking detection of overlapping scheduled tasks on the same calendar day.

