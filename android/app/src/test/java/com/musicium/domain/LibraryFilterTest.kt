package com.musicium.domain

import com.musicium.data.SampleLibrary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LibraryFilterTest {
    private val items = SampleLibrary.items
    private val now = SampleLibrary.NOW

    private fun s(
        tab: LibraryTab,
        view: LibraryView = LibraryView.ALL,
        sort: LibrarySort = LibrarySort.TITLE_ASC,
        block: LibraryFilter.FilterState.() -> LibraryFilter.FilterState = { this }
    ) = block(LibraryFilter.FilterState(tab = tab, view = view, sort = sort, nowSec = now))

    @Test fun songsTabHasNoRecordingsOrTones() {
        val out = LibraryFilter.filter(items, s(LibraryTab.SONGS))
        assertTrue(out.isNotEmpty())
        assertTrue(out.none { it.kind == AudioKind.RECORDING || it.kind == AudioKind.TONE })
    }

    @Test fun recordingsTabHasOnlyRecordings() {
        val out = LibraryFilter.filter(items, s(LibraryTab.RECORDINGS))
        assertTrue(out.isNotEmpty())
        assertTrue(out.all { it.kind == AudioKind.RECORDING })
    }

    @Test fun tonesOnlyInAllWithView() {
        val out = LibraryFilter.filter(items, s(LibraryTab.ALL, LibraryView.TONES))
        assertTrue(out.isNotEmpty())
        assertTrue(out.all { it.kind == AudioKind.TONE })
    }

    @Test fun tonesViewOutsideAllIsEmpty() {
        val out = LibraryFilter.filter(items, s(LibraryTab.SONGS, LibraryView.TONES))
        assertTrue(out.isEmpty())
    }

    @Test fun newViewBoundaryAndRecentFirst() {
        val exactly30d = AudioItem(99, "t://1", "Edge", "A", durationMs = 200_000, dateAddedSec = now - 30L * 24 * 3600, path = "/Music/e.mp3", isMusic = true, kind = AudioKind.SONG)
        val older = exactly30d.copy(id = 100, title = "Old", dateAddedSec = exactly30d.dateAddedSec - 1)
        val newer = exactly30d.copy(id = 101, title = "New", dateAddedSec = now - 24 * 3600)
        val out = LibraryFilter.filter(
            listOf(exactly30d, older), s(LibraryTab.SONGS, LibraryView.NEW, LibrarySort.RECENT_DESC)
        )
        assertEquals(listOf(99L), out.map { it.id })
        // New view defaults to most-recent first in the UI.
        val ordered = LibraryFilter.filter(
            listOf(exactly30d, newer), s(LibraryTab.SONGS, LibraryView.NEW, LibrarySort.RECENT_DESC)
        )
        assertEquals(listOf(101L, 99L), ordered.map { it.id })
    }

    @Test fun favouritesViewOnly() {
        val fav = AudioItem(98, "t://2", "Fav", "B", durationMs = 200_000, dateAddedSec = now, path = "/Music/f.mp3", isMusic = true, kind = AudioKind.SONG, isFavourite = true)
        val plain = fav.copy(id = 97, title = "Plain", isFavourite = false)
        val out = LibraryFilter.filter(listOf(fav, plain), s(LibraryTab.SONGS, LibraryView.FAVOURITES))
        assertEquals(listOf(98L), out.map { it.id })
    }

    @Test fun allViewSortsAZ() {
        val out = LibraryFilter.filter(items, s(LibraryTab.SONGS, LibraryView.ALL))
        val titles = out.map { it.title.lowercase() }
        assertEquals(titles.sorted(), titles)
    }

    @Test fun searchStaysInTab() {
        val out = LibraryFilter.filter(items, s(LibraryTab.SONGS) { copy(query = "neon") })
        assertEquals(2, out.size)
        assertTrue(out.all { it.kind == AudioKind.SONG })
    }

    @Test fun titleSortReverses() {
        val asc = LibraryFilter.filter(items, s(LibraryTab.SONGS, sort = LibrarySort.TITLE_ASC))
        val desc = LibraryFilter.filter(items, s(LibraryTab.SONGS, sort = LibrarySort.TITLE_DESC))
        assertEquals(asc.map { it.id }.reversed(), desc.map { it.id })
    }

    @Test fun longestFirstReversesDurations() {
        val asc = LibraryFilter.filter(items, s(LibraryTab.SONGS, sort = LibrarySort.DURATION_ASC))
        val desc = LibraryFilter.filter(items, s(LibraryTab.SONGS, sort = LibrarySort.DURATION_DESC))
        assertEquals(asc.map { it.durationMs }.reversed(), desc.map { it.durationMs })
    }

    @Test fun durationSortIsShortestFirst() {
        val out = LibraryFilter.filter(items, s(LibraryTab.SONGS, sort = LibrarySort.DURATION_ASC))
        val durations = out.map { it.durationMs }
        assertEquals(durations.sorted(), durations)
    }

    @Test fun recentSortIsNewestFirst() {
        val out = LibraryFilter.filter(items, s(LibraryTab.SONGS, sort = LibrarySort.RECENT_DESC))
        val dates = out.map { it.dateAddedSec }
        assertEquals(dates.sortedDescending(), dates)
    }
}

class LibraryTitleTest {
    @Test fun tabNamesWhenNoPlaylistIsOpen() {
        assertEquals("Songs", LibraryTitle.of(LibraryTab.SONGS, null))
        assertEquals("Recordings", LibraryTitle.of(LibraryTab.RECORDINGS, null))
        assertEquals("All audio", LibraryTitle.of(LibraryTab.ALL, null))
        assertEquals("Playlists", LibraryTitle.of(LibraryTab.PLAYLISTS, null))
    }

    @Test fun playlistNameWinsInsideAPlaylist() {
        assertEquals("Evening", LibraryTitle.of(LibraryTab.PLAYLISTS, "Evening"))
    }
}
