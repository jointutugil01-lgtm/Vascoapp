package br.com.crvg.newsapp.worker

import br.com.crvg.newsapp.domain.model.MatchEvent
import br.com.crvg.newsapp.domain.model.SyncMode
import org.junit.Assert.assertEquals
import org.junit.Test

class AdaptiveSyncSchedulerTest {
    private val kickoff = 1_000_000_000L
    private val match = MatchEvent(
        id = "match",
        opponent = "Adversário",
        competition = "Campeonato",
        kickoffEpochMs = kickoff,
        updatedAt = 0
    )

    @Test fun transitionsAcrossMatchWindows() {
        val events = listOf(match)
        val pre = AdaptiveSyncScheduler.PRE_WINDOW_MS
        val post = AdaptiveSyncScheduler.POST_WINDOW_MS
        assertEquals(SyncMode.NORMAL, AdaptiveSyncScheduler.modeAt(kickoff - pre - 1, events))
        assertEquals(SyncMode.PRE_MATCH, AdaptiveSyncScheduler.modeAt(kickoff - pre, events))
        assertEquals(SyncMode.PRE_MATCH, AdaptiveSyncScheduler.modeAt(kickoff, events))
        assertEquals(SyncMode.NORMAL, AdaptiveSyncScheduler.modeAt(kickoff + 1, events))
        assertEquals(SyncMode.POST_MATCH, AdaptiveSyncScheduler.modeAt(match.estimatedEndEpochMs, events))
        assertEquals(SyncMode.POST_MATCH, AdaptiveSyncScheduler.modeAt(match.estimatedEndEpochMs + post, events))
        assertEquals(SyncMode.NORMAL, AdaptiveSyncScheduler.modeAt(match.estimatedEndEpochMs + post + 1, events))
    }

    @Test fun choosesDelayByModeAndBattery() {
        assertEquals(120L, AdaptiveSyncScheduler.delayMinutes(SyncMode.NORMAL, false, 80))
        assertEquals(15L, AdaptiveSyncScheduler.delayMinutes(SyncMode.PRE_MATCH, false, 80))
        assertEquals(10L, AdaptiveSyncScheduler.delayMinutes(SyncMode.PRE_MATCH, true, 20))
        assertEquals(15L, AdaptiveSyncScheduler.delayMinutes(SyncMode.PRE_MATCH, true, 19))
        assertEquals(30L, AdaptiveSyncScheduler.delayMinutes(SyncMode.POST_MATCH, true, 80))
    }
}
