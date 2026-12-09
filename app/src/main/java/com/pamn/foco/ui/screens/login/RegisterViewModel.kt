package com.pamn.foco.ui.screens.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.pamn.foco.data.session.SessionManager
import com.pamn.foco.di.appContainer
import com.pamn.foco.domain.model.AppError
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RegisterUiState(
    val email: String = "",
    val password: String = "",
    val repeatPassword: String = "",
    val emailError: String? = null,
    val passwordError: String? = null,
    val repeatPasswordError: String? = null,
    val isLoading: Boolean = false,
    val error: String? = null,
)

class RegisterViewModel(
    private val session: SessionManager,
) : ViewModel() {

    private val _uiState = MutableStateFlow(RegisterUiState())
    val uiState: StateFlow<RegisterUiState> = _uiState.asStateFlow()

    fun onEmailChange(value: String) {
        _uiState.update { it.copy(email = value, emailError = null, error = null) }
    }

    fun onPasswordChange(value: String) {
        _uiState.update { it.copy(password = value, passwordError = null, error = null) }
    }

    fun onRepeatPasswordChange(value: String) {
        _uiState.update { it.copy(repeatPassword = value, repeatPasswordError = null, error = null) }
    }

    fun signUp() {
        val state = _uiState.value
        if (state.isLoading) return

        val emailError = AuthValidator.emailError(state.email)
        val passwordError = AuthValidator.newPasswordError(state.password)
        val repeatError = AuthValidator.repeatPasswordError(state.password, state.repeatPassword)
        if (emailError != null || passwordError != null || repeatError != null) {
            _uiState.update {
                it.copy(emailError = emailError, passwordError = passwordError, repeatPasswordError = repeatError)
            }
            return
        }

        _uiState.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            session.signUp(state.email.trim(), state.password)
                .onFailure { e ->
                    // Los errores que son de un campo concreto se ponen debajo de ese campo
                    _uiState.update {
                        when (e) {
                            is AppError.EmailInUse -> it.copy(emailError = e.userMessage)
                            is AppError.WeakPassword -> it.copy(passwordError = e.userMessage)
                            else -> it.copy(error = e.userMessage())
                        }
                    }
                }
            _uiState.update { it.copy(isLoading = false) }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer { RegisterViewModel(appContainer.sessionManager) }
        }
    }
}
