package com.pamn.foco.ui.screens.tasklist

import android.content.res.Configuration
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pamn.foco.domain.model.Priority
import com.pamn.foco.domain.model.Task
import com.pamn.foco.domain.model.TaskStatus
import com.pamn.foco.ui.components.EmptyState
import com.pamn.foco.ui.components.FocoButton
import com.pamn.foco.ui.components.FocoHeadline
import com.pamn.foco.ui.components.FocoSegmentedTabs
import com.pamn.foco.ui.components.FocoWordmark
import com.pamn.foco.ui.theme.FocoDimens
import com.pamn.foco.ui.theme.FocoTheme

@Composable
fun TaskListScreen(
    onNewTask: () -> Unit,
    onOpenTask: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenCampus: () -> Unit = {},
    banner: @Composable () -> Unit = {},
    viewModel: TaskListViewModel = viewModel(factory = TaskListViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    // Cada acción (tachar, borrar) manda un mensaje; si se pulsa "Deshacer", se deshace la última
    LaunchedEffect(Unit) {
        viewModel.messages.collect { message ->
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = message,
                actionLabel = "Deshacer",
                duration = SnackbarDuration.Short,
            )
            if (result == SnackbarResult.ActionPerformed) viewModel.undo()
        }
    }

    TaskListContent(
        state = state,
        snackbarHostState = snackbarHostState,
        onSelectTab = viewModel::selectTab,
        onToggleDone = viewModel::toggleDone,
        onDelete = viewModel::delete,
        onStatusFilterChange = viewModel::setStatusFilter,
        onTogglePriorityFilter = viewModel::togglePriorityFilter,
        onSortChange = viewModel::setSort,
        onClearFilters = viewModel::clearFilters,
        onNewTask = onNewTask,
        onOpenTask = onOpenTask,
        onOpenSettings = onOpenSettings,
        onOpenCampus = onOpenCampus,
        banner = banner,
    )
}

@Composable
fun TaskListContent(
    state: TaskListUiState,
    snackbarHostState: SnackbarHostState,
    onSelectTab: (TaskTab) -> Unit,
    onToggleDone: (Task) -> Unit,
    onDelete: (Task) -> Unit,
    onStatusFilterChange: (StatusFilter) -> Unit,
    onTogglePriorityFilter: (Priority) -> Unit,
    onSortChange: (TaskSortStrategy) -> Unit,
    onClearFilters: () -> Unit,
    onNewTask: () -> Unit,
    onOpenTask: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenCampus: () -> Unit = {},
    banner: @Composable () -> Unit = {},
) {
    var showFilters by remember { mutableStateOf(false) }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(modifier = Modifier.fillMaxSize().safeDrawingPadding()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = FocoDimens.ScreenPadding, end = 12.dp, top = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FocoWordmark(logoSize = 34.dp)
                Row {
                    IconButton(onClick = onOpenCampus) {
                        Icon(Icons.Rounded.School, contentDescription = "Campus Virtual")
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Rounded.Settings, contentDescription = "Ajustes")
                    }
                }
            }

            Column(modifier = Modifier.padding(horizontal = FocoDimens.ScreenPadding).padding(top = 20.dp)) {
                FocoHeadline(
                    text = "HOY TOCA.",
                    highlight = "TOCA",
                    style = MaterialTheme.typography.displayMedium,
                    modifier = Modifier.semantics { heading() },
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = summary(state.todayPending),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(20.dp))
                banner() // p. ej. "Foco a medias" (lo pone FocoNavHost)
                FocoSegmentedTabs(
                    options = listOf("Hoy", "Todas"),
                    selectedIndex = state.tab.ordinal,
                    onSelect = { onSelectTab(TaskTab.entries[it]) },
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Orden: ${state.sort.label.lowercase()}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    TextButton(onClick = { showFilters = true }) {
                        Icon(Icons.Rounded.Tune, contentDescription = null, tint = MaterialTheme.colorScheme.onBackground)
                        Text(
                            text = if (state.filter.activeCount > 0) "  Filtros (${state.filter.activeCount})" else "  Filtrar",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                }
            }

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when {
                    state.isLoading -> CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.Center),
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    state.error != null -> EmptyState(
                        title = "Algo ha fallado",
                        message = state.error,
                        modifier = Modifier.align(Alignment.Center),
                    )
                    state.tasks.isEmpty() && state.filter.activeCount > 0 -> EmptyState(
                        title = "Sin resultados",
                        message = "Ninguna tarea cumple los filtros. Prueba a quitarlos.",
                        modifier = Modifier.align(Alignment.Center),
                    )
                    state.tasks.isEmpty() -> EmptyState(
                        title = if (state.tab == TaskTab.TODAY) "Nada para hoy" else "Sin tareas",
                        message = if (state.tab == TaskTab.TODAY) {
                            "Disfruta o adelanta algo de la pestaña Todas."
                        } else {
                            "Pulsa \"Nueva tarea\" y empieza a tachar."
                        },
                        modifier = Modifier.align(Alignment.Center),
                    )
                    else -> LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        // abajo dejamos hueco para que el botón no tape la última tarea
                        contentPadding = PaddingValues(
                            start = FocoDimens.ScreenPadding,
                            end = FocoDimens.ScreenPadding,
                            top = 16.dp,
                            bottom = 120.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        items(state.tasks, key = { it.id }) { task ->
                            SwipeableTaskCard(
                                task = task,
                                now = state.now,
                                onClick = { onOpenTask(task.id) },
                                onToggleDone = { onToggleDone(task) },
                                onDelete = { onDelete(task) },
                                modifier = Modifier.animateItem(),
                            )
                        }
                    }
                }

                FocoButton(
                    text = "Nueva tarea",
                    onClick = onNewTask,
                    leadingIcon = Icons.Rounded.Add,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = FocoDimens.ScreenPadding, bottom = 16.dp),
                )

                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = FocoDimens.ScreenPadding)
                        .padding(bottom = 88.dp),
                ) { data ->
                    Snackbar(
                        snackbarData = data,
                        modifier = Modifier.border(FocoDimens.Border, FocoTheme.colors.border, MaterialTheme.shapes.medium),
                        shape = MaterialTheme.shapes.medium,
                        containerColor = MaterialTheme.colorScheme.onBackground,
                        contentColor = MaterialTheme.colorScheme.background,
                        actionColor = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }

    if (showFilters) {
        FilterSheet(
            filter = state.filter,
            sort = state.sort,
            onStatusChange = onStatusFilterChange,
            onTogglePriority = onTogglePriorityFilter,
            onSortChange = onSortChange,
            onClear = onClearFilters,
            onDismiss = { showFilters = false },
        )
    }
}

private fun summary(pending: Int): String = when (pending) {
    0 -> "Nada pendiente para hoy."
    1 -> "Te queda 1 tarea para hoy."
    else -> "Te quedan $pending tareas para hoy."
}

private fun sampleTasks(now: Long): List<Task> {
    val hour = 60 * 60 * 1000L
    return listOf(
        Task("1", "u", "Entregar práctica de PAMN", dueDate = now + 3 * hour, priority = Priority.HIGH,
            category = "Clase", createdAt = now, updatedAt = now),
        Task("2", "u", "Comprar café", dueDate = now - 2 * hour, priority = Priority.LOW,
            createdAt = now, updatedAt = now),
        Task("3", "u", "Llamar al dentista", dueDate = now + hour, priority = Priority.MEDIUM,
            category = "Personal", status = TaskStatus.DONE, createdAt = now, updatedAt = now),
    )
}

@Preview(name = "Lista · claro", showBackground = true)
@Composable
private fun TaskListLightPreview() {
    val now = System.currentTimeMillis()
    FocoTheme(darkTheme = false) {
        TaskListContent(
            TaskListUiState(isLoading = false, tasks = sampleTasks(now), todayPending = 2, now = now),
            remember { SnackbarHostState() },
            {}, {}, {}, {}, {}, {}, {}, {}, {}, {},
        )
    }
}

@Preview(name = "Lista · oscuro vacía", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun TaskListDarkEmptyPreview() {
    FocoTheme(darkTheme = true) {
        TaskListContent(
            TaskListUiState(isLoading = false),
            remember { SnackbarHostState() },
            {}, {}, {}, {}, {}, {}, {}, {}, {}, {},
        )
    }
}
