package com.miniplayer.app.playback

import android.content.Context
import android.net.Uri
import android.os.Bundle
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import java.util.UUID

private const val QUEUE_DURATION_MS = "com.miniplayer.app.QUEUE_DURATION_MS"

data class QueueItem(
    val entryId: String,
    val uri: String,
    val title: String,
    val artist: String,
    val album: String?,
    val durationMs: Long,
    val timelineIndex: Int,
)

data class PlaybackQueueState(
    val history: List<QueueItem> = emptyList(),
    val current: QueueItem? = null,
    val upcoming: List<QueueItem> = emptyList(),
    val shuffleEnabled: Boolean = false,
    val repeatOneEnabled: Boolean = false,
    val canEdit: Boolean = false,
) {
    val isEmpty: Boolean get() = history.isEmpty() && current == null && upcoming.isEmpty()
    val allItems: List<QueueItem> get() = history + listOfNotNull(current) + upcoming
}

fun buildPlaybackQueueState(
    baseItems: List<QueueItem>,
    playbackOrderIndices: List<Int>,
    currentTimelineIndex: Int,
    shuffleEnabled: Boolean,
    repeatOneEnabled: Boolean,
    canEdit: Boolean,
): PlaybackQueueState {
    val byIndex = baseItems.associateBy(QueueItem::timelineIndex)
    val orderedItems = playbackOrderIndices.mapNotNull(byIndex::get).ifEmpty { baseItems }
    val currentPosition = orderedItems.indexOfFirst { it.timelineIndex == currentTimelineIndex }
    return if (currentPosition < 0) {
        PlaybackQueueState(
            upcoming = orderedItems,
            shuffleEnabled = shuffleEnabled,
            repeatOneEnabled = repeatOneEnabled,
            canEdit = canEdit,
        )
    } else {
        PlaybackQueueState(
            history = orderedItems.take(currentPosition),
            current = orderedItems[currentPosition],
            upcoming = orderedItems.drop(currentPosition + 1),
            shuffleEnabled = shuffleEnabled,
            repeatOneEnabled = repeatOneEnabled,
            canEdit = canEdit,
        )
    }
}

@Entity(tableName = "queue_snapshot")
data class QueueSnapshotEntity(
    @PrimaryKey val id: Int = SINGLETON_ID,
    val currentEntryId: String?,
    val positionMs: Long,
    val updatedAt: Long = System.currentTimeMillis(),
) {
    companion object {
        const val SINGLETON_ID = 1
    }
}

@Entity(tableName = "queue_items")
data class QueueItemEntity(
    @PrimaryKey val entryId: String,
    val position: Int,
    val uri: String,
    val title: String,
    val artist: String,
    val album: String?,
    val durationMs: Long,
)

data class StoredQueueSnapshot(
    val snapshot: QueueSnapshotEntity?,
    val items: List<QueueItemEntity>,
)

@Dao
interface PlaybackQueueDao {
    @Query("SELECT * FROM queue_snapshot WHERE id = 1")
    suspend fun getSnapshot(): QueueSnapshotEntity?

    @Query("SELECT * FROM queue_items ORDER BY position")
    suspend fun getItems(): List<QueueItemEntity>

    @Transaction
    suspend fun getStoredQueue(): StoredQueueSnapshot = StoredQueueSnapshot(getSnapshot(), getItems())

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSnapshot(snapshot: QueueSnapshotEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItems(items: List<QueueItemEntity>)

    @Query("DELETE FROM queue_items")
    suspend fun deleteItems()

    @Transaction
    suspend fun replaceSnapshot(snapshot: QueueSnapshotEntity, items: List<QueueItemEntity>) {
        deleteItems()
        if (items.isNotEmpty()) insertItems(items)
        insertSnapshot(snapshot)
    }
}

@Database(entities = [QueueSnapshotEntity::class, QueueItemEntity::class], version = 1, exportSchema = false)
abstract class PlaybackQueueDatabase : RoomDatabase() {
    abstract fun queueDao(): PlaybackQueueDao

    companion object {
        @Volatile private var instance: PlaybackQueueDatabase? = null

        fun get(context: Context): PlaybackQueueDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                PlaybackQueueDatabase::class.java,
                "playback_queue.db",
            ).build().also { instance = it }
        }
    }
}

fun createQueueMediaItem(
    uri: String,
    title: String,
    artist: String,
    album: String?,
    durationMs: Long,
    entryId: String = UUID.randomUUID().toString(),
): MediaItem = MediaItem.Builder()
    .setMediaId(entryId)
    .setUri(Uri.parse(uri))
    .setRequestMetadata(
        MediaItem.RequestMetadata.Builder()
            .setMediaUri(Uri.parse(uri))
            .build(),
    )
    .setMediaMetadata(
        MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(artist)
            .setAlbumTitle(album)
            .setExtras(Bundle().apply { putLong(QUEUE_DURATION_MS, durationMs) })
            .build(),
    )
    .build()

fun MediaItem.queueUri(): String? = requestMetadata.mediaUri?.toString()
    ?: localConfiguration?.uri?.toString()
    ?: mediaId.takeIf { it.startsWith("content:") || it.startsWith("file:") }

fun MediaItem.queueDurationMs(): Long = mediaMetadata.extras?.getLong(QUEUE_DURATION_MS) ?: 0L

fun QueueItemEntity.toMediaItem(): MediaItem = createQueueMediaItem(
    uri = uri,
    title = title,
    artist = artist,
    album = album,
    durationMs = durationMs,
    entryId = entryId,
)

fun MediaItem.toQueueEntity(position: Int): QueueItemEntity? {
    val uri = queueUri() ?: return null
    return QueueItemEntity(
        entryId = mediaId,
        position = position,
        uri = uri,
        title = mediaMetadata.title?.toString().orEmpty().ifBlank { "未知曲名" },
        artist = mediaMetadata.artist?.toString().orEmpty().ifBlank { "未知藝人" },
        album = mediaMetadata.albumTitle?.toString(),
        durationMs = queueDurationMs(),
    )
}
