package com.pamn.foco

import android.app.Application
import com.pamn.foco.di.AppContainer
import timber.log.Timber

/**
 * Punto de entrada de la app: se crea antes que cualquier pantalla.
 * Inicializa el logging, el contenedor de dependencias y los recordatorios,
 * y si ya hay una sesión iniciada, pide una sincronización para traer los últimos cambios.
 */
class FocoApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()

        // En debug los logs van a Logcat; en release no se registra nada.
        if (BuildConfig.DEBUG) {
            Timber.plant(Timber.DebugTree())
        }

        container = AppContainer(this)

        // Canal de notificaciones y vigilancia de las tareas para programar los recordatorios
        container.reminderNotifier.createChannel()
        container.reminderScheduler.start(container.applicationScope)

        if (container.authRepository.currentUser != null) {
            container.syncScheduler.requestSync()
        }
    }
}
