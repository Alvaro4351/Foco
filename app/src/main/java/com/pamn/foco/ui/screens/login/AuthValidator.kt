package com.pamn.foco.ui.screens.login

// Validaciones de los formularios de login y registro.
// Están aparte del ViewModel para poder probarlas con tests normales de JUnit.
object AuthValidator {

    private val EMAIL_REGEX = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")
    const val MIN_PASSWORD_LENGTH = 6 // lo mismo que exige Firebase

    fun emailError(email: String): String? = when {
        email.isBlank() -> "Escribe tu correo"
        !EMAIL_REGEX.matches(email.trim()) -> "Ese correo no tiene buena pinta"
        else -> null
    }

    fun passwordError(password: String): String? =
        if (password.isEmpty()) "Escribe la contraseña" else null

    fun newPasswordError(password: String): String? = when {
        password.isEmpty() -> "Escribe una contraseña"
        password.length < MIN_PASSWORD_LENGTH -> "Mínimo $MIN_PASSWORD_LENGTH caracteres"
        else -> null
    }

    fun repeatPasswordError(password: String, repeat: String): String? = when {
        repeat.isEmpty() -> "Repite la contraseña"
        repeat != password -> "Las contraseñas no coinciden"
        else -> null
    }
}
