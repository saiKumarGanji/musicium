package com.musicium.data

import com.musicium.domain.AudioItem
import com.musicium.domain.AudioKind

/** Fixture library so Slice 1 runs with zero permissions. */
object SampleLibrary {
    private const val DAY = 24 * 3600L
    const val NOW = 1_790_000_000L

    val items: List<AudioItem> = listOf(
        AudioItem(1, "sample://1", "Midnight Drive", "Neon Coast", durationMs = 214_000, dateAddedSec = NOW - 2 * DAY, path = "/Music/Neon Coast/Midnight Drive.mp3", isMusic = true, kind = AudioKind.SONG),
        AudioItem(2, "sample://2", "Paper Planes", "Asha Verma", durationMs = 181_000, dateAddedSec = NOW - 40 * DAY, path = "/Music/Asha Verma/Paper Planes.mp3", isMusic = true, kind = AudioKind.SONG),
        AudioItem(3, "sample://3", "Monsoon Dreams", "K. Rao", durationMs = 245_000, dateAddedSec = NOW - 5 * DAY, path = "/Music/K. Rao/Monsoon Dreams.m4a", isMusic = true, kind = AudioKind.SONG, isFavourite = true),
        AudioItem(4, "sample://4", "Old Town Loop", "Busker Boy", durationMs = 190_000, dateAddedSec = NOW - 60 * DAY, path = "/Music/Busker Boy/Old Town Loop.mp3", isMusic = true, kind = AudioKind.SONG),
        AudioItem(5, "sample://5", "Hillside Hum", "Meera", durationMs = 205_000, dateAddedSec = NOW - 1 * DAY, path = "/Music/Meera/Hillside Hum.mp3", isMusic = true, kind = AudioKind.SONG),
        AudioItem(6, "sample://6", "Night Bus", "Neon Coast", durationMs = 176_000, dateAddedSec = NOW - 90 * DAY, path = "/Music/Neon Coast/Night Bus.mp3", isMusic = true, kind = AudioKind.SONG, isFavourite = true),
        AudioItem(7, "sample://7", "REC_2026_11_01_meeting", "Voice Recorder", durationMs = 320_000, dateAddedSec = NOW - 3 * DAY, path = "/Recordings/REC_2026_11_01_meeting.m4a", kind = AudioKind.RECORDING),
        AudioItem(8, "sample://8", "Call_2026_10_28_mom", "Call Recorder", durationMs = 95_000, dateAddedSec = NOW - 8 * DAY, path = "/Recordings/Call Recorder/Call_2026_10_28_mom.mp3", kind = AudioKind.RECORDING),
        AudioItem(9, "sample://9", "PTT-20261030-voice note", "WhatsApp", durationMs = 22_000, dateAddedSec = NOW - 6 * DAY, path = "/WhatsApp/Media/Voice Notes/PTT-20261030.opus", kind = AudioKind.RECORDING),
        AudioItem(10, "sample://10", "Voice 014 - idea", "Recorder", durationMs = 45_000, dateAddedSec = NOW - 1 * DAY, path = "/Sounds/Voice 014 - idea.m4a", kind = AudioKind.RECORDING),
        AudioItem(11, "sample://11", "Morning Alarm", "System", durationMs = 30_000, dateAddedSec = NOW - 200 * DAY, path = "/Ringtones/Morning Alarm.mp3", isRingtone = true, kind = AudioKind.TONE),
        AudioItem(12, "sample://12", "Ping", "System", durationMs = 3_000, dateAddedSec = NOW - 200 * DAY, path = "/Notifications/Ping.ogg", isNotification = true, kind = AudioKind.TONE)
    )
}
