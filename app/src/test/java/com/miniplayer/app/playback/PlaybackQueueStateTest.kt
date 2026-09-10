package com.miniplayer.app.playback

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackQueueStateTest {
    @Test
    fun `splits effective playback order around current item`() {
        val items = listOf(
            queueItem("a", "content://song/1", 0),
            queueItem("b", "content://song/2", 1),
            queueItem("c", "content://song/3", 2),
        )

        val state = buildPlaybackQueueState(
            baseItems = items,
            playbackOrderIndices = listOf(2, 0, 1),
            currentTimelineIndex = 0,
            shuffleEnabled = true,
            repeatOneEnabled = false,
            canEdit = true,
        )

        assertEquals(listOf("c"), state.history.map { it.entryId })
        assertEquals("a", state.current?.entryId)
        assertEquals(listOf("b"), state.upcoming.map { it.entryId })
        assertTrue(state.shuffleEnabled)
    }

    @Test
    fun `duplicate song uris remain separate queue entries`() {
        val first = queueItem("first", "content://song/1", 0)
        val second = queueItem("second", "content://song/1", 1)

        val state = buildPlaybackQueueState(
            baseItems = listOf(first, second),
            playbackOrderIndices = listOf(0, 1),
            currentTimelineIndex = 0,
            shuffleEnabled = false,
            repeatOneEnabled = false,
            canEdit = true,
        )

        assertEquals(first.uri, second.uri)
        assertNotEquals(first.entryId, second.entryId)
        assertEquals(2, state.allItems.size)
    }

    @Test
    fun `empty queue has no current item`() {
        val state = buildPlaybackQueueState(
            baseItems = emptyList(),
            playbackOrderIndices = emptyList(),
            currentTimelineIndex = -1,
            shuffleEnabled = false,
            repeatOneEnabled = false,
            canEdit = false,
        )

        assertTrue(state.isEmpty)
        assertNull(state.current)
    }

    private fun queueItem(entryId: String, uri: String, index: Int) = QueueItem(
        entryId = entryId,
        uri = uri,
        title = entryId,
        artist = "Artist",
        album = null,
        durationMs = 1_000L,
        timelineIndex = index,
    )
}
