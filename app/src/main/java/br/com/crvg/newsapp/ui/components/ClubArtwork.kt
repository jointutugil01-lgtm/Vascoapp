package br.com.crvg.newsapp.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalContext
import coil.compose.AsyncImage
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.crvg.newsapp.R
import br.com.crvg.newsapp.domain.filter.TextNormalizer
import br.com.crvg.newsapp.domain.util.ClubCrestSlug
import br.com.crvg.newsapp.ui.theme.LocalClubPalette
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

@Composable
fun CrossMark(modifier: Modifier = Modifier, color: Color = Color.White) {
    Image(painterResource(R.drawable.ic_club_mark), contentDescription = null,
        modifier = modifier, colorFilter = ColorFilter.tint(color))
}

private fun clubColors(name: String): Pair<Color, Color> = when (TextNormalizer.normalize(name)) {
    "madureira" -> Color(0xFF234C8B) to Color(0xFF77203C)
    "boavista" -> Color(0xFF006443) to Color(0xFF174D38)
    "botafogo", "americano", "corinthians", "atletico mg", "atletico mineiro" -> Color(0xFF171717) to Color(0xFF55555B)
    "fluminense" -> Color(0xFF7A1533) to Color(0xFF006443)
    "portuguesa rj", "portuguesa" -> Color(0xFF006437) to Color(0xFF9F1731)
    "vitoria" -> Color(0xFFB60926) to Color(0xFF19191C)
    "palmeiras" -> Color(0xFF006437) to Color(0xFF123B29)
    "flamengo" -> Color(0xFFB60926) to Color(0xFF19191C)
    "sao paulo" -> Color(0xFFB51630) to Color(0xFF222228)
    "bahia" -> Color(0xFF1254A1) to Color(0xFFBD1835)
    "gremio" -> Color(0xFF168CC0) to Color(0xFF172C40)
    else -> Color(0xFF34343E) to Color(0xFF191920)
}

@Composable
fun ClubCrest(name: String, isVasco: Boolean, modifier: Modifier = Modifier, crestUrl: String? = null) {
    val context = LocalContext.current
    val palette = LocalClubPalette.current
    val normalized = TextNormalizer.normalize(name)
    val colors = clubColors(name)
    val short = when (normalized) {
        "madureira" -> "MAD"
        "boavista" -> "BOA"
        "botafogo" -> "BOT"
        "fluminense" -> "FLU"
        "americano" -> "AME"
        "portuguesa rj", "portuguesa" -> "POR"
        "vitoria" -> "VIT"
        else -> normalized.split(" ").filter { it.isNotBlank() }.let { words ->
            if (words.size > 1) words.take(3).joinToString("") { it.take(1) }
            else words.firstOrNull().orEmpty().take(3)
        }.uppercase()
    }
    val crestSlug = ClubCrestSlug.from(name)
    val crestId = remember(crestSlug) { context.resources.getIdentifier("crest_$crestSlug", "drawable", context.packageName) }
    Box(modifier.requiredSize(46.dp).clip(RoundedCornerShape(15.dp)).background(
        if (isVasco) Brush.linearGradient(listOf(Color(0xFF23232A), Color(0xFF08080B)))
        else Brush.linearGradient(listOf(colors.first, colors.second))
    ), contentAlignment = Alignment.Center) {
        if (crestId != 0) AsyncImage(model = crestId, contentDescription = "Escudo de $name", modifier = Modifier.fillMaxSize())
        else if (isVasco) CrossMark(Modifier.requiredSize(34.dp), palette.accent)
        else Text(short, color = if (normalized == "madureira") Color(0xFFFFD54F) else Color.White,
            fontSize = 13.sp, fontWeight = FontWeight.Black)
        val safeCrestUrl = crestUrl?.trim()?.takeIf { it.toHttpUrlOrNull()?.scheme == "https" }
        if (!isVasco && safeCrestUrl != null) {
            AsyncImage(model = safeCrestUrl, contentDescription = "Escudo de $name", modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(15.dp)))
        }
    }
}
