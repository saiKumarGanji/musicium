package com.musicium.domain

/** Experimental body-response tracker. Flag-gated, offline, historical HR only.
 *
 * Associations only: a lower heart rate does not prove relaxation, a higher
 * rate does not prove excitement. Movement, caffeine, stress and breathing
 * all affect the numbers, so every UI string must say "associated with". */
object FeatureFlags {
    /** Master switch for the experimental music + heart-rate work. On for on-device testing. */
    const val BODY_RESPONSE_ENABLED = true
}

/** One heart-rate observation in epoch seconds. */
data class HrSample(val tSec: Long, val bpm: Int)

/** One song play with wall-clock bounds in epoch seconds. */
data class PlaybackEvent(
    val songId: Long,
    val title: String,
    val artist: String,
    val startSec: Long,
    val endSec: Long
)

/** One day in the history view: its sessions plus a plain-language state line. */
data class DayResponse(
    val label: String,
    val summary: SessionSummary,
    val stateLine: String
)

/** Per-song association derived from one or more plays. */
data class SongResponse(
    val songId: Long,
    val title: String,
    val artist: String,
    val observations: Int,
    /** Mean (song-window mean HR minus baseline) across observations. Negative = lower than baseline. */
    val meanDeltaBpm: Double
)

/** Post-session summary shown in the report card. */
data class SessionSummary(
    val avgHrBpm: Double,
    val baselineBpm: Double,
    val deltaBpm: Double,
    val durationMin: Long,
    val songCount: Int,
    val perSong: List<SongResponse>
)

object BodyResponse {
    /** Median baseline over [windowStartSec, windowEndSec). Falls back to session median, else 0.0. */
    fun baseline(samples: List<HrSample>, windowStartSec: Long, windowEndSec: Long): Double {
        val inWindow = samples.filter { it.tSec in windowStartSec until windowEndSec }.map { it.bpm }
        if (inWindow.isNotEmpty()) return median(inWindow)
        if (samples.isNotEmpty()) return median(samples.map { it.bpm })
        return 0.0
    }

    fun meanHr(samples: List<HrSample>, startSec: Long, endSec: Long): Double {
        val inWindow = samples.filter { it.tSec in startSec until endSec }.map { it.bpm }
        if (inWindow.isEmpty()) return 0.0
        return inWindow.average()
    }

    /** Builds the session summary. Plays shorter than [minPlaySec] are treated as skips and ignored. */
    fun summarize(
        plays: List<PlaybackEvent>,
        samples: List<HrSample>,
        baselineWindowStartSec: Long,
        baselineWindowEndSec: Long,
        minPlaySec: Long = 30
    ): SessionSummary {
        val baseline = baseline(samples, baselineWindowStartSec, baselineWindowEndSec)
        val kept = plays.filter { (it.endSec - it.startSec) >= minPlaySec }
        val songMeans = kept.map { play ->
            val mean = meanHr(samples, play.startSec, play.endSec)
            Triple(play, mean, mean - baseline)
        }
        val allInSession = if (kept.isEmpty()) emptyList()
        else samples.filter { it.tSec in kept.minOf { p -> p.startSec } until kept.maxOf { p -> p.endSec } }
        val avg = if (allInSession.isEmpty()) 0.0 else allInSession.map { it.bpm }.average()
        val bySong = songMeans.groupBy({ it.first.songId }, { it }).map { (id, rows) ->
            val first = rows.first().first
            SongResponse(
                songId = id,
                title = first.title,
                artist = first.artist,
                observations = rows.size,
                meanDeltaBpm = rows.map { it.third }.average()
            )
        }.sortedBy { it.meanDeltaBpm }
        val durationMin = if (kept.isEmpty()) 0L
        else (kept.maxOf { it.endSec } - kept.minOf { it.startSec }) / 60L
        return SessionSummary(
            avgHrBpm = avg,
            baselineBpm = baseline,
            deltaBpm = avg - baseline,
            durationMin = durationMin,
            songCount = bySong.size,
            perSong = bySong
        )
    }

    /** Plain-language energy line for a session/day. Describes the session's
     *  energy relative to baseline — never character, mood diagnosis, or advice. */
    fun stateLine(meanDeltaBpm: Double): String = when {
        meanDeltaBpm <= -4 -> "Slow wind-down — this ran well under your baseline."
        meanDeltaBpm < -1 -> "Steady and easy — just under your baseline."
        meanDeltaBpm < 2 -> "Balanced — ups and downs evened out."
        meanDeltaBpm < 5 -> "High-energy — this ran above your baseline."
        else -> "Full throttle — well above your baseline."
    }

    /** One day's summary from its plays. Baseline = 5 min before first play. */
    fun daily(
        label: String,
        plays: List<PlaybackEvent>,
        samples: List<HrSample>,
        minPlaySec: Long = 30
    ): DayResponse {
        val kept = plays.filter { (it.endSec - it.startSec) >= minPlaySec }
        val start = kept.minOfOrNull { it.startSec } ?: 0L
        val summary = summarize(plays, samples, start - 300, start, minPlaySec)
        return DayResponse(label, summary, stateLine(summary.deltaBpm))
    }

    /** Across days: calmest-associated and most-energizing-associated songs. */
    fun patternAcross(days: List<DayResponse>): Pair<SongResponse?, SongResponse?> {
        val bySong = days.flatMap { it.summary.perSong }.groupBy { it.songId }
        if (bySong.isEmpty()) return null to null
        val agg = bySong.map { (_, rows) ->
            val first = rows.first()
            first.copy(
                observations = rows.sumOf { it.observations },
                meanDeltaBpm = rows.map { it.meanDeltaBpm }.average()
            )
        }
        return agg.minByOrNull { it.meanDeltaBpm } to agg.maxByOrNull { it.meanDeltaBpm }
    }

    private fun median(values: List<Int>): Double {
        val s = values.sorted()
        val n = s.size
        return if (n % 2 == 1) s[n / 2].toDouble()
        else (s[n / 2 - 1] + s[n / 2]) / 2.0
    }
}
