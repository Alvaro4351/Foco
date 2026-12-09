package com.pamn.foco.ui.screens.login

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pamn.foco.ui.components.FocoButton
import com.pamn.foco.ui.components.FocoButtonStyle
import com.pamn.foco.ui.components.FocoHeadline
import com.pamn.foco.ui.components.FocoLink
import com.pamn.foco.ui.components.FocoSticker
import com.pamn.foco.ui.components.FocoTextField
import com.pamn.foco.ui.components.FocoWordmark
import com.pamn.foco.ui.theme.FocoDimens
import com.pamn.foco.ui.theme.FocoTheme

@Composable
fun LoginScreen(
    onGoToRegister: () -> Unit,
    viewModel: LoginViewModel = viewModel(factory = LoginViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LoginContent(
        state = state,
        onEmailChange = viewModel::onEmailChange,
        onPasswordChange = viewModel::onPasswordChange,
        onSignIn = viewModel::signIn,
        onForgotPassword = viewModel::sendPasswordReset,
        onGoToRegister = onGoToRegister,
    )
}

// Separado de LoginScreen para poder verlo en las previews y probarlo sin ViewModel
@Composable
fun LoginContent(
    state: LoginUiState,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onSignIn: () -> Unit,
    onForgotPassword: () -> Unit,
    onGoToRegister: () -> Unit,
) {
    val focusManager = LocalFocusManager.current
    val submit = {
        focusManager.clearFocus()
        onSignIn()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
    ) {
        // Parte de arriba con scroll; los botones se quedan fijos abajo, también con el teclado abierto
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = FocoDimens.ScreenPadding)
                .padding(top = 16.dp, bottom = 8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FocoWordmark()
                FocoSticker(text = "Sin excusas", rotation = 4f)
            }

            Spacer(Modifier.height(40.dp))
            FocoHeadline(text = "TACHAR COSAS MOLA.", highlight = "COSAS")
            Spacer(Modifier.height(32.dp))

            state.error?.let {
                AuthBanner(text = it, isError = true)
                Spacer(Modifier.height(20.dp))
            }
            state.info?.let {
                AuthBanner(text = it, isError = false)
                Spacer(Modifier.height(20.dp))
            }

            FocoTextField(
                value = state.email,
                onValueChange = onEmailChange,
                label = "Correo",
                placeholder = "tu@correo.com",
                error = state.emailError,
                enabled = !state.isLoading,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
            )
            Spacer(Modifier.height(20.dp))
            FocoTextField(
                value = state.password,
                onValueChange = onPasswordChange,
                label = "Contraseña",
                isPassword = true,
                error = state.passwordError,
                enabled = !state.isLoading,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { submit() }),
            )
            Spacer(Modifier.height(8.dp))
            FocoLink(text = "He olvidado la contraseña", onClick = onForgotPassword)
        }

        Column(
            modifier = Modifier
                .padding(horizontal = FocoDimens.ScreenPadding)
                .padding(top = 8.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            FocoButton(
                text = "ENTRAR",
                onClick = submit,
                loading = state.isLoading,
                trailingIcon = Icons.AutoMirrored.Rounded.ArrowForward,
                modifier = Modifier.fillMaxWidth(),
            )
            FocoButton(
                text = "Crear cuenta nueva",
                onClick = onGoToRegister,
                style = FocoButtonStyle.Secondary,
                enabled = !state.isLoading,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Preview(name = "Login · claro", showBackground = true)
@Composable
private fun LoginLightPreview() {
    FocoTheme(darkTheme = false) {
        LoginContent(LoginUiState(), {}, {}, {}, {}, {})
    }
}

@Preview(name = "Login · oscuro con error", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun LoginDarkPreview() {
    FocoTheme(darkTheme = true) {
        LoginContent(
            LoginUiState(email = "alvaro@correo", emailError = "Ese correo no tiene buena pinta", error = "Email o contraseña incorrectos."),
            {}, {}, {}, {}, {},
        )
    }
}
