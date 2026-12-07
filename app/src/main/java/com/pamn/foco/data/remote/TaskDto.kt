package com.pamn.foco.data.remote

import com.pamn.foco.domain.model.Priority
import com.pamn.foco.domain.model.TaskStatus

/**
 * Documento de Firestore en users/{uid}/tasks/{id}.
 *
 * Todos los campos tienen valor por defecto porque Firestore necesita un
 * constructor sin argumentos para convertir los documentos en objetos.
 * Los enums se guardan como texto para que se lean bien en la consola de Firebase.
 *
 * El borrado se llama "deleted" (y no "isDeleted") porque Firestore trata
 * de forma especial las propiedades Boolean que empiezan por "is".
 */
data class TaskDto(
    val id: String = "",
    val userId: String = "",
    val title: String = "",
    val description: String? = null,
    val dueDate: Long? = null,
    val priority: String = Priority.MEDIUM.name,
    val category: String? = null,
    val status: String = TaskStatus.PENDING.name,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
    val deleted: Boolean = false,
)
