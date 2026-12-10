package com.audioforge.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "audioforge_settings")

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val FORMAT = stringPreferencesKey("default_format")
        val BITRATE_KBPS = intPreferencesKey("default_bitrate_kbps")
    }

    val defaultFormatFlow: Flow<AudioFormat> = context.settingsDataStore.data.map { prefs ->
        val raw = prefs[Keys.FORMAT] ?: AudioFormat.MP3.id
        AudioFormat.entries.firstOrNull { it.id == raw } ?: AudioFormat.MP3
    }

    val defaultQualityFlow: Flow<AudioQuality> = context.settingsDataStore.data.map { prefs ->
        val kbps = prefs[Keys.BITRATE_KBPS] ?: AudioQuality.Q192.bitrateKbps
        AudioQuality.entries.firstOrNull { it.bitrateKbps == kbps } ?: AudioQuality.Q192
    }

    suspend fun setDefaultFormat(format: AudioFormat) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.FORMAT] = format.id
        }
    }

    suspend fun setDefaultQuality(quality: AudioQuality) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.BITRATE_KBPS] = quality.bitrateKbps
        }
    }
}