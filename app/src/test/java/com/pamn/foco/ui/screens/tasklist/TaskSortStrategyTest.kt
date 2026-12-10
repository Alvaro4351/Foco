package com.pamn.foco.ui.screens.tasklist

import com.pamn.foco.domain.model.Priority
import com.pamn.foco.domain.model.Task
import com.pamn.foco.domain.model.TaskStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TaskSortStrategyTest {

    private fun task(id: String, priority: Priority, due: Long?, created: Long, done: Boolean = false) = Task(
        id = id,
        userId = "u",
        title = id,
        dueDate = due,
        priority = priority,
        status = if (done) TaskStatus.DONE else TaskStatus.PENDING,
        createdAt = created,
        updatedAt = created,
    )

    private val a = task("a", Priority.LOW, due = 100, created = 3)
    private val b = task("b", Priority.HIGH, due = 300, created = 1)
    private val c = task("c", Priority.MEDIUM, due = 200, created = 2)
    private val hecha = task("hecha", Priority.HIGH, due = 50, created = 4, done = true)
    private val all = listOf(hecha, a, b, c)

    @Test
    fun `por fecha`() {
        assertEquals(listOf("a", "c", "b", "hecha"), SortByDueDate.sort(all).map { it.id })
    }

    @Test
    fun `por prioridad`() {
        assertEquals(listOf("b", "c", "a", "hecha"), SortByPriority.sort(all).map { it.id })
    }

    @Test
    fun `por mas recientes`() {
        assertEquals(listOf("a", "c", "b", "hecha"), SortByNewest.sort(all).map { it.id })
    }

    @Test
    fun `filtro por estado y prioridad`() {
        val soloPendientesAltas = TaskFilter(status = StatusFilter.PENDING, priorities = setOf(Priority.HIGH))
        assertTrue(soloPendientesAltas.matches(b))
        assertFalse(soloPendientesAltas.matches(hecha))
        assertFalse(soloPendientesAltas.matches(a))
        assertEquals(2, soloPendientesAltas.activeCount)
    }

    @Test
    fun `sin filtros pasa todo`() {
        assertTrue(all.all { TaskFilter().matches(it) })
        assertEquals(0, TaskFilter().activeCount)
    }
}
