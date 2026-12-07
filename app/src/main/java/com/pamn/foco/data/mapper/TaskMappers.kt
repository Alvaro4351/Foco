package com.pamn.foco.data.mapper

import com.pamn.foco.data.local.TaskEntity
import com.pamn.foco.data.remote.TaskDto
import com.pamn.foco.domain.model.Priority
import com.pamn.foco.domain.model.Task
import com.pamn.foco.domain.model.TaskStatus

/*
 * Patrón Adapter: convierten entre las tres representaciones de una tarea.
 *   Task        -> modelo de dominio (lo que usa la interfaz)
 *   TaskEntity  -> fila de Room
 *   TaskDto     -> documento de Firestore
 * Gracias a esto, un cambio en Room o en Firestore no obliga a tocar las pantallas.
 */

fun TaskEntity.toDomain(): Task = Task(
    id = id,
    userId = userId,
    title = title,
    description = description,
    dueDate = dueDate,
    priority = priority,
    category = category,
    status = status,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

fun Task.toEntity(
    pendingSync: Boolean,
    isDeleted: Boolean = false,
): TaskEntity = TaskEntity(
    id = id,
    userId = userId,
    title = title,
    description = description,
    dueDate = dueDate,
    priority = priority,
    category = category,
    status = status,
    createdAt = createdAt,
    updatedAt = updatedAt,
    isDeleted = isDeleted,
    pendingSync = pendingSync,
)

fun TaskEntity.toDto(): TaskDto = TaskDto(
    id = id,
    userId = userId,
    title = title,
    description = description,
    dueDate = dueDate,
    priority = priority.name,
    category = category,
    status = status.name,
    createdAt = createdAt,
    updatedAt = updatedAt,
    deleted = isDeleted,
)

/** Lo que llega del servidor ya está sincronizado, así que pendingSync = false. */
fun TaskDto.toEntity(): TaskEntity = TaskEntity(
    id = id,
    userId = userId,
    title = title,
    description = description,
    dueDate = dueDate,
    priority = Priority.entries.firstOrNull { it.name == priority } ?: Priority.MEDIUM,
    category = category,
    status = TaskStatus.entries.firstOrNull { it.name == status } ?: TaskStatus.PENDING,
    createdAt = createdAt,
    updatedAt = updatedAt,
    isDeleted = deleted,
    pendingSync = false,
)
