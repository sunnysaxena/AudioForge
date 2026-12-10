package com.audioforge.app.worker

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.ContentValues
import android.content.Context
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.audioforge.app.R
import com.audioforge.app.data.AudioFormat
import com.audioforge.app.data.AudioQuality
import com.audioforge.app.playback.YoutubeDlManager
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream

class AudioExtractionWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val url = inputData.getString(KEY_URL)?.trim().orEmpty()
        val formatId = inputData.getString(KEY_FORMAT) ?: AudioFormat.MP3.id
        val qualityId = inputData.getString(KEY_QUALITY) ?: AudioQuality.Q192.id

        if (url.isBlank()) {
            return@withContext Result.failure(
                workDataOf(KEY_ERROR to "Please enter a valid video URL.")
            )
        }

        val format = AudioFormat.entries.firstOrNull { it.id == formatId } ?: AudioFormat.MP3
        val quality = AudioQuality.entries.firstOrNull { it.id == qualityId } ?: AudioQuality.Q192

        setForeground(createForegroundInfo("Initializing extraction engine...", 0))

        YoutubeDlManager.ensureInitialized(applicationContext).getOrElse { initErr ->
            return@withContext Result.failure(
                workDataOf(KEY_ERROR to (initErr.message ?: "failed to initialize"))
            )
        }

        val stagingDir = File(applicationContext.cacheDir, "audioforge_staging_${System.currentTimeMillis()}")
        stagingDir.mkdirs()

        try {
            setProgressAsync(
                workDataOf(
                    KEY_PROGRESS to 0.10f,
                    KEY_STATUS to "Fetching metadata..."
                )
            )

            var title = "Extracted Audio"
            var thumbnail: String? = null
            try {
                val info = YoutubeDL.getInstance().getInfo(url)
                if (!info.title.isNullOrBlank()) title = info.title!!
                thumbnail = info.thumbnail
            } catch (_: Exception) {
                // Continue even if metadata fetch fails
            }

            setProgressAsync(
                workDataOf(
                    KEY_PROGRESS to 0.20f,
                    KEY_TITLE to title,
                    KEY_THUMBNAIL to thumbnail,
                    KEY_STATUS to "Downloading & converting (${format.label})..."
                )
            )

            val outputTemplate = File(stagingDir, "%(title)s.%(ext)s").absolutePath
            val request = YoutubeDLRequest(url).apply {
                addOption("-x")
                addOption("--audio-format", format.ext)
                if (format == AudioFormat.MP3) {
                    addOption("--audio-quality", "${quality.bitrateKbps}K")
                }
                addOption("--no-playlist")
                addOption("--no-mtime")
                addOption("-o", outputTemplate)
            }

            YoutubeDL.getInstance().execute(request, id.toString()) { progress, _, line ->
                if (isStopped) {
                    YoutubeDL.getInstance().destroyProcessById(id.toString())
                    return@execute
                }
                val normalized = (0.20f + (progress.coerceIn(0f, 100f) / 100f) * 0.70f)
                val pct = (normalized * 100).toInt()
                setProgressAsync(
                    workDataOf(
                        KEY_PROGRESS to normalized,
                        KEY_TITLE to title,
                        KEY_THUMBNAIL to thumbnail,
                        KEY_STATUS to (line?.take(70) ?: "Extracting audio... $pct%")
                    )
                )
            }

            if (isStopped) {
                YoutubeDL.getInstance().destroyProcessById(id.toString())
                return@withContext Result.failure(workDataOf(KEY_ERROR to "Extraction cancelled."))
            }

            val producedFile = stagingDir.listFiles()
                ?.maxByOrNull { it.lastModified() }
                ?: return@withContext Result.failure(
                    workDataOf(KEY_ERROR to "No audio file was produced.")
                )

            setProgressAsync(
                workDataOf(
                    KEY_PROGRESS to 0.95f,
                    KEY_TITLE to title,
                    KEY_THUMBNAIL to thumbnail,
                    KEY_STATUS to "Saving to Downloads/Audio..."
                )
            )

            val savedName = saveToDownloadsAudio(producedFile, format)
            setForeground(createForegroundInfo("Completed: $savedName", 100))

            Result.success(
                workDataOf(
                    KEY_PROGRESS to 1f,
                    KEY_TITLE to title,
                    KEY_THUMBNAIL to thumbnail,
                    KEY_COMPLETED_FILE to savedName,
                    KEY_STATUS to "Completed"
                )
            )
        } catch (e: Exception) {
            Result.failure(
                workDataOf(KEY_ERROR to (e.message ?: "Audio extraction failed."))
            )
        } finally {
            stagingDir.deleteRecursively()
        }
    }

    private fun saveToDownloadsAudio(sourceFile: File, format: AudioFormat): String {
        val baseName = sourceFile.nameWithoutExtension
            .replace(Regex("[\\\\/:*?\"<>|]"), "_")
            .trim()
            .ifBlank { "audio_${System.currentTimeMillis()}" }
        val finalName = "$baseName.${format.ext}"

        val mimeType = when (format) {
            AudioFormat.MP3 -> "audio/mpeg"
            AudioFormat.M4A -> "audio/mp4"
            AudioFormat.WAV -> "audio/wav"
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, finalName)
                put(MediaStore.Downloads.MIME_TYPE, mimeType)
                put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/Audio")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val resolver = applicationContext.contentResolver
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("MediaStore insert returned null")

            resolver.openOutputStream(uri)?.use { out ->
                FileInputStream(sourceFile).use { input ->
                    input.copyTo(out)
                }
            }

            values.clear()
            values.put(MediaStore.Downloads.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
        } else {
            val targetDir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                "Audio"
            )
            if (!targetDir.exists()) targetDir.mkdirs()
            val destFile = File(targetDir, finalName)
            sourceFile.copyTo(destFile, overwrite = true)
        }

        return finalName
    }

    private fun createForegroundInfo(contentText: String, progress: Int): ForegroundInfo {
        val channelId = "audioforge_extraction"
        val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Audio Extraction",
                NotificationManager.IMPORTANCE_LOW
            )
            manager.createNotificationChannel(channel)
        }

        val notification = NotificationCompat.Builder(applicationContext, channelId)
            .setContentTitle("AudioForge")
            .setContentText(contentText)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setOngoing(progress < 100)
            .setProgress(100, progress.coerceIn(0, 100), progress <= 0)
            .build()

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ForegroundInfo(
                1001,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            ForegroundInfo(1001, notification)
        }
    }

    companion object {
        const val KEY_URL = "key_url"
        const val KEY_FORMAT = "key_format"
        const val KEY_QUALITY = "key_quality"
        const val KEY_PROGRESS = "key_progress"
        const val KEY_STATUS = "key_status"
        const val KEY_TITLE = "key_title"
        const val KEY_THUMBNAIL = "key_thumbnail"
        const val KEY_COMPLETED_FILE = "key_completed_file"
        const val KEY_ERROR = "key_error"
    }
}