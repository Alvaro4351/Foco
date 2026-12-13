package com.pamn.foco.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pamn.foco.domain.model.Priority
import com.pamn.foco.domain.model.Task
import com.pamn.foco.ui.theme.Amarillo
import com.pamn.foco.ui.theme.Menta
import com.pamn.foco.ui.theme.Rosa
import com.pamn.foco.ui.theme.FocoDimens
import com.pamn.foco.ui.theme.FocoTheme
import com.pamn.foco.util.DueDateFormatter

fun Priority.label(): String = when (this) {
    Priority.HIGH -> "Alta"
    Priority.MEDIUM -> "Media"
    Priority.LOW -> "Baja"
}

// Los colores de prioridad son los mismos en los dos modos (siempre con texto negro):
// en oscuro el primario es dorado y se confundiría con el amarillo de "Media"
@Composable
fun Priority.color(): Color = when (this) {
    Priority.HIGH -> Rosa
    Priority.MEDIUM -> Amarillo
    Priority.LOW -> Menta
}

// Tarjeta de una tarea en la lista. Pulsarla abre el detalle; la casilla la marca como hecha.
@Composable
fun TaskCard(
    task: Task,
    now: Long,
    onClick: () -> Unit,
    onToggleDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    FocoCard(
        modifier = modifier.fillMaxWidth(),
        onClick = onClick,
        contentPadding = PaddingValues(start = 6.dp, end = 16.dp, top = 12.dp, bottom = 14.dp),
    ) {
        Row(verticalAlignment = Alignment.Top) {
            FocoCheckbox(
                checked = task.isDone,
                onCheckedChange = { onToggleDone() },
                contentDescription = if (task.isDone) "Marcar como pendiente" else "Marcar como hecha",
            )
            Spacer(Modifier.width(6.dp))
            Column(
                modifier = Modifier
                    .weight(1f)
                    .alpha(if (task.isDone) 0.55f else 1f),
            ) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleMedium,
                    textDecoration = if (task.isDone) TextDecoration.LineThrough else null,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                task.dueDate?.let { due ->
                    val label = DueDateFormatter.format(due, now = now, isDone = task.isDone)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (label.isOverdue) "Vencida · ${label.text}" else label.text,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = if (label.isOverdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FocoSticker(text = task.priority.label(), color = task.priority.color())
                    task.category?.let { FocoSticker(text = it, color = FocoTheme.colors.blue) }
                }
            }
        }
    }
}

// Casilla cuadrada con el estilo de la app. La zona pulsable es de 48 dp aunque se vea más pequeña.
@Composable
fun FocoCheckbox(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(8.dp)
    Box(
        modifier = modifier
            .size(48.dp)
            .toggleable(value = checked, role = Role.Checkbox, onValueChange = onCheckedChange)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .background(
                    if (checked) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.surface,
                    shape,
                )
                .border(FocoDimens.Border, FocoTheme.colors.border, shape),
            contentAlignment = Alignment.Center,
        ) {
            if (checked) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = FocoTheme.colors.onAccent,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}
