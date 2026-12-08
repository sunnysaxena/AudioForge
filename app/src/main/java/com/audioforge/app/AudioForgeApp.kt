package com.audioforge.app

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import android.util.Log
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AudioForgeApp : Application() {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        appScope.launch {
            try {
                YoutubeDL.getInstance().init(this@AudioForgeApp)
                FFmpeg.getInstance().init(this@AudioForgeApp)
            } catch (e: Exception) {
                Log.e("AudioForgeApp", "Failed to initialize yt-dlp / FFmpeg", e)
            }
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                EXTRACTION_CHANNEL_ID,
                "Audio Extraction",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Shows progress while extracting audio"
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    companion object {
        const val EXTRACTION_CHANNEL_ID = "audioforge_extraction_channel"
    }
}