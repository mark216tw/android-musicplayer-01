package com.miniplayer.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.miniplayer.app.library.MusicViewModel
import com.miniplayer.app.theme.MiniPlayerTheme
import com.miniplayer.app.theme.ThemeViewModel
import com.miniplayer.app.ui.MiniPlayerApp

class MainActivity : ComponentActivity() {
    private val themeViewModel by viewModels<ThemeViewModel>()
    private val musicViewModel by viewModels<MusicViewModel>()
    private var hasAudioPermission by mutableStateOf(false)
    private var hasRequestedAudioPermission by mutableStateOf(false)
    private var isAudioPermissionPermanentlyDenied by mutableStateOf(false)

    private val audioPermission: String
        get() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        hasRequestedAudioPermission = getSharedPreferences("permission_state", MODE_PRIVATE)
            .getBoolean("requested_$audioPermission", false)
        enableEdgeToEdge()
        setContent {
            val settings by themeViewModel.settings.collectAsStateWithLifecycle()
            val library by musicViewModel.library.collectAsStateWithLifecycle()
            val playback by musicViewModel.playback.collectAsStateWithLifecycle()
            val queue by musicViewModel.queue.collectAsStateWithLifecycle()
            val playlists by musicViewModel.playlists.collectAsStateWithLifecycle()
            val playlistDetail by musicViewModel.playlistDetail.collectAsStateWithLifecycle()
            val permissionLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestPermission(),
            ) { granted ->
                hasAudioPermission = granted
                isAudioPermissionPermanentlyDenied = !granted && !shouldShowRequestPermissionRationale(audioPermission)
                if (granted) {
                    musicViewModel.scanMusic()
                } else {
                    musicViewModel.clearLibraryForPermissionLoss()
                }
            }
            MiniPlayerTheme(settings) { isDark ->
                MiniPlayerApp(
                    settings = settings,
                    isDark = isDark,
                    hasAudioPermission = hasAudioPermission,
                    isAudioPermissionPermanentlyDenied = isAudioPermissionPermanentlyDenied,
                    library = library,
                    playback = playback,
                    queue = queue,
                    playlists = playlists,
                    playlistDetail = playlistDetail,
                    onModeChange = themeViewModel::setMode,
                    onPresetChange = themeViewModel::setPreset,
                    onHueChange = themeViewModel::setCustomHue,
                    onRequestAudioPermission = {
                        hasRequestedAudioPermission = true
                        getSharedPreferences("permission_state", MODE_PRIVATE).edit()
                            .putBoolean("requested_$audioPermission", true)
                            .apply()
                        permissionLauncher.launch(audioPermission)
                    },
                    onOpenAppSettings = {
                        startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                            data = Uri.parse("package:$packageName")
                        })
                    },
                     onCloseApp = ::finishAndRemoveTask,
                    onSetSleepTimer = musicViewModel::setSleepTimer,
                    onCancelSleepTimer = musicViewModel::cancelSleepTimer,
                    onRescan = musicViewModel::scanMusic,
                    onPlaySongs = musicViewModel::playSongs,
                    onTogglePlayPause = musicViewModel::togglePlayPause,
                    onSkipNext = musicViewModel::skipNext,
                    onSkipPrevious = musicViewModel::skipPrevious,
                    onSeek = musicViewModel::seekTo,
                    onRetryPlayback = musicViewModel::retryPlayback,
                    onSongSpeedChange = musicViewModel::setSongSpeed,
                    onRememberSongSpeedChange = musicViewModel::setRememberSongSpeed,
                    onDefaultSpeedChange = musicViewModel::setDefaultSpeed,
                    onUseDefaultSpeed = musicViewModel::useDefaultSpeedForCurrentSong,
                    onToggleShuffle = musicViewModel::toggleShuffle,
                    onCycleRepeat = musicViewModel::cycleRepeatMode,
                    onPlayNext = musicViewModel::playNext,
                    onAddToQueue = musicViewModel::addToQueue,
                    onPlayQueueItem = musicViewModel::playQueueItem,
                    onRemoveQueueItem = musicViewModel::removeQueueItem,
                    onClearUpcomingQueue = musicViewModel::clearUpcomingQueue,
                    onMoveQueueItem = musicViewModel::moveQueueItem,
                    onSaveQueueAsPlaylist = musicViewModel::saveQueueAsPlaylist,
                    onCreatePlaylist = musicViewModel::createPlaylist,
                    onCreatePlaylistWithSongs = musicViewModel::createPlaylistWithSongs,
                    onRenamePlaylist = musicViewModel::renamePlaylist,
                    onDeletePlaylist = musicViewModel::deletePlaylist,
                    onReorderPlaylists = musicViewModel::reorderPlaylists,
                    onSelectPlaylist = musicViewModel::selectPlaylist,
                    onAddSongsToPlaylist = musicViewModel::addSongsToPlaylist,
                    onRemoveSongFromPlaylist = musicViewModel::removeSongFromPlaylist,
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        hasAudioPermission = ContextCompat.checkSelfPermission(this, audioPermission) == PackageManager.PERMISSION_GRANTED
        isAudioPermissionPermanentlyDenied = !hasAudioPermission && hasRequestedAudioPermission &&
            !shouldShowRequestPermissionRationale(audioPermission)
        if (hasAudioPermission) {
            musicViewModel.scanMusic()
        } else {
            musicViewModel.clearLibraryForPermissionLoss()
        }
    }

}
