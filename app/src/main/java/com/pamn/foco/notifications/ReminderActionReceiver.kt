package com.pamn.foco.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.pamn.foco.di.appContainer
import kotlinx.coroutines.launch

/** Botones de la notificación: "Hecha" y "Posponer 10 min". */
class ReminderActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getStringExtra(EXTRA_TASK_ID) ?: return
        val container = context.appContainer

        when (intent.action) {
            ACTION_DONE -> {
                // goAsync deja al receiver vivo mientras se escribe en Room
                val pending = goAsync()
                container.applicationScope.launch {
                    try {
                        container.taskRepository.setDone(taskId, done = true)
                    } finally {
                        container.reminderNotifier.cancel(taskId)
                        pending.finish()
                    }
                }
            }
            ACTION_SNOOZE -> {
                val dueDate = intent.getLongExtra(EXTRA_DUE_DATE, -1L)
                container.reminderScheduler.snooze(taskId, dueDate)
                container.reminderNotifier.cancel(taskId)
            }
        }
    }

    companion object {
        const val ACTION_DONE = "com.pamn.foco.action.REMINDER_DONE"
        const val ACTION_SNOOZE = "com.pamn.foco.action.REMINDER_SNOOZE"
        const val EXTRA_TASK_ID = "taskId"
        const val EXTRA_DUE_DATE = "dueDate"
    }
}
