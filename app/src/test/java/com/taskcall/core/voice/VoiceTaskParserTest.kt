package com.taskcall.core.voice

import com.taskcall.core.model.Priority
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class VoiceTaskParserTest {

    @Test
    fun parse_examplePromptTask_extractsTitleDateTimeAndDuration() {
        val input = "Remind me tomorrow at 7 PM to revise Java for one hour"
        val result = VoiceTaskParser.parse(input)

        assertEquals("Revise Java", result.title)
        assertEquals(LocalDate.now().plusDays(1), result.scheduledDate)
        assertEquals(LocalTime.of(19, 0), result.scheduledTime)
        assertEquals(60, result.estimatedDurationMinutes)
        assertEquals(false, result.isSystemCommand)
    }

    @Test
    fun parse_urgentTaskWithBuddyWakePhrase() {
        val input = "Hey, Buddy! Urgent call client at 4:30 pm for 45 minutes"
        val result = VoiceTaskParser.parse(input)

        assertEquals("Call client", result.title)
        assertEquals(LocalTime.of(16, 30), result.scheduledTime)
        assertEquals(45, result.estimatedDurationMinutes)
        assertEquals(Priority.URGENT, result.priority)
    }

    @Test
    fun parse_agendaCommand_detectsSystemCommand() {
        val input = "Show today's agenda"
        val result = VoiceTaskParser.parse(input)

        assertTrue(result.isSystemCommand)
        assertEquals("AGENDA", result.commandAction)
    }
}

