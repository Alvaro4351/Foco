package com.pamn.foco.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.pamn.foco.R

/*
 * Tipografía: Space Grotesk para títulos e Inter para el texto.
 * Las dos son fuentes variables (un solo .ttf en res/font); Compose elige el
 * grosor con el eje "wght" a partir del FontWeight (funciona desde API 26,
 * que es nuestro minSdk).
 */

val SpaceGrotesk = FontFamily(
    Font(R.font.space_grotesk, FontWeight.Medium),
    Font(R.font.space_grotesk, FontWeight.SemiBold),
    Font(R.font.space_grotesk, FontWeight.Bold),
)

val Inter = FontFamily(
    Font(R.font.inter, FontWeight.Normal),
    Font(R.font.inter, FontWeight.Medium),
    Font(R.font.inter, FontWeight.SemiBold),
    Font(R.font.inter, FontWeight.Bold),
)

private fun titulo(size: Int, lineHeight: Int, tracking: Double) = TextStyle(
    fontFamily = SpaceGrotesk,
    fontWeight = FontWeight.Bold,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
    letterSpacing = tracking.sp,
)

private fun texto(size: Int, lineHeight: Int, weight: FontWeight = FontWeight.Normal, tracking: Double = 0.0) =
    TextStyle(
        fontFamily = Inter,
        fontWeight = weight,
        fontSize = size.sp,
        lineHeight = lineHeight.sp,
        letterSpacing = tracking.sp,
    )

val Typography = Typography(
    // Titulares grandes en mayúsculas ("TACHAR COSAS MOLA." usa displayLarge)
    displayLarge = titulo(58, 56, -1.5),
    displayMedium = titulo(44, 44, -1.0),
    displaySmall = titulo(36, 38, -0.8),
    headlineLarge = titulo(32, 36, -0.6),
    headlineMedium = titulo(28, 32, -0.4),
    headlineSmall = titulo(24, 28, -0.3),
    titleLarge = titulo(22, 28, -0.2),
    titleMedium = titulo(18, 24, 0.0),
    titleSmall = titulo(15, 20, 0.0),
    // Texto normal
    bodyLarge = texto(16, 24),
    bodyMedium = texto(14, 20),
    bodySmall = texto(12, 16),
    // Botones y etiquetas (las de los campos van en mayúsculas)
    labelLarge = texto(15, 20, FontWeight.Bold, 0.2),
    labelMedium = texto(12, 16, FontWeight.Bold, 1.0),
    labelSmall = texto(11, 14, FontWeight.SemiBold, 0.8),
)
