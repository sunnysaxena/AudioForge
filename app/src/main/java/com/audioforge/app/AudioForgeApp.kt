package com.audioforge.app

import android.app.Application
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
        appScope.launch {
            try {
                YoutubeDL.getInstance().init(this@AudioForgeApp)
                FFmpeg.getInstance().init(this@AudioForgeApp)
            } catch (e: Exception) {
                Log.e("AudioForgeApp", "Failed to initialize YoutubeDL/FFmpeg", e)
            }
        }
    }
}