package com.miniplayer.app.library

import android.app.Application
import android.content.ComponentName
import android.os.Bundle
import androidx.compose.ui.graphics.ImageBitmap
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.PlaybackException
import androidx.media3.session.MediaController
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.miniplayer.app.playback.PlaybackArtworkLoader
import com.miniplayer.app.playback.shouldUseMetadataArtworkFallback
import com.miniplayer.app.playback.PlaybackService
import com.miniplayer.app.playback.PlaybackPreferences
import com.miniplayer.app.playback.PlaybackErrorClassifier
import com.miniplayer.app.playback.PlaybackFailure
import com.miniplayer.app.playback.PlaybackPhase
import com.miniplayer.app.playback.PlaybackQueueState
import com.miniplayer.app.playback.PreviousAction
import com.miniplayer.app.playback.resolvePreviousAction
import com.miniplayer.app.playback.SLEEP_TIMER_COMMAND
import com.miniplayer.app.playback.SLEEP_TIMER_DEADLINE_MS
import com.miniplayer.app.playback.SLEEP_TIMER_DURATION_MS
import com.miniplayer.app.playback.SLEEP_TIMER_ENTRY_ID
import com.miniplayer.app.playback.SLEEP_TIMER_MODE
import com.miniplayer.app.playback.SleepTimerMode
import com.miniplayer.app.playback.QueueItem
import com.miniplayer.app.playback.buildPlaybackQueueState
import com.miniplayer.app.playback.createQueueMediaItem
import com.miniplayer.app.playback.queueDurationMs
import com.miniplayer.app.playback.queueUri
import com.miniplayer.app.playlist.PlaylistDatabase
import com.miniplayer.app.playlist.PlaylistSongEntity
import com.miniplayer.app.playlist.PlaylistSummary
import kotlinx.coroutines.delay
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class MusicLibraryState(
    val songs: List<Song> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
)

data class PlaylistDetailState(
    val playlistId: Long? = null,
    val songs: List<Song> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
)

data class PlaybackState(
    val currentSongUri: String? = null,
    val title: String = "尚未播放",
    val artist: String = "選擇一首歌曲開始",
    val artwork: ImageBitmap? = null,
    val isPlaying: Boolean = false,
    val playWhenReady: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val speed: Float = 1f,
    val defaultSpeed: Float = 1f,
    val usesDefaultSpeed: Boolean = true,
    val remembersSongSpeed: Boolean = false,
    val shuffleEnabled: Boolean = false,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val hasNext: Boolean = false,
    val hasPrevious: Boolean = false,
    val phase: PlaybackPhase = PlaybackPhase.CONNECTING,
    val failure: PlaybackFailure? = null,
    val connectionError: String? = null,
    val sleepTimerMode: SleepTimerMode = SleepTimerMode.OFF,
    val sleepTimerRemainingMs: Long? = null,
)

class MusicViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = MusicRepository(application)
    private val playbackPreferences = PlaybackPreferences(application)
    private val artworkLoader = PlaybackArtworkLoader(application)
    private val playlistDao = PlaylistDatabase.get(application).playlistDao()
    private val _playlists = MutableStateFlow<List<PlaylistSummary>>(emptyList())
    val playlists: StateFlow<List<PlaylistSummary>> = _playlists.asStateFlow()
    private val _playlistDetail = MutableStateFlow(PlaylistDetailState())
    val playlistDetail: StateFlow<PlaylistDetailState> = _playlistDetail.asStateFlow()
    private var playlistSongsJob: Job? = null
    private val _library = MutableStateFlow(MusicLibraryState())
    val library: StateFlow<MusicLibraryState> = _library.asStateFlow()
    private val _playback = MutableStateFlow(PlaybackState())
    val playback: StateFlow<PlaybackState> = _playback.asStateFlow()
    private val _queue = MutableStateFlow(PlaybackQueueState())
    val queue: StateFlow<PlaybackQueueState> = _queue.asStateFlow()

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null
    private var pendingPlayback: Pair<List<Song>, Int>? = null
    private val pendingControllerActions = mutableListOf<(MediaController) -> Unit>()
    private var scanGeneration = 0
    private var sleepTimerDeadlineMs: Long? = null
    private var artworkJob: Job? = null
    private var artworkPrefetchJob: Job? = null
    private var currentArtworkUri: String? = null
    private var pendingPrefetchUris: List<String> = emptyList()
    private var lastPrefetchedUris: List<String> = emptyList()
    private var artworkAttemptedUri = false
    private var artworkAttemptedFallback = false

    private val playerListener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            val allowMetadataFallback = shouldUseMetadataArtworkFallback(
                metadataChanged = events.contains(Player.EVENT_MEDIA_METADATA_CHANGED),
                mediaItemTransitioned = events.contains(Player.EVENT_MEDIA_ITEM_TRANSITION),
            )
            updatePlayback(player, allowMetadataFallback = allowMetadataFallback)
            updateQueue(player)
        }

        override fun onPlayerError(error: PlaybackException) {
            _playback.value = _playback.value.copy(
                phase = PlaybackPhase.ERROR,
                failure = PlaybackErrorClassifier.classify(error),
                connectionError = null,
            )
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            mediaItem?.queueUri()?.let(::updateSavedSpeedState)
        }
    }

    init {
        viewModelScope.launch {
            combine(
                playlistDao.observePlaylists(),
                playlistDao.observePlaylistSongs(),
                _library,
            ) { playlists, playlistSongs, library ->
                val availableUris = library.songs.mapTo(HashSet()) { it.uri.toString() }
                val availableCounts = playlistSongs.asSequence()
                    .filter { it.songUri in availableUris }
                    .groupingBy { it.playlistId }
                    .eachCount()
                playlists.map { it.copy(songCount = availableCounts[it.id] ?: 0) }
            }.collect { _playlists.value = it }
        }
        viewModelScope.launch {
            val speed = playbackPreferences.defaultSpeed()
            _playback.value = _playback.value.copy(defaultSpeed = speed)
        }
        connectController()
        viewModelScope.launch {
            while (isActive) {
                controller?.let(::updatePlaybackPosition)
                updateSleepTimerState()
                delay(500)
            }
        }
    }

    private fun connectController() {
        if (controller != null || controllerFuture?.isDone == false) return
        _playback.value = _playback.value.copy(
            phase = PlaybackPhase.CONNECTING,
            failure = null,
            connectionError = null,
        )
        val application = getApplication<Application>()
        val token = SessionToken(application, ComponentName(application, PlaybackService::class.java))
        val future = MediaController.Builder(application, token)
            .setListener(object : MediaController.Listener {
                override fun onDisconnected(controller: MediaController) {
                    if (this@MusicViewModel.controller !== controller) return
                    controller.removeListener(playerListener)
                    this@MusicViewModel.controller = null
                    controllerFuture = null
                    _playback.value = _playback.value.copy(
                        phase = PlaybackPhase.ERROR,
                        failure = null,
                        connectionError = "播放服務已中斷，請重新連線。",
                    )
                }

                override fun onCustomCommand(
                    controller: MediaController,
                    command: SessionCommand,
                    args: Bundle,
                ): ListenableFuture<SessionResult> {
                    if (command.customAction == SLEEP_TIMER_COMMAND) updateSleepTimerState(args)
                    return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                }
            })
            .buildAsync()
        controllerFuture = future
        future.addListener(
            {
                runCatching { future.get() }
                    .onSuccess { connected ->
                        controller = connected
                        connected.addListener(playerListener)
                        updatePlayback(connected)
                        updateQueue(connected)
                        querySleepTimer(connected)
                        pendingPlayback?.let { (songs, index) -> playNow(connected, songs, index) }
                        pendingPlayback = null
                        pendingControllerActions.toList().also { pendingControllerActions.clear() }
                            .forEach { it(connected) }
                    }
                    .onFailure {
                        if (controllerFuture === future) controllerFuture = null
                        _playback.value = _playback.value.copy(
                            phase = PlaybackPhase.ERROR,
                            failure = null,
                            connectionError = "無法連線至播放服務，請稍後重試。",
                        )
                    }
            },
            ContextCompat.getMainExecutor(getApplication()),
        )
    }

    fun scanMusic() {
        if (_library.value.isLoading) return
        val generation = ++scanGeneration
        viewModelScope.launch {
            _library.value = _library.value.copy(isLoading = true, error = null)
            runCatching { repository.loadSongs() }
                .onSuccess {
                    if (scanGeneration == generation) _library.value = MusicLibraryState(songs = it)
                }
                .onFailure {
                    if (scanGeneration == generation) {
                        _library.value = _library.value.copy(
                            isLoading = false,
                            error = "無法掃描音樂庫，請稍後重試。",
                        )
                    }
                }
        }
    }

    fun clearLibraryForPermissionLoss() {
        scanGeneration++
        _library.value = MusicLibraryState()
    }

    fun createPlaylist(name: String) {
        val cleanName = name.trim()
        if (cleanName.isNotEmpty()) viewModelScope.launch { playlistDao.createPlaylist(cleanName) }
    }

    fun createPlaylistWithSongs(name: String, songs: List<Song>, onResult: (Boolean) -> Unit) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) {
            onResult(false)
            return
        }
        viewModelScope.launch {
            val created = runCatching {
                playlistDao.createPlaylistWithSongs(cleanName, songs.map { it.uri.toString() })
            }.getOrDefault(false)
            onResult(created)
        }
    }

    fun renamePlaylist(id: Long, name: String) {
        val cleanName = name.trim()
        if (cleanName.isNotEmpty()) viewModelScope.launch { playlistDao.renamePlaylist(id, cleanName) }
    }

    fun deletePlaylist(id: Long) = viewModelScope.launch { playlistDao.deletePlaylist(id) }

    fun reorderPlaylists(orderedIds: List<Long>) = viewModelScope.launch {
        playlistDao.reorderPlaylists(orderedIds)
    }

    fun addSongToPlaylist(playlistId: Long, song: Song) = viewModelScope.launch {
        playlistDao.insertSong(PlaylistSongEntity(playlistId, song.uri.toString(), playlistDao.nextPosition(playlistId)))
    }

    fun addSongsToPlaylist(playlistId: Long, songs: List<Song>, onResult: (Int) -> Unit) {
        viewModelScope.launch {
            val added = runCatching {
                playlistDao.addSongs(playlistId, songs.map { it.uri.toString() })
            }.getOrDefault(-1)
            onResult(added)
        }
    }

    fun removeSongFromPlaylist(playlistId: Long, song: Song) = viewModelScope.launch {
        playlistDao.removeSong(playlistId, song.uri.toString())
    }

    fun selectPlaylist(id: Long) {
        playlistSongsJob?.cancel()
        _playlistDetail.value = PlaylistDetailState(playlistId = id, isLoading = true)
        playlistSongsJob = viewModelScope.launch {
            combine(playlistDao.observeSongUris(id), _library) { uris, library ->
                val byUri = library.songs.associateBy { it.uri.toString() }
                uris.mapNotNull(byUri::get)
            }.catch {
                if (_playlistDetail.value.playlistId == id) {
                    _playlistDetail.value = PlaylistDetailState(
                        playlistId = id,
                        error = "無法載入播放清單，請稍後重試。",
                    )
                }
            }.collect { songs ->
                if (_playlistDetail.value.playlistId == id) {
                    _playlistDetail.value = PlaylistDetailState(playlistId = id, songs = songs)
                }
            }
        }
    }

    fun play(song: Song) {
        val songs = _library.value.songs
        val index = songs.indexOfFirst { it.uri == song.uri }.takeIf { it >= 0 } ?: return
        controller?.let { playNow(it, songs, index) } ?: run { pendingPlayback = songs to index }
    }

    fun playSongs(songs: List<Song>, index: Int = 0) {
        if (songs.isEmpty() || index !in songs.indices) return
        controller?.let { playNow(it, songs, index) } ?: run { pendingPlayback = songs to index }
    }

    fun setSleepTimer(mode: SleepTimerMode, durationMs: Long = 0L) {
        val connected = controller ?: return
        val entryId = connected.currentMediaItem?.mediaId
        if (mode == SleepTimerMode.END_OF_SONG && entryId == null) return
        val args = Bundle().apply {
            putString(SLEEP_TIMER_MODE, mode.name)
            putLong(SLEEP_TIMER_DURATION_MS, durationMs)
            putString(SLEEP_TIMER_ENTRY_ID, entryId)
        }
        connected.sendCustomCommand(SessionCommand(SLEEP_TIMER_COMMAND, Bundle()), args)
        sleepTimerDeadlineMs = if (mode == SleepTimerMode.MINUTES) {
            android.os.SystemClock.elapsedRealtime() + durationMs
        } else null
        _playback.value = _playback.value.copy(
            sleepTimerMode = mode,
            sleepTimerRemainingMs = if (mode == SleepTimerMode.MINUTES) durationMs else null,
        )
    }

    fun cancelSleepTimer() {
        setSleepTimer(SleepTimerMode.OFF)
    }

    private fun updateSleepTimerState() {
        val deadline = sleepTimerDeadlineMs ?: return
        val remaining = (deadline - android.os.SystemClock.elapsedRealtime()).coerceAtLeast(0L)
        if (remaining == 0L) {
            sleepTimerDeadlineMs = null
            _playback.value = _playback.value.copy(
                sleepTimerMode = SleepTimerMode.OFF,
                sleepTimerRemainingMs = null,
            )
        } else {
            _playback.value = _playback.value.copy(sleepTimerRemainingMs = remaining)
        }
    }

    private fun querySleepTimer(controller: MediaController) {
        val future = controller.sendCustomCommand(SessionCommand(SLEEP_TIMER_COMMAND, Bundle()), Bundle())
        future.addListener(
            { runCatching { future.get() }.getOrNull()?.extras?.let(::updateSleepTimerState) },
            ContextCompat.getMainExecutor(getApplication()),
        )
    }

    private fun updateSleepTimerState(state: Bundle) {
        val mode = state.getString(SLEEP_TIMER_MODE)?.let {
            runCatching { SleepTimerMode.valueOf(it) }.getOrNull()
        } ?: SleepTimerMode.OFF
        sleepTimerDeadlineMs = state.getLong(SLEEP_TIMER_DEADLINE_MS).takeIf {
            mode == SleepTimerMode.MINUTES && it > 0L
        }
        _playback.value = _playback.value.copy(
            sleepTimerMode = mode,
            sleepTimerRemainingMs = sleepTimerDeadlineMs?.let {
                (it - android.os.SystemClock.elapsedRealtime()).coerceAtLeast(0L)
            },
        )
    }

    fun addToQueue(song: Song) {
        withController { connected -> connected.run {
            val item = song.toMediaItem()
            if (mediaItemCount == 0) {
                setMediaItem(item)
                prepare()
                play()
            } else if (isCommandAvailable(Player.COMMAND_CHANGE_MEDIA_ITEMS)) {
                val startAddedItem = playbackState == Player.STATE_ENDED
                addMediaItem(item)
                if (startAddedItem) {
                    seekToDefaultPosition(mediaItemCount - 1)
                    prepare()
                    play()
                }
            }
        } }
    }

    fun playNext(song: Song) {
        withController { connected -> connected.run {
            if (shuffleModeEnabled || repeatMode == Player.REPEAT_MODE_ONE) return@run
            val item = song.toMediaItem()
            if (mediaItemCount == 0) {
                setMediaItem(item)
                prepare()
                play()
            } else if (isCommandAvailable(Player.COMMAND_CHANGE_MEDIA_ITEMS)) {
                val insertionIndex = (currentMediaItemIndex + 1).coerceAtMost(mediaItemCount)
                val startAddedItem = playbackState == Player.STATE_ENDED
                addMediaItem(insertionIndex, item)
                if (startAddedItem) {
                    seekToDefaultPosition(insertionIndex)
                    prepare()
                    play()
                }
            }
        } }
    }

    fun playQueueItem(entryId: String) {
        controller?.run {
            val index = (0 until mediaItemCount).firstOrNull { getMediaItemAt(it).mediaId == entryId } ?: return@run
            seekToDefaultPosition(index)
            if (playbackState == Player.STATE_IDLE || playerError != null) prepare()
            play()
        }
    }

    fun removeQueueItem(entryId: String) {
        controller?.run {
            if (!isCommandAvailable(Player.COMMAND_CHANGE_MEDIA_ITEMS)) return@run
            val index = (0 until mediaItemCount).firstOrNull { getMediaItemAt(it).mediaId == entryId } ?: return@run
            val removingCurrent = index == currentMediaItemIndex
            val shouldContinue = playWhenReady || isPlaying
            removeMediaItem(index)
            if (removingCurrent && mediaItemCount > 0) {
                if (playbackState == Player.STATE_IDLE) prepare()
                if (shouldContinue) play()
            }
        }
    }

    fun clearUpcomingQueue() {
        val upcomingIndices = _queue.value.upcoming.map(QueueItem::timelineIndex).sortedDescending()
        controller?.takeIf { it.isCommandAvailable(Player.COMMAND_CHANGE_MEDIA_ITEMS) }?.run {
            upcomingIndices.forEach(::removeMediaItem)
            if (repeatMode == Player.REPEAT_MODE_ALL) repeatMode = Player.REPEAT_MODE_OFF
        }
    }

    fun moveQueueItem(entryId: String, targetEntryId: String) {
        val state = _queue.value
        if (state.shuffleEnabled || !state.canEdit) return
        val upcomingIds = state.upcoming.mapTo(HashSet(), QueueItem::entryId)
        if (entryId !in upcomingIds || targetEntryId !in upcomingIds) return
        controller?.run {
            val fromIndex = (0 until mediaItemCount).firstOrNull { getMediaItemAt(it).mediaId == entryId } ?: return@run
            val toIndex = (0 until mediaItemCount).firstOrNull { getMediaItemAt(it).mediaId == targetEntryId } ?: return@run
            if (fromIndex != toIndex) moveMediaItem(fromIndex, toIndex)
        }
    }

    fun saveQueueAsPlaylist(name: String, onResult: (Boolean) -> Unit) {
        val cleanName = name.trim()
        val connected = controller
        if (cleanName.isEmpty() || connected == null || connected.mediaItemCount == 0) {
            onResult(false)
            return
        }
        val uris = (0 until connected.mediaItemCount).mapNotNull { connected.getMediaItemAt(it).queueUri() }
        viewModelScope.launch {
            val created = runCatching { playlistDao.createPlaylistWithSongs(cleanName, uris) }.getOrDefault(false)
            onResult(created)
        }
    }

    private fun withController(action: (MediaController) -> Unit) {
        val connected = controller
        if (connected != null) action(connected) else {
            pendingControllerActions += action
            connectController()
        }
    }

    fun togglePlayPause() {
        controller?.run {
            when {
                playbackState == Player.STATE_ENDED && mediaItemCount > 0 -> {
                    val firstIndex = currentTimeline.getFirstWindowIndex(shuffleModeEnabled)
                    if (firstIndex == C.INDEX_UNSET) return@run
                    seekToDefaultPosition(firstIndex)
                    prepare()
                    play()
                }
                playerError != null -> {
                    prepare()
                    play()
                }
                playWhenReady -> pause()
                playbackState == Player.STATE_IDLE && currentMediaItem != null -> {
                    prepare()
                    play()
                }
                else -> play()
            }
        }
    }

    fun skipNext() {
        controller?.run {
            val isRecoveringFromError = playerError != null
            val nextIndex = nextMediaItemIndex
            if (nextIndex == C.INDEX_UNSET || nextIndex == currentMediaItemIndex) return@run
            seekToNextMediaItem()
            if (isRecoveringFromError) {
                prepare()
                play()
            }
        }
    }

    fun skipPrevious() {
        controller?.run {
            val isRecoveringFromError = playerError != null
            val hasPrevious = previousMediaItemIndex != C.INDEX_UNSET && previousMediaItemIndex != currentMediaItemIndex
            when (
                resolvePreviousAction(
                    positionMs = currentPosition.coerceAtLeast(0L),
                    hasPrevious = hasPrevious,
                    isRecoveringFromError = isRecoveringFromError,
                )
            ) {
                PreviousAction.RESTART_CURRENT -> seekTo(0L)
                PreviousAction.SKIP_PREVIOUS -> {
                    seekToPreviousMediaItem()
                    if (isRecoveringFromError) {
                        prepare()
                        play()
                    }
                }
                PreviousAction.NONE -> Unit
            }
        }
    }

    fun seekTo(positionMs: Long) {
        controller?.seekTo(positionMs)
    }

    fun retryPlayback() {
        val connected = controller
        if (connected == null) connectController() else connected.run { prepare(); play() }
    }

    fun setSongSpeed(speed: Float) {
        val uri = controller?.currentMediaItem?.queueUri() ?: return
        controller?.setPlaybackSpeed(speed)
        _playback.value = _playback.value.copy(speed = speed, usesDefaultSpeed = false)
        if (_playback.value.remembersSongSpeed) {
            viewModelScope.launch { playbackPreferences.saveSongSpeed(uri, speed) }
        }
    }

    fun setRememberSongSpeed(remember: Boolean) {
        val uri = controller?.currentMediaItem?.queueUri() ?: return
        val speed = _playback.value.speed
        _playback.value = _playback.value.copy(
            usesDefaultSpeed = if (remember) false else _playback.value.usesDefaultSpeed,
            remembersSongSpeed = remember,
        )
        viewModelScope.launch {
            if (remember) playbackPreferences.saveSongSpeed(uri, speed)
            else playbackPreferences.clearSongSpeed(uri)
        }
    }

    fun setDefaultSpeed(speed: Float) {
        val currentSongUsesDefault = _playback.value.usesDefaultSpeed
        _playback.value = _playback.value.copy(defaultSpeed = speed)
        if (currentSongUsesDefault) controller?.setPlaybackSpeed(speed)
        viewModelScope.launch { playbackPreferences.saveDefaultSpeed(speed) }
    }

    fun useDefaultSpeedForCurrentSong() {
        val uri = controller?.currentMediaItem?.queueUri() ?: return
        val defaultSpeed = _playback.value.defaultSpeed
        controller?.setPlaybackSpeed(defaultSpeed)
        _playback.value = _playback.value.copy(
            speed = defaultSpeed,
            usesDefaultSpeed = true,
            remembersSongSpeed = false,
        )
        viewModelScope.launch {
            playbackPreferences.clearSongSpeed(uri)
        }
    }

    fun toggleShuffle() {
        controller?.run { shuffleModeEnabled = !shuffleModeEnabled }
    }

    fun cycleRepeatMode() {
        controller?.run {
            repeatMode = when (repeatMode) {
                Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                else -> Player.REPEAT_MODE_OFF
            }
        }
    }

    private fun playNow(controller: MediaController, songs: List<Song>, index: Int) {
        controller.setMediaItems(songs.map(Song::toMediaItem), index, 0L)
        controller.prepare()
        controller.play()
    }

    private fun updatePlayback(player: Player, allowMetadataFallback: Boolean = false) {
        val currentUri = player.currentMediaItem?.queueUri()
        val metadata = player.currentMediaItem?.mediaMetadata
        val fallbackEmbeddedArtwork = if (allowMetadataFallback) player.mediaMetadata.artworkData else null
        val preservedArtwork = when {
            currentUri == null -> null
            currentUri == currentArtworkUri -> _playback.value.artwork
            else -> artworkLoader.getCached(currentUri)
        }
        val duration = player.duration.takeUnless { it == C.TIME_UNSET || it < 0 } ?: 0L
        val failure = player.playerError?.let(PlaybackErrorClassifier::classify)
        val phase = when {
            failure != null -> PlaybackPhase.ERROR
            player.playbackState == Player.STATE_BUFFERING -> PlaybackPhase.BUFFERING
            player.playbackState == Player.STATE_READY -> PlaybackPhase.READY
            player.playbackState == Player.STATE_ENDED -> PlaybackPhase.ENDED
            else -> PlaybackPhase.IDLE
        }
        _playback.value = PlaybackState(
            currentSongUri = currentUri,
            artwork = preservedArtwork,
            title = metadata?.title?.toString() ?: "尚未播放",
            artist = metadata?.artist?.toString() ?: "選擇一首歌曲開始",
            isPlaying = player.isPlaying,
            playWhenReady = player.playWhenReady,
            positionMs = player.currentPosition.coerceAtLeast(0L),
            durationMs = duration,
            speed = player.playbackParameters.speed,
            defaultSpeed = _playback.value.defaultSpeed,
            usesDefaultSpeed = _playback.value.usesDefaultSpeed,
            remembersSongSpeed = _playback.value.remembersSongSpeed,
            shuffleEnabled = player.shuffleModeEnabled,
            repeatMode = player.repeatMode,
            hasNext = player.nextMediaItemIndex.let { it != C.INDEX_UNSET && it != player.currentMediaItemIndex },
            hasPrevious = player.previousMediaItemIndex.let { it != C.INDEX_UNSET && it != player.currentMediaItemIndex },
            phase = phase,
            failure = failure,
            sleepTimerMode = _playback.value.sleepTimerMode,
            sleepTimerRemainingMs = _playback.value.sleepTimerRemainingMs,
        )
        val adjacentUris = listOf(player.nextMediaItemIndex, player.previousMediaItemIndex)
            .asSequence()
            .filter { it != C.INDEX_UNSET && it != player.currentMediaItemIndex && it in 0 until player.mediaItemCount }
            .mapNotNull { player.getMediaItemAt(it).queueUri() }
            .filter { it != currentUri }
            .distinct()
            .toList()
        syncArtwork(currentUri, fallbackEmbeddedArtwork, adjacentUris)
    }

    private fun syncArtwork(
        uri: String?,
        fallbackEmbeddedArtwork: ByteArray?,
        adjacentUris: List<String>,
    ) {
        if (uri == null) {
            artworkJob?.cancel()
            artworkJob = null
            artworkPrefetchJob?.cancel()
            artworkPrefetchJob = null
            currentArtworkUri = null
            pendingPrefetchUris = emptyList()
            lastPrefetchedUris = emptyList()
            artworkAttemptedUri = false
            artworkAttemptedFallback = false
            return
        }
        pendingPrefetchUris = adjacentUris
        if (uri != currentArtworkUri) {
            artworkJob?.cancel()
            artworkJob = null
            currentArtworkUri = uri
            artworkAttemptedUri = false
            artworkAttemptedFallback = false
        }
        val cached = artworkLoader.getCached(uri)
        if (cached != null) {
            artworkJob?.cancel()
            artworkJob = null
            if (_playback.value.artwork !== cached) {
                _playback.value = _playback.value.copy(artwork = cached)
            }
            scheduleArtworkPrefetch(adjacentUris)
            return
        }
        if (!artworkAttemptedUri) {
            artworkAttemptedUri = true
            artworkJob?.cancel()
            artworkJob = viewModelScope.launch {
                val loaded = artworkLoader.load(uri)
                if (currentArtworkUri == uri && _playback.value.artwork !== loaded) {
                    _playback.value = _playback.value.copy(artwork = loaded)
                }
                if (currentArtworkUri == uri) {
                    scheduleArtworkPrefetch(pendingPrefetchUris)
                }
            }
            return
        }
        val hasFallback = fallbackEmbeddedArtwork != null && fallbackEmbeddedArtwork.isNotEmpty()
        if (!hasFallback || artworkAttemptedFallback || artworkJob?.isActive == true) {
            if (artworkJob?.isActive != true) scheduleArtworkPrefetch(adjacentUris)
            return
        }
        artworkAttemptedFallback = true
        artworkJob = viewModelScope.launch {
            val loaded = artworkLoader.loadEmbeddedFallback(uri, fallbackEmbeddedArtwork)
            if (currentArtworkUri == uri && loaded != null && _playback.value.artwork !== loaded) {
                _playback.value = _playback.value.copy(artwork = loaded)
            }
            if (currentArtworkUri == uri) {
                scheduleArtworkPrefetch(pendingPrefetchUris)
            }
        }
    }

    private fun scheduleArtworkPrefetch(uris: List<String>) {
        if (uris.isEmpty()) {
            artworkPrefetchJob?.cancel()
            artworkPrefetchJob = null
            lastPrefetchedUris = emptyList()
            return
        }
        if (uris == lastPrefetchedUris) return
        val uncached = uris.filter { artworkLoader.getCached(it) == null }
        lastPrefetchedUris = uris
        if (uncached.isEmpty()) return
        artworkPrefetchJob?.cancel()
        artworkPrefetchJob = viewModelScope.launch {
            for (targetUri in uncached) {
                artworkLoader.prefetch(targetUri)
            }
        }
    }

    private fun updatePlaybackPosition(player: Player) {
        val duration = player.duration.takeUnless { it == C.TIME_UNSET || it < 0 } ?: 0L
        _playback.value = _playback.value.copy(
            positionMs = player.currentPosition.coerceAtLeast(0L),
            durationMs = duration,
        )
    }

    private fun updateQueue(player: Player) {
        val baseItems = (0 until player.mediaItemCount).map { index ->
            player.getMediaItemAt(index).toQueueItem(index)
        }
        val orderedIndices = buildList {
            val timeline = player.currentTimeline
            val visited = HashSet<Int>()
            var index = timeline.getFirstWindowIndex(player.shuffleModeEnabled)
            while (index != C.INDEX_UNSET && visited.add(index)) {
                add(index)
                index = timeline.getNextWindowIndex(index, Player.REPEAT_MODE_OFF, player.shuffleModeEnabled)
            }
        }
        _queue.value = buildPlaybackQueueState(
            baseItems = baseItems,
            playbackOrderIndices = orderedIndices,
            currentTimelineIndex = player.currentMediaItemIndex,
            shuffleEnabled = player.shuffleModeEnabled,
            repeatOneEnabled = player.repeatMode == Player.REPEAT_MODE_ONE,
            canEdit = player.isCommandAvailable(Player.COMMAND_CHANGE_MEDIA_ITEMS),
        )
    }

    private fun updateSavedSpeedState(uri: String) {
        viewModelScope.launch {
            val savedSpeed = playbackPreferences.songSpeed(uri)
            val usesDefault = savedSpeed == null
            if (controller?.currentMediaItem?.queueUri() == uri) {
                _playback.value = _playback.value.copy(
                    usesDefaultSpeed = usesDefault,
                    remembersSongSpeed = savedSpeed != null,
                )
            }
        }
    }

    override fun onCleared() {
        controller?.removeListener(playerListener)
        artworkJob?.cancel()
        artworkPrefetchJob?.cancel()
        controllerFuture?.let(MediaController::releaseFuture)
        controller = null
        super.onCleared()
    }
}

private fun Song.toMediaItem() = toQueueMediaItem()

private fun Song.toQueueMediaItem() = createQueueMediaItem(
    uri = uri.toString(),
    title = title,
    artist = artist,
    album = album,
    durationMs = durationMs,
)

private fun MediaItem.toQueueItem(timelineIndex: Int): QueueItem = QueueItem(
    entryId = mediaId,
    uri = queueUri().orEmpty(),
    title = mediaMetadata.title?.toString().orEmpty().ifBlank { "未知曲名" },
    artist = mediaMetadata.artist?.toString().orEmpty().ifBlank { "未知藝人" },
    album = mediaMetadata.albumTitle?.toString(),
    durationMs = queueDurationMs(),
    timelineIndex = timelineIndex,
)
