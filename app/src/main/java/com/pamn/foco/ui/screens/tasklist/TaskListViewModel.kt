package com.pamn.foco.ui.screens.tasklist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.pamn.foco.di.appContainer
import com.pamn.foco.domain.model.AppError
import com.pamn.foco.domain.model.Task
import com.pamn.foco.domain.repository.TaskRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class TaskTab { TODAY, ALL }

data class TaskListUiState(
    val isLoading: Boolean = true,
    val tab: TaskTab = TaskTab.TODAY,
    val tasks: List<Task> = emptyList(),
    val todayPending: Int = 0,
    val now: Long = System.currentTimeMillis(),
    val error: String? = null,
)

class TaskListViewModel(
    private val repository: TaskRepository,
    private val clock: () -> Long = System::currentTimeMillis,
) : ViewModel() {

    private val selectedTab = MutableStateFlow(TaskTab.TODAY)

    // Cada vez que cambia algo en Room o se cambia de pestaña se recalcula la lista
    val uiState: StateFlow<TaskListUiState> =
        combine(repository.observeTasks(), selectedTab) { tasks, tab ->
            val now = clock()
            val today = tasks.filter { TaskFilters.isForToday(it, now) }
            val visible = if (tab == TaskTab.TODAY) today else tasks
            TaskListUiState(
                isLoading = false,
                tab = tab,
                tasks = visible.sortedWith(TaskFilters.defaultOrder),
                todayPending = today.count { !it.isDone },
                now = now,
            )
        }
            .catch { e ->
                val message = (e as? AppError)?.userMessage ?: AppError.Unknown(e).userMessage
                emit(TaskListUiState(isLoading = false, tab = selectedTab.value, error = message))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TaskListUiState())

    fun selectTab(tab: TaskTab) {
        selectedTab.value = tab
    }

    fun toggleDone(task: Task) {
        viewModelScope.launch { repository.setDone(task.id, !task.isDone) }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer { TaskListViewModel(appContainer.taskRepository) }
        }
    }
}
