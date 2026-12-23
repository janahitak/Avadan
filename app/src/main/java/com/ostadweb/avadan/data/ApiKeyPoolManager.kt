package com.ostadweb.avadan.data

import kotlinx.coroutines.delay
import java.util.UUID
import kotlin.random.Random

/**
 * Manages 1 to 30 Gemini API keys with:
 * - Encrypted on-device persistence
 * - Sticky-Key selection (avoids aggressive per-request rotation)
 * - Graceful failover on HTTP 429 (rate limit) with Retry-After + cooldown + randomized jitter
 * - Automatic skipping of invalid (401/403) or disabled keys
 */
class ApiKeyPoolManager(private val storage: SecureStorage) {
    private val keys = mutableListOf<ApiKeyEntry>()
    private var activeKeyId: String? = null

    init {
        keys.addAll(storage.loadApiKeys())
        activeKeyId = storage.loadActiveKeyId()
        refreshExpiredCooldowns()
    }

    @Synchronized
    fun getAllKeys(): List<ApiKeyEntry> {
        refreshExpiredCooldowns()
        return keys.toList()
    }

    @Synchronized
    fun getActiveKeyId(): String? = activeKeyId

    @Synchronized
    fun addKey(label: String, rawKey: String): Result<ApiKeyEntry> {
        val cleaned = rawKey.trim()
        if (cleaned.isEmpty()) return Result.failure(IllegalArgumentException("کلید API نمی‌تواند خالی باشد."))
        if (keys.size >= AppCatalogs.MAX_API_KEYS) {
            return Result.failure(IllegalStateException("حداکثر ظرفیت ${AppCatalogs.MAX_API_KEYS} کلید پر شده است."))
        }
        if (keys.any { it.key == cleaned }) {
            return Result.failure(IllegalArgumentException("این کلید قبلاً در مخزن ثبت شده است."))
        }
        val safeLabel = label.trim().ifEmpty { "کلید ${keys.size + 1}" }
        val entry = ApiKeyEntry(
            id = UUID.randomUUID().toString(),
            label = safeLabel,
            key = cleaned
        )
        keys.add(entry)
        if (activeKeyId == null) activeKeyId = entry.id
        persist()
        return Result.success(entry)
    }

    @Synchronized
    fun addBulkKeys(multilineInput: String): Pair<Int, Int> {
        var added = 0
        var skipped = 0
        multilineInput.lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .forEach { line ->
                val parts = line.split(":", "=", limit = 2)
                val (label, keyVal) = if (parts.size == 2 && !parts[0].trim().startsWith("AIza")) {
                    parts[0].trim() to parts[1].trim()
                } else {
                    "" to line
                }
                if (addKey(label, keyVal).isSuccess) added++ else skipped++
            }
        return added to skipped
    }

    @Synchronized
    fun removeKey(id: String) {
        keys.removeAll { it.id == id }
        if (activeKeyId == id) {
            activeKeyId = keys.firstOrNull { it.enabled }?.id
        }
        persist()
    }

    @Synchronized
    fun toggleEnabled(id: String) {
        val idx = keys.indexOfFirst { it.id == id }
        if (idx == -1) return
        val item = keys[idx]
        val nextEnabled = !item.enabled
        keys[idx] = item.copy(
            enabled = nextEnabled,
            status = if (nextEnabled) ApiKeyStatus.READY else ApiKeyStatus.DISABLED
        )
        if (!nextEnabled && activeKeyId == id) {
            activeKeyId = keys.firstOrNull { it.enabled }?.id
        }
        persist()
    }

    @Synchronized
    fun replaceAllKeys(restoredKeys: List<ApiKeyEntry>) {
        keys.clear()
        keys.addAll(restoredKeys.take(AppCatalogs.MAX_API_KEYS))
        activeKeyId = keys.firstOrNull { it.enabled }?.id
        persist()
    }

    @Synchronized
    fun resetAllCooldowns() {
        for (i in keys.indices) {
            val k = keys[i]
            if (k.enabled && (k.status == ApiKeyStatus.COOLDOWN || k.status == ApiKeyStatus.INVALID)) {
                keys[i] = k.copy(
                    status = ApiKeyStatus.READY,
                    cooldownUntilMs = 0L,
                    consecutive429Count = 0,
                    lastError = null
                )
            }
        }
        persist()
    }

    @Synchronized
    fun selectNextHealthyKey(excludeIds: Set<String> = emptySet()): ApiKeyEntry? {
        val now = System.currentTimeMillis()
        refreshExpiredCooldowns(now)

        // 1. Sticky-key preference: stay on current active key if healthy
        val sticky = keys.firstOrNull {
            it.id == activeKeyId &&
                it.id !in excludeIds &&
                it.enabled &&
                it.status != ApiKeyStatus.INVALID &&
                it.cooldownUntilMs <= now
        }
        if (sticky != null) return sticky

        // 2. Otherwise pick the healthy enabled key used least recently
        val candidate = keys
            .filter {
                it.id !in excludeIds &&
                    it.enabled &&
                    it.status != ApiKeyStatus.INVALID &&
                    it.cooldownUntilMs <= now
            }
            .minByOrNull { it.lastUsedMs }

        if (candidate != null) {
            activeKeyId = candidate.id
            persist()
        }
        return candidate
    }

    @Synchronized
    fun markSuccess(id: String) {
        val now = System.currentTimeMillis()
        val idx = keys.indexOfFirst { it.id == id }
        if (idx == -1) return
        for (i in keys.indices) {
            if (keys[i].status == ApiKeyStatus.ACTIVE && keys[i].id != id) {
                keys[i] = keys[i].copy(status = ApiKeyStatus.READY)
            }
        }
        val item = keys[idx]
        keys[idx] = item.copy(
            status = ApiKeyStatus.ACTIVE,
            cooldownUntilMs = 0L,
            consecutive429Count = 0,
            successCount = item.successCount + 1,
            lastUsedMs = now,
            lastError = null
        )
        activeKeyId = id
        persist()
    }

    @Synchronized
    fun markRateLimited(id: String, retryAfterSec: Long?, reason: String) {
        val now = System.currentTimeMillis()
        val idx = keys.indexOfFirst { it.id == id }
        if (idx == -1) return
        val item = keys[idx]
        val hits = item.consecutive429Count + 1
        // Respect server Retry-After or apply progressive cooldown (65s -> 180s -> 360s)
        val cooldownSec = retryAfterSec?.coerceAtLeast(30L)
            ?: when (hits) {
                1 -> 65L
                2 -> 180L
                else -> 360L
            }
        keys[idx] = item.copy(
            status = ApiKeyStatus.COOLDOWN,
            cooldownUntilMs = now + cooldownSec * 1000L,
            consecutive429Count = hits,
            lastUsedMs = now,
            lastError = reason
        )
        if (activeKeyId == id) activeKeyId = null
        persist()
    }

    @Synchronized
    fun markInvalid(id: String, reason: String) {
        val idx = keys.indexOfFirst { it.id == id }
        if (idx == -1) return
        keys[idx] = keys[idx].copy(
            status = ApiKeyStatus.INVALID,
            lastUsedMs = System.currentTimeMillis(),
            lastError = reason
        )
        if (activeKeyId == id) activeKeyId = null
        persist()
    }

    suspend fun <T> executeWithFailover(
        onKeySwitch: ((String) -> Unit)? = null,
        block: suspend (ApiKeyEntry) -> KeyCallOutcome<T>
    ): Result<T> {
        val tried = mutableSetOf<String>()
        var lastErrorMsg = "هیچ کلید API فعالی در مخزن وجود ندارد. لطفاً حداقل یک کلید اضافه کنید."

        while (true) {
            val candidate = selectNextHealthyKey(excludeIds = tried)
                ?: return Result.failure(IllegalStateException(lastErrorMsg))

            if (tried.isNotEmpty()) {
                // Gentle randomized delay before switching keys to avoid bursty traffic patterns
                val jitterMs = Random.nextLong(650L, 1450L)
                onKeySwitch?.invoke("جابه‌جایی ایمن به «${candidate.label}» پس از مکث کوتاه...")
                delay(jitterMs)
            }

            tried.add(candidate.id)
            when (val outcome = block(candidate)) {
                is KeyCallOutcome.Success -> {
                    markSuccess(candidate.id)
                    return Result.success(outcome.data)
                }
                is KeyCallOutcome.RateLimited -> {
                    markRateLimited(candidate.id, outcome.retryAfterSec, outcome.message)
                    lastErrorMsg = "کلید «${candidate.label}» به محدودیت رسید: ${outcome.message}"
                }
                is KeyCallOutcome.InvalidKey -> {
                    markInvalid(candidate.id, outcome.message)
                    lastErrorMsg = "کلید «${candidate.label}» نامعتبر است: ${outcome.message}"
                }
                is KeyCallOutcome.FatalError -> {
                    return Result.failure(IllegalStateException(outcome.message))
                }
            }
        }
    }

    private fun refreshExpiredCooldowns(now: Long = System.currentTimeMillis()) {
        var changed = false
        for (i in keys.indices) {
            val k = keys[i]
            if (k.enabled && k.status == ApiKeyStatus.COOLDOWN && k.cooldownUntilMs <= now) {
                keys[i] = k.copy(status = ApiKeyStatus.READY, cooldownUntilMs = 0L)
                changed = true
            }
        }
        if (changed) persist()
    }

    private fun persist() {
        storage.saveApiKeys(keys)
        storage.saveActiveKeyId(activeKeyId)
    }
}

sealed class KeyCallOutcome<out T> {
    data class Success<T>(val data: T) : KeyCallOutcome<T>()
    data class RateLimited(val retryAfterSec: Long?, val message: String) : KeyCallOutcome<Nothing>()
    data class InvalidKey(val message: String) : KeyCallOutcome<Nothing>()
    data class FatalError(val message: String) : KeyCallOutcome<Nothing>()
}
