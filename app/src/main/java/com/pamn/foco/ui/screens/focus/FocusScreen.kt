package com.pamn.foco.ui.screens.focus

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pamn.foco.domain.model.Priority
import com.pamn.foco.domain.model.Task
import com.pamn.foco.focus.FocusConfig
import com.pamn.foco.focus.FocusLogic
import com.pamn.foco.focus.FocusPhase
import com.pamn.foco.focus.FocusSession
import com.pamn.foco.notifications.ReminderPlanner
import com.pamn.foco.ui.components.EmptyState
import com.pamn.foco.ui.components.FocoButton
import com.pamn.foco.ui.components.FocoButtonStyle
import com.pamn.foco.ui.components.FocoCard
import com.pamn.foco.ui.components.FocoHeadline
import com.pamn.foco.ui.components.FocoLink
import com.pamn.foco.ui.components.FocoSegmentedTabs
import com.pamn.foco.ui.components.FocoSticker
import com.pamn.foco.ui.components.FocoTextField
import com.pamn.foco.ui.theme.FocoDimens
import com.pamn.foco.ui.theme.FocoTheme
import java.time.LocalDateTime
import java.time.ZoneId
import kotlinx.coroutines.delay

/**
 * Modo foco: una sola tarea a pantalla completa, con temporizador opcional y descansos.
 * [onClose] vuelve atrás (con un aviso opcional); [onOpenFocus] abre el foco de otra tarea.
 */
@Composable
fun FocusScreen(
    onClose: (message: String?) -> Unit,
    onOpenFocus: (route: String) -> Unit,
    viewModel: FocusViewModel = viewModel(factory = FocusViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val haptics = LocalHapticFeedback.current
    val running = state.step == FocusStep.RUNNING

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                FocusEvent.PhaseFinished -> haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                is FocusEvent.Close -> onClose(event.message)
                is FocusEvent.OpenFocus -> onOpenFocus(event.route)
            }
        }
    }

    // Durante la sesión: pantalla completa y sin apagarse
    ImmersiveMode(enabled = running)
    KeepScreenOn(enabled = running)

    // Si la pantalla está a la vista, el aviso de fin de bloque no hace falta (ya vibra aquí)
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> viewModel.onScreenVisible(true)
                Lifecycle.Event.ON_PAUSE -> viewModel.onScreenVisible(false)
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            viewModel.onScreenVisible(false)
        }
    }

    // "Atrás" sin querer no te saca de la sesión: pregunta antes
    BackHandler(enabled = running) { viewModel.openExitDialog() }

    FocusContent(
        state = state,
        actions = FocusActions(
            close = { onClose(null) },
            selectPreset = viewModel::selectPreset,
            changeWork = viewModel::changeWork,
            toggleTimer = viewModel::toggleTimer,
            toggleBreaks = viewModel::toggleBreaks,
            changeShortBreak = viewModel::changeShortBreak,
            changeLongBreak = viewModel::changeLongBreak,
            fitToDue = viewModel::fitToDue,
            start = viewModel::start,
            pause = viewModel::pause,
            resume = viewModel::resume,
            startPhase = viewModel::startPhase,
            skipBreak = viewModel::skipBreak,
            finish = viewModel::finishTask,
            openExit = viewModel::openExitDialog,
            dismissExit = viewModel::dismissExitDialog,
            exit = viewModel::exit,
            openPauseSheet = viewModel::openPauseSheet,
            dismissPauseSheet = viewModel::dismissPauseSheet,
            pauseForLater = viewModel::pauseForLater,
            switchToThis = viewModel::switchToThis,
            backToOther = viewModel::backToOther,
        ),
    )
}

/** Todas las acciones de la pantalla juntas, para no pasar veinte parámetros sueltos. */
data class FocusActions(
    val close: () -> Unit = {},
    val selectPreset: (Int) -> Unit = {},
    val changeWork: (Int) -> Unit = {},
    val toggleTimer: (Boolean) -> Unit = {},
    val toggleBreaks: (Boolean) -> Unit = {},
    val changeShortBreak: (Int) -> Unit = {},
    val changeLongBreak: (Int) -> Unit = {},
    val fitToDue: () -> Unit = {},
    val start: () -> Unit = {},
    val pause: () -> Unit = {},
    val resume: () -> Unit = {},
    val startPhase: () -> Unit = {},
    val skipBreak: () -> Unit = {},
    val finish: () -> Unit = {},
    val openExit: () -> Unit = {},
    val dismissExit: () -> Unit = {},
    val exit: () -> Unit = {},
    val openPauseSheet: () -> Unit = {},
    val dismissPauseSheet: () -> Unit = {},
    val pauseForLater: (String, Long?) -> Unit = { _, _ -> },
    val switchToThis: () -> Unit = {},
    val backToOther: () -> Unit = {},
)

@Composable
fun FocusContent(state: FocusUiState, actions: FocusActions) {
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(modifier = Modifier.fillMaxSize().safeDrawingPadding()) {
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
                IconButton(onClick = if (state.step == FocusStep.RUNNING) actions.openExit else actions.close) {
                    Icon(Icons.Rounded.Close, contentDescription = "Salir del modo foco")
                }
            }
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when (state.step) {
                    FocusStep.LOADING -> CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.align(Alignment.Center),
                    )
                    FocusStep.NOT_FOUND -> EmptyState(
                        title = "Sin tarea",
                        message = if (state.task?.isDone == true) "Esta tarea ya está hecha." else "Esta tarea ya no existe.",
                        modifier = Modifier.align(Alignment.Center),
                    )
                    FocusStep.SWITCH -> SwitchContent(state, actions)
                    FocusStep.SETUP -> SetupContent(state, actions)
                    FocusStep.RUNNING -> RunningContent(state, actions)
                    FocusStep.FINISHED -> FinishedContent(state, actions)
                }
            }
        }
    }

    if (state.showExitDialog) ExitDialog(actions)
    if (state.showPauseSheet) PauseForLaterDialog(actions)
}

// ---------- Preparación ----------

@Composable
private fun SetupContent(state: FocusUiState, actions: FocusActions) {
    val task = state.task ?: return
    val config = state.config
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = FocoDimens.ScreenPadding)
            .padding(bottom = 24.dp),
    ) {
        FocoSticker(text = "MODO FOCO", color = MaterialTheme.colorScheme.secondary, rotation = -3f)
        Spacer(Modifier.height(12.dp))
        FocoHeadline(text = task.title, style = MaterialTheme.typography.headlineLarge, modifier = Modifier.semantics { heading() })
        task.dueDate?.let {
            Spacer(Modifier.height(6.dp))
            Text(ReminderPlanner.timeLeftText(it, state.now), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (!state.previousStats.isEmpty) {
            Spacer(Modifier.height(4.dp))
            Text(statsText(state.previousStats.totalMs, state.previousStats.blocks), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        Spacer(Modifier.height(24.dp))
        FocoCard(modifier = Modifier.fillMaxWidth()) {
            SwitchRow(title = "Temporizador", subtitle = "Sin él, la pantalla solo cuenta el tiempo.", checked = config.workMinutes != null, onChange = actions.toggleTimer)
            config.workMinutes?.let { minutes ->
                Spacer(Modifier.height(16.dp))
                Text("DURACIÓN DEL BLOQUE", style = MaterialTheme.typography.labelMedium)
                Spacer(Modifier.height(8.dp))
                FocoSegmentedTabs(
                    options = FocusConfig.PRESETS.map { "$it min" },
                    selectedIndex = FocusConfig.PRESETS.indexOf(minutes),
                    onSelect = { actions.selectPreset(FocusConfig.PRESETS[it]) },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(12.dp))
                Stepper(label = "Personalizado", value = "$minutes min", valueDescription = "$minutes minutos", step = "5 minutos", onMinus = { actions.changeWork(-5) }, onPlus = { actions.changeWork(5) })
            }
        }

        state.dueWarningMinutes?.let { left ->
            Spacer(Modifier.height(16.dp))
            FocoCard(modifier = Modifier.fillMaxWidth(), containerColor = MaterialTheme.colorScheme.secondary) {
                Text("La tarea vence antes de que acabe el bloque: te quedan $left min.", style = MaterialTheme.typography.bodyLarge)
                Spacer(Modifier.height(10.dp))
                FocoButton(text = "Ajustar a ${FocusLogic.fitToDue(left)} min", onClick = actions.fitToDue, style = FocoButtonStyle.Secondary, modifier = Modifier.fillMaxWidth())
            }
        }

        if (config.workMinutes != null) {
            Spacer(Modifier.height(16.dp))
            FocoCard(modifier = Modifier.fillMaxWidth()) {
                SwitchRow(title = "Descansos", subtitle = "Uno corto tras cada bloque y uno largo cada ${config.blocksBeforeLongBreak}.", checked = config.breaksEnabled, onChange = actions.toggleBreaks)
                if (config.breaksEnabled) {
                    Spacer(Modifier.height(12.dp))
                    Stepper(label = "Descanso corto", value = "${config.shortBreakMinutes} min", valueDescription = "${config.shortBreakMinutes} minutos", step = "1 minuto", onMinus = { actions.changeShortBreak(-1) }, onPlus = { actions.changeShortBreak(1) })
                    Spacer(Modifier.height(8.dp))
                    Stepper(label = "Descanso largo", value = "${config.longBreakMinutes} min", valueDescription = "${config.longBreakMinutes} minutos", step = "5 minutos", onMinus = { actions.changeLongBreak(-5) }, onPlus = { actions.changeLongBreak(5) })
                }
            }
        }

        Spacer(Modifier.height(28.dp))
        FocoButton(text = "EMPEZAR FOCO", onClick = actions.start, trailingIcon = Icons.AutoMirrored.Rounded.ArrowForward, modifier = Modifier.fillMaxWidth())
    }
}

// ---------- Sesión ----------

@Composable
private fun RunningContent(state: FocusUiState, actions: FocusActions) {
    val task = state.task ?: return
    val session = state.session ?: return
    val now = state.now
    val onBreak = session.phase != FocusPhase.WORK

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = FocoDimens.ScreenPadding)
            .padding(bottom = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        FocoSticker(
            text = when (session.phase) {
                FocusPhase.WORK -> if (session.hasTimer) "BLOQUE ${session.completedBlocks + 1}" else "EN FOCO"
                FocusPhase.SHORT_BREAK -> "DESCANSO"
                FocusPhase.LONG_BREAK -> "DESCANSO LARGO"
            },
            color = if (onBreak) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.secondary,
        )
        Spacer(Modifier.height(16.dp))
        FocoHeadline(text = task.title, style = MaterialTheme.typography.headlineLarge, modifier = Modifier.semantics { heading() })
        task.dueDate?.let {
            Spacer(Modifier.height(4.dp))
            val text = ReminderPlanner.timeLeftText(it, now)
            Text(text, style = MaterialTheme.typography.bodyMedium, color = if (it < now) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
        }

        Spacer(Modifier.height(28.dp))
        TimerText(session, now)
        if (session.hasTimer && session.config.breaksEnabled) {
            Spacer(Modifier.height(12.dp))
            BlockDots(done = session.completedBlocks % session.config.blocksBeforeLongBreak, total = session.config.blocksBeforeLongBreak)
        }

        Spacer(Modifier.height(24.dp))
        PhaseControls(session, actions)

        task.description?.takeIf { it.isNotBlank() }?.let {
            Spacer(Modifier.height(24.dp))
            FocoCard(modifier = Modifier.fillMaxWidth()) {
                Text("NOTAS", style = MaterialTheme.typography.labelMedium)
                Spacer(Modifier.height(6.dp))
                Text(it, style = MaterialTheme.typography.bodyLarge)
            }
        }

        Spacer(Modifier.height(28.dp))
        FocoButton(
            text = "LA TERMINÉ",
            onClick = actions.finish,
            containerColor = MaterialTheme.colorScheme.tertiary,
            leadingIcon = Icons.Rounded.Check,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(16.dp))
        FocoLink(text = "Pausar y seguir luego", onClick = actions.openPauseSheet)
    }
}

/** El reloj grande. TalkBack lo anuncia una vez por minuto, no cada segundo. */
@Composable
private fun TimerText(session: FocusSession, now: Long) {
    val remaining = session.remainingMs(now)
    val shown = remaining ?: session.elapsedMs(now)
    val minutes = ((shown + 59_999) / 60_000).toInt()
    val description = if (remaining != null) "Quedan $minutes minutos" else "Llevas ${shown / 60_000} minutos"
    Text(
        text = FocusLogic.formatClock(shown),
        fontSize = 76.sp,
        fontWeight = FontWeight.Bold,
        style = MaterialTheme.typography.displayLarge,
        textAlign = TextAlign.Center,
        modifier = Modifier.clearAndSetSemantics {
            contentDescription = description
            liveRegion = LiveRegionMode.Polite
        },
    )
}

@Composable
private fun PhaseControls(session: FocusSession, actions: FocusActions) {
    when {
        session.isRunning -> FocoButton(
            text = "Pausar",
            onClick = actions.pause,
            style = FocoButtonStyle.Secondary,
            leadingIcon = Icons.Rounded.Pause,
            modifier = Modifier.fillMaxWidth(),
        )
        !session.isWaitingToStart -> FocoButton(
            text = "CONTINUAR",
            onClick = actions.resume,
            leadingIcon = Icons.Rounded.PlayArrow,
            modifier = Modifier.fillMaxWidth(),
        )
        session.phase == FocusPhase.WORK -> {
            if (session.completedBlocks > 0) {
                Text("¿Otro bloque?", style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                Spacer(Modifier.height(12.dp))
            }
            FocoButton(text = "EMPEZAR BLOQUE", onClick = actions.startPhase, leadingIcon = Icons.Rounded.PlayArrow, modifier = Modifier.fillMaxWidth())
        }
        else -> {
            Text("Bloque terminado. Toca descansar.", style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
            Spacer(Modifier.height(12.dp))
            FocoButton(text = "EMPEZAR DESCANSO", onClick = actions.startPhase, leadingIcon = Icons.Rounded.PlayArrow, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            FocoLink(text = "Saltar descanso", onClick = actions.skipBreak)
        }
    }
}

@Composable
private fun BlockDots(done: Int, total: Int) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.semantics { contentDescription = "$done de $total bloques hasta el descanso largo" },
    ) {
        repeat(total) { i ->
            Box(
                modifier = Modifier
                    .size(14.dp)
                    .background(if (i < done) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface, CircleShape)
                    .border(2.dp, FocoTheme.colors.border, CircleShape),
            )
        }
    }
}

// ---------- Fin ----------

@Composable
private fun FinishedContent(state: FocusUiState, actions: FocusActions) {
    LaunchedEffect(Unit) {
        delay(5_000)
        actions.close()
    }
    val summary = state.summary ?: return
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = FocoDimens.ScreenPadding),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        FocoSticker(text = "HECHA", color = MaterialTheme.colorScheme.tertiary, rotation = -4f)
        Spacer(Modifier.height(16.dp))
        FocoHeadline(text = "¡TACHADA!", highlight = "TACHADA", style = MaterialTheme.typography.displayMedium)
        Spacer(Modifier.height(12.dp))
        Text(
            text = statsText(summary.focusMs, summary.blocks, prefix = "En esta sesión:"),
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
        Spacer(Modifier.height(28.dp))
        FocoButton(text = "VOLVER A LA LISTA", onClick = actions.close, modifier = Modifier.fillMaxWidth())
    }
}

// ---------- Otra tarea a medias ----------

@Composable
private fun SwitchContent(state: FocusUiState, actions: FocusActions) {
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = FocoDimens.ScreenPadding),
        verticalArrangement = Arrangement.Center,
    ) {
        FocoCard(modifier = Modifier.fillMaxWidth()) {
            Text("Tienes un foco a medias", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            Text("«${state.otherTaskTitle}» sigue en marcha. Solo puede haber una sesión a la vez.", style = MaterialTheme.typography.bodyLarge)
        }
        Spacer(Modifier.height(20.dp))
        FocoButton(text = "CAMBIAR A ESTA TAREA", onClick = actions.switchToThis, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(12.dp))
        FocoButton(text = "Volver a la otra", onClick = actions.backToOther, style = FocoButtonStyle.Secondary, modifier = Modifier.fillMaxWidth())
    }
}

// ---------- Diálogos ----------

@Composable
private fun ExitDialog(actions: FocusActions) {
    AlertDialog(
        onDismissRequest = actions.dismissExit,
        title = { Text("¿Salir del modo foco?") },
        text = { Text("La tarea seguirá pendiente. Si la vas a seguir en otro momento, puedes apuntar dónde lo dejas y pedir un aviso.") },
        confirmButton = {
            TextButton(onClick = actions.openPauseSheet) { Text("Pausar y seguir luego", color = MaterialTheme.colorScheme.onSurface) }
        },
        dismissButton = {
            Row {
                TextButton(onClick = actions.exit) { Text("Salir", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                TextButton(onClick = actions.dismissExit) { Text("Seguir aquí", color = MaterialTheme.colorScheme.onSurface) }
            }
        },
        containerColor = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.large,
    )
}

private enum class ResumeOption(val label: String) {
    NONE("Sin aviso"),
    ONE_HOUR("En 1 hora"),
    THREE_HOURS("En 3 horas"),
    TOMORROW("Mañana a esta hora"),
    CUSTOM("Elegir hora…"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PauseForLaterDialog(actions: FocusActions) {
    var note by remember { mutableStateOf("") }
    var option by remember { mutableStateOf(ResumeOption.ONE_HOUR) }
    var customAt by remember { mutableLongStateOf(0L) }
    var showTimePicker by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = actions.dismissPauseSheet,
        title = { Text("Pausar y seguir luego") },
        text = {
            Column {
                FocoTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = "Dónde lo dejas (opcional)",
                    placeholder = "Hecho hasta el ejercicio 3",
                    singleLine = false,
                    minLines = 2,
                )
                Spacer(Modifier.height(4.dp))
                Text("Se añade a las notas de la tarea.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(16.dp))
                Text("¿CUÁNDO SIGUES?", style = MaterialTheme.typography.labelMedium)
                ResumeOption.entries.forEach { o ->
                    val label = if (o == ResumeOption.CUSTOM && customAt > 0) "A las ${hourText(customAt)}" else o.label
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(role = Role.RadioButton) {
                                option = o
                                if (o == ResumeOption.CUSTOM) showTimePicker = true
                            }
                            .padding(vertical = 2.dp),
                    ) {
                        RadioButton(
                            selected = option == o,
                            onClick = null,
                            colors = RadioButtonDefaults.colors(selectedColor = MaterialTheme.colorScheme.onSurface),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(label, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val now = System.currentTimeMillis()
                val at = when (option) {
                    ResumeOption.NONE -> null
                    ResumeOption.ONE_HOUR -> now + 60 * 60_000L
                    ResumeOption.THREE_HOURS -> now + 3 * 60 * 60_000L
                    ResumeOption.TOMORROW -> now + 24 * 60 * 60_000L
                    ResumeOption.CUSTOM -> customAt.takeIf { it > now }
                }
                actions.pauseForLater(note, at)
            }) { Text("Pausar", color = MaterialTheme.colorScheme.onSurface) }
        },
        dismissButton = {
            TextButton(onClick = actions.dismissPauseSheet) { Text("Cancelar", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        },
        containerColor = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.large,
    )

    if (showTimePicker) {
        val nowTime = LocalDateTime.now()
        val timeState = rememberTimePickerState(initialHour = (nowTime.hour + 1) % 24, initialMinute = 0, is24Hour = true)
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    customAt = nextOccurrence(timeState.hour, timeState.minute)
                    showTimePicker = false
                }) { Text("Aceptar", color = MaterialTheme.colorScheme.onSurface) }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("Cancelar", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            },
            text = { TimePicker(state = timeState) },
            containerColor = MaterialTheme.colorScheme.surface,
        )
    }
}

// ---------- Piezas pequeñas ----------

@Composable
private fun SwitchRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = FocoTheme.colors.onAccent,
                checkedTrackColor = MaterialTheme.colorScheme.primary,
                checkedBorderColor = FocoTheme.colors.border,
                uncheckedThumbColor = FocoTheme.colors.border,
                uncheckedTrackColor = MaterialTheme.colorScheme.surface,
                uncheckedBorderColor = FocoTheme.colors.border,
            ),
        )
    }
}

/** − valor +, con botones grandes en vez de un deslizador (más fácil con TalkBack). */
@Composable
private fun Stepper(label: String, value: String, valueDescription: String, step: String, onMinus: () -> Unit, onPlus: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        IconButton(onClick = onMinus) { Icon(Icons.Rounded.Remove, contentDescription = "$label: menos $step") }
        Text(
            value,
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .width(72.dp)
                .semantics {
                    contentDescription = "$label: $valueDescription"
                    liveRegion = LiveRegionMode.Polite
                },
        )
        IconButton(onClick = onPlus) { Icon(Icons.Rounded.Add, contentDescription = "$label: más $step") }
    }
}

private fun statsText(ms: Long, blocks: Int, prefix: String = "Llevas"): String {
    val time = FocusLogic.formatDuration(ms)
    val blocksText = if (blocks == 1) "1 bloque" else "$blocks bloques"
    return if (blocks > 0) "$prefix $time en foco · $blocksText" else "$prefix $time en foco"
}

private fun hourText(ms: Long): String =
    java.time.Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).toLocalTime().toString().take(5)

/** La próxima vez que el reloj marque esa hora: hoy si aún no ha pasado, si no mañana. */
private fun nextOccurrence(hour: Int, minute: Int): Long {
    val zone = ZoneId.systemDefault()
    val now = LocalDateTime.now(zone)
    var at = now.withHour(hour).withMinute(minute).withSecond(0).withNano(0)
    if (!at.isAfter(now)) at = at.plusDays(1)
    return at.atZone(zone).toInstant().toEpochMilli()
}

@Composable
private fun ImmersiveMode(enabled: Boolean) {
    val activity = LocalContext.current.findActivity() ?: return
    DisposableEffect(enabled) {
        val controller = WindowCompat.getInsetsController(activity.window, activity.window.decorView)
        if (enabled) {
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        }
        onDispose { controller.show(WindowInsetsCompat.Type.systemBars()) }
    }
}

@Composable
private fun KeepScreenOn(enabled: Boolean) {
    val view = LocalView.current
    DisposableEffect(enabled) {
        view.keepScreenOn = enabled
        onDispose { view.keepScreenOn = false }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

// ---------- Previews ----------

private val previewTask = Task(
    id = "1", userId = "u", title = "Práctica final de PAMN",
    description = "Hecho hasta Room. Falta la pantalla de ajustes.",
    dueDate = System.currentTimeMillis() + 3 * 60 * 60_000L, priority = Priority.HIGH,
    createdAt = 0, updatedAt = 0,
)

@Preview(name = "Foco · preparar", showBackground = true, heightDp = 900)
@Composable
private fun FocusSetupPreview() {
    FocoTheme(darkTheme = false) {
        FocusContent(FocusUiState(step = FocusStep.SETUP, task = previewTask, config = FocusConfig(workMinutes = 25)), FocusActions())
    }
}

@Preview(name = "Foco · en marcha", showBackground = true, heightDp = 900, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun FocusRunningPreview() {
    val now = System.currentTimeMillis()
    FocoTheme(darkTheme = true) {
        FocusContent(
            FocusUiState(
                step = FocusStep.RUNNING,
                task = previewTask,
                now = now,
                session = FocusSession(taskId = "1", config = FocusConfig(), runningSince = now - 7 * 60_000L, completedBlocks = 1, startedAt = now),
            ),
            FocusActions(),
        )
    }
}
