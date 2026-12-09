package com.pamn.foco.data.sync

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

/** Pide una sincronización en segundo plano. Es una interfaz para poder sustituirla en los tests. */
interface SyncScheduler {
    fun requestSync()
}

/**
 * Programa la sincronización con WorkManager.
 *
 * La restricción de red hace que, si no hay conexión, el trabajo espere y se
 * ejecute solo en cuanto vuelva internet, aunque la app esté cerrada.
 * APPEND_OR_REPLACE encola las peticiones seguidas en lugar de lanzar varias a la vez.
 */
class WorkManagerSyncScheduler(context: Context) : SyncScheduler {

    private val workManager = WorkManager.getInstance(context.applicationContext)

    override fun requestSync() {
        val request = OneTimeWorkRequestBuilder<SyncWorker>()
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
            )
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .build()

        workManager.enqueueUniqueWork(
            WORK_NAME,
            ExistingWorkPolicy.APPEND_OR_REPLACE,
            request,
        )
    }

    private companion object {
        const val WORK_NAME = "foco_sync"
    }
}
