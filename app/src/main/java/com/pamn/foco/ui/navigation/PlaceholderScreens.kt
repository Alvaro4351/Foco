package com.pamn.foco.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pamn.foco.di.appContainer
import com.pamn.foco.domain.model.AppError
import com.pamn.foco.domain.model.Priority
import com.pamn.foco.domain.model.Task
import com.pamn.foco.ui.components.FocoButton
import com.pamn.foco.ui.components.FocoButtonStyle
import com.pamn.foco.ui.components.FocoCard
import com.pamn.foco.ui.components.FocoHeadline
import com.pamn.foco.ui.components.FocoSticker
import com.pamn.foco.ui.theme.FocoDimens
import kotlinx.coroutines.launch

/*
 * PANTALLAS PROVISIONALES.
 *
 * Sirven para probar la navegación y el flujo de sesión mientras se hacen
 * las pantallas de verdad. Cada una indica su issue. Cuando una pantalla
 * real esté lista, se cambia su línea en FocoNavHost y se borra aquí su
 * placeholder. Al final este archivo tiene que desaparecer.
 *
 * Llaman al AppContainer directamente para ir rápido; las pantallas reales
 * lo harán a través de su ViewModel.
 */

private const val TEST_EMAIL = "prueba@foco.app"
private const val TEST_PASSWORD = "foco1234"

private fun Throwable.userText(): String = (this as? AppError)?.userMessage ?: (message ?: toString())

@Composable
private fun PlaceholderScaffold(
    title: String,
    issue: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(FocoDimens.ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        FocoSticker(text = "Provisional · $issue", color = MaterialTheme.colorScheme.secondary)
        FocoHeadline(text = title, style = MaterialTheme.typography.displaySmall)
        content()
    }
}

@Composable
private fun Message(text: String?) {
    if (text != null) {
        Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onBackground)
    }
}

// ---------------------------------------------------------------- Login

@Composable
internal fun LoginPlaceholder(onGoToRegister: () -> Unit) {
    val container = LocalContext.current.appContainer
    val scope = rememberCoroutineScope()
    var loading by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }

    PlaceholderScaffold(title = "LOGIN", issue = "#14") {
        Message(message)
        FocoButton(
            text = "Entrar con $TEST_EMAIL",
            loading = loading,
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                scope.launch {
                    loading = true
                    container.sessionManager.signIn(TEST_EMAIL, TEST_PASSWORD)
                        .onFailure { message = it.userText() }
                    // Si va bien, FocoNavHost lleva a la lista solo.
                    loading = false
                }
            },
        )
        FocoButton(
            text = "Ir a registro",
            style = FocoButtonStyle.Secondary,
            modifier = Modifier.fillMaxWidth(),
            onClick = onGoToRegister,
        )
    }
}

@Composable
internal fun RegisterPlaceholder(onBack: () -> Unit) {
    val container = LocalContext.current.appContainer
    val scope = rememberCoroutineScope()
    var loading by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }

    PlaceholderScaffold(title = "REGISTRO", issue = "#14") {
        Message(message)
        FocoButton(
            text = "Crear cuenta $TEST_EMAIL",
            loading = loading,
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                scope.launch {
                    loading = true
                    container.sessionManager.signUp(TEST_EMAIL, TEST_PASSWORD)
                        .onFailure { message = it.userText() }
                    loading = false
                }
            },
        )
        FocoButton(
            text = "Volver",
            style = FocoButtonStyle.Secondary,
            leadingIcon = Icons.AutoMirrored.Rounded.ArrowBack,
            modifier = Modifier.fillMaxWidth(),
            onClick = onBack,
        )
    }
}

// ---------------------------------------------------------------- Tareas

@Composable
internal fun TaskListPlaceholder(
    onNewTask: () -> Unit,
    onOpenTask: (String) -> Unit,
    onOpenSettings: () -> Unit,
) {
    val container = LocalContext.current.appContainer
    val tasksFlow = remember { container.taskRepository.observeTasks() }
    val tasks by tasksFlow.collectAsStateWithLifecycle(initialValue = emptyList())

    PlaceholderScaffold(title = "TAREAS", issue = "#11") {
        FocoButton(
            text = "Nueva tarea",
            leadingIcon = Icons.Rounded.Add,
            modifier = Modifier.fillMaxWidth(),
            onClick = onNewTask,
        )
        FocoButton(
            text = "Ajustes",
            style = FocoButtonStyle.Secondary,
            modifier = Modifier.fillMaxWidth(),
            onClick = onOpenSettings,
        )
        if (tasks.isEmpty()) {
            Message("No hay tareas. Crea una con \"Nueva tarea\".")
        }
        tasks.forEach { task ->
            FocoCard(modifier = Modifier.fillMaxWidth(), onClick = { onOpenTask(task.id) }) {
                Text(task.title, style = MaterialTheme.typography.titleMedium)
                Text(
                    if (task.isDone) "Hecha" else "Pendiente",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
internal fun TaskDetailPlaceholder(
    taskId: String,
    onEdit: () -> Unit,
    onBack: () -> Unit,
) {
    val container = LocalContext.current.appContainer
    val taskFlow = remember(taskId) { container.taskRepository.observeTask(taskId) }
    val task by taskFlow.collectAsStateWithLifecycle(initialValue = null)

    PlaceholderScaffold(title = "DETALLE", issue = "#13") {
        Message(task?.title ?: "Cargando o tarea inexistente…")
        Message("id: $taskId")
        FocoButton(text = "Editar", modifier = Modifier.fillMaxWidth(), onClick = onEdit)
        FocoButton(
            text = "Volver",
            style = FocoButtonStyle.Secondary,
            leadingIcon = Icons.AutoMirrored.Rounded.ArrowBack,
            modifier = Modifier.fillMaxWidth(),
            onClick = onBack,
        )
    }
}

@Composable
internal fun TaskEditPlaceholder(
    taskId: String?,
    onDone: () -> Unit,
) {
    val container = LocalContext.current.appContainer
    val scope = rememberCoroutineScope()

    PlaceholderScaffold(title = if (taskId == null) "NUEVA TAREA" else "EDITAR", issue = "#12") {
        Message(if (taskId == null) "Modo crear" else "Modo editar · id: $taskId")
        if (taskId == null) {
            FocoButton(
                text = "Guardar tarea de ejemplo",
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    val uid = container.authRepository.currentUser?.uid ?: return@FocoButton
                    scope.launch {
                        container.taskRepository.upsert(
                            Task.new(
                                userId = uid,
                                title = "Tarea de prueba ${System.currentTimeMillis() % 1000}",
                                priority = Priority.HIGH,
                            ),
                        )
                        onDone()
                    }
                },
            )
        }
        FocoButton(
            text = "Cancelar",
            style = FocoButtonStyle.Secondary,
            modifier = Modifier.fillMaxWidth(),
            onClick = onDone,
        )
    }
}

// ---------------------------------------------------------------- Ajustes

@Composable
internal fun SettingsPlaceholder(onBack: () -> Unit) {
    val container = LocalContext.current.appContainer
    val scope = rememberCoroutineScope()
    var loading by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var askForce by remember { mutableStateOf(false) }

    fun signOut(force: Boolean) {
        scope.launch {
            loading = true
            container.sessionManager.signOut(force)
                .onFailure {
                    message = it.userText()
                    askForce = it is AppError.UnsyncedChanges
                }
            // Si va bien, FocoNavHost vuelve al login solo.
            loading = false
        }
    }

    PlaceholderScaffold(title = "AJUSTES", issue = "#14") {
        Message("Sesión: ${container.authRepository.currentUser?.email}")
        Message(message)
        FocoButton(
            text = if (askForce) "Cerrar sesión igualmente" else "Cerrar sesión",
            loading = loading,
            containerColor = if (askForce) MaterialTheme.colorScheme.error else null,
            modifier = Modifier.fillMaxWidth(),
            onClick = { signOut(force = askForce) },
        )
        FocoButton(
            text = "Volver",
            style = FocoButtonStyle.Secondary,
            leadingIcon = Icons.AutoMirrored.Rounded.ArrowBack,
            modifier = Modifier.fillMaxWidth(),
            onClick = onBack,
        )
    }
}
