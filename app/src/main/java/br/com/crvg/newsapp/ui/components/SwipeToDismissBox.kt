package br.com.crvg.newsapp.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import br.com.crvg.newsapp.ui.theme.LocalClubPalette

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SwipeToDismissBox(onDismiss: () -> Unit, content: @Composable () -> Unit) {
    val state = rememberSwipeToDismissBoxState()
    val p = LocalClubPalette.current
    val fadeDistance = with(LocalDensity.current) { 55.dp.toPx() }
    val latestDismiss by rememberUpdatedState(onDismiss)
    LaunchedEffect(state.currentValue) {
        if (state.currentValue == SwipeToDismissBoxValue.StartToEnd) latestDismiss()
    }
    SwipeToDismissBox(
        state = state,
        modifier = Modifier.fillMaxWidth(),
        enableDismissFromStartToEnd = true,
        enableDismissFromEndToStart = false,
        backgroundContent = {
            val offset = runCatching { state.requireOffset() }.getOrDefault(0f)
            val opacity = (offset / fadeDistance).coerceIn(0f, 1f)
            Box(Modifier.fillMaxSize().graphicsLayer { alpha = opacity }.background(p.accent),
                contentAlignment = Alignment.CenterStart) {
                Text("Dispensar", Modifier.padding(start = 18.dp), color = p.onAccent)
            }
        }
    ) { content() }
}

