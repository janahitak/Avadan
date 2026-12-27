package com.ostadweb.avadan.data

import android.accounts.Account
import android.content.Context
import android.content.Intent
import com.google.android.gms.auth.GoogleAuthUtil
import com.google.android.gms.auth.UserRecoverableAuthException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.SocketTimeoutException
import java.net.URLEncoder
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit

class DriveAuthRecoveryRequiredException(
    val recoveryIntent: Intent,
    message: String = "نیاز به تأیید مجوز دسترسی محدود به گوگل درایو است."
) : Exception(message)

class GoogleDriveSyncRepository(private val context: Context) {
    companion object {
        const val DRIVE_FILE_SCOPE = "https://www.googleapis.com/auth/drive.file"
        const val AVADAN_FOLDER_NAME = "آوادان"
        const val BACKUP_FILE_NAME = "avadan-backup-latest.json"
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
    }

    suspend fun uploadBackup(
        account: Account,
        document: AvadanBackupDocument
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatchingFriendly {
            val token = obtainAccessToken(account)
            val folderId = findOrCreateAvadanFolder(token)
            val existingFileId = findBackupFileId(token, folderId)
            val jsonBody = json.encodeToString(document)

            val boundary = "avadan_boundary_${System.currentTimeMillis()}"
            val metadata = JSONObject().apply {
                put("name", BACKUP_FILE_NAME)
                put("mimeType", "application/json")
                if (existingFileId == null) {
                    put("parents", JSONArray().put(folderId))
                }
            }.toString()

            val multipartBody = buildString {
                append("--").append(boundary).append("\r\n")
                append("Content-Type: application/json; charset=UTF-8\r\n\r\n")
                append(metadata).append("\r\n")
                append("--").append(boundary).append("\r\n")
                append("Content-Type: application/json; charset=UTF-8\r\n\r\n")
                append(jsonBody).append("\r\n")
                append("--").append(boundary).append("--")
            }

            val url = if (existingFileId == null) {
                "https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart&fields=id,name,modifiedTime"
            } else {
                "https://www.googleapis.com/upload/drive/v3/files/$existingFileId?uploadType=multipart&fields=id,name,modifiedTime"
            }

            val reqBuilder = Request.Builder()
                .url(url)
                .addHeader("Authorization", "Bearer $token")

            val body = multipartBody.toRequestBody("multipart/related; boundary=$boundary".toMediaType())
            val request = if (existingFileId == null) reqBuilder.post(body).build() else reqBuilder.patch(body).build()

            client.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) {
                    throw mapHttpError(resp.code, resp.body?.string().orEmpty())
                }
                "پشتیبان با موفقیت در پوشه «$AVADAN_FOLDER_NAME» گوگل درایو ذخیره شد."
            }
        }
    }

    suspend fun downloadLatestBackup(
        account: Account
    ): Result<AvadanBackupDocument> = withContext(Dispatchers.IO) {
        runCatchingFriendly {
            val token = obtainAccessToken(account)
            val folderId = findAvadanFolderId(token)
                ?: throw IllegalStateException("پوشه «$AVADAN_FOLDER_NAME» در گوگل درایو شما یافت نشد. ابتدا یک بار پشتیبان‌گیری انجام دهید.")
            val fileId = findBackupFileId(token, folderId)
                ?: throw IllegalStateException("فایل پشتیبانی داخل پوشه «$AVADAN_FOLDER_NAME» یافت نشد.")

            val request = Request.Builder()
                .url("https://www.googleapis.com/drive/v3/files/$fileId?alt=media")
                .addHeader("Authorization", "Bearer $token")
                .get()
                .build()

            client.newCall(request).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throw mapHttpError(resp.code, raw)
                }
                try {
                    val migrated = raw
                        .replace("\"DARK_LOW_GLARE\"", "\"ACCESSIBILITY_DARK\"")
                        .replace("\"AMOLED_BLACK\"", "\"ACCESSIBILITY_AMOLED\"")
                        .replace("\"YELLOW_ON_BLACK\"", "\"ACCESSIBILITY_AMOLED\"")
                    json.decodeFromString<AvadanBackupDocument>(migrated)
                } catch (_: Exception) {
                    throw IllegalStateException("فایل پشتیبان دریافت‌شده ناقص یا ناسازگار است؛ هیچ تغییری در برنامه اعمال نشد.")
                }
            }
        }
    }

    private fun obtainAccessToken(account: Account): String {
        return try {
            GoogleAuthUtil.getToken(context, account, "oauth2:$DRIVE_FILE_SCOPE")
        } catch (e: UserRecoverableAuthException) {
            val recoveryIntent = e.intent
            if (recoveryIntent != null) {
                throw DriveAuthRecoveryRequiredException(recoveryIntent)
            }
            throw IllegalStateException("مجوز دسترسی محدود به گوگل درایو (drive.file) هنوز تأیید نشده است. لطفاً دوباره وارد شوید.")
        }
    }

    private fun findAvadanFolderId(token: String): String? {
        val q = "name = '$AVADAN_FOLDER_NAME' and mimeType = 'application/vnd.google-apps.folder' and trashed = false"
        val encoded = URLEncoder.encode(q, "UTF-8")
        val req = Request.Builder()
            .url("https://www.googleapis.com/drive/v3/files?q=$encoded&spaces=drive&fields=files(id,name)&pageSize=5")
            .addHeader("Authorization", "Bearer $token")
            .get()
            .build()

        client.newCall(req).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) throw mapHttpError(resp.code, body)
            val files = JSONObject(body).optJSONArray("files") ?: return null
            if (files.length() == 0) return null
            return files.getJSONObject(0).optString("id").takeIf { it.isNotBlank() }
        }
    }

    private fun findOrCreateAvadanFolder(token: String): String {
        findAvadanFolderId(token)?.let { return it }
        val payload = JSONObject().apply {
            put("name", AVADAN_FOLDER_NAME)
            put("mimeType", "application/vnd.google-apps.folder")
        }.toString()

        val req = Request.Builder()
            .url("https://www.googleapis.com/drive/v3/files?fields=id")
            .addHeader("Authorization", "Bearer $token")
            .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()

        client.newCall(req).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) throw mapHttpError(resp.code, body)
            return JSONObject(body).getString("id")
        }
    }

    private fun findBackupFileId(token: String, folderId: String): String? {
        val q = "name = '$BACKUP_FILE_NAME' and '$folderId' in parents and trashed = false"
        val encoded = URLEncoder.encode(q, "UTF-8")
        val req = Request.Builder()
            .url("https://www.googleapis.com/drive/v3/files?q=$encoded&spaces=drive&fields=files(id,name,modifiedTime)&pageSize=5")
            .addHeader("Authorization", "Bearer $token")
            .get()
            .build()

        client.newCall(req).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) throw mapHttpError(resp.code, body)
            val files = JSONObject(body).optJSONArray("files") ?: return null
            if (files.length() == 0) return null
            return files.getJSONObject(0).optString("id").takeIf { it.isNotBlank() }
        }
    }

    private fun mapHttpError(code: Int, body: String): Exception {
        return when (code) {
            401 -> IllegalStateException("نشست حساب گوگل منقضی شده است. لطفاً دوباره وارد حساب گوگل شوید.")
            403 -> IllegalStateException("دسترسی به Google Drive API رد شد. مطمئن شوید Google Drive API در Google Cloud Console فعال است.")
            else -> {
                val msg = runCatching {
                    JSONObject(body).optJSONObject("error")?.optString("message")
                }.getOrNull().orEmpty()
                IllegalStateException("خطای گوگل درایو ($code)${if (msg.isNotBlank()) ": $msg" else ""}")
            }
        }
    }

    private inline fun <T> runCatchingFriendly(block: () -> T): Result<T> {
        return try {
            Result.success(block())
        } catch (e: DriveAuthRecoveryRequiredException) {
            Result.failure(e)
        } catch (_: UnknownHostException) {
            Result.failure(IllegalStateException("اتصال اینترنت برقرار نیست. لطفاً اینترنت گوشی را بررسی کنید."))
        } catch (_: SocketTimeoutException) {
            Result.failure(IllegalStateException("پاسخ‌دهی گوگل درایو طول کشید. لطفاً دوباره تلاش کنید."))
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.message ?: "خطای غیرمنتظره در ارتباط با گوگل درایو."))
        }
    }
}
