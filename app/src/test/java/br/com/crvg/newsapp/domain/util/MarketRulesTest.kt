package br.com.crvg.newsapp.domain.util

import br.com.crvg.newsapp.domain.model.MatchEvent
import br.com.crvg.newsapp.domain.model.NewsArticle
import br.com.crvg.newsapp.domain.model.NewsCategory
import br.com.crvg.newsapp.domain.model.ReliabilityBadge
import br.com.crvg.newsapp.domain.model.SourceTier
import br.com.crvg.newsapp.domain.util.TransferTracker.Direction
import br.com.crvg.newsapp.domain.util.TransferTracker.Move
import br.com.crvg.newsapp.domain.util.TransferTracker.Stage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Manchetes reais de dezembro de 2026 e janeiro de 2027, mais variações que já enganaram as regras. */
class MarketRulesTest {
    private val headlines = listOf(
        "Vasco não negocia com Amuzu e chegou a sondar o atacante Robert, do Copenhagen" to Move(null, Stage.NEGADO),
        "Vasco nega interesse em Amuzu" to Move(null, Stage.NEGADO), "Vasco não fez proposta por Amuzu" to Move(null, Stage.NEGADO),
        "São Paulo muda planos por Adson e encerra conversas com o Vasco" to Move(Direction.SAIDA, Stage.MELOU),
        "São Paulo desiste de Adson; Vasco e Tricolor divergem" to null,
        "São Paulo desiste de contratar Adson, do Vasco" to Move(Direction.SAIDA, Stage.MELOU),
        "São Paulo não deve mais contratar Adson, do Vasco" to Move(Direction.SAIDA, Stage.MELOU),
        "Vasco vê negociação por Kaio César se complicar e aumenta proposta por Amuzu" to Move(Direction.CHEGADA, Stage.PROPOSTA),
        "Proposta do Vasco a Amuzu é de R\$ 900 mil mensais de salário mais luvas" to Move(Direction.CHEGADA, Stage.PROPOSTA),
        "Amuzu já tem acordo para fechar com o Vasco por 3 anos" to Move(Direction.CHEGADA, Stage.AVANCADO),
        "Contrato de Amuzu com o Grêmio chega ao fim; Vasco tem interesse no jogador" to Move(Direction.CHEGADA, Stage.SONDAGEM),
        "Adson se reapresenta ao Vasco neste sábado" to null,
        "Vasco prepara nova proposta para contratar o lateral-direito português Dinis Pinto" to Move(Direction.CHEGADA, Stage.PROPOSTA),
        "Além de Kaio César, Vasco negocia a contratação do atacante Amuzu, do Grêmio" to Move(Direction.CHEGADA, Stage.NEGOCIACAO),
        "Vasco avança na negociação para contratar o zagueiro Gabriel Pereira" to Move(Direction.CHEGADA, Stage.AVANCADO),
        "Vasco tenta zagueiro Gabriel Pereira, mas esbarra em exigência do Copenhagen" to Move(Direction.CHEGADA, Stage.NEGOCIACAO),
        "Encaminhado com Deossa e Sosa, Vasco quer fechar reforços para iniciar reformulação no time" to Move(Direction.CHEGADA, Stage.SONDAGEM),
        "Com 5 reforços para 2027, Vasco tenta promover saídas para enxugar o elenco" to Move(Direction.SAIDA, Stage.NEGOCIACAO),
        "Vasco mapeia mercado em busca de reforços; veja as prioridades" to Move(Direction.CHEGADA, Stage.SONDAGEM),
        "Vasco segue no mercado visando a contratação de um volante com status de titular" to Move(Direction.CHEGADA, null),
        "Vasco eleva nível financeiro, evita saída de titulares e mantém base para 2027" to null,
        "Clube da Série A faz proposta de empréstimo por atacante do Vasco" to Move(Direction.SAIDA, Stage.PROPOSTA),
        "Vasco está perto de acertar a venda de meia-atacante; veja valores" to Move(Direction.SAIDA, Stage.AVANCADO),
        "Atacante voltou ao radar do Cruz-Maltino nesta janela de transferências" to Move(null, Stage.SONDAGEM),
        "Jair se despede do Vasco após quatro anos e manda recado à torcida" to Move(Direction.SAIDA, Stage.FECHADO),
        "Vasco anuncia o empréstimo de Spinelli ao Mirassol" to Move(Direction.SAIDA, Stage.FECHADO),
        "Mirassol confirma a contratação de Spinelli, do Vasco" to Move(Direction.SAIDA, Stage.FECHADO),
        "Botafogo contrata Jair, ex-Vasco" to Move(Direction.SAIDA, Stage.FECHADO),
        "Bragantino acerta com Lucas Rodrigues, alvo do Vasco" to Move(Direction.CHEGADA, Stage.MELOU),
        "Vasco desiste de Lucas Rodrigues" to Move(Direction.CHEGADA, Stage.MELOU),
        "Vasco renova com zagueiro até 2028" to Move(Direction.RENOVACAO, Stage.FECHADO),
        "Com o fim da janela, Vasco inicia tratativas por renovações e avalia futuro de atletas emprestados" to Move(Direction.RENOVACAO, Stage.NEGOCIACAO),
        "Vasco pode vender Brenner por valor inferior ao da contratação" to Move(Direction.SAIDA, Stage.SONDAGEM),
        "Vasco recusa proposta do Zenit por Rayan" to Move(Direction.SAIDA, Stage.RECUSADA),
        "Grêmio recusa proposta do Vasco por Amuzu" to Move(Direction.CHEGADA, Stage.RECUSADA),
        "Vasco aumenta oferta por Amuzu" to Move(Direction.CHEGADA, Stage.PROPOSTA),
        "Barca do Vasco já tem 11 jogadores e pode aumentar; veja a lista" to Move(Direction.SAIDA, null),
        "Vasco anuncia novidades no treino" to null,
        "Vasco avança às quartas da Copa do Brasil" to null,
        "Vasco vende todos os ingressos" to null,
        "Flamengo contrata atacante uruguaio" to null,
        "Vasco renova contrato de patrocínio" to null,
        "Vasco negocia dívida com credores" to null,
        "Diniz comanda treino fechado" to null,
        "Vasco confirma escalação para o clássico" to null,
        "Vasco busca primeira vitória fora de casa" to null,
        "Puma Rodríguez projeta 2027 no Vasco e admite incômodo com jejum de títulos" to null,
        "Vasco apresenta nova camisa" to null,
        "Torcedor interessado pode comprar" to null,
        "Time avançado cede espaços" to null,
        "Vasco não vem bem no Carioca" to null,
        "Diniz explica proposta de jogo" to null,
        "Atacante recebe proposta do Vasco" to Move(Direction.CHEGADA, Stage.PROPOSTA),
        "Vasco recebe proposta por Andrés Gómez" to Move(Direction.SAIDA, Stage.PROPOSTA),
        "Após saída de Jair, Vasco busca volante" to Move(Direction.CHEGADA, Stage.SONDAGEM),
        "Meia entra no radar do Vasco" to Move(Direction.CHEGADA, Stage.SONDAGEM),
        "Vasco investe R\$ 50 milhões em zagueiro, mas adota cautela na busca por parceiro" to null,
        "Vasco encaminha empréstimo de Adson ao São Paulo" to Move(Direction.SAIDA, Stage.AVANCADO),
        "Adson é emprestado ao São Paulo" to Move(Direction.SAIDA, Stage.FECHADO),
        "Vasco aguarda a Justiça para fechar reforços em semana decisiva da janela" to Move(Direction.CHEGADA, null),
        "Vasco mira mais opções para a defesa e para a ponta" to Move(Direction.CHEGADA, Stage.SONDAGEM),
        "Negociação avançada" to Move(null, Stage.AVANCADO),
        "Negócio melou" to Move(null, Stage.MELOU),
        "Negócio fechado e jogador assinou" to Move(null, Stage.FECHADO),
        "Vasco anuncia reforço" to Move(Direction.CHEGADA, Stage.FECHADO),
        "Vasco faz sondagem por atacante" to Move(Direction.CHEGADA, Stage.SONDAGEM),
        "Vasco envia proposta" to Move(Direction.CHEGADA, Stage.PROPOSTA),
        "Vasco encaminha contratação de Marino Hinestroza" to Move(Direction.CHEGADA, Stage.AVANCADO),
        "Janela da Série A tem o menor volume de contratações da história até 29/12; veja a lista de reforços" to Move(Direction.CHEGADA, null),
        "Cruzeiro vence o Vasco no Mineirão" to null,
        "Vasco deve fazer mais contratações para o meio e pode dar chance a zagueiros da base" to Move(Direction.CHEGADA, null),
        "Flamengo quer atacante do Vasco" to Move(Direction.SAIDA, Stage.SONDAGEM),
        "Vasco fecha com Amuzu por três anos" to Move(Direction.CHEGADA, Stage.FECHADO),
        "Vasco nega venda de Rayan" to null,
        "Jogador apresenta dores e recusa substituição" to null
    )

    @Test fun readsDirectionAndStageOfRealHeadlines() {
        val wrong = headlines.mapNotNull { (title, expected) -> TransferTracker.read(title).let { got -> if (got == expected) null else "$title\n  esperado $expected, veio $got" } }
        assertTrue(wrong.joinToString("\n"), wrong.isEmpty())
    }
    @Test fun summaryOnlyCompletesASilentTitle() {
        assertEquals(Move(Direction.CHEGADA, Stage.AVANCADO), TransferTracker.read("Meia desembarca no Rio", "O Vasco encaminhou a contratação do jogador. Ele faz exames."))
        assertNull(TransferTracker.read("Vasco treina em São Januário", "Time se prepara. O clube fez proposta por um atacante."))
        assertNull(TransferTracker.read("Vasco vende ingressos para a estreia", "Vasco anuncia reforço."))
    }

    private val now = 1_800_000_000_000L
    private fun article(id: String, title: String, hoursAgo: Int, source: String = "s$id", badge: ReliabilityBadge = ReliabilityBadge.NEUTRO, video: Boolean = false,
        category: NewsCategory = NewsCategory.PROFISSIONAL, summary: String = "") = NewsArticle(id = id, title = title, normalizedTitle = "", summary = summary, url = "https://site.test/$id",
        normalizedUrl = "", sourceId = source, sourceName = source, sourceTier = SourceTier.TIER_1, category = category, reliability = badge, clickbaitScore = 0,
        publishedAt = now - hoursAgo * 3_600_000L, fetchedAt = now, isVideo = video)

    private val market = listOf(
        article("1", "Além de Kaio César, Vasco negocia a contratação do atacante Amuzu, do Grêmio", 60),
        article("2", "Vasco aumenta oferta por Amuzu", 40), article("3", "Grêmio recusa proposta do Vasco por Amuzu", 30),
        article("4", "Vasco prepara nova proposta por Amuzu", 20), article("5", "Vasco segue em negociação por Amuzu", 10),
        article("6", "Vasco encaminha contratação de Amuzu", 5), article("7", "VASCO ENCAMINHA CONTRATAÇÃO DE AMUZU", 4),
        article("8", "Mirassol faz proposta por Claudio Spinelli, do Vasco", 50), article("9", "Vasco anuncia o empréstimo de Spinelli ao Mirassol e negocia com Kaio César", 6),
        article("10", "Técnico Pedro Emanuel avalia reforços do Vasco", 3), article("11", "Vasco renova com zagueiro até 2028", 2))
    private val stories = TransferStory.findAll(market, now)

    @Test fun tellsEachNegotiationInOrder() {
        val amuzu = stories.first { it.name == "Amuzu" }
        assertEquals(listOf(Stage.NEGOCIACAO, Stage.PROPOSTA, Stage.RECUSADA, Stage.PROPOSTA, Stage.AVANCADO), amuzu.steps.map { it.stage })
        assertEquals("6", amuzu.steps.last().article.id)
        assertEquals("Duas fontes deram a mesma etapa", 2, amuzu.steps.last().sources)
        assertEquals("Amuzu", stories.first().name)
    }
    @Test fun separatesDeparturesAndPlayersInTheSameHeadline() {
        val spinelli = stories.first { "Spinelli" in it.name }
        assertEquals("A saída de Claudio Spinelli", spinelli.headline)
        assertEquals(listOf(Stage.PROPOSTA, Stage.FECHADO), spinelli.steps.map { it.stage })
        stories.firstOrNull { it.name == "Kaio César" }?.let { assertFalse(it.steps.any { step -> step.stage == Stage.FECHADO }) }
    }
    @Test fun clubsAndStaffAreNotPlayers() {
        assertTrue(stories.map { it.name }.toString(), stories.all { it.name in listOf("Amuzu", "Claudio Spinelli", "Kaio César") })
        assertEquals(listOf("Gabriel Pereira"), TransferStory.names("Vasco tenta zagueiro Gabriel Pereira, mas esbarra em exigência do Copenhagen"))
        assertEquals(listOf("Jair"), TransferStory.names("Jair se despede do Vasco após quatro anos"))
        assertEquals(emptyList<String>(), TransferStory.names("Vasco acerta venda de atacante ao Santos Laguna"))
    }
    @Test fun aDenialEntersTheTimeline() {
        val story = TransferStory.find(listOf(article("a", "Vasco aumenta proposta por Amuzu", 20), article("b", "Vasco não negocia com Amuzu", 3)), now)!!
        assertEquals(listOf(Stage.PROPOSTA, Stage.NEGADO), story.steps.map { it.stage })
    }
    @Test fun aLonelyRumorDoesNotCloseTheDeal() {
        val story = TransferStory.find(listOf(article("a", "Vasco negocia com Amuzu", 9), article("b", "Vasco fecha com Amuzu", 3, badge = ReliabilityBadge.RUMOR)), now)!!
        assertEquals(Stage.AVANCADO, story.steps.last().stage); assertTrue(story.steps.last().rumor)
    }

    // Busca
    private val feed = market + listOf(article("v", "Bastidores do treino", 2, video = true), article("b", "Sub-20 vence na estreia", 30, category = NewsCategory.BASE),
        article("l", "Lateral sofre lesão e desfalca o time", 8), article("c", "Philippe Coutinho treina em São Januário", 9), article("f", "Vasco se prepara para encarar o Flamengo", 12))
    private val next = MatchEvent("n", "Bangu", "Carioca • 1ª rodada", now + 86_400_000, updatedAt = 0, isHome = true)
    private val derby = MatchEvent("d", "Flamengo", "Carioca • 4ª rodada", now + 9 * 86_400_000L, updatedAt = 0, isHome = true)
    private val played = MatchEvent("p", "Santos", "Brasileirão • 38ª rodada", now - 30 * 86_400_000L, scoreSummary = "Vasco 2 × 0 Santos", updatedAt = 0, isHome = true)
    private fun search(text: String) = NewsSearch().find(feed, text, now, listOf(next, derby), listOf(played))

    @Test fun understandsQuestions() {
        assertEquals(setOf("8", "9"), search("quem sai do Vasco?").articles.map { it.id }.toSet())
        assertEquals(listOf("Saídas"), search("quem sai").understood)
        assertEquals(listOf("v"), search("vídeos de hoje").articles.map { it.id })
        assertEquals(listOf("b"), search("notícias da base").articles.map { it.id })
        assertTrue(search("quem chega").articles.none { it.id == "9" || it.id == "l" })
    }
    @Test fun answersAboutGames() {
        assertEquals(listOf("n"), search("próximo jogo").games.map { it.id })
        assertEquals(listOf("d"), search("quando joga contra o mengão").games.map { it.id })
        assertEquals(listOf("p"), search("último jogo").games.map { it.id })
        assertEquals(listOf("f"), search("flamengo").articles.map { it.id })
    }
    @Test fun forgivesTyposAndKnowsNicknames() {
        assertEquals(listOf("c"), search("coutihno").articles.map { it.id })
        assertEquals("Coutinho", search("coutihno").corrected)
        assertEquals(listOf("l"), search("machucado").articles.map { it.id })
        assertEquals(listOf("f"), search("mengo").articles.map { it.id })
        assertTrue(search("xyzabc").articles.isEmpty())
    }
    @Test fun offersTheClosestWhenNothingHasEverything() {
        val result = search("coutinho pelada")
        assertFalse(result.exact); assertEquals(listOf("c"), result.articles.map { it.id })
    }
    @Test fun suggestsTheMostMentionedNames() { assertEquals("Amuzu", NewsSearch.trending(market, now).first()) }

    // Vitória
    @Test fun victoryStaysOnTopForTwoDaysOrUntilTheNextMatchDay() {
        val win = MatchEvent("w", "Bangu", "Carioca • 1ª rodada", now, scoreSummary = "Vasco 2 × 0 Bangu", updatedAt = 0, isHome = true)
        val hour = 3_600_000L
        assertEquals("w", DecisiveDay.freshVictory(listOf(played, win), derby, now + 20 * hour)?.id)
        assertNull(DecisiveDay.freshVictory(listOf(played, win), derby, now + 51 * hour))
        assertNull(DecisiveDay.freshVictory(listOf(win), next.copy(kickoffEpochMs = now + 24 * hour), now + 22 * hour))
        assertNull(DecisiveDay.freshVictory(listOf(win.copy(scoreSummary = "Vasco 0 × 2 Bangu")), null, now + 5 * hour))
    }
}
