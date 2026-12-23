package br.com.crvg.newsapp.ui.components

import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import br.com.crvg.newsapp.ui.theme.LocalClubPalette
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun SwipeToDismissBox(onDismiss: () -> Unit, content: @Composable () -> Unit) {
    val palette = LocalClubPalette.current
    val haptic = LocalHapticFeedback.current
    val reveal = with(LocalDensity.current) { 24.dp.toPx() }
    val minimumDismiss = with(LocalDensity.current) { 96.dp.toPx() }
    val latestDismiss by rememberUpdatedState(onDismiss)
    var offset by remember { mutableFloatStateOf(0f) }
    var dragging by remember { mutableStateOf(false) }
    val displayed by animateFloatAsState(offset, if (dragging) snap() else tween(180), label = "swipe")
    Box(Modifier.fillMaxWidth().clip(ClubCardShape).pointerInput(reveal, minimumDismiss) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val held = awaitLongPressOrCancellation(down.id) ?: return@awaitEachGesture
            held.consume()
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            var totalX = 0f
            var totalY = 0f
            var horizontal = false
            try {
                while (true) {
                    val event = awaitPointerEvent()
                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                    if (!change.pressed) {
                        if (horizontal && offset >= maxOf(minimumDismiss, size.width * 0.35f)) latestDismiss()
                        break
                    }
                    val delta = change.positionChange()
                    totalX += delta.x
                    totalY += delta.y
                    if (!horizontal && totalX > 0f && totalX > abs(totalY)) horizontal = true
                    if (horizontal) {
                        dragging = true
                        offset = totalX.coerceAtLeast(0f)
                        change.consume()
                    }
                }
            } finally {
                dragging = false
                offset = 0f
            }
        }
    }) {
        val alpha = ((displayed - reveal) / (minimumDismiss - reveal)).coerceIn(0f, 1f)
        Box(Modifier.matchParentSize().background(palette.accent.copy(alpha = alpha)),
            contentAlignment = Alignment.CenterStart) {
            if (alpha > 0f) Text("Dispensar", Modifier.padding(start = 18.dp), color = palette.onAccent.copy(alpha = alpha))
        }
        Box(Modifier.offset { IntOffset(displayed.roundToInt(), 0) }) { content() }
    }
}
