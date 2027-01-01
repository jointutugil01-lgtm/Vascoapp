package br.com.crvg.newsapp.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import br.com.crvg.newsapp.ui.theme.LocalClubPalette

@Composable
fun FeedLoadingSkeletons() {
    val palette = LocalClubPalette.current
    val transition = rememberInfiniteTransition(label = "feed-skeleton")
    val offset by transition.animateFloat(
        initialValue = -240f,
        targetValue = 520f,
        animationSpec = infiniteRepeatable(tween(1_100), RepeatMode.Restart),
        label = "feed-skeleton-shimmer"
    )
    val brush = Brush.linearGradient(
        colors = listOf(palette.surfaceElevated, palette.border, palette.surfaceElevated),
        start = androidx.compose.ui.geometry.Offset(offset, 0f),
        end = androidx.compose.ui.geometry.Offset(offset + 240f, 120f)
    )
    // Mesmo desenho do cartão de notícia, para nada pular quando o conteúdo chega.
    Column(Modifier.semantics { contentDescription = "Carregando notícias" }) {
        repeat(3) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.size(40.dp).clip(CircleShape).background(brush))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(Modifier.fillMaxWidth(0.4f).height(12.dp).clip(CircleShape).background(brush))
                        Box(Modifier.fillMaxWidth(0.25f).height(10.dp).clip(CircleShape).background(brush))
                    }
                }
                Box(Modifier.fillMaxWidth().height(16.dp).clip(CircleShape).background(brush))
                Box(Modifier.fillMaxWidth(0.7f).height(16.dp).clip(CircleShape).background(brush))
                Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(16.dp)).background(brush))
            }
            HorizontalDivider(color = palette.border, thickness = 0.5.dp)
        }
    }
}
