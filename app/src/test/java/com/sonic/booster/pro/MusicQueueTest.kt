package com.sonic.booster.pro

import android.net.Uri
import com.sonic.booster.pro.player.MusicQueue
import com.sonic.booster.pro.player.MusicTrack
import com.sonic.booster.pro.player.formatTimeMs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MusicQueueTest {

    private fun track(id: Long) = MusicTrack(
        id = id,
        uri = Uri.parse("content://media/external/audio/media/$id"),
        title = "Track $id",
        artist = "Artist $id",
        album = "Album $id",
        durationMs = 185_000L
    )

    @Test
    fun addDeduplicatesAndSetsInitialCurrentIndex() {
        var queue = MusicQueue()
        assertTrue(queue.isEmpty)
        queue = queue.withAdded(track(1)).withAdded(track(1)).withAdded(track(2))
        assertEquals(2, queue.tracks.size)
        assertEquals(0, queue.currentIndex)
        assertTrue(queue.hasNext)
        assertFalse(queue.hasPrevious)
    }

    @Test
    fun removeAndMoveKeepCurrentTrackAligned() {
        var queue = MusicQueue(tracks = listOf(track(1), track(2), track(3)), currentIndex = 1)
        queue = queue.moved(1, 0)
        assertEquals(2L, queue.currentTrack?.id)
        queue = queue.withRemovedAt(0)
        assertEquals(2, queue.tracks.size)
        assertEquals(0, queue.currentIndex)
    }

    @Test
    fun formatTimeFormatsMinutesAndSeconds() {
        assertEquals("0:00", formatTimeMs(-500))
        assertEquals("3:05", formatTimeMs(185_000))
    }
}
