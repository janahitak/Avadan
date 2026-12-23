package com.ostadweb.avadan.data

import android.content.ContentValues
import android.content.Context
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

            // Locate 'data' subchunk safely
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

    fun buildWavFromPcmChunks(
        pcmChunks: List<Pair<ByteArray, Int>>,
        targetSampleRate: Int
    ): ByteArray {
        val merged = ByteArrayOutputStream()
        for ((pcm, rate) in pcmChunks) {
            val normalized = resamplePcm16Mono(pcm, rate, targetSampleRate)
            merged.write(normalized)
        }
        val pcmData = merged.toByteArray()
        return wrapPcmAsWav(pcmData, targetSampleRate, channels = 1, bitsPerSample = 16)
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
            putShort(1.toShort()) // PCM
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

    fun writeToCacheFile(context: Context, wavBytes: ByteArray): File {
        val dir = File(context.cacheDir, "audio").apply { mkdirs() }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val file = File(dir, "avadan_$stamp.wav")
        FileOutputStream(file).use { it.write(wavBytes) }
        return file
    }

    fun saveToPublicDownloads(context: Context, sourceFile: File): Result<String> {
        return runCatching {
            val fileName = sourceFile.name
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                    put(MediaStore.Downloads.MIME_TYPE, "audio/wav")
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
