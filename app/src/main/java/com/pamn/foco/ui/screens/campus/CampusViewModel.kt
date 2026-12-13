package com.pamn.foco.ui.screens.campus

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.pamn.foco.data.automation.AutomationProfile
import com.pamn.foco.data.automation.AutomationRepository
import com.pamn.foco.data.automation.CampusImportResult
import com.pamn.foco.data.automation.CampusUrl
import com.pamn.foco.data.settings.SettingsRepository
import com.pamn.foco.di.appContainer
import com.pamn.foco.domain.model.AppError
import com.pamn.foco.domain.repository.TaskRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CampusUiState(
    val isLoading: Boolean = true,
    val connected: Boolean = false,
    val host: String? = null,
    val lastImportAt: Long? = null,
    val lastImportCount: Int? = null,
    val serverError: String? = null,
    val url: String = "",
    val urlError: String? = null,
    val isConnecting: Boolean = false,
    val isImporting: Boolean = false,
    val isDisconnecting: Boolean = false,
    val showIntro: Boolean = false,
    val message: String? = null,
    val isError: Boolean = false,
) {
    val isBusy: Boolean get() = isConnecting || isImporting || isDisconnecting
}

class CampusViewModel(
    private val automation: AutomationRepository,
    private val taskRepository: TaskRepository,
    private val settings: SettingsRepository,
) : ViewModel() {

    private val screenState = MutableStateFlow(CampusUiState(showIntro = !settings.campusIntroShown))

    val uiState: StateFlow<CampusUiState> =
        combine(screenState, automation.profile.onStart<AutomationProfile?> { emit(null) }) { state, profile ->
            if (profile == null) {
                state
            } else {
                state.copy(
                    isLoading = false,
                    connected = profile.campusConnected,
                    host = profile.campusUrl?.let(CampusUrl::host),
                    lastImportAt = profile.campusLastImportAt,
                    lastImportCount = profile.campusLastImportCount,
                    serverError = profile.campusError,
                )
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), screenState.value)

    fun onUrlChange(value: String) {
        screenState.update { it.copy(url = value, urlError = null) }
    }

    fun connect() {
        val state = screenState.value
        if (state.isBusy) return
        CampusUrl.validate(state.url)?.let { error ->
            screenState.update { it.copy(urlError = error) }
            return
        }
        screenState.update { it.copy(isConnecting = true, message = null) }
        viewModelScope.launch {
            automation.connectCampus(state.url)
                .onSuccess {
                    screenState.update { it.copy(isConnecting = false, url = "") }
                    runImport()
                }
                .onFailure { e ->
                    screenState.update { it.copy(isConnecting = false) }
                    showMessage(e.userMessage(), isError = true)
                }
        }
    }

    fun importNow() {
        if (screenState.value.isBusy) return
        viewModelScope.launch { runImport() }
    }

    fun disconnect() {
        if (screenState.value.isBusy) return
        screenState.update { it.copy(isDisconnecting = true, message = null) }
        viewModelScope.launch {
            automation.disconnectCampus()
                .onSuccess {
                    showMessage("Campus desconectado. Las tareas que ya tenías se quedan en Foco.", isError = false)
                }
                .onFailure { showMessage(it.userMessage(), isError = true) }
            screenState.update { it.copy(isDisconnecting = false) }
        }
    }

    fun openIntro() = screenState.update { it.copy(showIntro = true) }

    fun closeIntro() {
        settings.markCampusIntroShown()
        screenState.update { it.copy(showIntro = false) }
    }

    // n8n escribe las tareas en Firestore; después sincronizamos para traerlas a Room
    private suspend fun runImport() {
        screenState.update { it.copy(isImporting = true, message = null) }
        automation.importCampusNow()
            .onSuccess { result ->
                taskRepository.sync()
                showMessage(result.toMessage(), isError = false)
            }
            .onFailure { showMessage(it.userMessage(), isError = true) }
        screenState.update { it.copy(isImporting = false) }
    }

    private fun CampusImportResult.toMessage(): String = when {
        added == 0 && updated == 0 -> "Todo al día: no hay entregas nuevas en tu Campus."
        added == 0 -> "Hemos actualizado la fecha de $updated ${tareas(updated)}."
        updated == 0 -> "Se han añadido $added ${tareas(added)} del Campus."
        else -> "Se han añadido $added ${tareas(added)} y actualizado $updated."
    }

    private fun tareas(n: Int) = if (n == 1) "tarea" else "tareas"

    private fun showMessage(text: String, isError: Boolean) {
        screenState.update { it.copy(message = text, isError = isError) }
    }

    private fun Throwable.userMessage(): String =
        (this as? AppError)?.userMessage ?: AppError.Unknown(this).userMessage

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val container = appContainer
                CampusViewModel(
                    automation = container.automationRepository,
                    taskRepository = container.taskRepository,
                    settings = container.settingsRepository,
                )
            }
        }
    }
}
