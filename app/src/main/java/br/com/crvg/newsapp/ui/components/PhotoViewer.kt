package br.com.crvg.newsapp.ui.components

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.core.view.WindowCompat
import kotlinx.coroutines.launch
import me.saket.telephoto.zoomable.ZoomSpec
import me.saket.telephoto.zoomable.coil.ZoomableAsyncImage
import me.saket.telephoto.zoomable.rememberZoomableImageState
import me.saket.telephoto.zoomable.rememberZoomableState
import kotlin.math.abs

/** [origin] é a posição da miniatura na tela: a foto cresce a partir dela e volta para ela. */
data class PhotoRequest(val url: String, val description: String, val origin: Rect?, val onShare: () -> Unit)

@Composable
fun PhotoViewer(photo: PhotoRequest, onClosed: () -> Unit) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val open = remember { Animatable(0f) }
    val drag = remember { Animatable(0f) }
    var closing by remember { mutableStateOf(false) }
    var controls by remember { mutableStateOf(true) }
    val zoom = rememberZoomableState(ZoomSpec(maxZoomFactor = 4f))
    val zoomed = (zoom.zoomFraction ?: 0f) > 0.01f
    val close: () -> Unit = {
        if (!closing) {
            closing = true
            scope.launch { open.animateTo(0f, tween(200)); onClosed() }
        }
    }
    BackHandler(onBack = close)
    LaunchedEffect(Unit) { open.animateTo(1f, tween(250)) }
    LightStatusBarIcons()

    BoxWithConstraints(
        Modifier.fillMaxSize().draggable(
            state = rememberDraggableState { delta -> scope.launch { drag.snapTo(drag.value + delta) } },
            orientation = Orientation.Vertical,
            enabled = !zoomed && !closing,
            onDragStopped = { velocity ->
                val farEnough = abs(drag.value) > with(density) { 120.dp.toPx() }
                if (farEnough || abs(velocity) > with(density) { 900.dp.toPx() }) close() else drag.animateTo(0f, spring())
            }
        )
    ) {
        val width = constraints.maxWidth.toFloat()
        val height = constraints.maxHeight.toFloat()
        val pulled = (abs(drag.value) / (height / 2)).coerceIn(0f, 1f)
        Box(Modifier.fillMaxSize().graphicsLayer { alpha = open.value * (1f - pulled * 0.8f) }.background(Color.Black))
        ZoomableAsyncImage(
            model = photo.url,
            contentDescription = photo.description,
            state = rememberZoomableImageState(zoom),
            onClick = { controls = !controls },
            modifier = Modifier.fillMaxSize().graphicsLayer {
                val origin = photo.origin
                val size = lerp((origin?.width ?: (width * 0.92f)) / width, 1f, open.value) * (1f - pulled * 0.15f)
                scaleX = size
                scaleY = size
                translationX = lerp(origin?.let { it.center.x - width / 2 } ?: 0f, 0f, open.value)
                translationY = lerp(origin?.let { it.center.y - height / 2 } ?: 0f, 0f, open.value) + drag.value * open.value
                alpha = (open.value * 5f).coerceAtMost(1f)
            }
        )
        AnimatedVisibility(controls && !closing && pulled < 0.05f, enter = fadeIn(), exit = fadeOut()) {
            Row(
                Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.55f), Color.Transparent)))
                    .statusBarsPadding().height(56.dp).padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = close) { Icon(Icons.Default.Close, "Fechar foto", tint = Color.White) }
                IconButton(onClick = photo.onShare) { Icon(Icons.Default.Share, "Compartilhar", tint = Color.White) }
            }
        }
    }
}

@Composable
private fun LightStatusBarIcons() {
    val view = LocalView.current
    DisposableEffect(view) {
        val controller = (view.context as? Activity)?.window?.let { WindowCompat.getInsetsController(it, view) }
        val previous = controller?.isAppearanceLightStatusBars
        controller?.isAppearanceLightStatusBars = false
        onDispose { if (previous != null) controller.isAppearanceLightStatusBars = previous }
    }
}
