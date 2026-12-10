package com.pamn.foco.ui.screens.tasklist

import com.pamn.foco.domain.model.Task
import com.pamn.foco.domain.repository.TaskRepository

// Patrón Command: cada acción sobre una tarea sabe hacerse y deshacerse.
// Así el botón "Deshacer" del snackbar funciona igual para borrar que para tachar,
// sin que la lista tenga que saber qué acción fue la última.
interface TaskCommand {
    val message: String
    suspend fun execute()
    suspend fun undo()
}

class DeleteTaskCommand(
    private val repository: TaskRepository,
    private val taskId: String,
) : TaskCommand {

    override val message = "Tarea borrada"

    // delete() devuelve cómo estaba la tarea, y con eso se puede restaurar
    private var deleted: Task? = null

    override suspend fun execute() {
        deleted = repository.delete(taskId)
    }

    override suspend fun undo() {
        deleted?.let { repository.restore(it) }
    }
}

class ToggleDoneCommand(
    private val repository: TaskRepository,
    private val task: Task,
) : TaskCommand {

    override val message = if (task.isDone) "Tarea pendiente otra vez" else "¡Tachada!"

    override suspend fun execute() {
        repository.setDone(task.id, !task.isDone)
    }

    override suspend fun undo() {
        repository.setDone(task.id, task.isDone)
    }
}
