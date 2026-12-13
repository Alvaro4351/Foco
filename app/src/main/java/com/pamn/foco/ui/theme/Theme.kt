package com.pamn.foco.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable

/*
 * Tema de Foco. Quitamos el "dynamic color" de Android 12+ a propósito:
 * la app tiene su propia identidad visual y no debe cambiar con el fondo
 * de pantalla del móvil.
 */

private val LightColorScheme = lightColorScheme(
    primary = Rosa,
    onPrimary = Negro,
    primaryContainer = Rosa,
    onPrimaryContainer = Negro,
    secondary = Amarillo,
    onSecondary = Negro,
    secondaryContainer = Amarillo,
    onSecondaryContainer = Negro,
    tertiary = Menta,
    onTertiary = Negro,
    tertiaryContainer = Menta,
    onTertiaryContainer = Negro,
    background = Crema,
    onBackground = Negro,
    surface = Blanco,
    onSurface = Negro,
    surfaceVariant = Crema,
    onSurfaceVariant = Piedra,
    surfaceContainerLowest = Blanco,
    surfaceContainerLow = Blanco,
    surfaceContainer = Blanco,
    surfaceContainerHigh = Blanco,
    surfaceContainerHighest = Blanco,
    outline = Negro,
    outlineVariant = Piedra,
    error = ErrorClaro,
    onError = Blanco,
    errorContainer = ErrorClaro,
    onErrorContainer = Blanco,
)

private val DarkColorScheme = darkColorScheme(
    primary = Oro,
    onPrimary = Negro,
    primaryContainer = Oro,
    onPrimaryContainer = Negro,
    secondary = Rosa,
    onSecondary = Negro,
    secondaryContainer = Rosa,
    onSecondaryContainer = Negro,
    tertiary = Menta,
    onTertiary = Negro,
    tertiaryContainer = Menta,
    onTertiaryContainer = Negro,
    background = Medianoche,
    onBackground = Marfil,
    surface = MedianocheClaro,
    onSurface = Marfil,
    surfaceVariant = Medianoche,
    onSurfaceVariant = Niebla,
    surfaceContainerLowest = MedianocheClaro,
    surfaceContainerLow = MedianocheClaro,
    surfaceContainer = MedianocheClaro,
    surfaceContainerHigh = MedianocheClaro,
    surfaceContainerHighest = MedianocheClaro,
    outline = OroBorde,
    outlineVariant = Niebla,
    error = ErrorOscuro,
    onError = Negro,
    errorContainer = ErrorOscuro,
    onErrorContainer = Negro,
)

/**
 * Envuelve la app. Por defecto sigue el modo claro/oscuro del sistema;
 * más adelante la pantalla de Ajustes podrá forzarlo pasando [darkTheme].
 */
@Composable
fun FocoTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val focoColors = if (darkTheme) DarkFocoColors else LightFocoColors

    CompositionLocalProvider(LocalFocoColors provides focoColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = Shapes,
            content = content,
        )
    }
}

/** Acceso a lo propio de Foco, igual que MaterialTheme.colorScheme. */
object FocoTheme {
    val colors: FocoColors
        @Composable
        @ReadOnlyComposable
        get() = LocalFocoColors.current
}
