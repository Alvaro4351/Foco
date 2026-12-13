package com.pamn.foco.focus

/**
 * Modo foco: la lógica del temporizador, sin nada de Android (se prueba con JUnit).
 *
 * Una sesión va por fases: bloques de trabajo y, si se quieren, descansos.
 * Las fases nunca empiezan solas: al acabar una, la app pregunta si seguir.
 * Así, si sales de la app un rato, al volver no te has "saltado" tres bloques.
 *
 * El tiempo se calcula con marcas de reloj (cuándo empezó a correr la fase),
 * no contando segundos en memoria, para que no se descuadre si Android cierra la app.
 */

enum class FocusPhase { WORK, SHORT_BREAK, LONG_BREAK }

data class FocusConfig(
    /** Minutos de cada bloque; null = sin temporizador (solo cuenta el tiempo). */
    val workMinutes: Int? = 25,
    val breaksEnabled: Boolean = true,
    val shortBreakMinutes: Int = 5,
    val longBreakMinutes: Int = 15,
    val blocksBeforeLongBreak: Int = 4,
) {
    companion object {
        const val MIN_WORK = 5
        const val MAX_WORK = 120
        const val MIN_BREAK = 1
        const val MAX_BREAK = 30
        val PRESETS = listOf(15, 25, 50)
    }
}

data class FocusSession(
    val taskId: String,
    val config: FocusConfig,
    val phase: FocusPhase = FocusPhase.WORK,
    /** Desde cuándo corre la fase actual; null = parada (pausada o esperando a empezar). */
    val runningSince: Long? = null,
    /** Tiempo que ya llevaba la fase antes de la última pausa. */
    val elapsedBeforeMs: Long = 0,
    val completedBlocks: Int = 0,
    /** Tiempo de trabajo de los bloques ya terminados en esta sesión. */
    val focusedMs: Long = 0,
    val startedAt: Long,
) {
    val isRunning: Boolean get() = runningSince != null

    /** Parada al principio de una fase: hay que pulsar "Empezar". */
    val isWaitingToStart: Boolean get() = runningSince == null && elapsedBeforeMs == 0L

    val hasTimer: Boolean get() = config.workMinutes != null

    fun phaseDurationMs(): Long? = when (phase) {
        FocusPhase.WORK -> config.workMinutes?.let { it * MINUTE }
        FocusPhase.SHORT_BREAK -> config.shortBreakMinutes * MINUTE
        FocusPhase.LONG_BREAK -> config.longBreakMinutes * MINUTE
    }

    fun elapsedMs(now: Long): Long {
        val total = elapsedBeforeMs + (runningSince?.let { (now - it).coerceAtLeast(0) } ?: 0)
        return phaseDurationMs()?.let { minOf(total, it) } ?: total
    }

    /** Lo que falta de la fase; null sin temporizador. */
    fun remainingMs(now: Long): Long? = phaseDurationMs()?.let { (it - elapsedMs(now)).coerceAtLeast(0) }

    fun isPhaseOver(now: Long): Boolean = remainingMs(now) == 0L

    /** Hora a la que acabará la fase si sigue corriendo (para el aviso con la app cerrada). */
    fun phaseEndsAt(): Long? = runningSince?.let { since -> phaseDurationMs()?.let { since + it - elapsedBeforeMs } }

    /** Todo el tiempo de trabajo de la sesión, contando el bloque en curso. */
    fun totalFocusMs(now: Long): Long = focusedMs + if (phase == FocusPhase.WORK) elapsedMs(now) else 0
}

object FocusLogic {

    fun start(taskId: String, config: FocusConfig, now: Long) =
        FocusSession(taskId = taskId, config = config, runningSince = now, startedAt = now)

    fun pause(s: FocusSession, now: Long): FocusSession =
        if (!s.isRunning) s else s.copy(runningSince = null, elapsedBeforeMs = s.elapsedMs(now))

    fun resume(s: FocusSession, now: Long): FocusSession =
        if (s.isRunning || s.isPhaseOver(now)) s else s.copy(runningSince = now)

    /**
     * Cierra la fase que ha llegado a cero y deja preparada la siguiente, parada:
     * tras un bloque, descanso (largo cada N bloques) o, sin descansos, otro bloque;
     * tras un descanso, otro bloque.
     */
    fun completePhase(s: FocusSession): FocusSession {
        return if (s.phase == FocusPhase.WORK) {
            val blocks = s.completedBlocks + 1
            val next = when {
                !s.config.breaksEnabled -> FocusPhase.WORK
                blocks % s.config.blocksBeforeLongBreak == 0 -> FocusPhase.LONG_BREAK
                else -> FocusPhase.SHORT_BREAK
            }
            s.copy(
                phase = next,
                runningSince = null,
                elapsedBeforeMs = 0,
                completedBlocks = blocks,
                focusedMs = s.focusedMs + (s.phaseDurationMs() ?: 0),
            )
        } else {
            s.copy(phase = FocusPhase.WORK, runningSince = null, elapsedBeforeMs = 0)
        }
    }

    /** "Saltar descanso": directo al siguiente bloque, parado. */
    fun skipBreak(s: FocusSession): FocusSession =
        if (s.phase == FocusPhase.WORK) s else s.copy(phase = FocusPhase.WORK, runningSince = null, elapsedBeforeMs = 0)

    /** Arranca la fase que está esperando (un bloque o un descanso). */
    fun startPhase(s: FocusSession, now: Long): FocusSession = s.copy(runningSince = now, elapsedBeforeMs = 0)

    /**
     * Minutos que quedan hasta la fecha límite, si el bloque elegido no cabe antes.
     * Devuelve null si cabe (o si la tarea no tiene fecha o ya ha vencido).
     */
    fun minutesUntilDueIfShort(dueDate: Long?, workMinutes: Int?, now: Long): Int? {
        if (dueDate == null || workMinutes == null) return null
        val left = ((dueDate - now) / MINUTE).toInt()
        return if (left in 1 until workMinutes) left else null
    }

    /** Bloque ajustado al tiempo que queda: múltiplo de 5 por debajo, sin bajar del mínimo. */
    fun fitToDue(minutesLeft: Int): Int =
        (minutesLeft / 5 * 5).coerceAtLeast(FocusConfig.MIN_WORK)

    /** "MM:SS", o "H:MM:SS" a partir de una hora. */
    fun formatClock(ms: Long): String {
        val totalSeconds = (ms + 999) / 1000 // redondeo hacia arriba: no mostrar 00:00 antes de tiempo
        val h = totalSeconds / 3600
        val m = (totalSeconds % 3600) / 60
        val sec = totalSeconds % 60
        return if (h > 0) "%d:%02d:%02d".format(h, m, sec) else "%02d:%02d".format(m, sec)
    }

    /** "50 min", "1 h 5 min"… para resúmenes. */
    fun formatDuration(ms: Long): String {
        val minutes = ms / MINUTE
        return when {
            minutes < 60 -> "$minutes min"
            minutes % 60 == 0L -> "${minutes / 60} h"
            else -> "${minutes / 60} h ${minutes % 60} min"
        }
    }
}

/** Tiempo acumulado en foco de una tarea, en este móvil. */
data class FocusStats(val totalMs: Long = 0, val blocks: Int = 0) {
    val isEmpty: Boolean get() = totalMs < MINUTE && blocks == 0
}

private const val MINUTE = 60_000L
