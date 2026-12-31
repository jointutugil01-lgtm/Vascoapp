package br.com.crvg.newsapp.data.remote

import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.IOException
import java.net.UnknownHostException

class HttpBodyTest {
    @Test fun accentsSurviveTheEncodingDeclaredInTheXml() {
        val xml = """<?xml version="1.0" encoding="ISO-8859-1"?><title>São Januário</title>"""
        assertEquals(xml, decodeXml(xml.toByteArray(Charsets.ISO_8859_1), null))
        assertEquals("São Januário", decodeXml("São Januário".toByteArray(), null))
        assertEquals("São Januário", decodeXml("\uFEFFSão Januário".toByteArray(), Charsets.UTF_8))
    }

    @Test fun hugePagesAreCut() = assertEquals(10, ByteArray(1_000).toResponseBody(null).readAtMost(10).size)

    @Test fun failuresAreShownInPortuguese() {
        assertEquals("sem internet", failureReason(UnknownHostException("Unable to resolve host")))
        assertEquals("o site recusou, HTTP 403", failureReason(IOException("HTTP 403")))
        assertEquals("falha na conexão", failureReason(IOException("unexpected end of stream")))
    }
}
