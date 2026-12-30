package br.com.crvg.newsapp.worker

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MatchAlarmSchedulerTest {
    private val hour = 60 * 60 * 1000L
    private val kickoff = 1_800_000_000_000L

    @Test fun alertsOneHourBeforeKickoff() {
        assertEquals(kickoff - hour, MatchAlarmScheduler.triggerAt(kickoff, kickoff - 48 * hour))
    }

    @Test fun insideTheLastHourAlertsRightAway() {
        val now = kickoff - hour / 2
        assertEquals(now + 1_000L, MatchAlarmScheduler.triggerAt(kickoff, now))
    }

    @Test fun startedMatchHasNoAlert() {
        assertNull(MatchAlarmScheduler.triggerAt(kickoff, kickoff))
    }
}
