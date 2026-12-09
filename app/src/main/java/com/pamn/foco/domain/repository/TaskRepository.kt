package com.pamn.foco.domain.repository

import com.pamn.foco.domain.model.Task
import kotlinx.coroutines.flow.Flow

/**
 * Contrato de acceso a las tareas. Es lo único que conocen los ViewModels.
 *
 * La implementación (TaskRepositoryImpl) usa Room como fuente de verdad y
 * sincroniza con Firestore en segundo plano. Si mañana cambiamos Firestore
 * por otro backend, las pantallas no se enteran.
 */
interface TaskRepository {

    /** Tareas del usuario actual (sin las borradas), y se actualiza solo con cada cambio. */
    fun observeTasks(): Flow<List<Task>>

    /** Una tarea concreta, o null si no existe o se ha borrado. */
    fun observeTask(id: String): Flow<Task?>

    /** Crea o actualiza una tarea. */
    suspend fun upsert(task: Task)

    /** Marca una tarea como hecha o pendiente. */
    suspend fun setDone(id: String, done: Boolean)

    /**
     * Borra una tarea y devuelve cómo estaba antes, para poder deshacer
     * el borrado con [restore]. Devuelve null si no existía.
     */
    suspend fun delete(id: String): Task?

    /** Vuelve a dejar una tarea como estaba (usado por "Deshacer"). */
    suspend fun restore(task: Task)

    /** Sincroniza ahora con el servidor. */
    suspend fun sync(): Result<Unit>

    /** true si hay cambios locales que todavía no se han subido. */
    suspend fun hasPendingChanges(): Boolean

    /** Borra todos los datos locales (al cerrar sesión). */
    suspend fun clearLocalData()
}
