package com.audioforge.app.data

import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import java.io.File

class AudioLibraryRepository(private val context: Context) {

    fun listAudioFiles(): List<AudioFileItem> {
        val items = mutableListOf<AudioFileItem>()
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        } else {
            MediaStore.Files.getContentUri("external")
        }

        val projection = arrayOf(
            MediaStore.MediaColumns._ID,
            MediaStore.MediaColumns.DISPLAY_NAME,
            MediaStore.MediaColumns.SIZE,
            MediaStore.MediaColumns.DATE_ADDED
        )

        val selection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            "${MediaStore.MediaColumns.RELATIVE_PATH} LIKE ?"
        } else {
            "${MediaStore.MediaColumns.DATA} LIKE ?"
        }

        val selectionArgs = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            arrayOf("Download/Audio%")
        } else {
            arrayOf("%/Download/Audio/%")
        }

        val sortOrder = "${MediaStore.MediaColumns.DATE_ADDED} DESC"

        context.contentResolver.query(
            collection,
            projection,
            selection,
            selectionArgs,
            sortOrder
        )?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
            val nameCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)
            val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.SIZE)
            val dateCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DATE_ADDED)

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idCol)
                val name = cursor.getString(nameCol) ?: continue
                val ext = name.substringAfterLast('.', missingDelimiterValue = "").lowercase()
                if (ext !in setOf("mp3", "m4a", "wav", "opus", "ogg", "aac", "flac")) continue

                val uri = ContentUris.withAppendedId(collection, id)
                val size = cursor.getLong(sizeCol)
                val dateAdded = cursor.getLong(dateCol)

                items.add(
                    AudioFileItem(
                        uri = uri,
                        displayName = name,
                        format = ext,
                        sizeBytes = size,
                        dateAddedSec = dateAdded
                    )
                )
            }
        }

        return items
    }

    fun deleteFile(item: AudioFileItem): Boolean {
        return try {
            context.contentResolver.delete(item.uri, null, null) > 0
        } catch (_: Exception) {
            false
        }
    }

    fun shareFile(item: AudioFileItem) {
        val shareUri: Uri = if (item.uri.scheme == "file") {
            val file = File(item.uri.path ?: return)
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        } else {
            item.uri
        }

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "audio/*"
            putExtra(Intent.EXTRA_STREAM, shareUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, "Share Audio").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun openAudioFolder() {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            val audioDir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                "Audio"
            )
            if (!audioDir.exists()) audioDir.mkdirs()
            setDataAndType(Uri.fromFile(audioDir), "resource/folder")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            val fallback = Intent(Intent.ACTION_GET_CONTENT).apply {
                type = "audio/*"
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(fallback, "Audio Files").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }
}