package com.pamn.foco.domain.repository

import com.pamn.foco.domain.model.AuthUser
import kotlinx.coroutines.flow.Flow

/** Contrato de autenticación. La implementación usa Firebase Auth. */
interface AuthRepository {

    /** Emite el usuario actual cada vez que cambia (login, logout), o null si no hay sesión. */
    val authState: Flow<AuthUser?>

    /** Usuario con sesión iniciada en este momento, o null. */
    val currentUser: AuthUser?

    suspend fun signIn(email: String, password: String): Result<AuthUser>

    suspend fun signUp(email: String, password: String): Result<AuthUser>

    suspend fun sendPasswordReset(email: String): Result<Unit>

    fun signOut()
}
