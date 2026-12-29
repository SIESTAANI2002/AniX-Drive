package com.animesh.anix.drive.data.local.security

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import java.util.Base64

class EncryptedTokenStorage(context: Context) {

    private val sharedPreferences: SharedPreferences = try {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()

        EncryptedSharedPreferences.create(
            context,
            "drive_cloner_secure_tokens",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    } catch (e: Exception) {
        // Fallback for environments where hardware keystore may have strict limitations
        context.getSharedPreferences("drive_cloner_tokens_fallback", Context.MODE_PRIVATE)
    }

    fun saveTokens(accountId: String, accessToken: String, refreshToken: String?, expiresAt: Long) {
        sharedPreferences.edit()
            .putString("access_${accountId}", accessToken)
            .putString("refresh_${accountId}", refreshToken)
            .putLong("expiry_${accountId}", expiresAt)
            .apply()
    }

    fun getAccessToken(accountId: String): String? {
        return sharedPreferences.getString("access_${accountId}", null)
    }

    fun getRefreshToken(accountId: String): String? {
        return sharedPreferences.getString("refresh_${accountId}", null)
    }

    fun getExpiry(accountId: String): Long {
        return sharedPreferences.getLong("expiry_${accountId}", 0L)
    }

    fun saveWorkerAdminKey(workerId: String, adminKey: String?) {
        val trimmed = adminKey?.trim().orEmpty()
        val editor = sharedPreferences.edit()
        if (trimmed.isEmpty()) {
            editor.remove("worker_admin_${workerId}")
        } else {
            editor.putString("worker_admin_${workerId}", trimmed)
        }
        editor.apply()
    }

    fun getWorkerAdminKey(workerId: String): String? {
        return sharedPreferences.getString("worker_admin_${workerId}", null)?.takeIf { it.isNotBlank() }
    }

    fun clearWorkerAdminKey(workerId: String) {
        sharedPreferences.edit()
            .remove("worker_admin_${workerId}")
            .apply()
    }

    fun saveWorkerNodeCredentials(workerId: String, username: String?, password: String?) {
        val cleanUser = username?.trim().orEmpty()
        val cleanPass = password.orEmpty()
        val editor = sharedPreferences.edit()
        if (cleanUser.isEmpty() && cleanPass.isEmpty()) {
            editor.remove("worker_user_${workerId}")
            editor.remove("worker_pass_${workerId}")
        } else {
            editor.putString("worker_user_${workerId}", cleanUser)
            editor.putString("worker_pass_${workerId}", cleanPass)
        }
        editor.apply()
    }

    fun getWorkerNodeUsername(workerId: String): String? {
        return sharedPreferences.getString("worker_user_${workerId}", null)?.takeIf { it.isNotBlank() }
    }

    fun getWorkerNodePassword(workerId: String): String? {
        return sharedPreferences.getString("worker_pass_${workerId}", null)?.takeIf { it.isNotBlank() }
    }

    fun getWorkerNodeAuthCookieValue(workerId: String): String? {
        val user = sharedPreferences.getString("worker_user_${workerId}", null).orEmpty()
        val pass = sharedPreferences.getString("worker_pass_${workerId}", null).orEmpty()
        if (user.isBlank() && pass.isBlank()) return null
        return Base64.getEncoder().encodeToString("$user:$pass".toByteArray(Charsets.UTF_8))
    }

    fun clearWorkerNodeCredentials(workerId: String) {
        sharedPreferences.edit()
            .remove("worker_user_${workerId}")
            .remove("worker_pass_${workerId}")
            .apply()
    }

    fun saveOAuthClientConfig(clientId: String, clientSecret: String?, clientType: String) {
        val cleanId = clientId.trim()
        val cleanSecret = clientSecret?.trim().orEmpty()
        val editor = sharedPreferences.edit()
        if (cleanId.isEmpty()) {
            editor.remove("saved_oauth_client_id")
            editor.remove("saved_oauth_client_secret")
        } else {
            editor.putString("saved_oauth_client_id", cleanId)
            if (cleanSecret.isEmpty()) {
                editor.remove("saved_oauth_client_secret")
            } else {
                editor.putString("saved_oauth_client_secret", cleanSecret)
            }
        }
        editor.putString("saved_oauth_client_type", clientType)
        editor.apply()
    }

    fun getSavedOAuthClientId(): String? {
        return sharedPreferences.getString("saved_oauth_client_id", null)?.takeIf { it.isNotBlank() }
    }

    fun getSavedOAuthClientSecret(): String? {
        return sharedPreferences.getString("saved_oauth_client_secret", null)?.takeIf { it.isNotBlank() }
    }

    fun getSavedOAuthClientType(): String {
        return sharedPreferences.getString("saved_oauth_client_type", "DESKTOP") ?: "DESKTOP"
    }

    fun clearOAuthClientConfig() {
        sharedPreferences.edit()
            .remove("saved_oauth_client_id")
            .remove("saved_oauth_client_secret")
            .remove("saved_oauth_client_type")
            .apply()
    }

    fun saveAccountOAuthClient(accountId: String, clientId: String, clientSecret: String?) {
        val cleanId = clientId.trim()
        val cleanSecret = clientSecret?.trim().orEmpty()
        val editor = sharedPreferences.edit()
        if (cleanId.isEmpty()) {
            editor.remove("oauth_client_id_${accountId}")
            editor.remove("oauth_client_secret_${accountId}")
        } else {
            editor.putString("oauth_client_id_${accountId}", cleanId)
            if (cleanSecret.isEmpty()) {
                editor.remove("oauth_client_secret_${accountId}")
            } else {
                editor.putString("oauth_client_secret_${accountId}", cleanSecret)
            }
        }
        editor.apply()
    }

    fun getAccountOAuthClientId(accountId: String): String? {
        return sharedPreferences.getString("oauth_client_id_${accountId}", null)?.takeIf { it.isNotBlank() }
    }

    fun getAccountOAuthClientSecret(accountId: String): String? {
        return sharedPreferences.getString("oauth_client_secret_${accountId}", null)?.takeIf { it.isNotBlank() }
    }

    fun setAllWorkersMergedMode(enabled: Boolean) {
        sharedPreferences.edit()
            .putBoolean("all_workers_merged_mode", enabled)
            .apply()
    }

    fun isAllWorkersMergedMode(): Boolean {
        return sharedPreferences.getBoolean("all_workers_merged_mode", false)
    }

    fun clearTokens(accountId: String) {
        sharedPreferences.edit()
            .remove("access_${accountId}")
            .remove("refresh_${accountId}")
            .remove("expiry_${accountId}")
            .remove("oauth_client_id_${accountId}")
            .remove("oauth_client_secret_${accountId}")
            .remove("worker_admin_${accountId}")
            .remove("worker_user_${accountId}")
            .remove("worker_pass_${accountId}")
            .apply()
    }
}
