package com.pamn.foco.notifications

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.pamn.foco.data.settings.SettingsRepository
import com.pamn.foco.domain.repository.TaskRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

/**
 * Mantiene un trabajo de WorkManager por cada tarea con fecha límite futura,
 * programado con la antelación elegida en Ajustes (15 min, 1 hora o 1 día antes).
 *
 * Observa las tareas de Room y el ajuste de notificaciones, así que da igual
 * de dónde venga el cambio (crear, editar, completar, borrar, una
 * sincronización desde otro móvil, cambiar la antelación o cerrar sesión): siempre se recoloca solo.
 * Las pantallas no tienen que acordarse de programar nada (patrón Observer).
 */
class ReminderScheduler(
    context: Context,
    private val taskRepository: TaskRepository,
    private val settings: SettingsRepository,
    private val notifier: ReminderNotifier,
    private val clock: () -> Long = System::currentTimeMillis,
) {

    private val workManager = WorkManager.getInstance(context.applicationContext)

    // Lo programado en esta ejecución de la app. Al arrancar está vacío y se rellena
    // con KEEP, así que los trabajos que ya existían no se duplican ni se pisan.
    private var scheduled = emptyMap<String, Reminder>()
    private var pendingIds = emptySet<String>()

    fun start(scope: CoroutineScope) {
        scope.launch {
            combine(
                taskRepository.observeTasks(),
                settings.notificationsEnabled,
                settings.reminderOffset,
            ) { tasks, enabled, offset ->
                ReminderPlanner.plan(tasks, clock(), enabled, offset.millis)
            }
                .distinctUntilChanged()
                .collect { reconcile(it) }
        }
    }

    /** "Posponer": vuelve a avisar dentro de un rato con la misma tarea. */
    fun snooze(taskId: String, dueDate: Long, minutes: Long = SNOOZE_MINUTES) {
        val request = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(minutes, TimeUnit.MINUTES)
            .setInputData(ReminderWorker.inputData(taskId, dueDate))
            .addTag(TAG_ALL)
            .addTag(snoozeTag(taskId))
            .build()
        workManager.enqueueUniqueWork("snooze_$taskId", ExistingWorkPolicy.REPLACE, request)
    }

    /** Modo foco: "Retoma: …" a la hora que elija el usuario al pausar para seguir luego. */
    fun scheduleResume(taskId: String, at: Long) {
        val request = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay((at - clock()).coerceAtLeast(0), TimeUnit.MILLISECONDS)
            .setInputData(ReminderWorker.resumeData(taskId))
            .addTag(TAG_ALL)
            .addTag(resumeTag(taskId))
            .build()
        workManager.enqueueUniqueWork("resume_$taskId", ExistingWorkPolicy.REPLACE, request)
    }

    /** Modo foco: aviso de fin de bloque por si la pantalla de foco no está a la vista. */
    fun schedulePhaseEnd(taskId: String, at: Long) {
        val request = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay((at - clock()).coerceAtLeast(0), TimeUnit.MILLISECONDS)
            .setInputData(ReminderWorker.phaseEndData(taskId, at))
            .addTag(TAG_ALL)
            .build()
        workManager.enqueueUniqueWork(PHASE_END_WORK, ExistingWorkPolicy.REPLACE, request)
    }

    fun cancelPhaseEnd() = workManager.cancelUniqueWork(PHASE_END_WORK)

    private fun reconcile(plan: ReminderPlan) {
        // Tareas que ya no tienen que avisar (hechas, borradas, sin fecha o ajuste apagado)
        (scheduled.keys - plan.reminders.keys).forEach { id ->
            workManager.cancelAllWorkByTag(taskTag(id))
        }

        // Nuevas, con la fecha cambiada o con otra antelación elegida en Ajustes
        plan.reminders.forEach { (id, reminder) ->
            val previous = scheduled[id]
            if (previous == reminder) return@forEach
            if (previous != null) workManager.cancelAllWorkByTag(taskTag(id))
            enqueue(id, reminder)
        }

        // Si se completa o se borra una tarea, fuera su aviso, su "posponer" y su "retoma"
        (pendingIds - plan.pendingIds).forEach { id ->
            workManager.cancelAllWorkByTag(snoozeTag(id))
            workManager.cancelAllWorkByTag(resumeTag(id))
            notifier.cancel(id)
        }

        scheduled = plan.reminders
        pendingIds = plan.pendingIds
    }

    private fun enqueue(taskId: String, reminder: Reminder) {
        val delay = (reminder.notifyAt - clock()).coerceAtLeast(0)
        val request = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .setInputData(ReminderWorker.inputData(taskId, reminder.dueDate))
            .addTag(TAG_ALL)
            .addTag(taskTag(taskId))
            .build()

        // La hora del aviso va en el nombre: si no ha cambiado, KEEP deja el que ya había
        workManager.enqueueUniqueWork("reminder_${taskId}_${reminder.notifyAt}", ExistingWorkPolicy.KEEP, request)
    }

    private fun taskTag(taskId: String) = "reminder_$taskId"
    private fun snoozeTag(taskId: String) = "snooze_$taskId"
    private fun resumeTag(taskId: String) = "resume_$taskId"

    companion object {
        const val TAG_ALL = "foco_reminder"
        const val SNOOZE_MINUTES = 10L
        private const val PHASE_END_WORK = "focus_phase_end"
    }
}
