package com.pamn.foco.ui.theme

import androidx.compose.ui.graphics.Color

/*
 * Paleta de Foco (estilo neo-brutalista).
 * Los valores salen de la guía de diseño (tabla "Colores").
 * No se usan directamente en las pantallas: se accede a ellos con
 * MaterialTheme.colorScheme.* o FocoTheme.colors.* para que cambien solos
 * entre modo claro y modo oscuro.
 */

// Neutros del modo claro
val Crema = Color(0xFFF6F1E7)        // fondo claro
val Negro = Color(0xFF111111)        // texto y bordes en claro
val Blanco = Color(0xFFFFFFFF)       // superficie clara
val Piedra = Color(0xFF4A463F)       // texto secundario claro

// Modo oscuro "Medianoche y oro": azul noche en vez de negro, bordes dorados
// y sombras más oscuras que el fondo (las claras de antes cansaban la vista)
val Medianoche = Color(0xFF0F1A2B)       // fondo oscuro
val MedianocheClaro = Color(0xFF17253B)  // superficie oscura
val SombraNoche = Color(0xFF060C16)      // sombra suave en oscuro
val Marfil = Color(0xFFF4ECDC)           // texto en oscuro (14,9:1 sobre el fondo)
val Niebla = Color(0xFFAEB8CA)           // texto secundario en oscuro (7,7:1)
val Oro = Color(0xFFF2C14E)              // primario en oscuro (texto negro encima)
val OroBorde = Color(0xFFD9B45A)         // bordes y sombra fuerte en oscuro
val OroOscuro = Color(0xFF8A6A1F)        // subrayado del titular en oscuro

// Acentos (iguales en ambos modos, siempre con texto negro encima)
val Rosa = Color(0xFFFF7AB6)         // primario en claro y prioridad alta
val Amarillo = Color(0xFFFFD23F)     // secundario
val Menta = Color(0xFF8BE9C1)        // terciario
val Azul = Color(0xFF9BB7FF)         // acento extra

// Error. El claro se oscureció para llegar a WCAG AA: 5,7:1 sobre crema y 6,5:1 con
// texto blanco encima (el anterior, #D7263D, daba 4,4:1 y 3,8:1 con texto negro)
val ErrorClaro = Color(0xFFB81C31)
val ErrorOscuro = Color(0xFFFF8A80)  // texto negro encima: 8,3:1
