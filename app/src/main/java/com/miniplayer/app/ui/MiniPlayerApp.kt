package com.miniplayer.app.ui

import android.content.Context
import android.content.ContextWrapper
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.SortByAlpha
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.TimerOff
import androidx.compose.material3.Button
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.zIndex
import com.miniplayer.app.BuildConfig
import com.miniplayer.app.theme.PresetColor
import com.miniplayer.app.theme.ThemeMode
import com.miniplayer.app.theme.ThemeSettings
import com.miniplayer.app.library.MusicLibraryState
import com.miniplayer.app.library.PlaybackState
import com.miniplayer.app.library.PlaylistDetailState
import com.miniplayer.app.library.Song
import com.miniplayer.app.playback.PlaybackErrorCategory
import com.miniplayer.app.playback.PlaybackFailure
import com.miniplayer.app.playback.PlaybackPhase
import com.miniplayer.app.playback.PlaybackQueueState
import com.miniplayer.app.playback.PREVIOUS_RESTART_THRESHOLD_MS
import com.miniplayer.app.playback.QueueItem
import com.miniplayer.app.playback.SleepTimerMode
import com.miniplayer.app.playlist.PlaylistSummary
import androidx.media3.common.Player
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class AppScreen { HOME, SETTINGS, CATEGORY, NOW_PLAYING, QUEUE, PLAYLISTS, PLAYLIST }
private enum class SongSort { TITLE, ARTIST, NEWEST }

private data class LibraryCategory(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
)

private val categories = listOf(
    LibraryCategory("播放清單", "編輯與播放收藏清單", Icons.AutoMirrored.Filled.QueueMusic),
    LibraryCategory("曲目", "所有歌曲", Icons.Default.MusicNote),
    LibraryCategory("資料夾", "手機與 SD 卡", Icons.Default.Folder),
    LibraryCategory("專輯", "依專輯瀏覽", Icons.Default.Album),
    LibraryCategory("藝人", "依演出者瀏覽", Icons.Default.Person),
)

@Composable
fun MiniPlayerApp(
    settings: ThemeSettings,
    isDark: Boolean,
    hasAudioPermission: Boolean,
    isAudioPermissionPermanentlyDenied: Boolean,
    library: MusicLibraryState,
    playback: PlaybackState,
    queue: PlaybackQueueState,
    playlists: List<PlaylistSummary>,
    playlistDetail: PlaylistDetailState,
    onModeChange: (ThemeMode) -> Unit,
    onPresetChange: (PresetColor) -> Unit,
    onHueChange: (Float) -> Unit,
    onRequestAudioPermission: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onCloseApp: () -> Unit,
    onSetSleepTimer: (SleepTimerMode, Long) -> Unit,
    onCancelSleepTimer: () -> Unit,
    onRescan: () -> Unit,
    onPlaySongs: (List<Song>, Int) -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSeek: (Long) -> Unit,
    onRetryPlayback: () -> Unit,
    onSongSpeedChange: (Float) -> Unit,
    onRememberSongSpeedChange: (Boolean) -> Unit,
    onDefaultSpeedChange: (Float) -> Unit,
    onUseDefaultSpeed: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onPlayNext: (Song) -> Unit,
    onAddToQueue: (Song) -> Unit,
    onPlayQueueItem: (String) -> Unit,
    onRemoveQueueItem: (String) -> Unit,
    onClearUpcomingQueue: () -> Unit,
    onMoveQueueItem: (String, String) -> Unit,
    onSaveQueueAsPlaylist: (String, (Boolean) -> Unit) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onCreatePlaylistWithSongs: (String, List<Song>, (Boolean) -> Unit) -> Unit,
    onRenamePlaylist: (Long, String) -> Unit,
    onDeletePlaylist: (Long) -> Unit,
    onReorderPlaylists: (List<Long>) -> Unit,
    onSelectPlaylist: (Long) -> Unit,
    onAddSongsToPlaylist: (Long, List<Song>, (Int) -> Unit) -> Unit,
    onRemoveSongFromPlaylist: (Long, Song) -> Unit,
) {
    SyncSystemBars(isDark)
    var screen by remember { mutableStateOf(AppScreen.HOME) }
    var selectedCategory by remember { mutableStateOf<LibraryCategory?>(null) }
    var selectedPlaylist by remember { mutableStateOf<PlaylistSummary?>(null) }
    var nowPlayingReturnScreen by remember { mutableStateOf(AppScreen.HOME) }

    BackHandler(enabled = screen != AppScreen.HOME) {
        when (screen) {
            AppScreen.NOW_PLAYING -> screen = nowPlayingReturnScreen
            AppScreen.QUEUE -> screen = AppScreen.NOW_PLAYING
            AppScreen.PLAYLIST -> screen = AppScreen.PLAYLISTS
            AppScreen.CATEGORY -> {
                selectedCategory = null
                screen = AppScreen.HOME
            }
            else -> screen = AppScreen.HOME
        }
    }

    val showMiniNowPlaying = playback.currentSongUri != null &&
        screen != AppScreen.NOW_PLAYING &&
        screen != AppScreen.QUEUE &&
        screen != AppScreen.SETTINGS

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Surface(
            modifier = Modifier
                .weight(1f)
                .then(
                    if (showMiniNowPlaying) Modifier.consumeWindowInsets(WindowInsets.navigationBars)
                    else Modifier
                ),
            color = MaterialTheme.colorScheme.background,
        ) {
            when (screen) {
            AppScreen.HOME -> HomeScreen(
                onOpenSettings = { screen = AppScreen.SETTINGS },
                onOpenCategory = { category ->
                    if (category.title == "播放清單") {
                        screen = AppScreen.PLAYLISTS
                    } else {
                        selectedCategory = category
                        screen = AppScreen.CATEGORY
                    }
                },
                hasAudioPermission = hasAudioPermission,
                isAudioPermissionPermanentlyDenied = isAudioPermissionPermanentlyDenied,
                library = library,
                playback = playback,
                onRequestAudioPermission = onRequestAudioPermission,
                onOpenAppSettings = onOpenAppSettings,
                onRescan = onRescan,
                onRetryPlayback = onRetryPlayback,
                onSkipPlaybackError = onSkipNext,
            )
            AppScreen.SETTINGS -> SettingsScreen(
                settings = settings,
                onBack = { screen = AppScreen.HOME },
                onModeChange = onModeChange,
                onPresetChange = onPresetChange,
                onHueChange = onHueChange,
                defaultSpeed = playback.defaultSpeed,
                onDefaultSpeedChange = onDefaultSpeedChange,
                onCloseApp = onCloseApp,
            )
            AppScreen.CATEGORY -> CategoryScreen(
                category = requireNotNull(selectedCategory),
                songs = library.songs,
                isLoading = library.isLoading,
                error = library.error,
                hasAudioPermission = hasAudioPermission,
                isAudioPermissionPermanentlyDenied = isAudioPermissionPermanentlyDenied,
                currentSongUri = playback.currentSongUri,
                isPlaying = playback.isPlaying,
                onPlaySongs = onPlaySongs,
                onTogglePlayPause = onTogglePlayPause,
                onCreatePlaylist = onCreatePlaylistWithSongs,
                playlists = playlists,
                onAddSongsToPlaylist = onAddSongsToPlaylist,
                onPlayNext = onPlayNext,
                onAddToQueue = onAddToQueue,
                canPlayNext = !queue.shuffleEnabled && !queue.repeatOneEnabled,
                onRequestAudioPermission = onRequestAudioPermission,
                onOpenAppSettings = onOpenAppSettings,
                onRescan = onRescan,
                onBack = {
                    selectedCategory = null
                    screen = AppScreen.HOME
                },
            )
            AppScreen.NOW_PLAYING -> NowPlayingScreen(
                playback = playback,
                onBack = { screen = nowPlayingReturnScreen },
                onTogglePlayPause = onTogglePlayPause,
                onSkipNext = onSkipNext,
                onSkipPrevious = onSkipPrevious,
                onSeek = onSeek,
                onRetryPlayback = onRetryPlayback,
                onRescan = onRescan,
                onOpenAppSettings = onOpenAppSettings,
                onSpeedChange = onSongSpeedChange,
                onRememberSpeedChange = onRememberSongSpeedChange,
                onToggleShuffle = onToggleShuffle,
                onCycleRepeat = onCycleRepeat,
                onUseDefaultSpeed = onUseDefaultSpeed,
                onOpenQueue = { screen = AppScreen.QUEUE },
                onSetSleepTimer = onSetSleepTimer,
                onCancelSleepTimer = onCancelSleepTimer,
            )
            AppScreen.QUEUE -> QueueScreen(
                queue = queue,
                onBack = { screen = AppScreen.NOW_PLAYING },
                onPlay = onPlayQueueItem,
                onRemove = onRemoveQueueItem,
                onClearUpcoming = onClearUpcomingQueue,
                onMove = onMoveQueueItem,
                onSaveAsPlaylist = onSaveQueueAsPlaylist,
            )
            AppScreen.PLAYLIST -> {
                val playlist = requireNotNull(selectedPlaylist).let { selected ->
                    playlists.firstOrNull { it.id == selected.id } ?: selected
                }
                val detail = playlistDetail.takeIf { it.playlistId == playlist.id }
                    ?: PlaylistDetailState(playlistId = playlist.id, isLoading = true)
                PlaylistScreen(
                    playlist = playlist,
                    detail = detail,
                    library = library,
                    playlists = playlists,
                    hasAudioPermission = hasAudioPermission,
                    currentSongUri = playback.currentSongUri,
                    isPlaying = playback.isPlaying,
                    onPlaySongs = onPlaySongs,
                    onTogglePlayPause = onTogglePlayPause,
                    onAddSongs = { songs, onResult -> onAddSongsToPlaylist(playlist.id, songs, onResult) },
                    onAddSongsToPlaylist = onAddSongsToPlaylist,
                    onRemoveSong = { song -> onRemoveSongFromPlaylist(playlist.id, song) },
                    onPlayNext = onPlayNext,
                    onAddToQueue = onAddToQueue,
                    canPlayNext = !queue.shuffleEnabled && !queue.repeatOneEnabled,
                    onRescan = onRescan,
                    onRetry = { onSelectPlaylist(playlist.id) },
                    onBack = { screen = AppScreen.PLAYLISTS },
                )
            }
            AppScreen.PLAYLISTS -> PlaylistsScreen(
                playlists = playlists,
                onCreate = onCreatePlaylist,
                onRename = onRenamePlaylist,
                onDelete = onDeletePlaylist,
                onReorder = onReorderPlaylists,
                onOpen = { playlist ->
                    selectedPlaylist = playlist
                    onSelectPlaylist(playlist.id)
                    screen = AppScreen.PLAYLIST
                },
                onBack = { screen = AppScreen.HOME },
            )
            }
        }
        if (showMiniNowPlaying) {
            MiniNowPlaying(
                playback = playback,
                onClick = {
                    nowPlayingReturnScreen = screen
                    screen = AppScreen.NOW_PLAYING
                },
                onTogglePlayPause = onTogglePlayPause,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeScreen(
    onOpenSettings: () -> Unit,
    onOpenCategory: (LibraryCategory) -> Unit,
    hasAudioPermission: Boolean,
    isAudioPermissionPermanentlyDenied: Boolean,
    library: MusicLibraryState,
    playback: PlaybackState,
    onRequestAudioPermission: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onRescan: () -> Unit,
    onRetryPlayback: () -> Unit,
    onSkipPlaybackError: () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("mini音樂播放器", fontWeight = FontWeight.ExtraBold)
                        Text(
                            "我的音樂庫",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.semantics { contentDescription = "設定" },
                    ) {
                        Icon(Icons.Default.Settings, contentDescription = null)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { padding ->
        LibraryContent(
                onOpenCategory = onOpenCategory,
                hasAudioPermission = hasAudioPermission,
                isAudioPermissionPermanentlyDenied = isAudioPermissionPermanentlyDenied,
                library = library,
                playback = playback,
                onRequestAudioPermission = onRequestAudioPermission,
                onOpenAppSettings = onOpenAppSettings,
                onRescan = onRescan,
                onRetryPlayback = onRetryPlayback,
                onSkipPlaybackError = onSkipPlaybackError,
                modifier = Modifier.padding(padding),
            )
    }
}

@Composable
private fun LibraryContent(
    onOpenCategory: (LibraryCategory) -> Unit,
    hasAudioPermission: Boolean,
    isAudioPermissionPermanentlyDenied: Boolean,
    library: MusicLibraryState,
    playback: PlaybackState,
    onRequestAudioPermission: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onRescan: () -> Unit,
    onRetryPlayback: () -> Unit,
    onSkipPlaybackError: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (hasAudioPermission) {
                    Text(
                        if (library.isLoading) "正在掃描…" else "共 ${library.songs.size} 首歌曲",
                        modifier = Modifier.weight(1f),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Spacer(Modifier.weight(1f))
                }
                if (hasAudioPermission) {
                    IconButton(onClick = onRescan, enabled = !library.isLoading) {
                        Icon(Icons.Default.Sync, contentDescription = "重新掃描")
                    }
                }
            }
        }
        if (!hasAudioPermission) {
            item {
                PermissionCard(
                    permanentlyDenied = isAudioPermissionPermanentlyDenied,
                    onRequestPermission = onRequestAudioPermission,
                    onOpenAppSettings = onOpenAppSettings,
                )
            }
        }
        library.error?.let { error ->
            item { ErrorCard(message = error, actionLabel = "重新掃描", onAction = onRescan) }
        }
        if (playback.phase == PlaybackPhase.ERROR) {
            item {
                PlaybackErrorCard(
                    playback = playback,
                    onRetry = onRetryPlayback,
                    onSkip = onSkipPlaybackError,
                    onRescan = onRescan,
                    onOpenAppSettings = onOpenAppSettings,
                )
            }
        }
        items(categories) { category ->
            CategoryCard(category = category, onClick = { onOpenCategory(category) })
        }
    }
}

@Composable
private fun PermissionCard(
    permanentlyDenied: Boolean,
    onRequestPermission: () -> Unit,
    onOpenAppSettings: () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        shape = RoundedCornerShape(22.dp),
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("允許讀取音樂", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                if (permanentlyDenied) "音樂存取權限已被拒絕，請前往系統設定允許權限。"
                else "授權後即可顯示並播放手機下載資料夾及 SD 卡中的音樂檔案。",
            )
            Button(onClick = if (permanentlyDenied) onOpenAppSettings else onRequestPermission) {
                Text(if (permanentlyDenied) "開啟 App 設定" else "允許音樂存取")
            }
        }
    }
}

@Composable
private fun CategoryCard(category: LibraryCategory, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(22.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Box(
                modifier = Modifier.size(48.dp).clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(category.icon, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(category.title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                Text(category.subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CategoryScreen(
    category: LibraryCategory,
    songs: List<Song>,
    isLoading: Boolean,
    error: String?,
    hasAudioPermission: Boolean,
    isAudioPermissionPermanentlyDenied: Boolean,
    currentSongUri: String?,
    isPlaying: Boolean,
    onPlaySongs: (List<Song>, Int) -> Unit,
    onTogglePlayPause: () -> Unit,
    onCreatePlaylist: (String, List<Song>, (Boolean) -> Unit) -> Unit,
    playlists: List<PlaylistSummary>,
    onAddSongsToPlaylist: (Long, List<Song>, (Int) -> Unit) -> Unit,
    onPlayNext: (Song) -> Unit,
    onAddToQueue: (Song) -> Unit,
    canPlayNext: Boolean,
    onRequestAudioPermission: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onRescan: () -> Unit,
    onBack: () -> Unit,
) {
    var selectedGroup by remember(category) { mutableStateOf<String?>(null) }
    var query by remember(category, selectedGroup) { mutableStateOf("") }
    var sort by remember(category, selectedGroup) { mutableStateOf(SongSort.TITLE) }
    var showPlaylistDialog by remember(category, selectedGroup) { mutableStateOf(false) }
    var playlistName by remember(category, selectedGroup) { mutableStateOf("") }
    var playlistNameError by remember(category, selectedGroup) { mutableStateOf(false) }
    var isCreatingPlaylist by remember(category, selectedGroup) { mutableStateOf(false) }
    var songToAddToPlaylist by remember(category, selectedGroup) { mutableStateOf<Song?>(null) }
    val context = LocalContext.current
    val categorySongs = selectedGroup?.let { group ->
        songs.filter { category.groupName(it) == group }
    } ?: songs
    val sortedCategorySongs = categorySongs.let { groupSongs ->
        when (sort) {
            SongSort.TITLE -> groupSongs.sortedBy { it.title.lowercase() }
            SongSort.ARTIST -> groupSongs.sortedBy { it.artist.lowercase() }
            SongSort.NEWEST -> groupSongs.sortedByDescending { it.dateAddedSeconds }
        }
    }
    val visibleSongs = sortedCategorySongs.filter { song ->
        query.isBlank() || listOf(song.title, song.artist, song.album).any { it.contains(query, ignoreCase = true) }
    }
    val showingSongs = category.title == "曲目" || selectedGroup != null

    if (showPlaylistDialog) {
        AlertDialog(
            onDismissRequest = { if (!isCreatingPlaylist) showPlaylistDialog = false },
            title = { Text("建立播放清單") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = playlistName,
                        onValueChange = {
                            playlistName = it
                            playlistNameError = false
                        },
                        label = { Text("名稱") },
                        singleLine = true,
                        isError = playlistNameError,
                        supportingText = {
                            if (playlistNameError) Text("播放清單名稱已存在或無法建立")
                        },
                    )
                    Text("將加入 ${sortedCategorySongs.size} 首歌曲")
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        isCreatingPlaylist = true
                        onCreatePlaylist(playlistName, sortedCategorySongs) { created ->
                            isCreatingPlaylist = false
                            if (created) showPlaylistDialog = false else playlistNameError = true
                        }
                    },
                    enabled = playlistName.isNotBlank() && !isCreatingPlaylist,
                ) { Text("建立") }
            },
            dismissButton = {
                TextButton(
                    onClick = { showPlaylistDialog = false },
                    enabled = !isCreatingPlaylist,
                ) { Text("取消") }
            },
        )
    }

    songToAddToPlaylist?.let { song ->
        AddToPlaylistDialog(
            songTitle = song.title,
            playlists = playlists,
            emptyMessage = "尚未建立播放清單，請先建立播放清單。",
            onDismiss = { songToAddToPlaylist = null },
            onSelectPlaylist = { targetPlaylist ->
                songToAddToPlaylist = null
                onAddSongsToPlaylist(targetPlaylist.id, listOf(song)) { added ->
                    val message = when {
                        added > 0 -> "已加入「${targetPlaylist.name}」"
                        added == 0 -> "歌曲已在「${targetPlaylist.name}」中"
                        else -> "無法加入播放清單，請稍後重試"
                    }
                    Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                }
            },
        )
    }

    BackHandler(enabled = selectedGroup != null) { selectedGroup = null }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(selectedGroup ?: category.title, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { if (selectedGroup != null) selectedGroup = null else onBack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    if (selectedGroup != null) {
                        IconButton(onClick = {
                            playlistName = selectedGroup.orEmpty()
                            playlistNameError = false
                            showPlaylistDialog = true
                        }) {
                            Icon(Icons.AutoMirrored.Filled.PlaylistAdd, contentDescription = "建立播放清單")
                        }
                    }
                    if (showingSongs && visibleSongs.isNotEmpty()) {
                        PlayAllButton(onClick = { onPlaySongs(visibleSongs, 0) })
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { padding ->
        if (!hasAudioPermission) {
            ErrorState(
                title = "需要音樂存取權限",
                message = if (isAudioPermissionPermanentlyDenied) {
                    "音樂存取權限已被拒絕，請前往系統設定允許權限。"
                } else {
                    "允許權限後，才能瀏覽與播放裝置上的音樂。"
                },
                actionLabel = if (isAudioPermissionPermanentlyDenied) "開啟 App 設定" else "允許音樂存取",
                onAction = if (isAudioPermissionPermanentlyDenied) onOpenAppSettings else onRequestAudioPermission,
                modifier = Modifier.padding(padding),
            )
        } else if (isLoading) {
            Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else if (error != null && songs.isEmpty()) {
            ErrorState(
                title = "無法載入音樂庫",
                message = error,
                actionLabel = "重新掃描",
                onAction = onRescan,
                modifier = Modifier.padding(padding),
            )
        } else if (songs.isEmpty()) {
            EmptyCategory(category = category, onRescan = onRescan, modifier = Modifier.padding(padding))
        } else if (showingSongs) {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            label = { Text("搜尋歌曲") },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                            trailingIcon = if (query.isNotEmpty()) {
                                {
                                    IconButton(onClick = { query = "" }) {
                                        Icon(Icons.Default.Close, contentDescription = "清除搜尋")
                                    }
                                }
                            } else {
                                null
                            },
                        )
                        Box(modifier = Modifier.padding(start = 6.dp)) {
                            SortMenu(sort = sort, onSortChange = { sort = it })
                        }
                    }
                }
                item {
                    Text(
                        "${visibleSongs.size} 首歌曲 · ${sort.label()}",
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (visibleSongs.isEmpty()) {
                    item {
                        SearchEmptyState(query = query, onClear = { query = "" })
                    }
                }
                items(visibleSongs, key = { it.uri.toString() }) { song ->
                    val isCurrent = currentSongUri == song.uri.toString()
                    SongRow(
                        song = song,
                        isCurrent = isCurrent,
                        isPlaying = isPlaying,
                        onClick = {
                            if (isCurrent) onTogglePlayPause()
                            else onPlaySongs(visibleSongs, visibleSongs.indexOf(song))
                        },
                        trailingContent = {
                            QueueSongMenu(
                                songTitle = song.title,
                                canPlayNext = canPlayNext,
                                onPlayNext = { onPlayNext(song) },
                                onAddToQueue = { onAddToQueue(song) },
                                onAddToPlaylist = { songToAddToPlaylist = song },
                            )
                        },
                    )
                }
            }
        } else {
            val groups = songs.groupBy(category::groupName).toSortedMap(String.CASE_INSENSITIVE_ORDER)
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(groups.entries.toList(), key = { it.key }) { (name, groupSongs) ->
                    Card(
                        onClick = { selectedGroup = name },
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        shape = RoundedCornerShape(18.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(category.icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Column(modifier = Modifier.padding(start = 14.dp)) {
                                Text(name, fontWeight = FontWeight.Bold)
                                Text("${groupSongs.size} 首歌曲", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyCategory(category: LibraryCategory, onRescan: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier.size(88.dp).clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                category.icon,
                contentDescription = null,
                modifier = Modifier.size(44.dp),
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
        Spacer(Modifier.height(20.dp))
        Text("尚未找到${category.title}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text("請確認已授權音樂存取，並重新掃描音樂庫。", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(12.dp))
        Button(onClick = onRescan) { Text("重新掃描") }
    }
}

@Composable
private fun EmptyState(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            Icons.Default.MusicNote,
            contentDescription = null,
            modifier = Modifier.size(64.dp),
            tint = MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.height(16.dp))
        Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text(message, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(16.dp))
            Button(onClick = onAction) { Text(actionLabel) }
        }
    }
}

@Composable
private fun SearchEmptyState(query: String, onClear: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 36.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("找不到符合「$query」的歌曲", fontWeight = FontWeight.Bold)
        Text("請嘗試其他關鍵字，或清除搜尋條件。", color = MaterialTheme.colorScheme.onSurfaceVariant)
        TextButton(onClick = onClear) { Text("清除搜尋") }
    }
}

@Composable
private fun ErrorState(
    title: String,
    message: String,
    actionLabel: String,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text(message, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(16.dp))
        Button(onClick = onAction) { Text(actionLabel) }
    }
}

@Composable
private fun ErrorCard(
    message: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    secondaryActionLabel: String? = null,
    onSecondaryAction: (() -> Unit)? = null,
) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(message, modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onErrorContainer)
            if (actionLabel != null && onAction != null) {
                TextButton(onClick = onAction) { Text(actionLabel) }
            }
            if (secondaryActionLabel != null && onSecondaryAction != null) {
                TextButton(onClick = onSecondaryAction) { Text(secondaryActionLabel) }
            }
        }
    }
}

@Composable
private fun PlaybackErrorCard(
    playback: PlaybackState,
    onRetry: () -> Unit,
    onSkip: () -> Unit,
    onRescan: () -> Unit,
    onOpenAppSettings: () -> Unit,
) {
    val failure = playback.failure
    when (failure?.category) {
        PlaybackErrorCategory.MISSING_FILE -> ErrorCard(
            message = failure.message(),
            actionLabel = "重新掃描",
            onAction = onRescan,
            secondaryActionLabel = "跳過".takeIf { playback.hasNext },
            onSecondaryAction = onSkip.takeIf { playback.hasNext },
        )
        PlaybackErrorCategory.PERMISSION -> ErrorCard(
            message = failure.message(),
            actionLabel = "開啟設定",
            onAction = onOpenAppSettings,
        )
        PlaybackErrorCategory.DECODER -> ErrorCard(
            message = failure.message(),
            actionLabel = if (playback.hasNext) "跳過" else "重試",
            onAction = if (playback.hasNext) onSkip else onRetry,
        )
        PlaybackErrorCategory.IO -> ErrorCard(
            message = failure.message(),
            actionLabel = "重試",
            onAction = onRetry,
            secondaryActionLabel = "跳過".takeIf { playback.hasNext },
            onSecondaryAction = onSkip.takeIf { playback.hasNext },
        )
        else -> ErrorCard(
            message = playback.connectionError ?: failure?.message() ?: "播放發生未知錯誤。",
            actionLabel = "重試",
            onAction = onRetry,
        )
    }
}

private fun PlaybackFailure.message(): String = when (category) {
    PlaybackErrorCategory.MISSING_FILE -> "找不到音樂檔案，檔案可能已移除或儲存裝置未掛載。"
    PlaybackErrorCategory.PERMISSION -> "沒有權限讀取此音樂檔案，請檢查系統設定。"
    PlaybackErrorCategory.DECODER -> "音訊格式不受支援，或檔案內容已損壞。"
    PlaybackErrorCategory.IO -> "讀取音樂檔案時發生 I/O 問題，請確認儲存裝置可用。"
    PlaybackErrorCategory.UNKNOWN -> "播放發生未知錯誤。"
}

@Composable
private fun SortMenu(sort: SongSort, onSortChange: (SongSort) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    IconButton(onClick = { expanded = true }) {
        Icon(Icons.Default.SortByAlpha, contentDescription = "排序：${sort.label()}")
    }
    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
        SongSort.entries.forEach { option ->
            DropdownMenuItem(
                text = { Text(option.label()) },
                onClick = {
                    onSortChange(option)
                    expanded = false
                },
                trailingIcon = {
                    if (option == sort) Icon(Icons.Default.Check, contentDescription = "已選取")
                },
            )
        }
    }
}

@Composable
private fun SongRow(
    song: Song,
    isCurrent: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    trailingContent: (@Composable () -> Unit)? = null,
) {
    Surface(
        onClick = onClick,
        color = if (isCurrent) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier.size(48.dp).clip(RoundedCornerShape(13.dp))
                    .background(if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    if (isCurrent && isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = null,
                    tint = if (isCurrent) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(song.title, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(song.artist, maxLines = 1, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(formatDuration(song.durationMs), style = MaterialTheme.typography.labelMedium)
            trailingContent?.invoke()
        }
    }
}

@Composable
private fun EmptyPlaylists(onCreate: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            Icons.AutoMirrored.Filled.PlaylistPlay,
            contentDescription = null,
            modifier = Modifier.size(72.dp),
            tint = MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.height(16.dp))
        Text("建立你的第一個播放清單", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text("加入喜愛的歌曲，隨時播放", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(16.dp))
        Button(onClick = onCreate) { Text("建立播放清單") }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlaylistsScreen(
    playlists: List<PlaylistSummary>,
    onCreate: (String) -> Unit,
    onRename: (Long, String) -> Unit,
    onDelete: (Long) -> Unit,
    onReorder: (List<Long>) -> Unit,
    onOpen: (PlaylistSummary) -> Unit,
    onBack: () -> Unit,
) {
    var createRequest by remember { mutableIntStateOf(0) }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("播放清單", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    IconButton(onClick = { createRequest++ }) {
                        Icon(Icons.Default.Add, contentDescription = "建立播放清單")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { padding ->
        PlaylistsContent(
            playlists = playlists,
            onCreate = onCreate,
            onRename = onRename,
            onDelete = onDelete,
            onReorder = onReorder,
            onOpen = onOpen,
            createRequest = createRequest,
            modifier = Modifier.padding(padding),
        )
    }
}

@Composable
private fun PlaylistsContent(
    playlists: List<PlaylistSummary>,
    onCreate: (String) -> Unit,
    onRename: (Long, String) -> Unit,
    onDelete: (Long) -> Unit,
    onReorder: (List<Long>) -> Unit,
    onOpen: (PlaylistSummary) -> Unit,
    createRequest: Int,
    modifier: Modifier = Modifier,
) {
    var editing by remember { mutableStateOf<PlaylistSummary?>(null) }
    var deleting by remember { mutableStateOf<PlaylistSummary?>(null) }
    var showDialog by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var displayedPlaylists by remember { mutableStateOf(playlists) }
    var draggedId by remember { mutableStateOf<Long?>(null) }
    var draggedOffset by remember { mutableFloatStateOf(0f) }
    var dragStartOrder by remember { mutableStateOf<List<Long>>(emptyList()) }
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    val edgeThreshold = with(LocalDensity.current) { 72.dp.toPx() }

    LaunchedEffect(playlists) {
        if (draggedId == null) {
            val displayedIds = displayedPlaylists.map { it.id }
            val incomingById = playlists.associateBy { it.id }
            displayedPlaylists = if (displayedIds.toSet() == incomingById.keys) {
                displayedIds.mapNotNull(incomingById::get)
            } else {
                playlists
            }
        }
    }

    LaunchedEffect(createRequest) {
        if (createRequest > 0) {
            editing = null
            name = ""
            showDialog = true
        }
    }

    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text(if (editing == null) "建立播放清單" else "重新命名") },
            text = {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("名稱") }, singleLine = true)
            },
            confirmButton = {
                TextButton(onClick = {
                    editing?.let { onRename(it.id, name) } ?: onCreate(name)
                    showDialog = false
                }, enabled = name.isNotBlank()) { Text("儲存") }
            },
            dismissButton = { TextButton(onClick = { showDialog = false }) { Text("取消") } },
        )
    }

    deleting?.let { playlist ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("刪除播放清單") },
            text = { Text("確定要刪除「${playlist.name}」嗎？") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDelete(playlist.id)
                        deleting = null
                    },
                ) {
                    Text("刪除", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleting = null }) { Text("取消") }
            },
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        state = listState,
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (displayedPlaylists.isEmpty()) {
            item {
                EmptyPlaylists(onCreate = {
                    editing = null
                    name = ""
                    showDialog = true
                })
            }
        }
        items(displayedPlaylists, key = { it.id }) { playlist ->
            val isDragged = draggedId == playlist.id
            Card(
                onClick = { onOpen(playlist) },
                modifier = Modifier
                    .animateItem()
                    .zIndex(if (isDragged) 1f else 0f)
                    .graphicsLayer { translationY = if (isDragged) draggedOffset else 0f }
                    .pointerInput(playlist.id) {
                        detectDragGesturesAfterLongPress(
                            onDragStart = {
                                draggedId = playlist.id
                                draggedOffset = 0f
                                dragStartOrder = displayedPlaylists.map { it.id }
                            },
                            onDragCancel = {
                                val byId = displayedPlaylists.associateBy { it.id }
                                displayedPlaylists = dragStartOrder.mapNotNull(byId::get)
                                draggedId = null
                                draggedOffset = 0f
                            },
                            onDragEnd = {
                                val newOrder = displayedPlaylists.map { it.id }
                                draggedId = null
                                draggedOffset = 0f
                                if (newOrder != dragStartOrder) onReorder(newOrder)
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                draggedOffset += dragAmount.y

                                val layoutInfo = listState.layoutInfo
                                val draggedItem = layoutInfo.visibleItemsInfo.firstOrNull { it.key == playlist.id }
                                    ?: return@detectDragGesturesAfterLongPress
                                val draggedCenter = draggedItem.offset + draggedItem.size / 2 + draggedOffset
                                val targetItem = layoutInfo.visibleItemsInfo.firstOrNull { item ->
                                    item.key != playlist.id &&
                                        draggedCenter >= item.offset && draggedCenter <= item.offset + item.size
                                }
                                if (targetItem != null) {
                                    val fromIndex = displayedPlaylists.indexOfFirst { it.id == playlist.id }
                                    val targetId = targetItem.key as? Long
                                    val toIndex = displayedPlaylists.indexOfFirst { it.id == targetId }
                                    if (fromIndex >= 0 && toIndex >= 0 && fromIndex != toIndex) {
                                        displayedPlaylists = displayedPlaylists.toMutableList().apply {
                                            add(toIndex, removeAt(fromIndex))
                                        }
                                        draggedOffset += draggedItem.offset - targetItem.offset
                                    }
                                }

                                val scrollAmount = when {
                                    draggedCenter < layoutInfo.viewportStartOffset + edgeThreshold -> -24f
                                    draggedCenter > layoutInfo.viewportEndOffset - edgeThreshold -> 24f
                                    else -> 0f
                                }
                                if (scrollAmount != 0f) coroutineScope.launch { listState.scrollBy(scrollAmount) }
                            },
                        )
                    },
                shape = RoundedCornerShape(18.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = if (isDragged) 8.dp else 1.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.AutoMirrored.Filled.PlaylistPlay, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Column(modifier = Modifier.weight(1f).padding(start = 12.dp)) {
                        Text(playlist.name, fontWeight = FontWeight.Bold)
                        Text("${playlist.songCount} 首歌曲", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    PlaylistActionsMenu(
                        playlistName = playlist.name,
                        onRename = {
                            editing = playlist
                            name = playlist.name
                            showDialog = true
                        },
                        onDelete = { deleting = playlist },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlaylistScreen(
    playlist: PlaylistSummary,
    detail: PlaylistDetailState,
    library: MusicLibraryState,
    playlists: List<PlaylistSummary>,
    hasAudioPermission: Boolean,
    currentSongUri: String?,
    isPlaying: Boolean,
    onPlaySongs: (List<Song>, Int) -> Unit,
    onTogglePlayPause: () -> Unit,
    onAddSongs: (List<Song>, (Int) -> Unit) -> Unit,
    onAddSongsToPlaylist: (Long, List<Song>, (Int) -> Unit) -> Unit,
    onRemoveSong: (Song) -> Unit,
    onPlayNext: (Song) -> Unit,
    onAddToQueue: (Song) -> Unit,
    canPlayNext: Boolean,
    onRescan: () -> Unit,
    onRetry: () -> Unit,
    onBack: () -> Unit,
) {
    var addingSongs by remember { mutableStateOf(false) }
    var query by remember(playlist.id) { mutableStateOf("") }
    var sort by remember(playlist.id) { mutableStateOf(SongSort.TITLE) }
    var selectedUris by remember(playlist.id) { mutableStateOf<Set<String>>(emptySet()) }
    var isAdding by remember(playlist.id) { mutableStateOf(false) }
    var addError by remember(playlist.id) { mutableStateOf<String?>(null) }
    var songToAddToPlaylist by remember(playlist.id) { mutableStateOf<Song?>(null) }
    val context = LocalContext.current
    val otherPlaylists = playlists.filter { it.id != playlist.id }
    val songs = detail.songs
    val allSongs = library.songs
    val existingUris = songs.mapTo(HashSet()) { it.uri.toString() }
    val candidates = allSongs.filterNot { it.uri.toString() in existingUris }
    val visibleCandidates = candidates.filter { song ->
        query.isBlank() || listOf(song.title, song.artist, song.album).any { it.contains(query, ignoreCase = true) }
    }.let { filtered ->
        when (sort) {
            SongSort.TITLE -> filtered.sortedBy { it.title.lowercase() }
            SongSort.ARTIST -> filtered.sortedBy { it.artist.lowercase() }
            SongSort.NEWEST -> filtered.sortedByDescending { it.dateAddedSeconds }
        }
    }
    val closeAddMode = {
        addingSongs = false
        query = ""
        selectedUris = emptySet()
        addError = null
    }

    songToAddToPlaylist?.let { song ->
        AddToPlaylistDialog(
            songTitle = song.title,
            playlists = otherPlaylists,
            emptyMessage = "沒有其他播放清單，請先建立播放清單。",
            onDismiss = { songToAddToPlaylist = null },
            onSelectPlaylist = { targetPlaylist ->
                songToAddToPlaylist = null
                onAddSongsToPlaylist(targetPlaylist.id, listOf(song)) { added ->
                    val message = when {
                        added > 0 -> "已加入「${targetPlaylist.name}」"
                        added == 0 -> "歌曲已在「${targetPlaylist.name}」中"
                        else -> "無法加入播放清單，請稍後重試"
                    }
                    Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                }
            },
        )
    }

    BackHandler(enabled = addingSongs) {
        if (!isAdding) closeAddMode()
    }
    Scaffold(topBar = {
        TopAppBar(
            title = { Text(if (addingSongs) "加入歌曲" else playlist.name, fontWeight = FontWeight.Bold) },
            navigationIcon = {
                IconButton(onClick = { if (addingSongs) closeAddMode() else onBack() }, enabled = !isAdding) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                }
            },
            actions = {
                if (addingSongs) {
                    TextButton(
                        onClick = {
                            isAdding = true
                            addError = null
                            val selectedSongs = candidates.filter { it.uri.toString() in selectedUris }
                            onAddSongs(selectedSongs) { added ->
                                isAdding = false
                                if (added >= 0) closeAddMode() else addError = "無法加入歌曲，請稍後重試。"
                            }
                        },
                        enabled = selectedUris.isNotEmpty() && !isAdding,
                    ) {
                        Text("加入 ${selectedUris.size} 首")
                    }
                } else {
                    PlayAllButton(onClick = { onPlaySongs(songs, 0) }, enabled = songs.isNotEmpty())
                    IconButton(onClick = {
                        addingSongs = true
                        query = ""
                        selectedUris = emptySet()
                        addError = null
                    }) {
                        Icon(Icons.Default.Add, contentDescription = "加入歌曲")
                    }
                }
            },
        )
    }) { padding ->
        when {
            detail.isLoading -> {
                Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            detail.error != null -> ErrorState(
                title = "無法載入播放清單",
                message = detail.error,
                actionLabel = "重試",
                onAction = onRetry,
                modifier = Modifier.padding(padding),
            )
            !hasAudioPermission -> ErrorState(
                title = "需要音樂存取權限",
                message = "播放清單會保留，但需要允許權限才能顯示其中的歌曲。",
                actionLabel = "返回",
                onAction = onBack,
                modifier = Modifier.padding(padding),
            )
            library.isLoading && songs.isEmpty() -> {
                Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            library.error != null && songs.isEmpty() -> ErrorState(
                title = "無法載入音樂庫",
                message = library.error,
                actionLabel = "重新掃描",
                onAction = onRescan,
                modifier = Modifier.padding(padding),
            )
            addingSongs -> {
                when {
                    !hasAudioPermission -> ErrorState(
                        title = "需要音樂存取權限",
                        message = "允許權限後，才能顯示可加入播放清單的歌曲。",
                        actionLabel = "返回",
                        onAction = { closeAddMode() },
                        modifier = Modifier.padding(padding),
                    )
                    library.isLoading && allSongs.isEmpty() -> {
                        Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                    library.error != null && allSongs.isEmpty() -> ErrorState(
                        title = "無法載入音樂庫",
                        message = library.error,
                        actionLabel = "重新掃描",
                        onAction = onRescan,
                        modifier = Modifier.padding(padding),
                    )
                    allSongs.isEmpty() -> ErrorState(
                        title = "音樂庫沒有歌曲",
                        message = "請確認音樂存取權限，然後重新掃描音樂庫。",
                        actionLabel = "重新掃描",
                        onAction = onRescan,
                        modifier = Modifier.padding(padding),
                    )
                    candidates.isEmpty() -> EmptyState(
                        title = "所有歌曲都已加入",
                        message = "這個播放清單已包含音樂庫中的所有歌曲。",
                        modifier = Modifier.padding(padding),
                    )
                    else -> LazyColumn(modifier = Modifier.fillMaxSize().padding(padding)) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                OutlinedTextField(
                                    value = query,
                                    onValueChange = { query = it },
                                    modifier = Modifier.weight(1f),
                                    singleLine = true,
                                    label = { Text("搜尋歌曲") },
                                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                                    trailingIcon = if (query.isNotEmpty()) {
                                        {
                                            IconButton(onClick = { query = "" }) {
                                                Icon(Icons.Default.Close, contentDescription = "清除搜尋")
                                            }
                                        }
                                    } else null,
                                )
                                Box(modifier = Modifier.padding(start = 6.dp)) {
                                    SortMenu(sort = sort, onSortChange = { sort = it })
                                }
                            }
                        }
                        item {
                            Text(
                                "已選 ${selectedUris.size} 首 · ${sort.label()}",
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        addError?.let { message -> item { ErrorCard(message = message) } }
                        if (visibleCandidates.isEmpty()) {
                            item { SearchEmptyState(query = query, onClear = { query = "" }) }
                        }
                        items(visibleCandidates, key = { it.uri.toString() }) { song ->
                            val uri = song.uri.toString()
                            val selected = uri in selectedUris
                            val toggle = {
                                selectedUris = if (selected) selectedUris - uri else selectedUris + uri
                            }
                            SongRow(
                                song = song,
                                isCurrent = false,
                                isPlaying = false,
                                onClick = toggle,
                                trailingContent = {
                                    Checkbox(checked = selected, onCheckedChange = { toggle() })
                                },
                            )
                        }
                    }
                }
            }
            songs.isEmpty() -> EmptyState(
                title = "這個播放清單還沒有歌曲",
                message = "加入音樂庫中的歌曲，開始建立你的播放清單。",
                actionLabel = "加入歌曲",
                onAction = { addingSongs = true },
                modifier = Modifier.padding(padding),
            )
            else -> {
            LazyColumn(modifier = Modifier.fillMaxSize().padding(padding)) {
                items(songs, key = { it.uri.toString() }) { song ->
                    val isCurrent = currentSongUri == song.uri.toString()
                    SongRow(
                        song = song,
                        isCurrent = isCurrent,
                        isPlaying = isPlaying,
                        onClick = {
                            if (isCurrent) onTogglePlayPause()
                            else onPlaySongs(songs, songs.indexOf(song))
                        },
                        trailingContent = {
                            PlaylistSongMenu(
                                songTitle = song.title,
                                canPlayNext = canPlayNext,
                                onPlayNext = { onPlayNext(song) },
                                onAddToQueue = { onAddToQueue(song) },
                                onRemove = { onRemoveSong(song) },
                                onAddToPlaylist = { songToAddToPlaylist = song },
                            )
                        },
                    )
                }
            }
            }
        }
    }
}

@Composable
private fun QueueSongMenu(
    songTitle: String,
    canPlayNext: Boolean,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onAddToPlaylist: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(Icons.Default.MoreVert, contentDescription = "「$songTitle」的佇列選項")
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            QueueMenuItems(
                canPlayNext = canPlayNext,
                onPlayNext = {
                    expanded = false
                    onPlayNext()
                },
                onAddToQueue = {
                    expanded = false
                    onAddToQueue()
                },
            )
            DropdownMenuItem(
                text = { Text("加入播放清單") },
                onClick = {
                    expanded = false
                    onAddToPlaylist()
                },
                leadingIcon = { Icon(Icons.AutoMirrored.Filled.PlaylistAdd, contentDescription = null) },
            )
        }
    }
}

@Composable
private fun QueueMenuItems(
    canPlayNext: Boolean,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
) {
    DropdownMenuItem(
        text = { Text("下一首播放") },
        onClick = onPlayNext,
        enabled = canPlayNext,
        leadingIcon = { Icon(Icons.Default.SkipNext, contentDescription = null) },
    )
    DropdownMenuItem(
        text = { Text("加入播放佇列") },
        onClick = onAddToQueue,
        leadingIcon = { Icon(Icons.AutoMirrored.Filled.QueueMusic, contentDescription = null) },
    )
}

@Composable
private fun PlaylistSongMenu(
    songTitle: String,
    canPlayNext: Boolean,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onRemove: () -> Unit,
    onAddToPlaylist: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(Icons.Default.MoreVert, contentDescription = "「$songTitle」的更多選項")
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            QueueMenuItems(
                canPlayNext = canPlayNext,
                onPlayNext = {
                    expanded = false
                    onPlayNext()
                },
                onAddToQueue = {
                    expanded = false
                    onAddToQueue()
                },
            )
            DropdownMenuItem(
                text = { Text("從播放清單移除") },
                onClick = {
                    expanded = false
                    onRemove()
                },
                leadingIcon = {
                    Icon(Icons.Default.RemoveCircleOutline, contentDescription = null)
                },
            )
            DropdownMenuItem(
                text = { Text("加入播放清單") },
                onClick = {
                    expanded = false
                    onAddToPlaylist()
                },
                leadingIcon = {
                    Icon(Icons.AutoMirrored.Filled.PlaylistAdd, contentDescription = null)
                },
            )
        }
    }
}

@Composable
private fun AddToPlaylistDialog(
    songTitle: String,
    playlists: List<PlaylistSummary>,
    emptyMessage: String,
    onDismiss: () -> Unit,
    onSelectPlaylist: (PlaylistSummary) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("加入播放清單", fontWeight = FontWeight.Bold) },
        text = {
            if (playlists.isEmpty()) {
                Text(emptyMessage, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "選擇要加入「$songTitle」的播放清單",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                    LazyColumn(modifier = Modifier.heightIn(max = 320.dp)) {
                        items(playlists, key = { it.id }) { playlist ->
                            Surface(
                                onClick = { onSelectPlaylist(playlist) },
                                shape = RoundedCornerShape(12.dp),
                                color = Color.Transparent,
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.PlaylistPlay,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            playlist.name,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            "${playlist.songCount} 首歌曲",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        },
    )
}

@Composable
private fun PlaylistActionsMenu(
    playlistName: String,
    onRename: () -> Unit,
    onDelete: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(Icons.Default.MoreVert, contentDescription = "「$playlistName」的更多選項")
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text("重新命名") },
                onClick = {
                    expanded = false
                    onRename()
                },
                leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
            )
            DropdownMenuItem(
                text = { Text("刪除") },
                onClick = {
                    expanded = false
                    onDelete()
                },
                leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null) },
            )
        }
    }
}

@Composable
private fun PlayAllButton(
    onClick: () -> Unit,
    enabled: Boolean = true,
) {
    FilledIconButton(
        onClick = onClick,
        enabled = enabled,
        colors = IconButtonDefaults.filledIconButtonColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
    ) {
        Icon(Icons.Default.PlayArrow, contentDescription = "播放全部")
    }
}

@Composable
private fun MiniNowPlaying(
    playback: PlaybackState,
    onClick: () -> Unit,
    onTogglePlayPause: () -> Unit,
) {
    val canControl = playback.phase == PlaybackPhase.IDLE || playback.phase == PlaybackPhase.READY ||
        playback.phase == PlaybackPhase.BUFFERING || playback.phase == PlaybackPhase.ENDED
    var showBuffering by remember { mutableStateOf(false) }
    LaunchedEffect(playback.phase) {
        if (playback.phase == PlaybackPhase.BUFFERING) {
            delay(350)
            showBuffering = true
        } else {
            showBuffering = false
        }
    }
    Surface(
        onClick = onClick,
        enabled = playback.currentSongUri != null,
        modifier = Modifier.navigationBarsPadding(),
        color = MaterialTheme.colorScheme.surfaceVariant,
        tonalElevation = 3.dp,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 80.dp)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier.size(44.dp).clip(RoundedCornerShape(12.dp))
                    .background(
                        if (playback.artwork != null) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.primary,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (playback.artwork != null) {
                    Image(
                        bitmap = playback.artwork,
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit,
                    )
                } else {
                    Icon(Icons.Default.MusicNote, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary)
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(playback.title, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    when {
                        playback.phase == PlaybackPhase.CONNECTING -> "連線中"
                        showBuffering -> "緩衝中"
                        playback.phase == PlaybackPhase.ENDED -> "播放完畢"
                        playback.phase == PlaybackPhase.ERROR -> "播放錯誤"
                        else -> playback.artist
                    },
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                )
            }
            FilledIconButton(onClick = onTogglePlayPause, enabled = canControl) {
                if (showBuffering && playback.playWhenReady) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                } else {
                    val showsPause = playback.phase != PlaybackPhase.ENDED &&
                        (playback.isPlaying || playback.playWhenReady)
                    Icon(
                        if (showsPause) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = when {
                            showsPause -> "暫停"
                            playback.phase == PlaybackPhase.ENDED -> "重新播放佇列"
                            else -> "播放"
                        },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QueueScreen(
    queue: PlaybackQueueState,
    onBack: () -> Unit,
    onPlay: (String) -> Unit,
    onRemove: (String) -> Unit,
    onClearUpcoming: () -> Unit,
    onMove: (String, String) -> Unit,
    onSaveAsPlaylist: (String, (Boolean) -> Unit) -> Unit,
) {
    var showSaveDialog by remember { mutableStateOf(false) }
    var playlistName by remember { mutableStateOf("") }
    var saveError by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    var displayedUpcoming by remember { mutableStateOf(queue.upcoming) }
    var draggedId by remember { mutableStateOf<String?>(null) }
    var draggedOffset by remember { mutableFloatStateOf(0f) }
    var dragStartOrder by remember { mutableStateOf<List<QueueItem>>(emptyList()) }
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    val edgeThreshold = with(LocalDensity.current) { 72.dp.toPx() }

    LaunchedEffect(queue.upcoming, draggedId) {
        if (draggedId == null) {
            val displayedIds = displayedUpcoming.map { it.entryId }
            val incomingById = queue.upcoming.associateBy { it.entryId }
            displayedUpcoming = if (displayedIds.toSet() == incomingById.keys) {
                displayedIds.mapNotNull(incomingById::get)
            } else {
                queue.upcoming
            }
        }
    }

    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { if (!isSaving) showSaveDialog = false },
            title = { Text("將佇列儲存為播放清單") },
            text = {
                OutlinedTextField(
                    value = playlistName,
                    onValueChange = {
                        playlistName = it
                        saveError = false
                    },
                    label = { Text("播放清單名稱") },
                    singleLine = true,
                    isError = saveError,
                    supportingText = {
                        if (saveError) Text("名稱已存在或無法儲存")
                        else Text("重複歌曲會保留第一次出現的位置")
                    },
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        isSaving = true
                        onSaveAsPlaylist(playlistName) { saved ->
                            isSaving = false
                            if (saved) showSaveDialog = false else saveError = true
                        }
                    },
                    enabled = playlistName.isNotBlank() && !isSaving,
                ) { Text("儲存") }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }, enabled = !isSaving) { Text("取消") }
            },
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("播放佇列", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回現正播放")
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            playlistName = ""
                            saveError = false
                            showSaveDialog = true
                        },
                        enabled = !queue.isEmpty,
                    ) {
                        Icon(Icons.Default.Save, contentDescription = "儲存為播放清單")
                    }
                    IconButton(onClick = onClearUpcoming, enabled = queue.upcoming.isNotEmpty()) {
                        Icon(Icons.Default.DeleteSweep, contentDescription = "清除接下來歌曲")
                    }
                },
            )
        },
    ) { padding ->
        if (queue.isEmpty) {
            EmptyState(
                title = "播放佇列是空的",
                message = "從歌曲選單選擇「加入播放佇列」，或直接播放歌曲。",
                modifier = Modifier.padding(padding),
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                state = listState,
                contentPadding = PaddingValues(bottom = 20.dp),
            ) {
                if (queue.shuffleEnabled) {
                    item(key = "shuffle_notice") {
                        Text(
                            "隨機播放中：拖曳排序與下一首播放已停用",
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                            color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
                if (queue.history.isNotEmpty()) {
                    item(key = "history_header") { QueueSectionHeader("播放歷史") }
                    items(queue.history, key = { "history_${it.entryId}" }) { item ->
                        QueueItemRow(item = item, onPlay = { onPlay(item.entryId) }, onRemove = { onRemove(item.entryId) })
                    }
                }
                queue.current?.let { current ->
                    item(key = "current_header") { QueueSectionHeader("現正播放") }
                    item(key = "current_${current.entryId}") {
                        QueueItemRow(
                            item = current,
                            isCurrent = true,
                            onPlay = { onPlay(current.entryId) },
                            onRemove = { onRemove(current.entryId) },
                        )
                    }
                }
                if (displayedUpcoming.isNotEmpty()) {
                    item(key = "upcoming_header") { QueueSectionHeader("接下來播放") }
                    items(displayedUpcoming, key = { it.entryId }) { item ->
                        val isDragged = draggedId == item.entryId
                        QueueItemRow(
                            item = item,
                            onPlay = { onPlay(item.entryId) },
                            onRemove = { onRemove(item.entryId) },
                            modifier = Modifier
                                .animateItem()
                                .zIndex(if (isDragged) 1f else 0f)
                                .graphicsLayer { translationY = if (isDragged) draggedOffset else 0f },
                            dragHandle = if (!queue.shuffleEnabled && queue.canEdit) {
                                {
                                    Icon(
                                        Icons.Default.DragHandle,
                                        contentDescription = "拖曳排序 ${item.title}",
                                        modifier = Modifier.size(44.dp).padding(10.dp).pointerInput(item.entryId) {
                                            detectDragGesturesAfterLongPress(
                                                onDragStart = {
                                                    draggedId = item.entryId
                                                    draggedOffset = 0f
                                                    dragStartOrder = displayedUpcoming
                                                },
                                                onDragCancel = {
                                                    displayedUpcoming = dragStartOrder
                                                    draggedId = null
                                                    draggedOffset = 0f
                                                },
                                                onDragEnd = {
                                                    val finalIndex = displayedUpcoming.indexOfFirst { it.entryId == item.entryId }
                                                    val startIndex = dragStartOrder.indexOfFirst { it.entryId == item.entryId }
                                                    draggedId = null
                                                    draggedOffset = 0f
                                                    if (finalIndex >= 0 && startIndex >= 0 && finalIndex != startIndex) {
                                                        onMove(item.entryId, dragStartOrder[finalIndex].entryId)
                                                    }
                                                },
                                                onDrag = { change, dragAmount ->
                                                    change.consume()
                                                    draggedOffset += dragAmount.y
                                                    val layoutInfo = listState.layoutInfo
                                                    val draggedItem = layoutInfo.visibleItemsInfo
                                                        .firstOrNull { it.key == item.entryId }
                                                        ?: return@detectDragGesturesAfterLongPress
                                                    val center = draggedItem.offset + draggedItem.size / 2 + draggedOffset
                                                    val target = layoutInfo.visibleItemsInfo.firstOrNull { visible ->
                                                        visible.key != item.entryId &&
                                                            displayedUpcoming.any { it.entryId == visible.key } &&
                                                            center >= visible.offset && center <= visible.offset + visible.size
                                                    }
                                                    if (target != null) {
                                                        val from = displayedUpcoming.indexOfFirst { it.entryId == item.entryId }
                                                        val to = displayedUpcoming.indexOfFirst { it.entryId == target.key }
                                                        if (from >= 0 && to >= 0 && from != to) {
                                                            displayedUpcoming = displayedUpcoming.toMutableList().apply {
                                                                add(to, removeAt(from))
                                                            }
                                                            draggedOffset += draggedItem.offset - target.offset
                                                        }
                                                    }
                                                    val scroll = when {
                                                        center < layoutInfo.viewportStartOffset + edgeThreshold -> -24f
                                                        center > layoutInfo.viewportEndOffset - edgeThreshold -> 24f
                                                        else -> 0f
                                                    }
                                                    if (scroll != 0f) coroutineScope.launch { listState.scrollBy(scroll) }
                                                },
                                            )
                                        },
                                    )
                                }
                            } else null,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QueueSectionHeader(title: String) {
    Text(
        title,
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 6.dp),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.Bold,
    )
}

@Composable
private fun QueueItemRow(
    item: QueueItem,
    onPlay: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
    isCurrent: Boolean = false,
    dragHandle: (@Composable () -> Unit)? = null,
) {
    Surface(
        onClick = onPlay,
        modifier = modifier,
        color = if (isCurrent) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (isCurrent) Icon(Icons.Default.GraphicEq, contentDescription = "現正播放", tint = MaterialTheme.colorScheme.primary)
            else Icon(Icons.Default.MusicNote, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Column(modifier = Modifier.weight(1f)) {
                Text(item.title, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(item.artist, maxLines = 1, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (item.durationMs > 0) Text(formatDuration(item.durationMs), style = MaterialTheme.typography.labelSmall)
            dragHandle?.invoke()
            IconButton(onClick = onRemove) {
                Icon(Icons.Default.RemoveCircleOutline, contentDescription = "從佇列移除 ${item.title}")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NowPlayingScreen(
    playback: PlaybackState,
    onBack: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSeek: (Long) -> Unit,
    onRetryPlayback: () -> Unit,
    onRescan: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onSpeedChange: (Float) -> Unit,
    onRememberSpeedChange: (Boolean) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onUseDefaultSpeed: () -> Unit,
    onOpenQueue: () -> Unit,
    onSetSleepTimer: (SleepTimerMode, Long) -> Unit,
    onCancelSleepTimer: () -> Unit,
) {
    var isSeeking by remember { mutableStateOf(false) }
    var seekFraction by remember { mutableFloatStateOf(0f) }
    var showSpeedDialog by remember { mutableStateOf(false) }
    var showSleepTimerDialog by remember { mutableStateOf(false) }
    var showBufferingIndicator by remember { mutableStateOf(false) }
    val seekInteractionSource = remember { MutableInteractionSource() }
    val isConnected = playback.phase != PlaybackPhase.CONNECTING && playback.connectionError == null
    val canControl = isConnected && playback.currentSongUri != null
    val canSeek = canControl && playback.durationMs > 0 && playback.phase != PlaybackPhase.ERROR
    val effectiveSpeed = if (playback.usesDefaultSpeed) playback.defaultSpeed else playback.speed
    val isModifiedSpeed = !playback.usesDefaultSpeed || effectiveSpeed != 1f
    LaunchedEffect(playback.phase) {
        if (playback.phase == PlaybackPhase.BUFFERING) {
            delay(350)
            showBufferingIndicator = true
        } else {
            showBufferingIndicator = false
        }
    }
    val actualFraction = if (playback.durationMs > 0) {
        playback.positionMs.toFloat() / playback.durationMs
    } else {
        0f
    }
    LaunchedEffect(actualFraction, isSeeking) {
        if (!isSeeking) seekFraction = actualFraction.coerceIn(0f, 1f)
    }

    if (showSpeedDialog) {
        PlaybackSpeedDialog(
            playback = playback,
            onDismiss = { showSpeedDialog = false },
            onSpeedChange = onSpeedChange,
            onRememberSpeedChange = onRememberSpeedChange,
            onUseDefaultSpeed = onUseDefaultSpeed,
        )
    }
    if (showSleepTimerDialog) {
        SleepTimerDialog(
            playback = playback,
            onDismiss = { showSleepTimerDialog = false },
            onSet = { mode, durationMs ->
                onSetSleepTimer(mode, durationMs)
                showSleepTimerDialog = false
            },
            onCancel = {
                onCancelSleepTimer()
                showSleepTimerDialog = false
            },
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("現正播放", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    Surface(
                        onClick = { showSpeedDialog = true },
                        color = if (isModifiedSpeed) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                        contentColor = if (isModifiedSpeed) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .padding(end = 4.dp)
                            .semantics {
                                contentDescription = if (playback.usesDefaultSpeed) {
                                    "播放速度 預設 ${formatSpeed(effectiveSpeed)}"
                                } else {
                                    "播放速度 ${formatSpeed(effectiveSpeed)}"
                                }
                            },
                    ) {
                        Text(
                            text = formatSpeed(effectiveSpeed),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                    IconButton(onClick = { showSleepTimerDialog = true }, enabled = canControl) {
                        Icon(
                            if (playback.sleepTimerMode != SleepTimerMode.OFF) {
                                Icons.Outlined.Timer
                            } else {
                                Icons.Outlined.TimerOff
                            },
                            contentDescription = if (playback.sleepTimerMode != SleepTimerMode.OFF) {
                                "睡眠定時器已啟用"
                            } else {
                                "設定睡眠定時器"
                            },
                            tint = if (playback.sleepTimerMode != SleepTimerMode.OFF) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                    IconButton(onClick = onOpenQueue) {
                        Icon(Icons.AutoMirrored.Filled.QueueMusic, contentDescription = "播放佇列")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier.fillMaxWidth().weight(1f).heightIn(min = 140.dp, max = 280.dp)
                    .padding(vertical = 12.dp).clip(RoundedCornerShape(36.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                if (playback.artwork != null) {
                    Image(
                        bitmap = playback.artwork,
                        contentDescription = "專輯封面",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit,
                    )
                } else {
                    Icon(
                        Icons.Default.MusicNote,
                        contentDescription = null,
                        modifier = Modifier.size(112.dp),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
                if (playback.phase == PlaybackPhase.CONNECTING || showBufferingIndicator) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 14.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        shape = RoundedCornerShape(999.dp),
                        tonalElevation = 2.dp,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                strokeWidth = 2.dp,
                            )
                            Text(
                                text = if (playback.phase == PlaybackPhase.CONNECTING) "正在連線播放服務" else "正在緩衝音樂",
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    }
                }
            }
            Column(modifier = Modifier.fillMaxWidth().padding(top = 12.dp)) {
                Text(
                    playback.title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    playback.artist,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (playback.phase == PlaybackPhase.ENDED) {
                Text(
                    "播放佇列已結束",
                    modifier = Modifier.padding(top = 8.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (playback.phase == PlaybackPhase.ERROR) {
                Spacer(Modifier.height(8.dp))
                PlaybackErrorCard(
                    playback = playback,
                    onRetry = onRetryPlayback,
                    onSkip = onSkipNext,
                    onRescan = onRescan,
                    onOpenAppSettings = onOpenAppSettings,
                )
            }
            Spacer(Modifier.height(12.dp))
            Slider(
                value = seekFraction,
                onValueChange = {
                    isSeeking = true
                    seekFraction = it
                },
                onValueChangeFinished = {
                    onSeek((seekFraction * playback.durationMs).toLong())
                    isSeeking = false
                },
                enabled = canSeek,
                interactionSource = seekInteractionSource,
                thumb = {
                    SliderDefaults.Thumb(
                        interactionSource = seekInteractionSource,
                        enabled = canSeek,
                        colors = SliderDefaults.colors(),
                        thumbSize = DpSize(4.dp, 24.dp),
                    )
                },
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(formatDuration((seekFraction * playback.durationMs).toLong()))
                Text(formatDuration(playback.durationMs))
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 24.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onToggleShuffle, enabled = isConnected, modifier = Modifier.size(60.dp)) {
                    Icon(
                        Icons.Default.Shuffle,
                        contentDescription = if (playback.shuffleEnabled) "關閉隨機播放" else "開啟隨機播放",
                        tint = if (playback.shuffleEnabled) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(
                    onClick = onSkipPrevious,
                    enabled = canControl && (
                        playback.hasPrevious ||
                            (playback.phase != PlaybackPhase.ERROR && playback.positionMs >= PREVIOUS_RESTART_THRESHOLD_MS)
                        ),
                    modifier = Modifier.size(60.dp),
                ) {
                    Icon(Icons.Default.SkipPrevious, contentDescription = "上一首", modifier = Modifier.size(40.dp))
                }
                FilledIconButton(onClick = onTogglePlayPause, enabled = canControl, modifier = Modifier.size(76.dp)) {
                    Icon(
                        if (playback.phase != PlaybackPhase.ENDED && playback.phase != PlaybackPhase.ERROR &&
                            (playback.isPlaying || playback.playWhenReady)
                        ) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = when {
                            playback.phase == PlaybackPhase.ENDED -> "重新播放佇列"
                            playback.phase != PlaybackPhase.ERROR &&
                                (playback.isPlaying || playback.playWhenReady) -> "暫停"
                            else -> "播放"
                        },
                        modifier = Modifier.size(42.dp),
                    )
                }
                IconButton(onClick = onSkipNext, enabled = canControl && playback.hasNext, modifier = Modifier.size(60.dp)) {
                    Icon(Icons.Default.SkipNext, contentDescription = "下一首", modifier = Modifier.size(40.dp))
                }
                IconButton(onClick = onCycleRepeat, enabled = isConnected, modifier = Modifier.size(60.dp)) {
                    Icon(
                        if (playback.repeatMode == Player.REPEAT_MODE_ONE) Icons.Default.RepeatOne else Icons.Default.Repeat,
                        contentDescription = when (playback.repeatMode) {
                            Player.REPEAT_MODE_ONE -> "單曲循環"
                            Player.REPEAT_MODE_ALL -> "全部循環"
                            else -> "不循環"
                        },
                        tint = if (playback.repeatMode != Player.REPEAT_MODE_OFF) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun SleepTimerDialog(
    playback: PlaybackState,
    onDismiss: () -> Unit,
    onSet: (SleepTimerMode, Long) -> Unit,
    onCancel: () -> Unit,
) {
    val choices = listOf(
        "5 分鐘" to 5 * 60_000L,
        "10 分鐘" to 10 * 60_000L,
        "15 分鐘" to 15 * 60_000L,
        "30 分鐘" to 30 * 60_000L,
        "45 分鐘" to 45 * 60_000L,
        "1 小時" to 60 * 60_000L,
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("睡眠定時器", fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (playback.sleepTimerMode != SleepTimerMode.OFF) {
                    Text(
                        if (playback.sleepTimerMode == SleepTimerMode.END_OF_SONG) {
                            "將於目前歌曲播完時停止"
                        } else {
                            "剩餘 ${formatDuration(playback.sleepTimerRemainingMs ?: 0L)}"
                        },
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                }
                choices.forEach { (label, durationMs) ->
                    TextButton(
                        onClick = { onSet(SleepTimerMode.MINUTES, durationMs) },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text(label, modifier = Modifier.fillMaxWidth()) }
                }
                TextButton(
                    onClick = { onSet(SleepTimerMode.END_OF_SONG, 0L) },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("歌曲播完時", modifier = Modifier.fillMaxWidth()) }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onCancel,
                enabled = playback.sleepTimerMode != SleepTimerMode.OFF,
            ) { Text("取消定時器") }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("關閉") }
        },
    )
}

@Composable
private fun PlaybackSpeedDialog(
    playback: PlaybackState,
    onDismiss: () -> Unit,
    onSpeedChange: (Float) -> Unit,
    onRememberSpeedChange: (Boolean) -> Unit,
    onUseDefaultSpeed: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.fillMaxWidth(),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier.size(44.dp).clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Default.Speed,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
                Column {
                    Text("播放速度", fontWeight = FontWeight.ExtraBold)
                    Text(
                        "目前 ${formatSpeed(playback.speed)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onRememberSpeedChange(!playback.remembersSongSpeed) }
                        .semantics { role = Role.Checkbox }
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(
                        checked = playback.remembersSongSpeed,
                        onCheckedChange = null,
                    )
                    Column {
                        Text("記住這首歌的速度", fontWeight = FontWeight.Bold)
                        Text(
                            "下次播放時套用目前速度",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                SpeedDefaultChoice(
                    speed = playback.defaultSpeed,
                    selected = playback.usesDefaultSpeed,
                    onClick = onUseDefaultSpeed,
                )
                Text(
                    "這首歌曲",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                listOf(
                    listOf(0.5f, 0.75f, 1f),
                    listOf(1.25f, 1.5f, 2f),
                ).forEach { speeds ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        speeds.forEach { speed ->
                            SpeedChoice(
                                speed = speed,
                                selected = !playback.usesDefaultSpeed && playback.speed == speed,
                                onClick = { onSpeedChange(speed) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("完成") }
        },
    )
}

@Composable
private fun SpeedDefaultChoice(speed: Float, selected: Boolean, onClick: () -> Unit) {
    val container = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
    val content = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
    Surface(onClick = onClick, color = container, contentColor = content, shape = RoundedCornerShape(14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("使用預設速度", fontWeight = FontWeight.Bold)
                Text(formatSpeed(speed), style = MaterialTheme.typography.bodySmall)
            }
            if (selected) Icon(Icons.Default.Check, contentDescription = "已選取")
        }
    }
}

@Composable
private fun SpeedChoice(speed: Float, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val container = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
    val content = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
    Surface(
        onClick = onClick,
        modifier = modifier,
        color = container,
        contentColor = content,
        shape = RoundedCornerShape(12.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (selected) {
                Icon(Icons.Default.Check, contentDescription = "已選取", modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(3.dp))
            }
            Text(formatSpeed(speed), fontWeight = FontWeight.Bold)
        }
    }
}

private fun formatDuration(durationMs: Long): String {
    val totalSeconds = durationMs.coerceAtLeast(0L) / 1_000
    return "%d:%02d".format(totalSeconds / 60, totalSeconds % 60)
}

private fun formatSpeed(speed: Float): String {
    val value = if (speed % 1f == 0f) speed.toInt().toString() else speed.toString()
    return "${value}x"
}

private fun LibraryCategory.groupName(song: Song): String = when (title) {
    "專輯" -> song.album
    "藝人" -> song.artist
    "流派" -> song.genre
    "資料夾" -> song.folder
    "作曲家" -> song.composer
    else -> "所有歌曲"
}

private fun SongSort.label(): String = when (this) {
    SongSort.TITLE -> "依歌名"
    SongSort.ARTIST -> "依藝人"
    SongSort.NEWEST -> "依新增日期"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsScreen(
    settings: ThemeSettings,
    defaultSpeed: Float,
    onCloseApp: () -> Unit,
    onBack: () -> Unit,
    onModeChange: (ThemeMode) -> Unit,
    onPresetChange: (PresetColor) -> Unit,
    onHueChange: (Float) -> Unit,
    onDefaultSpeedChange: (Float) -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("設定", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { SectionTitle("預設播放速度", "沒有個別設定的歌曲會使用此速度") }
            item {
                SpeedChoices(selectedSpeed = defaultSpeed, onSpeedChange = onDefaultSpeedChange)
            }
            item { HorizontalDivider() }
            item { SectionTitle("外觀模式", "主題變更會立即套用") }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ThemeMode.entries.forEach { mode ->
                        SelectableOption(
                            label = when (mode) {
                                ThemeMode.SYSTEM -> "跟隨系統"
                                ThemeMode.LIGHT -> "淺色模式"
                                ThemeMode.DARK -> "深色模式"
                            },
                            selected = settings.mode == mode,
                            onClick = { onModeChange(mode) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
            item { HorizontalDivider() }
            item { SectionTitle("主題色彩", "選擇預設色彩，或使用滑桿自訂") }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    PresetColor.entries.forEach { preset ->
                        ColorChoice(
                            preset = preset,
                            selected = settings.preset == preset,
                            onClick = { onPresetChange(preset) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
            item {
                CustomColorCard(
                    hue = settings.hue,
                    isCustom = settings.preset == null,
                    onHueChange = onHueChange,
                )
            }
            item { HorizontalDivider() }
            item { SectionTitle("應用程式", "管理應用程式") }
            item {
                OutlinedButton(
                    onClick = onCloseApp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("關閉 App")
                }
            }
            item { HorizontalDivider() }
            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        "版本 ${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        "Build ${BuildConfig.BUILD_NUMBER}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun SpeedChoices(selectedSpeed: Float, onSpeedChange: (Float) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(
            listOf(0.5f, 0.75f, 1f),
            listOf(1.25f, 1.5f, 2f),
        ).forEach { speeds ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                speeds.forEach { speed ->
                    val selected = selectedSpeed == speed
                    Surface(
                        onClick = { onSpeedChange(speed) },
                        modifier = Modifier.weight(1f),
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            if (selected) {
                                Icon(Icons.Default.Check, contentDescription = "已選取", modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(3.dp))
                            }
                            Text(formatSpeed(speed), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(title: String, subtitle: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun SelectableOption(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val container = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
    val content = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
    Surface(
        onClick = onClick,
        modifier = modifier.semantics {
            role = Role.RadioButton
            contentDescription = if (selected) "$label，已選取" else label
        },
        color = container,
        shape = RoundedCornerShape(12.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (selected) {
                Icon(Icons.Default.Check, contentDescription = null, tint = content, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(3.dp))
            }
            Text(label, color = content, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }
}

@Composable
private fun ColorChoice(
    preset: PresetColor,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            modifier = Modifier.size(40.dp).clip(CircleShape).background(preset.seed).clickable(onClick = onClick)
                .semantics {
                    role = Role.RadioButton
                    contentDescription = if (selected) "${preset.label}，已選取" else preset.label
                },
            contentAlignment = Alignment.Center,
        ) {
            if (selected) {
                Icon(
                    Icons.Default.Check,
                    contentDescription = null,
                    tint = if (preset == PresetColor.YELLOW) Color(0xFF302800) else Color.White,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
        Text(
            preset.label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            maxLines = 1,
        )
    }
}

@Composable
private fun CustomColorCard(hue: Float, isCustom: Boolean, onHueChange: (Float) -> Unit) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (isCustom) MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.surfaceVariant,
        ),
        shape = RoundedCornerShape(16.dp),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("自訂色彩", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                    Text("色相 ${hue.toInt()}°", style = MaterialTheme.typography.bodyMedium)
                }
                if (isCustom) Icon(Icons.Default.Check, contentDescription = "已選取")
            }
            HueSlider(hue = hue, onHueChange = onHueChange)
        }
    }
}

@Composable
private fun HueSlider(hue: Float, onHueChange: (Float) -> Unit) {
    val rainbow = remember {
        (0..12).map { index -> Color.hsl(index * 30f, 0.86f, 0.55f) }
    }
    val selected = Color.hsl(hue, 0.86f, 0.55f)
    Box(modifier = Modifier.fillMaxWidth().height(40.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxWidth().height(12.dp).clip(RoundedCornerShape(6.dp))) {
            drawRoundRect(
                brush = Brush.horizontalGradient(rainbow),
                size = Size(size.width, size.height),
            )
        }
        Slider(
            value = hue,
            onValueChange = onHueChange,
            valueRange = 0f..360f,
            colors = SliderDefaults.colors(
                thumbColor = selected,
                activeTrackColor = Color.Transparent,
                inactiveTrackColor = Color.Transparent,
            ),
            modifier = Modifier.semantics { contentDescription = "自訂主題色相" },
        )
    }
}

@Composable
private fun SyncSystemBars(isDark: Boolean) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val surface = MaterialTheme.colorScheme.background
    SideEffect {
        val activity = context.findActivity() ?: return@SideEffect
        activity.enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(
                lightScrim = Color.Transparent.toArgb(),
                darkScrim = Color.Transparent.toArgb(),
                detectDarkMode = { isDark },
            ),
            navigationBarStyle = SystemBarStyle.auto(
                lightScrim = surface.toArgb(),
                darkScrim = surface.toArgb(),
                detectDarkMode = { isDark },
            ),
        )
    }
}

private tailrec fun Context.findActivity(): ComponentActivity? = when (this) {
    is ComponentActivity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
