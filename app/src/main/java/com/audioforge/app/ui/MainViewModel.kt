package com.audioforge.app.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.asFlow
import androidx.lifecycle.viewModelScope
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.audioforge.app.data.AudioFileItem
import com.audioforge.app.data.AudioFormat
import com.audioforge.app.data.AudioLibraryRepository
import com.audioforge.app.data.AudioQuality
import com.audioforge.app.data.ExtractionUiState
import com.audioforge.app.playback.AudioPlayerManager
import com.audioforge.app.playback.YoutubeDlManager
import com.audioforge.app.worker.AudioExtractionWorker
import com.yausername.youtubedl_android.YoutubeDL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = application.getSharedPreferences("audioforge_prefs", Context.MODE_PRIVATE)
    private val workManager = WorkManager.getInstance(application)
    private val repository = AudioLibraryRepository(application)
    val playerManager = AudioPlayerManager(application)

    private val initialFormat = AudioFormat.entries.firstOrNull {
        it.id == prefs.getString("default_format", AudioFormat.MP3.id)
    } ?: AudioFormat.MP3

    private val initialQuality = AudioQuality.entries.firstOrNull {
        it.id == prefs.getString("default_quality", AudioQuality.Q192.id)
    } ?: AudioQuality.Q192

    private val _urlInput = MutableStateFlow("")
    val urlInput: StateFlow<String> = _urlInput.asStateFlow()

    private val _selectedFormat = MutableStateFlow(initialFormat)
    val selectedFormat: StateFlow<AudioFormat> = _selectedFormat.asStateFlow()

    private val _selectedQuality = MutableStateFlow(initialQuality)
    val selectedQuality: StateFlow<AudioQuality> = _selectedQuality.asStateFlow()

    private val _defaultFormat = MutableStateFlow(initialFormat)
    val defaultFormat: StateFlow<AudioFormat> = _defaultFormat.asStateFlow()

    private val _defaultQuality = MutableStateFlow(initialQuality)
    val defaultQuality: StateFlow<AudioQuality> = _defaultQuality.asStateFlow()

    private val _extractionState = MutableStateFlow(ExtractionUiState())
    val extractionState: StateFlow<ExtractionUiState> = _extractionState.asStateFlow()

    private val _libraryFiles = MutableStateFlow<List<AudioFileItem>>(emptyList())
    val libraryFiles: StateFlow<List<AudioFileItem>> = _libraryFiles.asStateFlow()

    private val _ytDlpUpdateStatus = MutableStateFlow<String?>(null)
    val ytDlpUpdateStatus: StateFlow<String?> = _ytDlpUpdateStatus.asStateFlow()

    private var activeWorkId: UUID? = null

    init {
        refreshLibrary()
    }

    fun updateUrl(value: String) {
        _urlInput.value = value
    }

    fun clearUrl() {
        _urlInput.value = ""
    }

    fun selectFormat(format: AudioFormat) {
        _selectedFormat.value = format
    }

    fun selectQuality(quality: AudioQuality) {
        _selectedQuality.value = quality
    }

    fun setDefaultFormat(format: AudioFormat) {
        _defaultFormat.value = format
        _selectedFormat.value = format
        prefs.edit().putString("default_format", format.id).apply()
    }

    fun setDefaultQuality(quality: AudioQuality) {
        _defaultQuality.value = quality
        _selectedQuality.value = quality
        prefs.edit().putString("default_quality", quality.id).apply()
    }

    fun startExtraction() {
        val rawUrl = _urlInput.value.trim()
        if (rawUrl.isBlank()) {
            _extractionState.value = ExtractionUiState(
                errorMessage = "Paste a video URL before extracting."
            )
            return
        }

        val request = OneTimeWorkRequestBuilder<AudioExtractionWorker>()
            .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
            .setInputData(
                workDataOf(
                    AudioExtractionWorker.KEY_URL to rawUrl,
                    AudioExtractionWorker.KEY_FORMAT to _selectedFormat.value.id,
                    AudioExtractionWorker.KEY_QUALITY to _selectedQuality.value.id
                )
            )
            .build()

        activeWorkId = request.id
        _extractionState.value = ExtractionUiState(
            isRunning = true,
            progress = 0.05f,
            statusText = "Queued extraction job..."
        )

        workManager.enqueueUniqueWork(
            "audioforge_extract_job",
            ExistingWorkPolicy.REPLACE,
            request
        )

        viewModelScope.launch {
            workManager.getWorkInfoByIdLiveData(request.id).asFlow().collectLatest { info ->
                if (info == null) return@collectLatest
                when (info.state) {
                    WorkInfo.State.ENQUEUED, WorkInfo.State.RUNNING -> {
                        val prog = info.progress.getFloat(AudioExtractionWorker.KEY_PROGRESS, 0.05f)
                        val status = info.progress.getString(AudioExtractionWorker.KEY_STATUS) ?: "Extracting..."
                        val title = info.progress.getString(AudioExtractionWorker.KEY_TITLE) ?: ""
                        val thumb = info.progress.getString(AudioExtractionWorker.KEY_THUMBNAIL)
                        _extractionState.value = ExtractionUiState(
                            isRunning = true,
                            progress = prog,
                            statusText = status,
                            videoTitle = title,
                            thumbnailUrl = thumb
                        )
                    }
                    WorkInfo.State.SUCCEEDED -> {
                        val completed = info.outputData.getString(AudioExtractionWorker.KEY_COMPLETED_FILE)
                        val title = info.outputData.getString(AudioExtractionWorker.KEY_TITLE) ?: ""
                        val thumb = info.outputData.getString(AudioExtractionWorker.KEY_THUMBNAIL)
                        _extractionState.value = ExtractionUiState(
                            isRunning = false,
                            progress = 1f,
                            statusText = "Completed",
                            videoTitle = title,
                            thumbnailUrl = thumb,
                            completedFileName = completed
                        )
                        refreshLibrary()
                    }
                    WorkInfo.State.FAILED, WorkInfo.State.CANCELLED -> {
                        val err = info.outputData.getString(AudioExtractionWorker.KEY_ERROR)
                            ?: if (info.state == WorkInfo.State.CANCELLED) "Extraction cancelled." else "Extraction failed."
                        _extractionState.value = ExtractionUiState(
                            isRunning = false,
                            errorMessage = err
                        )
                    }
                    else -> Unit
                }
            }
        }
    }

    fun cancelExtraction() {
        activeWorkId?.let { id ->
            runCatching { YoutubeDL.getInstance().destroyProcessById(id.toString()) }
            workManager.cancelWorkById(id)
        }
        _extractionState.value = ExtractionUiState(
            isRunning = false,
            errorMessage = "Extraction cancelled."
        )
    }

    fun updateYtDlpEngine() {
        viewModelScope.launch {
            _ytDlpUpdateStatus.value = "Updating yt-dlp engine..."
            val res = YoutubeDlManager.updateEngine(getApplication())
            _ytDlpUpdateStatus.value = res.fold(
                onSuccess = { status -> "yt-dlp updated ($status)" },
                onFailure = { err -> "Update failed: ${err.message ?: "failed to initialize"}" }
            )
        }
    }

    fun refreshLibrary() {
        viewModelScope.launch {
            _libraryFiles.value = withContext(Dispatchers.IO) {
                repository.listAudioFiles()
            }
        }
    }

    fun deleteAudioFile(item: AudioFileItem) {
        playerManager.stopIfPlaying(item.uri)
        viewModelScope.launch {
            val deleted = withContext(Dispatchers.IO) { repository.deleteFile(item) }
            if (deleted) refreshLibrary()
        }
    }

    fun shareAudioFile(item: AudioFileItem) {
        repository.shareFile(item)
    }

    fun openAudioFolder() {
        repository.openAudioFolder()
    }

    override fun onCleared() {
        playerManager.release()
        super.onCleared()
    }
    private val _selectedTabIndex = MutableStateFlow(0)
    val selectedTabIndex: StateFlow<Int> = _selectedTabIndex.asStateFlow()

    fun selectTab(index: Int) {
        _selectedTabIndex.value = index
    }

    fun consumeSharedUrl(sharedText: String?) {
        val extractedUrl = extractUrlFromText(sharedText) ?: return
        _urlInput.value = extractedUrl
        _extractionState.value = _extractionState.value.copy(errorMessage = null)
        _selectedTabIndex.value = 0
    }

    private fun extractUrlFromText(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val urlRegex = Regex("""https?://[^\s<>"]+""", RegexOption.IGNORE_CASE)
        return urlRegex.find(raw)?.value?.trimEnd('.', ',', ';', ')')
    }
}