package com.audioforge.app

import android.app.Application
import com.audioforge.app.playback.YoutubeDlManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AudioForgeApp : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        appScope.launch {
            YoutubeDlManager.ensureInitialized(this@AudioForgeApp)
        }
    }
}