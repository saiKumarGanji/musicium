package com.musicium.data

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import androidx.core.content.ContextCompat
import com.google.common.util.concurrent.ListenableFuture
import com.musicium.domain.AudioItem
import com.musicium.playback.MusicService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Real player: a MediaController client of [MusicService].
 *
 * The service owns the ExoPlayer and the MediaSession, so playback survives
 * screen-off and the system shows a media notification (notification bar +
 * lock screen) with the track title/artist and play/pause/next/previous.
 * This class only sends commands and mirrors session state into flows.
 */
class RealPlayer(
    ctx: Context,
    private val scope: CoroutineScope,
    private val log: (String) -> Unit = {}
) : PlayerController {
    override val current = MutableStateFlow<AudioItem?>(null)
    override val isPlaying = MutableStateFlow(false)
    override val progressMs = MutableStateFlow(0L)
    override val repeatMode = MutableStateFlow(RepeatMode.NONE)

    private val appCtx = ctx.applicationContext
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null
    private var ticker: Job? = null

    /** Items by MediaItem mediaId, so session transitions map back to tracks. */
    private var known = mapOf<String, AudioItem>()
    private var pending: (() -> Unit)? = null

    init {
        connect()
    }

    private fun connect() {
        val token = SessionToken(appCtx, ComponentName(appCtx, MusicService::class.java))
        val future = MediaController.Builder(appCtx, token).buildAsync()
        controllerFuture = future
        future.addListener({
            try {
                val c = future.get()
                controller = c
                c.addListener(sessionListener)
                syncFromSession()
                pending?.invoke()
                pending = null
                log("controller connected to MusicService")
            } catch (t: Throwable) {
                log("controller connect FAILED: ${t.message}")
            }
        }, ContextCompat.getMainExecutor(appCtx))
    }

    private val sessionListener = object : Player.Listener {
        override fun onIsPlayingChanged(playing: Boolean) {
            isPlaying.value = playing
            if (playing) restartTicker() else ticker?.cancel()
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            syncCurrent()
        }

        override fun onPlaybackStateChanged(state: Int) {
            if (state == Player.STATE_ENDED) isPlaying.value = false
            syncCurrent()
        }

        override fun onRepeatModeChanged(repeatMode: Int) {
            this@RealPlayer.repeatMode.value = repeatMode.toRepeatMode()
        }

        override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
            isPlaying.value = false
            log("playback error: ${error.message}")
        }
    }

    private fun syncFromSession() {
        syncCurrent()
        isPlaying.value = controller?.isPlaying == true
        controller?.let { repeatMode.value = it.repeatMode.toRepeatMode() }
        if (isPlaying.value) restartTicker()
    }

    private fun Int.toRepeatMode(): RepeatMode = when (this) {
        Player.REPEAT_MODE_ONE -> RepeatMode.ONE
        Player.REPEAT_MODE_ALL -> RepeatMode.ALL
        else -> RepeatMode.NONE
    }

    private fun RepeatMode.toPlayerMode(): Int = when (this) {
        RepeatMode.ONE -> Player.REPEAT_MODE_ONE
        RepeatMode.ALL -> Player.REPEAT_MODE_ALL
        RepeatMode.NONE -> Player.REPEAT_MODE_OFF
    }

    private fun syncCurrent() {
        val c = controller ?: return
        val item = c.currentMediaItem?.let { known[it.mediaId] }
            ?: c.currentMediaItem?.mediaId?.let { known[it] }
        if (item != null && item.id != current.value?.id) {
            current.value = item
            log("session now playing id=${item.id}")
        }
        progressMs.value = runCatching { c.currentPosition }.getOrDefault(0L)
    }

    private fun withController(block: (MediaController) -> Unit) {
        val c = controller
        if (c != null) {
            scope.launch(Dispatchers.Main) { runCatching { block(c) } }
        } else {
            // First tap can land before the session connects; run it on connect.
            pending = { withController(block) }
        }
    }

    private fun AudioItem.toMediaItem(): MediaItem = MediaItem.Builder()
        .setMediaId(id.toString())
        .setUri(Uri.parse(uri))
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(title)
                .setArtist(artist)
                .setAlbumTitle(album)
                .setIsPlayable(true)
                .setMediaType(MediaMetadata.MEDIA_TYPE_MUSIC)
                .build()
        )
        .build()

    override fun play(item: AudioItem) = play(item, listOf(item))

    override fun play(item: AudioItem, queue: List<AudioItem>) {
        val list = queue.ifEmpty { listOf(item) }
        known = list.associateBy { it.id.toString() }
        val start = list.indexOfFirst { it.id == item.id }.coerceAtLeast(0)
        withController { c ->
            c.setMediaItems(list.map { it.toMediaItem() }, start, 0L)
            c.prepare()
            c.play()
        }
        current.value = item
        progressMs.value = 0L
        isPlaying.value = true
        log("play id=${item.id} queue=${list.size} at=$start")
        restartTicker()
    }

    override fun toggle() {
        withController { c -> if (c.isPlaying) c.pause() else c.play() }
    }

    override fun seekTo(ms: Long) {
        withController { c -> c.seekTo(ms.coerceAtLeast(0L)) }
        progressMs.value = ms.coerceAtLeast(0L)
    }

    override fun next(queue: List<AudioItem>) {
        val c = controller
        if (c != null && c.mediaItemCount > 1) {
            withController { it.seekToNextMediaItem() }
        } else {
            val cur = current.value ?: return queue.firstOrNull()?.let { play(it) } ?: Unit
            val i = queue.indexOfFirst { it.id == cur.id }
            if (i >= 0 && queue.isNotEmpty()) play(queue[(i + 1) % queue.size], queue)
        }
    }

    override fun prev(queue: List<AudioItem>) {
        val c = controller
        if (c != null && c.mediaItemCount > 1) {
            withController { it.seekToPreviousMediaItem() }
        } else {
            val cur = current.value ?: return
            val i = queue.indexOfFirst { it.id == cur.id }
            if (i >= 0 && queue.isNotEmpty()) play(queue[(i - 1 + queue.size) % queue.size], queue)
        }
    }

    override fun cycleRepeat() {
        val next = when (repeatMode.value) {
            RepeatMode.NONE -> RepeatMode.ALL
            RepeatMode.ALL -> RepeatMode.ONE
            RepeatMode.ONE -> RepeatMode.NONE
        }
        repeatMode.value = next
        withController { it.repeatMode = next.toPlayerMode() }
        log("repeat=${next.name}")
    }

    fun release() {
        ticker?.cancel()
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controller = null
        log("player released")
    }

    private fun restartTicker() {
        ticker?.cancel()
        ticker = scope.launch {
            while (true) {
                // 100 ms ticks: the seek bar and mini-player progress move
                // continuously instead of jumping in half-second steps.
                delay(100L)
                val c = controller ?: continue
                val pos = withContext(Dispatchers.Main) {
                    runCatching { c.currentPosition }.getOrDefault(-1L)
                }
                if (pos >= 0L) progressMs.value = pos
            }
        }
    }
}
