package com.animesh.anix.drive.data.remote

import android.accounts.Account
import android.content.Context
import android.util.Log
import com.animesh.anix.drive.data.local.dao.AccountDao
import com.animesh.anix.drive.data.local.security.EncryptedTokenStorage
import com.google.android.gms.auth.GoogleAuthUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class TokenManager(
    private val context: Context,
    private val accountDao: AccountDao,
    private val tokenStorage: EncryptedTokenStorage,
    private val oAuthApiService: OAuthApiService
) {
    private val mutex = Mutex()

    suspend fun getValidBearerHeader(accountId: String, clientId: String? = null): Result<String> {
        return mutex.withLock {
            val cachedToken = tokenStorage.getAccessToken(accountId)
            val expiry = tokenStorage.getExpiry(accountId)
            val refreshToken = tokenStorage.getRefreshToken(accountId)

            val now = System.currentTimeMillis()
            // If token is still valid with a 2-minute safety window, return it
            if (!cachedToken.isNullOrEmpty() && (expiry == 0L || expiry > now + 120_000L)) {
                return@withLock Result.success("Bearer $cachedToken")
            }

            // 1. Try refreshing via OAuth endpoint if refresh token and client_id exist
            val effectiveClientId = clientId?.takeIf { it.isNotBlank() }
                ?: tokenStorage.getAccountOAuthClientId(accountId)
            val effectiveClientSecret = tokenStorage.getAccountOAuthClientSecret(accountId)
            if (!refreshToken.isNullOrEmpty() && !effectiveClientId.isNullOrEmpty()) {
                try {
                    val response = oAuthApiService.refreshToken(
                        clientId = effectiveClientId,
                        refreshToken = refreshToken,
                        clientSecret = effectiveClientSecret
                    )
                    if (response.isSuccessful && response.body() != null) {
                        val body = response.body()!!
                        val newAccessToken = body.accessToken
                        val newExpiresAt = now + ((body.expiresIn ?: 3600L) * 1000L)
                        val newRefreshToken = body.refreshToken ?: refreshToken
                        tokenStorage.saveTokens(accountId, newAccessToken, newRefreshToken, newExpiresAt)
                        return@withLock Result.success("Bearer $newAccessToken")
                    } else {
                        Log.w("TokenManager", "Failed to refresh token via OAuth endpoint: ${response.code()} ${response.errorBody()?.string()}")
                    }
                } catch (e: Exception) {
                    Log.e("TokenManager", "Exception refreshing token via OAuth endpoint", e)
                }
            }

            // 2. Try refreshing via native Google Play Services on device
            try {
                val freshToken = withContext(Dispatchers.IO) {
                    val androidAccount = Account(accountId, "com.google")
                    val scope = "oauth2:https://www.googleapis.com/auth/drive"
                    GoogleAuthUtil.getToken(context, androidAccount, scope)
                }
                if (!freshToken.isNullOrEmpty()) {
                    val newExpiresAt = now + 3500_000L // ~1 hour
                    tokenStorage.saveTokens(accountId, freshToken, refreshToken, newExpiresAt)
                    return@withLock Result.success("Bearer $freshToken")
                }
            } catch (e: Exception) {
                Log.d("TokenManager", "GoogleAuthUtil native token refresh fallback failed", e)
            }

            // 3. If we have a cached token, fallback to it
            if (!cachedToken.isNullOrEmpty()) {
                return@withLock Result.success("Bearer $cachedToken")
            }

            Result.failure(IllegalStateException("No valid token found for account: $accountId. Please re-authenticate."))
        }
    }

    suspend fun getActiveBearerHeader(clientId: String? = null): Result<String> {
        val activeAccount = accountDao.getActiveAccount()
            ?: return Result.failure(IllegalStateException("No active Drive account selected"))
        return getValidBearerHeader(activeAccount.id, clientId)
    }

    suspend fun getActiveAccountEmail(): String? {
        return accountDao.getActiveAccount()?.id
    }
}
