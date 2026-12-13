package com.pamn.foco.ui.screens.focus

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pamn.foco.di.appContainer
import com.pamn.foco.ui.components.FocoCard
import com.pamn.foco.ui.theme.FocoTheme
import kotlinx.coroutines.flow.first

/**
 * Aviso en la lista cuando hay un foco a medias (por ejemplo, si Android cerró la app
 * o saliste sin terminar): "Foco a medias en X · Continuar". Si no hay ninguno, no ocupa sitio.
 */
@Composable
fun ActiveFocusBanner(onContinue: (taskId: String) -> Unit) {
    val container = LocalContext.current.appContainer
    val session by container.focusStore.active.collectAsStateWithLifecycle()
    val current = session ?: return

    val title by produceState<String?>(initialValue = null, current.taskId) {
        val task = container.taskRepository.observeTask(current.taskId).first()
        value = task?.takeIf { !it.isDone }?.title
    }
    val taskTitle = title ?: return

    FocoCard(
        modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
        containerColor = MaterialTheme.colorScheme.secondary,
        onClick = { onContinue(current.taskId) },
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Timer, contentDescription = null, tint = FocoTheme.colors.onAccent)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Foco a medias", style = MaterialTheme.typography.labelMedium)
                Text(taskTitle, style = MaterialTheme.typography.titleMedium, maxLines = 1)
            }
            Text("Continuar", style = MaterialTheme.typography.labelLarge)
        }
    }
}
