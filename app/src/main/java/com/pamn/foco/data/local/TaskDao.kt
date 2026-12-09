package com.pamn.foco.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/**
 * Operaciones sobre la tabla de tareas.
 *
 * Las funciones que devuelven Flow se actualizan solas cuando cambia la tabla
 * (Room las vuelve a ejecutar). Las funciones suspend se ejecutan fuera del
 * hilo principal, así que nunca bloquean la interfaz.
 */
@Dao
interface TaskDao {

    /**
     * Tareas visibles del usuario: primero las pendientes, después las hechas;
     * dentro de cada grupo, por fecha límite (las que no tienen fecha al final)
     * y, a igualdad, la editada más recientemente primero.
     */
    @Query(
        """
        SELECT * FROM tasks
        WHERE userId = :userId AND isDeleted = 0
        ORDER BY
            CASE status WHEN 'PENDING' THEN 0 ELSE 1 END,
            CASE WHEN dueDate IS NULL THEN 1 ELSE 0 END,
            dueDate ASC,
            updatedAt DESC
        """
    )
    fun observeTasks(userId: String): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE id = :id AND isDeleted = 0")
    fun observeTask(id: String): Flow<TaskEntity?>

    @Query("SELECT * FROM tasks WHERE id = :id")
    suspend fun getById(id: String): TaskEntity?

    @Upsert
    suspend fun upsert(task: TaskEntity)

    @Upsert
    suspend fun upsertAll(tasks: List<TaskEntity>)

    @Query("SELECT * FROM tasks WHERE userId = :userId AND pendingSync = 1")
    suspend fun getPendingSync(userId: String): List<TaskEntity>

    @Query("SELECT COUNT(*) FROM tasks WHERE userId = :userId AND pendingSync = 1")
    suspend fun countPendingSync(userId: String): Int

    /**
     * Marca una tarea como sincronizada, pero solo si no ha cambiado desde
     * que se subió (mismo updatedAt). Si el usuario la editó mientras se
     * subía, sigue pendiente y se subirá en la próxima sincronización.
     */
    @Query("UPDATE tasks SET pendingSync = 0 WHERE id = :id AND updatedAt = :updatedAt")
    suspend fun markSynced(id: String, updatedAt: Long)

    /** Elimina de verdad las tareas borradas cuyo borrado ya está en el servidor. */
    @Query("DELETE FROM tasks WHERE isDeleted = 1 AND pendingSync = 0")
    suspend fun purgeSyncedDeletions()

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM tasks")
    suspend fun deleteAll()
}
