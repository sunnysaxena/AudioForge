package com.audioforge.app.playback

import android.content.Context
import android.net.Uri
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class AudioPlayerManager(context: Context) {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var progressJob: Job? = null

    private val _playingUri = MutableStateFlow<Uri?>(null)
    val playingUri: StateFlow<Uri?> = _playingUri.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _positionMs = MutableStateFlow(0L)
    val positionMs: StateFlow<Long> = _positionMs.asStateFlow()

    private val _durationMs = MutableStateFlow(0L)
    val durationMs: StateFlow<Long> = _durationMs.asStateFlow()

    private val listener = object : Player.Listener {
        override fun onIsPlayingChanged(playing: Boolean) {
            _isPlaying.value = playing
            updateDurationFromPlayer()
            if (playing) {
                startProgressTicker()
            } else {
                stopProgressTicker()
                _positionMs.value = player?.currentPosition?.coerceAtLeast(0L) ?: 0L
                if (player?.playbackState == Player.STATE_ENDED) {
                    resetPlaybackState()
                }
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            updateDurationFromPlayer()
            if (playbackState == Player.STATE_ENDED) {
                resetPlaybackState()
            }
        }
    }

    private var player: ExoPlayer? = ExoPlayer.Builder(appContext).build().apply {
        addListener(listener)
    }

    private fun ensurePlayer(): ExoPlayer {
        return player ?: ExoPlayer.Builder(appContext).build().also { created ->
            created.addListener(listener)
            player = created
        }
    }

    private fun updateDurationFromPlayer() {
        val rawDuration = player?.duration ?: C.TIME_UNSET
        _durationMs.value = if (rawDuration != C.TIME_UNSET && rawDuration > 0L) rawDuration else 0L
    }

    private fun startProgressTicker() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive) {
                val p = player ?: break
                _positionMs.value = p.currentPosition.coerceAtLeast(0L)
                updateDurationFromPlayer()
                delay(250L)
            }
        }
    }

    private fun stopProgressTicker() {
        progressJob?.cancel()
        progressJob = null
    }

    private fun resetPlaybackState() {
        stopProgressTicker()
        _isPlaying.value = false
        _playingUri.value = null
        _positionMs.value = 0L
        _durationMs.value = 0L
    }

    fun togglePlayPause(uri: Uri) {
        val exoPlayer = ensurePlayer()
        if (_playingUri.value == uri) {
            if (exoPlayer.isPlaying) {
                exoPlayer.pause()
                _isPlaying.value = false
            } else {
                exoPlayer.play()
                _isPlaying.value = true
            }
            return
        }

        _playingUri.value = uri
        _positionMs.value = 0L
        _durationMs.value = 0L
        exoPlayer.stop()
        exoPlayer.clearMediaItems()
        exoPlayer.setMediaItem(MediaItem.fromUri(uri))
        exoPlayer.prepare()
        exoPlayer.play()
        _isPlaying.value = true
    }

    fun seekTo(position: Long) {
        val exoPlayer = player ?: return
        val clamped = position.coerceAtLeast(0L)
        exoPlayer.seekTo(clamped)
        _positionMs.value = clamped
    }

    fun stopIfPlaying(uri: Uri) {
        if (_playingUri.value == uri) {
            player?.stop()
            player?.clearMediaItems()
            resetPlaybackState()
        }
    }

    fun release() {
        stopProgressTicker()
        player?.removeListener(listener)
        player?.release()
        player = null
        resetPlaybackState()
    }
}