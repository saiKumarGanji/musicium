package com.musicium.ui

import android.content.IntentSender
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.musicium.data.RepeatMode as PlayerRepeatMode
import com.musicium.data.db.PlaylistWithCount
import android.content.Intent
import com.musicium.domain.AppShare
import com.musicium.domain.AudioItem
import com.musicium.domain.AudioKind
import com.musicium.domain.LibrarySort
import com.musicium.domain.LibraryTitle
import com.musicium.domain.LibraryTab
import com.musicium.domain.LibraryView
import com.musicium.domain.QueueLogic

private fun fmtDuration(ms: Long): String {
    if (ms <= 0) return "--:--"
    val s = (ms / 1000).toInt()
    return if (s >= 3600) {
        "%d:%02d:%02d".format(s / 3600, (s % 3600) / 60, s % 60)
    } else {
        "%d:%02d".format(s / 60, s % 60)
    }
}

private fun fmtSize(bytes: Long): String {
    if (bytes <= 0) return "—"
    val kb = bytes / 1024.0
    if (kb < 1024) return "%d KB".format(kb.toLong())
    return "%.1f MB".format(kb / 1024.0)
}

private fun fmtDate(sec: Long): String {
    if (sec <= 0) return "—"
    return try {
        val f = java.text.SimpleDateFormat("d MMM yyyy", java.util.Locale.getDefault())
        f.format(java.util.Date(sec * 1000L))
    } catch (t: Throwable) {
        "—"
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    vm: LibraryViewModel = viewModel(),
    onRequestPermission: () -> Unit = {},
    onRescan: () -> Unit = { vm.onRescan() },
    onConsent: (IntentSender) -> Unit = {}
) {
    val state by vm.state.collectAsState()
    val current by vm.current.collectAsState()
    val isPlaying by vm.isPlaying.collectAsState()
    val progress by vm.progressMs.collectAsState()
    val queueView by vm.queueView.collectAsState()
    val showPlayer by vm.showPlayer.collectAsState()
    val repeatMode by vm.repeatMode.collectAsState()
    val pickerMembership by vm.pickerMembership.collectAsState()
    var showQueue by remember { mutableStateOf(false) }
    var searchOpen by remember { mutableStateOf(false) }
    val deletedAlert by vm.deletedAlert.collectAsState()
    var detailsFor by remember { mutableStateOf<AudioItem?>(null) }
    var playlistPickerFor by remember { mutableStateOf<AudioItem?>(null) }
    var renameFor by remember { mutableStateOf<AudioItem?>(null) }
    var deleteFor by remember { mutableStateOf<AudioItem?>(null) }
    var showCreatePlaylist by remember { mutableStateOf(false) }
    var showTopMenu by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }
    var deletePlaylistFor by remember { mutableStateOf<PlaylistWithCount?>(null) }
    val ctx = LocalContext.current

    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val listState = rememberLazyListState()

    val songCount = remember(state.items) { state.items.count { it.kind == AudioKind.SONG } }
    val recCount = remember(state.items) { state.items.count { it.kind == AudioKind.RECORDING } }
    val openPlaylistName = remember(state.playlists, state.openPlaylistId) {
        state.playlists.firstOrNull { it.id == state.openPlaylistId }?.name
    }

    // Search should be ready to type the moment it opens, and closing it
    // should always clear the invisible filter + keyboard.
    LaunchedEffect(searchOpen) {
        if (searchOpen) {
            // The field is inside AnimatedVisibility, so on the first frame
            // the focus target may not be attached yet — never crash for it.
            runCatching { focusRequester.requestFocus() }
            keyboard?.show()
        } else {
            focusManager.clearFocus()
            keyboard?.hide()
        }
    }

    // A new tab/view/search always starts at the top. Without this, a list
    // scrolled far down could look empty or jump mid-list after switching.
    LaunchedEffect(state.tab, state.view, state.query) {
        listState.scrollToItem(0)
    }

    // System back steps out of overlays first: dialogs/sheets, then the
    // full-screen player, then search, then an open playlist — the app only
    // exits when nothing is open on top of the list.
    val anythingOpen = deleteFor != null || renameFor != null ||
        playlistPickerFor != null || showCreatePlaylist || showQueue ||
        detailsFor != null || (showPlayer && current != null) ||
        deletePlaylistFor != null || searchOpen || state.openPlaylistId != null
    BackHandler(enabled = anythingOpen) {
        when {
            deleteFor != null -> deleteFor = null
            renameFor != null -> renameFor = null
            playlistPickerFor != null -> playlistPickerFor = null
            showCreatePlaylist -> showCreatePlaylist = false
            showQueue -> showQueue = false
            detailsFor != null -> detailsFor = null
            deletePlaylistFor != null -> deletePlaylistFor = null
            showPlayer && current != null -> vm.closePlayer()
            searchOpen -> { searchOpen = false; vm.onQuery("") }
            state.openPlaylistId != null -> vm.onOpenPlaylist(null)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CenterAlignedTopAppBar(
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                ),
                navigationIcon = {
                    Box(
                        Modifier.padding(start = 12.dp).size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Filled.MusicNote,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                },
                title = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            "Musicium",
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (state.usingRealLibrary) {
                            Text(
                                "$songCount songs · $recCount recordings",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                },
                actions = {
                    if (state.tab != LibraryTab.PLAYLISTS && state.tab != LibraryTab.BODY) {
                        IconButton(onClick = {
                            if (searchOpen) vm.onQuery("")
                            searchOpen = !searchOpen
                        }) {
                            Icon(
                                Icons.Filled.Search,
                                contentDescription = if (searchOpen) "Close search" else "Search this tab"
                            )
                        }
                    }
                    IconButton(onClick = onRescan) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Rescan library")
                    }
                    Box {
                        IconButton(onClick = { showTopMenu = true }) {
                            Icon(Icons.Filled.MoreVert, contentDescription = "More options")
                        }
                        DropdownMenu(expanded = showTopMenu, onDismissRequest = { showTopMenu = false }) {
                            LibrarySort.entries.forEach { option ->
                                DropdownMenuItem(
                                    text = { Text(option.label) },
                                    leadingIcon = {
                                        if (state.sort == option) Icon(Icons.Filled.Check, null)
                                    },
                                    onClick = { vm.onSort(option); showTopMenu = false }
                                )
                            }
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text("Reset classifications") },
                                onClick = { showTopMenu = false; showResetConfirm = true }
                            )
                            DropdownMenuItem(
                                text = { Text("Share Musicium") },
                                onClick = {
                                    showTopMenu = false
                                    val send = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, "Musicium")
                                        putExtra(Intent.EXTRA_TEXT, AppShare.TEXT)
                                    }
                                    ctx.startActivity(Intent.createChooser(send, "Share Musicium"))
                                }
                            )
                        }
                    }
                }
            )
        },
        bottomBar = {
            AnimatedVisibility(
                visible = current != null,
                enter = expandVertically(tween(220), expandFrom = Alignment.Bottom) + fadeIn(tween(200)),
                exit = shrinkVertically(tween(200), shrinkTowards = Alignment.Bottom) + fadeOut(tween(150)),
                label = "miniplayer"
            ) {
                current?.let { playing ->
                    MiniPlayer(
                        item = playing,
                        isPlaying = isPlaying,
                        progressMs = progress,
                        queueSize = queueView.size,
                        onTogglePlay = { vm.onTogglePlay() },
                        onPrev = { vm.onPrev() },
                        onNext = { vm.onNext() },
                        onSeek = { vm.onSeek(it) },
                        onOpenQueue = { showQueue = true },
                        onOpenPlayer = { vm.openPlayer() }
                    )
                }
            }
        }
    ) { pad ->
        // Static header (tabs, chips, search stay fixed) — only the list
        // scrolls. This also removes the old search-over-list overlap.
        Column(Modifier.fillMaxSize().padding(pad)) {
            LibraryTabs(tab = state.tab, onTab = { vm.onTab(it) })

            // The top bar keeps the app name; the section's own name sits
            // here, so it changes with the tab instead of replacing it.
            if (state.tab != LibraryTab.PLAYLISTS && state.tab != LibraryTab.BODY) {
                Row(
                    Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 6.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text(
                        LibraryTitle.of(state.tab, null),
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        if (state.visible.size == 1) "1 track" else "${state.visible.size} tracks",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            AnimatedVisibility(visible = state.notice.isNotEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Row(
                        Modifier.padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            state.notice,
                            Modifier.weight(1f),
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        IconButton(onClick = { vm.onClearNotice() }, modifier = Modifier.size(40.dp)) {
                            Icon(Icons.Filled.Close, contentDescription = "Dismiss")
                        }
                    }
                }
            }

            if (state.tab == LibraryTab.BODY) {
                BodyScreen(vm = vm)
            } else if (state.tab == LibraryTab.PLAYLISTS) {
                PlaylistsView(
                    state = state,
                    currentId = current?.id,
                    isPlaying = isPlaying,
                    onCreate = { showCreatePlaylist = true },
                    onOpen = { vm.onOpenPlaylist(it) },
                    onDeletePlaylist = { deletePlaylistFor = it },
                    onPlay = { queue, item -> vm.onPlayPlaylistTrack(queue, item) },
                    onRemove = { pid, item -> vm.onRemoveFromPlaylist(pid, item) },
                    onBack = { vm.onOpenPlaylist(null) }
                )
            } else {
                // Single-select view: exactly one is active. New sorts
                // most-recent first; A–Z is the full list, sorted A–Z.
                LazyRow(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    item {
                        FilterChip(
                            selected = state.view == LibraryView.ALL,
                            onClick = { vm.onSelectView(LibraryView.ALL) },
                            label = { Text("A–Z") }
                        )
                    }
                    item {
                        FilterChip(
                            selected = state.view == LibraryView.NEW,
                            onClick = { vm.onSelectView(LibraryView.NEW) },
                            label = {
                                Text(if (state.newCount > 0) "New · ${state.newCount}" else "New")
                            }
                        )
                    }
                    item {
                        FilterChip(
                            selected = state.view == LibraryView.FAVOURITES,
                            onClick = { vm.onSelectView(LibraryView.FAVOURITES) },
                            label = { Text("Favourites") },
                            leadingIcon = {
                                Icon(
                                    Icons.Filled.Favorite,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        )
                    }
                    if (state.tab == LibraryTab.ALL) {
                        item {
                            FilterChip(
                                selected = state.view == LibraryView.TONES,
                                onClick = { vm.onSelectView(LibraryView.TONES) },
                                label = { Text("Tones") }
                            )
                        }
                    }
                }

                AnimatedVisibility(visible = searchOpen) {
                    OutlinedTextField(
                        value = state.query,
                        onValueChange = { vm.onQuery(it) },
                        modifier = Modifier.fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                            .focusRequester(focusRequester),
                        placeholder = { Text("Search title or artist") },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        trailingIcon = {
                            if (state.query.isNotEmpty()) {
                                IconButton(onClick = { vm.onQuery("") }) {
                                    Icon(Icons.Filled.Close, contentDescription = "Clear search")
                                }
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        ),
                        singleLine = true
                    )
                }

                if (state.visible.isEmpty()) {
                    EmptyState(
                        tab = state.tab,
                        view = state.view,
                        hasQuery = state.query.isNotBlank(),
                        onShowAll = { vm.onSelectView(LibraryView.ALL) },
                        onViewAll = { vm.onTab(LibraryTab.ALL) },
                        onClearSearch = { vm.onQuery("") }
                    )
                } else {
                    LazyColumn(
                        Modifier.fillMaxSize(),
                        state = listState,
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(
                            start = 8.dp, end = 8.dp, top = 4.dp, bottom = 12.dp
                        )
                    ) {
                        items(state.visible, key = { it.id }) { item ->
                            TrackRow(
                                item = item,
                                showKind = state.tab == LibraryTab.ALL,
                                isCurrent = current?.id == item.id,
                                isPlaying = isPlaying && current?.id == item.id,
                                onPlay = { vm.onPlay(item) },
                                onFav = { vm.onToggleFavourite(item) },
                                onMore = { detailsFor = item }
                            )
                        }
                    }
                }
            }
        }
    }

    if (state.showRationale) {
        AlertDialog(
            onDismissRequest = { vm.onDismissRationale() },
            icon = { Icon(Icons.Filled.LibraryMusic, contentDescription = null) },
            title = { Text("Your music, only yours") },
            text = {
                Text(
                    "Musicium needs access to your audio files to show your songs. " +
                        "Nothing leaves your device — no accounts, no ads, no tracking."
                )
            },
            confirmButton = { TextButton(onClick = onRequestPermission) { Text("Allow access") } },
            dismissButton = { TextButton(onClick = { vm.onDismissRationale() }) { Text("Not now") } }
        )
    }
    if (state.showDenied) {
        AlertDialog(
            onDismissRequest = { vm.onDismissDenied() },
            icon = { Icon(Icons.Filled.LibraryMusic, contentDescription = null) },
            title = { Text("Permission needed") },
            text = {
                Text("Without permission the library shows demo songs only. You can allow access anytime.")
            },
            confirmButton = { TextButton(onClick = onRequestPermission) { Text("Allow access") } },
            dismissButton = { TextButton(onClick = { vm.onDismissDenied() }) { Text("Use demo") } }
        )
    }
    detailsFor?.let { item ->
        val sheetState = rememberModalBottomSheetState()
        val isCurrent = current?.id == item.id
        val isFav = state.items.firstOrNull { it.id == item.id }?.isFavourite ?: item.isFavourite
        val moveTarget = if (item.kind == AudioKind.SONG) AudioKind.RECORDING else AudioKind.SONG
        ModalBottomSheet(
            onDismissRequest = { detailsFor = null },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            Column(Modifier.fillMaxWidth().padding(bottom = 28.dp)) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    ArtworkTile(title = item.title, size = 56.dp, corner = 14.dp, iconSize = 26.dp)
                    Column(Modifier.weight(1f)) {
                        Text(
                            item.title,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            "${item.artist} · ${fmtDuration(item.durationMs)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (isCurrent) {
                        Text(
                            if (isPlaying) "Playing" else "Paused",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                SheetAction(
                    icon = Icons.Filled.PlayArrow, label = "Play",
                    onClick = { vm.onPlay(item); detailsFor = null }
                )
                if (!isCurrent) {
                    SheetAction(
                        icon = Icons.AutoMirrored.Filled.QueueMusic, label = "Add to queue",
                        onClick = { vm.onAddToQueue(item); detailsFor = null }
                    )
                }
                SheetAction(
                    icon = Icons.AutoMirrored.Filled.PlaylistAdd, label = "Add to playlist",
                    onClick = {
                        vm.loadPlaylistMembership(item)
                        playlistPickerFor = item
                        detailsFor = null
                    }
                )
                SheetAction(
                    icon = if (isFav) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                    label = if (isFav) "Remove from favourites" else "Add to favourites",
                    onClick = { vm.onToggleFavourite(item); detailsFor = null }
                )
                SheetAction(
                    icon = Icons.Filled.SwapHoriz,
                    label = if (item.kind == AudioKind.SONG) "Move to Recordings" else "Move to Songs",
                    onClick = { vm.onReclassify(item, moveTarget); detailsFor = null }
                )
                SheetAction(
                    icon = Icons.Filled.Edit, label = "Rename",
                    onClick = { renameFor = item; detailsFor = null }
                )
                SheetAction(
                    icon = Icons.Filled.Delete, label = "Delete from device",
                    tint = MaterialTheme.colorScheme.error,
                    labelColor = MaterialTheme.colorScheme.error,
                    onClick = { deleteFor = item; detailsFor = null }
                )
            }
        }
    }
    playlistPickerFor?.let { item ->
        var newName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { playlistPickerFor = null },
            title = { Text("Add to playlist") },
            text = {
                Column {
                    Text(
                        item.title,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(12.dp))
                    if (state.playlists.isEmpty()) {
                        Text("No playlists yet. Name your first one below.")
                    } else {
                        state.playlists.forEach { pl ->
                            Row(
                                Modifier.fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(enabled = pl.id !in pickerMembership) {
                                        vm.onAddToPlaylist(pl.id, item)
                                        playlistPickerFor = null
                                    }
                                    .padding(horizontal = 8.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(pl.name, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, maxLines = 1)
                                if (pl.id in pickerMembership) {
                                    Icon(
                                        Icons.Filled.Check,
                                        contentDescription = "Already in ${pl.name}",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        "Added",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                } else {
                                    Text(
                                        "${pl.trackCount}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        placeholder = { Text("New playlist name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = newName.isNotBlank(),
                    onClick = {
                        vm.onCreatePlaylistAndAdd(newName, item)
                        playlistPickerFor = null
                    }
                ) { Text("Create playlist") }
            },
            dismissButton = { TextButton(onClick = { playlistPickerFor = null }) { Text("Cancel") } }
        )
    }
    renameFor?.let { item ->
        var newName by remember(item.id) { mutableStateOf(item.title) }
        AlertDialog(
            onDismissRequest = { renameFor = null },
            title = { Text("Rename track") },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    enabled = newName.isNotBlank(),
                    onClick = {
                        vm.onRename(item, newName, ctx, onConsent)
                        renameFor = null
                    }
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { renameFor = null }) { Text("Cancel") } }
        )
    }
    deleteFor?.let { item ->
        AlertDialog(
            onDismissRequest = { deleteFor = null },
            icon = { Icon(Icons.Filled.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
            title = { Text("Delete '${item.title}'?") },
            text = { Text("This removes the file from your device. You can't undo it.") },
            confirmButton = {
                TextButton(onClick = {
                    vm.onDelete(item, ctx, onConsent)
                    deleteFor = null
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { deleteFor = null }) { Text("Cancel") } }
        )
    }
    deletePlaylistFor?.let { pl ->
        AlertDialog(
            onDismissRequest = { deletePlaylistFor = null },
            icon = { Icon(Icons.Filled.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
            title = { Text("Delete playlist '${pl.name}'?") },
            text = { Text("Only the playlist is removed — your songs stay on the device.") },
            confirmButton = {
                TextButton(onClick = {
                    vm.onDeletePlaylist(pl.id)
                    deletePlaylistFor = null
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { deletePlaylistFor = null }) { Text("Cancel") } }
        )
    }
    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("Reset classifications?") },
            text = { Text("All manual moves between Songs and Recordings will be cleared. Files stay on your device.") },
            confirmButton = {
                TextButton(onClick = { vm.onResetClassifications(); showResetConfirm = false }) { Text("Reset") }
            },
            dismissButton = { TextButton(onClick = { showResetConfirm = false }) { Text("Cancel") } }
        )
    }
    if (showCreatePlaylist) {
        var newName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreatePlaylist = false },
            title = { Text("New playlist") },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    placeholder = { Text("Playlist name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    enabled = newName.isNotBlank(),
                    onClick = {
                        vm.onCreatePlaylist(newName)
                        showCreatePlaylist = false
                    }
                ) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showCreatePlaylist = false }) { Text("Cancel") } }
        )
    }
    if (showQueue) {
        QueueSheet(
            rows = queueView,
            currentId = current?.id,
            isPlaying = isPlaying,
            onDismiss = { showQueue = false },
            onPlayRow = { row ->
                vm.onPlayViewRow(row)
                showQueue = false
            },
            onRemove = { vm.onRemoveDynamicRow(it) },
            onClearUpNext = { vm.onClearQueue() }
        )
    }
    AnimatedVisibility(
        visible = showPlayer && current != null,
        enter = slideInVertically(tween(350, easing = FastOutSlowInEasing)) { it } + fadeIn(tween(200)),
        exit = slideOutVertically(tween(250)) { it } + fadeOut(tween(150)),
        label = "player"
    ) {
        current?.let { playing ->
            NowPlayingSheet(
                item = playing,
                isPlaying = isPlaying,
                progressMs = progress,
                isFavourite = state.items.firstOrNull { it.id == playing.id }?.isFavourite ?: false,
                queueSize = queueView.size,
                onClose = { vm.closePlayer() },
                onTogglePlay = { vm.onTogglePlay() },
                onNext = { vm.onNext() },
                onPrev = { vm.onPrev() },
                onSeek = { vm.onSeek(it) },
                repeatMode = repeatMode,
                onCycleRepeat = { vm.onCycleRepeat() },
                onFav = { vm.onToggleFavourite(playing) },
                onOpenQueue = { showQueue = true }
            )
        }
    }
    deletedAlert?.let { name ->
        AlertDialog(
            onDismissRequest = { vm.onClearDeleted() },
            title = { Text("Deleted") },
            text = { Text("“$name” was removed from your device.") },
            confirmButton = { TextButton(onClick = { vm.onClearDeleted() }) { Text("OK") } }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LibraryTabs(tab: LibraryTab, onTab: (LibraryTab) -> Unit) {
    val tabs = listOf(
        LibraryTab.SONGS to "Songs",
        LibraryTab.RECORDINGS to "Recordings",
        LibraryTab.ALL to "All",
        LibraryTab.PLAYLISTS to "Playlists",
        LibraryTab.BODY to "Body"
    )
    SingleChoiceSegmentedButtonRow(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        tabs.forEachIndexed { index, (value, label) ->
            SegmentedButton(
                selected = tab == value,
                onClick = { onTab(value) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = tabs.size),
                modifier = Modifier.weight(1f),
                // No check icon: it crowds the long "Recordings" label into
                // truncation on narrow phones. Fill colour shows selection.
                icon = {},
                label = {
                    Text(
                        label,
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            )
        }
    }
}

@Composable
private fun ArtworkTile(
    title: String,
    size: androidx.compose.ui.unit.Dp,
    corner: androidx.compose.ui.unit.Dp = 12.dp,
    iconSize: androidx.compose.ui.unit.Dp = 22.dp
) {
    Box(
        Modifier.size(size).clip(RoundedCornerShape(corner)).background(trackAccent(title)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            Icons.Filled.MusicNote,
            contentDescription = null,
            tint = DiscOnAccent.copy(alpha = 0.92f),
            modifier = Modifier.size(iconSize)
        )
    }
}

/** Three small bars that breathe while a track plays; a still note otherwise. */
@Composable
private fun PlayingBars(isPlaying: Boolean, modifier: Modifier = Modifier) {
    if (!isPlaying) {
        Icon(
            Icons.Filled.Pause,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = modifier.size(20.dp)
        )
        return
    }
    val transition = rememberInfiniteTransition(label = "eq")
    val phases = listOf(0, 1, 2).map { i ->
        transition.animateFloat(
            initialValue = 0.35f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(480 + i * 140, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "bar$i"
        )
    }
    Row(
        modifier.height(20.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        phases.forEach { phase ->
            Box(
                Modifier.width(4.dp).height((6 + 14 * phase.value).dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(MaterialTheme.colorScheme.primary)
            )
        }
    }
}

/** Vinyl record hero: near-black disc with groove rings, brand-color label,
 *  spindle hole. Rotates slowly while playing via [angle]. Flat inks only. */
@Composable
private fun VinylHero(title: String, angle: Float, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier = modifier) {
        val disc = maxWidth.coerceAtMost(320.dp)
        Box(
            Modifier.width(disc).aspectRatio(1f).align(Alignment.Center)
                .graphicsLayer { rotationZ = angle }
                .clip(CircleShape)
                .background(androidx.compose.ui.graphics.Color(0xFF17171B)),
            contentAlignment = Alignment.Center
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val r = size.minDimension / 2f
                // Groove rings: thin strokes, low alpha, flat — no gradients.
                for (i in 1..6) {
                    drawCircle(
                        color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.07f),
                        radius = r * (0.38f + 0.09f * i),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2f)
                    )
                }
            }
            Box(
                Modifier.fillMaxSize(0.36f).clip(CircleShape).background(trackAccent(title)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Filled.MusicNote,
                    contentDescription = null,
                    tint = DiscOnAccent.copy(alpha = 0.95f),
                    modifier = Modifier.size(36.dp)
                )
            }
            Box(
                Modifier.fillMaxSize(0.045f).clip(CircleShape)
                    .background(MaterialTheme.colorScheme.background)
            )
        }
    }
}

/** Small icon + label action under the transport controls (56dp target). */
@Composable
private fun PlayerAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    description: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .semantics { contentDescription = description }
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = if (active) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(26.dp)
        )
        Spacer(Modifier.height(2.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = if (active) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun TrackRow(
    item: AudioItem,
    showKind: Boolean,
    isCurrent: Boolean,
    isPlaying: Boolean,
    onPlay: () -> Unit,
    onFav: () -> Unit,
    onMore: () -> Unit
) {
    val container = if (isCurrent) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
    } else {
        MaterialTheme.colorScheme.background
    }
    Row(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(container)
            .clickable(onClick = onPlay)
            .semantics {
                contentDescription =
                    "${item.title} by ${item.artist}, ${fmtDuration(item.durationMs)}" +
                        if (isCurrent) ", now playing" else ""
            }
            .padding(start = 8.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ArtworkTile(title = item.title, size = 48.dp)
        Column(Modifier.weight(1f)) {
            Text(
                item.title,
                style = MaterialTheme.typography.bodyLarge,
                color = if (isCurrent) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurface,
                fontWeight = if (isCurrent) androidx.compose.ui.text.font.FontWeight.SemiBold
                else androidx.compose.ui.text.font.FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                "${item.artist} · ${fmtDuration(item.durationMs)}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (showKind) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Text(
                    when (item.kind) {
                        AudioKind.SONG -> "Song"
                        AudioKind.RECORDING -> "Recording"
                        AudioKind.TONE -> "Tone"
                        AudioKind.OTHER -> "Other"
                    },
                    Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (isCurrent) {
            PlayingBars(isPlaying = isPlaying)
        }
        IconButton(onClick = onFav, modifier = Modifier.size(48.dp)) {
            Icon(
                if (item.isFavourite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                contentDescription = if (item.isFavourite) "Remove ${item.title} from favourites"
                else "Add ${item.title} to favourites",
                tint = if (item.isFavourite) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        IconButton(onClick = onMore, modifier = Modifier.size(48.dp)) {
            Icon(Icons.Filled.MoreVert, contentDescription = "More actions for ${item.title}")
        }
    }
}

@Composable
private fun MiniPlayer(
    item: AudioItem,
    isPlaying: Boolean,
    progressMs: Long,
    queueSize: Int,
    onTogglePlay: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onSeek: (Long) -> Unit,
    onOpenQueue: () -> Unit,
    onOpenPlayer: () -> Unit
) {
    var dragUp by remember { mutableStateOf(0f) }
    var scrub by remember(item.id) { mutableStateOf<Float?>(null) }
    val total = item.durationMs.coerceAtLeast(1L)
    val shown = (scrub?.toLong() ?: progressMs).coerceIn(0L, total)
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(20.dp),
        shadowElevation = 6.dp,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)
            .navigationBarsPadding()
            .pointerInput(item.id) {
                detectVerticalDragGestures(
                    onDragEnd = {
                        if (dragUp < -70f) onOpenPlayer()
                        dragUp = 0f
                    },
                    onVerticalDrag = { _, dy -> dragUp += dy }
                )
            }
            .clickable(onClick = onOpenPlayer)
    ) {
        Column {
            // Scrubbable progress: the top row is the seek slider plus the
            // queue shortcut, so the transport row below stays readable.
            Row(
                Modifier.fillMaxWidth().padding(start = 14.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Slider(
                    value = shown.toFloat(),
                    onValueChange = { scrub = it },
                    onValueChangeFinished = {
                        scrub?.let { onSeek(it.toLong()) }
                        scrub = null
                    },
                    valueRange = 0f..total.toFloat(),
                    modifier = Modifier.weight(1f).height(24.dp)
                        .semantics {
                            contentDescription = "Seek, ${fmtDuration(shown)} of ${fmtDuration(total)}"
                        }
                )
                IconButton(onClick = onOpenQueue, modifier = Modifier.size(48.dp)) {
                    Icon(
                        Icons.AutoMirrored.Filled.QueueMusic,
                        contentDescription = "Open queue, $queueSize tracks",
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Row(
                Modifier.padding(start = 10.dp, end = 6.dp, top = 0.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ArtworkTile(title = item.title, size = 44.dp, corner = 10.dp, iconSize = 20.dp)
                Column(Modifier.weight(1f).padding(start = 4.dp)) {
                    Text(
                        item.title,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        item.artist,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onPrev, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Filled.SkipPrevious, contentDescription = "Previous track")
                }
                FilledIconButton(
                    onClick = onTogglePlay,
                    modifier = Modifier.size(48.dp),
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Icon(
                        if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        modifier = Modifier.size(26.dp)
                    )
                }
                IconButton(onClick = onNext, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Filled.SkipNext, contentDescription = "Next track")
                }
            }
        }
    }
}

@Composable
private fun EmptyState(
    tab: LibraryTab,
    view: LibraryView,
    hasQuery: Boolean,
    onShowAll: () -> Unit,
    onViewAll: () -> Unit,
    onClearSearch: () -> Unit
) {
    // The reason the list is empty decides the message: a filter with no
    // results is not the same as an empty tab or a missing permission.
    val title = when {
        hasQuery -> "No matches in this tab"
        view == LibraryView.NEW -> "Nothing new yet"
        view == LibraryView.FAVOURITES -> "No favourites yet"
        view == LibraryView.TONES -> "No tones found"
        tab == LibraryTab.SONGS -> "No songs here yet"
        tab == LibraryTab.RECORDINGS -> "No recordings here yet"
        else -> "Nothing here yet"
    }
    val body = when {
        hasQuery -> "Try a different title or artist, or clear the search."
        view == LibraryView.NEW -> "Songs added in the last 30 days show up here."
        view == LibraryView.FAVOURITES -> "Tap the heart on any track to keep it here."
        view == LibraryView.TONES -> "Ringtone, notification and alarm sounds appear here."
        tab == LibraryTab.SONGS ->
            "Songs live here. Voice notes and call recordings stay in Recordings, so this list stays music-only."
        tab == LibraryTab.RECORDINGS ->
            "Recordings live here, kept apart from your songs on purpose."
        else -> "Allow audio access or rescan to fill your library."
    }
    Column(
        Modifier.fillMaxSize().padding(horizontal = 32.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            Modifier.size(84.dp).clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Filled.LibraryMusic,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(38.dp)
            )
        }
        Spacer(Modifier.height(20.dp))
        Text(
            title,
            style = MaterialTheme.typography.headlineSmall,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        Spacer(Modifier.height(20.dp))
        if (hasQuery) {
            Button(onClick = onClearSearch) { Text("Clear search") }
        } else if (view != LibraryView.ALL) {
            FilledTonalButton(onClick = onShowAll) { Text("Show all") }
        } else if (tab != LibraryTab.ALL) {
            FilledTonalButton(onClick = onViewAll) { Text("View everything") }
        }
    }
}

@Composable
private fun SheetAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: androidx.compose.ui.graphics.Color? = null,
    labelColor: androidx.compose.ui.graphics.Color? = null,
    onClick: () -> Unit
) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = tint ?: MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(24.dp)
        )
        Text(
            label,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodyLarge,
            color = labelColor ?: MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun PlaylistsView(
    state: LibraryUiState,
    currentId: Long?,
    isPlaying: Boolean,
    onCreate: () -> Unit,
    onOpen: (Long) -> Unit,
    onDeletePlaylist: (PlaylistWithCount) -> Unit,
    onPlay: (List<AudioItem>, AudioItem) -> Unit,
    onRemove: (Long, AudioItem) -> Unit,
    onBack: () -> Unit
) {
    val openId = state.openPlaylistId
    if (openId == null) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Row(
                    Modifier.fillMaxWidth().padding(bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Playlists", style = MaterialTheme.typography.headlineSmall)
                        Text(
                            "Your own mixes, kept on this device.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    FilledTonalButton(onClick = onCreate) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("New")
                    }
                }
            }
            if (state.playlists.isEmpty()) {
                item {
                    Column(
                        Modifier.fillMaxWidth().padding(vertical = 40.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            Modifier.size(84.dp).clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.QueueMusic,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(38.dp)
                            )
                        }
                        Spacer(Modifier.height(18.dp))
                        Text("No playlists yet", style = MaterialTheme.typography.titleLarge)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Create one, then add songs from the ⋯ menu on any track.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                        Spacer(Modifier.height(18.dp))
                        Button(onClick = onCreate) { Text("Create playlist") }
                    }
                }
            } else {
                items(state.playlists, key = { it.id }) { pl ->
                    Card(
                        onClick = { onOpen(pl.id) },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            Modifier.padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                Modifier.size(48.dp).clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.QueueMusic,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Column(Modifier.weight(1f)) {
                                Text(
                                    pl.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    if (pl.trackCount == 1) "1 track" else "${pl.trackCount} tracks",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = { onDeletePlaylist(pl) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    Icons.Filled.Delete,
                                    contentDescription = "Delete playlist ${pl.name}",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    } else {
        val queue = state.openPlaylistTracks
        val playlistName = state.playlists.firstOrNull { it.id == openId }?.name ?: "Playlist"
        if (queue.isEmpty()) {
            Column(
                Modifier.fillMaxSize().padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                TextButton(onClick = { onBack() }) { Text("Back to playlists") }
                Spacer(Modifier.height(4.dp))
                Text(playlistName, style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(8.dp))
                Text(
                    "This playlist is empty. Add songs from the ⋯ menu on any track.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
        } else {
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                    start = 8.dp, end = 8.dp, top = 8.dp, bottom = 12.dp
                )
            ) {
                item {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { onBack() }, modifier = Modifier.size(40.dp)) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back to playlists"
                            )
                        }
                        Column(Modifier.weight(1f)) {
                            Text(playlistName, style = MaterialTheme.typography.headlineSmall, maxLines = 1)
                            Text(
                                if (queue.size == 1) "1 track" else "${queue.size} tracks",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(onClick = { onPlay(queue, queue.first()) }) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Play")
                        }
                    }
                }
                items(queue, key = { it.id }) { item ->
                    Row(
                        Modifier.fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (currentId == item.id) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                } else {
                                    MaterialTheme.colorScheme.background
                                }
                            )
                            .clickable { onPlay(queue, item) }
                            .padding(start = 8.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ArtworkTile(title = item.title, size = 48.dp)
                        Column(Modifier.weight(1f)) {
                            Text(item.title, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "${item.artist} · ${fmtDuration(item.durationMs)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (currentId == item.id) PlayingBars(isPlaying = isPlaying)
                        IconButton(
                            onClick = { onRemove(openId, item) },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = "Remove ${item.title} from playlist")
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QueueSheet(
    rows: List<QueueLogic.ViewRow>,
    currentId: Long?,
    isPlaying: Boolean,
    onDismiss: () -> Unit,
    onPlayRow: (QueueLogic.ViewRow) -> Unit,
    onRemove: (AudioItem) -> Unit,
    onClearUpNext: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState()
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(Modifier.fillMaxWidth().padding(bottom = 20.dp)) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Queue", style = MaterialTheme.typography.titleLarge)
                    Text(
                        if (rows.isEmpty()) "Nothing queued" else "${rows.size} tracks",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (rows.any { it.kind != QueueLogic.RowKind.CURRENT }) {
                    TextButton(onClick = onClearUpNext) { Text("Clear") }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close queue")
                }
            }
            if (rows.isEmpty()) {
                Text(
                    "Queue is empty. Tap a song to start playing.",
                    Modifier.padding(horizontal = 20.dp, vertical = 20.dp),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                LazyColumn(Modifier.heightIn(max = 520.dp)) {
                    var lastSection = ""
                    items(rows.size) { i ->
                        val row = rows[i]
                        val section = when (row.kind) {
                            QueueLogic.RowKind.CURRENT -> "Now playing"
                            QueueLogic.RowKind.DYNAMIC -> "Up next"
                            QueueLogic.RowKind.STANDARD -> "Then"
                        }
                        if (section != lastSection) {
                            lastSection = section
                            Text(
                                section,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 4.dp)
                            )
                        }
                        val isCurrentRow = row.kind == QueueLogic.RowKind.CURRENT
                        Row(
                            Modifier.fillMaxWidth()
                                .background(
                                    if (isCurrentRow) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerLow
                                    }
                                )
                                .clickable { onPlayRow(row) }
                                .padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ArtworkTile(title = row.item.title, size = 42.dp, corner = 10.dp, iconSize = 18.dp)
                            Column(Modifier.weight(1f)) {
                                Text(
                                    row.item.title,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = if (isCurrentRow) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    row.item.artist,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (isCurrentRow) PlayingBars(isPlaying = isPlaying)
                            if (row.kind == QueueLogic.RowKind.DYNAMIC) {
                                IconButton(
                                    onClick = { onRemove(row.item) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.Filled.Close, contentDescription = "Remove ${row.item.title} from queue")
                                }
                            }
                        }
                        if (i < rows.lastIndex) {
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                modifier = Modifier.padding(horizontal = 20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Slow, soft drifting waves for the Now Playing page — calm by design. */
@Composable
private fun SoothingWaves(modifier: Modifier = Modifier) {
    val drift by rememberInfiniteTransition(label = "waves").animateFloat(
        initialValue = 0f,
        targetValue = (2 * kotlin.math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(9000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase"
    )
    val color = MaterialTheme.colorScheme.primary
    Canvas(modifier = modifier.heightIn(min = 48.dp).fillMaxWidth()) {
        val w = size.width
        val h = size.height
        fun wave(phase: Float, ampFrac: Float, freq: Float): androidx.compose.ui.graphics.Path {
            val p = androidx.compose.ui.graphics.Path()
            val steps = 120
            for (i in 0..steps) {
                val x = w * i / steps
                val y = h / 2f + kotlin.math.sin(i / steps * freq * 2 * kotlin.math.PI.toFloat() + phase) * ampFrac * h / 2f
                if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
            }
            return p
        }
        drawPath(
            wave(-drift * 0.6f + 1f, 0.22f, 3f),
            color = color.copy(alpha = 0.16f),
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.5f)
        )
        drawPath(
            wave(drift, 0.34f, 2f),
            color = color.copy(alpha = 0.32f),
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3f)
        )
    }
}

@Composable
private fun NowPlayingSheet(
    item: AudioItem,
    isPlaying: Boolean,
    progressMs: Long,
    isFavourite: Boolean,
    queueSize: Int,
    onClose: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    onSeek: (Long) -> Unit,
    repeatMode: PlayerRepeatMode,
    onCycleRepeat: () -> Unit,
    onFav: () -> Unit,
    onOpenQueue: () -> Unit
) {
    var showDetails by remember { mutableStateOf(false) }
    var scrub by remember(item.id) { mutableStateOf<Float?>(null) }
    val total = item.durationMs.coerceAtLeast(1L)
    val shown = (scrub?.toLong() ?: progressMs).coerceIn(0L, total)
    val ext = item.path.substringAfterLast('.', "").uppercase().ifEmpty { "AUDIO" }
    // Vinyl spin: one slow linear revolution, frozen at its last angle when
    // paused so there is never a visible snap.
    val spin = rememberInfiniteTransition(label = "vinyl").animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(16000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "angle"
    )
    var frozenAngle by remember(item.id) { mutableStateOf(0f) }
    if (isPlaying) frozenAngle = spin.value

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        LazyColumn(
            Modifier.fillMaxSize().padding(horizontal = 24.dp)
                .windowInsetsPadding(WindowInsets.safeDrawing),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onClose, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Back to list")
                    }
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            "Now playing",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            item.album.ifEmpty { "Musicium" },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    PlayingBars(isPlaying = isPlaying)
                    Spacer(Modifier.width(8.dp))
                }
            }
            item {
                // The one memorable thing: a vinyl record in flat inks that
                // turns slowly while music plays and rests when paused.
                VinylHero(
                    title = item.title,
                    angle = frozenAngle,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp)
                )
            }
            item {
                Text(
                    item.title,
                    style = MaterialTheme.typography.headlineMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "${item.artist} · ${fmtDuration(total)}",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
                Spacer(Modifier.height(6.dp))
            }
            item {
                Slider(
                    value = shown.toFloat(),
                    onValueChange = { scrub = it },
                    onValueChangeFinished = {
                        scrub?.let { onSeek(it.toLong()) }
                        scrub = null
                    },
                    valueRange = 0f..total.toFloat(),
                    modifier = Modifier.fillMaxWidth()
                        .semantics { contentDescription = "Seek, ${fmtDuration(shown)} of ${fmtDuration(total)}" }
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(fmtDuration(shown), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(fmtDuration(total), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            item {
                Row(
                    Modifier.fillMaxWidth().padding(top = 6.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onPrev, modifier = Modifier.size(56.dp)) {
                        Icon(Icons.Filled.SkipPrevious, contentDescription = "Previous track", modifier = Modifier.size(38.dp))
                    }
                    FilledIconButton(
                        onClick = onTogglePlay,
                        modifier = Modifier.size(80.dp),
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Icon(
                            if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            modifier = Modifier.size(42.dp)
                        )
                    }
                    IconButton(onClick = onNext, modifier = Modifier.size(56.dp)) {
                        Icon(Icons.Filled.SkipNext, contentDescription = "Next track", modifier = Modifier.size(38.dp))
                    }
                }
                val repeatIcon = if (repeatMode == PlayerRepeatMode.ONE) Icons.Filled.RepeatOne else Icons.Filled.Repeat
                val repeatLabel = when (repeatMode) {
                    PlayerRepeatMode.NONE -> "Repeat off"
                    PlayerRepeatMode.ALL -> "Repeat all"
                    PlayerRepeatMode.ONE -> "Repeat one"
                }
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.Top
                ) {
                    PlayerAction(
                        icon = if (isFavourite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        label = if (isFavourite) "Liked" else "Like",
                        active = isFavourite,
                        description = if (isFavourite) "Remove from favourites" else "Add to favourites",
                        onClick = onFav
                    )
                    PlayerAction(
                        icon = repeatIcon,
                        label = repeatLabel,
                        active = repeatMode != PlayerRepeatMode.NONE,
                        description = "Repeat: $repeatLabel. Tap to change.",
                        onClick = onCycleRepeat
                    )
                    PlayerAction(
                        icon = Icons.AutoMirrored.Filled.QueueMusic,
                        label = "Queue ($queueSize)",
                        active = false,
                        description = "Open queue, $queueSize tracks",
                        onClick = onOpenQueue
                    )
                    PlayerAction(
                        icon = Icons.Filled.Info,
                        label = if (showDetails) "Hide info" else "File info",
                        active = showDetails,
                        description = if (showDetails) "Hide file details" else "Show file details",
                        onClick = { showDetails = !showDetails }
                    )
                }
                SoothingWaves(Modifier.fillMaxWidth().padding(vertical = 2.dp))
            }
            if (showDetails) {
                item {
                    val rows = listOf(
                        "Title" to item.title,
                        "Artist" to item.artist,
                        "Album" to item.album.ifEmpty { "—" },
                        "Duration" to fmtDuration(item.durationMs),
                        "Format" to ext,
                        "Size" to fmtSize(item.sizeBytes),
                        "Added" to fmtDate(item.dateAddedSec),
                        "Type" to when (item.kind) {
                            AudioKind.SONG -> "Song"
                            AudioKind.RECORDING -> "Recording"
                            AudioKind.TONE -> "Tone"
                            AudioKind.OTHER -> "Other"
                        },
                        "File" to item.path.ifEmpty { "—" }
                    )
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        ),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp)
                    ) {
                        Column(Modifier.padding(horizontal = 18.dp, vertical = 10.dp)) {
                            rows.forEachIndexed { index, (k, v) ->
                                Row(
                                    Modifier.fillMaxWidth().padding(vertical = 7.dp),
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Text(
                                        k,
                                        Modifier.width(76.dp),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(v, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                                }
                                if (index < rows.lastIndex) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                }
            }
        }
    }
}
