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
 * Muestra los avisos programados: el recordatorio antes de la fecha límite, el
 * "Retoma: …" del modo foco y el fin de un bloque con la pantalla de foco cerrada.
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
        val container = applicationContext.appContainer
        val task = container.taskRepository.observeTask(taskId).first()

        when (inputData.getString(KEY_KIND) ?: KIND_DUE) {
            // "Retoma: …" que se pide al pausar el modo foco para seguir luego
            KIND_RESUME -> {
                if (task != null && !task.isDone) container.reminderNotifier.showResume(task)
            }
            // Fin de un bloque o descanso del modo foco con la pantalla de foco cerrada
            KIND_PHASE_END -> {
                val session = container.focusStore.active.value
                val expectedEnd = inputData.getLong(KEY_AT, -1L)
                val stillValid = session != null && session.taskId == taskId &&
                    session.phaseEndsAt() == expectedEnd && !container.focusStore.screenVisible
                if (task != null && stillValid) container.reminderNotifier.showPhaseEnd(task, session!!.phase)
            }
            // Recordatorio normal antes de la fecha límite
            else -> {
                if (!container.settingsRepository.notificationsEnabled.value) return Result.success()
                val dueDate = inputData.getLong(KEY_DUE_DATE, -1L)
                val inFocus = container.focusStore.active.value?.taskId == taskId // ya estás con ella
                if (task == null || task.isDone || task.dueDate != dueDate || inFocus) {
                    Timber.d("Recordatorio de $taskId descartado: la tarea ya no coincide o está en foco")
                    return Result.success()
                }
                container.reminderNotifier.show(task)
            }
        }
        return Result.success()
    }

    companion object {
        private const val KEY_TASK_ID = "taskId"
        private const val KEY_DUE_DATE = "dueDate"
        private const val KEY_KIND = "kind"
        private const val KEY_AT = "at"
        private const val KIND_DUE = "due"
        private const val KIND_RESUME = "resume"
        private const val KIND_PHASE_END = "phaseEnd"

        fun inputData(taskId: String, dueDate: Long): Data =
            workDataOf(KEY_TASK_ID to taskId, KEY_DUE_DATE to dueDate, KEY_KIND to KIND_DUE)

        fun resumeData(taskId: String): Data = workDataOf(KEY_TASK_ID to taskId, KEY_KIND to KIND_RESUME)

        fun phaseEndData(taskId: String, at: Long): Data =
            workDataOf(KEY_TASK_ID to taskId, KEY_KIND to KIND_PHASE_END, KEY_AT to at)
    }
}
