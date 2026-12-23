package br.com.crvg.newsapp.ui.components

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import br.com.crvg.newsapp.domain.model.NewsArticle
import br.com.crvg.newsapp.domain.util.ShareFormatter

object ShareActions {
    fun share(context: Context, article: NewsArticle): Boolean {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, ShareFormatter.format(article.title, article.normalizedUrl))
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
