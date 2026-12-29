package com.animesh.anix.drive.data.repository

import android.accounts.Account
import android.content.Context
import android.content.Intent
import android.util.Log
import com.animesh.anix.drive.data.local.dao.AccountDao
import com.animesh.anix.drive.data.local.entity.DriveAccountEntity
import com.animesh.anix.drive.data.local.entity.toNodeIndexList
import com.animesh.anix.drive.data.local.entity.toNodeStorageString
import com.animesh.anix.drive.data.local.security.EncryptedTokenStorage
import com.animesh.anix.drive.data.remote.CloudflareWorkerClient
import com.animesh.anix.drive.data.remote.CloudflareWorkerProtocol
import com.animesh.anix.drive.data.remote.DriveApiService
import com.animesh.anix.drive.data.remote.InAppOAuthClientType
import com.animesh.anix.drive.data.remote.OAuthApiService
import com.animesh.anix.drive.data.remote.SavedOAuthClientConfig
import com.animesh.anix.drive.data.remote.TokenManager
import com.animesh.anix.drive.data.remote.WorkerConnectionTestResult
import com.animesh.anix.drive.domain.model.AccountSourceType
import com.animesh.anix.drive.domain.model.DriveAccount
import com.google.android.gms.auth.GoogleAuthUtil
import com.google.android.gms.auth.UserRecoverableAuthException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.UUID

class ConsentRequiredException(
    val intent: Intent?,
    val accountId: String,
    val displayName: String,
    val photoUrl: String?
) : Exception("Google Drive permission consent required for $accountId")

class DeveloperRegistrationRequiredException(
    val accountId: String,
    detail: String
) : Exception("Google Cloud OAuth Android registration mismatch for $accountId: $detail")

class AuthRepository(
    private val accountDao: AccountDao,
    private val tokenStorage: EncryptedTokenStorage,
    private val tokenManager: TokenManager,
    private val driveApiService: DriveApiService,
    private val oAuthApiService: OAuthApiService,
    private val cloudflareWorkerClient: CloudflareWorkerClient? = null
) {

    private val allWorkersModeFlow = MutableStateFlow(tokenStorage.isAllWorkersMergedMode())

    fun getAccountsFlow(): Flow<List<DriveAccount>> {
        return accountDao.getAllAccountsFlow().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    fun getWorkerDomainsFlow(): Flow<List<DriveAccount>> {
        return getAccountsFlow().map { accounts ->
            accounts.filter { it.isCloudflareWorker }
        }
    }

    suspend fun getWorkerDomains(): List<DriveAccount> {
        return accountDao.getAllAccounts().map { it.toDomain() }.filter { it.isCloudflareWorker }
    }

    fun getActiveAccountFlow(): Flow<DriveAccount?> {
        return combine(
            accountDao.getActiveAccountFlow(),
            accountDao.getAllAccountsFlow(),
            allWorkersModeFlow
        ) { activeEntity, allEntities, isAllWorkers ->
            val workers = allEntities.map { it.toDomain() }.filter { it.isCloudflareWorker }
            if (isAllWorkers && workers.isNotEmpty()) {
                DriveAccount.allWorkersVirtual(workers)
            } else {
                activeEntity?.toDomain()
            }
        }
    }

    suspend fun getActiveAccount(): DriveAccount? {
        val workers = getWorkerDomains()
        if (allWorkersModeFlow.value && workers.isNotEmpty()) {
            return DriveAccount.allWorkersVirtual(workers)
        }
        return accountDao.getActiveAccount()?.toDomain()
    }

    suspend fun getAccountById(id: String): DriveAccount? {
        if (id == DriveAccount.ALL_WORKERS_VIRTUAL_ID) {
            val workers = getWorkerDomains()
            return if (workers.isNotEmpty()) DriveAccount.allWorkersVirtual(workers) else null
        }
        return accountDao.getAccountById(id)?.toDomain()
    }

    suspend fun switchActiveAccount(accountId: String) {
        if (accountId == DriveAccount.ALL_WORKERS_VIRTUAL_ID) {
            tokenStorage.setAllWorkersMergedMode(true)
            allWorkersModeFlow.value = true
        } else {
            tokenStorage.setAllWorkersMergedMode(false)
            allWorkersModeFlow.value = false
            accountDao.setActiveAccount(accountId)
        }
    }

    suspend fun testWorkerConnection(
        rawUrl: String,
        rootPrefix: String = CloudflareWorkerProtocol.DEFAULT_ROOT_PREFIX,
        adminKey: String? = null,
        existingWorkerId: String? = null,
        nodeUsername: String? = null,
        nodePassword: String? = null,
        customStartPath: String? = null,
        isDirectBackend: Boolean = false
    ): Result<WorkerConnectionTestResult> {
        val client = cloudflareWorkerClient
            ?: return Result.failure(IllegalStateException("Cloudflare Worker client is unavailable."))
        return client.testConnection(
            rawUrl = rawUrl,
            rootPrefix = rootPrefix,
            adminKey = adminKey,
            existingWorkerId = existingWorkerId,
            nodeUsername = nodeUsername,
            nodePassword = nodePassword,
            customStartPath = customStartPath,
            isDirectBackend = isDirectBackend
        )
    }

    suspend fun saveWorkerAccount(
        workerId: String? = null,
        label: String,
        rawUrl: String,
        rootPrefix: String = CloudflareWorkerProtocol.DEFAULT_ROOT_PREFIX,
        adminKey: String? = null,
        clearAdminKey: Boolean = false,
        nodeUsername: String? = null,
        nodePassword: String? = null,
        clearNodeAuth: Boolean = false,
        customStartPath: String? = null,
        isDirectBackend: Boolean = false,
        discoveredNodes: List<Int> = emptyList(),
        activate: Boolean = true
    ): Result<DriveAccount> = withContext(Dispatchers.IO) {
        try {
            val normalizedBase = CloudflareWorkerProtocol.validateAndNormalizeBaseUrl(rawUrl)
                .getOrThrow()
            val normalizedRoot = CloudflareWorkerProtocol.normalizeRootPrefix(rootPrefix)
            val normalizedStartPath = CloudflareWorkerProtocol.normalizeCustomStartPath(customStartPath)
            val id = workerId?.takeIf { it.isNotBlank() } ?: "worker_${UUID.randomUUID()}"
            val existing = accountDao.getAccountById(id)

            val trimmedKey = adminKey?.trim()
            val hasAdminKey = when {
                clearAdminKey -> {
                    tokenStorage.clearWorkerAdminKey(id)
                    false
                }
                !trimmedKey.isNullOrBlank() -> {
                    tokenStorage.saveWorkerAdminKey(id, trimmedKey)
                    true
                }
                else -> {
                    !tokenStorage.getWorkerAdminKey(id).isNullOrBlank()
                }
            }

            val cleanUser = nodeUsername?.trim().orEmpty()
            val cleanPass = nodePassword.orEmpty()
            val hasNodeAuth = when {
                clearNodeAuth -> {
                    tokenStorage.clearWorkerNodeCredentials(id)
                    false
                }
                cleanUser.isNotBlank() || cleanPass.isNotBlank() -> {
                    tokenStorage.saveWorkerNodeCredentials(id, cleanUser, cleanPass)
                    true
                }
                else -> {
                    !tokenStorage.getWorkerNodeAuthCookieValue(id).isNullOrBlank()
                }
            }

            val effectiveNodes = when {
                discoveredNodes.isNotEmpty() -> discoveredNodes.filter { it >= 0 }.distinct().sorted()
                existing != null -> existing.workerDiscoveredNodes.toNodeIndexList()
                else -> emptyList()
            }

            cloudflareWorkerClient?.invalidateSession(id)

            val host = normalizedBase.removePrefix("https://")
            val finalLabel = label.trim().ifBlank { host }
            val entity = DriveAccountEntity(
                id = id,
                email = host,
                displayName = finalLabel,
                photoUrl = existing?.photoUrl,
                isActive = activate || (existing?.isActive == true),
                totalQuotaBytes = 0L,
                usedQuotaBytes = 0L,
                addedAt = existing?.addedAt ?: System.currentTimeMillis(),
                sourceType = AccountSourceType.CLOUDFLARE_WORKER.name,
                workerBaseUrl = normalizedBase,
                workerRootPrefix = normalizedRoot,
                workerLastNodeIndex = existing?.workerLastNodeIndex ?: effectiveNodes.firstOrNull() ?: 0,
                hasWorkerAdminKey = hasAdminKey,
                workerDiscoveredNodes = effectiveNodes.toNodeStorageString(),
                workerSelectedNodeIndex = existing?.workerSelectedNodeIndex,
                workerCustomStartPath = normalizedStartPath,
                workerIsDirectBackend = isDirectBackend,
                hasWorkerNodeAuth = hasNodeAuth
            )
            if (activate) {
                tokenStorage.setAllWorkersMergedMode(false)
                allWorkersModeFlow.value = false
                accountDao.saveAndActivateAccount(entity)
            } else {
                accountDao.insertAccount(entity)
            }
            Result.success(entity.toDomain())
        } catch (e: Exception) {
            Log.e("AuthRepository", "Error saving Cloudflare Worker account", e)
            Result.failure(e)
        }
    }

    suspend fun updateWorkerAdminKey(workerId: String, adminKey: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val existing = accountDao.getAccountById(workerId)
                ?: return@withContext Result.failure(IllegalStateException("Worker domain not found."))
            val clean = adminKey.trim()
            if (clean.isBlank()) {
                tokenStorage.clearWorkerAdminKey(workerId)
            } else {
                tokenStorage.saveWorkerAdminKey(workerId, clean)
            }
            accountDao.updateAccount(existing.copy(hasWorkerAdminKey = clean.isNotBlank()))
            cloudflareWorkerClient?.invalidateSession(workerId)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun unlockWorkerCredentials(
        workerId: String,
        adminKey: String?,
        nodeUsername: String?,
        nodePassword: String?
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val existing = accountDao.getAccountById(workerId)
                ?: return@withContext Result.failure(IllegalStateException("Worker domain not found."))
            val cleanKey = adminKey?.trim().orEmpty()
            val cleanUser = nodeUsername?.trim().orEmpty()
            val cleanPass = nodePassword.orEmpty()

            if (cleanKey.isBlank() && cleanUser.isBlank() && cleanPass.isBlank()) {
                return@withContext Result.failure(
                    IllegalArgumentException("Enter node username/password or an Admin key.")
                )
            }

            var updatedEntity = existing
            if (cleanKey.isNotBlank()) {
                tokenStorage.saveWorkerAdminKey(workerId, cleanKey)
                updatedEntity = updatedEntity.copy(hasWorkerAdminKey = true)
            }

            if (cleanUser.isNotBlank() || cleanPass.isNotBlank()) {
                val baseUrl = existing.workerBaseUrl
                if (!baseUrl.isNullOrBlank() && cloudflareWorkerClient != null) {
                    val loginRes = cloudflareWorkerClient.loginWorkerNode(
                        workerId = workerId,
                        baseUrl = baseUrl,
                        username = cleanUser,
                        password = cleanPass,
                        nodeIndex = existing.workerSelectedNodeIndex ?: existing.workerLastNodeIndex,
                        adminKey = cleanKey.ifBlank { null }
                    )
                    if (loginRes.isFailure) {
                        val ex = loginRes.exceptionOrNull()
                        if (ex is com.animesh.anix.drive.data.remote.WorkerAuthRequiredException) {
                            return@withContext Result.failure(ex)
                        }
                        // Fallback: persist credentials so cookie at_node_auth is still sent
                        tokenStorage.saveWorkerNodeCredentials(workerId, cleanUser, cleanPass)
                    }
                } else {
                    tokenStorage.saveWorkerNodeCredentials(workerId, cleanUser, cleanPass)
                }
                updatedEntity = updatedEntity.copy(hasWorkerNodeAuth = true)
            }

            accountDao.updateAccount(updatedEntity)
            cloudflareWorkerClient?.invalidateSession(workerId)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateWorkerSelectedNode(workerId: String, selectedNodeIndex: Int?) = withContext(Dispatchers.IO) {
        val existing = accountDao.getAccountById(workerId) ?: return@withContext
        val normalized = selectedNodeIndex?.takeIf { it >= 0 }
        if (existing.workerSelectedNodeIndex != normalized) {
            accountDao.updateAccount(existing.copy(workerSelectedNodeIndex = normalized))
        }
    }

    suspend fun updateWorkerRootPrefix(workerId: String, rootPrefix: String) = withContext(Dispatchers.IO) {
        val existing = accountDao.getAccountById(workerId) ?: return@withContext
        val normalized = CloudflareWorkerProtocol.normalizeRootPrefix(rootPrefix)
        if (existing.workerRootPrefix != normalized) {
            accountDao.updateAccount(existing.copy(workerRootPrefix = normalized))
        }
    }

    suspend fun updateWorkerDiscoveredNodes(workerId: String, nodes: List<Int>) = withContext(Dispatchers.IO) {
        val existing = accountDao.getAccountById(workerId) ?: return@withContext
        val encoded = nodes.toNodeStorageString()
        if (existing.workerDiscoveredNodes != encoded) {
            accountDao.updateAccount(
                existing.copy(
                    workerDiscoveredNodes = encoded,
                    workerLastNodeIndex = existing.workerLastNodeIndex ?: nodes.firstOrNull()
                )
            )
        }
    }

    suspend fun updateWorkerLastNodeIndex(workerId: String, nodeIndex: Int) = withContext(Dispatchers.IO) {
        val existing = accountDao.getAccountById(workerId) ?: return@withContext
        if (existing.workerLastNodeIndex != nodeIndex && nodeIndex >= 0) {
            accountDao.updateAccount(existing.copy(workerLastNodeIndex = nodeIndex))
        }
    }

    suspend fun authenticateGoogleDrive(
        context: Context,
        email: String,
        displayName: String,
        photoUrl: String?,
        authCode: String? = null,
        webClientId: String? = null
    ): Result<DriveAccount> = withContext(Dispatchers.IO) {
        try {
            val accountId = email.lowercase().trim()
            var accessToken: String? = null
            var refreshToken: String? = null
            var expiresInSeconds = 3600L

            // 1. If serverAuthCode and webClientId are present, exchange for tokens via OAuth2 endpoint
            if (!authCode.isNullOrBlank() && !webClientId.isNullOrBlank()) {
                try {
                    val tokenResponse = oAuthApiService.exchangeAuthCode(
                        authCode = authCode,
                        clientId = webClientId
                    )
                    if (tokenResponse.isSuccessful && tokenResponse.body() != null) {
                        val body = tokenResponse.body()!!
                        accessToken = body.accessToken
                        refreshToken = body.refreshToken
                        expiresInSeconds = body.expiresIn ?: 3600L
                        Log.d("AuthRepository", "Exchanged auth code for tokens successfully")
                    } else {
                        Log.w("AuthRepository", "Auth code exchange returned: ${tokenResponse.code()} ${tokenResponse.errorBody()?.string()}")
                    }
                } catch (e: Exception) {
                    Log.e("AuthRepository", "Exception exchanging server auth code", e)
                }
            }

            // 2. Fetch Drive token using GoogleAuthUtil if not obtained from auth code
            if (accessToken.isNullOrBlank()) {
                val androidAccount = Account(accountId, "com.google")
                val scope = "oauth2:https://www.googleapis.com/auth/drive"
                try {
                    accessToken = GoogleAuthUtil.getToken(context, androidAccount, scope)
                } catch (e: UserRecoverableAuthException) {
                    Log.i("AuthRepository", "User consent needed for Drive scope on $accountId")
                    return@withContext Result.failure(
                        ConsentRequiredException(
                            intent = e.intent,
                            accountId = accountId,
                            displayName = displayName,
                            photoUrl = photoUrl
                        )
                    )
                } catch (e: com.google.android.gms.auth.GoogleAuthException) {
                    val msg = e.message.orEmpty()
                    if (msg.contains("UNREGISTERED", ignoreCase = true) ||
                        msg.contains("Unknown", ignoreCase = true) ||
                        msg.contains("INVALID_AUDIENCE", ignoreCase = true) ||
                        msg.contains("DEVELOPER_ERROR", ignoreCase = true)
                    ) {
                        return@withContext Result.failure(
                            DeveloperRegistrationRequiredException(accountId, msg.ifBlank { "Error 10" })
                        )
                    }
                    throw e
                }
            }

            if (accessToken.isNullOrBlank()) {
                return@withContext Result.failure(IllegalStateException("Could not obtain Google Drive OAuth access token."))
            }

            val expiresAt = System.currentTimeMillis() + (expiresInSeconds * 1000L)
            tokenStorage.saveTokens(accountId, accessToken, refreshToken, expiresAt)

            val existing = accountDao.getAccountById(accountId)
            val entity = DriveAccountEntity(
                id = accountId,
                email = accountId,
                displayName = displayName,
                photoUrl = photoUrl ?: existing?.photoUrl,
                isActive = true,
                totalQuotaBytes = existing?.totalQuotaBytes ?: 0L,
                usedQuotaBytes = existing?.usedQuotaBytes ?: 0L,
                addedAt = existing?.addedAt ?: System.currentTimeMillis()
            )
            tokenStorage.setAllWorkersMergedMode(false)
            allWorkersModeFlow.value = false
            accountDao.saveAndActivateAccount(entity)

            // 3. Refresh user profile & quota from Drive API
            refreshAccountProfile(accountId)

            Result.success(entity.toDomain())
        } catch (e: Exception) {
            Log.e("AuthRepository", "Error completing Google Sign-In", e)
            Result.failure(e)
        }
    }

    fun getSavedOAuthClientConfig(): SavedOAuthClientConfig {
        return SavedOAuthClientConfig(
            clientId = tokenStorage.getSavedOAuthClientId().orEmpty(),
            clientSecret = tokenStorage.getSavedOAuthClientSecret().orEmpty(),
            clientType = InAppOAuthClientType.fromStorage(tokenStorage.getSavedOAuthClientType())
        )
    }

    fun saveOAuthClientConfig(
        clientId: String,
        clientSecret: String?,
        clientType: InAppOAuthClientType
    ): SavedOAuthClientConfig {
        tokenStorage.saveOAuthClientConfig(
            clientId = clientId,
            clientSecret = clientSecret,
            clientType = clientType.storageValue
        )
        return getSavedOAuthClientConfig()
    }

    fun clearOAuthClientConfig(): SavedOAuthClientConfig {
        tokenStorage.clearOAuthClientConfig()
        return getSavedOAuthClientConfig()
    }

    suspend fun completeBrowserOAuthCodeExchange(
        authCode: String,
        clientId: String,
        clientSecret: String?,
        redirectUri: String,
        codeVerifier: String
    ): Result<DriveAccount> = withContext(Dispatchers.IO) {
        try {
            val cleanClientId = clientId.trim()
            val cleanSecret = clientSecret?.trim()?.takeIf { it.isNotBlank() }
            val tokenResponse = oAuthApiService.exchangeAuthCode(
                authCode = authCode,
                clientId = cleanClientId,
                grantType = "authorization_code",
                redirectUri = redirectUri,
                clientSecret = cleanSecret,
                codeVerifier = codeVerifier
            )
            if (!tokenResponse.isSuccessful || tokenResponse.body() == null) {
                val rawErr = runCatching { tokenResponse.errorBody()?.string().orEmpty() }.getOrDefault("")
                val friendlyErr = when {
                    rawErr.contains("client_secret is missing", ignoreCase = true) ->
                        "Google requires your Desktop Client Secret alongside the Client ID."
                    rawErr.contains("invalid_client", ignoreCase = true) ->
                        "Invalid OAuth Client ID or Client Secret."
                    rawErr.contains("redirect_uri_mismatch", ignoreCase = true) ->
                        "Redirect URI mismatch. Use a Desktop App Client ID or register com.animesh.anix.drive:/oauth2redirect."
                    rawErr.isNotBlank() ->
                        "Google token exchange failed (${tokenResponse.code()}): ${rawErr.take(180)}"
                    else ->
                        "Google token exchange failed (HTTP ${tokenResponse.code()})."
                }
                return@withContext Result.failure(IllegalStateException(friendlyErr))
            }

            val body = tokenResponse.body()!!
            val accessToken = body.accessToken
            val refreshToken = body.refreshToken
            val expiresAt = System.currentTimeMillis() + ((body.expiresIn ?: 3600L) * 1000L)
            val authHeader = "Bearer $accessToken"

            var resolvedEmail: String? = null
            var resolvedName: String? = null
            var resolvedPhoto: String? = null

            val userInfoRes = runCatching { driveApiService.getUserInfo(authHeader) }.getOrNull()
            if (userInfoRes?.isSuccessful == true && userInfoRes.body() != null) {
                val userInfo = userInfoRes.body()!!
                resolvedEmail = userInfo.email?.trim()?.takeIf { it.isNotBlank() }
                resolvedName = userInfo.name?.trim()?.takeIf { it.isNotBlank() }
                resolvedPhoto = userInfo.picture?.trim()?.takeIf { it.isNotBlank() }
            }

            var totalQuota = 0L
            var usedQuota = 0L
            val aboutRes = runCatching { driveApiService.getAbout(authHeader) }.getOrNull()
            if (aboutRes?.isSuccessful == true && aboutRes.body() != null) {
                val about = aboutRes.body()!!
                if (resolvedEmail.isNullOrBlank()) {
                    resolvedEmail = about.user?.emailAddress?.trim()?.takeIf { it.isNotBlank() }
                }
                if (resolvedName.isNullOrBlank()) {
                    resolvedName = about.user?.displayName?.trim()?.takeIf { it.isNotBlank() }
                }
                if (resolvedPhoto.isNullOrBlank()) {
                    resolvedPhoto = about.user?.photoLink?.trim()?.takeIf { it.isNotBlank() }
                }
                totalQuota = about.storageQuota?.limit?.toLongOrNull() ?: 0L
                usedQuota = about.storageQuota?.usage?.toLongOrNull() ?: 0L
            }

            val accountId = resolvedEmail?.lowercase()?.trim()
                ?: return@withContext Result.failure(
                    IllegalStateException("Signed in to browser, but Google did not return an email address.")
                )

            tokenStorage.saveTokens(accountId, accessToken, refreshToken, expiresAt)
            tokenStorage.saveAccountOAuthClient(accountId, cleanClientId, cleanSecret)

            val existing = accountDao.getAccountById(accountId)
            val entity = DriveAccountEntity(
                id = accountId,
                email = accountId,
                displayName = resolvedName ?: existing?.displayName ?: accountId.substringBefore("@"),
                photoUrl = resolvedPhoto ?: existing?.photoUrl,
                isActive = true,
                totalQuotaBytes = if (totalQuota > 0L) totalQuota else (existing?.totalQuotaBytes ?: 0L),
                usedQuotaBytes = if (usedQuota > 0L) usedQuota else (existing?.usedQuotaBytes ?: 0L),
                addedAt = existing?.addedAt ?: System.currentTimeMillis()
            )
            tokenStorage.setAllWorkersMergedMode(false)
            allWorkersModeFlow.value = false
            accountDao.saveAndActivateAccount(entity)

            Result.success(entity.toDomain())
        } catch (e: Exception) {
            Log.e("AuthRepository", "Browser OAuth exchange failed", e)
            Result.failure(e)
        }
    }

    suspend fun saveDirectTokens(
        email: String,
        displayName: String,
        accessToken: String,
        refreshToken: String? = null
    ): Result<DriveAccount> = withContext(Dispatchers.IO) {
        try {
            val accountId = email.lowercase().trim()
            val expiresAt = System.currentTimeMillis() + (3600L * 1000L)
            tokenStorage.saveTokens(accountId, accessToken, refreshToken, expiresAt)

            val existing = accountDao.getAccountById(accountId)
            val entity = DriveAccountEntity(
                id = accountId,
                email = accountId,
                displayName = displayName.ifBlank { accountId.substringBefore("@") },
                photoUrl = existing?.photoUrl,
                isActive = true,
                totalQuotaBytes = existing?.totalQuotaBytes ?: 0L,
                usedQuotaBytes = existing?.usedQuotaBytes ?: 0L,
                addedAt = existing?.addedAt ?: System.currentTimeMillis()
            )
            tokenStorage.setAllWorkersMergedMode(false)
            allWorkersModeFlow.value = false
            accountDao.saveAndActivateAccount(entity)
            refreshAccountProfile(accountId)
            Result.success(entity.toDomain())
        } catch (e: Exception) {
            Log.e("AuthRepository", "Error saving direct tokens", e)
            Result.failure(e)
        }
    }

    suspend fun refreshAccountProfile(accountId: String): Result<Unit> {
        return try {
            val currentEntity = accountDao.getAccountById(accountId)
            if (currentEntity?.sourceType == AccountSourceType.CLOUDFLARE_WORKER.name) {
                val url = currentEntity.workerBaseUrl
                    ?: return Result.failure(IllegalStateException("Worker URL is missing."))
                val testRes = testWorkerConnection(
                    rawUrl = url,
                    rootPrefix = currentEntity.workerRootPrefix,
                    existingWorkerId = accountId,
                    customStartPath = currentEntity.workerCustomStartPath,
                    isDirectBackend = currentEntity.workerIsDirectBackend
                )
                return testRes.map { info ->
                    val encodedNodes = info.discoveredNodes.toNodeStorageString()
                    val nextNode = info.nodeIndex ?: currentEntity.workerLastNodeIndex
                    if (encodedNodes != currentEntity.workerDiscoveredNodes || nextNode != currentEntity.workerLastNodeIndex) {
                        accountDao.updateAccount(
                            currentEntity.copy(
                                workerLastNodeIndex = nextNode,
                                workerDiscoveredNodes = encodedNodes.ifBlank { currentEntity.workerDiscoveredNodes }
                            )
                        )
                    }
                    Unit
                }
            }
            val authResult = tokenManager.getValidBearerHeader(accountId)
            if (authResult.isFailure) {
                return Result.failure(authResult.exceptionOrNull() ?: Exception("Cannot get token"))
            }
            val authHeader = authResult.getOrThrow()

            // 1. Fetch user info
            var fetchedName: String? = null
            var fetchedPhoto: String? = null
            try {
                val userRes = driveApiService.getUserInfo(authHeader)
                if (userRes.isSuccessful && userRes.body() != null) {
                    fetchedName = userRes.body()?.name
                    fetchedPhoto = userRes.body()?.picture
                }
            } catch (e: Exception) {
                Log.d("AuthRepository", "Could not fetch userinfo, trying About", e)
            }

            // 2. Fetch About / Storage Quota
            val aboutRes = driveApiService.getAbout(authHeader)
            if (aboutRes.isSuccessful && aboutRes.body() != null) {
                val about = aboutRes.body()!!
                val user = about.user
                val quota = about.storageQuota

                val total = quota?.limit?.toLongOrNull() ?: 0L
                val used = quota?.usage?.toLongOrNull() ?: 0L
                val name = fetchedName ?: user?.displayName
                val photo = fetchedPhoto ?: user?.photoLink

                val existing = accountDao.getAccountById(accountId)
                if (existing != null) {
                    val updated = existing.copy(
                        displayName = if (!name.isNullOrBlank()) name else existing.displayName,
                        photoUrl = photo ?: existing.photoUrl,
                        totalQuotaBytes = total,
                        usedQuotaBytes = used
                    )
                    accountDao.updateAccount(updated)
                }
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("AuthRepository", "Failed to refresh profile", e)
            Result.failure(e)
        }
    }

    suspend fun updateAccountPhoto(accountId: String, photoUrl: String) {
        val existing = accountDao.getAccountById(accountId)
        if (existing != null) {
            val updated = existing.copy(photoUrl = photoUrl)
            accountDao.updateAccount(updated)
        }
    }

    suspend fun removeAccount(accountId: String) {
        tokenStorage.clearTokens(accountId)
        cloudflareWorkerClient?.invalidateSession(accountId)
        accountDao.deleteAccount(accountId)
        val remaining = accountDao.getAllAccounts()
        val hasWorkersLeft = remaining.any { it.sourceType == AccountSourceType.CLOUDFLARE_WORKER.name }
        if (!hasWorkersLeft) {
            tokenStorage.setAllWorkersMergedMode(false)
            allWorkersModeFlow.value = false
        }
        if (remaining.isNotEmpty() && remaining.none { it.isActive }) {
            accountDao.setActiveAccount(remaining.first().id)
        }
    }

    private fun DriveAccountEntity.toDomain() = DriveAccount(
        id = id,
        email = email,
        displayName = displayName,
        photoUrl = photoUrl,
        isActive = isActive,
        totalQuotaBytes = totalQuotaBytes,
        usedQuotaBytes = usedQuotaBytes,
        sourceType = AccountSourceType.fromStorage(sourceType),
        workerBaseUrl = workerBaseUrl,
        workerRootPrefix = CloudflareWorkerProtocol.normalizeRootPrefix(workerRootPrefix),
        workerLastNodeIndex = workerLastNodeIndex,
        hasWorkerAdminKey = hasWorkerAdminKey,
        workerDiscoveredNodes = workerDiscoveredNodes.toNodeIndexList(),
        workerSelectedNodeIndex = workerSelectedNodeIndex,
        workerCustomStartPath = workerCustomStartPath,
        workerIsDirectBackend = workerIsDirectBackend,
        hasWorkerNodeAuth = hasWorkerNodeAuth
    )
}
