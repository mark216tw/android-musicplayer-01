package com.miniplayer.app.theme

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class ThemeViewModel(application: Application) : AndroidViewModel(application) {
    private val preferences = ThemePreferences(application)
    private val _settings = MutableStateFlow(ThemeSettings())
    val settings: StateFlow<ThemeSettings> = _settings.asStateFlow()
    private var saveJob: Job? = null
    private var hasUserChangedSettings = false

    init {
        viewModelScope.launch {
            val saved = preferences.settings.first()
            if (!hasUserChangedSettings) _settings.value = saved
        }
    }

    fun setMode(mode: ThemeMode) = update(_settings.value.copy(mode = mode))

    fun setPreset(preset: PresetColor) = update(
        _settings.value.copy(preset = preset, customHue = preset.hue),
    )

    fun setCustomHue(hue: Float) = update(
        _settings.value.copy(preset = null, customHue = hue.coerceIn(0f, 360f)),
    )

    private fun update(settings: ThemeSettings) {
        hasUserChangedSettings = true
        _settings.value = settings
        saveJob?.cancel()
        saveJob = viewModelScope.launch {
            delay(120)
            preferences.save(settings)
        }
    }
}
