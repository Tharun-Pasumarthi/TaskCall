package com.taskcall.core.model

enum class TaskStatus(val label: String) {
    UPCOMING("Upcoming"),
    PENDING("Pending"),
    SNOOZED("Snoozed"),
    COMPLETED("Completed"),
    MISSED("Missed");

    companion object {
        fun fromName(name: String): TaskStatus =
            entries.find { it.name.equals(name, ignoreCase = true) } ?: UPCOMING
    }
}

