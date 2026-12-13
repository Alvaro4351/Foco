package com.pamn.foco.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.pamn.foco.ui.theme.FocoDimens
import com.pamn.foco.ui.theme.FocoTheme

/**
 * Tarjeta neo-brutalista (por ejemplo, cada tarea de la lista).
 * Si tiene [onClick], se hunde al pulsarla como los botones.
 * Con un [containerColor] de acento (amarillo, menta...) el texto pasa a negro; sobre el rojo
 * de error usa onError, para que se lea bien en los dos modos.
 */
@Composable
fun FocoCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = MaterialTheme.shapes.medium
    val contentColor = when (containerColor) {
        MaterialTheme.colorScheme.surface -> MaterialTheme.colorScheme.onSurface
        MaterialTheme.colorScheme.error -> MaterialTheme.colorScheme.onError // blanco en claro, negro en oscuro
        else -> FocoTheme.colors.onAccent
    }
    val interactionSource = remember { MutableInteractionSource() }
    val press by animatePress(interactionSource, FocoDimens.ShadowSoft, enabled = onClick != null)

    val clickModifier = if (onClick != null) {
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = null,
            role = Role.Button,
            onClick = onClick,
        )
    } else {
        Modifier
    }

    CompositionLocalProvider(LocalContentColor provides contentColor) {
        Column(
            modifier = modifier
                .offset { IntOffset(press.roundToPx(), press.roundToPx()) }
                .hardShadow(FocoTheme.colors.shadowSoft, FocoDimens.ShadowSoft - press, shape)
                .background(containerColor, shape)
                .border(FocoDimens.Border, FocoTheme.colors.border, shape)
                .clip(shape)
                .then(clickModifier)
                .padding(contentPadding),
            content = content,
        )
    }
}
