package com.pamn.foco.ui.screens.taskdetail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.pamn.foco.di.appContainer
import com.pamn.foco.domain.model.Task
import com.pamn.foco.domain.repository.TaskRepository
import com.pamn.foco.focus.FocusStats
import com.pamn.foco.ui.navigation.Routes
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TaskDetailUiState(
    val isLoading: Boolean = true,
    val task: Task? = null,
    val now: Long = System.currentTimeMillis(),
    val showDeleteDialog: Boolean = false,
    val deleted: Boolean = false,
    /** Tiempo acumulado en modo foco con esta tarea (en este móvil). */
    val focusStats: FocusStats = FocusStats(),
)

class TaskDetailViewModel(
    savedStateHandle: SavedStateHandle,
    private val tasks: TaskRepository,
    focusStats: Flow<Map<String, FocusStats>> = flowOf(emptyMap()),
    private val clock: () -> Long = System::currentTimeMillis,
) : ViewModel() {

    val taskId: String = checkNotNull(savedStateHandle[Routes.ARG_TASK_ID]) { "Falta el id de la tarea" }

    private val dialogs = MutableStateFlow(TaskDetailUiState())

    // La tarea se observa en vivo: si se edita o se marca como hecha, la pantalla se actualiza sola
    val uiState: StateFlow<TaskDetailUiState> =
        combine(tasks.observeTask(taskId), dialogs, focusStats) { task, local, stats ->
            local.copy(isLoading = false, task = task, now = clock(), focusStats = stats[taskId] ?: FocusStats())
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TaskDetailUiState())

    fun toggleDone() {
        val task = uiState.value.task ?: return
        viewModelScope.launch { tasks.setDone(task.id, !task.isDone) }
    }

    fun askDelete() = dialogs.update { it.copy(showDeleteDialog = true) }

    fun dismissDelete() = dialogs.update { it.copy(showDeleteDialog = false) }

    fun confirmDelete() {
        dialogs.update { it.copy(showDeleteDialog = false) }
        viewModelScope.launch {
            tasks.delete(taskId)
            dialogs.update { it.copy(deleted = true) }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val container = appContainer
                TaskDetailViewModel(
                    createSavedStateHandle(),
                    container.taskRepository,
                    focusStats = container.focusStore.stats,
                )
            }
        }
    }
}
