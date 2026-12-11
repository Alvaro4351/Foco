package com.pamn.foco.ui.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.pamn.foco.data.automation.AutomationRepository
import com.pamn.foco.data.session.SessionManager
import com.pamn.foco.data.settings.ReminderOffset
import com.pamn.foco.data.settings.SettingsRepository
import com.pamn.foco.data.settings.ThemeMode
import com.pamn.foco.di.appContainer
import com.pamn.foco.domain.model.AppError
import com.pamn.foco.domain.repository.AuthRepository
import com.pamn.foco.domain.repository.TaskRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SettingsUiState(
    val email: String? = null,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val notificationsEnabled: Boolean = true,
    val reminderOffset: ReminderOffset = ReminderOffset.HOUR_1,
    val dailySummary: Boolean = false,
    val isSyncing: Boolean = false,
    val isSigningOut: Boolean = false,
    val showUnsyncedDialog: Boolean = false,
    val message: String? = null,
    val isError: Boolean = false,
)

class SettingsViewModel(
    authRepository: AuthRepository,
    private val taskRepository: TaskRepository,
    private val session: SessionManager,
    private val settings: SettingsRepository,
    private val automation: AutomationRepository,
) : ViewModel() {

    // Lo que solo vive mientras la pantalla está abierta (cargando, avisos, diálogo)
    private val screenState = MutableStateFlow(SettingsUiState(email = authRepository.currentUser?.email))

    val uiState: StateFlow<SettingsUiState> =
        combine(
            screenState,
            settings.themeMode,
            settings.notificationsEnabled,
            settings.reminderOffset,
            automation.profile,
        ) { state, theme, notifications, offset, profile ->
            state.copy(
                themeMode = theme,
                notificationsEnabled = notifications,
                reminderOffset = offset,
                dailySummary = profile.dailySummary,
            )
        }.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            screenState.value.copy(
                themeMode = settings.themeMode.value,
                notificationsEnabled = settings.notificationsEnabled.value,
                reminderOffset = settings.reminderOffset.value,
            ),
        )

    fun setThemeMode(mode: ThemeMode) = settings.setThemeMode(mode)

    fun setNotificationsEnabled(enabled: Boolean) = settings.setNotificationsEnabled(enabled)

    fun setReminderOffset(offset: ReminderOffset) = settings.setReminderOffset(offset)

    // El resumen lo manda n8n por correo cada mañana; aquí solo guardamos si lo quiere
    fun setDailySummary(enabled: Boolean) {
        viewModelScope.launch {
            automation.setDailySummary(enabled)
                .onSuccess {
                    if (enabled) showMessage("Cada mañana te llegará el resumen a ${screenState.value.email}.", isError = false)
                }
                .onFailure { showMessage(it.toUserMessage(), isError = true) }
        }
    }

    fun onNotificationPermissionDenied() {
        settings.setNotificationsEnabled(false)
        showMessage("Sin el permiso no podemos avisarte. Puedes darlo desde los ajustes de Android.", isError = true)
    }

    fun syncNow() {
        if (screenState.value.isSyncing) return
        screenState.update { it.copy(isSyncing = true, message = null) }
        viewModelScope.launch {
            taskRepository.sync()
                .onSuccess { showMessage("Todo sincronizado.", isError = false) }
                .onFailure { showMessage(it.toUserMessage(), isError = true) }
            screenState.update { it.copy(isSyncing = false) }
        }
    }

    // force = true se usa cuando el usuario acepta perder los cambios que no se han podido subir
    fun signOut(force: Boolean = false) {
        if (screenState.value.isSigningOut) return
        screenState.update { it.copy(isSigningOut = true, showUnsyncedDialog = false, message = null) }
        viewModelScope.launch {
            session.signOut(force)
                .onFailure { e ->
                    if (e is AppError.UnsyncedChanges) {
                        screenState.update { it.copy(showUnsyncedDialog = true) }
                    } else {
                        showMessage(e.toUserMessage(), isError = true)
                    }
                }
            // Si ha ido bien no hace falta navegar: FocoNavHost vuelve solo al login
            screenState.update { it.copy(isSigningOut = false) }
        }
    }

    fun dismissUnsyncedDialog() {
        screenState.update { it.copy(showUnsyncedDialog = false) }
    }

    private fun showMessage(text: String, isError: Boolean) {
        screenState.update { it.copy(message = text, isError = isError) }
    }

    private fun Throwable.toUserMessage(): String =
        (this as? AppError)?.userMessage ?: AppError.Unknown(this).userMessage

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val container = appContainer
                SettingsViewModel(
                    authRepository = container.authRepository,
                    taskRepository = container.taskRepository,
                    session = container.sessionManager,
                    settings = container.settingsRepository,
                    automation = container.automationRepository,
                )
            }
        }
    }
}
