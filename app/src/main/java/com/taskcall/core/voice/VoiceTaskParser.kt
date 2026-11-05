package com.taskcall.core.voice

import com.taskcall.core.model.Priority
import com.taskcall.core.model.RecurrenceType
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import java.util.regex.Pattern

data class ParsedVoiceResult(
    val title: String,
    val description: String = "",
    val scheduledDate: LocalDate = LocalDate.now(),
    val scheduledTime: LocalTime = LocalTime.now().plusHours(1).withMinute(0).withSecond(0),
    val estimatedDurationMinutes: Int? = null,
    val priority: Priority = Priority.MEDIUM,
    val category: String = "Personal",
    val recurrence: RecurrenceType = RecurrenceType.NONE,
    val isSystemCommand: Boolean = false,
    val commandAction: String? = null
)

object VoiceTaskParser {

    /**
     * Parses natural language speech text into structured task parameters or voice commands.
     * Example inputs:
     * - "Remind me tomorrow at 7 PM to revise Java for one hour"
     * - "Hey Buddy schedule an urgent meeting with investor on Friday at 3:30 pm"
     * - "Show today's agenda"
     * - "Snooze task"
     */
    fun parse(rawText: String): ParsedVoiceResult {
        var text = rawText.trim()
            .replace(Regex("^(hey|hi|hello)?[,\\s]*buddy[!?,\\s]*", RegexOption.IGNORE_CASE), "")
            .trim()

        val lower = text.lowercase(Locale.ROOT)

        // Check for quick voice commands
        if (lower.contains("agenda") || lower.contains("today's schedule") || lower.contains("show tasks")) {
            return ParsedVoiceResult(title = "Show Agenda", isSystemCommand = true, commandAction = "AGENDA")
        }
        if (lower.startsWith("snooze")) {
            return ParsedVoiceResult(title = "Snooze Reminder", isSystemCommand = true, commandAction = "SNOOZE")
        }
        if (lower.startsWith("complete") || lower.contains("mark done")) {
            return ParsedVoiceResult(title = "Complete Task", isSystemCommand = true, commandAction = "COMPLETE")
        }
        if (lower.contains("focus mode") || lower.contains("pomodoro")) {
            return ParsedVoiceResult(title = "Start Focus Mode", isSystemCommand = true, commandAction = "FOCUS")
        }

        // 1. Extract Duration (e.g. "for one hour", "for 45 minutes", "for 2 hours")
        var durationMinutes: Int? = null
        val durationPattern = Pattern.compile("for\\s+(\\d+|one|two|three|half|an?)\\s+(hour|hr|minute|min)s?", Pattern.CASE_INSENSITIVE)
        val durationMatcher = durationPattern.matcher(text)
        if (durationMatcher.find()) {
            val amountStr = durationMatcher.group(1)?.lowercase(Locale.ROOT) ?: "1"
            val unitStr = durationMatcher.group(2)?.lowercase(Locale.ROOT) ?: "minute"
            val num = when (amountStr) {
                "one", "a", "an" -> 1
                "two" -> 2
                "three" -> 3
                "half" -> 30 // handled if hour
                else -> amountStr.toIntOrNull() ?: 1
            }

            durationMinutes = if (unitStr.startsWith("hour") || unitStr.startsWith("hr")) {
                if (amountStr == "half") 30 else num * 60
            } else {
                num
            }
            text = text.removeRange(durationMatcher.start(), durationMatcher.end()).trim()
        }

        // 2. Extract Priority
        var priority = Priority.MEDIUM
        if (text.contains("urgent", ignoreCase = true) || text.contains("asap", ignoreCase = true)) {
            priority = Priority.URGENT
            text = text.replace(Regex("\\b(urgent|asap)\\b", RegexOption.IGNORE_CASE), "").trim()
        } else if (text.contains("high priority", ignoreCase = true) || text.contains("important", ignoreCase = true)) {
            priority = Priority.HIGH
            text = text.replace(Regex("\\b(high priority|important)\\b", RegexOption.IGNORE_CASE), "").trim()
        } else if (text.contains("low priority", ignoreCase = true)) {
            priority = Priority.LOW
            text = text.replace(Regex("\\blow priority\\b", RegexOption.IGNORE_CASE), "").trim()
        }

        // 3. Extract Recurrence
        var recurrence = RecurrenceType.NONE
        if (text.contains("every day", ignoreCase = true) || text.contains("daily", ignoreCase = true)) {
            recurrence = RecurrenceType.DAILY
            text = text.replace(Regex("\\b(every day|daily)\\b", RegexOption.IGNORE_CASE), "").trim()
        } else if (text.contains("every weekday", ignoreCase = true) || text.contains("on weekdays", ignoreCase = true)) {
            recurrence = RecurrenceType.WEEKDAYS
            text = text.replace(Regex("\\b(every weekday|on weekdays)\\b", RegexOption.IGNORE_CASE), "").trim()
        } else if (text.contains("every week", ignoreCase = true) || text.contains("weekly", ignoreCase = true)) {
            recurrence = RecurrenceType.WEEKLY
            text = text.replace(Regex("\\b(every week|weekly)\\b", RegexOption.IGNORE_CASE), "").trim()
        }

        // 4. Extract Category
        val categories = listOf("Work", "Study", "Health", "Shopping", "Personal", "Other")
        var category = "Personal"
        for (cat in categories) {
            val catPattern = Pattern.compile("\\b(category\\s+)?$cat\\b", Pattern.CASE_INSENSITIVE)
            val matcher = catPattern.matcher(text)
            if (matcher.find()) {
                category = cat
                text = matcher.replaceAll("").trim()
                break
            }
        }

        // 5. Extract Date
        var targetDate = LocalDate.now()
        val tomorrowMatcher = Pattern.compile("\\b(tomorrow|tmrw)\\b", Pattern.CASE_INSENSITIVE).matcher(text)
        if (tomorrowMatcher.find()) {
            targetDate = LocalDate.now().plusDays(1)
            text = tomorrowMatcher.replaceAll("").trim()
        } else {
            val dayAfterMatcher = Pattern.compile("\\b(day after tomorrow)\\b", Pattern.CASE_INSENSITIVE).matcher(text)
            if (dayAfterMatcher.find()) {
                targetDate = LocalDate.now().plusDays(2)
                text = dayAfterMatcher.replaceAll("").trim()
            } else {
                // Check weekday names (Monday, Tuesday, etc.)
                for (day in DayOfWeek.values()) {
                    val dayPattern = Pattern.compile("\\b(on\\s+)?(this\\s+|next\\s+)?${day.name}\\b", Pattern.CASE_INSENSITIVE)
                    val dm = dayPattern.matcher(text)
                    if (dm.find()) {
                        targetDate = LocalDate.now().with(TemporalAdjusters.next(day))
                        text = dm.replaceAll("").trim()
                        break
                    }
                }
            }
        }

        // 6. Extract Time
        var targetTime = LocalTime.of(19, 0) // default 7 PM
        val timePattern = Pattern.compile("\\b(?:at\\s+)?(\\d{1,2})(?::(\\d{2}))?\\s*(am|pm)?\\b", Pattern.CASE_INSENSITIVE)
        val tm = timePattern.matcher(text)
        if (tm.find()) {
            val hourRaw = tm.group(1)?.toIntOrNull() ?: 19
            val minuteRaw = tm.group(2)?.toIntOrNull() ?: 0
            val amPm = tm.group(3)?.lowercase(Locale.ROOT)

            var hour = hourRaw
            if (amPm == "pm" && hour < 12) hour += 12
            if (amPm == "am" && hour == 12) hour = 0
            if (amPm == null && hour in 1..6) hour += 12 // Default afternoon/evening assumption for low numbers

            targetTime = LocalTime.of(hour.coerceIn(0, 23), minuteRaw.coerceIn(0, 59))
            text = text.removeRange(tm.start(), tm.end()).trim()
        }

        // 7. Extract Title & Description
        // Remove conversational prefixes: "remind me to", "remind me", "create task", "add task", "schedule"
        var cleanTitle = text
            .replace(Regex("^(remind me to|remind me|create task|add task|schedule|please)\\s*", RegexOption.IGNORE_CASE), "")
            .replace(Regex("^to\\s+", RegexOption.IGNORE_CASE), "")
            .replace(Regex("\\s{2,}", RegexOption.IGNORE_CASE), " ")
            .trim()

        if (cleanTitle.isBlank()) {
            cleanTitle = "New Voice Task"
        } else {
            // Capitalize first letter
            cleanTitle = cleanTitle.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.ROOT) else it.toString() }
        }

        // Contextual description note
        val description = if (durationMinutes != null) "Estimated duration: ${durationMinutes}m" else ""

        return ParsedVoiceResult(
            title = cleanTitle,
            description = description,
            scheduledDate = targetDate,
            scheduledTime = targetTime,
            estimatedDurationMinutes = durationMinutes,
            priority = priority,
            category = category,
            recurrence = recurrence
        )
    }
}
