package com.miniplayer.app.library

import android.content.ContentUris
import android.content.Context
import android.os.Build
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MusicRepository(private val context: Context) {
    suspend fun loadSongs(): List<Song> = withContext(Dispatchers.IO) {
        val volumes = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.getExternalVolumeNames(context).ifEmpty { setOf(MediaStore.VOLUME_EXTERNAL) }
        } else {
            setOf("external")
        }

        volumes.flatMap { volume -> queryVolume(volume) }
            .distinctBy { it.uri }
            .sortedBy { it.title.lowercase() }
    }

    private fun queryVolume(volume: String): List<Song> {
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(volume)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }
        val projection = buildList {
            add(MediaStore.Audio.Media._ID)
            add(MediaStore.Audio.Media.TITLE)
            add(MediaStore.Audio.Media.ARTIST)
            add(MediaStore.Audio.Media.ALBUM)
            add(MediaStore.Audio.Media.DURATION)
            add(MediaStore.Audio.Media.DATE_ADDED)
            add(MediaStore.Audio.Media.COMPOSER)
            add(MediaStore.Audio.Media.DATA)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) add(MediaStore.Audio.Media.RELATIVE_PATH)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) add(MediaStore.Audio.Media.GENRE)
        }.toTypedArray()

        return buildList {
            context.contentResolver.query(
                collection,
                projection,
                "${MediaStore.Audio.Media.IS_MUSIC} != 0",
                null,
                "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC",
            )?.use { cursor ->
                val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val durationColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val dateAddedColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
                val composerColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.COMPOSER)
                val dataColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA)
                val pathColumn = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    cursor.getColumnIndex(MediaStore.Audio.Media.RELATIVE_PATH)
                } else {
                    -1
                }
                val genreColumn = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    cursor.getColumnIndex(MediaStore.Audio.Media.GENRE)
                } else {
                    -1
                }

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idColumn)
                    val data = cursor.textOrEmpty(dataColumn)
                    val relativePath = cursor.textOrEmpty(pathColumn)
                    add(
                        Song(
                            id = id,
                            uri = ContentUris.withAppendedId(collection, id),
                            title = cursor.textOrEmpty(titleColumn).ifBlank { "未知曲目" },
                            artist = cursor.textOrEmpty(artistColumn).unknownAs("未知藝人"),
                            album = cursor.textOrEmpty(albumColumn).unknownAs("未知專輯"),
                            genre = cursor.textOrEmpty(genreColumn).unknownAs("未知流派"),
                            folder = relativePath.trimEnd('/').substringAfterLast('/').ifBlank {
                                data.substringBeforeLast('/', "").substringAfterLast('/').ifBlank { "未知資料夾" }
                            },
                            composer = cursor.textOrEmpty(composerColumn).unknownAs("未知作曲家"),
                            durationMs = cursor.getLong(durationColumn).coerceAtLeast(0L),
                            dateAddedSeconds = cursor.getLong(dateAddedColumn).coerceAtLeast(0L),
                        ),
                    )
                }
            }
        }
    }
}

private fun android.database.Cursor.textOrEmpty(index: Int): String =
    if (index >= 0 && !isNull(index)) getString(index).orEmpty() else ""

private fun String.unknownAs(fallback: String): String =
    takeUnless { it.isBlank() || it == "<unknown>" } ?: fallback
