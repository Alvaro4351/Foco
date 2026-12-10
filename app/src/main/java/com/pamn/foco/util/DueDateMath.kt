package com.pamn.foco.util

import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset

// El DatePicker de Material trabaja con la fecha a medianoche en UTC, y nosotros guardamos
// un instante real (fecha + hora en la zona del móvil). Estas funciones pasan de uno a otro.
object DueDateMath {

    // Hora que se pone si se elige un día sin elegir hora
    val DEFAULT_TIME: LocalTime = LocalTime.of(23, 59)

    fun combine(pickerDateUtc: Long, hour: Int, minute: Int, zone: ZoneId = ZoneId.systemDefault()): Long {
        val date = Instant.ofEpochMilli(pickerDateUtc).atZone(ZoneOffset.UTC).toLocalDate()
        return date.atTime(hour, minute).atZone(zone).toInstant().toEpochMilli()
    }

    fun toPickerDate(epochMillis: Long, zone: ZoneId = ZoneId.systemDefault()): Long {
        val date = Instant.ofEpochMilli(epochMillis).atZone(zone).toLocalDate()
        return date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    }

    fun timeOf(epochMillis: Long, zone: ZoneId = ZoneId.systemDefault()): LocalTime =
        Instant.ofEpochMilli(epochMillis).atZone(zone).toLocalTime()
}
