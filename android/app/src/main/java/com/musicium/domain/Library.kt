package com.musicium.domain

enum class AudioKind { SONG, RECORDING, TONE, OTHER }

enum class LibraryTab { SONGS, RECORDINGS, ALL, PLAYLISTS, BODY }

data class AudioItem(
    val id: Long,
    val uri: String,
    val title: String,
    val artist: String,
    val album: String = "",
    val durationMs: Long = 0L,
    val dateAddedSec: Long = 0L,
    val sizeBytes: Long = 0L,
    val path: String = "",
    val isMusic: Boolean = false,
    val isRecordingFlag: Boolean = false,
    val isRingtone: Boolean = false,
    val isNotification: Boolean = false,
    val isAlarm: Boolean = false,
    val kind: AudioKind = AudioKind.OTHER,
    val isFavourite: Boolean = false
)

/** Pure classifier: recordings/tones never leak into Songs. First match wins. */
object AudioClassifier {
    private val RECORDING_DIR_HINTS = listOf(
        "record", "call rec", "voice rec", "recorder",
        "whatsapp", "telegram", "signal", "voice notes", "voicemail"
    )
    private val RECORDING_TITLE_PREFIX = listOf("rec", "voice", "call_", "call-", "ptt-", "aud-", "voice note")
    private val TIMESTAMP_NAME = Regex("^\\d{8}_\\d{6}.*")

    fun classify(
        path: String,
        title: String,
        durationMs: Long,
        isMusic: Boolean,
        isRecordingFlag: Boolean,
        isRingtone: Boolean,
        isNotification: Boolean,
        isAlarm: Boolean,
        override: AudioKind? = null
    ): AudioKind {
        if (override != null) return override
        if (isRingtone || isNotification || isAlarm) return AudioKind.TONE
        val p = path.lowercase()
        val t = title.lowercase().trim()
        if (RECORDING_DIR_HINTS.any { it in p }) return AudioKind.RECORDING
        if (RECORDING_TITLE_PREFIX.any { t.startsWith(it) }) return AudioKind.RECORDING
        if (TIMESTAMP_NAME.matches(t)) return AudioKind.RECORDING
        if (isRecordingFlag) return AudioKind.RECORDING
        if (isMusic && durationMs >= 30_000L) return AudioKind.SONG
        if (!isMusic && durationMs < 30_000L) {
            return if (RECORDING_DIR_HINTS.any { it in p } || t.startsWith("voice")) AudioKind.RECORDING
            else AudioKind.OTHER
        }
        return if (isMusic) AudioKind.SONG else AudioKind.OTHER
    }

    fun classify(item: AudioItem, override: AudioKind? = null): AudioKind = classify(
        item.path, item.title, item.durationMs, item.isMusic,
        item.isRecordingFlag, item.isRingtone, item.isNotification, item.isAlarm, override
    )
}

/** Top-bar title: the open playlist wins, otherwise the active tab's name. */
object LibraryTitle {
    fun of(tab: LibraryTab, playlistName: String?): String =
        playlistName ?: when (tab) {
            LibraryTab.SONGS -> "Songs"
            LibraryTab.RECORDINGS -> "Recordings"
            LibraryTab.ALL -> "All audio"
            LibraryTab.PLAYLISTS -> "Playlists"
            LibraryTab.BODY -> "Body"
        }
}

/** Single-select list view: exactly one is active at a time. */
enum class LibraryView { ALL, NEW, FAVOURITES, TONES }

/** Sort order after tab/view/search filtering: each key in both directions. */
enum class LibrarySort(val label: String) {
    TITLE_ASC("Title A–Z"),
    TITLE_DESC("Title Z–A"),
    RECENT_DESC("Recently added"),
    RECENT_ASC("Oldest first"),
    DURATION_ASC("Shortest first"),
    DURATION_DESC("Longest first")
}

/** Pure tab + view + search filter. */
object LibraryFilter {
    data class FilterState(
        val tab: LibraryTab = LibraryTab.SONGS,
        val view: LibraryView = LibraryView.ALL,
        val sort: LibrarySort = LibrarySort.TITLE_ASC,
        val query: String = "",
        val nowSec: Long = System.currentTimeMillis() / 1000L
    )

    fun isNew(dateAddedSec: Long, nowSec: Long): Boolean =
        dateAddedSec > 0 && (nowSec - dateAddedSec) <= 30L * 24 * 3600

    fun filter(items: List<AudioItem>, s: FilterState): List<AudioItem> {
        val q = s.query.trim().lowercase()
        if (s.tab == LibraryTab.PLAYLISTS || s.tab == LibraryTab.BODY) return emptyList()
        var out = items.filter { item ->
            val tabOk = when (s.tab) {
                LibraryTab.SONGS -> item.kind == AudioKind.SONG
                LibraryTab.RECORDINGS -> item.kind == AudioKind.RECORDING
                LibraryTab.ALL -> true
                LibraryTab.PLAYLISTS -> true
                LibraryTab.BODY -> false
            }
            if (!tabOk) return@filter false
            when (s.view) {
                LibraryView.ALL -> Unit
                LibraryView.NEW -> if (!isNew(item.dateAddedSec, s.nowSec)) return@filter false
                LibraryView.FAVOURITES -> if (!item.isFavourite) return@filter false
                LibraryView.TONES ->
                    if (!(s.tab == LibraryTab.ALL && item.kind == AudioKind.TONE)) return@filter false
            }
            if (q.isNotEmpty() && !(item.title.lowercase().contains(q) || item.artist.lowercase().contains(q))) return@filter false
            true
        }
        out = when (s.sort) {
            LibrarySort.TITLE_ASC ->
                out.sortedWith(compareBy({ it.title.lowercase() }, { it.artist.lowercase() }))
            LibrarySort.TITLE_DESC ->
                out.sortedWith(
                    compareByDescending<AudioItem> { it.title.lowercase() }
                        .thenByDescending { it.artist.lowercase() }
                )
            LibrarySort.RECENT_DESC -> out.sortedByDescending { it.dateAddedSec }
            LibrarySort.RECENT_ASC -> out.sortedBy { it.dateAddedSec }
            LibrarySort.DURATION_ASC ->
                out.sortedWith(compareBy({ it.durationMs }, { it.title.lowercase() }))
            LibrarySort.DURATION_DESC ->
                out.sortedWith(
                    compareByDescending<AudioItem> { it.durationMs }
                        .thenBy { it.title.lowercase() }
                )
        }
        return out
    }
}
