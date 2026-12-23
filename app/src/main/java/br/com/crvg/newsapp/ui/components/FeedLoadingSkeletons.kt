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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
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
        colors = listOf(palette.surfaceElevated, palette.glass, palette.surfaceElevated),
        start = androidx.compose.ui.geometry.Offset(offset, 0f),
        end = androidx.compose.ui.geometry.Offset(offset + 240f, 120f)
    )
    repeat(4) {
        Row(
            Modifier.fillMaxWidth().clip(ClubCardShape).background(palette.surface).padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(Modifier.size(78.dp).clip(RoundedCornerShape(15.dp)).background(brush))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Box(Modifier.fillMaxWidth(0.42f).height(18.dp).clip(RoundedCornerShape(8.dp)).background(brush))
                Box(Modifier.fillMaxWidth().height(16.dp).clip(RoundedCornerShape(8.dp)).background(brush))
                Box(Modifier.fillMaxWidth(0.76f).height(16.dp).clip(RoundedCornerShape(8.dp)).background(brush))
                Spacer(Modifier.height(1.dp))
            }
        }
    }
}
