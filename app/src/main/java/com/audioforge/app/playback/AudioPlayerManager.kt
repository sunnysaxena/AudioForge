package com.audioforge.app.playback

import android.content.Context
import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class AudioPlayerManager(context: Context) {

    private val appContext = context.applicationContext

    private val _playingUri = MutableStateFlow<Uri?>(null)
    val playingUri: StateFlow<Uri?> = _playingUri.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val listener = object : Player.Listener {
        override fun onIsPlayingChanged(playing: Boolean) {
            _isPlaying.value = playing
            if (!playing && player?.playbackState == Player.STATE_ENDED) {
                _playingUri.value = null
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            if (playbackState == Player.STATE_ENDED) {
                _isPlaying.value = false
                _playingUri.value = null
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

    fun togglePlayPause(uri: Uri) {
        val exoPlayer = ensurePlayer()
        val currentActiveUri = _playingUri.value

        if (currentActiveUri == uri) {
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
        exoPlayer.stop()
        exoPlayer.clearMediaItems()
        exoPlayer.setMediaItem(MediaItem.fromUri(uri))
        exoPlayer.prepare()
        exoPlayer.play()
        _isPlaying.value = true
    }

    fun stopIfPlaying(uri: Uri) {
        if (_playingUri.value == uri) {
            player?.stop()
            player?.clearMediaItems()
            _isPlaying.value = false
            _playingUri.value = null
        }
    }

    fun release() {
        player?.removeListener(listener)
        player?.release()
        player = null
        _isPlaying.value = false
        _playingUri.value = null
    }
}