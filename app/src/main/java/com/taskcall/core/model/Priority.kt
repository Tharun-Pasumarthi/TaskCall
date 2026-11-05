package com.taskcall.core.model

enum class Priority(val label: String, val level: Int) {
    LOW("Low", 1),
    MEDIUM("Medium", 2),
    HIGH("High", 3),
    URGENT("Urgent", 4);

    companion object {
        fun fromLevel(level: Int): Priority =
            entries.find { it.level == level } ?: MEDIUM
    }
}

