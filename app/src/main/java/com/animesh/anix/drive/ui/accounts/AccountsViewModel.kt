package com.animesh.anix.drive.ui.accounts

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.animesh.anix.drive.data.remote.CloudflareWorkerProtocol
import com.animesh.anix.drive.data.remote.InAppOAuthClientType
import com.animesh.anix.drive.data.remote.InAppOAuthCoordinator
import com.animesh.anix.drive.data.remote.InAppOAuthManager
import com.animesh.anix.drive.data.remote.SavedOAuthClientConfig
import com.animesh.anix.drive.data.remote.WorkerConnectionTestResult
import com.animesh.anix.drive.data.repository.AuthRepository
import com.animesh.anix.drive.data.repository.ConsentRequiredException
import com.animesh.anix.drive.domain.model.DriveAccount
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.net.ServerSocket
import com.animesh.anix.drive.data.repository.DeveloperRegistrationRequiredException

data class PendingConsent(
    val accountId: String,
    val displayName: String,
    val photoUrl: String?
)

data class WorkerConnectionTestState(
    val isTesting: Boolean = false,
    val result: WorkerConnectionTestResult? = null,
    val errorMessage: String? = null
)

data class ActiveBrowserAuthSession(
    val authUrl: String,
    val clientId: String,
    val clientSecret: String?,
    val clientType: InAppOAuthClientType,
    val redirectUri: String,
    val codeVerifier: String,
    val expectedState: String
)

data class AccountsUiState(
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null,
    val consentIntent: Intent? = null,
    val pendingConsent: PendingConsent? = null,
    val requiresDeveloperRegistrationPrompt: Boolean = false
)

class AccountsViewModel(
    private val authRepository: AuthRepository
) : ViewModel() {

    val accounts: StateFlow<List<DriveAccount>> = authRepository.getAccountsFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeAccount: StateFlow<DriveAccount?> = authRepository.getActiveAccountFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _uiState = MutableStateFlow(AccountsUiState())
    val uiState: StateFlow<AccountsUiState> = _uiState.asStateFlow()

    private val _workerTestState = MutableStateFlow(WorkerConnectionTestState())
    val workerTestState: StateFlow<WorkerConnectionTestState> = _workerTestState.asStateFlow()

    private val _oauthClientConfig = MutableStateFlow(authRepository.getSavedOAuthClientConfig())
    val oauthClientConfig: StateFlow<SavedOAuthClientConfig> = _oauthClientConfig.asStateFlow()

    private val _isBrowserOAuthPending = MutableStateFlow(false)
    val isBrowserOAuthPending: StateFlow<Boolean> = _isBrowserOAuthPending.asStateFlow()

    private val _activeBrowserAuthSession = MutableStateFlow<ActiveBrowserAuthSession?>(null)
    val activeBrowserAuthSession: StateFlow<ActiveBrowserAuthSession?> = _activeBrowserAuthSession.asStateFlow()

    private var activeOAuthJob: Job? = null
    private var activeLoopbackSocket: ServerSocket? = null
    private var activeRedirectDeferred: CompletableDeferred<com.animesh.anix.drive.data.remote.OAuthRedirectResult>? = null
    private var closedForInAppRedirect = false

    fun switchAccount(accountId: String) {
        viewModelScope.launch {
            authRepository.switchActiveAccount(accountId)
        }
    }

    fun clearWorkerTestState() {
        _workerTestState.value = WorkerConnectionTestState()
    }

    fun saveOAuthClientConfig(
        clientId: String,
        clientSecret: String?,
        clientType: InAppOAuthClientType
    ): Boolean {
        val cleanId = clientId.trim()
        if (!InAppOAuthManager.isValidGoogleClientId(cleanId)) {
            _uiState.value = _uiState.value.copy(
                errorMessage = "Enter a valid Google OAuth Client ID ending with .apps.googleusercontent.com"
            )
            return false
        }
        val saved = authRepository.saveOAuthClientConfig(
            clientId = cleanId,
            clientSecret = clientSecret,
            clientType = clientType
        )
        _oauthClientConfig.value = saved
        _uiState.value = _uiState.value.copy(
            successMessage = "Saved App-Only Browser OAuth Client ID"
        )
        return true
    }

    fun clearOAuthClientConfig() {
        _oauthClientConfig.value = authRepository.clearOAuthClientConfig()
        _uiState.value = _uiState.value.copy(
            successMessage = "Cleared saved OAuth Client ID"
        )
    }

    fun startBrowserOAuthLogin(
        context: Context,
        clientIdOverride: String? = null,
        clientSecretOverride: String? = null,
        clientTypeOverride: InAppOAuthClientType? = null,
        onComplete: () -> Unit = {}
    ) {
        val savedConfig = _oauthClientConfig.value
        val effectiveClientId = (clientIdOverride?.trim()?.takeIf { it.isNotBlank() } ?: savedConfig.clientId).trim()
        val effectiveClientSecret = (clientSecretOverride?.trim() ?: savedConfig.clientSecret).trim()
        val effectiveClientType = clientTypeOverride ?: savedConfig.clientType

        if (!InAppOAuthManager.isValidGoogleClientId(effectiveClientId)) {
            _uiState.value = _uiState.value.copy(
                errorMessage = "Enter a valid Google OAuth Client ID first under In-App Browser Login."
            )
            return
        }

        if (clientIdOverride != null && effectiveClientId.isNotBlank()) {
            _oauthClientConfig.value = authRepository.saveOAuthClientConfig(
                clientId = effectiveClientId,
                clientSecret = effectiveClientSecret,
                clientType = effectiveClientType
            )
        }

        cancelBrowserOAuthLogin(silent = true)

        activeOAuthJob = viewModelScope.launch {
            _isBrowserOAuthPending.value = true
            _uiState.value = _uiState.value.copy(errorMessage = null)
            closedForInAppRedirect = false

            var localSocket: ServerSocket? = null
            val redirectDeferred = CompletableDeferred<com.animesh.anix.drive.data.remote.OAuthRedirectResult>()
            activeRedirectDeferred = redirectDeferred

            try {
                val codeVerifier = InAppOAuthManager.generateCodeVerifier()
                val codeChallenge = InAppOAuthManager.generateCodeChallenge(codeVerifier)
                val state = InAppOAuthManager.generateState()

                val redirectUri = if (effectiveClientType == InAppOAuthClientType.DESKTOP) {
                    val socket = withContext(Dispatchers.IO) {
                        InAppOAuthManager.openLoopbackSocket(timeoutMs = 180_000)
                    }
                    localSocket = socket
                    activeLoopbackSocket = socket
                    InAppOAuthManager.buildLoopbackRedirectUri(socket.localPort)
                } else {
                    InAppOAuthManager.ANDROID_REDIRECT_URI
                }

                val authUrl = InAppOAuthManager.buildAuthorizationUrl(
                    clientId = effectiveClientId,
                    redirectUri = redirectUri,
                    state = state,
                    codeChallenge = codeChallenge
                )

                _activeBrowserAuthSession.value = ActiveBrowserAuthSession(
                    authUrl = authUrl,
                    clientId = effectiveClientId,
                    clientSecret = effectiveClientSecret.ifBlank { null },
                    clientType = effectiveClientType,
                    redirectUri = redirectUri,
                    codeVerifier = codeVerifier,
                    expectedState = state
                )

                val listenerJob = if (localSocket != null) {
                    launch {
                        val res = InAppOAuthManager.awaitLoopbackRedirect(localSocket)
                        if (!redirectDeferred.isCompleted) {
                            res.onSuccess { redirectDeferred.complete(it) }
                                .onFailure { ex ->
                                    if (!closedForInAppRedirect) {
                                        redirectDeferred.completeExceptionally(ex)
                                    }
                                }
                        }
                    }
                } else {
                    launch {
                        val uriString = InAppOAuthCoordinator.redirectUris.first()
                        if (!redirectDeferred.isCompleted) {
                            redirectDeferred.complete(InAppOAuthManager.parseRedirectUri(uriString))
                        }
                    }
                }

                val redirectResult = try {
                    withTimeoutOrNull(180_000L) {
                        redirectDeferred.await()
                    }
                } catch (ex: Exception) {
                    _activeBrowserAuthSession.value = null
                    _isBrowserOAuthPending.value = false
                    _uiState.value = _uiState.value.copy(
                        errorMessage = ex.message ?: "Sign-in did not complete."
                    )
                    return@launch
                } finally {
                    listenerJob.cancel()
                }

                _activeBrowserAuthSession.value = null

                if (redirectResult == null) {
                    _isBrowserOAuthPending.value = false
                    _uiState.value = _uiState.value.copy(
                        errorMessage = "Timed out waiting for Google sign-in redirect."
                    )
                    return@launch
                }

                val code = InAppOAuthManager.validateRedirectResult(redirectResult, state).getOrElse { ex ->
                    _isBrowserOAuthPending.value = false
                    _uiState.value = _uiState.value.copy(
                        errorMessage = ex.message ?: "In-app sign-in failed."
                    )
                    return@launch
                }

                _uiState.value = _uiState.value.copy(isLoading = true)
                val exchangeResult = authRepository.completeBrowserOAuthCodeExchange(
                    authCode = code,
                    clientId = effectiveClientId,
                    clientSecret = effectiveClientSecret.ifBlank { null },
                    redirectUri = redirectUri,
                    codeVerifier = codeVerifier
                )

                _isBrowserOAuthPending.value = false
                if (exchangeResult.isSuccess) {
                    val account = exchangeResult.getOrThrow()
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        successMessage = "Connected in-app: ${account.email}"
                    )
                    onComplete()
                } else {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        errorMessage = exchangeResult.exceptionOrNull()?.message
                            ?: "Could not complete Google token exchange."
                    )
                }
            } finally {
                _activeBrowserAuthSession.value = null
                _isBrowserOAuthPending.value = false
                if (activeRedirectDeferred === redirectDeferred) {
                    activeRedirectDeferred = null
                }
                runCatching { localSocket?.close() }
                if (activeLoopbackSocket === localSocket) {
                    activeLoopbackSocket = null
                }
            }
        }
    }

    fun submitInAppAuthRedirectUri(rawUri: String) {
        val parsed = InAppOAuthManager.parseRedirectUri(rawUri)
        closedForInAppRedirect = true
        _activeBrowserAuthSession.value = null
        runCatching { activeLoopbackSocket?.close() }
        activeRedirectDeferred?.complete(parsed)
    }

    fun cancelBrowserOAuthLogin(silent: Boolean = false) {
        closedForInAppRedirect = true
        activeOAuthJob?.cancel()
        activeOAuthJob = null
        activeRedirectDeferred?.cancel()
        activeRedirectDeferred = null
        _activeBrowserAuthSession.value = null
        runCatching { activeLoopbackSocket?.close() }
        activeLoopbackSocket = null
        _isBrowserOAuthPending.value = false
        if (!silent) {
            _uiState.value = _uiState.value.copy(isLoading = false)
        }
    }

    override fun onCleared() {
        cancelBrowserOAuthLogin(silent = true)
        super.onCleared()
    }

    fun testWorkerConnection(
        rawUrl: String,
        rootPrefix: String = CloudflareWorkerProtocol.DEFAULT_ROOT_PREFIX,
        adminKey: String? = null,
        existingWorkerId: String? = null,
        nodeUsername: String? = null,
        nodePassword: String? = null,
        customStartPath: String? = null,
        isDirectBackend: Boolean = false
    ) {
        viewModelScope.launch {
            _workerTestState.value = WorkerConnectionTestState(isTesting = true)
            val result = authRepository.testWorkerConnection(
                rawUrl = rawUrl,
                rootPrefix = rootPrefix,
                adminKey = adminKey,
                existingWorkerId = existingWorkerId,
                nodeUsername = nodeUsername,
                nodePassword = nodePassword,
                customStartPath = customStartPath,
                isDirectBackend = isDirectBackend
            )
            _workerTestState.value = if (result.isSuccess) {
                WorkerConnectionTestState(
                    isTesting = false,
                    result = result.getOrNull(),
                    errorMessage = null
                )
            } else {
                WorkerConnectionTestState(
                    isTesting = false,
                    result = null,
                    errorMessage = result.exceptionOrNull()?.message ?: "Could not connect to Worker"
                )
            }
        }
    }

    fun saveWorkerAccount(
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
        activate: Boolean = true,
        onSaved: (DriveAccount) -> Unit = {}
    ) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            val result = authRepository.saveWorkerAccount(
                workerId = workerId,
                label = label,
                rawUrl = rawUrl,
                rootPrefix = rootPrefix,
                adminKey = adminKey,
                clearAdminKey = clearAdminKey,
                nodeUsername = nodeUsername,
                nodePassword = nodePassword,
                clearNodeAuth = clearNodeAuth,
                customStartPath = customStartPath,
                isDirectBackend = isDirectBackend,
                discoveredNodes = discoveredNodes,
                activate = activate
            )
            if (result.isSuccess) {
                val saved = result.getOrThrow()
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    successMessage = if (workerId.isNullOrBlank()) {
                        "Added Cloudflare Worker: ${saved.displayName}"
                    } else {
                        "Updated Cloudflare Worker: ${saved.displayName}"
                    }
                )
                clearWorkerTestState()
                onSaved(saved)
            } else {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = result.exceptionOrNull()?.message ?: "Failed to save Cloudflare Worker"
                )
            }
        }
    }

    fun updateWorkerAdminKey(workerId: String, adminKey: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            val res = authRepository.updateWorkerAdminKey(workerId, adminKey)
            _uiState.value = if (res.isSuccess) {
                _uiState.value.copy(
                    isLoading = false,
                    successMessage = if (adminKey.isBlank()) "Cleared Admin key" else "Admin key saved"
                )
            } else {
                _uiState.value.copy(
                    isLoading = false,
                    errorMessage = res.exceptionOrNull()?.message ?: "Failed to update Admin key"
                )
            }
        }
    }

    fun handleGoogleAccountSelected(
        context: Context,
        email: String,
        displayName: String,
        photoUrl: String?,
        serverAuthCode: String? = null,
        webClientId: String? = null
    ) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            val result = authRepository.authenticateGoogleDrive(
                context = context,
                email = email,
                displayName = displayName,
                photoUrl = photoUrl,
                authCode = serverAuthCode,
                webClientId = webClientId
            )
            if (result.isSuccess) {
                val account = result.getOrNull()
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    successMessage = "Connected Google Drive: ${account?.email}"
                )
            } else {
                val ex = result.exceptionOrNull()
                when (ex) {
                    is ConsentRequiredException -> {
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            consentIntent = ex.intent,
                            pendingConsent = PendingConsent(ex.accountId, ex.displayName, ex.photoUrl)
                        )
                    }
                    is DeveloperRegistrationRequiredException -> {
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            requiresDeveloperRegistrationPrompt = true
                        )
                    }
                    else -> {
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            errorMessage = ex?.localizedMessage ?: "Failed to connect Google Drive."
                        )
                    }
                }
            }
        }
    }

    fun onConsentResult(context: Context, granted: Boolean) {
        val pending = _uiState.value.pendingConsent
        if (!granted || pending == null) {
            _uiState.value = _uiState.value.copy(
                isLoading = false,
                consentIntent = null,
                pendingConsent = null,
                errorMessage = if (!granted) "Google Drive permission was not granted." else null
            )
            return
        }

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, consentIntent = null)
            val result = authRepository.authenticateGoogleDrive(
                context = context,
                email = pending.accountId,
                displayName = pending.displayName,
                photoUrl = pending.photoUrl
            )
            if (result.isSuccess) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    pendingConsent = null,
                    successMessage = "Google Drive successfully connected: ${pending.accountId}"
                )
            } else {
                val ex = result.exceptionOrNull()
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    pendingConsent = null,
                    requiresDeveloperRegistrationPrompt = ex is DeveloperRegistrationRequiredException,
                    errorMessage = if (ex is DeveloperRegistrationRequiredException) {
                        null
                    } else {
                        ex?.localizedMessage ?: "Could not complete authorization."
                    }
                )
            }
        }
    }

    fun addAccountWithDirectToken(
        email: String,
        displayName: String,
        accessToken: String,
        refreshToken: String? = null
    ) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            val result = authRepository.saveDirectTokens(
                email = email,
                displayName = displayName,
                accessToken = accessToken,
                refreshToken = refreshToken
            )
            if (result.isSuccess) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    successMessage = "Saved account: $email"
                )
            } else {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = result.exceptionOrNull()?.message ?: "Failed to save direct tokens"
                )
            }
        }
    }

    fun refreshAccount(accountId: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            val result = authRepository.refreshAccountProfile(accountId)
            _uiState.value = _uiState.value.copy(
                isLoading = false,
                errorMessage = result.exceptionOrNull()?.message
            )
        }
    }

    fun removeAccount(accountId: String) {
        viewModelScope.launch {
            authRepository.removeAccount(accountId)
        }
    }

    fun clearConsentIntent() {
        _uiState.value = _uiState.value.copy(consentIntent = null)
    }

    fun clearDeveloperRegistrationPrompt() {
        _uiState.value = _uiState.value.copy(requiresDeveloperRegistrationPrompt = false)
    }

    fun setErrorMessage(message: String) {
        _uiState.value = _uiState.value.copy(errorMessage = message, isLoading = false)
    }

    fun clearMessages() {
        _uiState.value = _uiState.value.copy(errorMessage = null, successMessage = null)
    }

    class Factory(private val authRepository: AuthRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AccountsViewModel(authRepository) as T
        }
    }
}
