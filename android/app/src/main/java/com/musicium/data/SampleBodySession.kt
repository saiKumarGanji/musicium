package com.musicium.data

import com.musicium.domain.HrSample
import com.musicium.domain.PlaybackEvent

/** Deterministic fixture: 3 songs over ~12 min, HR drifting down for song 1. */
object SampleBodySession {
    const val T0 = 1_790_000_000L // session start (epoch sec)

    val plays = listOf(
        PlaybackEvent(1, "Ocean Dreams", "Alan Lidden", T0, T0 + 240),
        PlaybackEvent(2, "Evening Walk", "Asha Verma", T0 + 240, T0 + 480),
        PlaybackEvent(3, "Night Bus", "Neon Coast", T0 + 480, T0 + 720)
    )

    /** Baseline window: 5 min before T0 at ~77 BPM. */
    val baselineSamples: List<HrSample> = (0 until 10).map { i ->
        HrSample(T0 - 300 + i * 30, 76 + (i % 3))
    }

    /** In-session samples, one every 30s: 72 → 64 BPM across the 12 min. */
    val sessionSamples: List<HrSample> = (0 until 24).map { i ->
        HrSample(T0 + i * 30, 72 - (i / 3))
    }

    val allSamples: List<HrSample> = baselineSamples + sessionSamples

    /** One mock day: same 3 songs, heart rate gliding from [fromBpm] to [toBpm]. */
    data class MockDay(
        val label: String,
        val plays: List<PlaybackEvent>,
        val samples: List<HrSample>
    )

    private fun mockDay(label: String, dayOffset: Int, fromBpm: Int, toBpm: Int): MockDay {
        val d0 = T0 - dayOffset * 86_400L
        val plays = listOf(
            PlaybackEvent(1, "Ocean Dreams", "Alan Lidden", d0, d0 + 240),
            PlaybackEvent(2, "Evening Walk", "Asha Verma", d0 + 240, d0 + 480),
            PlaybackEvent(3, "Night Bus", "Neon Coast", d0 + 480, d0 + 720)
        )
        val base = (0 until 10).map { i -> HrSample(d0 - 300 + i * 30, 76 + (i % 3)) }
        val session = (0 until 24).map { i ->
            val f = i / 23.0
            HrSample(d0 + i * 30, (fromBpm + (toBpm - fromBpm) * f).toInt())
        }
        return MockDay(label, plays, base + session)
    }

    /** Three illustrative days: wind-down, high-energy, balanced. */
    val threeDays: List<MockDay> = listOf(
        mockDay("Today", 0, 72, 64),
        mockDay("Yesterday", 1, 76, 84),
        mockDay("2 days ago", 2, 76, 78)
    )
}
