package com.pamn.foco.ui.screens.tasklist

import com.pamn.foco.domain.model.Priority
import com.pamn.foco.domain.model.Task
import com.pamn.foco.domain.model.TaskStatus

// Patrón Strategy: cada forma de ordenar implementa la misma interfaz y la lista
// solo llama a sort(). Para añadir un orden nuevo basta con otra clase, sin tocar la pantalla.
interface TaskSortStrategy {
    val label: String
    fun sort(tasks: List<Task>): List<Task>
}

object SortByDueDate : TaskSortStrategy {
    override val label = "Fecha"
    override fun sort(tasks: List<Task>) = tasks.sortedWith(TaskFilters.defaultOrder)
}

object SortByPriority : TaskSortStrategy {
    override val label = "Prioridad"
    override fun sort(tasks: List<Task>) = tasks.sortedWith(
        compareBy<Task> { it.isDone }
            .thenByDescending { it.priority.ordinal }
            .thenBy(nullsLast<Long>()) { it.dueDate },
    )
}

object SortByNewest : TaskSortStrategy {
    override val label = "Recientes"
    override fun sort(tasks: List<Task>) = tasks.sortedWith(
        compareBy<Task> { it.isDone }.thenByDescending { it.createdAt },
    )
}

val SORT_STRATEGIES: List<TaskSortStrategy> = listOf(SortByDueDate, SortByPriority, SortByNewest)

enum class StatusFilter(val label: String) {
    ALL("Todas"),
    PENDING("Pendientes"),
    DONE("Hechas"),
}

// Filtros de la lista. Un conjunto de prioridades vacío significa "todas".
data class TaskFilter(
    val status: StatusFilter = StatusFilter.ALL,
    val priorities: Set<Priority> = emptySet(),
) {
    val activeCount: Int get() = (if (status != StatusFilter.ALL) 1 else 0) + (if (priorities.isNotEmpty()) 1 else 0)

    fun matches(task: Task): Boolean {
        val statusOk = when (status) {
            StatusFilter.ALL -> true
            StatusFilter.PENDING -> task.status == TaskStatus.PENDING
            StatusFilter.DONE -> task.status == TaskStatus.DONE
        }
        return statusOk && (priorities.isEmpty() || task.priority in priorities)
    }
}
