package com.pamn.foco.data.sync

import com.pamn.foco.data.local.TaskEntity
import com.pamn.foco.data.remote.TaskDto

/**
 * Decide qué hacer cuando llega una tarea del servidor y la comparamos con
 * la copia local. Estrategia "last write wins": gana la versión con el
 * updatedAt más reciente.
 *
 * Es una función pura (sin Room ni Firebase) para poder probarla con
 * tests unitarios normales.
 */
object SyncResolver {

    sealed interface Decision {
        /** No la tenemos en local: guardarla. */
        data object InsertRemote : Decision

        /** La del servidor es más nueva: sobrescribir la local. */
        data object OverwriteWithRemote : Decision

        /** La del servidor es más nueva y está borrada: borrar la local. */
        data object DeleteLocal : Decision

        /** La local es más nueva: mantenerla y asegurarse de que se suba. */
        data object KeepLocal : Decision

        /** No hay nada que hacer. */
        data object Skip : Decision
    }

    fun resolve(local: TaskEntity?, remote: TaskDto): Decision = when {
        local == null ->
            if (remote.deleted) Decision.Skip else Decision.InsertRemote

        remote.updatedAt > local.updatedAt ->
            if (remote.deleted) Decision.DeleteLocal else Decision.OverwriteWithRemote

        remote.updatedAt == local.updatedAt -> Decision.Skip

        else -> Decision.KeepLocal
    }
}
