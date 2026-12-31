package br.com.crvg.newsapp.domain.filter

import br.com.crvg.newsapp.data.local.DefaultSources
import br.com.crvg.newsapp.domain.model.NewsCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SourcePolicyTest {
    private fun accepts(id: String, title: String) =
        SourcePolicy.accepts(id, title, "", DefaultSources.all.single { it.id == id }.tier)

    @Test fun dedicatedChannelsKeepVideosWithoutTheClubName() {
        listOf("youtube-vascotv", "youtube-pedrosa", "youtube-garone", "youtube-avascainos").forEach {
            assertTrue(it, accepts(it, "Bastidores da vitória"))
        }
    }

    @Test fun generalSourcesStillNeedTheClubName() {
        listOf("gazeta-vasco", "jogada10-vasco", "espn-futebol", "youtube-futebol-maximo", "youtube-cazetv").forEach {
            assertFalse(it, accepts(it, "Bastidores da vitória"))
            assertTrue(it, accepts(it, "Bastidores da vitória do Vasco"))
        }
        assertFalse(SourcePolicy.accepts(null, "Bastidores da vitória", "", br.com.crvg.newsapp.domain.model.SourceTier.TIER_2))
    }

    @Test fun onlyTheClubChannelIsOfficial() {
        assertEquals(listOf("youtube-vascotv"), DefaultSources.all.map { it.id }.filter(SourcePolicy::isOfficial))
    }

    @Test fun clubeDoRemoIsFootballAndRowingIsNot() {
        listOf("Vasco vence o Remo em São Januário", "Vasco enfrenta o Remo pelo Brasileirão", "Remo x Vasco: onde assistir").forEach {
            assertEquals(it, NewsCategory.PROFISSIONAL, CategoryClassifier.classify(it, ""))
        }
        listOf("Vasco é campeão estadual de remo", "Remo do Vasco conquista título", "Remadores do Vasco vencem regata").forEach {
            assertEquals(it, NewsCategory.OUTRAS, CategoryClassifier.classify(it, ""))
        }
    }
}
