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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import com.pamn.foco.ui.components.FocoSticker
import com.pamn.foco.ui.components.FocoTextField
import com.pamn.foco.ui.theme.FocoDimens
import com.pamn.foco.ui.theme.FocoTheme

@Composable
fun RegisterScreen(
    onBack: () -> Unit,
    viewModel: RegisterViewModel = viewModel(factory = RegisterViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    RegisterContent(
        state = state,
        onEmailChange = viewModel::onEmailChange,
        onPasswordChange = viewModel::onPasswordChange,
        onRepeatPasswordChange = viewModel::onRepeatPasswordChange,
        onSignUp = viewModel::signUp,
        onBack = onBack,
    )
}

@Composable
fun RegisterContent(
    state: RegisterUiState,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onRepeatPasswordChange: (String) -> Unit,
    onSignUp: () -> Unit,
    onBack: () -> Unit,
) {
    val focusManager = LocalFocusManager.current
    val submit = {
        focusManager.clearFocus()
        onSignUp()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = FocoDimens.ScreenPadding)
                .padding(top = 8.dp, bottom = 8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack, enabled = !state.isLoading) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Volver al login",
                        tint = MaterialTheme.colorScheme.onBackground,
                    )
                }
                FocoSticker(
                    text = "Cuenta nueva",
                    color = MaterialTheme.colorScheme.secondary,
                    rotation = -3f,
                )
            }

            Spacer(Modifier.height(24.dp))
            FocoHeadline(text = "EMPIEZA A TACHAR.", highlight = "TACHAR")
            Spacer(Modifier.height(12.dp))
            Text(
                text = "Tus tareas se guardan en el móvil y se sincronizan con tu cuenta.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(28.dp))

            state.error?.let {
                AuthBanner(text = it, isError = true)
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
                placeholder = "Mínimo ${AuthValidator.MIN_PASSWORD_LENGTH} caracteres",
                isPassword = true,
                error = state.passwordError,
                enabled = !state.isLoading,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            )
            Spacer(Modifier.height(20.dp))
            FocoTextField(
                value = state.repeatPassword,
                onValueChange = onRepeatPasswordChange,
                label = "Repite la contraseña",
                isPassword = true,
                error = state.repeatPasswordError,
                enabled = !state.isLoading,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { submit() }),
            )
        }

        Column(
            modifier = Modifier
                .padding(horizontal = FocoDimens.ScreenPadding)
                .padding(top = 8.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            FocoButton(
                text = "CREAR CUENTA",
                onClick = submit,
                loading = state.isLoading,
                modifier = Modifier.fillMaxWidth(),
            )
            FocoButton(
                text = "Ya tengo cuenta",
                onClick = onBack,
                style = FocoButtonStyle.Secondary,
                enabled = !state.isLoading,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Preview(name = "Registro · claro", showBackground = true)
@Composable
private fun RegisterLightPreview() {
    FocoTheme(darkTheme = false) {
        RegisterContent(RegisterUiState(), {}, {}, {}, {}, {})
    }
}

@Preview(name = "Registro · oscuro con errores", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun RegisterDarkPreview() {
    FocoTheme(darkTheme = true) {
        RegisterContent(
            RegisterUiState(
                email = "alvaro@correo.com",
                emailError = "Ya existe una cuenta con ese email.",
                password = "1234",
                passwordError = "Mínimo 6 caracteres",
            ),
            {}, {}, {}, {}, {},
        )
    }
}
