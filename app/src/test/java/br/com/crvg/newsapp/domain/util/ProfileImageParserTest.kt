package br.com.crvg.newsapp.domain.util

import br.com.crvg.newsapp.data.local.DefaultMatches
import br.com.crvg.newsapp.data.local.DefaultStandings
import br.com.crvg.newsapp.domain.model.SourceProfiles
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProfileImageParserTest {
    @Test fun readsTheChannelPhoto() {
        val html = "<head><meta property=\"og:title\" content=\"Canal\"><meta property=\"og:image\" content=\"https://yt3.test/foto=s900\"></head>"
        assertEquals("https://yt3.test/foto=s900", ProfileImageParser.youTubeAvatar(html))
        assertEquals("https://yt3.test/a", ProfileImageParser.youTubeAvatar("{\"avatar\":{\"thumbnails\":[{\"url\":\"https://yt3.test/a\"}]}}"))
        assertNull(ProfileImageParser.youTubeAvatar("<html></html>"))
    }

    @Test fun prefersTheLargestSiteIcon() {
        val html = """<link rel="shortcut icon" href="/favicon.ico"><link rel="icon" sizes="32x32" href="/32.png">
            <link rel="apple-touch-icon" sizes="120x120" href="/120.png"><link rel="apple-touch-icon" sizes="180x180" href="/180.png">
            <link rel="mask-icon" href="/logo.svg">"""
        assertEquals("https://site.test/180.png", ProfileImageParser.siteIcon(html, "https://site.test/"))
        assertNull(ProfileImageParser.siteIcon("<link rel=\"icon\" sizes=\"16x16\" href=\"/16.png\">", "https://site.test/"))
    }

    @Test fun creditGoesToTheAuthorNotToTheAggregator() {
        val outlet = SourceProfiles.of("google-vasco", "Lance!", null, "https://www.lance.com.br")
        assertEquals("Lance!", outlet.name)
        assertEquals("lance.com.br", outlet.handle)
        assertEquals("https://www.lance.com.br", outlet.pageUrl)
        val channel = SourceProfiles.of("youtube-pedrosa", "Canal do Pedrosa", "UC1", null)
        assertTrue(channel.isYouTube)
        assertEquals("https://www.youtube.com/channel/UC1", channel.pageUrl)
    }

    @Test fun everyClubOnScreenHasACrestPage() {
        val clubs = DefaultMatches.all.flatMap { listOf(it.homeTeam, it.awayTeam) } + DefaultStandings.tables.values.flatMap { t -> t.rows.map { it.club } }
        clubs.toSet().forEach { assertNotNull(it, ClubWikiTitles.of(it)) }
    }

    @Test fun shortCountdownIsReadable() {
        val minute = 60_000L
        val kickoff = 1_800_000_000_000L
        assertEquals("em 14 dias", CountdownFormatter.short(kickoff, kickoff - 14 * 1_440 * minute))
        assertEquals("em 1 dia", CountdownFormatter.short(kickoff, kickoff - 1_500 * minute))
        assertEquals("em 3 h", CountdownFormatter.short(kickoff, kickoff - 200 * minute))
        assertEquals("em 20 min", CountdownFormatter.short(kickoff, kickoff - 20 * minute))
        assertEquals("AO VIVO", CountdownFormatter.short(kickoff, kickoff + minute))
        assertNull(CountdownFormatter.short(kickoff, kickoff + 180 * minute))
    }
}
