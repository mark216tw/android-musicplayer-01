package com.miniplayer.app.playback

import androidx.media3.common.PlaybackException
import java.io.FileNotFoundException
import java.io.IOException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackModelsTest {
    @Test
    fun `classifies playback failures by code and cause`() {
        assertEquals(
            PlaybackErrorCategory.MISSING_FILE,
            PlaybackErrorClassifier.classify(PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND).category,
        )
        assertEquals(
            PlaybackErrorCategory.PERMISSION,
            PlaybackErrorClassifier.classify(PlaybackException.ERROR_CODE_IO_NO_PERMISSION).category,
        )
        assertEquals(
            PlaybackErrorCategory.PERMISSION,
            PlaybackErrorClassifier.classify(PlaybackException.ERROR_CODE_UNSPECIFIED, SecurityException()).category,
        )
        assertEquals(
            PlaybackErrorCategory.MISSING_FILE,
            PlaybackErrorClassifier.classify(PlaybackException.ERROR_CODE_UNSPECIFIED, FileNotFoundException()).category,
        )
        assertEquals(
            PlaybackErrorCategory.DECODER,
            PlaybackErrorClassifier.classify(PlaybackException.ERROR_CODE_DECODING_FAILED).category,
        )
        assertEquals(
            PlaybackErrorCategory.IO,
            PlaybackErrorClassifier.classify(PlaybackException.ERROR_CODE_UNSPECIFIED, IOException()).category,
        )
        assertEquals(
            PlaybackErrorCategory.UNKNOWN,
            PlaybackErrorClassifier.classify(PlaybackException.ERROR_CODE_UNSPECIFIED).category,
        )
    }

    @Test
    fun `allows at most three consecutive automatic skips`() {
        val policy = PlaybackErrorRecoveryPolicy(maxAutomaticSkips = 3)

        assertTrue(policy.shouldAutomaticallySkip(PlaybackErrorCategory.IO, 0, 1))
        assertTrue(policy.shouldAutomaticallySkip(PlaybackErrorCategory.MISSING_FILE, 1, 2))
        assertTrue(policy.shouldAutomaticallySkip(PlaybackErrorCategory.DECODER, 2, 3))
        assertFalse(policy.shouldAutomaticallySkip(PlaybackErrorCategory.IO, 3, 4))
    }

    @Test
    fun `does not skip permission errors or revisit failed items`() {
        val permissionPolicy = PlaybackErrorRecoveryPolicy()
        assertFalse(permissionPolicy.shouldAutomaticallySkip(PlaybackErrorCategory.PERMISSION, 0, 1))

        val loopPolicy = PlaybackErrorRecoveryPolicy()
        assertTrue(loopPolicy.shouldAutomaticallySkip(PlaybackErrorCategory.IO, 0, 1))
        assertFalse(loopPolicy.shouldAutomaticallySkip(PlaybackErrorCategory.IO, 1, 0))
    }

    @Test
    fun `reset starts a new recovery sequence`() {
        val policy = PlaybackErrorRecoveryPolicy(maxAutomaticSkips = 1)
        assertTrue(policy.shouldAutomaticallySkip(PlaybackErrorCategory.IO, 0, 1))
        assertFalse(policy.shouldAutomaticallySkip(PlaybackErrorCategory.IO, 1, 2))

        policy.reset()

        assertTrue(policy.shouldAutomaticallySkip(PlaybackErrorCategory.IO, 1, 2))
    }

    @Test
    fun `resolves previous action based on 3 second threshold`() {
        assertEquals(
            PreviousAction.SKIP_PREVIOUS,
            resolvePreviousAction(positionMs = 2_999L, hasPrevious = true, isRecoveringFromError = false),
        )
        assertEquals(
            PreviousAction.RESTART_CURRENT,
            resolvePreviousAction(positionMs = 3_000L, hasPrevious = true, isRecoveringFromError = false),
        )
        assertEquals(
            PreviousAction.RESTART_CURRENT,
            resolvePreviousAction(positionMs = 3_000L, hasPrevious = false, isRecoveringFromError = false),
        )
        assertEquals(
            PreviousAction.NONE,
            resolvePreviousAction(positionMs = 2_999L, hasPrevious = false, isRecoveringFromError = false),
        )
        assertEquals(
            PreviousAction.SKIP_PREVIOUS,
            resolvePreviousAction(positionMs = 15_000L, hasPrevious = true, isRecoveringFromError = true),
        )
        assertEquals(
            PreviousAction.NONE,
            resolvePreviousAction(positionMs = 15_000L, hasPrevious = false, isRecoveringFromError = true),
        )
    }
}
