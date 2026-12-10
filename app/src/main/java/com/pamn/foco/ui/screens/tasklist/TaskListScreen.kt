package com.pamn.foco.ui.screens.tasklist

import android.content.res.Configuration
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
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.pamn.foco.ui.components.TaskCard
import com.pamn.foco.ui.theme.FocoDimens
import com.pamn.foco.ui.theme.FocoTheme

@Composable
fun TaskListScreen(
    onNewTask: () -> Unit,
    onOpenTask: (String) -> Unit,
    onOpenSettings: () -> Unit,
    viewModel: TaskListViewModel = viewModel(factory = TaskListViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    TaskListContent(
        state = state,
        onSelectTab = viewModel::selectTab,
        onToggleDone = viewModel::toggleDone,
        onNewTask = onNewTask,
        onOpenTask = onOpenTask,
        onOpenSettings = onOpenSettings,
    )
}

@Composable
fun TaskListContent(
    state: TaskListUiState,
    onSelectTab: (TaskTab) -> Unit,
    onToggleDone: (Task) -> Unit,
    onNewTask: () -> Unit,
    onOpenTask: (String) -> Unit,
    onOpenSettings: () -> Unit,
) {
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
                IconButton(onClick = onOpenSettings) {
                    Icon(Icons.Rounded.Settings, contentDescription = "Ajustes")
                }
            }

            Column(modifier = Modifier.padding(horizontal = FocoDimens.ScreenPadding).padding(top = 20.dp)) {
                FocoHeadline(
                    text = "HOY TOCA.",
                    highlight = "TOCA",
                    style = MaterialTheme.typography.displayMedium,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = summary(state.todayPending),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(20.dp))
                FocoSegmentedTabs(
                    options = listOf("Hoy", "Todas"),
                    selectedIndex = state.tab.ordinal,
                    onSelect = { onSelectTab(TaskTab.entries[it]) },
                    modifier = Modifier.fillMaxWidth(),
                )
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
                            top = 24.dp,
                            bottom = 120.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        items(state.tasks, key = { it.id }) { task ->
                            TaskCard(
                                task = task,
                                now = state.now,
                                onClick = { onOpenTask(task.id) },
                                onToggleDone = { onToggleDone(task) },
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
            }
        }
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
            {}, {}, {}, {}, {},
        )
    }
}

@Preview(name = "Lista · oscuro vacía", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun TaskListDarkEmptyPreview() {
    FocoTheme(darkTheme = true) {
        TaskListContent(TaskListUiState(isLoading = false), {}, {}, {}, {}, {})
    }
}
