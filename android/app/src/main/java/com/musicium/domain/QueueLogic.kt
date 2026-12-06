package com.musicium.domain

/**
 * Two-queue playback. Pure rules, JVM-tested.
 *
 * - Standard queue: the general sequence (library / visible list). Auto-loaded
 *   on app start; a row tap replaces it.
 * - Dynamic queue: everything added via Add to queue, in arrival order.
 * - Next always takes the dynamic head first; standard resumes when dynamic
 *   is empty. Prev walks back through history.
 * - The UI shows ONE merged list: current song on top, then dynamic,
 *   then the standard remainder.
 */
object QueueLogic {
    enum class RowKind { CURRENT, DYNAMIC, STANDARD }

    data class ViewRow(val item: AudioItem, val kind: RowKind)

    data class State(
        val standard: List<AudioItem> = emptyList(),
        val stdIndex: Int = -1,
        val dynamic: List<AudioItem> = emptyList(),
        val history: List<AudioItem> = emptyList()
    )

    data class Step(val state: State, val play: AudioItem?)

    /** App open / library load: standard = general sequence. Never clobbers. */
    fun automount(s: State, list: List<AudioItem>): State =
        if (s.standard.isEmpty() && list.isNotEmpty()) s.copy(standard = list) else s

    /** Row tap: visible list becomes the standard queue, tapped song plays. */
    fun playFrom(s: State, list: List<AudioItem>, item: AudioItem, current: AudioItem?): Step {
        val i = list.indexOfFirst { it.id == item.id }
        val std = if (i >= 0) list else list + item
        val idx = if (i >= 0) i else std.size - 1
        return Step(
            s.copy(standard = std, stdIndex = idx, history = pushHistory(s, current)),
            item
        )
    }

    /** Play a dynamic entry now: remove it from dynamic, remember current. */
    fun playDynamicItem(s: State, item: AudioItem, current: AudioItem?): Step {
        val at = s.dynamic.indexOfFirst { it.id == item.id }
        val dyn = if (at >= 0) s.dynamic.toMutableList().also { it.removeAt(at) } else s.dynamic
        return Step(s.copy(dynamic = dyn, history = pushHistory(s, current)), item)
    }

    /**
     * Add to queue: appends to dynamic ONLY. Never interrupts — the only
     * time anything plays here is when nothing is playing at all.
     */
    fun addDynamic(s: State, item: AudioItem, current: AudioItem?): Step {
        if (current == null) return Step(s, item) // idle: start it, queues untouched
        return Step(s.copy(dynamic = s.dynamic + item), null)
    }

    /** Next: dynamic head first, then standard sequence with wraparound. */
    fun next(s: State, current: AudioItem?): Step {
        val hist = pushHistory(s, current)
        val head = s.dynamic.firstOrNull()
        if (head != null) return Step(s.copy(dynamic = s.dynamic.drop(1), history = hist), head)
        if (s.standard.isEmpty()) return Step(s.copy(history = hist), null)
        val ni = if (s.stdIndex < 0) 0 else (s.stdIndex + 1) % s.standard.size
        return Step(s.copy(stdIndex = ni, history = hist), s.standard[ni])
    }

    /** Prev: back through history; otherwise hold the standard position. */
    fun prev(s: State, current: AudioItem?): Step {
        if (s.history.isNotEmpty()) {
            return Step(s.copy(history = s.history.dropLast(1)), s.history.last())
        }
        return Step(s, s.standard.getOrNull(s.stdIndex) ?: current)
    }

    fun removeDynamic(s: State, item: AudioItem): State {
        val at = s.dynamic.indexOfFirst { it.id == item.id }
        if (at < 0) return s
        return s.copy(dynamic = s.dynamic.toMutableList().also { it.removeAt(at) })
    }

    /** Clear everything after the current track, keeping playback untouched. */
    fun clearUpNext(s: State): State =
        s.copy(dynamic = emptyList(), standard = emptyList(), stdIndex = -1)

    /** Refresh stored tracks after a library rescan, keeping order/positions. */
    fun remap(s: State, fresh: List<AudioItem>): State {
        val byId = fresh.associateBy { it.id }
        fun keep(list: List<AudioItem>) = list.mapNotNull { byId[it.id] }
        val std = keep(s.standard)
        val oldId = s.standard.getOrNull(s.stdIndex)?.id
        val idx = if (std.isEmpty()) -1 else std.indexOfFirst { it.id == oldId }.let { if (it < 0) 0 else it }
        return s.copy(standard = std, stdIndex = idx, dynamic = keep(s.dynamic), history = keep(s.history))
    }

    /** Merged display order: current on top, dynamic, standard remainder. */
    fun view(s: State, current: AudioItem?): List<ViewRow> {
        val out = mutableListOf<ViewRow>()
        if (current != null) out += ViewRow(current, RowKind.CURRENT)
        out += s.dynamic.filter { it.id != current?.id }.map { ViewRow(it, RowKind.DYNAMIC) }
        val std = s.standard
        val start = if (current != null && std.getOrNull(s.stdIndex)?.id == current.id) s.stdIndex + 1
        else s.stdIndex.coerceIn(0, std.size)
        for (i in start..std.lastIndex) {
            if (current != null && std[i].id == current.id) continue
            out += ViewRow(std[i], RowKind.STANDARD)
        }
        return out
    }

    private fun pushHistory(s: State, current: AudioItem?): List<AudioItem> =
        if (current == null) s.history else (s.history + current).takeLast(100)
}
