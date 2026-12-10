package com.audioforge.app.data

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore

class AudioRepository(private val context: Context) {

    fun queryExtractedAudio(): List<AudioFileItem> {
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

                val uri: Uri = ContentUris.withAppendedId(collection, id)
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
}