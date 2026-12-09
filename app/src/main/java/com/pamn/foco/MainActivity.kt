package com.pamn.foco

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pamn.foco.di.AppContainer
import com.pamn.foco.domain.model.AppError
import com.pamn.foco.domain.model.Priority
import com.pamn.foco.domain.model.Task
import com.pamn.foco.ui.theme.FocoTheme
import kotlinx.coroutines.launch

/*
 * PANTALLA TEMPORAL para probar el backend antes de tener la interfaz.
 * Se sustituirá por la navegación real (login, lista de tareas...).
 * No es código de la entrega: no hace falta revisarlo con detalle.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as FocoApplication).container
        setContent {
            FocoTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    BackendTestScreen(container)
                }
            }
        }
    }
}

private const val TEST_EMAIL = "prueba@foco.app"
private const val TEST_PASSWORD = "foco1234"

private fun Throwable.message(): String = (this as? AppError)?.userMessage ?: toString()

@Composable
private fun BackendTestScreen(container: AppContainer) {
    val scope = rememberCoroutineScope()
    val authFlow = remember { container.authRepository.authState }
    val tasksFlow = remember { container.taskRepository.observeTasks() }
    val user by authFlow.collectAsStateWithLifecycle(initialValue = container.authRepository.currentUser)
    val tasks by tasksFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    var log by remember { mutableStateOf("Listo") }

    Column(
        modifier = Modifier
            .safeDrawingPadding()
            .padding(24.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("Prueba del backend", style = MaterialTheme.typography.headlineSmall)
        Text("Usuario: ${user?.email ?: "sin sesión"}")
        Text("Último resultado: $log", style = MaterialTheme.typography.bodySmall)

        HorizontalDivider()

        Button(modifier = Modifier.fillMaxWidth(), onClick = {
            scope.launch {
                log = container.sessionManager.signUp(TEST_EMAIL, TEST_PASSWORD)
                    .fold({ "Cuenta creada: ${it.email}" }, { it.message() })
            }
        }) { Text("1. Crear cuenta $TEST_EMAIL") }

        OutlinedButton(modifier = Modifier.fillMaxWidth(), onClick = {
            scope.launch {
                log = container.sessionManager.signIn(TEST_EMAIL, TEST_PASSWORD)
                    .fold({ "Sesión iniciada: ${it.email}" }, { it.message() })
            }
        }) { Text("Iniciar sesión (si la cuenta ya existe)") }

        Button(modifier = Modifier.fillMaxWidth(), onClick = {
            val uid = user?.uid
            if (uid == null) {
                log = "Primero inicia sesión"
            } else {
                scope.launch {
                    container.taskRepository.upsert(
                        Task.new(
                            userId = uid,
                            title = "Tarea de prueba ${tasks.size + 1}",
                            priority = Priority.entries.random(),
                            dueDate = System.currentTimeMillis() + 86_400_000L,
                        )
                    )
                    log = "Tarea guardada en Room (pendiente de subir)"
                }
            }
        }) { Text("2. Crear tarea") }

        Button(modifier = Modifier.fillMaxWidth(), onClick = {
            scope.launch {
                log = container.taskRepository.sync()
                    .fold({ "Sincronizado con Firestore" }, { it.message() })
            }
        }) { Text("3. Sincronizar ahora") }

        OutlinedButton(modifier = Modifier.fillMaxWidth(), onClick = {
            scope.launch {
                log = container.sessionManager.signOut()
                    .fold({ "Sesión cerrada y datos locales borrados" }, { it.message() })
            }
        }) { Text("Cerrar sesión") }

        HorizontalDivider()
        Text("Tareas en Room (${tasks.size})", style = MaterialTheme.typography.titleMedium)

        tasks.forEach { task ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = task.isDone,
                    onCheckedChange = { done ->
                        scope.launch { container.taskRepository.setDone(task.id, done) }
                    },
                )
                Text(
                    text = "${task.title} · ${task.priority}",
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = {
                    scope.launch {
                        val deleted = container.taskRepository.delete(task.id)
                        log = "Borrada: ${deleted?.title}"
                    }
                }) { Text("Borrar") }
            }
        }
    }
}