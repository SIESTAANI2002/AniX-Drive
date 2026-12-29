package com.animesh.anix.drive.data.util

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class DailyQuotaInfo(
    val usedBytes: Long,
    val limitBytes: Long = DailyQuotaManager.DAILY_LIMIT_BYTES,
    val dateString: String,
    val accountId: String = "",
    val accountEmail: String? = null
) {
    val isUnlimited: Boolean
        get() = limitBytes < 0L

    val usedPercent: Float
        get() = if (limitBytes > 0L) (usedBytes.toFloat() / limitBytes.toFloat()).coerceIn(0f, 1f) else 0f

    val remainingBytes: Long
        get() = if (isUnlimited) Long.MAX_VALUE else (limitBytes - usedBytes).coerceAtLeast(0L)

    val formattedUsed: String
        get() = formatBytes(usedBytes)

    val formattedLimit: String
        get() = if (isUnlimited) "Unlimited" else formatBytes(limitBytes)

    val formattedRemaining: String
        get() = if (isUnlimited) "Unlimited" else formatBytes(remainingBytes)

    val limitGb: Long?
        get() = if (isUnlimited) null else (limitBytes / BYTES_PER_GB).coerceAtLeast(1L)

    companion object {
        const val BYTES_PER_GB: Long = 1024L * 1024L * 1024L

        fun formatBytes(bytes: Long): String {
            if (bytes <= 0) return "0 GB"
            val gb = bytes.toDouble() / (1024.0 * 1024.0 * 1024.0)
            return if (gb >= 1.0) {
                if (gb >= 1024.0) {
                    String.format(Locale.US, "%.1f TB", gb / 1024.0)
                } else {
                    String.format(Locale.US, "%.1f GB", gb)
                }
            } else {
                val mb = bytes.toDouble() / (1024.0 * 1024.0)
                String.format(Locale.US, "%.0f MB", mb)
            }
        }
    }
}

class DailyQuotaManager(context: Context) {

    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val dateFormat = SimpleDateFormat("yyyyMMdd", Locale.US)

    private val _currentActiveAccountId = MutableStateFlow<String>("")
    private val _currentActiveAccountEmail = MutableStateFlow<String?>(null)

    private val _quotaFlow = MutableStateFlow(
        DailyQuotaInfo(0L, getConfiguredDailyLimitBytes(), dateFormat.format(Date()))
    )
    val quotaFlow: StateFlow<DailyQuotaInfo> = _quotaFlow.asStateFlow()

    companion object {
        private const val PREFS_NAME = "drive_daily_quota"
        private const val PREFIX_CLONED_BYTES = "cloned_bytes_today_"
        private const val PREFIX_LAST_DATE = "last_clone_date_"
        private const val KEY_CUSTOM_LIMIT_BYTES = "custom_daily_limit_bytes"

        const val BYTES_PER_GB: Long = 1024L * 1024L * 1024L
        const val DAILY_LIMIT_BYTES: Long = 750L * BYTES_PER_GB
        const val UNLIMITED_LIMIT_BYTES: Long = -1L
        const val MAX_CUSTOM_LIMIT_GB: Long = 100_000L
    }

    private fun getTodayString(): String = dateFormat.format(Date())

    private fun getKeyUsed(accountId: String) = "${PREFIX_CLONED_BYTES}${accountId}"
    private fun getKeyDate(accountId: String) = "${PREFIX_LAST_DATE}${accountId}"

    @Synchronized
    fun getConfiguredDailyLimitBytes(): Long {
        val stored = prefs.getLong(KEY_CUSTOM_LIMIT_BYTES, DAILY_LIMIT_BYTES)
        return when {
            stored < 0L -> UNLIMITED_LIMIT_BYTES
            stored == 0L -> DAILY_LIMIT_BYTES
            else -> stored
        }
    }

    @Synchronized
    fun isUnlimitedEnabled(): Boolean = getConfiguredDailyLimitBytes() < 0L

    @Synchronized
    fun setCustomDailyLimitGb(limitGb: Long): DailyQuotaInfo {
        val clampedGb = limitGb.coerceIn(1L, MAX_CUSTOM_LIMIT_GB)
        val bytes = clampedGb * BYTES_PER_GB
        prefs.edit().putLong(KEY_CUSTOM_LIMIT_BYTES, bytes).apply()
        return refreshActiveQuotaFlow()
    }

    @Synchronized
    fun setUnlimitedDailyLimit(): DailyQuotaInfo {
        prefs.edit().putLong(KEY_CUSTOM_LIMIT_BYTES, UNLIMITED_LIMIT_BYTES).apply()
        return refreshActiveQuotaFlow()
    }

    @Synchronized
    fun resetDailyLimitToDefault(): DailyQuotaInfo {
        prefs.edit().putLong(KEY_CUSTOM_LIMIT_BYTES, DAILY_LIMIT_BYTES).apply()
        return refreshActiveQuotaFlow()
    }

    @Synchronized
    private fun refreshActiveQuotaFlow(): DailyQuotaInfo {
        val activeId = _currentActiveAccountId.value
        val activeEmail = _currentActiveAccountEmail.value
        val refreshed = getQuotaInfo(activeId, activeEmail)
        _quotaFlow.value = refreshed
        return refreshed
    }

    @Synchronized
    fun setActiveAccount(accountId: String, email: String?) {
        _currentActiveAccountId.value = accountId
        _currentActiveAccountEmail.value = email
        _quotaFlow.value = getQuotaInfo(accountId, email)
    }

    @Synchronized
    fun getQuotaInfo(accountId: String, accountEmail: String? = null): DailyQuotaInfo {
        val limitBytes = getConfiguredDailyLimitBytes()
        if (accountId.isBlank()) {
            return DailyQuotaInfo(0L, limitBytes, getTodayString(), "", null)
        }
        val today = getTodayString()
        val lastDateKey = getKeyDate(accountId)
        val bytesKey = getKeyUsed(accountId)

        val lastDate = prefs.getString(lastDateKey, "") ?: ""
        if (lastDate != today) {
            prefs.edit()
                .putString(lastDateKey, today)
                .putLong(bytesKey, 0L)
                .apply()
            return DailyQuotaInfo(0L, limitBytes, today, accountId, accountEmail)
        }
        val used = prefs.getLong(bytesKey, 0L)
        return DailyQuotaInfo(used, limitBytes, today, accountId, accountEmail)
    }

    @Synchronized
    fun getClonedBytesToday(accountId: String): Long {
        return getQuotaInfo(accountId).usedBytes
    }

    @Synchronized
    fun canClone(accountId: String, additionalBytes: Long): Boolean {
        val limitBytes = getConfiguredDailyLimitBytes()
        if (limitBytes < 0L) return true
        val currentUsed = getClonedBytesToday(accountId)
        return (currentUsed + additionalBytes) <= limitBytes
    }

    @Synchronized
    fun addClonedBytes(accountId: String, bytes: Long): DailyQuotaInfo {
        if (accountId.isBlank() || bytes <= 0) {
            return getQuotaInfo(accountId)
        }
        val limitBytes = getConfiguredDailyLimitBytes()
        val today = getTodayString()
        val lastDateKey = getKeyDate(accountId)
        val bytesKey = getKeyUsed(accountId)

        val lastDate = prefs.getString(lastDateKey, "") ?: ""
        val currentUsed = if (lastDate == today) {
            prefs.getLong(bytesKey, 0L)
        } else {
            0L
        }
        val newUsed = currentUsed + bytes
        prefs.edit()
            .putString(lastDateKey, today)
            .putLong(bytesKey, newUsed)
            .apply()

        val email = if (_currentActiveAccountId.value == accountId) _currentActiveAccountEmail.value else null
        val info = DailyQuotaInfo(newUsed, limitBytes, today, accountId, email)

        if (_currentActiveAccountId.value == accountId) {
            _quotaFlow.value = info
        }
        return info
    }

    @Synchronized
    fun resetToday(accountId: String) {
        if (accountId.isBlank()) return
        val limitBytes = getConfiguredDailyLimitBytes()
        val today = getTodayString()
        prefs.edit()
            .putString(getKeyDate(accountId), today)
            .putLong(getKeyUsed(accountId), 0L)
            .apply()
        if (_currentActiveAccountId.value == accountId) {
            _quotaFlow.value = DailyQuotaInfo(0L, limitBytes, today, accountId, _currentActiveAccountEmail.value)
        }
    }
}
