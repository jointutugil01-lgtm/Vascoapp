package br.com.crvg.newsapp.domain.util

import br.com.crvg.newsapp.domain.filter.TextNormalizer

/** Tira do texto da notícia endereços de sites e chamadas como "Leia também". Para abrir a matéria já existe "Ler em…". */
object LinkCleaner {
    private val url = Regex("""[(\[<]?\s*\b(?:https?://|www\.|(?:[a-z0-9-]+\.)+(?:com|net|org|tv|br|co|be|ly|me|gl|gg)(?:\.[a-z]{2})?/)[^\s)\]>]+[)\]>]?""", RegexOption.IGNORE_CASE)
    private val trailingCall = Regex("""(?:\s*\[?(?:\.{3}|…)\]?)?[\s\[(]*\b(?:leia mais|continue lendo|clique aqui(?: e [^.\n]{0,80}| para [^.\n]{0,80})?)[\s.…»>→\])]*$""", RegexOption.IGNORE_CASE)
    private val calls = listOf("leia tambem", "leia mais", "veja tambem", "confira tambem", "assista tambem", "saiba mais", "clique aqui",
        "continue lendo", "siga o ", "siga a ", "siga nosso", "siga nossa", "siga nas redes", "inscreva se", "receba as noticias",
        "participe do canal", "participe do grupo", "entre no canal", "entre no grupo")
    private const val MAX_CALL_LENGTH = 200

    fun clean(text: String): String {
        if (text.isBlank()) return text
        return text.split('\n').mapNotNull(::cleanLine).joinToString("\n").replace(Regex("\n{3,}"), "\n\n").trim()
    }

    /** Devolve null quando a linha existia só para levar a outro lugar. */
    private fun cleanLine(line: String): String? {
        if (line.isBlank()) return ""
        val hadUrl = url.containsMatchIn(line)
        var result = if (hadUrl) url.replace(line, " ").replace(Regex(" {2,}"), " ").replace(Regex(" +([.,;!?])"), "$1").trim() else line
        if (hadUrl && result.split(' ').count { word -> word.any(Char::isLetterOrDigit) } < 4) return null
        if (hadUrl) result = result.trimEnd(' ', ':', '-', '–', '|', '>')
        val normalized = TextNormalizer.normalize(result) + " "
        if (result.length <= MAX_CALL_LENGTH && calls.any(normalized::startsWith)) return null
        return result.replace(trailingCall, "")
    }
}
