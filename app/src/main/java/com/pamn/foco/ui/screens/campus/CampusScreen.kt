package com.pamn.foco.ui.screens.campus

import android.content.res.Configuration
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pamn.foco.ui.components.FocoButton
import com.pamn.foco.ui.components.FocoButtonStyle
import com.pamn.foco.ui.components.FocoCard
import com.pamn.foco.ui.components.FocoHeadline
import com.pamn.foco.ui.components.FocoLink
import com.pamn.foco.ui.components.FocoSticker
import com.pamn.foco.ui.components.FocoTextField
import com.pamn.foco.ui.theme.FocoDimens
import com.pamn.foco.ui.theme.FocoTheme
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun CampusScreen(
    onBack: () -> Unit,
    viewModel: CampusViewModel = viewModel(factory = CampusViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    CampusContent(
        state = state,
        onBack = onBack,
        onUrlChange = viewModel::onUrlChange,
        onConnect = viewModel::connect,
        onImportNow = viewModel::importNow,
        onDisconnect = viewModel::disconnect,
        onOpenIntro = viewModel::openIntro,
    )

    if (state.showIntro) {
        CampusIntroDialog(onClose = viewModel::closeIntro)
    }
}

@Composable
fun CampusContent(
    state: CampusUiState,
    onBack: () -> Unit,
    onUrlChange: (String) -> Unit,
    onConnect: () -> Unit,
    onImportNow: () -> Unit,
    onDisconnect: () -> Unit,
    onOpenIntro: () -> Unit,
) {
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = FocoDimens.ScreenPadding)
                .padding(top = 8.dp, bottom = 24.dp),
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Volver")
            }
            Spacer(Modifier.height(12.dp))
            FocoSticker(text = "AUTOMÁTICO", color = MaterialTheme.colorScheme.secondary, rotation = -3f)
            Spacer(Modifier.height(12.dp))
            FocoHeadline(text = "CAMPUS VIRTUAL.", highlight = "CAMPUS", style = MaterialTheme.typography.displaySmall)
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Tus entregas y exámenes de la uni, directos a tu lista.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(24.dp))

            state.message?.let {
                MessageCard(text = it, isError = state.isError)
                Spacer(Modifier.height(20.dp))
            }

            when {
                state.isLoading -> Box(Modifier.fillMaxWidth().padding(top = 32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.onBackground)
                }
                state.connected -> ConnectedSection(state, onImportNow, onDisconnect)
                else -> ConnectSection(state, onUrlChange, onConnect)
            }

            Spacer(Modifier.height(20.dp))
            FocoLink(
                text = "¿Cómo funciona?",
                onClick = onOpenIntro,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
        }
    }
}

@Composable
private fun ConnectSection(
    state: CampusUiState,
    onUrlChange: (String) -> Unit,
    onConnect: () -> Unit,
) {
    FocoCard(modifier = Modifier.fillMaxWidth()) {
        Text("CÓMO CONSEGUIR TU URL", style = MaterialTheme.typography.labelMedium)
        Spacer(Modifier.height(10.dp))
        listOf(
            "Entra en el Campus Virtual y abre Calendario → Exportar calendario.",
            "Elige «Todos los eventos» y el periodo de eventos recientes y próximos.",
            "Pulsa «Obtener URL del calendario», luego «Copiar URL», y pégala aquí.",
        ).forEachIndexed { index, step ->
            Text(
                text = "${index + 1}. $step",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(bottom = 6.dp),
            )
        }
    }

    Spacer(Modifier.height(20.dp))
    FocoTextField(
        value = state.url,
        onValueChange = onUrlChange,
        label = "URL del calendario",
        placeholder = "https://…/calendar/export_execute.php?…",
        error = state.urlError,
        enabled = !state.isBusy,
        leadingIcon = Icons.Rounded.Link,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onConnect() }),
    )
    Spacer(Modifier.height(20.dp))
    FocoButton(
        text = if (state.isImporting) "Importando tareas…" else "Conectar",
        onClick = onConnect,
        loading = state.isBusy,
        trailingIcon = Icons.AutoMirrored.Rounded.ArrowForward,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun ConnectedSection(
    state: CampusUiState,
    onImportNow: () -> Unit,
    onDisconnect: () -> Unit,
) {
    FocoCard(modifier = Modifier.fillMaxWidth(), containerColor = MaterialTheme.colorScheme.tertiary) {
        Text("CONECTADO", style = MaterialTheme.typography.labelMedium, color = FocoTheme.colors.onAccent)
        Spacer(Modifier.height(4.dp))
        Text(state.host ?: "Campus Virtual", style = MaterialTheme.typography.titleMedium, color = FocoTheme.colors.onAccent)
        Spacer(Modifier.height(4.dp))
        Text(
            text = lastImportText(state.lastImportAt, state.lastImportCount),
            style = MaterialTheme.typography.bodyMedium,
            color = FocoTheme.colors.onAccent,
        )
    }

    state.serverError?.let {
        Spacer(Modifier.height(12.dp))
        MessageCard(
            text = "$it Si has cambiado tu contraseña del Campus, desconecta y pega la URL nueva.",
            isError = true,
        )
    }

    Spacer(Modifier.height(12.dp))
    Text(
        text = "Revisamos tu calendario cada pocas horas. Las tareas que completes o borres no vuelven a aparecer.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    Spacer(Modifier.height(20.dp))
    FocoButton(
        text = "Importar ahora",
        onClick = onImportNow,
        loading = state.isImporting,
        enabled = !state.isBusy,
        leadingIcon = Icons.Rounded.Sync,
        modifier = Modifier.fillMaxWidth(),
    )
    Spacer(Modifier.height(12.dp))
    FocoButton(
        text = "Desconectar",
        onClick = onDisconnect,
        style = FocoButtonStyle.Secondary,
        loading = state.isDisconnecting,
        enabled = !state.isBusy,
        leadingIcon = Icons.Rounded.LinkOff,
        modifier = Modifier.fillMaxWidth(),
    )
}

private val importFormatter = DateTimeFormatter.ofPattern("d MMM, HH:mm", Locale.forLanguageTag("es-ES"))

private fun lastImportText(at: Long?, count: Int?): String {
    if (at == null) return "Todavía no se ha importado nada."
    val date = importFormatter.format(Instant.ofEpochMilli(at).atZone(ZoneId.systemDefault()))
    return if (count == null) "Última revisión: $date" else "Última revisión: $date · $count en el calendario"
}

@Composable
private fun MessageCard(text: String, isError: Boolean) {
    FocoCard(
        modifier = Modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite },
        containerColor = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.tertiary,
    ) {
        Text(text = text, style = MaterialTheme.typography.labelLarge)
    }
}

@Preview(name = "Campus · sin conectar", showBackground = true, heightDp = 900)
@Composable
private fun CampusConnectPreview() {
    FocoTheme(darkTheme = false) {
        CampusContent(CampusUiState(isLoading = false), {}, {}, {}, {}, {}, {})
    }
}

@Preview(name = "Campus · conectado", showBackground = true, heightDp = 900, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun CampusConnectedPreview() {
    FocoTheme(darkTheme = true) {
        CampusContent(
            CampusUiState(
                isLoading = false,
                connected = true,
                host = "aep27.ulpgc.es",
                lastImportAt = 1_797_000_000_000,
                lastImportCount = 6,
                message = "Se han añadido 4 tareas del Campus.",
            ),
            {}, {}, {}, {}, {}, {},
        )
    }
}
