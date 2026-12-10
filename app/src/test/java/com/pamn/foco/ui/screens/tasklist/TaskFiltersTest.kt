package com.pamn.foco.ui.screens.tasklist

import com.pamn.foco.domain.model.Priority
import com.pamn.foco.domain.model.Task
import com.pamn.foco.domain.model.TaskStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class TaskFiltersTest {

    private val zone = ZoneId.of("Atlantic/Canary")
    // Miércoles 9 de diciembre de 2026 a las 12:00
    private val now = ZonedDateTime.of(2026, 12, 9, 12, 0, 0, 0, zone).toInstant().toEpochMilli()
    private val hour = 60 * 60 * 1000L
    private val day = 24 * hour

    private fun task(
        id: String = "1",
        due: Long? = null,
        done: Boolean = false,
        priority: Priority = Priority.MEDIUM,
    ) = Task(
        id = id,
        userId = "u",
        title = "Tarea $id",
        dueDate = due,
        priority = priority,
        status = if (done) TaskStatus.DONE else TaskStatus.PENDING,
        createdAt = 0,
        updatedAt = 0,
    )

    @Test
    fun `una tarea que vence hoy sale en Hoy`() {
        assertTrue(TaskFilters.isForToday(task(due = now + 3 * hour), now, zone))
    }

    @Test
    fun `una tarea pendiente vencida de ayer sigue saliendo en Hoy`() {
        assertTrue(TaskFilters.isForToday(task(due = now - day), now, zone))
    }

    @Test
    fun `una tarea hecha de ayer ya no sale en Hoy`() {
        assertFalse(TaskFilters.isForToday(task(due = now - day, done = true), now, zone))
    }

    @Test
    fun `las tareas de manana y las que no tienen fecha no salen en Hoy`() {
        assertFalse(TaskFilters.isForToday(task(due = now + day), now, zone))
        assertFalse(TaskFilters.isForToday(task(due = null), now, zone))
    }

    @Test
    fun `orden por defecto - pendientes primero, luego por fecha y luego por prioridad`() {
        val hecha = task(id = "hecha", due = now - hour, done = true)
        val sinFecha = task(id = "sinFecha")
        val tarde = task(id = "tarde", due = now + 5 * hour)
        val prontoBaja = task(id = "prontoBaja", due = now + hour, priority = Priority.LOW)
        val prontoAlta = task(id = "prontoAlta", due = now + hour, priority = Priority.HIGH)

        val ordenadas = listOf(hecha, sinFecha, tarde, prontoBaja, prontoAlta)
            .sortedWith(TaskFilters.defaultOrder)
            .map { it.id }

        assertEquals(listOf("prontoAlta", "prontoBaja", "tarde", "sinFecha", "hecha"), ordenadas)
    }
}
