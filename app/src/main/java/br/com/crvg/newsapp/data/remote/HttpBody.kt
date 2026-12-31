package br.com.crvg.newsapp.data.remote

import okhttp3.ResponseBody
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.nio.charset.Charset

/** Lê no máximo [max] bytes: uma página gigante não pode derrubar o app por falta de memória. */
internal fun ResponseBody.readAtMost(max: Long = MAX_BODY_BYTES): ByteArray {
    val source = source()
    source.request(max)
    return source.buffer.readByteArray(minOf(source.buffer.size, max))
}

internal const val MAX_BODY_BYTES = 4L * 1024 * 1024

/** Usa a codificação do servidor ou, na falta dela, a declarada no próprio XML. Sem isso, os acentos quebram. */
internal fun decodeXml(bytes: ByteArray, fromServer: Charset?): String {
    val declared = Regex("""encoding=["']([\w.:-]+)["']""").find(String(bytes, 0, minOf(bytes.size, 200), Charsets.ISO_8859_1))?.groupValues?.get(1)
    val charset = fromServer ?: declared?.let { runCatching { Charset.forName(it) }.getOrNull() } ?: Charsets.UTF_8
    return String(bytes, charset).removePrefix("\uFEFF")
}

/** Motivo curto e em português, porque aparece em Ajustes > Fontes de notícias. */
internal fun failureReason(error: Exception): String = when {
    error is UnknownHostException -> "sem internet"
    error is SocketTimeoutException -> "demorou demais"
    error.message?.startsWith("HTTP ") == true -> "o site recusou, ${error.message}"
    else -> "falha na conexão"
}
