package br.com.crvg.newsapp.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.crvg.newsapp.domain.model.NewsArticle
import br.com.crvg.newsapp.domain.util.TransferStory
import br.com.crvg.newsapp.ui.theme.LocalClubPalette
import br.com.crvg.newsapp.ui.theme.stage

/** Uma negociação contada como postagem do feed. Tocar numa etapa abre a notícia dela. */
@Composable
fun TransferStoryCard(stories: List<TransferStory>, onOpen: (NewsArticle) -> Unit, modifier: Modifier = Modifier) {
    val p = LocalClubPalette.current
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    val story = stories.firstOrNull { it.name == selected } ?: stories.first()
    Column(modifier.fillMaxWidth().testTag("transfer-story")) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.size(40.dp).clip(CircleShape).background(p.surfaceElevated).border(0.5.dp, p.border, CircleShape), contentAlignment = Alignment.Center) {
                    Icon(story.direction.icon, null, Modifier.size(22.dp), tint = p.textPrimary)
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text("Linha do tempo", color = p.textPrimary, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text("Mercado da bola · ${UiFormatters.postDateTime(story.updatedAt)}", color = p.textSecondary, style = MaterialTheme.typography.bodySmall, maxLines = 1)
                }
            }
            Text(story.headline, Modifier.padding(top = 12.dp, bottom = 8.dp), color = p.textPrimary,
                fontSize = 17.sp, lineHeight = 23.sp, fontWeight = FontWeight.Bold)
            story.steps.forEachIndexed { index, step ->
                val last = index == story.steps.lastIndex
                val color = p.stage(step.stage)
                Row(Modifier.fillMaxWidth().clickable(onClickLabel = "Abrir a notícia") { onOpen(step.article) }.drawBehind {
                    val x = 6.dp.toPx(); val dot = 17.dp.toPx()
                    val from = if (index == 0) dot else 0f; val to = if (last) dot else size.height
                    drawLine(p.border, Offset(x, from), Offset(x, to), 2.dp.toPx())
                    drawCircle(p.bg, 7.dp.toPx(), Offset(x, dot))
                    drawCircle(color, (if (last) 6 else 4).dp.toPx(), Offset(x, dot))
                }.padding(start = 26.dp, top = 8.dp, bottom = 8.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("${step.stage.label()}  ·  ${UiFormatters.postDateTime(step.article.publishedAt)}", color = color,
                            style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, maxLines = 1)
                        Text(step.article.title, color = if (last) p.textPrimary else p.textSecondary, style = MaterialTheme.typography.bodyMedium,
                            maxLines = 2, overflow = TextOverflow.Ellipsis)
                        val origin = listOfNotNull(step.article.sourceName, "em ${step.sources} fontes".takeIf { step.sources > 1 }, "rumor".takeIf { step.rumor }).joinToString(" · ")
                        Text(origin, color = p.textSecondary, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            if (stories.size > 1) Row(Modifier.fillMaxWidth().padding(top = 8.dp).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                stories.forEach { other ->
                    FilterChip(selected = other == story, onClick = { selected = other.name }, label = { Text(other.name, maxLines = 1) }, shape = CircleShape,
                        leadingIcon = { Icon(other.direction.icon, null, Modifier.size(14.dp)) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = p.textPrimary, selectedLabelColor = p.bg, selectedLeadingIconColor = p.bg))
                }
            }
        }
        HorizontalDivider(color = p.border.copy(alpha = 0.75f), thickness = 0.5.dp)
    }
}
