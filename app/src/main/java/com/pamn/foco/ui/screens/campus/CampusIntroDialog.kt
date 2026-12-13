package com.pamn.foco.ui.screens.campus

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.pamn.foco.ui.components.FocoButton
import com.pamn.foco.ui.components.FocoCard
import com.pamn.foco.ui.theme.FocoTheme
import kotlinx.coroutines.launch

private data class IntroPage(
    val icon: ImageVector,
    val color: @Composable () -> Color,
    val title: String,
    val text: String,
)

private val pages = listOf(
    IntroPage(
        icon = Icons.Rounded.School,
        color = { MaterialTheme.colorScheme.tertiary },
        title = "TU CAMPUS, EN FOCO.",
        text = "Tus entregas y exámenes del Campus Virtual aparecen solos como tareas, " +
            "con su fecha límite y su recordatorio. Nada de apuntarlos a mano.",
    ),
    IntroPage(
        icon = Icons.Rounded.Link,
        color = { MaterialTheme.colorScheme.secondary },
        title = "SOLO UNA VEZ.",
        text = "En el Campus ve a Calendario → Exportar calendario. Elige «Todos los eventos» " +
            "y el periodo de eventos recientes y próximos, pulsa «Obtener URL del calendario» y cópiala.",
    ),
    IntroPage(
        icon = Icons.Rounded.Lock,
        color = { FocoTheme.colors.blue },
        title = "TU ENLACE ES PERSONAL.",
        text = "Solo lo usamos para leer tu calendario cada pocas horas. Nadie más puede verlo " +
            "y puedes desconectarlo cuando quieras.",
    ),
)

/** Explicación de 3 páginas que sale la primera vez que se entra al Campus Virtual. */
@Composable
fun CampusIntroDialog(onClose: () -> Unit) {
    val pagerState = rememberPagerState { pages.size }
    val scope = rememberCoroutineScope()
    val isLast = pagerState.currentPage == pages.lastIndex

    Dialog(onDismissRequest = onClose) {
        FocoCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(20.dp)) {
            HorizontalPager(state = pagerState, modifier = Modifier.fillMaxWidth()) { index ->
                IntroPageContent(pages[index])
            }

            Spacer(Modifier.height(16.dp))
            PageDots(
                count = pages.size,
                current = pagerState.currentPage,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
            Spacer(Modifier.height(16.dp))

            FocoButton(
                text = if (isLast) "Empezar" else "Siguiente",
                onClick = {
                    if (isLast) onClose() else scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                },
                trailingIcon = Icons.AutoMirrored.Rounded.ArrowForward,
                modifier = Modifier.fillMaxWidth(),
            )
            if (!isLast) {
                TextButton(onClick = onClose, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    Text("Saltar", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun IntroPageContent(page: IntroPage) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .background(page.color(), MaterialTheme.shapes.medium)
                .border(3.dp, FocoTheme.colors.border, MaterialTheme.shapes.medium),
            contentAlignment = Alignment.Center,
        ) {
            Icon(page.icon, contentDescription = null, tint = FocoTheme.colors.onAccent, modifier = Modifier.size(32.dp))
        }
        Spacer(Modifier.height(20.dp))
        Text(page.title, style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(8.dp))
        Text(
            page.text,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun PageDots(count: Int, current: Int, modifier: Modifier = Modifier) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.semantics { contentDescription = "Página ${current + 1} de $count" },
    ) {
        repeat(count) { index ->
            Box(
                modifier = Modifier
                    .size(if (index == current) 12.dp else 8.dp)
                    .background(
                        if (index == current) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                        CircleShape,
                    ),
            )
        }
    }
}
