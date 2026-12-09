package com.pamn.foco.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Sombra sólida neo-brutalista: una copia de la forma, sin desenfoque,
 * desplazada [offset] hacia abajo y a la derecha.
 *
 * Va ANTES de background() en la cadena de modificadores para que quede
 * dibujada por debajo del componente.
 */
fun Modifier.hardShadow(color: Color, offset: Dp, shape: Shape): Modifier = drawBehind {
    val px = offset.toPx()
    if (px > 0f) {
        val outline = shape.createOutline(size, layoutDirection, this)
        translate(left = px, top = px) {
            drawOutline(outline = outline, color = color)
        }
    }
}

/**
 * Efecto "pulsar" de los botones y tarjetas: al pulsar, el componente baja
 * hasta tapar su sombra. Devuelve cuánto se ha desplazado (de 0 a [maxOffset]).
 */
@Composable
internal fun animatePress(
    interactionSource: InteractionSource,
    maxOffset: Dp,
    enabled: Boolean,
): State<Dp> {
    val pressed by interactionSource.collectIsPressedAsState()
    return animateDpAsState(
        targetValue = if (pressed && enabled) maxOffset else 0.dp,
        animationSpec = tween(durationMillis = 90),
        label = "press",
    )
}
