package com.taskcall.domain.usecase

import com.taskcall.core.model.Task
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

class TaskDurationAdvisorTest {

    @Test
    fun evaluateDurationConflict_whenDurationExceedsDeadline_returnsWarning() {
        val now = LocalDateTime.now()
        val scheduledStart = now
        val durationMinutes = 45
        val deadline = now.plusMinutes(15) // Only 15 mins available!

        val warning = TaskDurationAdvisor.evaluateDurationConflict(
            scheduledStart = scheduledStart,
            durationMinutes = durationMinutes,
            deadline = deadline,
            otherTasks = emptyList()
        )

        assertNotNull(warning)
        assertTrue(warning!!.hasConflict)
        assertTrue(warning.warningMessage.contains("45m"))
        assertTrue(warning.warningMessage.contains("15m"))
    }

    @Test
    fun evaluateDurationConflict_whenSufficientTime_returnsNull() {
        val now = LocalDateTime.now()
        val scheduledStart = now
        val durationMinutes = 30
        val deadline = now.plusMinutes(60)

        val warning = TaskDurationAdvisor.evaluateDurationConflict(
            scheduledStart = scheduledStart,
            durationMinutes = durationMinutes,
            deadline = deadline,
            otherTasks = emptyList()
        )

        assertNull(warning)
    }
}

