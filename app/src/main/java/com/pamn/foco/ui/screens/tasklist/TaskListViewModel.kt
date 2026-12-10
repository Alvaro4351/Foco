package com.pamn.foco.ui.screens.tasklist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.pamn.foco.di.appContainer
import com.pamn.foco.domain.model.AppError
import com.pamn.foco.domain.model.Priority
import com.pamn.foco.domain.model.Task
import com.pamn.foco.domain.repository.TaskRepository
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class TaskTab { TODAY, ALL }

data class TaskListUiState(
    val isLoading: Boolean = true,
    val tab: TaskTab = TaskTab.TODAY,
    val tasks: List<Task> = emptyList(),
    val todayPending: Int = 0,
    val filter: TaskFilter = TaskFilter(),
    val sort: TaskSortStrategy = SortByDueDate,
    val now: Long = System.currentTimeMillis(),
    val error: String? = null,
)

class TaskListViewModel(
    private val repository: TaskRepository,
    private val clock: () -> Long = System::currentTimeMillis,
) : ViewModel() {

    private val selectedTab = MutableStateFlow(TaskTab.TODAY)
    private val filter = MutableStateFlow(TaskFilter())
    private val sort = MutableStateFlow<TaskSortStrategy>(SortByDueDate)

    // Mensajes para el snackbar ("Tarea borrada · Deshacer"). Channel para que cada uno se muestre una vez
    private val _messages = Channel<String>(Channel.BUFFERED)
    val messages: Flow<String> = _messages.receiveAsFlow()
    private var lastCommand: TaskCommand? = null

    // Cada vez que cambia algo en Room, la pestaña, los filtros o el orden, se recalcula la lista
    val uiState: StateFlow<TaskListUiState> =
        combine(repository.observeTasks(), selectedTab, filter, sort) { tasks, tab, currentFilter, currentSort ->
            val now = clock()
            val today = tasks.filter { TaskFilters.isForToday(it, now) }
            val visible = (if (tab == TaskTab.TODAY) today else tasks).filter(currentFilter::matches)
            TaskListUiState(
                isLoading = false,
                tab = tab,
                tasks = currentSort.sort(visible),
                todayPending = today.count { !it.isDone },
                filter = currentFilter,
                sort = currentSort,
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

    fun setStatusFilter(status: StatusFilter) = filter.update { it.copy(status = status) }

    fun togglePriorityFilter(priority: Priority) = filter.update {
        val current = it.priorities
        it.copy(priorities = if (priority in current) current - priority else current + priority)
    }

    fun setSort(strategy: TaskSortStrategy) {
        sort.value = strategy
    }

    fun clearFilters() {
        filter.value = TaskFilter()
        sort.value = SortByDueDate
    }

    fun toggleDone(task: Task) = run(ToggleDoneCommand(repository, task))

    fun delete(task: Task) = run(DeleteTaskCommand(repository, task.id))

    fun undo() {
        val command = lastCommand ?: return
        lastCommand = null
        viewModelScope.launch { command.undo() }
    }

    private fun run(command: TaskCommand) {
        viewModelScope.launch {
            command.execute()
            lastCommand = command
            _messages.send(command.message)
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer { TaskListViewModel(appContainer.taskRepository) }
        }
    }
}
