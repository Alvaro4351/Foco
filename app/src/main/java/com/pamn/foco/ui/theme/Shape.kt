package com.pamn.foco.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/**
 * Medidas del estilo neo-brutalista. Todos los componentes de ui/components
 * las usan, así que cambiar un valor aquí cambia toda la app.
 */
object FocoDimens {
    /** Grosor de todos los bordes. */
    val Border = 3.dp

    /** Radio de campos de texto y etiquetas pequeñas. */
    val RadiusSmall = 12.dp

    /** Radio de botones y tarjetas. */
    val RadiusMedium = 14.dp

    /** Radio de diálogos y hojas inferiores. */
    val RadiusLarge = 20.dp

    /** Desplazamiento de la sombra suave (campos, tarjetas). */
    val ShadowSoft = 4.dp

    /** Desplazamiento de la sombra fuerte (botón principal). */
    val ShadowStrong = 6.dp

    /** Alto de los campos de texto. */
    val FieldHeight = 54.dp

    /** Alto de los botones. */
    val ButtonHeight = 60.dp

    /** Margen lateral de las pantallas. */
    val ScreenPadding = 24.dp
}

val Shapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(FocoDimens.RadiusSmall),
    medium = RoundedCornerShape(FocoDimens.RadiusMedium),
    large = RoundedCornerShape(FocoDimens.RadiusLarge),
    extraLarge = RoundedCornerShape(28.dp),
)
