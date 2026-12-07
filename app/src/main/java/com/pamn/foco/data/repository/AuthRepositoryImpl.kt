package com.pamn.foco.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.pamn.foco.data.toAppError
import com.pamn.foco.domain.model.AppError
import com.pamn.foco.domain.model.AuthUser
import com.pamn.foco.domain.repository.AuthRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.tasks.await
import timber.log.Timber

/** Autenticación con email y contraseña usando Firebase Auth. */
class AuthRepositoryImpl(
    private val auth: FirebaseAuth,
) : AuthRepository {

    /**
     * Convierte el listener de Firebase en un Flow (patrón Observer):
     * cada vez que el usuario inicia o cierra sesión, se emite el nuevo estado.
     */
    override val authState: Flow<AuthUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            trySend(firebaseAuth.currentUser?.toAuthUser())
        }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }.distinctUntilChanged()

    override val currentUser: AuthUser?
        get() = auth.currentUser?.toAuthUser()

    override suspend fun signIn(email: String, password: String): Result<AuthUser> =
        authCall {
            val result = auth.signInWithEmailAndPassword(email.trim(), password).await()
            result.user?.toAuthUser() ?: throw AppError.Unknown()
        }

    override suspend fun signUp(email: String, password: String): Result<AuthUser> =
        authCall {
            val result = auth.createUserWithEmailAndPassword(email.trim(), password).await()
            result.user?.toAuthUser() ?: throw AppError.Unknown()
        }

    override suspend fun sendPasswordReset(email: String): Result<Unit> =
        authCall { auth.sendPasswordResetEmail(email.trim()).await() }

    override fun signOut() {
        auth.signOut()
    }

    /**
     * Ejecuta una llamada a Firebase y convierte los errores en AppError.
     * Las CancellationException se relanzan: si se cancela la corrutina
     * (por ejemplo, el usuario sale de la pantalla), no es un error.
     */
    private suspend fun <T> authCall(block: suspend () -> T): Result<T> =
        try {
            Result.success(block())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Timber.w(e, "Error de autenticación")
            Result.failure(e.toAppError())
        }

    private fun FirebaseUser.toAuthUser() = AuthUser(
        uid = uid,
        email = email,
        displayName = displayName,
    )
}
