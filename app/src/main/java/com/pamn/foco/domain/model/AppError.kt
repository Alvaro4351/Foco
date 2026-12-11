package com.pamn.foco.domain.model

/**
 * Errores de la app con un mensaje pensado para el usuario.
 *
 * Las capas de datos convierten las excepciones técnicas (Firebase, red, etc.)
 * en uno de estos errores con ErrorMapper. Así la interfaz solo tiene que
 * mostrar [userMessage] y decidir qué acción ofrecer (reintentar, volver al login...).
 */
sealed class AppError(
    val userMessage: String,
    cause: Throwable? = null,
) : Exception(userMessage, cause) {

    object Network : AppError("No hay conexión. Revisa tu internet e inténtalo de nuevo.")

    object InvalidCredentials : AppError("Email o contraseña incorrectos.")

    object EmailInUse : AppError("Ya existe una cuenta con ese email.")

    object WeakPassword : AppError("La contraseña debe tener al menos 6 caracteres.")

    object NotAuthenticated : AppError("Tu sesión ha caducado. Vuelve a iniciar sesión.")

    object PermissionDenied : AppError("No tienes permiso para acceder a estos datos.")

    object UnsyncedChanges : AppError(
        "Tienes cambios sin sincronizar. Si cierras sesión ahora, se perderán."
    )

    /** Fallos de las automatizaciones (n8n): el mensaje lo decide quien lo lanza. */
    class Service(message: String) : AppError(message)

    class Unknown(cause: Throwable? = null) :
        AppError("Algo ha fallado. Inténtalo de nuevo.", cause)
}
