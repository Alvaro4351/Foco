package com.pamn.foco.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class DueDateFormatterTest {

    private val zone = ZoneId.of("Atlantic/Canary")
    private val now = ZonedDateTime.of(2026, 12, 9, 12, 0, 0, 0, zone).toInstant().toEpochMilli()

    private fun at(day: Int, hour: Int, minute: Int = 0) =
        ZonedDateTime.of(2026, 12, day, hour, minute, 0, 0, zone).toInstant().toEpochMilli()

    @Test
    fun `hoy manana y ayer`() {
        assertEquals("Hoy · 18:00", DueDateFormatter.format(at(9, 18), now, zone).text)
        assertEquals("Mañana · 09:30", DueDateFormatter.format(at(10, 9, 30), now, zone).text)
        assertEquals("Ayer · 20:00", DueDateFormatter.format(at(8, 20), now, zone).text)
    }

    @Test
    fun `una fecha pasada esta vencida salvo que la tarea este hecha`() {
        assertTrue(DueDateFormatter.format(at(9, 8), now, zone).isOverdue)
        assertFalse(DueDateFormatter.format(at(9, 8), now, zone, isDone = true).isOverdue)
        assertFalse(DueDateFormatter.format(at(9, 18), now, zone).isOverdue)
    }

    @Test
    fun `dentro de la semana se pone el dia con mayuscula`() {
        val text = DueDateFormatter.format(at(11, 10), now, zone).text // viernes 11
        assertTrue(text.endsWith(" · 10:00"))
        assertTrue(text.first().isUpperCase())
    }
}
