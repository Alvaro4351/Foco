package com.pamn.foco.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.pamn.foco.ui.theme.FocoDimens
import com.pamn.foco.ui.theme.FocoTheme

enum class FocoButtonStyle {
    /** Rosa con sombra fuerte. Una sola por pantalla (la acción principal). */
    Primary,

    /** Superficie con borde y sombra suave. */
    Secondary,
}

/**
 * Botón neo-brutalista. Al pulsarlo se hunde sobre su sombra.
 *
 * @param containerColor para botones de acento (amarillo, menta...); si es
 *   null se usa el color del [style].
 * @param loading muestra un indicador de progreso y desactiva el clic.
 */
@Composable
fun FocoButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: FocoButtonStyle = FocoButtonStyle.Primary,
    containerColor: Color? = null,
    enabled: Boolean = true,
    loading: Boolean = false,
    leadingIcon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
) {
    val isPrimary = style == FocoButtonStyle.Primary
    val shape = MaterialTheme.shapes.medium
    val background = containerColor
        ?: if (isPrimary) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
    val contentColor = when {
        containerColor == MaterialTheme.colorScheme.error -> MaterialTheme.colorScheme.onError // "Cerrar sesión"
        isPrimary || containerColor != null -> FocoTheme.colors.onAccent
        else -> MaterialTheme.colorScheme.onSurface
    }
    val shadowColor = if (isPrimary) FocoTheme.colors.shadow else FocoTheme.colors.shadowSoft
    val maxShadow = if (isPrimary) FocoDimens.ShadowStrong else FocoDimens.ShadowSoft
    val textStyle = if (isPrimary) MaterialTheme.typography.titleMedium else MaterialTheme.typography.labelLarge

    val clickable = enabled && !loading
    val interactionSource = remember { MutableInteractionSource() }
    val press by animatePress(interactionSource, maxShadow, clickable)
    val shadow = if (enabled) maxShadow - press else 0.dp

    Box(
        modifier = modifier
            .alpha(if (enabled) 1f else 0.5f)
            .heightIn(min = if (isPrimary) FocoDimens.ButtonHeight else FocoDimens.FieldHeight)
            .offset { IntOffset(press.roundToPx(), press.roundToPx()) }
            .hardShadow(shadowColor, shadow, shape)
            .background(background, shape)
            .border(FocoDimens.Border, FocoTheme.colors.border, shape)
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null, // el "hundirse" ya es el feedback visual
                enabled = clickable,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                color = contentColor,
                strokeWidth = 3.dp,
            )
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (leadingIcon != null) {
                    Icon(leadingIcon, contentDescription = null, tint = contentColor, modifier = Modifier.size(22.dp))
                }
                Text(
                    text = text,
                    style = textStyle,
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (trailingIcon != null) {
                    Icon(trailingIcon, contentDescription = null, tint = contentColor, modifier = Modifier.size(22.dp))
                }
            }
        }
    }
}
