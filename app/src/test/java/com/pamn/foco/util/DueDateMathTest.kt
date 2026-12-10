package com.pamn.foco.util

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime

class DueDateMathTest {

    private val zone = ZoneId.of("Atlantic/Canary")

    @Test
    fun `el dia del calendario mas la hora da el instante en la zona del movil`() {
        // El DatePicker devuelve el 10 de diciembre a medianoche UTC
        val pickerDate = ZonedDateTime.of(2026, 12, 10, 0, 0, 0, 0, ZoneOffset.UTC).toInstant().toEpochMilli()
        val expected = ZonedDateTime.of(2026, 12, 10, 18, 30, 0, 0, zone).toInstant().toEpochMilli()

        assertEquals(expected, DueDateMath.combine(pickerDate, 18, 30, zone))
    }

    @Test
    fun `ida y vuelta conserva el dia y la hora`() {
        val due = ZonedDateTime.of(2026, 12, 11, 9, 15, 0, 0, zone).toInstant().toEpochMilli()

        val pickerDate = DueDateMath.toPickerDate(due, zone)
        val time = DueDateMath.timeOf(due, zone)

        assertEquals(LocalTime.of(9, 15), time)
        assertEquals(due, DueDateMath.combine(pickerDate, time.hour, time.minute, zone))
    }
}
