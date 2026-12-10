package com.audioforge.app.data

import android.net.Uri

enum class AudioFormat(val id: String, val label: String, val ext: String) {
    MP3("mp3", "MP3", "mp3"),
    M4A("m4a", "M4A", "m4a"),
    WAV("wav", "WAV", "wav")
}

enum class AudioQuality(val id: String, val label: String, val bitrateKbps: Int) {
    Q128("128k", "128 kbps", 128),
    Q192("192k", "192 kbps", 192),
    Q320("320k", "320 kbps", 320)
}

data class ExtractionUiState(
    val isRunning: Boolean = false,
    val progress: Float = 0f,
    val statusText: String = "",
    val videoTitle: String = "",
    val thumbnailUrl: String? = null,
    val completedFileName: String? = null,
    val errorMessage: String? = null
)

data class AudioFileItem(
    val uri: Uri,
    val displayName: String,
    val format: String,
    val sizeBytes: Long,
    val dateAddedSec: Long
)