package com.pamn.foco.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Colores propios de Foco que no tienen hueco en el ColorScheme de Material 3.
 * Se leen con FocoTheme.colors.* dentro de un FocoTheme.
 */
@Immutable
data class FocoColors(
    /** Borde de 3 dp de campos, tarjetas y botones. */
    val border: Color,
    /** Sombra sólida fuerte (botón principal). */
    val shadow: Color,
    /** Sombra sólida suave (campos y tarjetas). */
    val shadowSoft: Color,
    /** Barra de subrayado detrás de las palabras destacadas de un titular. */
    val highlight: Color,
    /** Azul de acento (etiquetas, categorías). */
    val blue: Color,
    /** Texto sobre cualquier acento pastel (rosa, amarillo, menta, azul). */
    val onAccent: Color,
)

internal val LightFocoColors = FocoColors(
    border = Negro,
    shadow = Negro,
    shadowSoft = Negro,
    highlight = Rosa,
    blue = Azul,
    onAccent = Negro,
)

internal val DarkFocoColors = FocoColors(
    border = OroBorde,
    shadow = OroBorde,
    shadowSoft = SombraNoche,
    highlight = OroOscuro,
    blue = Azul,
    onAccent = Negro,
)

internal val LocalFocoColors = staticCompositionLocalOf { LightFocoColors }
