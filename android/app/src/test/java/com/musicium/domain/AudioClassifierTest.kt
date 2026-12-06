package com.musicium.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class AudioClassifierTest {
    @Test fun tonesWin() {
        assertEquals(AudioKind.TONE, AudioClassifier.classify("/Music/x.mp3", "Ping", 3000, false, false, true, false, false))
        assertEquals(AudioKind.TONE, AudioClassifier.classify("/Music/x.mp3", "Ping", 3000, false, false, false, true, false))
    }

    @Test fun recordingHints() {
        assertEquals(AudioKind.RECORDING, AudioClassifier.classify("/Recordings/a.m4a", "Meeting", 320_000, false, false, false, false, false))
        assertEquals(AudioKind.RECORDING, AudioClassifier.classify("/WhatsApp/Media/Voice Notes/x.opus", "PTT-123", 22_000, false, false, false, false, false))
        assertEquals(AudioKind.RECORDING, AudioClassifier.classify("/Sounds/x.m4a", "Voice 014", 45_000, false, false, false, false, false))
        assertEquals(AudioKind.RECORDING, AudioClassifier.classify("/Recordings/x.mp3", "Call_2026_mom", 95_000, false, false, false, false, false))
        assertEquals(AudioKind.RECORDING, AudioClassifier.classify("/Music/x.mp3", "20261101_093012", 60_000, false, false, false, false, false))
    }

    @Test fun songsNeedMusicFlagAndLength() {
        assertEquals(AudioKind.SONG, AudioClassifier.classify("/Music/a.mp3", "Midnight Drive", 214_000, true, false, false, false, false))
        assertEquals(AudioKind.OTHER, AudioClassifier.classify("/Music/a.mp3", "Short sting", 5_000, false, false, false, false, false))
    }

    @Test fun overrideWins() {
        assertEquals(
            AudioKind.SONG,
            AudioClassifier.classify("/Recordings/a.m4a", "Meeting", 320_000, false, false, false, false, false, AudioKind.SONG)
        )
    }
}
