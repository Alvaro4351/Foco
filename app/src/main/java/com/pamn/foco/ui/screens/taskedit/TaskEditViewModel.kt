package com.pamn.foco.ui.screens.taskedit

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.pamn.foco.di.appContainer
import com.pamn.foco.domain.model.AppError
import com.pamn.foco.domain.model.Priority
import com.pamn.foco.domain.model.Task
import com.pamn.foco.domain.repository.AuthRepository
import com.pamn.foco.domain.repository.TaskRepository
import com.pamn.foco.ui.navigation.Routes
import com.pamn.foco.util.DueDateMath
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TaskEditUiState(
    val isEditing: Boolean = false,
    val isLoading: Boolean = false,
    val notFound: Boolean = false,
    val title: String = "",
    val description: String = "",
    val dueDate: Long? = null,
    val priority: Priority = Priority.MEDIUM,
    val category: String = "",
    val titleError: String? = null,
    val dueDateError: String? = null,
    val isSaving: Boolean = false,
    val saved: Boolean = false,
    val error: String? = null,
)

class TaskEditViewModel(
    savedStateHandle: SavedStateHandle,
    private val tasks: TaskRepository,
    private val auth: AuthRepository,
    private val clock: () -> Long = System::currentTimeMillis,
) : ViewModel() {

    // Si la ruta trae id estamos editando; si no, creando
    private val taskId: String? = savedStateHandle[Routes.ARG_TASK_ID]
    private var original: Task? = null

    private val _uiState = MutableStateFlow(TaskEditUiState(isEditing = taskId != null, isLoading = taskId != null))
    val uiState: StateFlow<TaskEditUiState> = _uiState.asStateFlow()

    init {
        if (taskId != null) loadTask(taskId)
    }

    private fun loadTask(id: String) {
        viewModelScope.launch {
            val task = tasks.observeTask(id).first()
            if (task == null) {
                _uiState.update { it.copy(isLoading = false, notFound = true) }
                return@launch
            }
            original = task
            _uiState.update {
                it.copy(
                    isLoading = false,
                    title = task.title,
                    description = task.description.orEmpty(),
                    dueDate = task.dueDate,
                    priority = task.priority,
                    category = task.category.orEmpty(),
                )
            }
        }
    }

    fun onTitleChange(value: String) {
        _uiState.update { it.copy(title = value.take(Task.TITLE_MAX_LENGTH), titleError = null, error = null) }
    }

    fun onDescriptionChange(value: String) {
        _uiState.update { it.copy(description = value) }
    }

    fun onPriorityChange(value: Priority) {
        _uiState.update { it.copy(priority = value) }
    }

    fun onCategoryChange(value: String) {
        _uiState.update { it.copy(category = value) }
    }

    // Al cambiar el día se conserva la hora que ya hubiera
    fun onDatePicked(pickerDateUtc: Long) {
        val time = _uiState.value.dueDate?.let { DueDateMath.timeOf(it) } ?: DueDateMath.DEFAULT_TIME
        setDueDate(DueDateMath.combine(pickerDateUtc, time.hour, time.minute))
    }

    // Si se elige la hora sin haber elegido día, se entiende que es para hoy
    fun onTimePicked(hour: Int, minute: Int) {
        val day = DueDateMath.toPickerDate(_uiState.value.dueDate ?: clock())
        setDueDate(DueDateMath.combine(day, hour, minute))
    }

    fun clearDueDate() = setDueDate(null)

    private fun setDueDate(value: Long?) {
        _uiState.update { it.copy(dueDate = value, dueDateError = null) }
    }

    fun save() {
        val state = _uiState.value
        if (state.isSaving || state.isLoading) return

        val now = clock()
        val titleError = TaskFormValidator.titleError(state.title)
        val dueDateError = TaskFormValidator.dueDateError(state.dueDate, now, isNew = original == null)
        if (titleError != null || dueDateError != null) {
            _uiState.update { it.copy(titleError = titleError, dueDateError = dueDateError) }
            return
        }

        val userId = auth.currentUser?.uid
        if (userId == null) {
            _uiState.update { it.copy(error = AppError.NotAuthenticated.userMessage) }
            return
        }

        val task = original?.copy(
            title = state.title.trim(),
            description = state.description.trim().ifBlank { null },
            dueDate = state.dueDate,
            priority = state.priority,
            category = state.category.trim().ifBlank { null },
        ) ?: Task.new(
            userId = userId,
            title = state.title,
            description = state.description,
            dueDate = state.dueDate,
            priority = state.priority,
            category = state.category,
            now = now,
        )

        _uiState.update { it.copy(isSaving = true, error = null) }
        viewModelScope.launch {
            runCatching { tasks.upsert(task) }
                .onSuccess { _uiState.update { it.copy(isSaving = false, saved = true) } }
                .onFailure { e ->
                    val message = (e as? AppError)?.userMessage ?: AppError.Unknown(e).userMessage
                    _uiState.update { it.copy(isSaving = false, error = message) }
                }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                TaskEditViewModel(
                    savedStateHandle = createSavedStateHandle(),
                    tasks = appContainer.taskRepository,
                    auth = appContainer.authRepository,
                )
            }
        }
    }
}
