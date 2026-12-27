package com.ostadweb.avadan.player

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class PlayerState(
    val loadedFile: File? = null,
    val loadedTitle: String = "",
    val isPlaying: Boolean = false,
    val isPreparing: Boolean = false,
    val positionMs: Int = 0,
    val durationMs: Int = 0,
    val speed: Float = 1.0f,
    val isDirectPlaying: Boolean = false,
    val directStatusLabel: String = ""
)

class AvadanAudioPlayer(private val scope: CoroutineScope) {
    private var mediaPlayer: MediaPlayer? = null
    private var tickerJob: Job? = null

    @Volatile
    private var activeAudioTrack: AudioTrack? = null

    private val _state = MutableStateFlow(PlayerState())
    val state: StateFlow<PlayerState> = _state.asStateFlow()

    fun loadAndPlay(file: File, title: String = file.nameWithoutExtension) {
        stopDirectPlayback()
        releasePlayerOnly()

        val speed = _state.value.speed
        _state.update {
            it.copy(
                loadedFile = file,
                loadedTitle = title,
                isPlaying = false,
                isPreparing = true,
                positionMs = 0,
                durationMs = 1
            )
        }

        val mp = MediaPlayer()
        mediaPlayer = mp
        try {
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            mp.setDataSource(file.absolutePath)
            mp.setOnPreparedListener { prepared ->
                if (mediaPlayer !== prepared) return@setOnPreparedListener
                runCatching { prepared.playbackParams = prepared.playbackParams.setSpeed(speed) }
                prepared.start()
                _state.update {
                    it.copy(
                        loadedFile = file,
                        loadedTitle = title,
                        isPlaying = true,
                        isPreparing = false,
                        positionMs = 0,
                        durationMs = prepared.duration.coerceAtLeast(1),
                        speed = speed
                    )
                }
                startTicker()
            }
            mp.setOnCompletionListener { completed ->
                if (mediaPlayer !== completed) return@setOnCompletionListener
                _state.update { it.copy(isPlaying = false, positionMs = completed.duration) }
            }
            mp.setOnErrorListener { _, _, _ ->
                _state.update { it.copy(isPlaying = false, isPreparing = false) }
                true
            }
            mp.prepareAsync()
        } catch (_: Exception) {
            releasePlayerOnly()
            _state.update { it.copy(isPlaying = false, isPreparing = false) }
        }
    }

    /**
     * Plays a single 16-bit mono PCM chunk directly from RAM via AudioTrack without writing any file to disk.
     * Suspends until playback of this chunk finishes or is cancelled/stopped.
     */
    suspend fun playPcmChunkDirect(
        pcmBytes: ByteArray,
        sampleRate: Int,
        label: String = "خوانش فوری بدون ذخیره فایل"
    ) = withContext(Dispatchers.IO) {
        if (pcmBytes.isEmpty()) return@withContext
        releasePlayerOnly()
        _state.update {
            it.copy(
                isPlaying = false,
                isDirectPlaying = true,
                directStatusLabel = label
            )
        }

        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(4096)

        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(minBuf * 2)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()

        activeAudioTrack = track
        try {
            val speed = _state.value.speed
            runCatching { track.playbackParams = track.playbackParams.setSpeed(speed) }
            track.play()
            var offset = 0
            val step = minBuf
            while (offset < pcmBytes.size && isActive && activeAudioTrack === track) {
                val len = (pcmBytes.size - offset).coerceAtMost(step)
                val written = track.write(pcmBytes, offset, len, AudioTrack.WRITE_BLOCKING)
                if (written <= 0) break
                offset += written
            }
            if (isActive && activeAudioTrack === track) {
                // Allow tail audio to drain cleanly
                delay(180L)
            }
        } finally {
            runCatching {
                if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                    track.pause()
                    track.flush()
                    track.stop()
                }
            }
            runCatching { track.release() }
            if (activeAudioTrack === track) {
                activeAudioTrack = null
            }
        }
    }

    fun finishDirectPlayback() {
        stopDirectPlayback()
    }

    fun stopDirectPlayback() {
        val track = activeAudioTrack
        activeAudioTrack = null
        if (track != null) {
            runCatching {
                track.pause()
                track.flush()
                track.stop()
                track.release()
            }
        }
        _state.update { it.copy(isDirectPlaying = false, directStatusLabel = "") }
    }

    fun togglePlayPause() {
        val mp = mediaPlayer ?: return
        if (_state.value.isPreparing) return
        if (mp.isPlaying) {
            mp.pause()
            _state.update { it.copy(isPlaying = false, positionMs = mp.currentPosition) }
        } else {
            runCatching { mp.playbackParams = mp.playbackParams.setSpeed(_state.value.speed) }
            mp.start()
            _state.update { it.copy(isPlaying = true) }
            startTicker()
        }
    }

    fun seekBy(deltaMs: Int) {
        val mp = mediaPlayer ?: return
        if (_state.value.isPreparing) return
        val target = (mp.currentPosition + deltaMs).coerceIn(0, mp.duration)
        mp.seekTo(target)
        _state.update { it.copy(positionMs = target) }
    }

    fun seekTo(positionMs: Int) {
        val mp = mediaPlayer ?: return
        if (_state.value.isPreparing) return
        val target = positionMs.coerceIn(0, mp.duration)
        mp.seekTo(target)
        _state.update { it.copy(positionMs = target) }
    }

    fun setSpeed(speed: Float) {
        val safe = speed.coerceIn(0.75f, 2.0f)
        _state.update { it.copy(speed = safe) }
        mediaPlayer?.let { mp ->
            if (!_state.value.isPreparing) {
                val wasPlaying = mp.isPlaying
                runCatching { mp.playbackParams = mp.playbackParams.setSpeed(safe) }
                if (!wasPlaying && mp.isPlaying) mp.pause()
            }
        }
        activeAudioTrack?.let { track ->
            runCatching { track.playbackParams = track.playbackParams.setSpeed(safe) }
        }
    }

    fun cycleSpeed() {
        val speeds = listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
        val currentIdx = speeds.indexOfFirst { it == _state.value.speed }.takeIf { it >= 0 } ?: 1
        val nextSpeed = speeds[(currentIdx + 1) % speeds.size]
        setSpeed(nextSpeed)
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = scope.launch(Dispatchers.Main) {
            while (isActive) {
                val mp = mediaPlayer ?: break
                val playing = runCatching { mp.isPlaying }.getOrDefault(false)
                if (playing) {
                    val pos = runCatching { mp.currentPosition }.getOrDefault(0)
                    val dur = runCatching { mp.duration }.getOrDefault(1).coerceAtLeast(1)
                    _state.update { it.copy(positionMs = pos, durationMs = dur) }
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
        stopDirectPlayback()
        releasePlayerOnly()
        _state.value = PlayerState()
    }
}
