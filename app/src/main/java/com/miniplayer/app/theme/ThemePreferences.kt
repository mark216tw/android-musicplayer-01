package com.miniplayer.app.theme

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.themeDataStore by preferencesDataStore(name = "theme_settings")

class ThemePreferences(private val context: Context) {
    val settings: Flow<ThemeSettings> = context.themeDataStore.data.map { values ->
        val mode = values[MODE]?.let { stored ->
            ThemeMode.entries.firstOrNull { it.name == stored }
        } ?: ThemeMode.SYSTEM
        val preset = when (val stored = values[PRESET]) {
            CUSTOM -> null
            null -> PresetColor.CORAL
            else -> PresetColor.entries.firstOrNull { it.name == stored } ?: PresetColor.CORAL
        }
        ThemeSettings(
            mode = mode,
            preset = preset,
            customHue = values[CUSTOM_HUE] ?: PresetColor.CORAL.hue,
        )
    }

    suspend fun save(settings: ThemeSettings) {
        context.themeDataStore.edit { values ->
            values[MODE] = settings.mode.name
            values[PRESET] = settings.preset?.name ?: CUSTOM
            values[CUSTOM_HUE] = settings.customHue
        }
    }

    private companion object {
        val MODE = stringPreferencesKey("theme_mode")
        val PRESET = stringPreferencesKey("preset_color")
        val CUSTOM_HUE = floatPreferencesKey("custom_hue")
        const val CUSTOM = "CUSTOM"
    }
}
