package com.pamn.foco.util

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

data class DueLabel(val text: String, val isOverdue: Boolean)

// Convierte la fecha límite en algo legible: "Hoy · 18:00", "Mañana · 09:30", "Viernes · 10:00"...
// now y zone se pasan como parámetro para poder probarlo con fechas fijas en los tests.
object DueDateFormatter {

    private val locale = Locale.forLanguageTag("es-ES")
    private val hourFormat = DateTimeFormatter.ofPattern("HH:mm", locale)
    private val dayMonthFormat = DateTimeFormatter.ofPattern("d MMM", locale)
    private val weekdayFormat = DateTimeFormatter.ofPattern("EEEE", locale)

    fun format(
        dueDate: Long,
        now: Long = System.currentTimeMillis(),
        zone: ZoneId = ZoneId.systemDefault(),
        isDone: Boolean = false,
    ): DueLabel {
        val due = Instant.ofEpochMilli(dueDate).atZone(zone)
        val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        val days = ChronoUnit.DAYS.between(today, due.toLocalDate())
        val hour = due.format(hourFormat)

        val text = when (days) {
            0L -> "Hoy · $hour"
            1L -> "Mañana · $hour"
            -1L -> "Ayer · $hour"
            in 2L..6L -> due.format(weekdayFormat).replaceFirstChar { it.titlecase(locale) } + " · $hour"
            else -> due.format(dayMonthFormat).trimEnd('.') + " · $hour"
        }
        return DueLabel(text = text, isOverdue = !isDone && dueDate < now)
    }
}
