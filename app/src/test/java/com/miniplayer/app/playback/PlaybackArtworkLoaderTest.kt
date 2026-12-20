package com.miniplayer.app.playback

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackArtworkLoaderTest {
    @Test
    fun `calculateInSampleSize returns 1 for small or invalid images`() {
        assertEquals(1, calculateInSampleSize(0, 0, 768))
        assertEquals(1, calculateInSampleSize(500, 500, 768))
        assertEquals(1, calculateInSampleSize(768, 768, 768))
        assertEquals(1, calculateInSampleSize(1500, 1500, 768))
    }

    @Test
    fun `calculateInSampleSize downsamples large images by power of two`() {
        assertEquals(2, calculateInSampleSize(1536, 1536, 768))
        assertEquals(4, calculateInSampleSize(3200, 3200, 768))
        assertEquals(2, calculateInSampleSize(2000, 1000, 768))
    }

    @Test
    fun `shouldUseMetadataArtworkFallback only allows metadata updates outside item transitions`() {
        assertFalse(shouldUseMetadataArtworkFallback(metadataChanged = false, mediaItemTransitioned = false))
        assertFalse(shouldUseMetadataArtworkFallback(metadataChanged = false, mediaItemTransitioned = true))
        assertFalse(shouldUseMetadataArtworkFallback(metadataChanged = true, mediaItemTransitioned = true))
        assertTrue(shouldUseMetadataArtworkFallback(metadataChanged = true, mediaItemTransitioned = false))
    }
}
