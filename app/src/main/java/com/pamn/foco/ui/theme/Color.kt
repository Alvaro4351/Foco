package com.pamn.foco.ui.theme

import androidx.compose.ui.graphics.Color

/*
 * Paleta de Foco (estilo neo-brutalista).
 * Los valores salen de la guía de diseño (tabla "Colores").
 * No se usan directamente en las pantallas: se accede a ellos con
 * MaterialTheme.colorScheme.* o FocoTheme.colors.* para que cambien solos
 * entre modo claro y modo oscuro.
 */

// Neutros
val Crema = Color(0xFFF6F1E7)        // fondo claro / texto y bordes en oscuro
val Negro = Color(0xFF111111)        // texto y bordes en claro
val Blanco = Color(0xFFFFFFFF)       // superficie clara
val Carbon = Color(0xFF141416)       // fondo oscuro
val CarbonClaro = Color(0xFF202024)  // superficie oscura
val Piedra = Color(0xFF4A463F)       // texto secundario claro
val Arena = Color(0xFFB8B2A6)        // texto secundario oscuro
val GrisSombra = Color(0xFF4A4A52)   // sombra suave en oscuro

// Acentos (iguales en ambos modos, siempre con texto negro encima)
val Rosa = Color(0xFFFF7AB6)         // primario
val RosaOscuro = Color(0xFFB83A73)   // subrayado del titular en oscuro
val Amarillo = Color(0xFFFFD23F)     // secundario
val Menta = Color(0xFF8BE9C1)        // terciario
val Azul = Color(0xFF9BB7FF)         // acento extra

// Error
val ErrorClaro = Color(0xFFD7263D)
val ErrorOscuro = Color(0xFFFF6B6B)
