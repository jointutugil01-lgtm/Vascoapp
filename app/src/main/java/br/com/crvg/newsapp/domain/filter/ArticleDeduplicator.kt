package br.com.crvg.newsapp.domain.filter

import java.security.MessageDigest
import br.com.crvg.newsapp.domain.util.ShareFormatter

object ArticleDeduplicator {
    const val TITLE_THRESHOLD = 0.72
    const val DEDUP_WINDOW_MS = 48L * 60 * 60 * 1000

    /** Nomes que alguns sites e canais colocam no fim do título: "Vasco vence - ge". */
    private val outlets = setOf("ge", "globo esporte", "netvasco", "gazeta esportiva", "jogada10", "espn", "espn brasil", "lance", "uol",
        "uol esporte", "vascotv", "canal do pedrosa", "canal do garone", "atencao vascainos", "futebol maximo", "cazetv", "supervasco")

    /** Tira só o nome do veículo. O resto depois do traço faz parte do assunto: "Vasco x Santos - ingressos". */
    fun normalizeHeadline(title: String): String {
        val dash = title.lastIndexOf(" - ")
        val hasOutlet = dash > 0 && TextNormalizer.normalize(title.substring(dash + 3)) in outlets
        return TextNormalizer.normalize(if (hasOutlet) title.substring(0, dash) else title)
    }

    fun normalizeUrl(url: String): String = ShareFormatter.normalizeUrl(url)

    fun articleId(normalizedUrl: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(normalizedUrl.toByteArray(Charsets.UTF_8))
        val hex = "0123456789abcdef"
        return buildString(digest.size * 2) {
            for (byte in digest) {
                val value = byte.toInt() and 0xff
                append(hex[value ushr 4])
                append(hex[value and 15])
            }
        }
    }

    /** Palavras do título. Guarde o resultado ao comparar muitos títulos: normalizar é a parte cara. */
    fun words(title: String): Set<String> = normalizeHeadline(title).split(' ').filterTo(HashSet()) { it.isNotEmpty() }

    fun similarity(a: Set<String>, b: Set<String>): Double {
        val common = a.count { it in b }
        val total = a.size + b.size - common
        return if (total == 0) 0.0 else common.toDouble() / total
    }

    fun titleSimilarity(first: String, second: String): Double = similarity(words(first), words(second))
}
