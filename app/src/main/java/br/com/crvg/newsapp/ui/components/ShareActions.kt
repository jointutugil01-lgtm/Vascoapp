package br.com.crvg.newsapp.ui.components

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import br.com.crvg.newsapp.domain.model.NewsArticle
import br.com.crvg.newsapp.domain.filter.GoogleHeadlineCleaner
import br.com.crvg.newsapp.domain.util.ShareFormatter

object ShareActions {
    fun share(context: Context, article: NewsArticle): Boolean {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            val cleaned = GoogleHeadlineCleaner.clean(article.title)
            val title = if (cleaned.outlet?.equals(article.sourceName, ignoreCase = true) == true ||
                article.sourceName.contains("Google", ignoreCase = true)) cleaned.title else article.title.trim()
            putExtra(Intent.EXTRA_TEXT, ShareFormatter.format(title, article.url))
        }
        return start(context, Intent.createChooser(intent, null))
    }

    fun openOriginal(context: Context, url: String): Boolean =
        start(context, Intent(Intent.ACTION_VIEW, Uri.parse(url)))

    private fun start(context: Context, intent: Intent): Boolean = try {
        context.startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: SecurityException) {
        false
    }
}
