package br.com.crvg.newsapp.ui.components

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.sp
import br.com.crvg.newsapp.ui.theme.LocalClubPalette
import br.com.crvg.newsapp.ui.theme.textBody

// Espaço que não quebra: as duas palavras ficam sempre juntas.
internal const val SEE_MORE = "ver\u00A0mais"
internal const val SEE_LESS = "ver\u00A0menos"
private const val COLLAPSED_LINES = 3

/**
 * Texto no padrão das redes sociais: fechado, termina em "… ver mais" dentro da terceira linha; aberto,
 * termina em "ver menos". [hasMore] indica que há mais conteúdo mesmo quando o resumo cabe inteiro.
 */
@Composable
fun PostText(collapsed: String, full: String, expanded: Boolean, hasMore: Boolean, onCut: () -> Unit, modifier: Modifier = Modifier) {
    val palette = LocalClubPalette.current
    val link = SpanStyle(color = palette.textPrimary, fontWeight = FontWeight.SemiBold)
    val style = LocalTextStyle.current.merge(TextStyle(color = palette.textBody, fontSize = 15.sp, lineHeight = 22.sp))
    val measurer = rememberTextMeasurer()
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val width = constraints.maxWidth
        val preview = remember(collapsed, hasMore, width, style, link, measurer) { preview(collapsed, hasMore, width, style, link, measurer) }
        val cut = preview.text.endsWith(SEE_MORE)
        LaunchedEffect(cut) { if (cut) onCut() }
        val text = if (expanded) buildAnnotatedString {
            append(full.trimEnd())
            if (full.isNotBlank()) append("  ")
            withStyle(link) { append(SEE_LESS) }
        } else preview
        if (text.isNotEmpty()) Text(text, Modifier.testTag("post-text"), style = style)
    }
}

private fun preview(text: String, hasMore: Boolean, width: Int, style: TextStyle, link: SpanStyle, measurer: TextMeasurer): AnnotatedString {
    val plain = text.replace(Regex("\\s+"), " ").trim()
    val constraints = Constraints(maxWidth = width)
    fun withLink(value: String) = buildAnnotatedString {
        val start = value.trimEnd(' ', '.', ',', ';', ':', '…', '-')
        if (start.isNotEmpty()) append("$start… ")
        withStyle(link) { append(SEE_MORE) }
    }
    val layout = measurer.measure(AnnotatedString(plain), style, constraints = constraints)
    if (layout.lineCount <= COLLAPSED_LINES && !hasMore) return AnnotatedString(plain)
    var kept = if (layout.lineCount > COLLAPSED_LINES) plain.take(layout.getLineEnd(COLLAPSED_LINES - 1)) else plain
    while (kept.isNotEmpty() && measurer.measure(withLink(kept), style, constraints = constraints).lineCount > COLLAPSED_LINES) {
        val space = kept.trimEnd().lastIndexOf(' ')
        kept = if (space > 0) kept.take(space) else kept.dropLast(1)
    }
    return withLink(kept)
}
