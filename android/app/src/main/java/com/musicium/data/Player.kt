package com.musicium.data

import com.musicium.domain.AudioItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/** Repeat cycle for the player: off -> all -> one -> off. */
enum class RepeatMode { NONE, ALL, ONE }

/** Same interface the real Media3 player implements in the device slice. */
interface PlayerController {
    val current: StateFlow<AudioItem?>
    val isPlaying: StateFlow<Boolean>
    val progressMs: StateFlow<Long>
    val repeatMode: StateFlow<RepeatMode>
    fun play(item: AudioItem)
    /** Play [item] as part of [queue], so next/previous (incl. the system
     * media notification) can move through the same list the user sees. */
    fun play(item: AudioItem, queue: List<AudioItem>) = play(item)
    fun toggle()
    fun seekTo(ms: Long)
    fun next(queue: List<AudioItem>)
    fun prev(queue: List<AudioItem>)
    fun cycleRepeat()
}

/** Slice 1: no audio output, just state so UI + ViewModel are testable. */
class MockPlayer(private val scope: CoroutineScope) : PlayerController {
    override val current = MutableStateFlow<AudioItem?>(null)
    override val isPlaying = MutableStateFlow(false)
    override val progressMs = MutableStateFlow(0L)
    override val repeatMode = MutableStateFlow(RepeatMode.NONE)
    private var ticker: Job? = null

    override fun play(item: AudioItem) {
        current.value = item
        progressMs.value = 0L
        isPlaying.value = true
        restartTicker()
    }

    override fun play(item: AudioItem, queue: List<AudioItem>) = play(item)

    override fun toggle() {
        if (current.value == null) return
        isPlaying.value = !isPlaying.value
        if (isPlaying.value) restartTicker() else ticker?.cancel()
    }

    override fun seekTo(ms: Long) {
        val dur = current.value?.durationMs?.coerceAtLeast(1L) ?: 1L
        progressMs.value = ms.coerceIn(0L, dur)
    }

    override fun next(queue: List<AudioItem>) {
        val c = current.value ?: return queue.firstOrNull()?.let { play(it) } ?: Unit
        val i = queue.indexOfFirst { it.id == c.id }
        if (i >= 0) play(queue[(i + 1) % queue.size])
    }

    override fun prev(queue: List<AudioItem>) {
        val c = current.value ?: return
        val i = queue.indexOfFirst { it.id == c.id }
        if (i >= 0) play(queue[(i - 1 + queue.size) % queue.size])
    }

    override fun cycleRepeat() {
        repeatMode.value = when (repeatMode.value) {
            RepeatMode.NONE -> RepeatMode.ALL
            RepeatMode.ALL -> RepeatMode.ONE
            RepeatMode.ONE -> RepeatMode.NONE
        }
    }

    private fun restartTicker() {
        ticker?.cancel()
        ticker = scope.launch {
            while (true) {
                // 100 ms ticks so progress moves continuously, not in steps.
                delay(100L)
                val item = current.value ?: break
                val next = progressMs.value + 100L
                progressMs.value = if (next >= item.durationMs && item.durationMs > 0) 0L else next
            }
        }
    }
}
