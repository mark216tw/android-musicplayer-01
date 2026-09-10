package com.miniplayer.app.playlist

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val createdAt: Long = System.currentTimeMillis(),
    val position: Int,
)

@Entity(
    tableName = "playlist_songs",
    primaryKeys = ["playlistId", "songUri"],
    foreignKeys = [ForeignKey(
        entity = PlaylistEntity::class,
        parentColumns = ["id"],
        childColumns = ["playlistId"],
        onDelete = ForeignKey.CASCADE,
    )],
    indices = [Index("playlistId")],
)
data class PlaylistSongEntity(val playlistId: Long, val songUri: String, val position: Int)

data class PlaylistSummary(val id: Long, val name: String, val songCount: Int)

@Dao
interface PlaylistDao {
    @Query("SELECT p.id, p.name, COUNT(s.songUri) AS songCount FROM playlists p LEFT JOIN playlist_songs s ON p.id = s.playlistId GROUP BY p.id ORDER BY p.position, p.id DESC")
    fun observePlaylists(): Flow<List<PlaylistSummary>>

    @Query("SELECT songUri FROM playlist_songs WHERE playlistId = :playlistId ORDER BY position")
    fun observeSongUris(playlistId: Long): Flow<List<String>>

    @Query("SELECT songUri FROM playlist_songs WHERE playlistId = :playlistId")
    suspend fun getSongUris(playlistId: Long): List<String>

    @Query("SELECT * FROM playlist_songs")
    fun observePlaylistSongs(): Flow<List<PlaylistSongEntity>>

    @Insert
    suspend fun insertPlaylist(playlist: PlaylistEntity): Long

    @Query("UPDATE playlists SET position = position + 1")
    suspend fun shiftPlaylistPositions()

    @Query("SELECT id FROM playlists ORDER BY position, id DESC")
    suspend fun getPlaylistIds(): List<Long>

    @Query("UPDATE playlists SET position = :position WHERE id = :id")
    suspend fun updatePlaylistPosition(id: Long, position: Int)

    @Query("SELECT EXISTS(SELECT 1 FROM playlists WHERE name = :name COLLATE NOCASE)")
    suspend fun playlistNameExists(name: String): Boolean

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertSongs(songs: List<PlaylistSongEntity>)

    @Transaction
    suspend fun createPlaylist(name: String) {
        shiftPlaylistPositions()
        insertPlaylist(PlaylistEntity(name = name, position = 0))
    }

    @Transaction
    suspend fun createPlaylistWithSongs(name: String, songUris: List<String>): Boolean {
        if (playlistNameExists(name)) return false
        shiftPlaylistPositions()
        val playlistId = insertPlaylist(PlaylistEntity(name = name, position = 0))
        insertSongs(songUris.distinct().mapIndexed { position, uri ->
            PlaylistSongEntity(playlistId = playlistId, songUri = uri, position = position)
        })
        return true
    }

    @Transaction
    suspend fun reorderPlaylists(orderedIds: List<Long>) {
        val existingIds = getPlaylistIds()
        val existingSet = existingIds.toHashSet()
        val requestedIds = orderedIds.distinct().filter(existingSet::contains)
        val requestedSet = requestedIds.toHashSet()
        (requestedIds + existingIds.filterNot(requestedSet::contains)).forEachIndexed { position, id ->
            updatePlaylistPosition(id, position)
        }
    }

    @Query("UPDATE playlists SET name = :name WHERE id = :id")
    suspend fun renamePlaylist(id: Long, name: String)

    @Query("DELETE FROM playlists WHERE id = :id")
    suspend fun deletePlaylist(id: Long)

    @Query("SELECT COALESCE(MAX(position), -1) + 1 FROM playlist_songs WHERE playlistId = :playlistId")
    suspend fun nextPosition(playlistId: Long): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertSong(song: PlaylistSongEntity)

    @Transaction
    suspend fun addSongs(playlistId: Long, songUris: List<String>): Int {
        val existing = getSongUris(playlistId).toHashSet()
        val newUris = songUris.distinct().filterNot(existing::contains)
        if (newUris.isEmpty()) return 0
        val firstPosition = nextPosition(playlistId)
        insertSongs(newUris.mapIndexed { index, uri ->
            PlaylistSongEntity(playlistId, uri, firstPosition + index)
        })
        return newUris.size
    }

    @Query("DELETE FROM playlist_songs WHERE playlistId = :playlistId AND songUri = :uri")
    suspend fun removeSong(playlistId: Long, uri: String)
}

@Database(entities = [PlaylistEntity::class, PlaylistSongEntity::class], version = 2, exportSchema = false)
abstract class PlaylistDatabase : RoomDatabase() {
    abstract fun playlistDao(): PlaylistDao

    companion object {
        @Volatile private var instance: PlaylistDatabase? = null

        fun get(context: Context): PlaylistDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                PlaylistDatabase::class.java,
                "playlists.db",
            ).fallbackToDestructiveMigration(dropAllTables = true).build().also { instance = it }
        }
    }
}
