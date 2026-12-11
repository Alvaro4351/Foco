package com.pamn.foco.notifications

import com.pamn.foco.domain.model.Task
import com.pamn.foco.domain.model.TaskStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReminderPlannerTest {

    private val now = 100_000_000L
    private val minute = 60_000L
    private val hour = 60 * minute

    private fun task(id: String, dueDate: Long?, done: Boolean = false) = Task(
        id = id,
        userId = "u1",
        title = "Tarea $id",
        dueDate = dueDate,
        status = if (done) TaskStatus.DONE else TaskStatus.PENDING,
        createdAt = 0L,
        updatedAt = 0L,
    )

    @Test
    fun `el aviso se programa con la antelacion elegida`() {
        val due = now + 3 * hour

        val plan = ReminderPlanner.plan(listOf(task("a", due)), now, enabled = true, offsetMillis = hour)

        assertEquals(mapOf("a" to Reminder(notifyAt = due - hour, dueDate = due)), plan.reminders)
    }

    @Test
    fun `si el momento del aviso ya ha pasado no se programa`() {
        // Vence en 30 min y el aviso es de 1 hora antes
        val plan = ReminderPlanner.plan(listOf(task("a", now + 30 * minute)), now, enabled = true, offsetMillis = hour)

        assertTrue(plan.reminders.isEmpty())
    }

    @Test
    fun `no se programan las hechas, las vencidas ni las que no tienen fecha`() {
        val tasks = listOf(
            task("futura", now + 2 * hour),
            task("pasada", now - hour),
            task("sinFecha", null),
            task("hecha", now + 2 * hour, done = true),
        )

        val plan = ReminderPlanner.plan(tasks, now, enabled = true, offsetMillis = 15 * minute)

        assertEquals(setOf("futura"), plan.reminders.keys)
    }

    @Test
    fun `con el ajuste apagado no hay recordatorios pero se siguen contando las pendientes`() {
        val tasks = listOf(task("a", now + 2 * hour), task("b", null), task("c", null, done = true))

        val plan = ReminderPlanner.plan(tasks, now, enabled = false, offsetMillis = hour)

        assertTrue(plan.reminders.isEmpty())
        assertEquals(setOf("a", "b"), plan.pendingIds)
    }

    @Test
    fun `sin tareas, por ejemplo al cerrar sesion, el plan queda vacio`() {
        val plan = ReminderPlanner.plan(emptyList(), now, enabled = true, offsetMillis = hour)

        assertTrue(plan.reminders.isEmpty())
        assertTrue(plan.pendingIds.isEmpty())
    }

    @Test
    fun `el texto dice lo que falta de verdad`() {
        assertEquals("Vence en 15 min", ReminderPlanner.timeLeftText(now + 15 * minute, now))
        assertEquals("Vence en 1 hora", ReminderPlanner.timeLeftText(now + hour, now))
        assertEquals("Vence en 3 horas", ReminderPlanner.timeLeftText(now + 3 * hour, now))
        assertEquals("Vence en 1 día", ReminderPlanner.timeLeftText(now + 24 * hour, now))
        assertEquals("Vence ahora", ReminderPlanner.timeLeftText(now, now))
        assertEquals("Ya ha vencido", ReminderPlanner.timeLeftText(now - 10 * minute, now))
    }
}
