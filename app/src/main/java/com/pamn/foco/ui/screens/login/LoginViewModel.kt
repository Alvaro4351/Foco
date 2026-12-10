package com.pamn.foco.ui.screens.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.pamn.foco.data.session.SessionManager
import com.pamn.foco.di.appContainer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val emailError: String? = null,
    val passwordError: String? = null,
    val isLoading: Boolean = false,
    val error: String? = null,
    val info: String? = null,
)

class LoginViewModel(
    private val session: SessionManager,
) : ViewModel() {

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    fun onEmailChange(value: String) {
        _uiState.update { it.copy(email = value, emailError = null, error = null, info = null) }
    }

    fun onPasswordChange(value: String) {
        _uiState.update { it.copy(password = value, passwordError = null, error = null) }
    }

    fun signIn() {
        val state = _uiState.value
        if (state.isLoading) return

        val emailError = AuthValidator.emailError(state.email)
        val passwordError = AuthValidator.passwordError(state.password)
        if (emailError != null || passwordError != null) {
            _uiState.update { it.copy(emailError = emailError, passwordError = passwordError) }
            return
        }

        _uiState.update { it.copy(isLoading = true, error = null, info = null) }
        viewModelScope.launch {
            // Si sale bien no hacemos nada más: FocoNavHost ve el cambio de sesión y lleva a la lista
            session.signIn(state.email.trim(), state.password)
                .onFailure { e -> _uiState.update { it.copy(error = e.userMessage()) } }
            _uiState.update { it.copy(isLoading = false) }
        }
    }

    fun sendPasswordReset() {
        val state = _uiState.value
        if (state.isLoading) return

        val email = state.email.trim()
        if (AuthValidator.emailError(email) != null) {
            _uiState.update { it.copy(emailError = "Escribe aquí tu correo y te mandamos el enlace") }
            return
        }

        _uiState.update { it.copy(isLoading = true, error = null, info = null) }
        viewModelScope.launch {
            session.sendPasswordReset(email)
                .onSuccess {
                    _uiState.update { it.copy(info = "Te hemos enviado un correo a $email para cambiar la contraseña.") }
                }
                .onFailure { e -> _uiState.update { it.copy(error = e.userMessage()) } }
            _uiState.update { it.copy(isLoading = false) }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer { LoginViewModel(appContainer.sessionManager) }
        }
    }
}
