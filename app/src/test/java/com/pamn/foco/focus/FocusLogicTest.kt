package com.pamn.foco.focus

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FocusLogicTest {

    private val min = 60_000L
    private val t0 = 1_000_000_000L

    @Test
    fun `un bloque cuenta hacia atras y termina`() {
        val s = FocusLogic.start("t1", FocusConfig(workMinutes = 25), t0)

        assertEquals(25 * min, s.remainingMs(t0))
        assertEquals(15 * min, s.remainingMs(t0 + 10 * min))
        assertTrue(s.isPhaseOver(t0 + 25 * min))
        assertEquals(0L, s.remainingMs(t0 + 40 * min)) // no baja de cero
    }

    @Test
    fun `la pausa congela el tiempo y al reanudar sigue donde iba`() {
        var s = FocusLogic.start("t1", FocusConfig(workMinutes = 25), t0)
        s = FocusLogic.pause(s, t0 + 10 * min)

        assertEquals(15 * min, s.remainingMs(t0 + 60 * min)) // pasa una hora y no cambia

        s = FocusLogic.resume(s, t0 + 60 * min)
        assertEquals(10 * min, s.remainingMs(t0 + 65 * min))
    }

    @Test
    fun `tras un bloque viene descanso corto y cada 4 uno largo`() {
        var s = FocusLogic.start("t1", FocusConfig(workMinutes = 25, blocksBeforeLongBreak = 4), t0)
        val phases = mutableListOf<FocusPhase>()
        repeat(4) {
            s = FocusLogic.completePhase(s) // termina el bloque
            phases += s.phase
            s = FocusLogic.completePhase(s) // termina el descanso
        }

        assertEquals(
            listOf(FocusPhase.SHORT_BREAK, FocusPhase.SHORT_BREAK, FocusPhase.SHORT_BREAK, FocusPhase.LONG_BREAK),
            phases,
        )
        assertEquals(4, s.completedBlocks)
        assertEquals(100 * min, s.focusedMs) // solo cuenta el trabajo, no los descansos
    }

    @Test
    fun `las fases no empiezan solas`() {
        var s = FocusLogic.start("t1", FocusConfig(workMinutes = 25), t0)
        s = FocusLogic.completePhase(s)

        assertFalse(s.isRunning)
        assertTrue(s.isWaitingToStart)
        assertEquals(5 * min, s.remainingMs(t0 + 999 * min)) // el descanso no corre hasta pulsar Empezar
    }

    @Test
    fun `sin descansos se encadena otro bloque y se puede saltar el descanso`() {
        var s = FocusLogic.start("t1", FocusConfig(workMinutes = 25, breaksEnabled = false), t0)
        s = FocusLogic.completePhase(s)
        assertEquals(FocusPhase.WORK, s.phase)

        var b = FocusLogic.completePhase(FocusLogic.start("t1", FocusConfig(), t0))
        b = FocusLogic.skipBreak(b)
        assertEquals(FocusPhase.WORK, b.phase)
        assertTrue(b.isWaitingToStart)
    }

    @Test
    fun `sin temporizador solo cuenta el tiempo`() {
        val s = FocusLogic.start("t1", FocusConfig(workMinutes = null), t0)

        assertNull(s.remainingMs(t0 + 90 * min))
        assertFalse(s.isPhaseOver(t0 + 90 * min))
        assertEquals(90 * min, s.totalFocusMs(t0 + 90 * min))
    }

    @Test
    fun `el tiempo de foco suma bloques terminados y el actual`() {
        var s = FocusLogic.start("t1", FocusConfig(workMinutes = 25), t0)
        s = FocusLogic.completePhase(s) // 25 min
        s = FocusLogic.completePhase(s) // descanso
        s = FocusLogic.startPhase(s, t0 + 40 * min)

        assertEquals(35 * min, s.totalFocusMs(t0 + 50 * min)) // 25 + 10 del bloque en curso
    }

    @Test
    fun `avisa si el bloque no cabe antes de la fecha limite`() {
        assertEquals(40, FocusLogic.minutesUntilDueIfShort(t0 + 40 * min, 50, t0))
        assertNull(FocusLogic.minutesUntilDueIfShort(t0 + 60 * min, 50, t0)) // cabe
        assertNull(FocusLogic.minutesUntilDueIfShort(t0 - min, 50, t0)) // ya venció
        assertNull(FocusLogic.minutesUntilDueIfShort(null, 50, t0)) // sin fecha
        assertEquals(40, FocusLogic.fitToDue(43))
        assertEquals(5, FocusLogic.fitToDue(3))
    }

    @Test
    fun `formatos de reloj y duracion`() {
        assertEquals("25:00", FocusLogic.formatClock(25 * min))
        assertEquals("00:01", FocusLogic.formatClock(400)) // redondea hacia arriba
        assertEquals("1:05:00", FocusLogic.formatClock(65 * min))
        assertEquals("50 min", FocusLogic.formatDuration(50 * min))
        assertEquals("1 h 5 min", FocusLogic.formatDuration(65 * min))
        assertEquals("2 h", FocusLogic.formatDuration(120 * min))
    }
}
