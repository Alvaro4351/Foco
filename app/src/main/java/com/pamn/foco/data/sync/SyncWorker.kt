package com.pamn.foco.data.sync

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ListenableWorker
import androidx.work.WorkerParameters
import com.pamn.foco.FocoApplication
import com.pamn.foco.domain.model.AppError
import timber.log.Timber

/**
 * Trabajo de WorkManager que sincroniza las tareas con Firestore.
 * Si falla por un problema temporal (red), WorkManager lo reintenta con espera
 * exponencial; si falla porque no hay sesión, no tiene sentido reintentar.
 */
class SyncWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): ListenableWorker.Result {
        val repository = (applicationContext as FocoApplication).container.taskRepository

        return repository.sync().fold(
            onSuccess = {
                Timber.d("Sincronización completada")
                ListenableWorker.Result.success()
            },
            onFailure = { error ->
                Timber.w(error, "Sincronización fallida (intento ${runAttemptCount + 1})")
                when {
                    error is AppError.NotAuthenticated -> ListenableWorker.Result.failure()
                    runAttemptCount < MAX_ATTEMPTS -> ListenableWorker.Result.retry()
                    else -> ListenableWorker.Result.failure()
                }
            },
        )
    }

    private companion object {
        const val MAX_ATTEMPTS = 5
    }
}
