package com.miniplayer.app.library

import android.net.Uri

data class Song(
    val id: Long,
    val uri: Uri,
    val title: String,
    val artist: String,
    val album: String,
    val genre: String,
    val folder: String,
    val composer: String,
    val durationMs: Long,
    val dateAddedSeconds: Long,
)
