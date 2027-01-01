package br.com.crvg.newsapp.domain.util

import br.com.crvg.newsapp.domain.filter.HumorClassifier
import br.com.crvg.newsapp.domain.model.MatchEvent
import br.com.crvg.newsapp.domain.model.NewsArticle
import br.com.crvg.newsapp.domain.model.NewsCategory
import br.com.crvg.newsapp.domain.model.ReliabilityBadge
import br.com.crvg.newsapp.domain.model.SourceTier
import br.com.crvg.newsapp.domain.util.TransferTracker.Stage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class V52RulesTest {
    private val now = 1_800_000_000_000L
    private val hour = 3_600_000L
    private fun article(id: String, title: String, hoursAgo: Long = 1, summary: String = "", source: String = "ge") = NewsArticle(
        id = id, title = title, normalizedTitle = "", summary = summary, url = "https://site.test/$id", normalizedUrl = "", sourceId = source,
        sourceName = source, sourceTier = SourceTier.TIER_1, category = NewsCategory.PROFISSIONAL, reliability = ReliabilityBadge.NEUTRO,
        clickbaitScore = 0, publishedAt = now - hoursAgo * hour, fetchedAt = now)

    // Busca
    private val feed = listOf(article("1", "Diniz comanda treino", 1, "Coutinho participou da atividade."), article("2", "Philippe Coutinho renova com o Vasco", 30),
        article("3", "Semana cheia em São Januário", 2))
    private fun search(text: String) = NewsSearch().find(feed, text, now).articles.map { it.id }
    @Test fun searchIgnoresAccentsAndPutsTitleFirst() {
        assertEquals(listOf("2", "1"), search("COUTINHO"))
        assertEquals(listOf("3"), search("sao januario"))
        assertEquals(listOf("2"), search("couti renova"))
        // "Vasco" está em quase tudo: sozinho procura, acompanhado não filtra.
        assertEquals(listOf("2", "1"), search("coutinho vasco")); assertEquals(listOf("2"), search("vasco"))
    }
    @Test fun searchMatchesOnlyTheBeginningOfWords() { assertEquals(emptyList<String>(), search("mana")); assertEquals(emptyList<String>(), search("a")) }
    @Test fun searchSeesTheTextThatArrivedLater() {
        val search = NewsSearch()
        assertTrue(search.find(feed, "hernia", now).articles.isEmpty())
        assertEquals(1, search.find(feed.map { if (it.id == "3") it.copy(fullContent = "Operado de hérnia") else it }, "hernia", now).articles.size)
    }

    // Humor
    @Test fun recognizesHumorWithoutCatchingOrdinaryNews() {
        listOf("Torcida do Vasco faz memes após vitória", "Vasco provoca o Flamengo nas redes", "Web não perdoa goleada sofrida pelo rival").forEach { assertTrue(it, HumorClassifier.isHumor(it)) }
        listOf("Vasco anuncia reforço", "Diniz reclama da arbitragem", "Jogadores brincam de altinha no treino").forEach { assertFalse(it, HumorClassifier.isHumor(it)) }
    }
    @Test fun showsAtMostSevenJokesPerDay() {
        // now é 05h em Brasília; todas caem no mesmo dia.
        val jokes = List(10) { article("h$it", "Memes do dia $it").copy(publishedAt = now - it * 60_000L) }
        val kept = HumorClassifier.limit(jokes + feed)
        assertEquals(7, kept.count { HumorClassifier.isHumor(it) })
        assertTrue(kept.containsAll(feed) && kept.first().id == "h0")
    }

    // Linha do tempo
    @Test fun buildsTheStoryOfANegotiation() {
        val story = TransferStory.find(listOf(
            article("c", "Vasco encaminha contratação de Marino Hinestroza", 5), article("a", "Vasco negocia com Marino Hinestroza, do Atlético Nacional", 60),
            article("b", "Vasco faz proposta por Hinestroza", 40), article("b2", "Jogada10: proposta do Vasco por Hinestroza é oficial", 39),
            article("x", "Flamengo faz proposta por lateral", 2)), now)!!
        assertEquals("Marino Hinestroza", story.name)
        assertEquals("A negociação por Marino Hinestroza", story.headline)
        assertEquals(TransferTracker.Direction.CHEGADA, story.direction)
        assertEquals(listOf(Stage.NEGOCIACAO to "a", Stage.PROPOSTA to "b", Stage.AVANCADO to "c"), story.steps.map { it.stage to it.article.id })
        assertEquals(4, story.articleCount)
    }
    @Test fun noStoryForOldSingleOrNamelessNews() {
        assertNull(TransferStory.find(listOf(article("a", "Vasco faz proposta por Hinestroza", 2)), now))
        assertNull(TransferStory.find(listOf(article("a", "Vasco negocia com Hinestroza", 200), article("b", "Vasco faz proposta por Hinestroza", 100)), now))
        assertNull(TransferStory.find(listOf(article("a", "Vasco negocia com atacante do Cruzeiro", 9), article("b", "Vasco faz proposta por atacante do Cruzeiro", 2)), now))
        assertNull(TransferStory.find(listOf(article("a", "VASCO NEGOCIA COM ATACANTE", 9), article("b", "VASCO FAZ PROPOSTA POR ATACANTE", 2)), now))
    }

    // Dia de jogo e vitória
    private fun match(opponent: String = "Bangu", score: String? = null, home: Boolean = true, competition: String = "Carioca • 1ª rodada", kickoff: Long = now) =
        MatchEvent("m", opponent, competition, kickoff, scoreSummary = score, updatedAt = 0, isHome = home)
    @Test fun matchDayLastsUntilTheEnd() {
        assertTrue(DecisiveDay.isToday(match(), now - 5 * hour))
        assertFalse(DecisiveDay.isToday(match(), now - 6 * hour))
        assertTrue(DecisiveDay.isToday(match(), now + hour))
        assertFalse(DecisiveDay.isToday(match(), now + 3 * hour))
        assertFalse(DecisiveDay.isToday(match(score = "Vasco 1 × 0 Bangu"), now + hour))
        assertFalse(DecisiveDay.isToday(match().copy(dateLabel = "15/01"), now))
    }
    @Test fun onlyTwoRivalsAreUpsideDown() {
        assertTrue(DecisiveDay.isUpsideDown("Flamengo") && DecisiveDay.isUpsideDown("Fluminense"))
        assertFalse(DecisiveDay.isUpsideDown("Botafogo") || DecisiveDay.isUpsideDown("Vasco"))
        assertTrue(DecisiveDay.isDerby(match("Botafogo"))); assertFalse(DecisiveDay.isDerby(match("Botafogo-PB")))
    }
    @Test fun knowsWhenVascoWon() {
        assertTrue(DecisiveDay.vascoWon(match(score = "Vasco 2 × 0 Bangu")))
        assertTrue(DecisiveDay.vascoWon(match(score = "Bangu 0 × 1 Vasco", home = false)))
        assertFalse(DecisiveDay.vascoWon(match(score = "Bangu 2 × 1 Vasco", home = false)))
        assertFalse(DecisiveDay.vascoWon(match(score = "Vasco 1 × 1 Bangu")))
        assertTrue(DecisiveDay.vascoWon(match(score = "Vasco 1 × 1 Bangu", competition = "Copa do Brasil • Quartas, Vasco 4 a 2 nos pênaltis")))
        assertFalse(DecisiveDay.vascoWon(match(score = "Vasco 1 × 1 Bangu", competition = "Copa do Brasil • Quartas, Vasco 2 a 4 nos pênaltis")))
    }
}
