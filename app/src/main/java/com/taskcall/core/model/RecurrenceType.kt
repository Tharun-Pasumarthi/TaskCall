package com.taskcall.core.model

enum class RecurrenceType(val label: String) {
    NONE("Does not repeat"),
    DAILY("Every day"),
    WEEKDAYS("Weekdays (Mon-Fri)"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly"),
    CUSTOM("Custom days");

    companion object {
        fun fromName(name: String): RecurrenceType =
            entries.find { it.name.equals(name, ignoreCase = true) } ?: NONE
    }
}

