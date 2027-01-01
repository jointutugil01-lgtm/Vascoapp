package br.com.crvg.newsapp.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.crvg.newsapp.R
import br.com.crvg.newsapp.domain.model.AppSettings
import br.com.crvg.newsapp.domain.model.MatchEvent
import br.com.crvg.newsapp.domain.model.SyncStatus
import br.com.crvg.newsapp.domain.util.CountdownFormatter
import br.com.crvg.newsapp.domain.util.DecisiveDay
import br.com.crvg.newsapp.ui.theme.LocalClubPalette

val FeedHeaderHeight = 64.dp

@Composable
fun FeedHeader(match: MatchEvent?, settings: AppSettings, syncing: Boolean, now: Long, onOpenGames: () -> Unit) {
    val p = LocalClubPalette.current
    Column(Modifier.fillMaxWidth().background(p.bg)) {
        Row(Modifier.fillMaxWidth().heightIn(min = FeedHeaderHeight).padding(horizontal = 16.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.app_name), Modifier.testTag("app-name"), color = p.textPrimary,
                    style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, maxLines = 1, softWrap = false)
                Text(syncText(settings, syncing, now), Modifier.testTag("sync-text"), color = p.textSecondary,
                    style = MaterialTheme.typography.bodySmall, maxLines = 2)
            }
            if (match != null) NextMatchPill(match, now, onOpenGames)
        }
        HorizontalDivider(color = p.border, thickness = 0.5.dp)
    }
}

@Composable
private fun NextMatchPill(match: MatchEvent, now: Long, onClick: () -> Unit) {
    val p = LocalClubPalette.current
    val status = if (match.hasTime) CountdownFormatter.short(match.kickoffEpochMs, now) else "sem horário"
    Surface(onClick = onClick, shape = CircleShape, color = p.surfaceElevated, border = BorderStroke(1.dp, p.border),
        modifier = Modifier.semantics { contentDescription = "Próximo jogo: ${match.pairing}. Abrir Jogos" }) {
        Row(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ClubCrest(match.homeTeam, match.isHome, size = 28.dp, flipped = DecisiveDay.isUpsideDown(match.homeTeam))
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(match.dateLabel ?: UiFormatters.postDateTime(match.kickoffEpochMs), Modifier.testTag("pill-date"), color = p.textPrimary,
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"), fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                if (status != null) Text(status, color = if (status == "AO VIVO") p.accent else p.textSecondary,
                    style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false)
            }
            ClubCrest(match.awayTeam, !match.isHome, size = 28.dp, flipped = DecisiveDay.isUpsideDown(match.awayTeam))
        }
    }
}

internal fun syncText(settings: AppSettings, syncing: Boolean, now: Long): String = when {
    syncing -> "Atualizando…"
    settings.lastSyncEpochMs <= 0L -> "Aguardando notícias"
    settings.lastSyncStatus == SyncStatus.FAILED -> "Sem conexão"
    else -> "Atualizado " + UiFormatters.relative(settings.lastSyncEpochMs, now).replaceFirstChar { it.lowercase() }
}
