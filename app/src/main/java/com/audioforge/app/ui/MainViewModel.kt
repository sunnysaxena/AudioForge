package com.audioforge.app.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.provider.DocumentsContract
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.audioforge.app.data.AudioFileItem
import com.audioforge.app.data.AudioFormat
import com.audioforge.app.data.AudioQuality
import com.audioforge.app.data.AudioRepository
import com.audioforge.app.data.ExtractionUiState
import com.audioforge.app.data.SettingsDataStore
import com.audioforge.app.playback.AudioPlayerManager
import com.audioforge.app.worker.AudioExtractionWorker
import com.yausername.youtubedl_android.YoutubeDL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = AudioRepository(application)
    private val settingsStore = SettingsDataStore(application)
    private val workManager = WorkManager.getInstance(application)
    val playerManager = AudioPlayerManager(application)

    val defaultFormat = settingsStore.defaultFormat.stateIn(
        viewModelScope, SharingStarted.Eagerly, AudioFormat.MP3
    )
    val defaultQuality = settingsStore.defaultQuality.stateIn(
        viewModelScope, SharingStarted.Eagerly, AudioQuality.Q192
    )

    private val _urlInput = MutableStateFlow("")
    val urlInput: StateFlow<String> = _urlInput.asStateFlow()

    private val _selectedFormat = MutableStateFlow(AudioFormat.MP3)
    val selectedFormat: StateFlow<AudioFormat> = _selectedFormat.asStateFlow()

    private val _selectedQuality = MutableStateFlow(AudioQuality.Q192)
    val selectedQuality: StateFlow<AudioQuality> = _selectedQuality.asStateFlow()

    private val _extractionState = MutableStateFlow(ExtractionUiState())
    val extractionState: StateFlow<ExtractionUiState> = _extractionState.asStateFlow()

    private val _libraryFiles = MutableStateFlow<List<AudioFileItem>>(emptyList())
    val libraryFiles: StateFlow<List<AudioFileItem>> = _libraryFiles.asStateFlow()

    private val _ytDlpUpdateStatus = MutableStateFlow<String?>(null)
    val ytDlpUpdateStatus: StateFlow<String?> = _ytDlpUpdateStatus.asStateFlow()

    init {
        viewModelScope.launch {
            _selectedFormat.value = settingsStore.defaultFormat.first()
            _selectedQuality.value = settingsStore.defaultQuality.first()
        }
        refreshLibrary()
        observeWorkProgress()
    }

    fun updateYtDlpEngine() {
        viewModelScope.launch(Dispatchers.IO) {
            _ytDlpUpdateStatus.value = "Updating yt-dlp engine..."
            try {
                val result = YoutubeDL.getInstance()
                    .updateYoutubeDL(getApplication(), YoutubeDL.UpdateChannel.STABLE)
                _ytDlpUpdateStatus.value = when (result) {
                    YoutubeDL.UpdateStatus.DONE -> "yt-dlp updated to latest version."
                    YoutubeDL.UpdateStatus.ALREADY_UP_TO_DATE -> "yt-dlp is already up to date."
                    else -> "yt-dlp update completed."
                }
            } catch (e: Exception) {
                _ytDlpUpdateStatus.value = "Update failed: ${e.message ?: "Unknown error"}"
            }
        }
    }

    fun updateUrl(newUrl: String) {
        _urlInput.value = newUrl
        if (_extractionState.value.errorMessage != null) {
            _extractionState.update { it.copy(errorMessage = null) }
        }
    }

    fun clearUrl() {
        _urlInput.value = ""
        _extractionState.update { it.copy(errorMessage = null, completedFileName = null) }
    }

    fun selectFormat(format: AudioFormat) {
        _selectedFormat.value = format
    }

    fun selectQuality(quality: AudioQuality) {
        _selectedQuality.value = quality
    }

    fun setDefaultFormat(format: AudioFormat) {
        viewModelScope.launch {
            settingsStore.setDefaultFormat(format)
            _selectedFormat.value = format
        }
    }

    fun setDefaultQuality(quality: AudioQuality) {
        viewModelScope.launch {
            settingsStore.setDefaultQuality(quality)
            _selectedQuality.value = quality
        }
    }

    fun startExtraction() {
        val trimmedUrl = _urlInput.value.trim()
        if (!isValidYouTubeUrl(trimmedUrl)) {
            _extractionState.update {
                it.copy(
                    isRunning = false,
                    errorMessage = "Invalid URL. Please enter a valid YouTube video link."
                )
            }
            return
        }

        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val request = OneTimeWorkRequestBuilder<AudioExtractionWorker>()
            .setConstraints(constraints)
            .setInputData(
                workDataOf(
                    AudioExtractionWorker.KEY_URL to trimmedUrl,
                    AudioExtractionWorker.KEY_FORMAT to _selectedFormat.value.name,
                    AudioExtractionWorker.KEY_QUALITY to _selectedQuality.value.kbps
                )
            )
            .build()

        _extractionState.value = ExtractionUiState(
            isRunning = true,
            statusText = "Starting extraction...",
            progress = 0.02f
        )

        workManager.enqueueUniqueWork(
            AudioExtractionWorker.WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    fun cancelExtraction() {
        workManager.cancelUniqueWork(AudioExtractionWorker.WORK_NAME)
        _extractionState.update {
            it.copy(
                isRunning = false,
                statusText = "",
                progress = 0f,
                errorMessage = "Extraction cancelled."
            )
        }
    }

    private fun observeWorkProgress() {
        viewModelScope.launch {
            workManager.getWorkInfosForUniqueWorkFlow(AudioExtractionWorker.WORK_NAME)
                .collect { workInfos ->
                    val info = workInfos.firstOrNull() ?: return@collect
                    when (info.state) {
                        WorkInfo.State.ENQUEUED -> {
                            _extractionState.update {
                                it.copy(
                                    isRunning = true,
                                    statusText = "Waiting for network...",
                                    errorMessage = null
                                )
                            }
                        }
                        WorkInfo.State.RUNNING -> {
                            val p = info.progress
                            _extractionState.update { prev ->
                                prev.copy(
                                    isRunning = true,
                                    videoTitle = p.getString(AudioExtractionWorker.KEY_TITLE)
                                        ?.takeIf { it.isNotEmpty() } ?: prev.videoTitle,
                                    thumbnailUrl = p.getString(AudioExtractionWorker.KEY_THUMBNAIL)
                                        ?.takeIf { it.isNotEmpty() } ?: prev.thumbnailUrl,
                                    statusText = p.getString(AudioExtractionWorker.KEY_STATUS)
                                        ?: "Extracting...",
                                    progress = p.getFloat(AudioExtractionWorker.KEY_PROGRESS, prev.progress),
                                    fileSizeText = p.getString(AudioExtractionWorker.KEY_SIZE)
                                        ?.takeIf { it.isNotEmpty() } ?: prev.fileSizeText,
                                    errorMessage = null
                                )
                            }
                        }
                        WorkInfo.State.SUCCEEDED -> {
                            val out = info.outputData
                            val completedName = out.getString(AudioExtractionWorker.KEY_COMPLETED_NAME)
                            _extractionState.update {
                                it.copy(
                                    isRunning = false,
                                    progress = 1f,
                                    statusText = "Completed",
                                    completedFileName = completedName,
                                    errorMessage = null
                                )
                            }
                            refreshLibrary()
                        }
                        WorkInfo.State.FAILED -> {
                            val err = info.outputData.getString(AudioExtractionWorker.KEY_ERROR)
                                ?: "Extraction failed."
                            _extractionState.update {
                                it.copy(
                                    isRunning = false,
                                    progress = 0f,
                                    errorMessage = err
                                )
                            }
                        }
                        WorkInfo.State.CANCELLED -> {
                            _extractionState.update {
                                it.copy(
                                    isRunning = false,
                                    progress = 0f,
                                    errorMessage = "Extraction cancelled."
                                )
                            }
                        }
                        else -> Unit
                    }
                }
        }
    }

    fun refreshLibrary() {
        viewModelScope.launch {
            _libraryFiles.value = repository.loadSavedAudioFiles()
        }
    }

    fun deleteAudioFile(item: AudioFileItem) {
        viewModelScope.launch {
            playerManager.stopIfPlaying(item.uri)
            if (repository.deleteAudioFile(item)) {
                refreshLibrary()
            }
        }
    }

    fun shareAudioFile(item: AudioFileItem) {
        val context = getApplication<Application>()
        val mime = when (item.format.uppercase()) {
            "MP3" -> "audio/mpeg"
            "M4A" -> "audio/mp4"
            "WAV" -> "audio/wav"
            else -> "audio/*"
        }
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, item.uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, "Share Audio").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    fun openAudioFolder() {
        val context = getApplication<Application>()
        val folderUri = Uri.parse(
            "content://com.android.externalstorage.documents/document/primary%3A${Environment.DIRECTORY_DOWNLOADS}%2FAudio"
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(folderUri, DocumentsContract.Document.MIME_TYPE_DIR)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching {
            context.startActivity(intent)
        }.onFailure {
            val fallback = Intent(android.app.DownloadManager.ACTION_VIEW_DOWNLOADS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(fallback) }
        }
    }

    private fun isValidYouTubeUrl(url: String): Boolean {
        if (url.isBlank()) return false
        val regex = Regex(
            "^(https?://)?(www\\.|m\\.|music\\.)?(youtube\\.com/(watch\\?v=|shorts/|embed/|live/)|youtu\\.be/)[A-Za-z0-9_-]{11}.*$"
        )
        return regex.matches(url)
    }

    override fun onCleared() {
        super.onCleared()
        playerManager.release()
    }
}