package com.miniplayer.app.playback

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.media3.common.Player
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.security.MessageDigest

private val Context.playbackDataStore by preferencesDataStore(name = "playback_settings")

data class PlaybackModes(val shuffleEnabled: Boolean, val repeatMode: Int)

class PlaybackPreferences(private val context: Context) {
    suspend fun defaultSpeed(): Float = context.playbackDataStore.data
        .map { it[DEFAULT_SPEED] ?: 1f }
        .first()

    suspend fun songSpeed(uri: String): Float? = context.playbackDataStore.data
        .map { it[floatPreferencesKey("song_speed_${uri.preferenceHash()}")] }
        .first()

    suspend fun saveDefaultSpeed(speed: Float) {
        context.playbackDataStore.edit { it[DEFAULT_SPEED] = speed }
    }

    suspend fun saveSongSpeed(uri: String, speed: Float) {
        context.playbackDataStore.edit {
            it[floatPreferencesKey("song_speed_${uri.preferenceHash()}")] = speed
        }
    }

    suspend fun clearSongSpeed(uri: String) {
        context.playbackDataStore.edit {
            it.remove(floatPreferencesKey("song_speed_${uri.preferenceHash()}"))
        }
    }

    suspend fun playbackModes(): PlaybackModes = context.playbackDataStore.data
        .map { preferences ->
            val repeatMode = preferences[REPEAT_MODE].takeIf {
                it == Player.REPEAT_MODE_OFF || it == Player.REPEAT_MODE_ALL || it == Player.REPEAT_MODE_ONE
            } ?: Player.REPEAT_MODE_OFF
            PlaybackModes(
                shuffleEnabled = preferences[SHUFFLE_ENABLED] ?: false,
                repeatMode = repeatMode,
            )
        }
        .first()

    suspend fun saveShuffleEnabled(enabled: Boolean) {
        context.playbackDataStore.edit { it[SHUFFLE_ENABLED] = enabled }
    }

    suspend fun saveRepeatMode(mode: Int) {
        if (mode != Player.REPEAT_MODE_OFF && mode != Player.REPEAT_MODE_ALL && mode != Player.REPEAT_MODE_ONE) return
        context.playbackDataStore.edit { it[REPEAT_MODE] = mode }
    }

    private companion object {
        val DEFAULT_SPEED = floatPreferencesKey("default_speed")
        val SHUFFLE_ENABLED = booleanPreferencesKey("shuffle_enabled")
        val REPEAT_MODE = intPreferencesKey("repeat_mode")
    }
}

private fun String.preferenceHash(): String = MessageDigest.getInstance("SHA-256")
    .digest(toByteArray())
    .joinToString("") { "%02x".format(it) }
