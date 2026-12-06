package com.musicium.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class QueueLogicTest {
    private fun track(id: Long, title: String = "T$id") =
        AudioItem(id, "uri://$id", title, "A", durationMs = 200_000, kind = AudioKind.SONG)

    @Test fun addWhilePlayingOnlyAppendsToDynamic() {
        val q = listOf(track(1), track(2))
        val s = QueueLogic.State(standard = q, stdIndex = 0)
        val r = QueueLogic.addDynamic(s, track(3), current = q[0])
        assertEquals(listOf(3L), r.state.dynamic.map { it.id })
        assertEquals(q, r.state.standard)
        assertNull("must not hijack playback", r.play)
    }

    @Test fun addWhenIdleStartsPlayback() {
        val r = QueueLogic.addDynamic(QueueLogic.State(), track(7), current = null)
        assertEquals(7L, r.play?.id)
        assertEquals(emptyList<AudioItem>(), r.state.dynamic)
    }

    @Test fun playFromExistingKeepsListAndIndex() {
        val list = listOf(track(1), track(2), track(3))
        val r = QueueLogic.playFrom(QueueLogic.State(), list, list[1], current = null)
        assertEquals(list, r.state.standard)
        assertEquals(1, r.state.stdIndex)
        assertEquals(2L, r.play?.id)
    }

    @Test fun playFromUnknownAppends() {
        val list = listOf(track(1))
        val r = QueueLogic.playFrom(QueueLogic.State(), list, track(9), current = null)
        assertEquals(listOf(1L, 9L), r.state.standard.map { it.id })
        assertEquals(1, r.state.stdIndex)
    }

    @Test fun nextWrapsAroundStandard() {
        val q = listOf(track(1), track(2), track(3))
        assertEquals(
            1L,
            QueueLogic.next(QueueLogic.State(standard = q, stdIndex = 2), q[2]).play?.id
        )
        assertEquals(
            2L,
            QueueLogic.next(QueueLogic.State(standard = q, stdIndex = 0), q[0]).play?.id
        )
    }

    @Test fun nextPrefersDynamicHead() {
        val q = listOf(track(1), track(2))
        val s = QueueLogic.State(standard = q, stdIndex = 0, dynamic = listOf(track(9)))
        val r = QueueLogic.next(s, q[0])
        assertEquals(9L, r.play?.id)
        assertEquals(emptyList<AudioItem>(), r.state.dynamic)
    }

    @Test fun nextEmptyPlaysNothing() {
        assertNull(QueueLogic.next(QueueLogic.State(), null).play)
    }

    @Test fun prevWalksHistory() {
        val q = listOf(track(1), track(2))
        val s = QueueLogic.State(standard = q, stdIndex = 1, history = listOf(track(1)))
        val r = QueueLogic.prev(s, q[1])
        assertEquals(1L, r.play?.id)
        assertEquals(emptyList<AudioItem>(), r.state.history)
    }

    @Test fun removeDynamicRemovesOnlyThatItem() {
        val s = QueueLogic.State(dynamic = listOf(track(1), track(2), track(3)))
        val r = QueueLogic.removeDynamic(s, track(2))
        assertEquals(listOf(1L, 3L), r.dynamic.map { it.id })
    }

    @Test fun removeDynamicMissingIsNoop() {
        val s = QueueLogic.State(dynamic = listOf(track(1)))
        assertEquals(s, QueueLogic.removeDynamic(s, track(99)))
    }

    @Test fun clearUpNextKeepsCurrentAndHistory() {
        val q = listOf(track(1), track(2), track(3))
        val s = QueueLogic.State(
            standard = q, stdIndex = 0,
            dynamic = listOf(track(9)), history = listOf(track(8))
        )
        val r = QueueLogic.clearUpNext(s)
        assertEquals(emptyList<AudioItem>(), r.dynamic)
        assertEquals(emptyList<AudioItem>(), r.standard)
        assertEquals(-1, r.stdIndex)
        assertEquals(listOf(8L), r.history.map { it.id })
        assertNull(QueueLogic.next(r, q[0]).play)
    }

    @Test fun viewPutsCurrentFirstThenDynamicThenStandard() {
        val q = listOf(track(1), track(2), track(3))
        val s = QueueLogic.State(standard = q, stdIndex = 0, dynamic = listOf(track(9)))
        val rows = QueueLogic.view(s, q[0])
        assertEquals(
            listOf(1L to QueueLogic.RowKind.CURRENT, 9L to QueueLogic.RowKind.DYNAMIC),
            rows.take(2).map { it.item.id to it.kind }
        )
        assertEquals(listOf(2L, 3L), rows.drop(2).map { it.item.id })
    }
}
