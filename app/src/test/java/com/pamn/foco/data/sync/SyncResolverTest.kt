package com.pamn.foco.data.sync

import com.pamn.foco.data.local.TaskEntity
import com.pamn.foco.data.remote.TaskDto
import com.pamn.foco.data.sync.SyncResolver.Decision
import com.pamn.foco.domain.model.Priority
import com.pamn.foco.domain.model.TaskStatus
import org.junit.Assert.assertEquals
import org.junit.Test

class SyncResolverTest {

    private fun local(updatedAt: Long) = TaskEntity(
        id = "t1", userId = "u1", title = "Local", description = null, dueDate = null,
        priority = Priority.MEDIUM, category = null, status = TaskStatus.PENDING,
        createdAt = 0L, updatedAt = updatedAt,
    )

    private fun remote(updatedAt: Long, deleted: Boolean = false) = TaskDto(
        id = "t1", userId = "u1", title = "Remota", updatedAt = updatedAt, deleted = deleted,
    )

    @Test
    fun `tarea nueva en el servidor se inserta`() {
        assertEquals(Decision.InsertRemote, SyncResolver.resolve(null, remote(100)))
    }

    @Test
    fun `tarea borrada en el servidor que no tenemos se ignora`() {
        assertEquals(Decision.Skip, SyncResolver.resolve(null, remote(100, deleted = true)))
    }

    @Test
    fun `si la del servidor es mas nueva sobrescribe la local`() {
        assertEquals(Decision.OverwriteWithRemote, SyncResolver.resolve(local(100), remote(200)))
    }

    @Test
    fun `si la del servidor es mas nueva y esta borrada se borra la local`() {
        assertEquals(
            Decision.DeleteLocal,
            SyncResolver.resolve(local(100), remote(200, deleted = true)),
        )
    }

    @Test
    fun `si la local es mas nueva se mantiene`() {
        assertEquals(Decision.KeepLocal, SyncResolver.resolve(local(300), remote(200)))
    }

    @Test
    fun `si tienen la misma version no se hace nada`() {
        assertEquals(Decision.Skip, SyncResolver.resolve(local(200), remote(200)))
    }
}
