package com.pamn.foco.ui.components

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.pamn.foco.ui.theme.FocoDimens
import com.pamn.foco.ui.theme.FocoTheme

/*
 * Catálogo del sistema de diseño. No es una pantalla de la app: sirve para
 * ver todos los componentes en las previews de Android Studio (claro y
 * oscuro) y comprobar que se ven como en los bocetos.
 */

@Composable
fun DesignCatalog() {
    Surface(color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(FocoDimens.ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            // Cabecera del login
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FocoWordmark()
                FocoSticker(text = "Sin excusas", rotation = 4f)
            }

            FocoHeadline(text = "TACHAR COSAS MOLA.", highlight = "COSAS")

            FocoTextField(value = "", onValueChange = {}, label = "Correo", placeholder = "tu@correo.com")
            FocoTextField(value = "secreto123", onValueChange = {}, label = "Contraseña", isPassword = true)
            FocoTextField(
                value = "correo-mal",
                onValueChange = {},
                label = "Correo con error",
                error = "Ese correo no tiene buena pinta",
            )
            FocoLink(text = "He olvidado la contraseña", onClick = {})

            FocoButton(
                text = "ENTRAR",
                onClick = {},
                trailingIcon = Icons.AutoMirrored.Rounded.ArrowForward,
                modifier = Modifier.fillMaxWidth(),
            )
            FocoButton(
                text = "Crear cuenta nueva",
                onClick = {},
                style = FocoButtonStyle.Secondary,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                FocoButton(text = "Cargando", onClick = {}, loading = true, modifier = Modifier.weight(1f))
                FocoButton(text = "Desactivado", onClick = {}, enabled = false, modifier = Modifier.weight(1f))
            }
            FocoButton(
                text = "Nueva tarea",
                onClick = {},
                containerColor = MaterialTheme.colorScheme.secondary,
                leadingIcon = Icons.Rounded.Add,
            )

            // Etiquetas
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FocoSticker(text = "Alta", color = MaterialTheme.colorScheme.primary)
                FocoSticker(text = "Media", color = MaterialTheme.colorScheme.secondary)
                FocoSticker(text = "Baja", color = MaterialTheme.colorScheme.tertiary)
                FocoSticker(text = "Clase", color = FocoTheme.colors.blue)
            }

            // Tarjetas
            FocoCard(modifier = Modifier.fillMaxWidth(), onClick = {}) {
                Text("Entregar práctica de PAMN", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Viernes 13 · 23:59",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            FocoCard(modifier = Modifier.fillMaxWidth(), containerColor = MaterialTheme.colorScheme.secondary) {
                Text("3 TAREAS PARA HOY", style = MaterialTheme.typography.titleLarge)
                Text("Una tarjeta de acento con texto negro", style = MaterialTheme.typography.bodyMedium)
            }
            FocoTextField(
                value = "",
                onValueChange = {},
                label = "Buscar",
                placeholder = "Buscar tareas",
                leadingIcon = Icons.Rounded.Search,
            )
            FocoTextField(
                value = "",
                onValueChange = {},
                label = "Descripción",
                placeholder = "Añade detalles…",
                singleLine = false,
                minLines = 3,
            )

            // Logos a varios tamaños
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                FocoLogo(size = 24.dp)
                FocoLogo(size = 40.dp)
                FocoLogo(size = 72.dp)
            }
        }
    }
}

@Preview(name = "Catálogo · claro", showBackground = true, heightDp = 1500)
@Composable
private fun DesignCatalogLightPreview() {
    FocoTheme(darkTheme = false) { DesignCatalog() }
}

@Preview(
    name = "Catálogo · oscuro",
    showBackground = true,
    heightDp = 1500,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun DesignCatalogDarkPreview() {
    FocoTheme(darkTheme = true) { DesignCatalog() }
}
