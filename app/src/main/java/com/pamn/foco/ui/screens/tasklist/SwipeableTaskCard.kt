package com.pamn.foco.ui.screens.tasklist

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.pamn.foco.domain.model.Task
import com.pamn.foco.ui.components.TaskCard
import com.pamn.foco.ui.theme.FocoTheme

// Tarjeta de la lista que se puede deslizar:
//  - hacia la derecha la marca como hecha (o pendiente) y vuelve a su sitio
//  - hacia la izquierda la borra (el snackbar permite deshacer)
// Deslizar no lo puede hacer TalkBack, así que las dos acciones también van como acciones de accesibilidad.
@Composable
fun SwipeableTaskCard(
    task: Task,
    now: Long,
    onClick: () -> Unit,
    onToggleDone: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state = rememberSwipeToDismissBoxState()

    LaunchedEffect(state.currentValue) {
        when (state.currentValue) {
            SwipeToDismissBoxValue.StartToEnd -> {
                onToggleDone()
                state.reset()
            }
            SwipeToDismissBoxValue.EndToStart -> onDelete()
            SwipeToDismissBoxValue.Settled -> Unit
        }
    }

    SwipeToDismissBox(
        state = state,
        modifier = modifier,
        backgroundContent = { SwipeBackground(direction = state.dismissDirection, isDone = task.isDone) },
    ) {
        TaskCard(
            task = task,
            now = now,
            onClick = onClick,
            onToggleDone = onToggleDone,
            modifier = Modifier.semantics {
                customActions = listOf(
                    CustomAccessibilityAction(if (task.isDone) "Marcar como pendiente" else "Marcar como hecha") {
                        onToggleDone()
                        true
                    },
                    CustomAccessibilityAction("Borrar tarea") {
                        onDelete()
                        true
                    },
                )
            },
        )
    }
}

@Composable
private fun SwipeBackground(direction: SwipeToDismissBoxValue, isDone: Boolean) {
    val (color, alignment) = when (direction) {
        SwipeToDismissBoxValue.StartToEnd -> MaterialTheme.colorScheme.tertiary to Alignment.CenterStart
        SwipeToDismissBoxValue.EndToStart -> MaterialTheme.colorScheme.error to Alignment.CenterEnd
        SwipeToDismissBoxValue.Settled -> Color.Transparent to Alignment.Center
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(MaterialTheme.shapes.medium)
            .background(color)
            .padding(horizontal = 24.dp),
        contentAlignment = alignment,
    ) {
        if (direction == SwipeToDismissBoxValue.Settled) return@Box
        val isDelete = direction == SwipeToDismissBoxValue.EndToStart
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            Icon(
                imageVector = when {
                    isDelete -> Icons.Rounded.DeleteOutline
                    isDone -> Icons.Rounded.Replay
                    else -> Icons.Rounded.Check
                },
                contentDescription = null,
                tint = FocoTheme.colors.onAccent,
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = when {
                    isDelete -> "BORRAR"
                    isDone -> "PENDIENTE"
                    else -> "HECHA"
                },
                style = MaterialTheme.typography.labelLarge,
                color = FocoTheme.colors.onAccent,
            )
        }
    }
}
