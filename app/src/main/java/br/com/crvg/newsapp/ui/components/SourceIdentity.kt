package br.com.crvg.newsapp.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import br.com.crvg.newsapp.domain.model.SourceProfile
import br.com.crvg.newsapp.domain.model.SourceProfiles
import br.com.crvg.newsapp.ui.theme.LocalClubPalette
import coil.compose.AsyncImage

@Composable
fun rememberSourceProfile(sourceId: String?, sourceName: String): SourceProfile {
    val images = LocalRemoteImages.current
    return remember(images, sourceId, sourceName) {
        images?.profile(sourceId, sourceName) ?: SourceProfiles.of(sourceId, sourceName, null, null)
    }
}

/** Foto publicada pelo próprio autor. Sem ela, um ícone neutro: nunca uma marca inventada. */
@Composable
fun SourceAvatar(profile: SourceProfile, size: Dp = 40.dp) {
    val palette = LocalClubPalette.current
    val images = LocalRemoteImages.current
    val context = LocalContext.current
    val url = key(profile.key) {
        val found by produceState(images?.cachedAvatar(profile), images) {
            images?.avatar(profile)?.let { value = it }
        }
        found
    }
    Box(
        Modifier.size(size).clip(CircleShape).background(palette.surfaceElevated).border(0.5.dp, palette.border, CircleShape)
            .clickable(enabled = profile.pageUrl != null, onClickLabel = "Abrir a página de ${profile.name}") {
                profile.pageUrl?.let { ShareActions.openOriginal(context, it) }
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(Icons.Outlined.Newspaper, contentDescription = null, tint = palette.textSecondary, modifier = Modifier.size(size * 0.5f))
        if (url != null) AsyncImage(url, "Foto de ${profile.name}", Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
    }
}

@Composable
fun SourceIdentity(sourceId: String?, sourceName: String, modifier: Modifier = Modifier, detail: String? = null) {
    val palette = LocalClubPalette.current
    val profile = rememberSourceProfile(sourceId, sourceName)
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        SourceAvatar(profile)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(sourceName, color = palette.textPrimary, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            val line = listOfNotNull(profile.handle, detail).joinToString(" · ")
            if (line.isNotEmpty()) Text(line, color = palette.textSecondary, style = MaterialTheme.typography.bodySmall,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
