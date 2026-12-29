package com.animesh.anix.drive.ui.cloner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.animesh.anix.drive.data.repository.AuthRepository
import com.animesh.anix.drive.data.repository.ClonerRepository
import com.animesh.anix.drive.data.repository.DriveFolderTab
import com.animesh.anix.drive.data.repository.DriveRepository
import com.animesh.anix.drive.data.util.DailyQuotaInfo
import com.animesh.anix.drive.data.util.DailyQuotaManager
import com.animesh.anix.drive.di.AppContainer
import com.animesh.anix.drive.domain.model.CloneTask
import com.animesh.anix.drive.domain.model.DriveAccount
import com.animesh.anix.drive.domain.model.DriveItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Locale

enum class CloneDestinationTab(val label: String) {
    MY_DRIVE("My Drive"),
    SHARED_DRIVES("Shared drives"),
    STARRED("Starred");

    fun toDriveFolderTab(): DriveFolderTab = when (this) {
        MY_DRIVE -> DriveFolderTab.MY_DRIVE
        SHARED_DRIVES -> DriveFolderTab.SHARED_DRIVES
        STARRED -> DriveFolderTab.MY_DRIVE
    }
}

data class ClonerUiState(
    val availableDestinationFolders: List<DriveItem> = emptyList(),
    val isLoadingFolders: Boolean = false,
    val isCreatingFolder: Boolean = false,
    val folderErrorMessage: String? = null,
    val isStartingClone: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
    val isResolvingQuickLink: Boolean = false,
    val resolvedQuickCloneItem: DriveItem? = null,
    val resolvedQuickCloneSourceAccount: DriveAccount? = null,
    val quickCloneErrorMessage: String? = null
)

class ClonerViewModel(
    private val clonerRepository: ClonerRepository,
    private val authRepository: AuthRepository,
    private val driveRepository: DriveRepository,
    private val dailyQuotaManager: DailyQuotaManager,
    private val appContainer: AppContainer
) : ViewModel() {

    val tasks: StateFlow<List<CloneTask>> = clonerRepository.getTasksFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val accounts: StateFlow<List<DriveAccount>> = authRepository.getAccountsFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeAccount: StateFlow<DriveAccount?> = authRepository.getActiveAccountFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val dailyQuota: StateFlow<DailyQuotaInfo> = dailyQuotaManager.quotaFlow

    private val _uiState = MutableStateFlow(ClonerUiState())
    val uiState: StateFlow<ClonerUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            activeAccount.collect { account ->
                if (account != null) {
                    dailyQuotaManager.setActiveAccount(account.id, account.email)
                }
            }
        }
    }

    fun getRemainingDailyQuotaBytes(accountId: String): Long {
        return dailyQuotaManager.getQuotaInfo(accountId).remainingBytes
    }

    fun getDailyQuotaInfo(accountId: String): DailyQuotaInfo {
        return dailyQuotaManager.getQuotaInfo(accountId)
    }

    fun updateDailyCloneLimit(unlimited: Boolean, customGb: Long?) {
        if (unlimited) {
            dailyQuotaManager.setUnlimitedDailyLimit()
            _uiState.value = _uiState.value.copy(statusMessage = "Daily clone limit set to Unlimited")
        } else if (customGb != null && customGb > 0L) {
            val updated = dailyQuotaManager.setCustomDailyLimitGb(customGb)
            _uiState.value = _uiState.value.copy(statusMessage = "Daily clone limit updated to ${updated.formattedLimit}")
        }
    }

    fun resetTodayDailyQuota() {
        val account = activeAccount.value ?: return
        dailyQuotaManager.resetToday(account.id)
        _uiState.value = _uiState.value.copy(statusMessage = "Today's clone counter reset for ${account.email}")
    }

    private fun formatBytes(bytes: Long): String {
        if (bytes <= 0) return "0 B"
        val units = arrayOf("B", "KB", "MB", "GB", "TB")
        val digitGroups = (Math.log10(bytes.toDouble()) / Math.log10(1024.0)).toInt()
        val value = bytes / Math.pow(1024.0, digitGroups.toDouble())
        return String.format(Locale.US, "%.1f %s", value, units[digitGroups.coerceIn(0, units.size - 1)])
    }

    fun loadDestinationFolders(
        targetAccountId: String,
        parentFolderId: String = "root",
        tab: CloneDestinationTab = CloneDestinationTab.MY_DRIVE,
        sharedDriveId: String? = null,
        accountEmail: String? = null
    ) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isLoadingFolders = true,
                folderErrorMessage = null
            )
            val result = driveRepository.listDestinationFoldersForAccount(
                accountId = targetAccountId,
                tab = tab.toDriveFolderTab(),
                parentFolderId = parentFolderId,
                sharedDriveId = sharedDriveId,
                accountEmail = accountEmail,
                isStarredTab = tab == CloneDestinationTab.STARRED
            )
            if (result.isSuccess) {
                _uiState.value = _uiState.value.copy(
                    availableDestinationFolders = result.getOrDefault(emptyList()),
                    isLoadingFolders = false,
                    folderErrorMessage = null
                )
            } else {
                _uiState.value = _uiState.value.copy(
                    availableDestinationFolders = emptyList(),
                    isLoadingFolders = false,
                    folderErrorMessage = result.exceptionOrNull()?.message ?: "Could not load folders"
                )
            }
        }
    }

    suspend fun createDestinationFolder(
        targetAccountId: String,
        name: String,
        parentFolderId: String,
        sharedDriveId: String? = null
    ): Result<DriveItem> {
        _uiState.value = _uiState.value.copy(isCreatingFolder = true, folderErrorMessage = null)
        val result = driveRepository.createFolderForAccount(
            accountId = targetAccountId,
            name = name,
            parentFolderId = parentFolderId,
            sharedDriveId = sharedDriveId
        )
        _uiState.value = if (result.isSuccess) {
            val created = result.getOrThrow()
            val updatedList = (_uiState.value.availableDestinationFolders + created)
                .distinctBy { it.id }
                .sortedBy { it.name.lowercase(Locale.US) }
            _uiState.value.copy(
                availableDestinationFolders = updatedList,
                isCreatingFolder = false,
                folderErrorMessage = null
            )
        } else {
            _uiState.value.copy(
                isCreatingFolder = false,
                folderErrorMessage = result.exceptionOrNull()?.message ?: "Could not create folder"
            )
        }
        return result
    }

    fun startServerSideClone(
        sourceAccount: DriveAccount,
        targetAccount: DriveAccount,
        sourceItem: DriveItem,
        targetFolderId: String = "root",
        targetFolderName: String = "My Drive (Root)",
        knownTotalBytes: Long? = null,
        skipSourcePermissionGrant: Boolean = sourceItem.isFromLinkOrId || sourceAccount.id == targetAccount.id
    ) {
        val targetFreeBytes = if (targetAccount.totalQuotaBytes > 0L) {
            targetAccount.totalQuotaBytes - targetAccount.usedQuotaBytes
        } else {
            Long.MAX_VALUE
        }

        val effectiveSize = knownTotalBytes ?: (sourceItem.size ?: 0L)

        // Smart Storage Quota Check: Destination Account space
        if (effectiveSize > 0L && targetAccount.totalQuotaBytes > 0L && targetFreeBytes < effectiveSize) {
            val freeFormatted = formatBytes(targetFreeBytes)
            val requiredFormatted = formatBytes(effectiveSize)
            _uiState.value = _uiState.value.copy(
                isStartingClone = false,
                errorMessage = "Cannot clone '${sourceItem.name}': Target account (${targetAccount.email}) has only $freeFormatted free space, but item requires $requiredFormatted."
            )
            return
        }

        // Pre-check configured daily limit for the target account (it performs the server-side copy)
        if (effectiveSize > 0L && !dailyQuotaManager.canClone(targetAccount.id, effectiveSize)) {
            val limitLabel = dailyQuotaManager.getQuotaInfo(targetAccount.id).formattedLimit
            _uiState.value = _uiState.value.copy(
                isStartingClone = false,
                errorMessage = "Daily limit exceeded! $limitLabel daily transfer limit reached for ${targetAccount.email}. Adjust limit in Transfers Settings or try again tomorrow."
            )
            return
        }

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isStartingClone = true, errorMessage = null)
            try {
                val taskId = clonerRepository.queueTask(
                    sourceAccount = sourceAccount,
                    targetAccount = targetAccount,
                    sourceItem = sourceItem,
                    targetFolderId = targetFolderId,
                    targetFolderName = targetFolderName,
                    knownTotalBytes = knownTotalBytes,
                    skipSourcePermissionGrant = skipSourcePermissionGrant
                )

                // Enqueue in WorkManager with Foreground Service
                appContainer.enqueueCloneTask(
                    taskId = taskId,
                    fileName = sourceItem.name,
                    targetEmail = targetAccount.email
                )

                _uiState.value = _uiState.value.copy(
                    isStartingClone = false,
                    statusMessage = "Transfer queued in background for '${sourceItem.name}'"
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isStartingClone = false,
                    errorMessage = e.message ?: "Failed to queue clone task"
                )
            }
        }
    }

    fun startBatchClone(
        sourceAccount: DriveAccount,
        targetAccount: DriveAccount,
        items: List<DriveItem>,
        targetFolderId: String = "root",
        targetFolderName: String = "My Drive (Root)",
        knownTotalBytes: Long? = null
    ) {
        if (items.isEmpty()) return

        val targetFreeBytes = if (targetAccount.totalQuotaBytes > 0L) {
            targetAccount.totalQuotaBytes - targetAccount.usedQuotaBytes
        } else {
            Long.MAX_VALUE
        }

        val totalFileBytes = knownTotalBytes ?: items.mapNotNull { it.size }.sum()
        if (targetAccount.totalQuotaBytes > 0L && totalFileBytes > 0L && targetFreeBytes < totalFileBytes) {
            val freeFormatted = formatBytes(targetFreeBytes)
            val requiredFormatted = formatBytes(totalFileBytes)
            _uiState.value = _uiState.value.copy(
                isStartingClone = false,
                errorMessage = "Insufficient storage in ${targetAccount.email}. Free space: $freeFormatted, Selected files require: $requiredFormatted."
            )
            return
        }

        // Daily limit check (target account performs the server-side copies)
        if (totalFileBytes > 0L && !dailyQuotaManager.canClone(targetAccount.id, totalFileBytes)) {
            val limitLabel = dailyQuotaManager.getQuotaInfo(targetAccount.id).formattedLimit
            _uiState.value = _uiState.value.copy(
                isStartingClone = false,
                errorMessage = "Daily limit exceeded! $limitLabel daily limit reached for ${targetAccount.email}. Adjust limit in Transfers Settings."
            )
            return
        }

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isStartingClone = true, errorMessage = null)
            try {
                for (item in items) {
                    val taskId = clonerRepository.queueTask(
                        sourceAccount = sourceAccount,
                        targetAccount = targetAccount,
                        sourceItem = item,
                        targetFolderId = targetFolderId,
                        targetFolderName = targetFolderName
                    )
                    appContainer.enqueueCloneTask(
                        taskId = taskId,
                        fileName = item.name,
                        targetEmail = targetAccount.email
                    )
                }
                _uiState.value = _uiState.value.copy(
                    isStartingClone = false,
                    statusMessage = "Queued ${items.size} item(s) for background transfer to ${targetAccount.email}"
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isStartingClone = false,
                    errorMessage = e.message ?: "Failed to queue batch clone tasks"
                )
            }
        }
    }

    fun retryTask(task: CloneTask) {
        viewModelScope.launch {
            clonerRepository.resetTaskForRetry(task.id)
            appContainer.enqueueCloneTask(
                taskId = task.id,
                fileName = task.sourceFileName,
                targetEmail = task.targetAccountEmail
            )
        }
    }

    fun cancelTask(taskId: String) {
        viewModelScope.launch {
            appContainer.cancelCloneTask(taskId)
            clonerRepository.cancelTask(taskId)
        }
    }

    fun deleteTask(taskId: String) {
        viewModelScope.launch {
            clonerRepository.deleteTask(taskId)
        }
    }

    fun deleteTaskAndRevertDrive(taskId: String) {
        viewModelScope.launch {
            clonerRepository.deleteTaskAndRevertDrive(taskId)
        }
    }

    fun extractDriveId(input: String): String {
        val trimmed = input.trim()
        val urlPattern = Regex("(?:/d/|/folders/|id=)([a-zA-Z0-9_-]+)")
        val match = urlPattern.find(trimmed)
        if (match != null) {
            return match.groupValues[1]
        }
        val rawPattern = Regex("([a-zA-Z0-9_-]{20,})")
        val rawMatch = rawPattern.find(trimmed)
        return rawMatch?.groupValues?.get(1) ?: trimmed
    }

    fun resolveDriveLinkForQuickClone(rawInput: String) {
        val trimmed = rawInput.trim()
        if (trimmed.isBlank()) {
            _uiState.value = _uiState.value.copy(
                quickCloneErrorMessage = "Paste a Google Drive file or folder link or ID"
            )
            return
        }
        val extractedId = extractDriveId(trimmed)
        if (extractedId.isBlank()) {
            _uiState.value = _uiState.value.copy(
                quickCloneErrorMessage = "Could not extract a valid Google Drive file or folder ID"
            )
            return
        }

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isResolvingQuickLink = true,
                quickCloneErrorMessage = null
            )
            val googleAccounts = authRepository.getAccountsFlow().first().filter { it.isGoogleAccount }
            if (googleAccounts.isEmpty()) {
                _uiState.value = _uiState.value.copy(
                    isResolvingQuickLink = false,
                    quickCloneErrorMessage = "No Google Drive account connected. Sign in to a Drive account in Accounts first."
                )
                return@launch
            }

            var resolvedItem: DriveItem? = null
            var matchedAccount: DriveAccount? = null
            var lastError: String? = null
            for (account in googleAccounts) {
                val res = driveRepository.getItemInfo(
                    fileId = extractedId,
                    accountId = account.id
                )
                if (res.isSuccess) {
                    resolvedItem = res.getOrThrow().copy(isFromLinkOrId = true)
                    matchedAccount = account
                    break
                } else {
                    lastError = res.exceptionOrNull()?.message
                }
            }

            if (resolvedItem != null && matchedAccount != null) {
                _uiState.value = _uiState.value.copy(
                    isResolvingQuickLink = false,
                    resolvedQuickCloneItem = resolvedItem,
                    resolvedQuickCloneSourceAccount = matchedAccount,
                    quickCloneErrorMessage = null
                )
            } else {
                _uiState.value = _uiState.value.copy(
                    isResolvingQuickLink = false,
                    quickCloneErrorMessage = lastError ?: "Failed to load Drive item info. Make sure one of your logged-in Drive accounts can access this link."
                )
            }
        }
    }

    suspend fun calculateQuickCloneItemSize(items: List<DriveItem>): Long {
        val accountId = _uiState.value.resolvedQuickCloneSourceAccount?.id
            ?: authRepository.getAccountsFlow().first().firstOrNull { it.isGoogleAccount }?.id
        var total = 0L
        for (item in items) {
            total += driveRepository.calculateItemTotalSize(item.id, item.isFolder, accountId)
        }
        return total
    }

    fun clearQuickCloneItem() {
        _uiState.value = _uiState.value.copy(
            resolvedQuickCloneItem = null,
            resolvedQuickCloneSourceAccount = null,
            quickCloneErrorMessage = null
        )
    }

    fun clearQuickCloneError() {
        _uiState.value = _uiState.value.copy(quickCloneErrorMessage = null)
    }

    fun clearCompleted() {
        viewModelScope.launch {
            clonerRepository.clearFinishedTasks()
        }
    }

    fun clearMessages() {
        _uiState.value = _uiState.value.copy(statusMessage = null, errorMessage = null)
    }

    class Factory(
        private val clonerRepository: ClonerRepository,
        private val authRepository: AuthRepository,
        private val driveRepository: DriveRepository,
        private val dailyQuotaManager: DailyQuotaManager,
        private val appContainer: AppContainer
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ClonerViewModel(clonerRepository, authRepository, driveRepository, dailyQuotaManager, appContainer) as T
        }
    }
}
