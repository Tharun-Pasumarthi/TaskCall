package com.taskcall.core.model

enum class ReminderType(val label: String) {
    CALL_STYLE("Incoming Call Reminder"),
    NOTIFICATION_ONLY("Standard Notification");

    companion object {
        fun fromName(name: String): ReminderType =
            entries.find { it.name.equals(name, ignoreCase = true) } ?: CALL_STYLE
    }
}

