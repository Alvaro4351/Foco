package com.pamn.foco.domain.model

import java.util.UUID

/**
 * Modelo de dominio de una tarea.
 *
 * Es la clase que usan los ViewModels y las pantallas. No sabe nada de Room
 * ni de Firestore: esas capas tienen sus propias clases (TaskEntity y TaskDto)
 * y se convierten a esta con los mappers de data/mapper.
 */
data class Task(
    val id: String,
    val userId: String,
    val title: String,
    val description: String? = null,
    /** Fecha y hora límite en milisegundos desde epoch, o null si no tiene. */
    val dueDate: Long? = null,
    val priority: Priority = Priority.MEDIUM,
    val category: String? = null,
    val status: TaskStatus = TaskStatus.PENDING,
    val createdAt: Long,
    /** Momento del último cambio. Se usa para resolver conflictos al sincronizar. */
    val updatedAt: Long,
) {
    val isDone: Boolean get() = status == TaskStatus.DONE

    companion object {
        const val TITLE_MAX_LENGTH = 80

        /**
         * Factory para crear una tarea nueva. El id se genera en el móvil (UUID),
         * así la tarea tiene el mismo id en Room y en Firestore desde el principio,
         * aunque se cree sin conexión.
         */
        fun new(
            userId: String,
            title: String,
            description: String? = null,
            dueDate: Long? = null,
            priority: Priority = Priority.MEDIUM,
            category: String? = null,
            now: Long = System.currentTimeMillis(),
        ): Task = Task(
            id = UUID.randomUUID().toString(),
            userId = userId,
            title = title.trim(),
            description = description?.trim()?.ifBlank { null },
            dueDate = dueDate,
            priority = priority,
            category = category?.trim()?.ifBlank { null },
            status = TaskStatus.PENDING,
            createdAt = now,
            updatedAt = now,
        )
    }
}

enum class Priority { LOW, MEDIUM, HIGH }

enum class TaskStatus { PENDING, DONE }
