package com.pamn.foco.data.repository

import com.pamn.foco.data.local.TaskDao
import com.pamn.foco.data.mapper.toDomain
import com.pamn.foco.data.mapper.toDto
import com.pamn.foco.data.mapper.toEntity
import com.pamn.foco.data.remote.FirestoreTaskDataSource
import com.pamn.foco.data.sync.SyncResolver
import com.pamn.foco.data.sync.SyncResolver.Decision
import com.pamn.foco.data.sync.SyncScheduler
import com.pamn.foco.data.toAppError
import com.pamn.foco.domain.model.AppError
import com.pamn.foco.domain.model.Task
import com.pamn.foco.domain.model.TaskStatus
import com.pamn.foco.domain.repository.AuthRepository
import com.pamn.foco.domain.repository.TaskRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import timber.log.Timber

/**
 * Repositorio de tareas "offline-first".
 *
 *  - Room es la fuente de verdad: la interfaz siempre lee de Room, así que
 *    la app funciona igual con o sin conexión.
 *  - Cada cambio se guarda en Room con pendingSync = true y se pide una
 *    sincronización a WorkManager, que la ejecutará cuando haya red.
 *  - sync() baja los cambios del servidor, resuelve conflictos con
 *    SyncResolver y sube los cambios pendientes.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class TaskRepositoryImpl(
    private val dao: TaskDao,
    private val remote: FirestoreTaskDataSource,
    private val authRepository: AuthRepository,
    private val syncScheduler: SyncScheduler,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val clock: () -> Long = System::currentTimeMillis,
) : TaskRepository {

    /** Evita que dos sincronizaciones se ejecuten a la vez. */
    private val syncMutex = Mutex()

    // ---------- Lectura ----------

    /**
     * Cuando cambia el usuario (login/logout), flatMapLatest cancela la
     * consulta anterior y empieza a observar las tareas del nuevo usuario.
     */
    override fun observeTasks(): Flow<List<Task>> =
        authRepository.authState.flatMapLatest { user ->
            if (user == null) {
                flowOf(emptyList())
            } else {
                dao.observeTasks(user.uid).map { entities -> entities.map { it.toDomain() } }
            }
        }

    override fun observeTask(id: String): Flow<Task?> =
        dao.observeTask(id).map { it?.toDomain() }

    // ---------- Escritura (siempre local primero) ----------

    override suspend fun upsert(task: Task) {
        require(task.title.isNotBlank()) { "El título no puede estar vacío" }
        withContext(ioDispatcher) {
            dao.upsert(task.copy(updatedAt = clock()).toEntity(pendingSync = true))
        }
        syncScheduler.requestSync()
    }

    override suspend fun setDone(id: String, done: Boolean) {
        withContext(ioDispatcher) {
            val entity = dao.getById(id) ?: return@withContext
            dao.upsert(
                entity.copy(
                    status = if (done) TaskStatus.DONE else TaskStatus.PENDING,
                    updatedAt = clock(),
                    pendingSync = true,
                )
            )
        }
        syncScheduler.requestSync()
    }

    override suspend fun delete(id: String): Task? {
        val deleted = withContext(ioDispatcher) {
            val entity = dao.getById(id) ?: return@withContext null
            dao.upsert(entity.copy(isDeleted = true, updatedAt = clock(), pendingSync = true))
            entity.toDomain()
        }
        if (deleted != null) syncScheduler.requestSync()
        return deleted
    }

    override suspend fun restore(task: Task) {
        withContext(ioDispatcher) {
            dao.upsert(
                task.copy(updatedAt = clock()).toEntity(pendingSync = true, isDeleted = false)
            )
        }
        syncScheduler.requestSync()
    }

    // ---------- Sincronización ----------

    override suspend fun sync(): Result<Unit> = withContext(ioDispatcher) {
        try {
            val uid = authRepository.currentUser?.uid ?: throw AppError.NotAuthenticated
            syncMutex.withLock {
                withTimeout(SYNC_TIMEOUT_MS) {
                    pullRemoteChanges(uid)
                    pushPendingChanges(uid)
                }
                dao.purgeSyncedDeletions()
            }
            Result.success(Unit)
        } catch (e: TimeoutCancellationException) {
            // withTimeout lanza una CancellationException, pero aquí es un error de red.
            Result.failure(AppError.Network)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Timber.w(e, "Error al sincronizar")
            Result.failure(e.toAppError())
        }
    }

    /** Descarga las tareas del servidor y las mezcla con las locales. */
    private suspend fun pullRemoteChanges(uid: String) {
        remote.fetchAll(uid).forEach { remoteTask ->
            val local = dao.getById(remoteTask.id)
            when (SyncResolver.resolve(local, remoteTask)) {
                Decision.InsertRemote,
                Decision.OverwriteWithRemote -> dao.upsert(remoteTask.toEntity())
                Decision.DeleteLocal -> dao.deleteById(remoteTask.id)
                Decision.KeepLocal ->
                    if (local != null && !local.pendingSync) dao.upsert(local.copy(pendingSync = true))
                Decision.Skip -> Unit
            }
        }
    }

    /** Sube los cambios locales pendientes. */
    private suspend fun pushPendingChanges(uid: String) {
        dao.getPendingSync(uid).forEach { entity ->
            remote.upsert(entity.toDto())
            dao.markSynced(entity.id, entity.updatedAt)
        }
    }

    // ---------- Sesión ----------

    override suspend fun hasPendingChanges(): Boolean = withContext(ioDispatcher) {
        val uid = authRepository.currentUser?.uid ?: return@withContext false
        dao.countPendingSync(uid) > 0
    }

    override suspend fun clearLocalData() = withContext(ioDispatcher) {
        dao.deleteAll()
    }

    private companion object {
        const val SYNC_TIMEOUT_MS = 20_000L
    }
}
