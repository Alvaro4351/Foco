package com.pamn.foco.ui.screens.tasklist

import com.pamn.foco.domain.model.Task
import com.pamn.foco.domain.model.TaskStatus
import com.pamn.foco.domain.repository.TaskRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TaskCommandTest {

    // Repositorio en memoria, solo para probar los comandos sin Room ni Firebase
    private class FakeTaskRepository(vararg initial: Task) : TaskRepository {
        val tasks = MutableStateFlow(initial.associateBy { it.id })

        override fun observeTasks(): Flow<List<Task>> = tasks.map { it.values.toList() }
        override fun observeTask(id: String): Flow<Task?> = tasks.map { it[id] }
        override suspend fun upsert(task: Task) { tasks.value += (task.id to task) }
        override suspend fun setDone(id: String, done: Boolean) {
            val task = tasks.value[id] ?: return
            tasks.value += (id to task.copy(status = if (done) TaskStatus.DONE else TaskStatus.PENDING))
        }
        override suspend fun delete(id: String): Task? {
            val task = tasks.value[id]
            tasks.value -= id
            return task
        }
        override suspend fun restore(task: Task) = upsert(task)
        override suspend fun sync(): Result<Unit> = Result.success(Unit)
        override suspend fun hasPendingChanges() = false
        override suspend fun clearLocalData() { tasks.value = emptyMap() }
    }

    private val task = Task(id = "1", userId = "u", title = "Comprar pan", createdAt = 0, updatedAt = 0)

    @Test
    fun `borrar y deshacer deja la tarea como estaba`() = runBlocking {
        val repo = FakeTaskRepository(task)
        val command = DeleteTaskCommand(repo, task.id)

        command.execute()
        assertNull(repo.tasks.value[task.id])

        command.undo()
        assertEquals(task, repo.tasks.value[task.id])
    }

    @Test
    fun `tachar y deshacer vuelve a pendiente`() = runBlocking {
        val repo = FakeTaskRepository(task)
        val command = ToggleDoneCommand(repo, task)

        command.execute()
        assertEquals(TaskStatus.DONE, repo.tasks.value[task.id]?.status)

        command.undo()
        assertEquals(TaskStatus.PENDING, repo.tasks.value[task.id]?.status)
    }
}
