package com.pamn.foco.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pamn.foco.ui.theme.FocoDimens
import com.pamn.foco.ui.theme.FocoTheme
import com.pamn.foco.ui.theme.Negro

/**
 * Pegatina: etiqueta pequeña en mayúsculas con fondo de acento, borde y
 * sombra. Con [rotation] queda "pegada" torcida (la de "SIN EXCUSAS" va a 4°).
 * Sin rotación sirve como etiqueta de prioridad o categoría.
 */
@Composable
fun FocoSticker(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.tertiary,
    rotation: Float = 0f,
) {
    val shape = RoundedCornerShape(8.dp)
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = FocoTheme.colors.onAccent,
        modifier = modifier
            .rotate(rotation)
            .hardShadow(FocoTheme.colors.shadowSoft, 3.dp, shape)
            .background(color, shape)
            .border(FocoDimens.Border, FocoTheme.colors.border, shape)
            .padding(horizontal = 12.dp, vertical = 6.dp),
    )
}

/**
 * Titular grande con una barra de color detrás de [highlight]
 * (el "COSAS" de "TACHAR COSAS MOLA."). Si el texto salta de línea,
 * la barra se parte también.
 */
@Composable
fun FocoHeadline(
    text: String,
    modifier: Modifier = Modifier,
    highlight: String? = null,
    style: TextStyle = MaterialTheme.typography.displayLarge,
    color: Color = MaterialTheme.colorScheme.onBackground,
    highlightColor: Color = FocoTheme.colors.highlight,
) {
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    val start = if (highlight.isNullOrEmpty()) -1 else text.indexOf(highlight)
    val end = if (start >= 0) start + highlight!!.length else -1

    Text(
        text = text,
        style = style,
        color = color,
        onTextLayout = { layout = it },
        modifier = modifier.drawBehind {
            val l = layout ?: return@drawBehind
            if (start < 0) return@drawBehind
            val pad = 4.dp.toPx()
            val firstLine = l.getLineForOffset(start)
            val lastLine = l.getLineForOffset(end - 1)
            for (line in firstLine..lastLine) {
                val from = maxOf(start, l.getLineStart(line))
                val to = minOf(end, l.getLineEnd(line, visibleEnd = true))
                if (from >= to) continue
                val left = l.getBoundingBox(from).left
                val right = l.getBoundingBox(to - 1).right
                val top = l.getLineTop(line)
                val height = l.getLineBottom(line) - top
                drawRect(
                    color = highlightColor,
                    topLeft = Offset(left - pad, top + height * 0.52f),
                    size = Size(right - left + pad * 2, height * 0.40f),
                )
            }
        },
    )
}

/** Enlace de texto subrayado ("He olvidado la contraseña"). */
@Composable
fun FocoLink(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge.copy(textDecoration = TextDecoration.Underline),
        color = MaterialTheme.colorScheme.onBackground,
        modifier = modifier
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 6.dp),
    )
}

/**
 * Logo "Diana con check": squircle rosa con borde y sombra sólida
 * (negros en claro, crema en oscuro) y dentro una diana con un check.
 * [size] incluye la sombra.
 */
@Composable
fun FocoLogo(
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
) {
    val pink = MaterialTheme.colorScheme.primary
    val border = FocoTheme.colors.border
    val shadow = FocoTheme.colors.shadow

    Canvas(modifier = modifier.size(size)) {
        val side = this.size.minDimension / 1.08f
        val shadowOffset = side * 0.08f
        val stroke = side * 0.06f
        val radius = side * 0.26f

        // Sombra sólida y squircle rosa
        drawRoundRect(
            color = shadow,
            topLeft = Offset(shadowOffset, shadowOffset),
            size = Size(side, side),
            cornerRadius = CornerRadius(radius),
        )
        drawRoundRect(
            color = pink,
            size = Size(side, side),
            cornerRadius = CornerRadius(radius),
        )
        // Borde dibujado hacia dentro
        drawRoundRect(
            color = border,
            topLeft = Offset(stroke / 2, stroke / 2),
            size = Size(side - stroke, side - stroke),
            cornerRadius = CornerRadius(radius - stroke / 2),
            style = Stroke(width = stroke),
        )

        // Diana
        val center = Offset(side / 2, side / 2)
        val ring = side * 0.30f
        drawCircle(color = Color.White, radius = ring, center = center)
        drawCircle(color = Negro, radius = ring, center = center, style = Stroke(width = side * 0.045f))
        drawCircle(color = Negro, radius = side * 0.16f, center = center)

        // Check
        val check = Path().apply {
            moveTo(center.x - side * 0.07f, center.y + side * 0.005f)
            lineTo(center.x - side * 0.02f, center.y + side * 0.055f)
            lineTo(center.x + side * 0.075f, center.y - side * 0.05f)
        }
        drawPath(
            path = check,
            color = Color.White,
            style = Stroke(width = side * 0.045f, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}

/** Logo + "foco" en minúsculas, como en la cabecera del login. */
@Composable
fun FocoWordmark(
    modifier: Modifier = Modifier,
    logoSize: Dp = 40.dp,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        FocoLogo(size = logoSize)
        Text(
            text = "foco",
            style = MaterialTheme.typography.headlineMedium.copy(letterSpacing = (-1).sp),
            color = MaterialTheme.colorScheme.onBackground,
        )
    }
}
