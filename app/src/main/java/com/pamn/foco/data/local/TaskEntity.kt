package com.pamn.foco.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.pamn.foco.domain.model.Priority
import com.pamn.foco.domain.model.TaskStatus

/**
 * Tabla "tasks" de Room. Tiene los mismos campos que Task más dos de control
 * para la sincronización:
 *  - isDeleted: borrado lógico. La fila se mantiene hasta que el borrado
 *    se ha subido a Firestore; si la borrásemos directamente, el servidor
 *    no se enteraría.
 *  - pendingSync: hay un cambio local que todavía no está en Firestore.
 */
@Entity(
    tableName = "tasks",
    indices = [Index("userId"), Index("pendingSync")],
)
data class TaskEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val title: String,
    val description: String?,
    val dueDate: Long?,
    val priority: Priority,
    val category: String?,
    val status: TaskStatus,
    val createdAt: Long,
    val updatedAt: Long,
    val isDeleted: Boolean = false,
    val pendingSync: Boolean = true,
)
