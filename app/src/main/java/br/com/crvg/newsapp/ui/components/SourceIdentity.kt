package br.com.crvg.newsapp.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.crvg.newsapp.R
import br.com.crvg.newsapp.ui.theme.LocalClubPalette

@Composable
fun SourceIdentity(sourceId: String?, sourceName: String, modifier: Modifier = Modifier, showHandle: Boolean = false) {
    val palette = LocalClubPalette.current
    val domain = when (sourceId) {
        "netvasco" -> "netvasco.com.br"
        "ge-vasco" -> "ge.globo.com"
        "youtube-avascainos" -> "youtube.com"
        "youtube-cazetv" -> "cazetv.com"
        "google-vasco" -> "news.google.com"
        "youtube-vascotv", "youtube-pedrosa", "youtube-garone", "youtube-futebol-maximo" -> "youtube.com"
        else -> null
    }
    val monogram = sourceName.trim().split(Regex("\\s+")).take(2).mapNotNull { it.firstOrNull()?.toString() }.joinToString("").uppercase().take(2).ifBlank { "N" }
    val handle = when (sourceId) {
        "youtube-vascotv" -> "@vascodagama2108"
        "youtube-pedrosa" -> "@Canaldopedrosa"
        "youtube-garone" -> "@CanaldoGarone"
        "youtube-avascainos" -> "@avascainos"
        "youtube-futebol-maximo" -> "@futebolmaximo"
        else -> null
    }
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.size(32.dp).clip(CircleShape).background(palette.surfaceElevated), contentAlignment = Alignment.Center) {
            Text(monogram, color = palette.textPrimary, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            if (!domain.isNullOrBlank() && domain.matches(Regex("[A-Za-z0-9.-]+"))) {
                coil.compose.AsyncImage("https://www.google.com/s2/favicons?domain=$domain&sz=128", sourceName,
                    Modifier.size(32.dp).clip(CircleShape))
            }
        }
        androidx.compose.foundation.layout.Column(Modifier.weight(1f)) {
            Text(sourceName, color = palette.textPrimary, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (showHandle && handle != null) Text(handle, color = Color.Gray, style = MaterialTheme.typography.labelSmall, maxLines = 1)
        }
    }
}
