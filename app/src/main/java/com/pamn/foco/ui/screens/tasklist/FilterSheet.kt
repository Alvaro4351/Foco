package com.pamn.foco.ui.screens.tasklist

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.pamn.foco.domain.model.Priority
import com.pamn.foco.ui.components.FocoButton
import com.pamn.foco.ui.components.FocoButtonStyle
import com.pamn.foco.ui.components.FocoSegmentedTabs
import com.pamn.foco.ui.components.FocoSticker
import com.pamn.foco.ui.components.color
import com.pamn.foco.ui.components.label
import com.pamn.foco.ui.theme.FocoDimens

// Hoja que sube desde abajo con los filtros (estado y prioridad) y el orden de la lista
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FilterSheet(
    filter: TaskFilter,
    sort: TaskSortStrategy,
    onStatusChange: (StatusFilter) -> Unit,
    onTogglePriority: (Priority) -> Unit,
    onSortChange: (TaskSortStrategy) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.background,
        shape = RoundedCornerShape(topStart = FocoDimens.RadiusLarge, topEnd = FocoDimens.RadiusLarge),
    ) {
        Column(
            modifier = Modifier
                .navigationBarsPadding()
                .padding(horizontal = FocoDimens.ScreenPadding)
                .padding(bottom = 16.dp),
        ) {
            Text(
                text = "FILTRAR Y ORDENAR",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(Modifier.height(24.dp))

            SheetTitle("Estado")
            FocoSegmentedTabs(
                options = StatusFilter.entries.map { it.label },
                selectedIndex = filter.status.ordinal,
                onSelect = { onStatusChange(StatusFilter.entries[it]) },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(24.dp))

            SheetTitle("Prioridad")
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                // De alta a baja, que es como se piensa
                Priority.entries.reversed().forEach { priority ->
                    val selected = priority in filter.priorities
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .toggleable(value = selected, role = Role.Checkbox) { onTogglePriority(priority) }
                            .padding(vertical = 8.dp)
                            // las no elegidas se ven apagadas, salvo si no hay ninguna elegida (= todas)
                            .alpha(if (selected || filter.priorities.isEmpty()) 1f else 0.4f),
                    ) {
                        FocoSticker(text = priority.label(), color = priority.color())
                    }
                }
            }
            Spacer(Modifier.height(24.dp))

            SheetTitle("Ordenar por")
            FocoSegmentedTabs(
                options = SORT_STRATEGIES.map { it.label },
                selectedIndex = SORT_STRATEGIES.indexOf(sort).coerceAtLeast(0),
                onSelect = { onSortChange(SORT_STRATEGIES[it]) },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(32.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                FocoButton(
                    text = "Quitar filtros",
                    onClick = onClear,
                    style = FocoButtonStyle.Secondary,
                    modifier = Modifier.weight(1f),
                )
                FocoButton(
                    text = "LISTO",
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun SheetTitle(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.padding(bottom = 10.dp),
    )
}
