package com.pamn.foco

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pamn.foco.data.settings.ThemeMode
import com.pamn.foco.di.appContainer
import com.pamn.foco.ui.navigation.FocoNavHost
import com.pamn.foco.ui.theme.FocoTheme

/**
 * Única Activity de la app. Solo aplica el tema y monta la navegación;
 * cada pantalla vive en ui/screens y la navegación en ui/navigation.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val settings = appContainer.settingsRepository

        setContent {
            val themeMode by settings.themeMode.collectAsStateWithLifecycle()
            val darkTheme = when (themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            // Los iconos de la barra de estado tienen que seguir el tema elegido en Ajustes,
            // no el del sistema; si no, en modo claro forzado salen blancos sobre fondo crema.
            DisposableEffect(darkTheme) {
                val style = if (darkTheme) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                onDispose { }
            }

            FocoTheme(darkTheme = darkTheme) {
                FocoNavHost()
            }
        }
    }
}
