package br.com.crvg.newsapp.ui.components

import android.provider.Settings
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import br.com.crvg.newsapp.ui.theme.ClubColorPalettes
import br.com.crvg.newsapp.ui.theme.LocalClubPalette
import br.com.crvg.newsapp.ui.theme.confetti
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

private const val DURATION_MS = 4_500f
internal const val CONFETTI_PIECES = 84
private const val RED_EVERY = 12

internal class ConfettiPiece(val x: Float, val start: Float, val speed: Float, val sway: Float, val spin: Float, val width: Float, val color: Color)

/** Quase tudo em tons neutros; um vermelho a cada doze. */
internal fun confettiPieces(neutral: List<Color>, seed: Int): List<ConfettiPiece> = Random(seed).let { random ->
    List(CONFETTI_PIECES) { i ->
        ConfettiPiece(random.nextFloat(), random.nextFloat() * 0.35f, 0.9f + random.nextFloat() * 0.8f, random.nextFloat() * 2 - 1,
            random.nextFloat() * 900 - 450, 6 + random.nextFloat() * 5, if (i % RED_EVERY == 0) ClubColorPalettes.ptbrRed else neutral[i % neutral.size])
    }
}

/** Papel picado por cima da tela por alguns segundos. Não recebe toques, então o app continua usável. */
@Composable
fun Confetti(seed: Int, onEnd: () -> Unit) {
    val context = LocalContext.current
    val neutral = LocalClubPalette.current.confetti
    val pieces = remember(seed, neutral) { confettiPieces(neutral, seed) }
    val finish by rememberUpdatedState(onEnd)
    var progress by remember(seed) { mutableFloatStateOf(0f) }
    LaunchedEffect(seed) {
        // Quem desligou as animações no Android não vê a festa.
        val animated = Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f
        if (animated) {
            val start = withFrameMillis { it }
            while (progress < 1f) withFrameMillis { progress = ((it - start) / DURATION_MS).coerceAtMost(1f) }
        }
        finish()
    }
    Canvas(Modifier.fillMaxSize()) { drawConfetti(pieces, progress) }
}

internal fun DrawScope.drawConfetti(pieces: List<ConfettiPiece>, progress: Float) = pieces.forEach { piece ->
    val fall = (progress - piece.start) * piece.speed * 1.6f
    if (fall > 0f) {
        val width = piece.width.dp.toPx()
        val center = Offset(piece.x * size.width + sin(fall * 2 * PI.toFloat() + piece.sway * 3) * piece.sway * 28.dp.toPx(), fall * (size.height + width) - width)
        // A altura varia com o giro, como papel virando no ar.
        val height = width * (0.25f + 0.45f * kotlin.math.abs(sin(fall * 9 + piece.sway)))
        rotate(piece.spin * fall, center) {
            drawRect(piece.color, Offset(center.x - width / 2, center.y - height / 2), Size(width, height), alpha = ((1f - progress) * 6).coerceIn(0f, 1f))
        }
    }
}
