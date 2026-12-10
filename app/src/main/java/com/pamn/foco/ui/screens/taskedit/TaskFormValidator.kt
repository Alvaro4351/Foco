package com.pamn.foco.ui.screens.taskedit

import com.pamn.foco.domain.model.Task

object TaskFormValidator {

    fun titleError(title: String): String? = when {
        title.isBlank() -> "Ponle un título a la tarea"
        title.trim().length > Task.TITLE_MAX_LENGTH -> "Máximo ${Task.TITLE_MAX_LENGTH} caracteres"
        else -> null
    }

    // Solo se comprueba al crear: si editas una tarea antigua no te obligamos a cambiarle la fecha
    fun dueDateError(dueDate: Long?, now: Long, isNew: Boolean): String? =
        if (isNew && dueDate != null && dueDate < now) "Esa fecha ya ha pasado" else null
}
