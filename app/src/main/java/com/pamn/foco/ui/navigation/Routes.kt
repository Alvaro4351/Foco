package com.pamn.foco.ui.navigation

/**
 * Rutas de la app. Cada pantalla tiene una ruta (como una URL) y las que
 * necesitan datos los reciben como argumento en la propia ruta.
 *
 * Para navegar, usad siempre las funciones de aquí (por ejemplo,
 * Routes.taskDetail(id)) en vez de escribir el texto a mano.
 */
object Routes {
    const val LOGIN = "login"
    const val REGISTER = "register"
    const val TASKS = "tasks"
    const val SETTINGS = "settings"
    const val CAMPUS = "campus"

    /** Argumento con el id de la tarea en Detalle y en Crear/Editar. */
    const val ARG_TASK_ID = "taskId"

    /** Detalle de una tarea: el id es obligatorio. */
    const val TASK_DETAIL = "task/{$ARG_TASK_ID}"

    /** Crear (sin id) o editar (con id) una tarea. El id es opcional. */
    const val TASK_EDIT = "edit-task?$ARG_TASK_ID={$ARG_TASK_ID}"

    /** Enlace que usan las notificaciones para abrir el detalle de una tarea. */
    const val TASK_DETAIL_DEEP_LINK = "foco://task/{$ARG_TASK_ID}"

    /** Modo foco de una tarea (pantalla completa). */
    const val FOCUS = "focus/{$ARG_TASK_ID}"

    /** Enlace del aviso "Retoma: …" y del fin de bloque: abre el modo foco. */
    const val FOCUS_DEEP_LINK = "foco://focus/{$ARG_TASK_ID}"

    /** Rutas a las que se puede entrar sin sesión iniciada. */
    val authRoutes = setOf(LOGIN, REGISTER)

    fun taskDetail(taskId: String) = "task/$taskId"

    fun taskDeepLink(taskId: String) = "foco://task/$taskId"

    fun focus(taskId: String) = "focus/$taskId"

    fun focusDeepLink(taskId: String) = "foco://focus/$taskId"

    /** Sin id abre el formulario vacío para crear; con id, para editar esa tarea. */
    fun taskEdit(taskId: String? = null) =
        if (taskId == null) "edit-task" else "edit-task?$ARG_TASK_ID=$taskId"
}
