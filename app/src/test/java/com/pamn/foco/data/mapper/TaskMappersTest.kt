package com.pamn.foco.data.mapper

import com.pamn.foco.data.remote.TaskDto
import com.pamn.foco.domain.model.Priority
import com.pamn.foco.domain.model.Task
import com.pamn.foco.domain.model.TaskStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TaskMappersTest {

    private val task = Task(
        id = "t1",
        userId = "u1",
        title = "Entregar PAMN",
        description = "Memoria y APK",
        dueDate = 1_765_000_000_000L,
        priority = Priority.HIGH,
        category = "Clase",
        status = TaskStatus.PENDING,
        createdAt = 1L,
        updatedAt = 2L,
    )

    @Test
    fun `dominio a entidad y vuelta conserva todos los campos`() {
        assertEquals(task, task.toEntity(pendingSync = true).toDomain())
    }

    @Test
    fun `entidad a dto y vuelta conserva los campos y marca como sincronizada`() {
        val entity = task.toEntity(pendingSync = true, isDeleted = true)
        val back = entity.toDto().toEntity()

        assertEquals(entity.copy(pendingSync = false), back)
        assertTrue(back.isDeleted)
        assertFalse(back.pendingSync)
    }

    @Test
    fun `valores desconocidos del servidor usan los valores por defecto`() {
        val dto = TaskDto(id = "t1", userId = "u1", title = "X", priority = "URGENTE", status = "???")
        val entity = dto.toEntity()

        assertEquals(Priority.MEDIUM, entity.priority)
        assertEquals(TaskStatus.PENDING, entity.status)
    }

    @Test
    fun `Task new limpia espacios y deja vacios como null`() {
        val created = Task.new(userId = "u1", title = "  Comprar pan  ", description = "   ", now = 5L)

        assertEquals("Comprar pan", created.title)
        assertEquals(null, created.description)
        assertEquals(5L, created.createdAt)
        assertEquals(5L, created.updatedAt)
    }
}
