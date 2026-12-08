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
    private val exoPlayer = ExoPlayer.Builder(context).build()

    private val _playingUri = MutableStateFlow<Uri?>(null)
    val playingUri: StateFlow<Uri?> = _playingUri.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    init {
        exoPlayer.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                _isPlaying.value = playing
            }

            override fun onPlaybackStateChanged(state: Int) {
                if (state == Player.STATE_ENDED) {
                    _isPlaying.value = false
                    _playingUri.value = null
                }
            }
        })
    }

    fun togglePlayPause(uri: Uri) {
        if (_playingUri.value == uri) {
            if (exoPlayer.isPlaying) {
                exoPlayer.pause()
            } else {
                exoPlayer.play()
            }
        } else {
            _playingUri.value = uri
            exoPlayer.setMediaItem(MediaItem.fromUri(uri))
            exoPlayer.prepare()
            exoPlayer.play()
        }
    }

    fun stopIfPlaying(uri: Uri) {
        if (_playingUri.value == uri) {
            exoPlayer.stop()
            _playingUri.value = null
            _isPlaying.value = false
        }
    }

    fun release() {
        exoPlayer.release()
    }
}