package com.ostadweb.avadan.data

import android.util.Base64
import java.security.SecureRandom
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

object BackupCrypto {
    private const val ITERATIONS = 100_000
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_BYTES = 16
    private const val IV_BYTES = 12
    private const val TAG_LENGTH_BITS = 128

    fun encrypt(plainText: String, passphrase: String): EncryptedBlob {
        require(passphrase.length >= 4) { "عبارت عبور رمزنگاری باید حداقل ۴ کاراکتر باشد." }
        val rng = SecureRandom()
        val salt = ByteArray(SALT_BYTES).also { rng.nextBytes(it) }
        val iv = ByteArray(IV_BYTES).also { rng.nextBytes(it) }
        val secretKey = deriveKey(passphrase, salt, ITERATIONS)

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, secretKey, GCMParameterSpec(TAG_LENGTH_BITS, iv))
        val encrypted = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))

        return EncryptedBlob(
            iterations = ITERATIONS,
            saltBase64 = Base64.encodeToString(salt, Base64.NO_WRAP),
            ivBase64 = Base64.encodeToString(iv, Base64.NO_WRAP),
            cipherTextBase64 = Base64.encodeToString(encrypted, Base64.NO_WRAP)
        )
    }

    fun decrypt(blob: EncryptedBlob, passphrase: String): Result<String> {
        if (passphrase.isEmpty()) {
            return Result.failure(IllegalArgumentException("برای بازیابی کلیدهای API رمزنگاری‌شده، عبارت عبور را وارد کنید."))
        }
        return try {
            val salt = Base64.decode(blob.saltBase64, Base64.NO_WRAP)
            val iv = Base64.decode(blob.ivBase64, Base64.NO_WRAP)
            val cipherBytes = Base64.decode(blob.cipherTextBase64, Base64.NO_WRAP)
            val secretKey = deriveKey(passphrase, salt, blob.iterations.coerceAtLeast(10_000))

            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(TAG_LENGTH_BITS, iv))
            val plain = cipher.doFinal(cipherBytes)
            Result.success(String(plain, Charsets.UTF_8))
        } catch (_: AEADBadTagException) {
            Result.failure(IllegalArgumentException("عبارت عبور اشتباه است. هیچ‌کدام از کلیدها یا تنظیمات فعلی شما تغییر نکرد."))
        } catch (e: Exception) {
            Result.failure(IllegalStateException("خطا در رمزگشایی فایل پشتیبان: ${e.localizedMessage ?: "ساختار نامعتبر"}"))
        }
    }

    private fun deriveKey(passphrase: String, salt: ByteArray, iterations: Int): SecretKeySpec {
        val spec = PBEKeySpec(passphrase.toCharArray(), salt, iterations, KEY_LENGTH_BITS)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val keyBytes = factory.generateSecret(spec).encoded
        return SecretKeySpec(keyBytes, "AES")
    }
}
