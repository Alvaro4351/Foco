package com.pamn.foco.data.automation

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.pamn.foco.data.toAppError
import com.pamn.foco.domain.model.AppError
import com.pamn.foco.domain.repository.AuthRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import timber.log.Timber
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** Lo que n8n necesita saber de cada usuario y lo que nos cuenta de vuelta. */
data class AutomationProfile(
    val campusUrl: String? = null,
    val campusLastImportAt: Long? = null,
    val campusLastImportCount: Int? = null,
    val campusError: String? = null,
    val dailySummary: Boolean = false,
) {
    val campusConnected: Boolean get() = campusUrl != null
}

data class CampusImportResult(val added: Int, val updated: Int)

/**
 * Datos que comparten la app y las automatizaciones de n8n.
 *
 * Se guardan en el documento users/{uid} de Firestore (las tareas van aparte,
 * en users/{uid}/tasks). La app escribe la URL del Campus y si quiere el
 * resumen diario; n8n escribe cómo fue la última importación.
 */
interface AutomationRepository {
    val profile: Flow<AutomationProfile>
    suspend fun connectCampus(url: String): Result<Unit>
    suspend fun disconnectCampus(): Result<Unit>
    suspend fun importCampusNow(): Result<CampusImportResult>
    suspend fun setDailySummary(enabled: Boolean): Result<Unit>
}

class FirebaseAutomationRepository(
    private val authRepository: AuthRepository,
    private val firebaseAuth: FirebaseAuth,
    private val firestore: FirebaseFirestore,
    private val n8nBaseUrl: String,
) : AutomationRepository {

    @OptIn(ExperimentalCoroutinesApi::class)
    override val profile: Flow<AutomationProfile> =
        authRepository.authState.flatMapLatest { user ->
            if (user == null) flowOf(AutomationProfile()) else observeUserDoc(user.uid)
        }

    // Escucha el documento en tiempo real: cuando n8n termina una importación, la pantalla se actualiza sola
    private fun observeUserDoc(uid: String): Flow<AutomationProfile> = callbackFlow {
        val registration = userDoc(uid).addSnapshotListener { snapshot, error ->
            if (error != null) {
                Timber.w(error, "No se pudo leer users/$uid")
                trySend(AutomationProfile())
                return@addSnapshotListener
            }
            trySend(
                AutomationProfile(
                    campusUrl = snapshot?.getString(FIELD_CAMPUS_URL),
                    campusLastImportAt = snapshot?.getLong("campusLastImportAt"),
                    campusLastImportCount = snapshot?.getLong("campusLastImportCount")?.toInt(),
                    campusError = snapshot?.getString("campusError"),
                    dailySummary = snapshot?.getBoolean(FIELD_DAILY_SUMMARY) ?: false,
                ),
            )
        }
        awaitClose { registration.remove() }
    }

    override suspend fun connectCampus(url: String): Result<Unit> = write {
        CampusUrl.validate(url)?.let { throw AppError.Service(it) }
        mapOf(
            FIELD_CAMPUS_URL to url.trim(),
            FIELD_CAMPUS_CONNECTED_AT to System.currentTimeMillis(),
        )
    }

    override suspend fun disconnectCampus(): Result<Unit> = write {
        mapOf(
            FIELD_CAMPUS_URL to FieldValue.delete(),
            FIELD_CAMPUS_CONNECTED_AT to FieldValue.delete(),
        )
    }

    override suspend fun setDailySummary(enabled: Boolean): Result<Unit> = write {
        mapOf(FIELD_DAILY_SUMMARY to enabled)
    }

    // Pide a n8n que lea el calendario ya, sin esperar a su revisión periódica.
    // Mandamos el token de Firebase y no el uid: así n8n comprueba quién llama de verdad.
    override suspend fun importCampusNow(): Result<CampusImportResult> = runCatching {
        val user = firebaseAuth.currentUser ?: throw AppError.NotAuthenticated
        val idToken = user.getIdToken(false).await().token ?: throw AppError.NotAuthenticated
        postImport(idToken)
    }.recoverCatching { throw it.toImportError() }

    private suspend fun postImport(idToken: String): CampusImportResult = withContext(Dispatchers.IO) {
        val connection = URL("$n8nBaseUrl/webhook/$IMPORT_WEBHOOK").openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "POST"
            connection.connectTimeout = 10_000
            connection.readTimeout = 60_000 // leer el calendario y escribir las tareas puede tardar
            connection.doOutput = true
            connection.setRequestProperty("Content-Type", "application/json")
            connection.outputStream.use { it.write(JSONObject().put("idToken", idToken).toString().toByteArray()) }

            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            val json = runCatching { JSONObject(body) }.getOrNull()

            when {
                code in 200..299 && json != null ->
                    CampusImportResult(json.optInt("added"), json.optInt("updated"))
                code == 401 -> throw AppError.NotAuthenticated
                else -> throw AppError.Service(
                    json?.optString("error")?.takeIf { it.isNotBlank() }
                        ?: "El servidor de automatizaciones ha fallado ($code).",
                )
            }
        } finally {
            connection.disconnect()
        }
    }

    // Firestore no termina un set() hasta que el servidor lo confirma; sin internet esperaría para siempre
    private suspend fun write(fields: () -> Map<String, Any>): Result<Unit> = runCatching {
        val user = authRepository.currentUser ?: throw AppError.NotAuthenticated
        val data = fields() + mapOf(FIELD_EMAIL to user.email.orEmpty())
        withTimeout(WRITE_TIMEOUT_MS) {
            userDoc(user.uid).set(data, SetOptions.merge()).await()
        }
        Unit
    }.recoverCatching { e ->
        throw if (e is TimeoutCancellationException) AppError.Network else e.toAppError()
    }

    private fun Throwable.toImportError(): AppError {
        Timber.w(this, "Fallo al llamar a n8n ($n8nBaseUrl)")
        return toImportErrorType()
    }

    private fun Throwable.toImportErrorType(): AppError = when (this) {
        is AppError -> this
        is IOException -> AppError.Service(
            "No hemos podido conectar con el servidor de automatizaciones. Inténtalo más tarde.",
        )
        else -> toAppError()
    }

    private fun userDoc(uid: String) = firestore.collection("users").document(uid)

    private companion object {
        const val IMPORT_WEBHOOK = "foco-campus-import"
        const val WRITE_TIMEOUT_MS = 15_000L
        const val FIELD_EMAIL = "email"
        const val FIELD_CAMPUS_URL = "campusUrl"
        const val FIELD_CAMPUS_CONNECTED_AT = "campusConnectedAt"
        const val FIELD_DAILY_SUMMARY = "dailySummary"
    }
}
