package com.pamn.foco.ui.screens.taskedit

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class TaskFormValidatorTest {

    private val now = 1_000_000L

    @Test
    fun `el titulo es obligatorio`() {
        assertEquals("Ponle un título a la tarea", TaskFormValidator.titleError("   "))
        assertNull(TaskFormValidator.titleError("Comprar pan"))
    }

    @Test
    fun `el titulo no puede pasar de 80 caracteres`() {
        assertNotNull(TaskFormValidator.titleError("a".repeat(81)))
        assertNull(TaskFormValidator.titleError("a".repeat(80)))
    }

    @Test
    fun `al crear no se acepta una fecha pasada`() {
        assertNotNull(TaskFormValidator.dueDateError(now - 1, now, isNew = true))
        assertNull(TaskFormValidator.dueDateError(now + 1, now, isNew = true))
        assertNull(TaskFormValidator.dueDateError(null, now, isNew = true))
    }

    @Test
    fun `al editar se respeta una fecha pasada`() {
        assertNull(TaskFormValidator.dueDateError(now - 1, now, isNew = false))
    }
}
