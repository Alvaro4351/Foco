package com.pamn.foco

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.pamn.foco.ui.navigation.FocoNavHost
import com.pamn.foco.ui.theme.FocoTheme

/**
 * Única Activity de la app. Solo aplica el tema y monta la navegación;
 * cada pantalla vive en ui/screens y la navegación en ui/navigation.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // La app dibuja detrás de las barras del sistema; cada pantalla
        // deja el hueco con safeDrawingPadding() o con su Scaffold.
        enableEdgeToEdge()
        setContent {
            FocoTheme {
                FocoNavHost()
            }
        }
    }
}
