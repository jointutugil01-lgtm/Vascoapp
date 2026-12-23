package br.com.crvg.newsapp.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.crvg.newsapp.domain.filter.TextNormalizer
import br.com.crvg.newsapp.ui.theme.LocalClubPalette

@Composable
fun CrossMark(modifier: Modifier = Modifier, color: Color = Color.White) {
    Canvas(modifier) {
        val scale = size.minDimension / 100f
        fun point(x: Float, y: Float) = Offset(x * scale, y * scale)
        fun arm(a: Offset, b: Offset, c: Offset, d: Offset) {
            val path = Path().apply {
                moveTo(a.x, a.y); lineTo(b.x, b.y)
                quadraticTo(c.x, c.y, d.x, d.y); close()
            }
            drawPath(path, color)
        }
        arm(point(50f,44f), point(22f,10f), point(50f,22f), point(78f,10f))
        arm(point(56f,50f), point(90f,22f), point(78f,50f), point(90f,78f))
        arm(point(50f,56f), point(78f,90f), point(50f,78f), point(22f,90f))
        arm(point(44f,50f), point(10f,78f), point(22f,50f), point(10f,22f))
    }
}

private fun clubColors(name: String): Pair<Color, Color> = when (TextNormalizer.normalize(name)) {
    "corinthians" -> Color(0xFF171717) to Color(0xFF55555B)
    "atletico mg", "atletico mineiro" -> Color(0xFF171717) to Color(0xFF515156)
    "fluminense" -> Color(0xFF7A1533) to Color(0xFF006443)
    "palmeiras" -> Color(0xFF006437) to Color(0xFF123B29)
    "flamengo" -> Color(0xFFB60926) to Color(0xFF19191C)
    "botafogo" -> Color(0xFF171717) to Color(0xFF55555B)
    "sao paulo" -> Color(0xFFB51630) to Color(0xFF222228)
    "bahia" -> Color(0xFF1254A1) to Color(0xFFBD1835)
    "gremio" -> Color(0xFF168CC0) to Color(0xFF172C40)
    else -> Color(0xFF34343E) to Color(0xFF191920)
}

@Composable
fun ClubCrest(name: String, isVasco: Boolean, modifier: Modifier = Modifier) {
    val palette = LocalClubPalette.current
    val colors = clubColors(name)
    val shape = RoundedCornerShape(15.dp)
    Box(
        modifier.requiredSize(46.dp).clip(shape).background(
            if (isVasco) Brush.linearGradient(listOf(Color(0xFF23232A), Color(0xFF08080B)))
            else Brush.linearGradient(listOf(colors.first, colors.second))
        ),
        contentAlignment = Alignment.Center
    ) {
        if (isVasco) {
            CrossMark(Modifier.requiredSize(34.dp), palette.accent)
        } else {
            val words = TextNormalizer.normalize(name).split(" ").filter { it.isNotBlank() }
            val short = if (words.size > 1) words.take(3).joinToString("") { it.take(1) }
                else words.firstOrNull().orEmpty().take(3)
            Text(short.uppercase(), color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Black)
            Box(Modifier.align(Alignment.BottomCenter).requiredSize(18.dp, 2.dp).background(Color.White.copy(alpha = 0.65f)))
        }
    }
}

