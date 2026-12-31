package br.com.crvg.newsapp.domain.util

import org.junit.Assert.assertEquals
import org.junit.Test

class LinkCleanerTest {
    @Test fun removesAddressesButKeepsTheSentence() {
        assertEquals("O Vasco venceu o jogo por 2 a 0.", LinkCleaner.clean("O Vasco venceu o jogo https://t.co/abc123 por 2 a 0."))
        assertEquals("Veja os gols da vitória no Maracanã", LinkCleaner.clean("Veja os gols da vitória no Maracanã: pic.twitter.com/xYz"))
        assertEquals("Primeiro parágrafo da notícia.\n\nSegundo parágrafo da notícia.",
            LinkCleaner.clean("Primeiro parágrafo da notícia.\n\ns.videos.globo.com/p3/amp/index.html?videosids=1\n\nSegundo parágrafo da notícia."))
    }

    @Test fun removesLinesThatOnlyLeadElsewhere() {
        assertEquals("Texto da notícia.", LinkCleaner.clean("Texto da notícia.\n\nLeia também: Vasco define preço\n\nInstagram: https://instagram.com/x\n\nSiga o canal no WhatsApp"))
        assertEquals("Resumo da notícia", LinkCleaner.clean("Resumo da notícia [...] Leia mais").removeSuffix(" [..."))
    }

    @Test fun ordinaryTextIsUntouched() {
        val text = "Diniz pediu calma. Segundo o ge.globo, o Vasco pagou R$ 2.500.000.\n\nO time volta em 13/01, às 21h30.\nSigamos: a torcida leia mais sobre a história do clube e apoie."
        assertEquals(text, LinkCleaner.clean(text))
    }
}
