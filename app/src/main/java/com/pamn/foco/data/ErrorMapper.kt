package com.pamn.foco.data

import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.firestore.FirebaseFirestoreException
import com.pamn.foco.domain.model.AppError
import java.io.IOException

/**
 * Traduce cualquier excepción técnica a un AppError con mensaje para el usuario.
 *
 * El orden importa: FirebaseAuthWeakPasswordException es una subclase de
 * FirebaseAuthInvalidCredentialsException, así que tiene que ir antes.
 */
fun Throwable.toAppError(): AppError = when (this) {
    is AppError -> this
    is FirebaseNetworkException, is IOException -> AppError.Network
    is FirebaseAuthWeakPasswordException -> AppError.WeakPassword
    is FirebaseAuthInvalidCredentialsException,
    is FirebaseAuthInvalidUserException -> AppError.InvalidCredentials
    is FirebaseAuthUserCollisionException -> AppError.EmailInUse
    is FirebaseFirestoreException -> when (code) {
        FirebaseFirestoreException.Code.UNAVAILABLE,
        FirebaseFirestoreException.Code.DEADLINE_EXCEEDED -> AppError.Network
        FirebaseFirestoreException.Code.PERMISSION_DENIED,
        FirebaseFirestoreException.Code.UNAUTHENTICATED -> AppError.PermissionDenied
        else -> AppError.Unknown(this)
    }
    else -> AppError.Unknown(this)
}
