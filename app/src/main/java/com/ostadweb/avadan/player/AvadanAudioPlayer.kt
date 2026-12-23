package com.ostadweb.avadan.player

import android.media.AudioAttributes
import android.media.MediaPlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File

data class PlayerState(
    val loadedFile: File? = null,
    val isPlaying: Boolean = false,
    val positionMs: Int = 0,
    val durationMs: Int = 0,
    val speed: Float = 1.0f
)

class AvadanAudioPlayer(private val scope: CoroutineScope) {
    private var mediaPlayer: MediaPlayer? = null
    private var tickerJob: Job? = null

    private val _state = MutableStateFlow(PlayerState())
    val state: StateFlow<PlayerState> = _state.asStateFlow()

    fun loadAndPlay(file: File) {
        releasePlayerOnly()
        val mp = MediaPlayer().apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            setDataSource(file.absolutePath)
            prepare()
            setOnCompletionListener {
                _state.value = _state.value.copy(isPlaying = false, positionMs = duration)
            }
        }
        mediaPlayer = mp
        val speed = _state.value.speed
        runCatching { mp.playbackParams = mp.playbackParams.setSpeed(speed) }
        mp.start()
        _state.value = PlayerState(
            loadedFile = file,
            isPlaying = true,
            positionMs = 0,
            durationMs = mp.duration.coerceAtLeast(1),
            speed = speed
        )
        startTicker()
    }

    fun togglePlayPause() {
        val mp = mediaPlayer ?: return
        if (mp.isPlaying) {
            mp.pause()
            _state.value = _state.value.copy(isPlaying = false, positionMs = mp.currentPosition)
        } else {
            runCatching { mp.playbackParams = mp.playbackParams.setSpeed(_state.value.speed) }
            mp.start()
            _state.value = _state.value.copy(isPlaying = true)
            startTicker()
        }
    }

    fun seekBy(deltaMs: Int) {
        val mp = mediaPlayer ?: return
        val target = (mp.currentPosition + deltaMs).coerceIn(0, mp.duration)
        mp.seekTo(target)
        _state.value = _state.value.copy(positionMs = target)
    }

    fun seekTo(positionMs: Int) {
        val mp = mediaPlayer ?: return
        val target = positionMs.coerceIn(0, mp.duration)
        mp.seekTo(target)
        _state.value = _state.value.copy(positionMs = target)
    }

    fun setSpeed(speed: Float) {
        val safe = speed.coerceIn(0.75f, 2.0f)
        _state.value = _state.value.copy(speed = safe)
        mediaPlayer?.let { mp ->
            val wasPlaying = mp.isPlaying
            runCatching { mp.playbackParams = mp.playbackParams.setSpeed(safe) }
            if (!wasPlaying && mp.isPlaying) mp.pause()
        }
    }

    fun cycleSpeed() {
        val speeds = listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
        val currentIdx = speeds.indexOfFirst { it == _state.value.speed }.takeIf { it >= 0 } ?: 1
        val nextSpeed = speeds[(currentIdx + 1) % speeds.size]
        _state.value = _state.value.copy(speed = nextSpeed)
        mediaPlayer?.let { mp ->
            val wasPlaying = mp.isPlaying
            runCatching { mp.playbackParams = mp.playbackParams.setSpeed(nextSpeed) }
            if (!wasPlaying && mp.isPlaying) mp.pause()
        }
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = scope.launch(Dispatchers.Main) {
            while (isActive) {
                val mp = mediaPlayer ?: break
                if (mp.isPlaying) {
                    _state.value = _state.value.copy(
                        positionMs = mp.currentPosition,
                        durationMs = mp.duration.coerceAtLeast(1)
                    )
                }
                delay(250L)
            }
        }
    }

    private fun releasePlayerOnly() {
        tickerJob?.cancel()
        mediaPlayer?.runCatching {
            if (isPlaying) stop()
            release()
        }
        mediaPlayer = null
    }

    fun release() {
        releasePlayerOnly()
        _state.value = PlayerState()
    }
}
