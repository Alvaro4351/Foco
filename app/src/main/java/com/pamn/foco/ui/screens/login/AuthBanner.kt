package com.pamn.foco.ui.screens.login

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.pamn.foco.domain.model.AppError
import com.pamn.foco.ui.components.FocoCard

// Aviso de las pantallas de login y registro: rojo para errores, menta para avisos.
// liveRegion hace que TalkBack lo lea en cuanto aparece.
@Composable
fun AuthBanner(
    text: String,
    isError: Boolean,
    modifier: Modifier = Modifier,
) {
    FocoCard(
        modifier = modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite },
        containerColor = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.tertiary,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Text(text = text, style = MaterialTheme.typography.labelLarge)
    }
}

internal fun Throwable.userMessage(): String =
    (this as? AppError)?.userMessage ?: AppError.Unknown(this).userMessage
