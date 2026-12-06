package com.musicium.domain

import com.musicium.data.SampleBodySession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BodyResponseTest {
    @Test fun baselineUsesPreWindowMedian() {
        val b = BodyResponse.baseline(SampleBodySession.allSamples, SampleBodySession.T0 - 300, SampleBodySession.T0)
        assertEquals(77.0, b, 0.001)
    }

    @Test fun songDeltasAreNegativeWhenHrFalls() {
        val s = BodyResponse.summarize(
            SampleBodySession.plays,
            SampleBodySession.allSamples,
            SampleBodySession.T0 - 300,
            SampleBodySession.T0
        )
        assertEquals(3, s.songCount)
        assertTrue("expected avg below baseline, was ${s.deltaBpm}", s.deltaBpm < 0)
        // Fixture HR drifts down across the session, so the last song
        // shows the strongest association with lower HR.
        assertTrue(s.perSong.all { it.meanDeltaBpm < 0 })
        assertTrue(s.perSong.first().songId == 3L)
        assertTrue(s.perSong.first().meanDeltaBpm < s.perSong.last().meanDeltaBpm)
    }

    @Test fun skipsShortPlays() {
        val plays = listOf(
            PlaybackEvent(9, "Skip", "DJ", SampleBodySession.T0, SampleBodySession.T0 + 10)
        )
        val s = BodyResponse.summarize(
            plays, SampleBodySession.allSamples,
            SampleBodySession.T0 - 300, SampleBodySession.T0
        )
        assertEquals(0, s.songCount)
    }

    @Test fun emptySamplesGiveZeroBaseline() {
        assertEquals(0.0, BodyResponse.baseline(emptyList(), 0, 1), 0.001)
    }

    @Test fun stateLineBandsDescribeEnergyNotCharacter() {
        assertTrue(BodyResponse.stateLine(-6.0).contains("wind-down"))
        assertTrue(BodyResponse.stateLine(-2.0).contains("Steady"))
        assertTrue(BodyResponse.stateLine(0.5).contains("Balanced"))
        assertTrue(BodyResponse.stateLine(3.0).contains("High-energy"))
        assertTrue(BodyResponse.stateLine(8.0).contains("Full throttle"))
        val all = listOf(-6.0, -2.0, 0.5, 3.0, 8.0).map { BodyResponse.stateLine(it) }
        assertTrue(all.none { it.contains("aggressive", true) || it.contains("stress", true) })
    }

    @Test fun threeDaysGiveDistinctStates() {
        val days = SampleBodySession.threeDays.map { day ->
            BodyResponse.daily(day.label, day.plays, day.samples)
        }
        assertEquals(3, days.size)
        assertTrue(days[0].stateLine.contains("wind-down"))
        assertTrue(days[1].stateLine.contains("High-energy"))
        assertTrue(days[2].stateLine.contains("Balanced"))
    }

    @Test fun patternFindsCalmestAndMostEnergizing() {
        val days = SampleBodySession.threeDays.map { day ->
            BodyResponse.daily(day.label, day.plays, day.samples)
        }
        val (calm, energy) = BodyResponse.patternAcross(days)
        assertTrue(calm != null && energy != null)
        assertTrue(calm!!.meanDeltaBpm < energy!!.meanDeltaBpm)
    }
}
