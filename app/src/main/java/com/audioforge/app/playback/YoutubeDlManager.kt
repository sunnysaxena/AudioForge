package com.audioforge.app.playback

import android.content.Context
import android.os.Build
import android.util.Log
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

object YoutubeDlManager {

    private const val TAG = "YoutubeDlManager"
    private val initMutex = Mutex()

    @Volatile
    private var isInitialized = false

    private val _lastInitError = MutableStateFlow<String?>(null)
    val lastInitError: StateFlow<String?> = _lastInitError.asStateFlow()

    fun diagnosticsSummary(): String {
        val primaryAbi = Build.SUPPORTED_ABIS.firstOrNull() ?: "unknown"
        val supportedAbis = Build.SUPPORTED_ABIS.joinToString(", ").ifBlank { "none" }
        val status = when {
            isInitialized -> "Initialized"
            _lastInitError.value != null -> "Failed"
            else -> "Not initialized yet"
        }
        return "Engine: $status | SDK: ${Build.VERSION.SDK_INT} | Primary ABI: $primaryAbi | Supported ABIs: $supportedAbis"
    }

    suspend fun ensureInitialized(context: Context): Result<Unit> = withContext(Dispatchers.IO) {
        if (isInitialized) {
            return@withContext Result.success(Unit)
        }

        initMutex.withLock {
            if (isInitialized) {
                return@withContext Result.success(Unit)
            }

            val appContext = context.applicationContext
            return@withContext try {
                YoutubeDL.getInstance().init(appContext)
                FFmpeg.getInstance().init(appContext)
                isInitialized = true
                _lastInitError.value = null
                Result.success(Unit)
            } catch (e: Throwable) {
                isInitialized = false
                Log.e(TAG, "YoutubeDL/FFmpeg init failed", e)
                val detail = buildString {
                    append(e.message ?: e.javaClass.simpleName)
                    e.cause?.message?.let { causeMsg ->
                        if (causeMsg.isNotBlank() && causeMsg != e.message) {
                            append(" (${e.cause?.javaClass?.simpleName}: $causeMsg)")
                        }
                    }
                }
                val message = "failed to initialize: $detail"
                _lastInitError.value = message
                Result.failure(IllegalStateException(message, e))
            }
        }
    }

    suspend fun updateEngine(context: Context): Result<String> = withContext(Dispatchers.IO) {
        ensureInitialized(context).getOrElse { return@withContext Result.failure(it) }

        return@withContext try {
            val status = YoutubeDL.getInstance().updateYoutubeDL(
                context.applicationContext,
                YoutubeDL.UpdateChannel.STABLE
            )
            _lastInitError.value = null
            Result.success(status?.name ?: "UPDATED")
        } catch (e: Throwable) {
            Log.e(TAG, "updateYoutubeDL failed", e)
            val detail = e.message ?: e.javaClass.simpleName
            val message = "failed to initialize: $detail"
            _lastInitError.value = message
            Result.failure(IllegalStateException(message, e))
        }
    }
}