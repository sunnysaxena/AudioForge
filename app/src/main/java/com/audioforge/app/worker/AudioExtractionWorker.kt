package com.audioforge.app.worker

import android.content.Context
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.audioforge.app.AudioForgeApp
import com.audioforge.app.data.AudioFormat
import com.audioforge.app.data.AudioRepository
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import java.io.File
import java.util.UUID

class AudioExtractionWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    private val repository = AudioRepository(appContext)

    override suspend fun doWork(): Result {
        val url = inputData.getString(KEY_URL) ?: return Result.failure(
            workDataOf(KEY_ERROR to "Missing video URL.")
        )
        val formatName = inputData.getString(KEY_FORMAT) ?: AudioFormat.MP3.name
        val format = runCatching { AudioFormat.valueOf(formatName) }.getOrDefault(AudioFormat.MP3)
        val qualityKbps = inputData.getInt(KEY_QUALITY, 192)

        if (!repository.hasEnoughStorage()) {
            return Result.failure(workDataOf(KEY_ERROR to "Insufficient storage space on device."))
        }

        val workDir = File(applicationContext.cacheDir, "extract_${UUID.randomUUID()}").apply { mkdirs() }
        val processId = id.toString()

        try {
            setForeground(createForegroundInfo("Preparing yt-dlp engine..."))
            setProgress(workDataOf(KEY_STATUS to "Updating yt-dlp engine...", KEY_PROGRESS to 0.03f))

            // Update yt-dlp at runtime if needed so outdated bundled binaries don't fail
            runCatching {
                YoutubeDL.getInstance()
                    .updateYoutubeDL(applicationContext, YoutubeDL.UpdateChannel.STABLE)
            }

            if (isStopped) {
                return Result.failure(workDataOf(KEY_ERROR to "Extraction cancelled."))
            }

            setForeground(createForegroundInfo("Fetching video metadata..."))
            setProgress(workDataOf(KEY_STATUS to "Fetching video info...", KEY_PROGRESS to 0.08f))

            val infoRequest = YoutubeDLRequest(url).apply {
                addOption("--no-playlist")
                addOption("--no-warnings")
            }
            val videoInfo = YoutubeDL.getInstance().getInfo(infoRequest)
            val videoTitle = videoInfo.title ?: "Extracted Audio"
            val thumbnailUrl = videoInfo.thumbnail

            if (isStopped) {
                YoutubeDL.getInstance().destroyProcessById(processId)
                return Result.failure(workDataOf(KEY_ERROR to "Extraction cancelled."))
            }

            setForeground(createForegroundInfo("Extracting: $videoTitle"))
            setProgress(
                workDataOf(
                    KEY_TITLE to videoTitle,
                    KEY_THUMBNAIL to (thumbnailUrl ?: ""),
                    KEY_STATUS to "Downloading & converting to ${format.label}...",
                    KEY_PROGRESS to 0.15f
                )
            )

            val outputTemplate = File(workDir, "%(title)s.%(ext)s").absolutePath
            val downloadRequest = YoutubeDLRequest(url).apply {
                addOption("--no-playlist")
                addOption("--no-warnings")
                addOption("-x")
                addOption("--audio-format", format.ext)
                if (format == AudioFormat.MP3) {
                    addOption("--audio-quality", "${qualityKbps}K")
                }
                addOption("-o", outputTemplate)
            }

            YoutubeDL.getInstance().execute(downloadRequest, processId) { progress, _, line ->
                if (isStopped) {
                    YoutubeDL.getInstance().destroyProcessById(processId)
                } else if (!line.contains("WARNING:", ignoreCase = true)) {
                    val normalized = if (progress >= 0f) {
                        (0.15f + (progress / 100f) * 0.75f).coerceIn(0.15f, 0.90f)
                    } else {
                        0.5f
                    }
                    val sizeMatch = Regex("of\\s+~?([0-9.]+[KMG]iB)")
                        .find(line)?.groupValues?.getOrNull(1) ?: ""
                    setProgressAsync(
                        workDataOf(
                            KEY_TITLE to videoTitle,
                            KEY_THUMBNAIL to (thumbnailUrl ?: ""),
                            KEY_STATUS to "Extracting audio (${if (progress >= 0f) "${progress.toInt()}%" else "processing"})...",
                            KEY_PROGRESS to normalized,
                            KEY_SIZE to sizeMatch
                        )
                    )
                }
            }

            if (isStopped) {
                return Result.failure(workDataOf(KEY_ERROR to "Extraction cancelled."))
            }

            setProgress(
                workDataOf(
                    KEY_TITLE to videoTitle,
                    KEY_THUMBNAIL to (thumbnailUrl ?: ""),
                    KEY_STATUS to "Saving to Downloads/Audio...",
                    KEY_PROGRESS to 0.95f
                )
            )

            val extractedFile = workDir.listFiles()?.firstOrNull { it.isFile && it.length() > 0 }
                ?: return Result.failure(workDataOf(KEY_ERROR to "Conversion failed: output file missing."))

            val savedUri = repository.saveToDownloadsAudio(extractedFile, videoTitle, format)
            val finalName = "$videoTitle.${format.ext}"

            return Result.success(
                workDataOf(
                    KEY_TITLE to videoTitle,
                    KEY_COMPLETED_NAME to finalName,
                    KEY_SAVED_URI to savedUri.toString()
                )
            )
        } catch (e: Exception) {
            return Result.failure(workDataOf(KEY_ERROR to mapExceptionToFriendlyMessage(e)))
        } finally {
            workDir.deleteRecursively()
        }
    }

    private fun mapExceptionToFriendlyMessage(e: Exception): String {
        val msg = e.message.orEmpty().lowercase()
        return when {
            isStopped || "interrupt" in msg || "destroy" in msg -> "Extraction cancelled."
            "private video" in msg || "unavailable" in msg -> "This video is private or unavailable."
            "unable to resolve host" in msg || "network" in msg || "timed out" in msg ->
                "Network connection failed. Please check your internet connection."
            "unsupported url" in msg -> "Unsupported video URL."
            "no space" in msg || "enospc" in msg -> "Insufficient storage space on device."
            "ffmpeg" in msg || "postprocessing" in msg -> "Audio conversion failed."
            "older than 90 days" in msg ->
                "yt-dlp is outdated and could not complete extraction. Try updating yt-dlp in Settings and retry."
            else -> "Extraction failed: ${e.message ?: "Unknown error"}"
        }
    }

    private fun createForegroundInfo(contentText: String): ForegroundInfo {
        val notification = NotificationCompat.Builder(
            applicationContext,
            AudioForgeApp.EXTRACTION_CHANNEL_ID
        )
            .setContentTitle("AudioForge")
            .setContentText(contentText)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setOngoing(true)
            .build()

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ForegroundInfo(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            ForegroundInfo(NOTIFICATION_ID, notification)
        }
    }

    companion object {
        const val WORK_NAME = "audioforge_extraction_work"
        const val NOTIFICATION_ID = 1001

        const val KEY_URL = "key_url"
        const val KEY_FORMAT = "key_format"
        const val KEY_QUALITY = "key_quality"

        const val KEY_TITLE = "key_title"
        const val KEY_THUMBNAIL = "key_thumbnail"
        const val KEY_STATUS = "key_status"
        const val KEY_PROGRESS = "key_progress"
        const val KEY_SIZE = "key_size"
        const val KEY_ERROR = "key_error"
        const val KEY_COMPLETED_NAME = "key_completed_name"
        const val KEY_SAVED_URI = "key_saved_uri"
    }
}