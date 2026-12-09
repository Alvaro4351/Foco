package com.pamn.foco.data.session

import com.pamn.foco.data.sync.SyncScheduler
import com.pamn.foco.domain.model.AppError
import com.pamn.foco.domain.model.AuthUser
import com.pamn.foco.domain.repository.AuthRepository
import com.pamn.foco.domain.repository.TaskRepository

/**
 * Patrón Facade: la pantalla de login y la de ajustes solo llaman a
 * signIn / signUp / signOut, y esta clase coordina por dentro la
 * autenticación, las tareas locales y la sincronización.
 */
class SessionManager(
    private val authRepository: AuthRepository,
    private val taskRepository: TaskRepository,
    private val syncScheduler: SyncScheduler,
) {

    /** Inicia sesión y descarga las tareas del usuario. */
    suspend fun signIn(email: String, password: String): Result<AuthUser> =
        authRepository.signIn(email, password)
            .onSuccess { syncScheduler.requestSync() }

    /** Crea la cuenta (ya queda con la sesión iniciada). */
    suspend fun signUp(email: String, password: String): Result<AuthUser> =
        authRepository.signUp(email, password)
            .onSuccess { syncScheduler.requestSync() }

    suspend fun sendPasswordReset(email: String): Result<Unit> =
        authRepository.sendPasswordReset(email)

    /**
     * Cierra sesión. Antes intenta subir los cambios pendientes y, por
     * privacidad, borra las tareas guardadas en el móvil.
     *
     * Si no se han podido subir los cambios, devuelve AppError.UnsyncedChanges
     * para que la interfaz pregunte al usuario. Si confirma, se llama de nuevo
     * con force = true y se pierden esos cambios.
     */
    suspend fun signOut(force: Boolean = false): Result<Unit> {
        val synced = taskRepository.sync()
        if (synced.isFailure && !force && taskRepository.hasPendingChanges()) {
            return Result.failure(AppError.UnsyncedChanges)
        }
        taskRepository.clearLocalData()
        authRepository.signOut()
        return Result.success(Unit)
    }
}
