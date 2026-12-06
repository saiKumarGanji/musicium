package com.musicium.ui

import android.app.RecoverableSecurityException
import android.content.ContentValues
import android.content.Context
import android.content.IntentSender
import android.net.Uri
import android.provider.MediaStore
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.musicium.data.MockPlayer
import com.musicium.data.PlayerController
import com.musicium.data.RealPlayer
import com.musicium.data.RepeatMode
import com.musicium.data.MediaStoreReader
import com.musicium.data.SampleLibrary
import com.musicium.data.db.Favourite
import com.musicium.data.db.KindOverride
import com.musicium.data.db.LibraryDao
import com.musicium.data.db.PlayLog
import com.musicium.data.db.Playlist
import com.musicium.data.db.PlaylistTrack
import com.musicium.data.db.PlaylistWithCount
import com.musicium.domain.AudioItem
import com.musicium.domain.AudioKind
import com.musicium.domain.LibraryFilter
import com.musicium.domain.LibrarySort
import com.musicium.domain.LibraryTab
import com.musicium.domain.LibraryView
import com.musicium.domain.QueueLogic
import com.musicium.util.AppLog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class LibraryUiState(
    val items: List<AudioItem> = emptyList(),
    val visible: List<AudioItem> = emptyList(),
    val tab: LibraryTab = LibraryTab.SONGS,
    val view: LibraryView = LibraryView.ALL,
    val sort: LibrarySort = LibrarySort.TITLE_ASC,
    val query: String = "",
    val newCount: Int = 0,
    val lastRescan: String = "",
    val usingRealLibrary: Boolean = false,
    val showRationale: Boolean = false,
    val showDenied: Boolean = false,
    val playlists: List<PlaylistWithCount> = emptyList(),
    val openPlaylistId: Long? = null,
    val openPlaylistTracks: List<AudioItem> = emptyList(),
    val notice: String = ""
)

/** Full ViewModel: real library, ExoPlayer, persisted favourites/overrides/playlists,
 *  song delete + rename (Android consent flow), playlist CRUD. */
class LibraryViewModel(
    private val log: (String) -> Unit = AppLog::i,
    private val nowSec: Long = System.currentTimeMillis() / 1000L
) : ViewModel() {
    private var active: PlayerController = MockPlayer(viewModelScope)
    private var sub: Job? = null

    val current = MutableStateFlow<AudioItem?>(null)
    val isPlaying = MutableStateFlow<Boolean>(false)
    val progressMs = MutableStateFlow(0L)
    val repeatMode = MutableStateFlow(RepeatMode.NONE)

    /** Playlists that already contain the track in the "Add to playlist" sheet. */
    val pickerMembership = MutableStateFlow<Set<Long>>(emptySet())

    /** Play history for the Body tab: newest first, last 30 days, Room-backed. */
    val playLogs = MutableStateFlow<List<PlayLog>>(emptyList())
    private var openPlayId: Long? = null

    private fun refreshPlays() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val since = System.currentTimeMillis() / 1000L - 30L * 24 * 3600
                playLogs.value = dao?.recentPlays(since) ?: emptyList()
            } catch (t: Throwable) { log("playlog load FAILED: ${t.message}") }
        }
    }

    /** Track changes open/close a play event so heart rate can be joined by time. */
    private fun onTrackChanged(item: AudioItem?) {
        val now = System.currentTimeMillis() / 1000L
        viewModelScope.launch(Dispatchers.IO) {
            try {
                openPlayId?.let { dao?.closePlay(it, now) }
                openPlayId = null
                if (item != null) {
                    val id = dao?.insertPlay(
                        PlayLog(songId = item.id, title = item.title, artist = item.artist, startSec = now)
                    )
                    if (id != null && id > 0) openPlayId = id
                }
                val since = now - 30L * 24 * 3600
                playLogs.value = dao?.recentPlays(since) ?: emptyList()
            } catch (t: Throwable) { log("playlog FAILED: ${t.message}") }
        }
    }

    /** Two queues (QueueLogic.State): standard auto-loads, dynamic is Add-to-queue.
     *  queueView is the single merged display list: current, dynamic, standard. */
    val qstate = MutableStateFlow(QueueLogic.State())
    val queueView: StateFlow<List<QueueLogic.ViewRow>> =
        combine(qstate, current) { s, cur -> QueueLogic.view(s, cur) }
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val showPlayer = MutableStateFlow(false)

    fun openPlayer() {
        if (current.value == null) return
        log("ui.openPlayer")
        showPlayer.value = true
    }

    fun closePlayer() { showPlayer.value = false }

    fun onSeek(ms: Long) { active.seekTo(ms) }

    private var dao: LibraryDao? = null
    private var appCtx: Context? = null

    /** Retried after the user grants consent in the system dialog. */
    private var pendingDelete: AudioItem? = null
    private var pendingRename: Pair<AudioItem, String>? = null

    init {
        subscribe(active)
        log("vm.init with mock player")
    }

    fun attachRealPlayer(ctx: Context) {
        if (active is RealPlayer) return
        attachPlayer(RealPlayer(ctx.applicationContext, viewModelScope, log))
    }

    fun attachPlayer(p: PlayerController) {
        if (active === p) return
        active = p
        subscribe(p)
        log("vm.attachPlayer ${p.javaClass.simpleName}")
    }

    fun attachDb(dao: LibraryDao, ctx: Context) {
        if (this.dao != null) return
        this.dao = dao
        appCtx = ctx.applicationContext
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val d = dao
                val favs = d.allFavourites().toSet()
                val ovs = d.allOverrides().associate { it.contentKey to AudioKind.valueOf(it.kindName) }
                overrides.value = ovs
                allItems.value = allItems.value.map {
                    if (favs.contains(it.uri)) it.copy(isFavourite = true) else it
                }
                refreshPlaylists()
                val since = System.currentTimeMillis() / 1000L - 30L * 24 * 3600
                playLogs.value = d.recentPlays(since)
                log("db loaded favs=${favs.size} overrides=${ovs.size} plays=${playLogs.value.size}")
            } catch (t: Throwable) {
                log("db load FAILED: ${t.message}")
            }
        }
    }

    private fun subscribe(p: PlayerController) {
        sub?.cancel()
        sub = viewModelScope.launch {
            launch { p.current.collect { current.value = it; onTrackChanged(it) } }
            launch { p.isPlaying.collect { isPlaying.value = it } }
            launch { p.progressMs.collect { progressMs.value = it } }
            launch { p.repeatMode.collect { repeatMode.value = it } }
        }
    }

    private val allItems = MutableStateFlow(SampleLibrary.items)
    private val usingRealLibrary = MutableStateFlow(false)
    private val showRationale = MutableStateFlow(false)
    private val showDenied = MutableStateFlow(false)
    private val notice = MutableStateFlow("")
    /** Set when a file delete succeeds — shown as an alert, not just a banner. */
    val deletedAlert = MutableStateFlow<String?>(null)
    private val overrides = MutableStateFlow(mapOf<String, AudioKind>())
    private val playlists = MutableStateFlow<List<PlaylistWithCount>>(emptyList())
    private val openPlaylistId = MutableStateFlow<Long?>(null)
    private val openPlaylistTracks = MutableStateFlow<List<AudioItem>>(emptyList())
    private val tab = MutableStateFlow(LibraryTab.SONGS)
    private val view = MutableStateFlow(LibraryView.ALL)
    private val sort = MutableStateFlow(LibrarySort.TITLE_ASC)
    private val query = MutableStateFlow("")
    private val lastRescan = MutableStateFlow("")

    val state: StateFlow<LibraryUiState> = combine(
        allItems, usingRealLibrary, showRationale, showDenied, overrides, tab,
        view, sort, query, lastRescan, playlists, openPlaylistId, openPlaylistTracks, notice
    ) { arr ->
        @Suppress("UNCHECKED_CAST")
        val items = (arr[0] as List<AudioItem>).map { item ->
            val ov = (arr[4] as Map<String, AudioKind>)[item.uri]
            if (ov != null) item.copy(kind = ov) else item
        }
        val t = arr[5] as LibraryTab
        val fs = LibraryFilter.FilterState(
            tab = t,
            view = arr[6] as LibraryView,
            sort = arr[7] as LibrarySort,
            query = arr[8] as String,
            nowSec = nowSec
        )
        @Suppress("UNCHECKED_CAST")
        LibraryUiState(
            items = items, visible = LibraryFilter.filter(items, fs), tab = t,
            view = fs.view, sort = fs.sort, query = fs.query,
            // Count only what the current tab can show, so "New · 3" on
            // Songs never counts recordings the user cannot see there.
            newCount = items.count { item ->
                val inTab = when (t) {
                    LibraryTab.SONGS -> item.kind == AudioKind.SONG
                    LibraryTab.RECORDINGS -> item.kind == AudioKind.RECORDING
                    LibraryTab.ALL -> true
                    LibraryTab.PLAYLISTS -> false
                    LibraryTab.BODY -> false
                }
                inTab && LibraryFilter.isNew(item.dateAddedSec, nowSec)
            },
            lastRescan = arr[9] as String,
            usingRealLibrary = arr[1] as Boolean,
            showRationale = arr[2] as Boolean,
            showDenied = arr[3] as Boolean,
            playlists = arr[10] as List<PlaylistWithCount>,
            openPlaylistId = arr[11] as Long?,
            openPlaylistTracks = arr[12] as List<AudioItem>,
            notice = arr[13] as String
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, LibraryUiState())

    // ---------- library ----------

    fun onPermissionResult(granted: Boolean, ctx: Context) {
        showRationale.value = false
        if (!granted) {
            showDenied.value = true
            log("perm DENIED — staying on fixtures")
            return
        }
        log("perm GRANTED — reading MediaStore")
        reloadLibrary(ctx)
    }

    fun reloadLibrary(ctx: Context) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val real = MediaStoreReader.read(ctx.applicationContext)
                val favs = withContext(Dispatchers.IO) { dao?.allFavourites()?.toSet() ?: emptySet() }
                val items = real.map { if (favs.contains(it.uri)) it.copy(isFavourite = true) else it }
                allItems.value = items
                qstate.value = QueueLogic.remap(
                    QueueLogic.automount(qstate.value, items.filter { it.kind == AudioKind.SONG }),
                    items
                )
                usingRealLibrary.value = true
                val songs = real.count { it.kind == AudioKind.SONG }
                val recs = real.count { it.kind == AudioKind.RECORDING }
                val tones = real.count { it.kind == AudioKind.TONE }
                lastRescan.value = "Found $songs songs, $recs recordings."
                notice.value = lastRescan.value
                log("library real total=${real.size} songs=$songs recs=$recs tones=$tones")
            } catch (t: Throwable) {
                log("library read FAILED: ${t.message}")
                notice.value = "Could not read your library."
            }
        }
    }

    /** Cold start without permission. First launch ever -> rationale;
     *  previously asked/denied -> stay quiet (demo library, no nag).
     *  The user can still grant via Rescan, which re-shows the rationale. */
    fun onStartupNoPermission(firstLaunch: Boolean) {
        showRationale.value = firstLaunch
        showDenied.value = false
        if (!firstLaunch) notice.value = "Demo library — allow access to see your music."
        log("perm startup no-grant firstLaunch=$firstLaunch")
    }

    /** Rescan tap without permission -> show the rationale once, don't reload. */
    fun onRescanNeedsPermission() {
        showRationale.value = true
        showDenied.value = false
        log("perm rescan needs grant")
    }

    fun onDismissRationale() {
        showRationale.value = false
        notice.value = "Demo library — allow access to see your music."
        log("perm rationale dismissed")
    }
    fun onDismissDenied() {
        showDenied.value = false
        notice.value = "Demo library — allow access to see your music."
    }
    fun onClearNotice() { notice.value = "" }
    fun onClearDeleted() { deletedAlert.value = null }

    fun onTab(t: LibraryTab) {
        log("ui.tab=${t.name}")
        // Leaving the playlist view by tapping a tab must also drop the
        // open playlist, otherwise its title outlives the tab it belongs to.
        if (openPlaylistId.value != null && t != LibraryTab.PLAYLISTS) {
            openPlaylistId.value = null
            openPlaylistTracks.value = emptyList()
        }
        tab.value = t
        // Tones only exists in All: leaving All drops back to the full list.
        if (t != LibraryTab.ALL && view.value == LibraryView.TONES) view.value = LibraryView.ALL
    }
    fun onQuery(q: String) { query.value = q }

    /** Single-select: tapping the active view returns to the full A–Z list. */
    fun onSelectView(v: LibraryView) {
        val previous = view.value
        view.value = if (v == previous && v != LibraryView.ALL) LibraryView.ALL else v
        // "New" means recent-first by definition, unless the user has
        // explicitly picked another sort already.
        if (view.value == LibraryView.NEW && previous != LibraryView.NEW &&
            sort.value == LibrarySort.TITLE_ASC
        ) {
            sort.value = LibrarySort.RECENT_DESC
        }
        log("ui.view=${view.value} sort=${sort.value}")
    }

    fun onSort(s: LibrarySort) {
        sort.value = s
        log("ui.sort=${s.name}")
    }

    /** Row tap: visible list becomes the standard queue, tapped song plays. */
    fun onPlay(item: AudioItem) = onPlayFromList(state.value.visible, item)

    fun onPlayFromList(list: List<AudioItem>, item: AudioItem) {
        val r = QueueLogic.playFrom(qstate.value, list, item, current.value)
        qstate.value = r.state
        log("ui.play tap id=${item.id}")
        // Pass the whole list: the media session (notification/lock screen)
        // can then offer working next/previous for this queue.
        active.play(r.play ?: item, list)
    }

    /** Add to queue: goes to the dynamic queue only; never interrupts. */
    fun onAddToQueue(item: AudioItem) {
        val r = QueueLogic.addDynamic(qstate.value, item, current.value)
        qstate.value = r.state
        log("queue add id=${item.id} dyn=${r.state.dynamic.size}")
        val toPlay = r.play
        if (toPlay != null) active.play(toPlay)
        else notice.value = "Added '${item.title}' to queue."
    }

    fun onPlayViewRow(row: QueueLogic.ViewRow) {
        val cur = current.value
        when (row.kind) {
            QueueLogic.RowKind.CURRENT -> active.seekTo(0) // restart
            QueueLogic.RowKind.DYNAMIC -> {
                val r = QueueLogic.playDynamicItem(qstate.value, row.item, cur)
                qstate.value = r.state
                log("queue play dynamic id=${row.item.id}")
                r.play?.let { active.play(it) }
            }
            QueueLogic.RowKind.STANDARD -> {
                val r = QueueLogic.playFrom(qstate.value, qstate.value.standard, row.item, cur)
                qstate.value = r.state
                log("queue play standard id=${row.item.id}")
                r.play?.let { active.play(it) }
            }
        }
    }

    fun onRemoveDynamicRow(item: AudioItem) {
        qstate.value = QueueLogic.removeDynamic(qstate.value, item)
        log("queue remove dyn id=${item.id}")
    }

    fun onTogglePlay() { log("ui.toggle"); active.toggle() }

    fun onCycleRepeat() = active.cycleRepeat()

    fun onClearQueue() {
        qstate.value = QueueLogic.clearUpNext(qstate.value)
        notice.value = "Cleared up next."
        log("queue clear up next")
    }

    fun onNext() {
        val r = QueueLogic.next(qstate.value, current.value)
        qstate.value = r.state
        val toPlay = r.play
        if (toPlay != null) {
            log("queue next id=${toPlay.id}")
            active.play(toPlay)
        } else active.next(state.value.visible)
    }

    fun onPrev() {
        val r = QueueLogic.prev(qstate.value, current.value)
        qstate.value = r.state
        val toPlay = r.play
        if (toPlay != null) {
            log("queue prev id=${toPlay.id}")
            active.play(toPlay)
        } else active.prev(state.value.visible)
    }

    fun onToggleFavourite(item: AudioItem) {
        allItems.value = allItems.value.map {
            if (it.id == item.id) it.copy(isFavourite = !it.isFavourite) else it
        }
        viewModelScope.launch(Dispatchers.IO) {
            try {
                if (item.isFavourite) dao?.removeFavourite(item.uri)
                else dao?.addFavourite(Favourite(item.uri))
            } catch (t: Throwable) { log("fav persist FAILED: ${t.message}") }
        }
        log("fav id=${item.id}")
    }

    fun onReclassify(item: AudioItem, kind: AudioKind) {
        overrides.value = overrides.value + (item.uri to kind)
        viewModelScope.launch(Dispatchers.IO) {
            try { dao?.putOverride(KindOverride(item.uri, kind.name)) }
            catch (t: Throwable) { log("override persist FAILED: ${t.message}") }
        }
        log("reclassify id=${item.id} -> ${kind.name}")
    }

    fun onRescan() {
        val ctx = appCtx ?: return
        reloadLibrary(ctx)
    }

    fun onResetClassifications() {
        overrides.value = emptyMap()
        viewModelScope.launch(Dispatchers.IO) {
            try { dao?.clearOverrides() }
            catch (t: Throwable) { log("reset classifications FAILED: ${t.message}") }
        }
        notice.value = "Classifications reset."
        log("classifications reset")
    }

    // ---------- delete (system consent on Android 11+) ----------

    fun onDelete(item: AudioItem, ctx: Context, onConsent: (IntentSender) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val n = ctx.contentResolver.delete(Uri.parse(item.uri), null, null)
                log("delete id=${item.id} rows=$n")
                if (n > 0) {
                    afterRemove(item)
                    deletedAlert.value = item.title
                    log("delete alert id=${item.id}")
                } else notice.value = "Could not delete '${item.title}'."
            } catch (e: RecoverableSecurityException) {
                pendingDelete = item
                log("delete needs consent id=${item.id}")
                withContext(Dispatchers.Main) { onConsent(e.userAction.actionIntent.intentSender) }
            } catch (t: Throwable) {
                log("delete FAILED id=${item.id}: ${t.message}")
                notice.value = "Could not delete '${item.title}'."
            }
        }
    }

    fun onConsentGranted(ctx: Context) {
        val del = pendingDelete
        val ren = pendingRename
        pendingDelete = null
        pendingRename = null
        if (del != null) {
            log("consent granted for delete id=${del.id}")
            viewModelScope.launch(Dispatchers.IO) {
                try {
                    val n = ctx.contentResolver.delete(Uri.parse(del.uri), null, null)
                    log("delete-after-consent id=${del.id} rows=$n")
                    if (n > 0) { afterRemove(del); deletedAlert.value = del.title }
                } catch (t: Throwable) { log("delete-after-consent FAILED: ${t.message}") }
            }
        }
        if (ren != null) doRename(ctx, ren.first, ren.second, {})
    }

    private suspend fun afterRemove(item: AudioItem) {
        withContext(Dispatchers.Main) {
            allItems.value = allItems.value.filterNot { it.id == item.id }
            openPlaylistTracks.value = openPlaylistTracks.value.filterNot { it.id == item.id }
            if (current.value?.id == item.id) { current.value = null; isPlaying.value = false }
        }
        withContext(Dispatchers.IO) {
            try {
                dao?.removeFavourite(item.uri)
                playlists.value.forEach { dao?.removeTrack(it.id, item.uri) }
                refreshPlaylists()
            } catch (t: Throwable) { log("afterRemove cleanup FAILED: ${t.message}") }
        }
    }

    // ---------- rename (keeps file extension; system consent may apply) ----------

    fun onRename(item: AudioItem, newName: String, ctx: Context, onConsent: (IntentSender) -> Unit) {
        val clean = newName.trim()
        if (clean.isEmpty()) { notice.value = "Name cannot be empty."; return }
        viewModelScope.launch(Dispatchers.IO) { doRename(ctx, item, clean, onConsent) }
    }

    private fun doRename(ctx: Context, item: AudioItem, clean: String, onConsent: (IntentSender) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val oldDisplay = queryDisplayName(ctx, item) ?: item.title
                val ext = oldDisplay.substringAfterLast('.', "")
                val target = if (ext.isNotEmpty() && !clean.endsWith(".$ext", true)) "$clean.$ext" else clean
                val values = ContentValues().apply { put(MediaStore.Audio.Media.DISPLAY_NAME, target) }
                val n = ctx.contentResolver.update(Uri.parse(item.uri), values, null, null)
                log("rename id=${item.id} -> $target rows=$n")
                if (n > 0) {
                    reloadLibrary(ctx)
                    notice.value = "Renamed to '$clean'."
                } else notice.value = "Could not rename '${item.title}'."
            } catch (e: RecoverableSecurityException) {
                pendingRename = item to clean
                log("rename needs consent id=${item.id}")
                withContext(Dispatchers.Main) { onConsent(e.userAction.actionIntent.intentSender) }
            } catch (t: Throwable) {
                log("rename FAILED id=${item.id}: ${t.message}")
                notice.value = "Could not rename '${item.title}'."
            }
        }
    }

    private fun queryDisplayName(ctx: Context, item: AudioItem): String? {
        ctx.contentResolver.query(
            Uri.parse(item.uri), arrayOf(MediaStore.Audio.Media.DISPLAY_NAME),
            null, null, null
        )?.use { c -> if (c.moveToFirst()) return c.getString(0) }
        return null
    }

    // ---------- playlists ----------

    private suspend fun refreshPlaylists() {
        val d = dao ?: return
        val lists = d.playlistsWithCounts()
        withContext(Dispatchers.Main) {
            playlists.value = lists
            openPlaylistId.value?.let { id -> openPlaylistTracks.value = resolveTracks(id) }
        }
    }

    private suspend fun resolveTracks(id: Long): List<AudioItem> {
        val d = dao ?: return emptyList()
        val keys = d.tracksOf(id).toSet()
        val byUri = allItems.value.associateBy { it.uri }
        val ordered = d.tracksOf(id)
        return ordered.mapNotNull { byUri[it] }
    }

    fun onCreatePlaylist(name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val id = dao?.createPlaylist(Playlist(name = clean)) ?: return@launch
                log("playlist create id=$id name=$clean")
                refreshPlaylists()
                withContext(Dispatchers.Main) { openPlaylistId.value = id; openPlaylistTracks.value = emptyList() }
            } catch (t: Throwable) { log("playlist create FAILED: ${t.message}") }
        }
    }

    /** Create a playlist from the "Add to playlist" sheet and put the chosen
     *  track in it in one step — the user's intent is both. */
    fun onCreatePlaylistAndAdd(name: String, item: AudioItem) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val d = dao ?: return@launch
                val id = d.createPlaylist(Playlist(name = clean))
                d.addTrack(PlaylistTrack(id, item.uri, d.nextPosition(id)))
                log("playlist create+add id=$id name=$clean track=${item.id}")
                refreshPlaylists()
                withContext(Dispatchers.Main) {
                    notice.value = "Added '${item.title}' to '$clean'."
                }
            } catch (t: Throwable) { log("playlist create+add FAILED: ${t.message}") }
        }
    }

    fun onOpenPlaylist(id: Long?) {
        openPlaylistId.value = id
        if (id == null) return
        viewModelScope.launch(Dispatchers.IO) {
            val tracks = resolveTracks(id)
            withContext(Dispatchers.Main) { openPlaylistTracks.value = tracks }
        }
        log("playlist open id=$id")
    }

    fun loadPlaylistMembership(item: AudioItem) {
        pickerMembership.value = emptySet()
        viewModelScope.launch(Dispatchers.IO) {
            val ids = runCatching { dao?.playlistsContaining(item.uri)?.toSet() ?: emptySet() }
                .getOrDefault(emptySet())
            withContext(Dispatchers.Main) { pickerMembership.value = ids }
        }
    }

    fun onDeletePlaylist(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                dao?.clearPlaylistTracks(id)
                dao?.deletePlaylist(id)
                log("playlist delete id=$id")
                refreshPlaylists()
                withContext(Dispatchers.Main) {
                    if (openPlaylistId.value == id) { openPlaylistId.value = null; openPlaylistTracks.value = emptyList() }
                }
            } catch (t: Throwable) { log("playlist delete FAILED: ${t.message}") }
        }
    }

    fun onAddToPlaylist(playlistId: Long, item: AudioItem) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val d = dao ?: return@launch
                val pos = d.nextPosition(playlistId)
                d.addTrack(PlaylistTrack(playlistId, item.uri, pos))
                log("playlist add pid=$playlistId id=${item.id}")
                refreshPlaylists()
                withContext(Dispatchers.Main) {
                    pickerMembership.value = pickerMembership.value + playlistId
                    notice.value = "Added to playlist."
                }
            } catch (t: Throwable) { log("playlist add FAILED: ${t.message}") }
        }
    }

    fun onRemoveFromPlaylist(playlistId: Long, item: AudioItem) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                dao?.removeTrack(playlistId, item.uri)
                log("playlist remove pid=$playlistId id=${item.id}")
                refreshPlaylists()
            } catch (t: Throwable) { log("playlist remove FAILED: ${t.message}") }
        }
    }

    fun onPlayPlaylistTrack(queue: List<AudioItem>, item: AudioItem) = onPlayFromList(queue, item)

    override fun onCleared() {
        (active as? RealPlayer)?.release()
    }
}
