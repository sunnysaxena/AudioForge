package com.audioforge.app.data

import android.net.Uri

enum class AudioFormat(
    val ext: String,
    val label: String,
    val description: String,
    val mimeType: String
) {
    MP3("mp3", "MP3", "Standard compressed audio", "audio/mpeg"),
    M4A("m4a", "M4A", "Efficient compressed audio", "audio/mp4"),
    WAV("wav", "WAV", "Uncompressed audio", "audio/wav")
}

enum class AudioQuality(val kbps: Int, val label: String) {
    Q128(128, "128 kbps"),
    Q192(192, "192 kbps"),
    Q320(320, "320 kbps")
}

data class AudioFileItem(
    val id: Long,
    val uri: Uri,
    val displayName: String,
    val format: String,
    val sizeBytes: Long,
    val durationMs: Long,
    val dateAddedSec: Long
)

data class ExtractionUiState(
    val isRunning: Boolean = false,
    val videoTitle: String = "",
    val thumbnailUrl: String? = null,
    val statusText: String = "",
    val progress: Float = 0f,
    val fileSizeText: String = "",
    val errorMessage: String? = null,
    val completedFileName: String? = null
)