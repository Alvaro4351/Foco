package com.pamn.foco.data.remote

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import kotlinx.coroutines.tasks.await

/**
 * Acceso a las tareas en Cloud Firestore.
 *
 * Estructura: users/{uid}/tasks/{taskId}. Cada usuario solo puede leer y
 * escribir sus tareas (ver firestore.rules en la raíz del repositorio).
 *
 * .await() convierte las Task de Google Play Services en funciones suspend,
 * así se pueden usar con corrutinas sin callbacks.
 */
class FirestoreTaskDataSource(
    private val firestore: FirebaseFirestore,
) {
    private fun tasksOf(uid: String) =
        firestore.collection(USERS).document(uid).collection(TASKS)

    /**
     * Descarga todas las tareas del usuario desde el servidor (incluidas las
     * marcadas como borradas, para propagar los borrados). Source.SERVER hace
     * que falle si no hay conexión en lugar de devolver la caché de Firestore:
     * nuestra caché es Room.
     */
    suspend fun fetchAll(uid: String): List<TaskDto> =
        tasksOf(uid)
            .get(Source.SERVER)
            .await()
            .toObjects(TaskDto::class.java)

    /** Crea o reemplaza el documento de la tarea. */
    suspend fun upsert(task: TaskDto) {
        tasksOf(task.userId)
            .document(task.id)
            .set(task)
            .await()
    }

    private companion object {
        const val USERS = "users"
        const val TASKS = "tasks"
    }
}
