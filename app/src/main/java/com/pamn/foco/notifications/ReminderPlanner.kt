package com.pamn.foco.notifications

import com.pamn.foco.domain.model.Task
import kotlin.math.roundToLong

/** Un aviso programado: a qué hora salta y la hora límite que tenía la tarea en ese momento. */
data class Reminder(val notifyAt: Long, val dueDate: Long)

/**
 * Qué recordatorios tiene que haber programados en cada momento.
 *  - reminders: id de tarea -> su aviso
 *  - pendingIds: tareas sin hacer; si una deja de estar aquí (hecha o borrada)
 *    se quita también su notificación si ya estaba en pantalla
 */
data class ReminderPlan(
    val reminders: Map<String, Reminder>,
    val pendingIds: Set<String>,
)

// Lógica pura, sin Android, para poder probarla con tests normales.
object ReminderPlanner {

    /**
     * Si el momento del aviso ya ha pasado (por ejemplo, creas una tarea que vence
     * en 30 min y el aviso es de 1 hora antes) no se programa: la acabas de apuntar.
     */
    fun plan(tasks: List<Task>, now: Long, enabled: Boolean, offsetMillis: Long): ReminderPlan {
        val pending = tasks.filter { !it.isDone }
        val reminders = if (!enabled) {
            emptyMap()
        } else {
            pending.mapNotNull { task ->
                val due = task.dueDate ?: return@mapNotNull null
                val notifyAt = due - offsetMillis
                if (notifyAt > now) task.id to Reminder(notifyAt, due) else null
            }.toMap()
        }
        return ReminderPlan(reminders, pending.map { it.id }.toSet())
    }

    /** Texto de la notificación según lo que falta de verdad (el aviso puede llegar algo tarde). */
    fun timeLeftText(dueDate: Long, now: Long): String {
        val minutes = (dueDate - now) / 60_000
        return when {
            dueDate < now - 60_000 -> "Ya ha vencido"
            minutes < 1 -> "Vence ahora"
            minutes < 60 -> "Vence en $minutes min"
            minutes < 24 * 60 -> {
                val hours = (minutes / 60.0).roundToLong()
                if (hours == 1L) "Vence en 1 hora" else "Vence en $hours horas"
            }
            else -> {
                val days = (minutes / (24 * 60.0)).roundToLong()
                if (days == 1L) "Vence en 1 día" else "Vence en $days días"
            }
        }
    }
}
