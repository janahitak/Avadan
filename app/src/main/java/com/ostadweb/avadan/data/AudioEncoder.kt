package com.ostadweb.avadan.data

import android.content.ContentValues
import android.content.Context
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object AudioEncoder {
    private const val DEFAULT_INPUT_RATE = 24000

    fun getLibraryDir(context: Context): File =
        File(context.filesDir, "audio_library").apply { mkdirs() }

    /**
     * Extracts raw 16-bit mono PCM bytes from either a RIFF/WAV blob or raw PCM blob.
     */
    fun extractPcmBytes(audioBytes: ByteArray): Pair<ByteArray, Int> {
        if (audioBytes.size >= 44 &&
            audioBytes[0] == 'R'.code.toByte() &&
            audioBytes[1] == 'I'.code.toByte() &&
            audioBytes[2] == 'F'.code.toByte() &&
            audioBytes[3] == 'F'.code.toByte()
        ) {
            val sampleRate = ByteBuffer.wrap(audioBytes, 24, 4)
                .order(ByteOrder.LITTLE_ENDIAN)
                .int
                .takeIf { it in 8000..96000 } ?: DEFAULT_INPUT_RATE

            var offset = 12
            while (offset + 8 <= audioBytes.size) {
                val id = String(audioBytes, offset, 4, Charsets.US_ASCII)
                val size = ByteBuffer.wrap(audioBytes, offset + 4, 4)
                    .order(ByteOrder.LITTLE_ENDIAN)
                    .int
                if (id == "data") {
                    val start = offset + 8
                    val end = (start + size).coerceAtMost(audioBytes.size)
                    return audioBytes.copyOfRange(start, end) to sampleRate
                }
                offset += 8 + size.coerceAtLeast(0)
            }
            return audioBytes.copyOfRange(44, audioBytes.size) to sampleRate
        }
        return audioBytes to DEFAULT_INPUT_RATE
    }

    /**
     * Linear resampling for 16-bit signed mono PCM (e.g., 24000 Hz -> 16000 Hz).
     */
    fun resamplePcm16Mono(pcm: ByteArray, srcRate: Int, dstRate: Int): ByteArray {
        if (srcRate == dstRate || pcm.size < 4) return pcm
        val srcSamples = pcm.size / 2
        val dstSamples = ((srcSamples.toLong() * dstRate) / srcRate).toInt().coerceAtLeast(1)
        val srcBuf = ByteBuffer.wrap(pcm).order(ByteOrder.LITTLE_ENDIAN)
        val out = ByteArray(dstSamples * 2)
        val dstBuf = ByteBuffer.wrap(out).order(ByteOrder.LITTLE_ENDIAN)
        val ratio = srcRate.toDouble() / dstRate.toDouble()

        for (i in 0 until dstSamples) {
            val pos = i * ratio
            val idx = pos.toInt().coerceIn(0, srcSamples - 1)
            val nextIdx = (idx + 1).coerceAtMost(srcSamples - 1)
            val frac = pos - idx
            val s1 = srcBuf.getShort(idx * 2).toInt()
            val s2 = srcBuf.getShort(nextIdx * 2).toInt()
            val sample = (s1 + (s2 - s1) * frac).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            dstBuf.putShort(sample.toShort())
        }
        return out
    }

    fun mergePcmChunks(
        pcmChunks: List<Pair<ByteArray, Int>>,
        targetSampleRate: Int
    ): ByteArray {
        val merged = ByteArrayOutputStream()
        for ((pcm, rate) in pcmChunks) {
            val normalized = resamplePcm16Mono(pcm, rate, targetSampleRate)
            merged.write(normalized)
        }
        return merged.toByteArray()
    }

    fun wrapPcmAsWav(
        pcmData: ByteArray,
        sampleRate: Int,
        channels: Int = 1,
        bitsPerSample: Int = 16
    ): ByteArray {
        val byteRate = sampleRate * channels * bitsPerSample / 8
        val blockAlign = channels * bitsPerSample / 8
        val totalDataLen = pcmData.size + 36
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(totalDataLen)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16)
            putShort(1.toShort())
            putShort(channels.toShort())
            putInt(sampleRate)
            putInt(byteRate)
            putShort(blockAlign.toShort())
            putShort(bitsPerSample.toShort())
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(pcmData.size)
        }.array()

        return header + pcmData
    }

    /**
     * Native Android MediaCodec (AAC-LC) + MediaMuxer (.m4a) encoder for lightweight sharing.
     * Always run on Dispatchers.IO / Dispatchers.Default.
     */
    fun encodePcmToM4a(
        pcmData: ByteArray,
        sampleRate: Int,
        outputFile: File,
        bitRate: Int = 96_000
    ): Result<File> = runCatching {
        val mime = MediaFormat.MIMETYPE_AUDIO_AAC
        val format = MediaFormat.createAudioFormat(mime, sampleRate, 1).apply {
            setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
            setInteger(MediaFormat.KEY_BIT_RATE, bitRate)
            setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16384)
        }

        val codec = MediaCodec.createEncoderByType(mime)
        var muxer: MediaMuxer? = null
        var muxerStarted = false
        var trackIndex = -1

        try {
            codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            codec.start()
            muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)

            val bufferInfo = MediaCodec.BufferInfo()
            var inputOffset = 0
            var inputDone = false
            var outputDone = false
            val bytesPerSample = 2

            while (!outputDone) {
                if (!inputDone) {
                    val inIndex = codec.dequeueInputBuffer(10_000L)
                    if (inIndex >= 0) {
                        val inBuffer = codec.getInputBuffer(inIndex)
                        if (inBuffer != null) {
                            inBuffer.clear()
                            val remaining = pcmData.size - inputOffset
                            if (remaining <= 0) {
                                val ptsUs = (inputOffset.toLong() / bytesPerSample) * 1_000_000L / sampleRate
                                codec.queueInputBuffer(inIndex, 0, 0, ptsUs, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                inputDone = true
                            } else {
                                val chunkLen = remaining.coerceAtMost(inBuffer.capacity())
                                inBuffer.put(pcmData, inputOffset, chunkLen)
                                val ptsUs = (inputOffset.toLong() / bytesPerSample) * 1_000_000L / sampleRate
                                codec.queueInputBuffer(inIndex, 0, chunkLen, ptsUs, 0)
                                inputOffset += chunkLen
                            }
                        }
                    }
                }

                val outIndex = codec.dequeueOutputBuffer(bufferInfo, 10_000L)
                when {
                    outIndex == MediaCodec.INFO_TRY_AGAIN_LATER -> Unit
                    outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        if (!muxerStarted) {
                            trackIndex = muxer.addTrack(codec.outputFormat)
                            muxer.start()
                            muxerStarted = true
                        }
                    }
                    outIndex >= 0 -> {
                        val encoded = codec.getOutputBuffer(outIndex)
                        if (encoded != null && bufferInfo.size > 0 &&
                            (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0 &&
                            muxerStarted
                        ) {
                            encoded.position(bufferInfo.offset)
                            encoded.limit(bufferInfo.offset + bufferInfo.size)
                            muxer.writeSampleData(trackIndex, encoded, bufferInfo)
                        }
                        codec.releaseOutputBuffer(outIndex, false)
                        if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            outputDone = true
                        }
                    }
                }
            }
            if (!outputFile.exists() || outputFile.length() == 0L) {
                error("خروجی M4A خالی است.")
            }
            outputFile
        } finally {
            runCatching { codec.stop() }
            runCatching { codec.release() }
            if (muxerStarted) {
                runCatching { muxer?.stop() }
            }
            runCatching { muxer?.release() }
        }
    }

    /**
     * Saves merged PCM chunks persistently into app filesDir/audio_library as M4A (with WAV fallback) or WAV.
     */
    fun saveAudioToLibrary(
        context: Context,
        pcmChunks: List<Pair<ByteArray, Int>>,
        targetSampleRate: Int,
        requestedFormat: AudioExportFormat
    ): Pair<File, AudioExportFormat> {
        val dir = getLibraryDir(context)
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val pcmData = mergePcmChunks(pcmChunks, targetSampleRate)

        if (requestedFormat == AudioExportFormat.M4A) {
            val m4aFile = File(dir, "avadan_$stamp.m4a")
            val encoded = encodePcmToM4a(pcmData, targetSampleRate, m4aFile)
            if (encoded.isSuccess) {
                return m4aFile to AudioExportFormat.M4A
            } else {
                runCatching { m4aFile.delete() }
            }
        }

        val wavFile = File(dir, "avadan_$stamp.wav")
        val wavBytes = wrapPcmAsWav(pcmData, targetSampleRate, channels = 1, bitsPerSample = 16)
        FileOutputStream(wavFile).use { it.write(wavBytes) }
        return wavFile to AudioExportFormat.WAV
    }

    fun mimeTypeForFile(file: File): String =
        if (file.extension.equals("m4a", ignoreCase = true)) "audio/mp4" else "audio/wav"

    fun saveToPublicDownloads(context: Context, sourceFile: File): Result<String> {
        return runCatching {
            val fileName = sourceFile.name
            val mime = mimeTypeForFile(sourceFile)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                    put(MediaStore.Downloads.MIME_TYPE, mime)
                    put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/Avadan")
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: error("امکان ایجاد فایل در پوشه Downloads وجود نداشت.")
                resolver.openOutputStream(uri)?.use { out ->
                    sourceFile.inputStream().use { input -> input.copyTo(out) }
                } ?: error("خطا در نوشتن فایل صوتی.")
                values.clear()
                values.put(MediaStore.Downloads.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                "Downloads/Avadan/$fileName"
            } else {
                @Suppress("DEPRECATION")
                val dir = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                    "Avadan"
                ).apply { mkdirs() }
                val target = File(dir, fileName)
                sourceFile.copyTo(target, overwrite = true)
                target.absolutePath
            }
        }
    }
}
