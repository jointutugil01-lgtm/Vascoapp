package br.com.crvg.newsapp.domain.filter

data class CleanHeadline(val title: String, val outlet: String?)

object GoogleHeadlineCleaner {
    fun clean(title: String): CleanHeadline {
        val split = title.lastIndexOf(" - ")
        if (split <= 0) return CleanHeadline(title.trim(), null)
        val outlet = title.substring(split + 3).trim()
        if (outlet.isEmpty() || outlet.length > 80 || outlet.any { it == '\n' }) {
            return CleanHeadline(title.trim(), null)
        }
        return CleanHeadline(title.substring(0, split).trim(), outlet)
    }
}
