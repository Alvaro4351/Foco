package com.pamn.foco.ui.screens.taskdetail

import android.content.res.Configuration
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pamn.foco.domain.model.Priority
import com.pamn.foco.domain.model.Task
import com.pamn.foco.focus.FocusLogic
import com.pamn.foco.ui.components.EmptyState
import com.pamn.foco.ui.components.FocoButton
import com.pamn.foco.ui.components.FocoButtonStyle
import com.pamn.foco.ui.components.FocoCard
import com.pamn.foco.ui.components.FocoHeadline
import com.pamn.foco.ui.components.FocoSticker
import com.pamn.foco.ui.components.color
import com.pamn.foco.ui.components.label
import com.pamn.foco.ui.theme.FocoDimens
import com.pamn.foco.ui.theme.FocoTheme
import com.pamn.foco.util.DueDateFormatter
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val createdFormat = DateTimeFormatter.ofPattern("d MMM yyyy · HH:mm", Locale.forLanguageTag("es-ES"))

@Composable
fun TaskDetailScreen(
    onEdit: (String) -> Unit,
    onBack: () -> Unit,
    onStartFocus: (String) -> Unit = {},
    viewModel: TaskDetailViewModel = viewModel(factory = TaskDetailViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(state.deleted) {
        if (state.deleted) onBack()
    }

    TaskDetailContent(
        state = state,
        onBack = onBack,
        onEdit = { onEdit(viewModel.taskId) },
        onToggleDone = viewModel::toggleDone,
        onAskDelete = viewModel::askDelete,
        onConfirmDelete = viewModel::confirmDelete,
        onDismissDelete = viewModel::dismissDelete,
        onStartFocus = { onStartFocus(viewModel.taskId) },
    )
}

@Composable
fun TaskDetailContent(
    state: TaskDetailUiState,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onToggleDone: () -> Unit,
    onAskDelete: () -> Unit,
    onConfirmDelete: () -> Unit,
    onDismissDelete: () -> Unit,
    onStartFocus: () -> Unit = {},
) {
    val task = state.task

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(modifier = Modifier.fillMaxSize().safeDrawingPadding()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Volver")
                }
                Spacer(Modifier.weight(1f))
                if (task != null) {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Editar tarea")
                    }
                    IconButton(onClick = onAskDelete) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Borrar tarea")
                    }
                }
            }

            when {
                state.isLoading -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.onBackground)
                }
                task == null -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    EmptyState(title = "No encontrada", message = "Esta tarea ya no existe.")
                }
                else -> {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = FocoDimens.ScreenPadding)
                            .padding(top = 8.dp, bottom = 16.dp),
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FocoSticker(
                                text = if (task.isDone) "Hecha" else "Pendiente",
                                color = if (task.isDone) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.secondary,
                            )
                            FocoSticker(text = "Prioridad ${task.priority.label().lowercase()}", color = task.priority.color())
                            task.category?.let { FocoSticker(text = it, color = FocoTheme.colors.blue) }
                        }
                        Spacer(Modifier.height(20.dp))
                        FocoHeadline(text = task.title, style = MaterialTheme.typography.headlineLarge)
                        Spacer(Modifier.height(24.dp))

                        task.dueDate?.let { due ->
                            val label = DueDateFormatter.format(due, now = state.now, isDone = task.isDone)
                            FocoCard(modifier = Modifier.fillMaxWidth()) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(22.dp))
                                    Spacer(Modifier.width(12.dp))
                                    Text(
                                        text = if (label.isOverdue) "Vencida · ${label.text}" else label.text,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (label.isOverdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                            Spacer(Modifier.height(16.dp))
                        }

                        FocoCard(modifier = Modifier.fillMaxWidth()) {
                            Text("DESCRIPCIÓN", style = MaterialTheme.typography.labelMedium)
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = task.description ?: "Sin descripción.",
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (task.description == null) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                            )
                        }
                        if (!state.focusStats.isEmpty) {
                            Spacer(Modifier.height(16.dp))
                            val blocks = state.focusStats.blocks
                            Text(
                                text = "Llevas ${FocusLogic.formatDuration(state.focusStats.totalMs)} en foco" +
                                    if (blocks > 0) " · $blocks ${if (blocks == 1) "bloque" else "bloques"}" else "",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.height(16.dp))
                        Text(
                            text = "Creada el " + Instant.ofEpochMilli(task.createdAt).atZone(ZoneId.systemDefault()).format(createdFormat),
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    // Modo foco: solo para tareas pendientes
                    if (!task.isDone) {
                        FocoButton(
                            text = "Empezar foco",
                            onClick = onStartFocus,
                            style = FocoButtonStyle.Secondary,
                            leadingIcon = Icons.Rounded.Timer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = FocoDimens.ScreenPadding)
                                .padding(top = 8.dp),
                        )
                    }
                    FocoButton(
                        text = if (task.isDone) "Marcar como pendiente" else "MARCAR COMO HECHA",
                        onClick = onToggleDone,
                        style = if (task.isDone) FocoButtonStyle.Secondary else FocoButtonStyle.Primary,
                        containerColor = if (task.isDone) null else MaterialTheme.colorScheme.tertiary,
                        leadingIcon = if (task.isDone) Icons.Rounded.Replay else Icons.Rounded.Check,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = FocoDimens.ScreenPadding)
                            .padding(top = 8.dp, bottom = 16.dp),
                    )
                }
            }
        }

        if (state.showDeleteDialog) {
            AlertDialog(
                onDismissRequest = onDismissDelete,
                title = { Text("¿Borrar la tarea?") },
                text = { Text("Se borrará también de tu cuenta en el resto de dispositivos.") },
                confirmButton = {
                    TextButton(onClick = onConfirmDelete) {
                        Text("Borrar", color = MaterialTheme.colorScheme.error)
                    }
                },
                dismissButton = {
                    TextButton(onClick = onDismissDelete) {
                        Text("Cancelar", color = MaterialTheme.colorScheme.onSurface)
                    }
                },
                containerColor = MaterialTheme.colorScheme.surface,
                shape = MaterialTheme.shapes.large,
            )
        }
    }
}

@Preview(name = "Detalle · claro", showBackground = true)
@Composable
private fun TaskDetailLightPreview() {
    val now = System.currentTimeMillis()
    FocoTheme(darkTheme = false) {
        TaskDetailContent(
            TaskDetailUiState(
                isLoading = false,
                now = now,
                task = Task(
                    id = "1", userId = "u", title = "Entregar la práctica de PAMN",
                    description = "Subir el APK, la memoria en PDF y el enlace al repo.",
                    dueDate = now + 2 * 60 * 60 * 1000, priority = Priority.HIGH, category = "Clase",
                    createdAt = now, updatedAt = now,
                ),
            ),
            {}, {}, {}, {}, {}, {},
        )
    }
}

@Preview(name = "Detalle · oscuro", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun TaskDetailDarkPreview() {
    val now = System.currentTimeMillis()
    FocoTheme(darkTheme = true) {
        TaskDetailContent(
            TaskDetailUiState(
                isLoading = false,
                now = now,
                task = Task(id = "1", userId = "u", title = "Comprar café", createdAt = now, updatedAt = now),
            ),
            {}, {}, {}, {}, {}, {},
        )
    }
}
