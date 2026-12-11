package com.pamn.foco.notifications

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import com.pamn.foco.MainActivity
import com.pamn.foco.R
import com.pamn.foco.domain.model.Priority
import com.pamn.foco.domain.model.Task
import com.pamn.foco.ui.navigation.Routes

/**
 * Crea el canal y construye las notificaciones de recordatorio.
 * Tocar la notificación abre el detalle de la tarea; además trae dos
 * acciones: marcarla como hecha y posponer 10 minutos.
 */
class ReminderNotifier(context: Context) {

    private val appContext = context.applicationContext
    private val manager = NotificationManagerCompat.from(appContext)

    /** Desde Android 8 cada notificación va en un canal que el usuario puede configurar. */
    fun createChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Recordatorios",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "Aviso cuando llega la hora límite de una tarea"
        }
        appContext.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    fun canNotify(): Boolean {
        if (!manager.areNotificationsEnabled()) return false
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(appContext, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
    }

    @SuppressLint("MissingPermission") // comprobado en canNotify()
    fun show(task: Task, now: Long = System.currentTimeMillis()) {
        if (!canNotify()) return
        val notificationId = notificationId(task.id)

        val text = buildString {
            append(ReminderPlanner.timeLeftText(task.dueDate ?: now, now))
            if (task.priority == Priority.HIGH) append(" · prioridad alta")
        }

        val notification = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_foco)
            .setColor(PINK)
            .setContentTitle(task.title)
            .setContentText(text)
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(
                    task.description?.let { "$text\n$it" } ?: text,
                ),
            )
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(openTaskIntent(task.id, notificationId))
            .addAction(0, "Hecha", actionIntent(ReminderActionReceiver.ACTION_DONE, task, notificationId))
            .addAction(0, "Posponer 10 min", actionIntent(ReminderActionReceiver.ACTION_SNOOZE, task, notificationId))
            .build()

        try {
            manager.notify(notificationId, notification)
        } catch (e: SecurityException) {
            // El permiso se puede quitar justo entre la comprobación y el aviso
        }
    }

    fun cancel(taskId: String) = manager.cancel(notificationId(taskId))

    // Abre la app directamente en el detalle (deep link registrado en FocoNavHost)
    private fun openTaskIntent(taskId: String, requestCode: Int): PendingIntent {
        val intent = Intent(Intent.ACTION_VIEW, Routes.taskDeepLink(taskId).toUri(), appContext, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        return PendingIntent.getActivity(appContext, requestCode, intent, PENDING_FLAGS)
    }

    private fun actionIntent(action: String, task: Task, notificationId: Int): PendingIntent {
        val intent = Intent(appContext, ReminderActionReceiver::class.java)
            .setAction(action)
            .putExtra(ReminderActionReceiver.EXTRA_TASK_ID, task.id)
            .putExtra(ReminderActionReceiver.EXTRA_DUE_DATE, task.dueDate ?: -1L)
        // requestCode distinto por acción para que un PendingIntent no pise al otro
        val requestCode = notificationId * 31 + action.hashCode()
        return PendingIntent.getBroadcast(appContext, requestCode, intent, PENDING_FLAGS)
    }

    private fun notificationId(taskId: String) = taskId.hashCode()

    private companion object {
        const val CHANNEL_ID = "recordatorios"
        const val PINK = 0xFFFF7AB6.toInt()
        const val PENDING_FLAGS = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    }
}
