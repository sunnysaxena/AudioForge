package com.audioforge.app.data

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.media.MediaMetadataRetriever
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream

class AudioRepository(private val context: Context) {

    fun hasEnoughStorage(requiredBytes: Long = 50L * 1024 * 1024): Boolean {
        return context.cacheDir.usableSpace > requiredBytes
    }

    suspend fun saveToDownloadsAudio(
        sourceFile: File,
        desiredTitle: String,
        format: AudioFormat
    ): Uri = withContext(Dispatchers.IO) {
        val cleanTitle = desiredTitle
            .replace(Regex("[\\\\/:*?\"<>|]"), "_")
            .trim()
            .ifEmpty { "extracted_audio_${System.currentTimeMillis()}" }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val fileName = resolveUniqueNameApi29(cleanTitle, format.ext)
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, format.mimeType)
                put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/Audio")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }

            val collection = MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            val itemUri = resolver.insert(collection, values)
                ?: throw IllegalStateException("Unable to create MediaStore entry")

            try {
                resolver.openOutputStream(itemUri)?.use { out ->
                    FileInputStream(sourceFile).use { input ->
                        input.copyTo(out)
                    }
                } ?: throw IllegalStateException("Failed to open output stream")

                values.clear()
                values.put(MediaStore.Downloads.IS_PENDING, 0)
                resolver.update(itemUri, values, null, null)
                itemUri
            } catch (e: Exception) {
                resolver.delete(itemUri, null, null)
                throw e
            }
        } else {
            val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            val audioDir = File(downloadsDir, "Audio").apply { if (!exists()) mkdirs() }
            var targetFile = File(audioDir, "$cleanTitle.${format.ext}")
            var counter = 1
            while (targetFile.exists()) {
                targetFile = File(audioDir, "$cleanTitle ($counter).${format.ext}")
                counter++
            }
            sourceFile.copyTo(targetFile, overwrite = false)
            MediaScannerConnection.scanFile(
                context,
                arrayOf(targetFile.absolutePath),
                arrayOf(format.mimeType),
                null
            )
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", targetFile)
        }
    }

    private fun resolveUniqueNameApi29(baseName: String, ext: String): String {
        val resolver = context.contentResolver
        val collection = MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        var candidate = "$baseName.$ext"
        var index = 1

        while (true) {
            val selection =
                "${MediaStore.Downloads.DISPLAY_NAME} = ? AND ${MediaStore.Downloads.RELATIVE_PATH} LIKE ?"
            val args = arrayOf(candidate, "%${Environment.DIRECTORY_DOWNLOADS}/Audio%")
            val exists = resolver.query(
                collection,
                arrayOf(MediaStore.Downloads._ID),
                selection,
                args,
                null
            )?.use { it.count > 0 } ?: false

            if (!exists) return candidate
            candidate = "$baseName ($index).$ext"
            index++
        }
    }

    suspend fun loadSavedAudioFiles(): List<AudioFileItem> = withContext(Dispatchers.IO) {
        val items = mutableListOf<AudioFileItem>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val collection = MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            val projection = arrayOf(
                MediaStore.Downloads._ID,
                MediaStore.Downloads.DISPLAY_NAME,
                MediaStore.Downloads.SIZE,
                MediaStore.Downloads.DATE_ADDED
            )
            val selection =
                "${MediaStore.Downloads.RELATIVE_PATH} LIKE ? AND ${MediaStore.Downloads.IS_PENDING} = 0"
            val selectionArgs = arrayOf("%${Environment.DIRECTORY_DOWNLOADS}/Audio%")
            val sortOrder = "${MediaStore.Downloads.DATE_ADDED} DESC"

            context.contentResolver.query(collection, projection, selection, selectionArgs, sortOrder)
                ?.use { cursor ->
                    val idCol = cursor.getColumnIndexOrThrow(MediaStore.Downloads._ID)
                    val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Downloads.DISPLAY_NAME)
                    val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Downloads.SIZE)
                    val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Downloads.DATE_ADDED)

                    while (cursor.moveToNext()) {
                        val id = cursor.getLong(idCol)
                        val name = cursor.getString(nameCol) ?: continue
                        val ext = name.substringAfterLast('.', "").uppercase()
                        if (ext !in listOf("MP3", "M4A", "WAV")) continue

                        val uri = ContentUris.withAppendedId(collection, id)
                        val duration = extractDurationMs(uri)
                        items.add(
                            AudioFileItem(
                                id = id,
                                uri = uri,
                                displayName = name,
                                format = ext,
                                sizeBytes = cursor.getLong(sizeCol),
                                durationMs = duration,
                                dateAddedSec = cursor.getLong(dateCol)
                            )
                        )
                    }
                }
        } else {
            val audioDir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                "Audio"
            )
            audioDir.listFiles()
                ?.filter { it.isFile && it.extension.lowercase() in listOf("mp3", "m4a", "wav") }
                ?.sortedByDescending { it.lastModified() }
                ?.forEachIndexed { idx, file ->
                    val uri = FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        file
                    )
                    items.add(
                        AudioFileItem(
                            id = idx.toLong(),
                            uri = uri,
                            displayName = file.name,
                            format = file.extension.uppercase(),
                            sizeBytes = file.length(),
                            durationMs = extractDurationMs(uri),
                            dateAddedSec = file.lastModified() / 1000L
                        )
                    )
                }
        }
        items
    }

    private fun extractDurationMs(uri: Uri): Long {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
                ?: 0L
        } catch (_: Exception) {
            0L
        } finally {
            runCatching { retriever.release() }
        }
    }

    suspend fun deleteAudioFile(item: AudioFileItem): Boolean = withContext(Dispatchers.IO) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                context.contentResolver.delete(item.uri, null, null) > 0
            } else {
                val file = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                    "Audio/${item.displayName}"
                )
                file.delete()
            }
        } catch (_: Exception) {
            false
        }
    }
}