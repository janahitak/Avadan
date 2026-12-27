package com.ostadweb.avadan.data

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import java.io.File

/**
 * Lightweight in-app audio recorder producing compact M4A (AAC, 16kHz mono) clips
 * for multimodal Persian speech-to-text via Gemini API.
 */
class VoiceRecorderManager(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var outputFile: File? = null

    @Volatile
    var isRecording: Boolean = false
        private set

    fun startRecording(): Result<Unit> {
        cancel()
        return runCatching {
            val file = File(context.cacheDir, "avadan_voice_input_${System.currentTimeMillis()}.m4a")
            val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            mr.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioChannels(1)
                setAudioSamplingRate(16000)
                setAudioEncodingBitRate(64000)
                setOutputFile(file.absolutePath)
                prepare()
                start()
            }
            recorder = mr
            outputFile = file
            isRecording = true
        }.onFailure {
            cancel()
        }
    }

    fun stopAndReadBytes(): Result<ByteArray> {
        val currentRecorder = recorder
        val file = outputFile
        recorder = null
        outputFile = null
        isRecording = false

        if (currentRecorder == null || file == null) {
            return Result.failure(IllegalStateException("ضبط صدا فعال نیست."))
        }

        return runCatching {
            try {
                currentRecorder.stop()
            } finally {
                runCatching { currentRecorder.release() }
            }
            val bytes = if (file.exists()) file.readBytes() else ByteArray(0)
            runCatching { file.delete() }
            if (bytes.isEmpty()) error("صدایی ضبط نشد. لطفاً دوباره امتحان کنید.")
            bytes
        }.onFailure {
            runCatching { file.delete() }
        }
    }

    fun cancel() {
        val currentRecorder = recorder
        val file = outputFile
        recorder = null
        outputFile = null
        isRecording = false
        if (currentRecorder != null) {
            runCatching { currentRecorder.stop() }
            runCatching { currentRecorder.release() }
        }
        if (file != null) {
            runCatching { file.delete() }
        }
    }
}
