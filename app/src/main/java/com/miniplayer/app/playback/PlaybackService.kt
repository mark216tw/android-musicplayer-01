package com.miniplayer.app.playback

import android.app.PendingIntent
import android.os.Bundle
import android.os.SystemClock
import android.content.Intent
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionError
import androidx.media3.session.SessionResult
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.miniplayer.app.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

class PlaybackService : MediaSessionService() {
    private var mediaSession: MediaSession? = null
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val recoveryPolicy = PlaybackErrorRecoveryPolicy()
    private lateinit var preferences: PlaybackPreferences
    private lateinit var queueDao: PlaybackQueueDao
    private var successfulPlaybackJob: Job? = null
    private var queueSaveJob: Job? = null
    private var speedRestoreGeneration = 0
    private var modesRestored = false
    private var shuffleChangedBeforeRestore = false
    private var repeatChangedBeforeRestore = false
    private var restoringModes = false
    private var automaticSkipPending = false
    private var terminalErrorPendingRetry = false
    private var queueRestored = false
    private var queueChangedBeforeRestore = false
    private var restoringQueue = false
    private var sleepTimerJob: Job? = null
    private var sleepTimerEntryId: String? = null
    private var sleepTimerDeadlineMs: Long? = null

    private val playerListener = object : Player.Listener {
        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            if (restoringModes) return
            if (!modesRestored) shuffleChangedBeforeRestore = true
            else serviceScope.launch { runCatching { preferences.saveShuffleEnabled(shuffleModeEnabled) } }
        }

        override fun onRepeatModeChanged(repeatMode: Int) {
            if (restoringModes) return
            if (!modesRestored) repeatChangedBeforeRestore = true
            else serviceScope.launch { runCatching { preferences.saveRepeatMode(repeatMode) } }
        }

        override fun onPlayerError(error: PlaybackException) {
            successfulPlaybackJob?.cancel()
            val player = mediaSession?.player ?: return
            val category = PlaybackErrorClassifier.classify(error).category
            val nextIndex = player.nextMediaItemIndex
            if (recoveryPolicy.shouldAutomaticallySkip(category, player.currentMediaItemIndex, nextIndex)) {
                val shouldResume = player.playWhenReady
                automaticSkipPending = true
                player.seekToDefaultPosition(nextIndex)
                player.prepare()
                if (shouldResume) player.play()
            } else {
                terminalErrorPendingRetry = true
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            if (playbackState == Player.STATE_ENDED && sleepTimerEntryId != null) {
                mediaSession?.player?.pause()
                clearSleepTimer()
            }
            if (playbackState == Player.STATE_BUFFERING && terminalErrorPendingRetry) {
                terminalErrorPendingRetry = false
                recoveryPolicy.reset()
            }
            if (queueRestored && (playbackState == Player.STATE_ENDED || playbackState == Player.STATE_IDLE)) {
                scheduleQueueSave()
            }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            if (sleepTimerEntryId != null) {
                val shouldPause = reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO ||
                    reason == Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT
                val movedAway = mediaItem?.mediaId != sleepTimerEntryId
                if (shouldPause || movedAway) {
                    if (shouldPause) mediaSession?.player?.pause()
                    clearSleepTimer()
                }
            }
            if (automaticSkipPending) automaticSkipPending = false else recoveryPolicy.reset()
            mediaItem?.let(::applySavedSpeed)
            if (queueRestored) scheduleQueueSave()
        }

        override fun onTimelineChanged(timeline: Timeline, reason: Int) {
            if (reason == Player.TIMELINE_CHANGE_REASON_PLAYLIST_CHANGED) {
                terminalErrorPendingRetry = false
                recoveryPolicy.reset()
                if (!restoringQueue && !queueRestored) queueChangedBeforeRestore = true
                if (queueRestored) scheduleQueueSave()
            }
        }

        override fun onPositionDiscontinuity(
            oldPosition: Player.PositionInfo,
            newPosition: Player.PositionInfo,
            reason: Int,
        ) {
            if (queueRestored) scheduleQueueSave()
        }

        override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
            if (queueRestored) scheduleQueueSave()
        }

        override fun onPlaybackParametersChanged(playbackParameters: PlaybackParameters) {
            speedRestoreGeneration++
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            successfulPlaybackJob?.cancel()
            if (!isPlaying) return
            val player = mediaSession?.player ?: return
            val mediaItemIndex = player.currentMediaItemIndex
            successfulPlaybackJob = serviceScope.launch {
                delay(SUCCESSFUL_PLAYBACK_RESET_MS)
                if (player.isPlaying && player.currentMediaItemIndex == mediaItemIndex) recoveryPolicy.reset()
            }
        }
    }

    @UnstableApi
    override fun onCreate() {
        super.onCreate()
        preferences = PlaybackPreferences(this)
        queueDao = PlaybackQueueDatabase.get(this).queueDao()
        val player = ExoPlayer.Builder(this)
            .setMaxSeekToPreviousPositionMs(PREVIOUS_RESTART_THRESHOLD_MS)
            .build()
            .apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                        .setUsage(C.USAGE_MEDIA)
                        .build(),
                    true,
                )
                setHandleAudioBecomingNoisy(true)
                addListener(playerListener)
            }
        val sessionActivity = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        mediaSession = MediaSession.Builder(this, player)
            .setCallback(object : MediaSession.Callback {
                @UnstableApi
                override fun onConnect(
                    session: MediaSession,
                    controller: MediaSession.ControllerInfo,
                ): MediaSession.ConnectionResult {
                    val commands = MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS
                        .buildUpon()
                        .add(SessionCommand(SLEEP_TIMER_COMMAND, Bundle()))
                        .build()
                    return MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                        .setAvailableSessionCommands(commands)
                        .build()
                }

                @UnstableApi
                override fun onCustomCommand(
                    session: MediaSession,
                    controller: MediaSession.ControllerInfo,
                    customCommand: SessionCommand,
                    args: Bundle,
                ): ListenableFuture<SessionResult> {
                    if (customCommand.customAction != SLEEP_TIMER_COMMAND) {
                        return Futures.immediateFuture(SessionResult(SessionError.ERROR_NOT_SUPPORTED))
                    }
                    val requestedMode = args.getString(SLEEP_TIMER_MODE)?.let {
                        runCatching { SleepTimerMode.valueOf(it) }.getOrNull()
                    }
                    when (requestedMode) {
                        SleepTimerMode.MINUTES -> startSleepTimer(
                            args.getLong(SLEEP_TIMER_DURATION_MS),
                            null,
                        )
                        SleepTimerMode.END_OF_SONG -> startSleepTimer(
                            0L,
                            args.getString(SLEEP_TIMER_ENTRY_ID),
                        )
                        SleepTimerMode.OFF -> clearSleepTimer()
                        null -> Unit
                    }
                    return Futures.immediateFuture(
                        SessionResult(SessionResult.RESULT_SUCCESS, sleepTimerState()),
                    )
                }
            })
            .setSessionActivity(sessionActivity)
            .build()
        serviceScope.launch {
            val modes = runCatching { preferences.playbackModes() }.getOrNull()
            if (modes != null) {
                restoringModes = true
                if (!shuffleChangedBeforeRestore) player.shuffleModeEnabled = modes.shuffleEnabled
                if (!repeatChangedBeforeRestore) player.repeatMode = modes.repeatMode
                restoringModes = false
            }
            modesRestored = true
            if (shuffleChangedBeforeRestore) runCatching { preferences.saveShuffleEnabled(player.shuffleModeEnabled) }
            if (repeatChangedBeforeRestore) runCatching { preferences.saveRepeatMode(player.repeatMode) }
        }
        serviceScope.launch { restoreQueue(player) }
        serviceScope.launch {
            while (true) {
                delay(QUEUE_CHECKPOINT_MS)
                if (queueRestored && player.isPlaying) saveQueue(player)
            }
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onDestroy() {
        successfulPlaybackJob?.cancel()
        mediaSession?.run {
            runBlocking {
                queueSaveJob?.cancelAndJoin()
                saveQueue(player)
            }
            player.removeListener(playerListener)
            player.release()
            release()
        }
        mediaSession = null
        serviceScope.cancel()
        super.onDestroy()
    }

    private suspend fun restoreQueue(player: ExoPlayer) {
        val restored = runCatching { queueDao.getStoredQueue() }.getOrNull()
        val snapshot = restored?.snapshot
        val items = restored?.items.orEmpty()
        if (!queueChangedBeforeRestore && player.mediaItemCount == 0 && snapshot != null && items.isNotEmpty()) {
            restoringQueue = true
            val mediaItems = items.map(QueueItemEntity::toMediaItem)
            val index = mediaItems.indexOfFirst { it.mediaId == snapshot.currentEntryId }.coerceAtLeast(0)
            player.setMediaItems(mediaItems, index, snapshot.positionMs.coerceAtLeast(0L))
            player.prepare()
            player.pause()
            restoringQueue = false
        }
        queueRestored = true
        scheduleQueueSave()
    }

    private fun scheduleQueueSave() {
        queueSaveJob?.cancel()
        queueSaveJob = serviceScope.launch {
            delay(QUEUE_SAVE_DEBOUNCE_MS)
            val player = mediaSession?.player ?: return@launch
            saveQueue(player)
        }
    }

    private suspend fun saveQueue(player: Player) {
        val items = (0 until player.mediaItemCount).mapNotNull { index ->
            player.getMediaItemAt(index).toQueueEntity(index)
        }
        val currentEntryId = player.currentMediaItem?.mediaId?.takeIf { current ->
            items.any { it.entryId == current }
        }
        runCatching {
            queueDao.replaceSnapshot(
                QueueSnapshotEntity(
                    currentEntryId = currentEntryId,
                    positionMs = if (currentEntryId == null) 0L else player.currentPosition.coerceAtLeast(0L),
                ),
                items,
            )
        }
    }

    private fun applySavedSpeed(mediaItem: MediaItem) {
        val uri = mediaItem.queueUri() ?: return
        val entryId = mediaItem.mediaId
        val generation = ++speedRestoreGeneration
        serviceScope.launch {
            val savedSpeed = runCatching { preferences.songSpeed(uri) }.getOrNull()
            val defaultSpeed = runCatching { preferences.defaultSpeed() }.getOrDefault(1f)
            mediaSession?.player
                ?.takeIf { speedRestoreGeneration == generation && it.currentMediaItem?.mediaId == entryId }
                ?.setPlaybackSpeed(savedSpeed ?: defaultSpeed)
        }
    }

    private fun startSleepTimer(durationMs: Long, entryId: String?) {
        sleepTimerJob?.cancel()
        sleepTimerEntryId = entryId
        sleepTimerDeadlineMs = durationMs.takeIf { it > 0L }?.let { SystemClock.elapsedRealtime() + it }
        if (durationMs > 0L) {
            sleepTimerJob = serviceScope.launch {
                delay(durationMs)
                mediaSession?.player?.pause()
                clearSleepTimer()
            }
        }
        broadcastSleepTimerState()
    }

    private fun clearSleepTimer() {
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        sleepTimerEntryId = null
        sleepTimerDeadlineMs = null
        broadcastSleepTimerState()
    }

    private fun sleepTimerState() = Bundle().apply {
        val mode = when {
            sleepTimerEntryId != null -> SleepTimerMode.END_OF_SONG
            sleepTimerDeadlineMs != null -> SleepTimerMode.MINUTES
            else -> SleepTimerMode.OFF
        }
        putString(SLEEP_TIMER_MODE, mode.name)
        sleepTimerDeadlineMs?.let { putLong(SLEEP_TIMER_DEADLINE_MS, it) }
    }

    private fun broadcastSleepTimerState() {
        mediaSession?.broadcastCustomCommand(
            SessionCommand(SLEEP_TIMER_COMMAND, Bundle()),
            sleepTimerState(),
        )
    }

    private companion object {
        const val SUCCESSFUL_PLAYBACK_RESET_MS = 3_000L
        const val QUEUE_SAVE_DEBOUNCE_MS = 250L
        const val QUEUE_CHECKPOINT_MS = 5_000L
    }
}
