package com.pamn.foco.ui.screens.tasklist

import com.pamn.foco.domain.model.Task
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

object TaskFilters {


    fun isForToday(task: Task, now: Long, zone: ZoneId = ZoneId.systemDefault()): Boolean {
        val due = task.dueDate ?: return false
        val today = toDate(now, zone)
        val dueDay = toDate(due, zone)
        return if (task.isDone) dueDay == today else !dueDay.isAfter(today)
    }

    // Orden por defecto: pendientes primero, luego por fecha (sin fecha al final) y luego por prioridad.

    val defaultOrder: Comparator<Task> =
        compareBy<Task> { it.isDone }
            .thenBy(nullsLast<Long>()) { it.dueDate }
            .thenByDescending { it.priority.ordinal }

    private fun toDate(millis: Long, zone: ZoneId): LocalDate =
        Instant.ofEpochMilli(millis).atZone(zone).toLocalDate()
}
