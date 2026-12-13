package com.pamn.foco.ui.screens.focus

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.pamn.foco.di.appContainer
import com.pamn.foco.domain.model.Task
import com.pamn.foco.domain.repository.TaskRepository
import com.pamn.foco.focus.FocusConfig
import com.pamn.foco.focus.FocusLogic
import com.pamn.foco.focus.FocusSession
import com.pamn.foco.focus.FocusStats
import com.pamn.foco.focus.FocusStore
import com.pamn.foco.notifications.ReminderNotifier
import com.pamn.foco.notifications.ReminderScheduler
import com.pamn.foco.ui.navigation.Routes
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class FocusStep { LOADING, NOT_FOUND, SWITCH, SETUP, RUNNING, FINISHED }

data class FocusSummary(val focusMs: Long, val blocks: Int)

data class FocusUiState(
    val step: FocusStep = FocusStep.LOADING,
    val task: Task? = null,
    /** Preparación: lo que se está eligiendo antes de empezar. */
    val config: FocusConfig = FocusConfig(),
    /** Sesión en marcha (bloques y descansos). */
    val session: FocusSession? = null,
    val now: Long = System.currentTimeMillis(),
    /** Minutos acumulados en esta tarea en sesiones anteriores. */
    val previousStats: FocusStats = FocusStats(),
    /** Otra tarea con un foco a medias (paso SWITCH). */
    val otherTaskTitle: String? = null,
    val showExitDialog: Boolean = false,
    val showPauseSheet: Boolean = false,
    val summary: FocusSummary? = null,
) {
    /** Si el bloque elegido no cabe antes de la fecha límite, los minutos que quedan. */
    val dueWarningMinutes: Int? get() = FocusLogic.minutesUntilDueIfShort(task?.dueDate, config.workMinutes, now)
}

sealed interface FocusEvent {
    /** Vibración al acabar un bloque o un descanso. */
    data object PhaseFinished : FocusEvent
    /** Cerrar la pantalla, con un aviso opcional para la lista. */
    data class Close(val message: String? = null) : FocusEvent
    /** Ir al foco de otra tarea que estaba a medias. */
    data class OpenFocus(val route: String) : FocusEvent
}

/**
 * Modo foco de una tarea. La lógica del temporizador está en FocusLogic (probada con JUnit);
 * aquí se coordina con el resto: la tarea en Room, la sesión guardada en el móvil y los avisos.
 */
class FocusViewModel(
    savedStateHandle: SavedStateHandle,
    private val tasks: TaskRepository,
    private val store: FocusStore,
    private val scheduler: ReminderScheduler,
    private val notifier: ReminderNotifier,
    private val clock: () -> Long = System::currentTimeMillis,
) : ViewModel() {

    val taskId: String = checkNotNull(savedStateHandle[Routes.ARG_TASK_ID]) { "Falta el id de la tarea" }

    private val _state = MutableStateFlow(FocusUiState(config = store.lastConfig))
    val uiState: StateFlow<FocusUiState> = _state.asStateFlow()

    private val _events = Channel<FocusEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private var ticker: Job? = null
    private var finishingHere = false // para no confundir "la terminé" con "completada desde otro móvil"

    init {
        viewModelScope.launch { load() }
        // Si la tarea cambia por la sincronización (borrada o completada en otro móvil), nos enteramos
        viewModelScope.launch {
            tasks.observeTask(taskId).collect { task -> onTaskChanged(task) }
        }
    }

    private suspend fun load() {
        val task = tasks.observeTask(taskId).first()
        val active = store.active.value
        val stats = store.statsFor(taskId)
        when {
            task == null -> _state.update { it.copy(step = FocusStep.NOT_FOUND) }
            active != null && active.taskId == taskId -> {
                // Sesión a medias de esta misma tarea: se recupera tal cual
                _state.update { it.copy(step = FocusStep.RUNNING, task = task, session = active, previousStats = stats) }
                startTicker()
            }
            active != null -> {
                val other = tasks.observeTask(active.taskId).first()
                if (other == null || other.isDone) {
                    store.clear() // la otra ya no existe o está hecha: no hay nada que cambiar
                    _state.update { it.copy(step = FocusStep.SETUP, task = task, previousStats = stats) }
                } else {
                    _state.update {
                        it.copy(step = FocusStep.SWITCH, task = task, otherTaskTitle = other.title, previousStats = stats)
                    }
                }
            }
            task.isDone -> _state.update { it.copy(step = FocusStep.NOT_FOUND, task = task) }
            else -> _state.update { it.copy(step = FocusStep.SETUP, task = task, previousStats = stats) }
        }
    }

    private fun onTaskChanged(task: Task?) {
        val state = _state.value
        if (state.step == FocusStep.LOADING) return
        if (task == null && state.step != FocusStep.NOT_FOUND) {
            endSession(recordStats = false)
            _events.trySend(FocusEvent.Close("La tarea se ha borrado."))
            return
        }
        if (task != null && task.isDone && state.step == FocusStep.RUNNING && !finishingHere) {
            endSession(recordStats = true)
            _events.trySend(FocusEvent.Close("La tarea se ha completado desde otro dispositivo."))
            return
        }
        _state.update { it.copy(task = task) }
    }

    // ---------- Preparación ----------

    fun selectPreset(minutes: Int) = updateConfig { it.copy(workMinutes = minutes) }

    fun changeWork(delta: Int) = updateConfig {
        val base = it.workMinutes ?: 25
        it.copy(workMinutes = (base + delta).coerceIn(FocusConfig.MIN_WORK, FocusConfig.MAX_WORK))
    }

    fun toggleTimer(enabled: Boolean) = updateConfig { it.copy(workMinutes = if (enabled) 25 else null) }

    fun toggleBreaks(enabled: Boolean) = updateConfig { it.copy(breaksEnabled = enabled) }

    fun changeShortBreak(delta: Int) = updateConfig {
        it.copy(shortBreakMinutes = (it.shortBreakMinutes + delta).coerceIn(FocusConfig.MIN_BREAK, FocusConfig.MAX_BREAK))
    }

    fun changeLongBreak(delta: Int) = updateConfig {
        it.copy(longBreakMinutes = (it.longBreakMinutes + delta).coerceIn(FocusConfig.MIN_BREAK, FocusConfig.MAX_BREAK))
    }

    /** "Ajustar a lo que queda": el bloque termina antes de la fecha límite. */
    fun fitToDue() {
        val left = _state.value.dueWarningMinutes ?: return
        updateConfig { it.copy(workMinutes = FocusLogic.fitToDue(left)) }
    }

    private fun updateConfig(change: (FocusConfig) -> FocusConfig) {
        _state.update { it.copy(config = change(it.config), now = clock()) }
    }

    fun start() {
        val now = clock()
        val config = _state.value.config
        store.lastConfig = config
        val session = FocusLogic.start(taskId, config, now)
        saveSession(session)
        _state.update { it.copy(step = FocusStep.RUNNING, session = session, now = now) }
        startTicker()
    }

    // ---------- Durante la sesión ----------

    fun pause() = changeSession { FocusLogic.pause(it, clock()) }

    fun resume() = changeSession { FocusLogic.resume(it, clock()) }

    /** Empieza el descanso o el siguiente bloque que estaba esperando. */
    fun startPhase() = changeSession { FocusLogic.startPhase(it, clock()) }

    fun skipBreak() = changeSession { FocusLogic.skipBreak(it) }

    private fun changeSession(change: (FocusSession) -> FocusSession) {
        val current = _state.value.session ?: return
        val updated = change(current)
        saveSession(updated)
        _state.update { it.copy(session = updated, now = clock()) }
    }

    private fun startTicker() {
        ticker?.cancel()
        ticker = viewModelScope.launch {
            while (isActive) {
                val now = clock()
                val session = _state.value.session
                if (session != null && session.isRunning && session.isPhaseOver(now)) {
                    val next = FocusLogic.completePhase(session)
                    saveSession(next)
                    _state.update { it.copy(session = next, now = now) }
                    _events.send(FocusEvent.PhaseFinished)
                } else {
                    _state.update { it.copy(now = now) }
                }
                delay(1_000)
            }
        }
    }

    /** "LA TERMINÉ": marca la tarea como hecha y enseña el resumen. */
    fun finishTask() {
        val now = clock()
        val session = _state.value.session ?: return
        finishingHere = true
        val summary = FocusSummary(session.totalFocusMs(now), session.completedBlocks)
        endSession(recordStats = true)
        viewModelScope.launch { tasks.setDone(taskId, done = true) }
        _state.update { it.copy(step = FocusStep.FINISHED, summary = summary, showExitDialog = false) }
    }

    // ---------- Salir ----------

    fun openExitDialog() = _state.update { it.copy(showExitDialog = true) }

    fun dismissExitDialog() = _state.update { it.copy(showExitDialog = false) }

    fun openPauseSheet() = _state.update { it.copy(showPauseSheet = true, showExitDialog = false) }

    fun dismissPauseSheet() = _state.update { it.copy(showPauseSheet = false) }

    /** Salir sin nota ni aviso. El tiempo que llevabas sí cuenta. */
    fun exit() {
        endSession(recordStats = true)
        _events.trySend(FocusEvent.Close())
    }

    /**
     * "Pausar y seguir luego": la nota de dónde lo dejaste se añade a la descripción
     * (así se sincroniza y la ves al abrir la tarea) y, si eliges hora, llega un "Retoma: …".
     * La fecha límite no se toca: sigue siendo el plazo real.
     */
    fun pauseForLater(note: String, resumeAt: Long?) {
        val task = _state.value.task ?: return
        val cleanNote = note.trim()
        if (cleanNote.isNotEmpty()) {
            val stamp = LocalDate.now(ZoneId.systemDefault()).format(NOTE_DATE)
            val line = "— Foco $stamp: $cleanNote"
            val description = task.description?.takeIf { it.isNotBlank() }?.let { "$it\n\n$line" } ?: line
            viewModelScope.launch { tasks.upsert(task.copy(description = description)) }
        }
        resumeAt?.let { scheduler.scheduleResume(taskId, it) }
        endSession(recordStats = true)
        val message = if (resumeAt != null) "Foco en pausa. Te avisaremos para retomarla." else "Foco en pausa."
        _events.trySend(FocusEvent.Close(message))
    }

    // ---------- Otra tarea a medias ----------

    /** Termina la sesión de la otra tarea (guardando su tiempo) y prepara esta. */
    fun switchToThis() {
        store.active.value?.let { other ->
            store.addToStats(other.taskId, other.totalFocusMs(clock()), other.completedBlocks)
        }
        store.clear()
        scheduler.cancelPhaseEnd()
        _state.update { it.copy(step = FocusStep.SETUP, otherTaskTitle = null) }
    }

    fun backToOther() {
        val otherId = store.active.value?.taskId ?: return
        _events.trySend(FocusEvent.OpenFocus(Routes.focus(otherId)))
    }

    // ---------- Pantalla visible ----------

    fun onScreenVisible(visible: Boolean) {
        store.screenVisible = visible
        if (visible) notifier.cancelPhaseEnd()
    }

    // ---------- Guardado ----------

    private fun saveSession(session: FocusSession) {
        store.save(session)
        val end = session.phaseEndsAt()
        if (end != null) scheduler.schedulePhaseEnd(taskId, end) else scheduler.cancelPhaseEnd()
    }

    private fun endSession(recordStats: Boolean) {
        ticker?.cancel()
        val session = _state.value.session
        if (recordStats && session != null) {
            store.addToStats(taskId, session.totalFocusMs(clock()), session.completedBlocks)
        }
        if (store.active.value?.taskId == taskId) store.clear()
        scheduler.cancelPhaseEnd()
        notifier.cancelPhaseEnd()
    }

    override fun onCleared() {
        store.screenVisible = false
        super.onCleared()
    }

    companion object {
        private val NOTE_DATE = DateTimeFormatter.ofPattern("d MMM", Locale.forLanguageTag("es-ES"))

        val Factory = viewModelFactory {
            initializer {
                val container = appContainer
                FocusViewModel(
                    savedStateHandle = createSavedStateHandle(),
                    tasks = container.taskRepository,
                    store = container.focusStore,
                    scheduler = container.reminderScheduler,
                    notifier = container.reminderNotifier,
                )
            }
        }
    }
}
