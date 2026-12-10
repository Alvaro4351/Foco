package com.pamn.foco.ui.screens.taskedit

import android.content.res.Configuration
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pamn.foco.domain.model.Priority
import com.pamn.foco.domain.model.Task
import com.pamn.foco.ui.components.EmptyState
import com.pamn.foco.ui.components.FocoButton
import com.pamn.foco.ui.components.FocoButtonStyle
import com.pamn.foco.ui.components.FocoCard
import com.pamn.foco.ui.components.FocoHeadline
import com.pamn.foco.ui.components.FocoSegmentedTabs
import com.pamn.foco.ui.components.FocoSticker
import com.pamn.foco.ui.components.FocoTextField
import com.pamn.foco.ui.theme.FocoDimens
import com.pamn.foco.ui.theme.FocoTheme
import com.pamn.foco.util.DueDateMath
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val SUGGESTED_CATEGORIES = listOf("Clase", "Trabajo", "Personal", "Casa")
private val locale = Locale.forLanguageTag("es-ES")
private val dateFormat = DateTimeFormatter.ofPattern("EEE d MMM", locale)
private val timeFormat = DateTimeFormatter.ofPattern("HH:mm", locale)

@Composable
fun TaskEditScreen(
    onDone: () -> Unit,
    viewModel: TaskEditViewModel = viewModel(factory = TaskEditViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    // Al guardar volvemos a la pantalla anterior
    LaunchedEffect(state.saved) {
        if (state.saved) onDone()
    }

    TaskEditContent(
        state = state,
        onTitleChange = viewModel::onTitleChange,
        onDescriptionChange = viewModel::onDescriptionChange,
        onPriorityChange = viewModel::onPriorityChange,
        onCategoryChange = viewModel::onCategoryChange,
        onDatePicked = viewModel::onDatePicked,
        onTimePicked = viewModel::onTimePicked,
        onClearDueDate = viewModel::clearDueDate,
        onSave = viewModel::save,
        onCancel = onDone,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskEditContent(
    state: TaskEditUiState,
    onTitleChange: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onPriorityChange: (Priority) -> Unit,
    onCategoryChange: (String) -> Unit,
    onDatePicked: (Long) -> Unit,
    onTimePicked: (Int, Int) -> Unit,
    onClearDueDate: () -> Unit,
    onSave: () -> Unit,
    onCancel: () -> Unit,
) {
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(modifier = Modifier.fillMaxSize().safeDrawingPadding()) {
            Row(modifier = Modifier.fillMaxWidth().padding(start = 12.dp, top = 8.dp)) {
                IconButton(onClick = onCancel) {
                    Icon(Icons.Rounded.Close, contentDescription = "Cancelar")
                }
            }

            when {
                state.isLoading -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.onBackground)
                }
                state.notFound -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    EmptyState(title = "No encontrada", message = "Esta tarea se ha borrado.")
                }
                else -> Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = FocoDimens.ScreenPadding)
                        .padding(top = 8.dp, bottom = 16.dp),
                ) {
                    FocoHeadline(
                        text = if (state.isEditing) "EDITAR TAREA." else "NUEVA TAREA.",
                        highlight = if (state.isEditing) "EDITAR" else "NUEVA",
                        style = MaterialTheme.typography.displaySmall,
                    )
                    Spacer(Modifier.height(28.dp))

                    state.error?.let {
                        FocoCard(modifier = Modifier.fillMaxWidth(), containerColor = MaterialTheme.colorScheme.error) {
                            Text(it, style = MaterialTheme.typography.labelLarge)
                        }
                        Spacer(Modifier.height(20.dp))
                    }

                    FocoTextField(
                        value = state.title,
                        onValueChange = onTitleChange,
                        label = "Título",
                        placeholder = "¿Qué tienes que hacer?",
                        error = state.titleError,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                            imeAction = ImeAction.Next,
                        ),
                    )
                    Text(
                        text = "${state.title.length}/${Task.TITLE_MAX_LENGTH}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.End,
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                    )
                    Spacer(Modifier.height(14.dp))

                    FocoTextField(
                        value = state.description,
                        onValueChange = onDescriptionChange,
                        label = "Descripción",
                        placeholder = "Detalles, enlaces, lo que sea…",
                        singleLine = false,
                        minLines = 3,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    )
                    Spacer(Modifier.height(28.dp))

                    SectionTitle("Fecha límite")
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FocoButton(
                            text = state.dueDate?.let { formatDate(it) } ?: "Elegir día",
                            onClick = { showDatePicker = true },
                            style = FocoButtonStyle.Secondary,
                            leadingIcon = Icons.Rounded.CalendarMonth,
                            modifier = Modifier.weight(1f),
                        )
                        FocoButton(
                            text = state.dueDate?.let { formatTime(it) } ?: "Hora",
                            onClick = { showTimePicker = true },
                            style = FocoButtonStyle.Secondary,
                            leadingIcon = Icons.Rounded.Schedule,
                        )
                    }
                    if (state.dueDate != null) {
                        TextButton(onClick = onClearDueDate) {
                            Text("Quitar fecha", color = MaterialTheme.colorScheme.onBackground)
                        }
                    }
                    state.dueDateError?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }
                    Spacer(Modifier.height(28.dp))

                    SectionTitle("Prioridad")
                    // Priority va de LOW a HIGH, así que el índice de la pestaña coincide con ordinal
                    FocoSegmentedTabs(
                        options = listOf("Baja", "Media", "Alta"),
                        selectedIndex = state.priority.ordinal,
                        onSelect = { onPriorityChange(Priority.entries[it]) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(28.dp))

                    FocoTextField(
                        value = state.category,
                        onValueChange = onCategoryChange,
                        label = "Categoría",
                        placeholder = "Opcional",
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SUGGESTED_CATEGORIES.forEach { category ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(role = Role.Button) { onCategoryChange(category) }
                                    .padding(vertical = 8.dp),
                            ) {
                                FocoSticker(
                                    text = category,
                                    // la elegida en rosa; el resto en azul (siempre con texto negro, también en oscuro)
                                    color = if (state.category.equals(category, ignoreCase = true)) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        FocoTheme.colors.blue
                                    },
                                )
                            }
                        }
                    }
                }
            }

            if (!state.isLoading && !state.notFound) {
                FocoButton(
                    text = if (state.isEditing) "GUARDAR CAMBIOS" else "CREAR TAREA",
                    onClick = onSave,
                    loading = state.isSaving,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = FocoDimens.ScreenPadding)
                        .padding(top = 8.dp, bottom = 16.dp),
                )
            }
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = DueDateMath.toPickerDate(state.dueDate ?: System.currentTimeMillis()),
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let(onDatePicked)
                    showDatePicker = false
                }) { Text("Aceptar") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancelar") }
            },
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (showTimePicker) {
        val current = DueDateMath.timeOf(state.dueDate ?: System.currentTimeMillis())
        val timeState = rememberTimePickerState(
            initialHour = current.hour,
            initialMinute = current.minute,
            is24Hour = true,
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    onTimePicked(timeState.hour, timeState.minute)
                    showTimePicker = false
                }) { Text("Aceptar") }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("Cancelar") }
            },
            text = { TimePicker(state = timeState) },
            containerColor = MaterialTheme.colorScheme.surface,
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.padding(bottom = 10.dp),
    )
}

private fun formatDate(millis: Long): String =
    Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).format(dateFormat)
        .replace(".", "")
        .replaceFirstChar { it.titlecase(locale) }

private fun formatTime(millis: Long): String =
    Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).format(timeFormat)

@Preview(name = "Nueva tarea · claro", showBackground = true, heightDp = 1100)
@Composable
private fun TaskEditLightPreview() {
    FocoTheme(darkTheme = false) {
        TaskEditContent(
            TaskEditUiState(title = "Entregar práctica", dueDate = System.currentTimeMillis(), priority = Priority.HIGH, category = "Clase"),
            {}, {}, {}, {}, {}, { _, _ -> }, {}, {}, {},
        )
    }
}

@Preview(name = "Editar · oscuro con error", showBackground = true, heightDp = 1100, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun TaskEditDarkPreview() {
    FocoTheme(darkTheme = true) {
        TaskEditContent(
            TaskEditUiState(isEditing = true, titleError = "Ponle un título a la tarea"),
            {}, {}, {}, {}, {}, { _, _ -> }, {}, {}, {},
        )
    }
}
