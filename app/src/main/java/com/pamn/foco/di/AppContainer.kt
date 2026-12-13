package com.pamn.foco.di

import android.content.Context
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.pamn.foco.BuildConfig
import com.pamn.foco.data.automation.AutomationRepository
import com.pamn.foco.data.automation.FirebaseAutomationRepository
import com.pamn.foco.data.local.AppDatabase
import com.pamn.foco.focus.FocusStore
import com.pamn.foco.data.remote.FirestoreTaskDataSource
import com.pamn.foco.data.repository.AuthRepositoryImpl
import com.pamn.foco.data.repository.TaskRepositoryImpl
import com.pamn.foco.data.session.SessionManager
import com.pamn.foco.data.settings.SettingsRepository
import com.pamn.foco.data.sync.SyncScheduler
import com.pamn.foco.data.sync.WorkManagerSyncScheduler
import com.pamn.foco.domain.repository.AuthRepository
import com.pamn.foco.domain.repository.TaskRepository
import com.pamn.foco.notifications.ReminderNotifier
import com.pamn.foco.notifications.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/**
 * Inyección de dependencias manual.
 *
 * Aquí se crean una sola vez todas las piezas de la app y se conectan entre
 * sí. Los ViewModels piden lo que necesitan a este contenedor y reciben
 * interfaces (TaskRepository, AuthRepository), nunca las clases concretas.
 * "by lazy" hace que cada pieza se cree la primera vez que se usa.
 */
class AppContainer(context: Context) {

    private val appContext = context.applicationContext

    // Corrutinas que viven lo mismo que la app (no se cancelan al cerrar una pantalla)
    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val database by lazy { AppDatabase.getInstance(appContext) }
    private val firebaseAuth by lazy { FirebaseAuth.getInstance() }
    private val firestore by lazy { FirebaseFirestore.getInstance() }

    val syncScheduler: SyncScheduler by lazy { WorkManagerSyncScheduler(appContext) }

    val authRepository: AuthRepository by lazy { AuthRepositoryImpl(firebaseAuth) }

    val taskRepository: TaskRepository by lazy {
        TaskRepositoryImpl(
            dao = database.taskDao(),
            remote = FirestoreTaskDataSource(firestore),
            authRepository = authRepository,
            syncScheduler = syncScheduler,
        )
    }

    // Preferencias de la app (tema y notificaciones), guardadas en el móvil
    val settingsRepository: SettingsRepository by lazy { SettingsRepository(appContext) }

    val sessionManager: SessionManager by lazy {
        SessionManager(authRepository, taskRepository, syncScheduler)
    }

    // Recordatorios (#17)
    val reminderNotifier: ReminderNotifier by lazy { ReminderNotifier(appContext) }

    val reminderScheduler: ReminderScheduler by lazy {
        ReminderScheduler(appContext, taskRepository, settingsRepository, reminderNotifier)
    }

    // Automatizaciones con n8n: Campus Virtual y resumen diario
    val automationRepository: AutomationRepository by lazy {
        FirebaseAutomationRepository(authRepository, firebaseAuth, firestore, BuildConfig.N8N_BASE_URL)
    }

    // Modo foco: sesión en curso, última configuración y minutos por tarea (en el móvil)
    val focusStore: FocusStore by lazy { FocusStore(appContext) }
}
