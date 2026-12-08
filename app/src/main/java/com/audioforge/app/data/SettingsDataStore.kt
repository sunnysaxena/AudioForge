package com.audioforge.app.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "audioforge_settings")

class SettingsDataStore(private val context: Context) {
    private val keyFormat = stringPreferencesKey("default_format")
    private val keyQuality = intPreferencesKey("default_quality")

    val defaultFormat: Flow<AudioFormat> = context.dataStore.data.map { prefs ->
        val name = prefs[keyFormat] ?: AudioFormat.MP3.name
        runCatching { AudioFormat.valueOf(name) }.getOrDefault(AudioFormat.MP3)
    }

    val defaultQuality: Flow<AudioQuality> = context.dataStore.data.map { prefs ->
        val kbps = prefs[keyQuality] ?: AudioQuality.Q192.kbps
        AudioQuality.entries.find { it.kbps == kbps } ?: AudioQuality.Q192
    }

    suspend fun setDefaultFormat(format: AudioFormat) {
        context.dataStore.edit { it[keyFormat] = format.name }
    }

    suspend fun setDefaultQuality(quality: AudioQuality) {
        context.dataStore.edit { it[keyQuality] = quality.kbps }
    }
}