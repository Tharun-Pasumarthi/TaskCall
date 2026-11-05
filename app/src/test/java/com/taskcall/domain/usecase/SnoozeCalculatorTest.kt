package com.taskcall.domain.usecase

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

class SnoozeCalculatorTest {

    @Test
    fun canSnooze_underLimit_returnsTrue() {
        assertTrue(SnoozeCalculator.canSnooze(currentSnoozeCount = 0, maxSnoozeCount = 3))
        assertTrue(SnoozeCalculator.canSnooze(currentSnoozeCount = 2, maxSnoozeCount = 3))
    }

    @Test
    fun canSnooze_atOrAboveLimit_returnsFalse() {
        assertFalse(SnoozeCalculator.canSnooze(currentSnoozeCount = 3, maxSnoozeCount = 3))
        assertFalse(SnoozeCalculator.canSnooze(currentSnoozeCount = 4, maxSnoozeCount = 3))
    }

    @Test
    fun canSnooze_unlimitedLimit_returnsTrue() {
        assertTrue(SnoozeCalculator.canSnooze(currentSnoozeCount = 10, maxSnoozeCount = 0))
    }

    @Test
    fun calculateSnoozeTime_validMinutes_addsAccurately() {
        val base = LocalDateTime.of(2026, 11, 5, 10, 0)
        val snoozed = SnoozeCalculator.calculateSnoozeTime(base, 15)
        assertEquals(LocalDateTime.of(2026, 11, 5, 10, 15), snoozed)
    }

    @Test
    fun sanitizeSnoozeMinutes_invalid_defaultsTo10() {
        assertEquals(10, SnoozeCalculator.sanitizeSnoozeMinutes(99))
        assertEquals(5, SnoozeCalculator.sanitizeSnoozeMinutes(5))
        assertEquals(30, SnoozeCalculator.sanitizeSnoozeMinutes(30))
    }
}

