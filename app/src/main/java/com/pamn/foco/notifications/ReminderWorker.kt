package com.pamn.foco.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.pamn.foco.di.appContainer
import kotlinx.coroutines.flow.first
import timber.log.Timber

/**
 * Se ejecuta a la hora límite de una tarea y muestra el aviso.
 *
 * Antes de avisar vuelve a mirar la tarea en Room: puede que se haya
 * completado, borrado o cambiado de fecha desde que se programó (por ejemplo,
 * desde otro móvil con la app cerrada). En ese caso no hace nada.
 */
class ReminderWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val taskId = inputData.getString(KEY_TASK_ID) ?: return Result.failure()
        val dueDate = inputData.getLong(KEY_DUE_DATE, -1L)
        val container = applicationContext.appContainer

        if (!container.settingsRepository.notificationsEnabled.value) return Result.success()

        val task = container.taskRepository.observeTask(taskId).first()
        if (task == null || task.isDone || task.dueDate != dueDate) {
            Timber.d("Recordatorio de $taskId descartado: la tarea ya no coincide")
            return Result.success()
        }

        container.reminderNotifier.show(task)
        return Result.success()
    }

    companion object {
        private const val KEY_TASK_ID = "taskId"
        private const val KEY_DUE_DATE = "dueDate"

        fun inputData(taskId: String, dueDate: Long): Data =
            workDataOf(KEY_TASK_ID to taskId, KEY_DUE_DATE to dueDate)
    }
}
