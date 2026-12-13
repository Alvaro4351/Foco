package com.pamn.foco.ui.screens.settings

import android.Manifest
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pamn.foco.BuildConfig
import com.pamn.foco.data.settings.ReminderOffset
import com.pamn.foco.data.settings.ThemeMode
import com.pamn.foco.domain.model.AppError
import com.pamn.foco.ui.components.FocoButton
import com.pamn.foco.ui.components.FocoButtonStyle
import com.pamn.foco.ui.components.FocoCard
import com.pamn.foco.ui.components.FocoHeadline
import com.pamn.foco.ui.components.FocoSegmentedTabs
import com.pamn.foco.ui.theme.FocoDimens
import com.pamn.foco.ui.theme.FocoTheme

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = viewModel(factory = SettingsViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) viewModel.setNotificationsEnabled(true) else viewModel.onNotificationPermissionDenied()
    }

    // En Android 13 o superior hay que pedir permiso antes de activar las notificaciones
    val onNotificationsChange: (Boolean) -> Unit = { enabled ->
        val needsPermission = enabled &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        if (needsPermission) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            viewModel.setNotificationsEnabled(enabled)
        }
    }

    SettingsContent(
        state = state,
        onBack = onBack,
        onThemeChange = viewModel::setThemeMode,
        onNotificationsChange = onNotificationsChange,
        onReminderOffsetChange = viewModel::setReminderOffset,
        onDailySummaryChange = viewModel::setDailySummary,
        onSyncNow = viewModel::syncNow,
        onSignOut = { viewModel.signOut() },
        onForceSignOut = { viewModel.signOut(force = true) },
        onDismissDialog = viewModel::dismissUnsyncedDialog,
    )
}

@Composable
fun SettingsContent(
    state: SettingsUiState,
    onBack: () -> Unit,
    onThemeChange: (ThemeMode) -> Unit,
    onNotificationsChange: (Boolean) -> Unit,
    onReminderOffsetChange: (ReminderOffset) -> Unit,
    onSyncNow: () -> Unit,
    onSignOut: () -> Unit,
    onForceSignOut: () -> Unit,
    onDismissDialog: () -> Unit,
    onDailySummaryChange: (Boolean) -> Unit = {},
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
            FocoHeadline(text = "AJUSTES.", highlight = "AJUSTES", style = MaterialTheme.typography.displaySmall)
            Spacer(Modifier.height(28.dp))

            state.message?.let {
                MessageCard(text = it, isError = state.isError)
                Spacer(Modifier.height(24.dp))
            }

            SectionTitle("Cuenta")
            FocoCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = state.email ?: "Sin correo",
                    style = MaterialTheme.typography.titleMedium,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Tus tareas se guardan en el móvil y se copian en tu cuenta cuando hay internet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(16.dp))
                FocoButton(
                    text = "Sincronizar ahora",
                    onClick = onSyncNow,
                    style = FocoButtonStyle.Secondary,
                    loading = state.isSyncing,
                    leadingIcon = Icons.Rounded.Sync,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Spacer(Modifier.height(28.dp))
            SectionTitle("Apariencia")
            FocoSegmentedTabs(
                options = listOf("Sistema", "Claro", "Oscuro"),
                selectedIndex = state.themeMode.ordinal,
                onSelect = { onThemeChange(ThemeMode.entries[it]) },
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(Modifier.height(28.dp))
            SectionTitle("Notificaciones")
            FocoCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Recordatorios", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Te avisamos antes de que venza cada tarea.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Switch(
                        checked = state.notificationsEnabled,
                        onCheckedChange = onNotificationsChange,
                        colors = focoSwitchColors(),
                    )
                }

                // Sin notificaciones no tiene sentido elegir la antelación
                if (state.notificationsEnabled) {
                    Spacer(Modifier.height(16.dp))
                    Text("Avisarme antes", style = MaterialTheme.typography.labelMedium)
                    Spacer(Modifier.height(8.dp))
                    FocoSegmentedTabs(
                        options = ReminderOffset.entries.map { it.label },
                        selectedIndex = state.reminderOffset.ordinal,
                        onSelect = { onReminderOffsetChange(ReminderOffset.entries[it]) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            FocoCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Resumen diario por correo", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Cada mañana a las 8:00, lo que vence hoy y lo que tienes atrasado.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Switch(
                        checked = state.dailySummary,
                        onCheckedChange = onDailySummaryChange,
                        colors = focoSwitchColors(),
                    )
                }
            }

            Spacer(Modifier.height(40.dp))
            FocoButton(
                text = "Cerrar sesión",
                onClick = onSignOut,
                containerColor = MaterialTheme.colorScheme.error,
                loading = state.isSigningOut,
                leadingIcon = Icons.AutoMirrored.Rounded.Logout,
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(Modifier.height(28.dp))
            Text(
                text = "Foco ${BuildConfig.VERSION_NAME} · Proyecto PAMN",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if (state.showUnsyncedDialog) {
            AlertDialog(
                onDismissRequest = onDismissDialog,
                title = { Text("Cambios sin sincronizar") },
                text = { Text(AppError.UnsyncedChanges.userMessage) },
                confirmButton = {
                    TextButton(onClick = onForceSignOut) {
                        Text("Cerrar igualmente", color = MaterialTheme.colorScheme.error)
                    }
                },
                dismissButton = {
                    TextButton(onClick = onDismissDialog) {
                        Text("Cancelar", color = MaterialTheme.colorScheme.onSurface)
                    }
                },
                containerColor = MaterialTheme.colorScheme.surface,
                shape = MaterialTheme.shapes.large,
            )
        }
    }
}

@Composable
private fun focoSwitchColors() = SwitchDefaults.colors(
    checkedThumbColor = FocoTheme.colors.onAccent,
    checkedTrackColor = MaterialTheme.colorScheme.primary,
    checkedBorderColor = FocoTheme.colors.border,
    uncheckedThumbColor = FocoTheme.colors.border,
    uncheckedTrackColor = MaterialTheme.colorScheme.surface,
    uncheckedBorderColor = FocoTheme.colors.border,
)

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.padding(bottom = 10.dp),
    )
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

@Preview(name = "Ajustes · claro", showBackground = true, heightDp = 900)
@Composable
private fun SettingsLightPreview() {
    FocoTheme(darkTheme = false) {
        SettingsContent(
            SettingsUiState(email = "prueba@foco.app", message = "Todo sincronizado."),
            {}, {}, {}, {}, {}, {}, {}, {},
        )
    }
}

@Preview(name = "Ajustes · oscuro", showBackground = true, heightDp = 900, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun SettingsDarkPreview() {
    FocoTheme(darkTheme = true) {
        SettingsContent(
            SettingsUiState(email = "prueba@foco.app", themeMode = ThemeMode.DARK, notificationsEnabled = false),
            {}, {}, {}, {}, {}, {}, {}, {},
        )
    }
}
