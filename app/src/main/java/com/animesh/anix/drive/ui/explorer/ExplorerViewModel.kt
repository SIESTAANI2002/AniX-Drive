package com.animesh.anix.drive.ui.explorer

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.animesh.anix.drive.data.download.isApkFile
import com.animesh.anix.drive.data.local.entity.RecentSourceKind
import com.animesh.anix.drive.data.local.entity.RecentViewEntity
import com.animesh.anix.drive.data.remote.WorkerAuthRequiredException
import com.animesh.anix.drive.data.remote.WorkerMaintenanceException
import com.animesh.anix.drive.data.repository.AuthRepository
import com.animesh.anix.drive.data.repository.DriveFolderTab
import com.animesh.anix.drive.data.repository.DriveRepository
import com.animesh.anix.drive.data.repository.RecentHistoryRepository
import com.animesh.anix.drive.data.upload.UploadManager
import com.animesh.anix.drive.data.upload.UploadTask
import com.animesh.anix.drive.domain.model.DriveAccount
import com.animesh.anix.drive.domain.model.DriveFileType
import com.animesh.anix.drive.domain.model.DriveItem
import com.animesh.anix.drive.ui.player.VideoPlaylistBuilder
import com.animesh.anix.drive.ui.player.VideoPlaylistState
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class SortOption(val label: String) {
    NAME("Name (A-Z)"),
    DATE_MODIFIED("Date Modified (Newest)"),
    SIZE("Size (Largest)")
}

enum class DriveTab(val label: String) {
    MY_DRIVE("My Drive"),
    SHARED_DRIVES("Shared Drives"),
    SHARED_WITH_ME("Shared")
}

enum class FileCategoryFilter(val label: String) {
    ALL("All"),
    FOLDERS("Folders"),
    VIDEOS("Videos"),
    PDFS("PDFs"),
    IMAGES("Images"),
    DOCS("Docs"),
    ARCHIVES("Archives")
}

data class Breadcrumb(
    val id: String,
    val name: String,
    val item: DriveItem? = null
)

data class ExplorerUiState(
    val items: List<DriveItem> = emptyList(),
    val rawItems: List<DriveItem> = emptyList(),
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val isGridView: Boolean = false,
    val showFullNames: Boolean = false,
    val searchQuery: String = "",
    val inFolderSearchQuery: String = "",
    val isSearchingInFolder: Boolean = false,
    val searchTypeFilters: Set<String> = emptySet(),
    val searchPeopleFilters: Set<String> = emptySet(),
    val searchModifiedFilter: String? = null,
    val searchResults: List<DriveItem> = emptyList(),
    val isSearching: Boolean = false,
    val selectedTab: DriveTab = DriveTab.MY_DRIVE,
    val activeFilter: FileCategoryFilter = FileCategoryFilter.ALL,
    val breadcrumbs: List<Breadcrumb> = listOf(Breadcrumb("root", "My Drive")),
    val selectedItemForClone: DriveItem? = null,
    val selectedCloneSourceAccount: DriveAccount? = null,
    val selectedItemIds: Set<String> = emptySet(),
    val sortOption: SortOption = SortOption.NAME,
    val errorMessage: String? = null,
    val successMessage: String? = null,
    
    // Storage Info
    val storageUsageBytes: Long = 0L,
    val storageLimitBytes: Long = -1L,
    val storageUsageInDriveBytes: Long = 0L,
    val storageUsageInDriveTrashBytes: Long = 0L,
    
    // File Management State
    val itemForInfo: DriveItem? = null,
    val itemInfoPermissions: List<com.animesh.anix.drive.data.remote.model.PermissionDto> = emptyList(),
    val itemInfoActivities: List<com.animesh.anix.drive.data.remote.model.SharedDriveActivityItem> = emptyList(),
    val isLoadingActivities: Boolean = false,
    val itemToView: DriveItem? = null,
    val pendingApkInstallItem: DriveItem? = null,
    val videoPlaylistToPlay: VideoPlaylistState? = null,
    val isMoveMode: Boolean = false,
    val isCopyMode: Boolean = false,
    val itemToMoveOrCopy: DriveItem? = null,
    val isActionInProgress: Boolean = false,
    val lastOpenedItemId: String? = null,
    val showHiddenSharedDrives: Boolean = false,
    val tabRootItems: Map<DriveTab, List<DriveItem>> = emptyMap(),
    val isWorkerUnlockRequired: Boolean = false,
    val workerUnlockMessage: String? = null,
    val workerNextPageToken: String? = null,
    val workerPageIndex: Int = 0,
    val isLoadingMore: Boolean = false,
    val workerLoadedTotalBytes: Long = 0L
) {
    val isSelectionMode: Boolean
        get() = selectedItemIds.isNotEmpty()

    val currentFolderId: String
        get() = breadcrumbs.lastOrNull()?.id ?: "root"

    val selectedCount: Int
        get() = selectedItemIds.size
}

class ExplorerViewModel(
    val driveRepository: DriveRepository,
    val authRepository: AuthRepository,
    val uploadManager: UploadManager,
    private val lastOpenedMarkerStore: LastOpenedMarkerStore? = null,
    private val uiPrefs: android.content.SharedPreferences? = null,
    private val recentHistoryRepository: RecentHistoryRepository? = null
) : ViewModel() {

    val unifiedRecentEntries: StateFlow<List<RecentViewEntity>> =
        (recentHistoryRepository?.observeRecentViews() ?: emptyFlow())
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val uploadTasks: StateFlow<List<UploadTask>> = uploadManager.tasks
    val maxConcurrentUploads: StateFlow<Int> = uploadManager.maxConcurrent

    private fun resolveLastOpenedId(
        accountId: String? = activeAccount.value?.id,
        tab: DriveTab = _uiState.value.selectedTab,
        folderId: String = currentFolderId
    ): String? = lastOpenedMarkerStore?.getLastOpenedItemId(accountId, tab, folderId)

    private fun persistLastOpenedAsync(
        accountId: String?,
        tab: DriveTab,
        folderId: String,
        itemId: String
    ) {
        if (itemId.isBlank() || lastOpenedMarkerStore == null) return
        viewModelScope.launch(Dispatchers.IO) {
            lastOpenedMarkerStore.recordLastOpened(
                accountId = accountId,
                tab = tab,
                folderId = folderId,
                itemId = itemId
            )
        }
    }

    private fun recordLastOpenedInFolder(
        itemId: String,
        folderId: String = currentFolderId,
        tab: DriveTab = _uiState.value.selectedTab
    ) {
        if (itemId.isBlank()) return
        persistLastOpenedAsync(
            accountId = activeAccount.value?.id,
            tab = tab,
            folderId = folderId,
            itemId = itemId
        )
        if (folderId == currentFolderId && tab == _uiState.value.selectedTab) {
            _uiState.value = _uiState.value.copy(lastOpenedItemId = itemId)
        }
    }

    private fun calculateWorkerFolderLoadedBytes(items: List<DriveItem>): Long {
        if (activeAccount.value?.isCloudflareWorker != true) return 0L
        return items.asSequence()
            .filter { !it.isFolder && it.size > 0L }
            .sumOf { it.size }
    }

    fun switchActiveAccount(accountId: String) {
        folderCache.clear()
        cancelInFolderSearchState()
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isLoading = true,
                selectedTab = DriveTab.MY_DRIVE,
                rawItems = emptyList(),
                items = emptyList(),
                inFolderSearchQuery = "",
                isSearchingInFolder = false,
                breadcrumbs = listOf(Breadcrumb("root", "My Drive")),
                showHiddenSharedDrives = false,
                tabRootItems = emptyMap(),
                isWorkerUnlockRequired = false,
                workerUnlockMessage = null,
                workerLoadedTotalBytes = 0L,
                errorMessage = null,
                lastOpenedItemId = lastOpenedMarkerStore?.getLastOpenedItemId(accountId, DriveTab.MY_DRIVE, "root")
            )
            authRepository.switchActiveAccount(accountId)
        }
    }

    val activeAccount: StateFlow<DriveAccount?> = authRepository.getActiveAccountFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _largeFiles = MutableStateFlow<List<DriveItem>>(emptyList())
    val largeFiles: StateFlow<List<DriveItem>> = _largeFiles.asStateFlow()

    private val _isLoadingLargeFiles = MutableStateFlow(false)
    val isLoadingLargeFiles: StateFlow<Boolean> = _isLoadingLargeFiles.asStateFlow()

    fun loadLargeFiles() {
        viewModelScope.launch {
            _isLoadingLargeFiles.value = true
            val result = driveRepository.getLargeFiles(pageSize = 50)
            if (result.isSuccess) {
                _largeFiles.value = result.getOrDefault(emptyList())
            }
            _isLoadingLargeFiles.value = false
        }
    }

    fun deleteFilesPermanently(fileIds: List<String>, onComplete: (count: Int) -> Unit) {
        viewModelScope.launch {
            var count = 0
            fileIds.forEach { fileId ->
                val res = driveRepository.deletePermanently(fileId)
                if (res.isSuccess) count++
            }
            if (count > 0) {
                invalidateFolderCache(clearAll = true)
                loadCurrentFolder(useCache = false)
            }
            loadLargeFiles()
            fetchStorageQuota()
            onComplete(count)
        }
    }

    private data class FolderCacheKey(
        val accountId: String?,
        val tab: DriveTab,
        val folderId: String,
        val includeHiddenSharedDrives: Boolean
    )

    private val folderCache = mutableMapOf<FolderCacheKey, List<DriveItem>>()

    private fun cacheKeyFor(
        tab: DriveTab = _uiState.value.selectedTab,
        folderId: String = currentFolderId,
        showHidden: Boolean = _uiState.value.showHiddenSharedDrives
    ): FolderCacheKey = FolderCacheKey(
        accountId = activeAccount.value?.id,
        tab = tab,
        folderId = folderId,
        includeHiddenSharedDrives = if (tab == DriveTab.SHARED_DRIVES && folderId == "root") showHidden else false
    )

    private fun invalidateFolderCache(clearAll: Boolean = true) {
        if (clearAll) {
            folderCache.clear()
            _uiState.value = _uiState.value.copy(tabRootItems = emptyMap())
        } else {
            folderCache.remove(cacheKeyFor())
        }
    }

    fun invalidateCacheOnMutation() {
        folderCache.clear()
        _uiState.value = _uiState.value.copy(tabRootItems = emptyMap())
    }

    private val _uiState = MutableStateFlow(
        ExplorerUiState(
            showFullNames = uiPrefs?.getBoolean(KEY_SHOW_FULL_NAMES, false) ?: false
        )
    )
    val uiState: StateFlow<ExplorerUiState> = _uiState.asStateFlow()

    private var searchJob: Job? = null
    private var inFolderSearchJob: Job? = null
    private var inFolderSearchToken: Long = 0L
    private var inFolderSearchMatches: List<DriveItem> = emptyList()
    private var loadFolderJob: Job? = null
    private var loadFolderToken: Long = 0L
    private var searchToken: Long = 0L
    private var lastObservedAccountId: String? = null

    private fun cancelInFolderSearchState() {
        inFolderSearchJob?.cancel()
        inFolderSearchJob = null
        inFolderSearchToken++
        inFolderSearchMatches = emptyList()
    }

    init {
        viewModelScope.launch {
            activeAccount.collect { account ->
                if (account != null) {
                    val accountChanged = lastObservedAccountId != null && lastObservedAccountId != account.id
                    lastObservedAccountId = account.id
                    if (accountChanged) {
                        folderCache.clear()
                    }
                    if (account.isCloudflareWorker) {
                        val rootTitle = account.displayName.ifBlank { "Worker Library" }
                        val updatedCrumbs = if (_uiState.value.breadcrumbs.size <= 1 || accountChanged) {
                            listOf(Breadcrumb("root", rootTitle))
                        } else {
                            _uiState.value.breadcrumbs
                        }
                        _uiState.value = _uiState.value.copy(
                            selectedTab = DriveTab.MY_DRIVE,
                            breadcrumbs = updatedCrumbs,
                            storageUsageBytes = 0L,
                            storageLimitBytes = -1L,
                            storageUsageInDriveBytes = 0L,
                            storageUsageInDriveTrashBytes = 0L
                        )
                    } else if (_uiState.value.breadcrumbs.size == 1 && _uiState.value.selectedTab == DriveTab.MY_DRIVE) {
                        if (_uiState.value.breadcrumbs.first().name != "My Drive") {
                            _uiState.value = _uiState.value.copy(
                                breadcrumbs = listOf(Breadcrumb("root", "My Drive"))
                            )
                        }
                    }
                    loadCurrentFolder(useCache = !accountChanged)
                    if (!account.isCloudflareWorker) {
                        fetchStorageQuota()
                    }
                } else {
                    lastObservedAccountId = null
                    folderCache.clear()
                    _uiState.value = _uiState.value.copy(
                        items = emptyList(),
                        rawItems = emptyList(),
                        selectedItemIds = emptySet(),
                        tabRootItems = emptyMap(),
                        isWorkerUnlockRequired = false,
                        workerUnlockMessage = null,
                        workerLoadedTotalBytes = 0L,
                        isLoading = false
                    )
                }
            }
        }

        viewModelScope.launch {
            uploadManager.uploadCompletedEvent.collect { completedTask ->
                invalidateFolderCache(clearAll = true)
                if (completedTask.targetFolderId == currentFolderId) {
                    loadCurrentFolder(useCache = false)
                }
            }
        }
    }

    val currentFolderId: String
        get() = _uiState.value.breadcrumbs.lastOrNull()?.id ?: "root"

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
                // Automatically switch to this new account
                if (account != null) {
                    switchActiveAccount(account.id)
                }
            } else {
                val ex = result.exceptionOrNull()
                if (ex is com.animesh.anix.drive.data.repository.ConsentRequiredException) {
                    // Requires UserRecoverableAuthException handling via intent
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        errorMessage = "Consent required. Please try again."
                    )
                } else {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        errorMessage = ex?.localizedMessage ?: "Failed to connect Google Drive."
                    )
                }
            }
        }
    }

    fun fetchStorageQuota() {
        viewModelScope.launch {
            val result = driveRepository.getStorageQuota()
            if (result.isSuccess) {
                val quota = result.getOrNull()
                _uiState.value = _uiState.value.copy(
                    storageUsageBytes = quota?.usage?.toLongOrNull() ?: 0L,
                    storageLimitBytes = quota?.limit?.toLongOrNull() ?: -1L,
                    storageUsageInDriveBytes = quota?.usageInDrive?.toLongOrNull() ?: 0L,
                    storageUsageInDriveTrashBytes = quota?.usageInDriveTrash?.toLongOrNull() ?: 0L
                )
            }
        }
    }

    private fun sortItems(items: List<DriveItem>, option: SortOption): List<DriveItem> {
        return when (option) {
            SortOption.NAME -> {
                items.sortedWith(
                    compareByDescending<DriveItem> { it.isFolder }
                        .thenBy(String.CASE_INSENSITIVE_ORDER) { it.name }
                )
            }
            SortOption.DATE_MODIFIED -> {
                items.sortedWith(
                    compareByDescending<DriveItem> { it.isFolder }
                        .thenByDescending { it.modifiedTime.orEmpty() }
                )
            }
            SortOption.SIZE -> {
                items.sortedWith(
                    compareByDescending<DriveItem> { it.isFolder }
                        .thenByDescending { it.size ?: 0L }
                )
            }
        }
    }

    private fun filterAndSortItems(
        raw: List<DriveItem>,
        filter: FileCategoryFilter,
        sort: SortOption
    ): List<DriveItem> {
        val filtered = when (filter) {
            FileCategoryFilter.ALL -> raw
            FileCategoryFilter.FOLDERS -> raw.filter { it.isFolder }
            FileCategoryFilter.VIDEOS -> raw.filter {
                !it.isFolder && (it.mimeType.startsWith("video/") || it.fileExtension.lowercase() in listOf("mp4", "mkv", "avi", "webm", "mov", "flv", "ts", "m4v", "wmv", "3gp"))
            }
            FileCategoryFilter.PDFS -> raw.filter {
                !it.isFolder && (it.mimeType == "application/pdf" || it.fileExtension.lowercase() == "pdf")
            }
            FileCategoryFilter.IMAGES -> raw.filter {
                !it.isFolder && (it.mimeType.startsWith("image/") || it.fileExtension.lowercase() in listOf("jpg", "jpeg", "png", "webp", "gif", "svg", "bmp", "ico", "heic"))
            }
            FileCategoryFilter.DOCS -> raw.filter {
                !it.isFolder && (it.mimeType.contains("document") || it.mimeType.contains("sheet") || it.mimeType.contains("presentation") ||
                        it.fileExtension.lowercase() in listOf("doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "csv", "odt", "ods", "odp"))
            }
            FileCategoryFilter.ARCHIVES -> raw.filter {
                !it.isFolder && (it.mimeType.contains("zip") || it.mimeType.contains("tar") || it.mimeType.contains("compressed") ||
                        it.fileExtension.lowercase() in listOf("zip", "rar", "7z", "tar", "gz", "bz2", "xz", "iso", "tgz"))
            }
        }
        return sortItems(filtered, sort)
    }

    fun setCategoryFilter(filter: FileCategoryFilter) {
        val baseItems = if (_uiState.value.inFolderSearchQuery.isNotBlank()) inFolderSearchMatches else _uiState.value.rawItems
        _uiState.value = _uiState.value.copy(
            activeFilter = filter,
            items = filterAndSortItems(baseItems, filter, _uiState.value.sortOption)
        )
    }

    fun selectTab(tab: DriveTab) {
        if (activeAccount.value?.isCloudflareWorker == true && tab != DriveTab.MY_DRIVE) return
        if (_uiState.value.selectedTab == tab) return
        loadFolderJob?.cancel()
        loadFolderToken++
        cancelInFolderSearchState()
        val rootName = when (tab) {
            DriveTab.MY_DRIVE -> "My Drive"
            DriveTab.SHARED_DRIVES -> "Shared Drives"
            DriveTab.SHARED_WITH_ME -> "Shared"
        }
        val key = cacheKeyFor(tab = tab, folderId = "root")
        val cached = folderCache[key]
        if (cached != null) {
            val sorted = filterAndSortItems(cached, FileCategoryFilter.ALL, _uiState.value.sortOption)
            _uiState.value = _uiState.value.copy(
                selectedTab = tab,
                breadcrumbs = listOf(Breadcrumb("root", rootName)),
                rawItems = cached,
                items = sorted,
                inFolderSearchQuery = "",
                isSearchingInFolder = false,
                isLoading = false,
                isRefreshing = false,
                errorMessage = null,
                activeFilter = FileCategoryFilter.ALL,
                selectedItemIds = emptySet(),
                tabRootItems = _uiState.value.tabRootItems + (tab to sorted),
                workerLoadedTotalBytes = calculateWorkerFolderLoadedBytes(cached),
                lastOpenedItemId = resolveLastOpenedId(folderId = "root", tab = tab)
            )
            return
        }
        _uiState.value = _uiState.value.copy(
            selectedTab = tab,
            breadcrumbs = listOf(Breadcrumb("root", rootName)),
            rawItems = emptyList(),
            items = emptyList(),
            inFolderSearchQuery = "",
            isSearchingInFolder = false,
            isLoading = true,
            isRefreshing = false,
            errorMessage = null,
            activeFilter = FileCategoryFilter.ALL,
            selectedItemIds = emptySet(),
            workerLoadedTotalBytes = 0L,
            lastOpenedItemId = resolveLastOpenedId(folderId = "root", tab = tab)
        )
        loadCurrentFolder(useCache = false)
    }

    fun setShowHiddenSharedDrives(showHidden: Boolean) {
        if (_uiState.value.showHiddenSharedDrives == showHidden) return
        _uiState.value = _uiState.value.copy(
            showHiddenSharedDrives = showHidden,
            selectedItemIds = emptySet()
        )
        if (_uiState.value.selectedTab == DriveTab.SHARED_DRIVES && currentFolderId == "root") {
            loadCurrentFolder(useCache = true)
        }
    }

    fun loadCurrentFolder(useCache: Boolean = false) {
        val targetTab = _uiState.value.selectedTab
        val folderId = currentFolderId
        val showHidden = _uiState.value.showHiddenSharedDrives
        val key = cacheKeyFor(tab = targetTab, folderId = folderId, showHidden = showHidden)
        if (useCache) {
            val cached = folderCache[key]
            if (cached != null) {
                loadFolderJob?.cancel()
                loadFolderToken++
                val sorted = filterAndSortItems(cached, _uiState.value.activeFilter, _uiState.value.sortOption)
                val nextTabRoots = if (folderId == "root") {
                    _uiState.value.tabRootItems + (targetTab to sorted)
                } else {
                    _uiState.value.tabRootItems
                }
                _uiState.value = _uiState.value.copy(
                    rawItems = cached,
                    items = sorted,
                    isLoading = false,
                    isRefreshing = false,
                    errorMessage = null,
                    isWorkerUnlockRequired = false,
                    workerUnlockMessage = null,
                    tabRootItems = nextTabRoots,
                    workerLoadedTotalBytes = calculateWorkerFolderLoadedBytes(cached),
                    lastOpenedItemId = resolveLastOpenedId(folderId = folderId, tab = targetTab)
                )
                return
            }
        }

        val repoTab = when (targetTab) {
            DriveTab.MY_DRIVE -> DriveFolderTab.MY_DRIVE
            DriveTab.SHARED_DRIVES -> DriveFolderTab.SHARED_DRIVES
            DriveTab.SHARED_WITH_ME -> DriveFolderTab.SHARED_WITH_ME
        }
        val currentFolderName = _uiState.value.breadcrumbs.lastOrNull()?.name ?: "My Drive"
        val token = ++loadFolderToken
        loadFolderJob?.cancel()

        loadFolderJob = viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isLoading = true,
                errorMessage = null,
                isWorkerUnlockRequired = false,
                workerUnlockMessage = null,
                lastOpenedItemId = resolveLastOpenedId(folderId = folderId, tab = targetTab)
            )
            try {
                val activeAcc = activeAccount.value
                val currentBreadcrumbItem = _uiState.value.breadcrumbs.lastOrNull()?.item
                val breadcrumbNodeOverride = currentBreadcrumbItem?.workerNodeIndex
                val effectiveWorkerAccountId = currentBreadcrumbItem?.workerId ?: activeAcc?.id
                if (activeAcc?.isCloudflareWorker == true && repoTab == DriveFolderTab.MY_DRIVE) {
                    val workerPageRes = driveRepository.listWorkerDirectoryPage(
                        folderId = folderId,
                        pageToken = null,
                        pageIndex = 0,
                        accountId = effectiveWorkerAccountId,
                        nodeIndexOverride = breadcrumbNodeOverride
                    )
                    if (token != loadFolderToken ||
                        _uiState.value.selectedTab != targetTab ||
                        currentFolderId != folderId
                    ) {
                        return@launch
                    }
                    if (workerPageRes.isSuccess) {
                        val page = workerPageRes.getOrThrow()
                        val raw = page.items
                        folderCache[key] = raw
                        val sorted = filterAndSortItems(raw, _uiState.value.activeFilter, _uiState.value.sortOption)
                        val nextTabRoots = if (folderId == "root") {
                            _uiState.value.tabRootItems + (targetTab to sorted)
                        } else {
                            _uiState.value.tabRootItems
                        }
                        _uiState.value = _uiState.value.copy(
                            rawItems = raw,
                            items = sorted,
                            isLoading = false,
                            isRefreshing = false,
                            isLoadingMore = false,
                            workerNextPageToken = page.nextPageToken,
                            workerPageIndex = 0,
                            isWorkerUnlockRequired = false,
                            workerUnlockMessage = null,
                            tabRootItems = nextTabRoots,
                            workerLoadedTotalBytes = calculateWorkerFolderLoadedBytes(raw),
                            lastOpenedItemId = resolveLastOpenedId(folderId = folderId, tab = targetTab)
                        )
                    } else {
                        val ex = workerPageRes.exceptionOrNull()
                        val unlockNeeded = ex is WorkerAuthRequiredException || ex is WorkerMaintenanceException
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            isRefreshing = false,
                            isLoadingMore = false,
                            workerNextPageToken = null,
                            workerLoadedTotalBytes = 0L,
                            isWorkerUnlockRequired = unlockNeeded,
                            workerUnlockMessage = if (unlockNeeded) ex?.message else null,
                            errorMessage = ex?.message ?: "Failed to load files"
                        )
                    }
                    return@launch
                }

                val result = driveRepository.listFiles(
                    folderId = folderId,
                    searchQuery = null,
                    tab = repoTab,
                    parentFolderName = currentFolderName,
                    includeHiddenSharedDrives = key.includeHiddenSharedDrives
                )
                if (token != loadFolderToken ||
                    _uiState.value.selectedTab != targetTab ||
                    currentFolderId != folderId ||
                    _uiState.value.showHiddenSharedDrives != showHidden
                ) {
                    return@launch
                }
                if (result.isSuccess) {
                    val raw = result.getOrDefault(emptyList())
                    folderCache[key] = raw
                    val sorted = filterAndSortItems(raw, _uiState.value.activeFilter, _uiState.value.sortOption)
                    val nextTabRoots = if (folderId == "root") {
                        _uiState.value.tabRootItems + (targetTab to sorted)
                    } else {
                        _uiState.value.tabRootItems
                    }
                    _uiState.value = _uiState.value.copy(
                        rawItems = raw,
                        items = sorted,
                        isLoading = false,
                        isRefreshing = false,
                        workerNextPageToken = null,
                        workerPageIndex = 0,
                        isWorkerUnlockRequired = false,
                        workerUnlockMessage = null,
                        workerLoadedTotalBytes = 0L,
                        tabRootItems = nextTabRoots,
                        lastOpenedItemId = resolveLastOpenedId(folderId = folderId, tab = targetTab)
                    )
                } else {
                    val ex = result.exceptionOrNull()
                    val unlockNeeded = ex is WorkerAuthRequiredException || ex is WorkerMaintenanceException
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        isRefreshing = false,
                        isWorkerUnlockRequired = unlockNeeded,
                        workerUnlockMessage = if (unlockNeeded) ex?.message else null,
                        errorMessage = ex?.message ?: "Failed to load files"
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (token == loadFolderToken) {
                    val unlockNeeded = e is WorkerAuthRequiredException || e is WorkerMaintenanceException
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        isRefreshing = false,
                        isWorkerUnlockRequired = unlockNeeded,
                        workerUnlockMessage = if (unlockNeeded) e.message else null,
                        errorMessage = e.message ?: "Failed to load files"
                    )
                }
            }
        }
    }

    fun refreshCurrentFolder() {
        val targetTab = _uiState.value.selectedTab
        val folderId = currentFolderId
        val showHidden = _uiState.value.showHiddenSharedDrives
        val key = cacheKeyFor(tab = targetTab, folderId = folderId, showHidden = showHidden)
        folderCache.remove(key)
        if (targetTab == DriveTab.SHARED_DRIVES && folderId == "root") {
            val currentDriveIds = _uiState.value.rawItems.filter { it.isSharedDriveRoot }.map { it.id }
            driveRepository.clearSharedDriveInsightsCache(currentDriveIds.ifEmpty { null })
        }
        val repoTab = when (targetTab) {
            DriveTab.MY_DRIVE -> DriveFolderTab.MY_DRIVE
            DriveTab.SHARED_DRIVES -> DriveFolderTab.SHARED_DRIVES
            DriveTab.SHARED_WITH_ME -> DriveFolderTab.SHARED_WITH_ME
        }
        val currentFolderName = _uiState.value.breadcrumbs.lastOrNull()?.name ?: "My Drive"
        val token = ++loadFolderToken
        loadFolderJob?.cancel()

        loadFolderJob = viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isRefreshing = true,
                errorMessage = null,
                isWorkerUnlockRequired = false,
                workerUnlockMessage = null
            )
            try {
                val activeAcc = activeAccount.value
                val currentBreadcrumbItem = _uiState.value.breadcrumbs.lastOrNull()?.item
                val breadcrumbNodeOverride = currentBreadcrumbItem?.workerNodeIndex
                val effectiveWorkerAccountId = currentBreadcrumbItem?.workerId ?: activeAcc?.id
                if (activeAcc?.isCloudflareWorker == true && repoTab == DriveFolderTab.MY_DRIVE) {
                    val workerPageRes = driveRepository.listWorkerDirectoryPage(
                        folderId = folderId,
                        pageToken = null,
                        pageIndex = 0,
                        accountId = effectiveWorkerAccountId,
                        nodeIndexOverride = breadcrumbNodeOverride
                    )
                    if (token != loadFolderToken ||
                        _uiState.value.selectedTab != targetTab ||
                        currentFolderId != folderId
                    ) {
                        return@launch
                    }
                    if (workerPageRes.isSuccess) {
                        val page = workerPageRes.getOrThrow()
                        val raw = page.items
                        folderCache[key] = raw
                        val sorted = filterAndSortItems(raw, _uiState.value.activeFilter, _uiState.value.sortOption)
                        val nextTabRoots = if (folderId == "root") {
                            _uiState.value.tabRootItems + (targetTab to sorted)
                        } else {
                            _uiState.value.tabRootItems
                        }
                        _uiState.value = _uiState.value.copy(
                            rawItems = raw,
                            items = sorted,
                            isLoading = false,
                            isRefreshing = false,
                            workerNextPageToken = page.nextPageToken,
                            workerPageIndex = 0,
                            isWorkerUnlockRequired = false,
                            workerUnlockMessage = null,
                            workerLoadedTotalBytes = calculateWorkerFolderLoadedBytes(raw),
                            tabRootItems = nextTabRoots
                        )
                    } else {
                        val ex = workerPageRes.exceptionOrNull()
                        val unlockNeeded = ex is WorkerAuthRequiredException || ex is WorkerMaintenanceException
                        _uiState.value = _uiState.value.copy(
                            isRefreshing = false,
                            isWorkerUnlockRequired = unlockNeeded,
                            workerUnlockMessage = if (unlockNeeded) ex?.message else null,
                            errorMessage = ex?.message ?: "Failed to refresh files"
                        )
                    }
                    return@launch
                }

                val result = driveRepository.listFiles(
                    folderId = folderId,
                    searchQuery = null,
                    tab = repoTab,
                    parentFolderName = currentFolderName,
                    includeHiddenSharedDrives = key.includeHiddenSharedDrives
                )
                if (token != loadFolderToken ||
                    _uiState.value.selectedTab != targetTab ||
                    currentFolderId != folderId ||
                    _uiState.value.showHiddenSharedDrives != showHidden
                ) {
                    return@launch
                }
                if (result.isSuccess) {
                    val raw = result.getOrDefault(emptyList())
                    folderCache[key] = raw
                    val sorted = filterAndSortItems(raw, _uiState.value.activeFilter, _uiState.value.sortOption)
                    val nextTabRoots = if (folderId == "root") {
                        _uiState.value.tabRootItems + (targetTab to sorted)
                    } else {
                        _uiState.value.tabRootItems
                    }
                    _uiState.value = _uiState.value.copy(
                        rawItems = raw,
                        items = sorted,
                        isLoading = false,
                        isRefreshing = false,
                        workerNextPageToken = null,
                        workerPageIndex = 0,
                        isWorkerUnlockRequired = false,
                        workerUnlockMessage = null,
                        workerLoadedTotalBytes = 0L,
                        tabRootItems = nextTabRoots
                    )
                } else {
                    val ex = result.exceptionOrNull()
                    val unlockNeeded = ex is WorkerAuthRequiredException || ex is WorkerMaintenanceException
                    _uiState.value = _uiState.value.copy(
                        isRefreshing = false,
                        isWorkerUnlockRequired = unlockNeeded,
                        workerUnlockMessage = if (unlockNeeded) ex?.message else null,
                        errorMessage = ex?.message ?: "Failed to refresh files"
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (token == loadFolderToken) {
                    val unlockNeeded = e is WorkerAuthRequiredException || e is WorkerMaintenanceException
                    _uiState.value = _uiState.value.copy(
                        isRefreshing = false,
                        isWorkerUnlockRequired = unlockNeeded,
                        workerUnlockMessage = if (unlockNeeded) e.message else null,
                        errorMessage = e.message ?: "Failed to refresh files"
                    )
                }
            }
        }
    }

    fun loadNextWorkerPage() {
        val account = activeAccount.value ?: return
        if (!account.isCloudflareWorker) return
        val nextToken = _uiState.value.workerNextPageToken ?: return
        if (_uiState.value.isLoadingMore || _uiState.value.isLoading) return

        val folderId = currentFolderId
        val nextPageIndex = _uiState.value.workerPageIndex + 1
        val currentBreadcrumbItem = _uiState.value.breadcrumbs.lastOrNull()?.item
        val breadcrumbNodeOverride = currentBreadcrumbItem?.workerNodeIndex
        val effectiveWorkerAccountId = currentBreadcrumbItem?.workerId ?: account.id

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoadingMore = true)
            val pageRes = driveRepository.listWorkerDirectoryPage(
                folderId = folderId,
                pageToken = nextToken,
                pageIndex = nextPageIndex,
                accountId = effectiveWorkerAccountId,
                nodeIndexOverride = breadcrumbNodeOverride
            )
            if (currentFolderId != folderId || activeAccount.value?.id != account.id) {
                _uiState.value = _uiState.value.copy(isLoadingMore = false)
                return@launch
            }
            if (pageRes.isSuccess) {
                val page = pageRes.getOrThrow()
                val existingKeys = _uiState.value.rawItems.map { "${it.workerId.orEmpty()}_${it.id}_${it.workerNodeIndex ?: -1}" }.toHashSet()
                val combinedRaw = _uiState.value.rawItems + page.items.filter { existingKeys.add("${it.workerId.orEmpty()}_${it.id}_${it.workerNodeIndex ?: -1}") }
                folderCache[cacheKeyFor(folderId = folderId)] = combinedRaw
                val sorted = filterAndSortItems(combinedRaw, _uiState.value.activeFilter, _uiState.value.sortOption)
                _uiState.value = _uiState.value.copy(
                    rawItems = combinedRaw,
                    items = sorted,
                    isLoadingMore = false,
                    workerNextPageToken = page.nextPageToken,
                    workerPageIndex = nextPageIndex,
                    workerLoadedTotalBytes = calculateWorkerFolderLoadedBytes(combinedRaw)
                )
            } else {
                _uiState.value = _uiState.value.copy(
                    isLoadingMore = false,
                    errorMessage = pageRes.exceptionOrNull()?.message ?: "Failed to load more files"
                )
            }
        }
    }

    fun selectWorkerNodeFilter(nodeIndex: Int?) {
        val account = activeAccount.value ?: return
        if (!account.isCloudflareWorker) return
        viewModelScope.launch {
            folderCache.clear()
            _uiState.value = _uiState.value.copy(
                workerNextPageToken = null,
                workerPageIndex = 0
            )
            authRepository.updateWorkerSelectedNode(account.id, nodeIndex)
        }
    }

    fun selectWorkerRootPrefix(rootPrefix: String) {
        val account = activeAccount.value ?: return
        if (!account.isCloudflareWorker) return
        val normalizedRoot = com.animesh.anix.drive.data.remote.CloudflareWorkerProtocol.normalizeRootPrefix(rootPrefix)
        if (normalizedRoot == account.workerRootPrefix) return
        viewModelScope.launch {
            folderCache.clear()
            val rootTitle = account.displayName.ifBlank { "Worker Library" }
            _uiState.value = _uiState.value.copy(
                breadcrumbs = listOf(Breadcrumb("root", rootTitle)),
                workerNextPageToken = null,
                workerPageIndex = 0
            )
            authRepository.updateWorkerRootPrefix(account.id, normalizedRoot)
        }
    }

    fun rescanWorkerNodes() {
        val account = activeAccount.value ?: return
        if (!account.isCloudflareWorker) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isRefreshing = true, errorMessage = null)
            val res = driveRepository.rescanWorkerNodes(account.id)
            folderCache.clear()
            if (res.isSuccess) {
                val nodes = res.getOrDefault(emptyList())
                _mainFeedbackMessage.value = if (nodes.isNotEmpty()) {
                    "Discovered ${nodes.size} Worker node(s): ${nodes.joinToString(", ") { "#$it" }}"
                } else {
                    "Worker node scan completed."
                }
                loadCurrentFolder(useCache = false)
            } else {
                _uiState.value = _uiState.value.copy(
                    isRefreshing = false,
                    errorMessage = res.exceptionOrNull()?.message ?: "Could not scan Worker nodes"
                )
            }
        }
    }

    fun unlockActiveWorkerWithAdminKey(adminKey: String) {
        unlockActiveWorker(adminKey = adminKey, nodeUsername = null, nodePassword = null)
    }

    fun unlockActiveWorker(
        adminKey: String?,
        nodeUsername: String?,
        nodePassword: String?
    ) {
        val account = activeAccount.value ?: return
        if (!account.isCloudflareWorker) return
        val cleanedKey = adminKey?.trim().orEmpty()
        val cleanedUser = nodeUsername?.trim().orEmpty()
        val cleanedPass = nodePassword.orEmpty()
        if (cleanedKey.isBlank() && cleanedUser.isBlank() && cleanedPass.isBlank()) {
            _mainFeedbackMessage.value = "Enter folder username/password or an Admin key."
            return
        }
        val effectiveWorkerId = _uiState.value.breadcrumbs.lastOrNull()?.item?.workerId
            ?: if (account.isAllWorkersMode) {
                _uiState.value.items.firstOrNull { !it.workerId.isNullOrBlank() }?.workerId ?: account.id
            } else {
                account.id
            }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            val res = authRepository.unlockWorkerCredentials(
                workerId = effectiveWorkerId,
                adminKey = cleanedKey.ifBlank { null },
                nodeUsername = cleanedUser.ifBlank { null },
                nodePassword = cleanedPass.ifBlank { null }
            )
            if (res.isSuccess) {
                folderCache.clear()
                _uiState.value = _uiState.value.copy(
                    isWorkerUnlockRequired = false,
                    workerUnlockMessage = null,
                    successMessage = "Unlocked ${account.displayName}"
                )
                loadCurrentFolder(useCache = false)
            } else {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    isWorkerUnlockRequired = true,
                    workerUnlockMessage = res.exceptionOrNull()?.message ?: "Invalid Worker credentials"
                )
            }
        }
    }

    suspend fun calculateItemSize(item: DriveItem): Long {
        val activeAcc = activeAccount.value
        val accountId = if (activeAcc?.isCloudflareWorker == true) {
            _uiState.value.selectedCloneSourceAccount?.id
                ?: authRepository.getAccountsFlow().first().firstOrNull { it.isGoogleAccount }?.id
                ?: activeAcc.id
        } else {
            activeAcc?.id
        }
        return driveRepository.calculateItemTotalSize(item.id, item.isFolder, accountId)
    }

    suspend fun calculateTotalSize(items: List<DriveItem>): Long {
        var total = 0L
        for (item in items) {
            total += calculateItemSize(item)
        }
        return total
    }

    fun setSortOption(option: SortOption) {
        val baseItems = if (_uiState.value.inFolderSearchQuery.isNotBlank()) inFolderSearchMatches else _uiState.value.rawItems
        val sorted = filterAndSortItems(baseItems, _uiState.value.activeFilter, option)
        _uiState.value = _uiState.value.copy(
            sortOption = option,
            items = sorted
        )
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

    fun fetchItemFromLinkOrId(input: String, onResult: (Result<DriveItem>) -> Unit) {
        val trimmed = input.trim()
        if (trimmed.isBlank()) {
            onResult(Result.failure(IllegalArgumentException("Please enter a valid Drive or Worker link / ID")))
            return
        }
        viewModelScope.launch {
            val workerResolved = driveRepository.resolveWorkerUrlOrPathIfApplicable(trimmed)
            if (workerResolved != null) {
                onResult(workerResolved)
                return@launch
            }
            val id = extractDriveId(trimmed)
            if (id.isBlank()) {
                onResult(Result.failure(IllegalArgumentException("Please enter a valid Google Drive or Worker link")))
                return@launch
            }
            val activeAcc = activeAccount.value
            val explicitGoogleSource = if (activeAcc?.isCloudflareWorker == true) {
                val googleAcc = authRepository.getAccountsFlow().first().firstOrNull { it.isGoogleAccount }
                if (googleAcc == null) {
                    onResult(Result.failure(IllegalStateException("Connect at least one Google Drive account to clone Drive links.")))
                    return@launch
                }
                googleAcc
            } else {
                null
            }
            val res = driveRepository.getItemInfo(
                fileId = id,
                accountId = explicitGoogleSource?.id
            ).map { it.copy(isFromLinkOrId = true) }
            if (res.isSuccess && explicitGoogleSource != null) {
                _uiState.value = _uiState.value.copy(selectedCloneSourceAccount = explicitGoogleSource)
            }
            onResult(res)
        }
    }

    fun startSelection(itemId: String) {
        _uiState.value = _uiState.value.copy(selectedItemIds = setOf(itemId))
    }

    fun toggleItemSelection(itemId: String) {
        val current = _uiState.value.selectedItemIds.toMutableSet()
        if (current.contains(itemId)) {
            current.remove(itemId)
        } else {
            current.add(itemId)
        }
        _uiState.value = _uiState.value.copy(selectedItemIds = current)
    }

    fun selectAll() {
        val allIds = _uiState.value.items.map { it.id }.toSet()
        _uiState.value = _uiState.value.copy(selectedItemIds = allIds)
    }

    fun clearSelection() {
        _uiState.value = _uiState.value.copy(selectedItemIds = emptySet())
    }

    fun getSelectedItems(): List<DriveItem> {
        val selectedIds = _uiState.value.selectedItemIds
        return _uiState.value.items.filter { it.id in selectedIds }
    }

    private fun rejectWorkerMutationIfReadOnly(item: DriveItem? = null): Boolean {
        if (activeAccount.value?.isCloudflareWorker == true || item?.isWorkerItem == true) {
            val msg = "Cloudflare Worker libraries are read-only."
            _mainFeedbackMessage.value = msg
            _uiState.value = _uiState.value.copy(errorMessage = msg)
            return true
        }
        return false
    }

    fun deleteSelected() {
        val itemsToDelete = getSelectedItems()
        if (itemsToDelete.isEmpty()) return
        if (rejectWorkerMutationIfReadOnly(itemsToDelete.firstOrNull())) return

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            var successCount = 0
            var failCount = 0
            for (item in itemsToDelete) {
                val res = driveRepository.moveToTrash(item.id)
                if (res.isSuccess) successCount++ else failCount++
            }
            _uiState.value = _uiState.value.copy(
                selectedItemIds = emptySet(),
                successMessage = if (failCount == 0) "Moved $successCount items to trash" else "Moved $successCount items ($failCount failed)"
            )
            invalidateFolderCache(clearAll = true)
            loadCurrentFolder(useCache = false)
        }
    }

    fun openFolder(folder: DriveItem) {
        if (!folder.isFolder) return
        val parentFolderId = currentFolderId
        val activeTab = _uiState.value.selectedTab
        cancelInFolderSearchState()
        persistLastOpenedAsync(
            accountId = activeAccount.value?.id,
            tab = activeTab,
            folderId = parentFolderId,
            itemId = folder.id
        )
        val targetId = if (folder.isWorkerItem) {
            folder.workerPath?.takeIf { it.isNotBlank() } ?: folder.targetOrSelfId
        } else {
            folder.targetOrSelfId
        }
        val currentBreadcrumbs = _uiState.value.breadcrumbs.toMutableList()
        currentBreadcrumbs.add(Breadcrumb(targetId, folder.name, folder))
        val cached = folderCache[cacheKeyFor(tab = activeTab, folderId = targetId)]
        if (cached != null) {
            val sorted = filterAndSortItems(cached, _uiState.value.activeFilter, _uiState.value.sortOption)
            _uiState.value = _uiState.value.copy(
                breadcrumbs = currentBreadcrumbs,
                rawItems = cached,
                items = sorted,
                inFolderSearchQuery = "",
                isSearchingInFolder = false,
                isLoading = false,
                isRefreshing = false,
                errorMessage = null,
                isWorkerUnlockRequired = false,
                workerUnlockMessage = null,
                selectedItemIds = emptySet(),
                workerLoadedTotalBytes = calculateWorkerFolderLoadedBytes(cached),
                lastOpenedItemId = resolveLastOpenedId(folderId = targetId, tab = activeTab)
            )
            return
        }
        _uiState.value = _uiState.value.copy(
            breadcrumbs = currentBreadcrumbs,
            rawItems = emptyList(),
            items = emptyList(),
            inFolderSearchQuery = "",
            isSearchingInFolder = false,
            isLoading = true,
            isWorkerUnlockRequired = false,
            workerUnlockMessage = null,
            selectedItemIds = emptySet(),
            workerLoadedTotalBytes = 0L,
            lastOpenedItemId = resolveLastOpenedId(folderId = targetId, tab = activeTab)
        )
        loadCurrentFolder(useCache = false)
    }

    fun navigateToBreadcrumb(index: Int) {
        if (index < 0 || index >= _uiState.value.breadcrumbs.size) return
        cancelInFolderSearchState()
        val newBreadcrumbs = _uiState.value.breadcrumbs.take(index + 1)
        val targetFolderId = newBreadcrumbs.lastOrNull()?.id ?: "root"
        val cached = folderCache[cacheKeyFor(folderId = targetFolderId)]
        if (cached != null) {
            val sorted = filterAndSortItems(cached, _uiState.value.activeFilter, _uiState.value.sortOption)
            _uiState.value = _uiState.value.copy(
                breadcrumbs = newBreadcrumbs,
                rawItems = cached,
                items = sorted,
                inFolderSearchQuery = "",
                isSearchingInFolder = false,
                isLoading = false,
                isRefreshing = false,
                errorMessage = null,
                selectedItemIds = emptySet(),
                workerLoadedTotalBytes = calculateWorkerFolderLoadedBytes(cached),
                lastOpenedItemId = resolveLastOpenedId(folderId = targetFolderId)
            )
            return
        }
        _uiState.value = _uiState.value.copy(
            breadcrumbs = newBreadcrumbs,
            rawItems = emptyList(),
            items = emptyList(),
            inFolderSearchQuery = "",
            isSearchingInFolder = false,
            isLoading = true,
            selectedItemIds = emptySet(),
            workerLoadedTotalBytes = 0L,
            lastOpenedItemId = resolveLastOpenedId(folderId = targetFolderId)
        )
        loadCurrentFolder(useCache = false)
    }

    fun navigateToFolder(folderId: String, folderName: String) {
        cancelInFolderSearchState()
        if (folderId == "root" || folderName.equals("My Drive", ignoreCase = true)) {
            _uiState.value = _uiState.value.copy(
                selectedTab = DriveTab.MY_DRIVE,
                breadcrumbs = listOf(Breadcrumb("root", "My Drive")),
                rawItems = emptyList(),
                items = emptyList(),
                inFolderSearchQuery = "",
                isSearchingInFolder = false,
                isLoading = true,
                selectedItemIds = emptySet(),
                lastOpenedItemId = resolveLastOpenedId(tab = DriveTab.MY_DRIVE, folderId = "root")
            )
            loadCurrentFolder(useCache = true)
            return
        }
        if (folderName.equals("Shared with me", ignoreCase = true)) {
            _uiState.value = _uiState.value.copy(
                selectedTab = DriveTab.SHARED_WITH_ME,
                breadcrumbs = listOf(Breadcrumb("root", "Shared with me")),
                rawItems = emptyList(),
                items = emptyList(),
                inFolderSearchQuery = "",
                isSearchingInFolder = false,
                isLoading = true,
                selectedItemIds = emptySet(),
                lastOpenedItemId = resolveLastOpenedId(tab = DriveTab.SHARED_WITH_ME, folderId = "root")
            )
            loadCurrentFolder(useCache = true)
            return
        }
        if (folderName.equals("Shared Drives", ignoreCase = true)) {
            _uiState.value = _uiState.value.copy(
                selectedTab = DriveTab.SHARED_DRIVES,
                breadcrumbs = listOf(Breadcrumb("root", "Shared Drives")),
                rawItems = emptyList(),
                items = emptyList(),
                inFolderSearchQuery = "",
                isSearchingInFolder = false,
                isLoading = true,
                selectedItemIds = emptySet(),
                lastOpenedItemId = resolveLastOpenedId(tab = DriveTab.SHARED_DRIVES, folderId = "root")
            )
            loadCurrentFolder(useCache = true)
            return
        }

        val activeAcc = activeAccount.value
        if (activeAcc?.isCloudflareWorker == true) {
            val rootBreadcrumb = Breadcrumb("root", activeAcc.displayName.ifBlank { "Worker Library" })
            val folderItem = DriveItem(
                id = "worker_${activeAcc.id}_$folderId",
                name = folderName,
                mimeType = "application/vnd.google-apps.folder",
                size = 0L,
                modifiedTime = null,
                createdTime = null,
                parentId = "root",
                canAddChildren = false,
                canCopy = false,
                canDelete = false,
                canRename = false,
                canMove = false,
                canShare = false,
                workerId = activeAcc.id,
                workerBaseUrl = activeAcc.workerBaseUrl,
                workerPath = folderId
            )
            _uiState.value = _uiState.value.copy(
                selectedTab = DriveTab.MY_DRIVE,
                breadcrumbs = listOf(rootBreadcrumb, Breadcrumb(folderId, folderName, folderItem)),
                rawItems = emptyList(),
                items = emptyList(),
                inFolderSearchQuery = "",
                isSearchingInFolder = false,
                isLoading = true,
                isWorkerUnlockRequired = false,
                workerUnlockMessage = null,
                selectedItemIds = emptySet(),
                workerLoadedTotalBytes = 0L,
                lastOpenedItemId = resolveLastOpenedId(tab = DriveTab.MY_DRIVE, folderId = folderId)
            )
            loadCurrentFolder(useCache = true)
            return
        }

        val isSharedDrive = (folderId.startsWith("0A") && folderId.length >= 18)
        val targetTab = if (isSharedDrive) DriveTab.SHARED_DRIVES else DriveTab.MY_DRIVE
        val rootBreadcrumb = when (targetTab) {
            DriveTab.MY_DRIVE -> Breadcrumb("root", "My Drive")
            DriveTab.SHARED_DRIVES -> Breadcrumb("root", "Shared Drives")
            DriveTab.SHARED_WITH_ME -> Breadcrumb("root", "Shared with me")
        }

        val folderItem = DriveItem(
            id = folderId,
            name = folderName,
            mimeType = "application/vnd.google-apps.folder",
            size = 0L,
            modifiedTime = null,
            createdTime = null,
            parentId = "root",
            isSharedDriveRoot = isSharedDrive,
            isSharedDriveItem = isSharedDrive,
            isSharedWithMeItem = targetTab == DriveTab.SHARED_WITH_ME,
            isOwnedByMe = targetTab == DriveTab.MY_DRIVE
        )

        _uiState.value = _uiState.value.copy(
            selectedTab = targetTab,
            breadcrumbs = listOf(rootBreadcrumb, Breadcrumb(folderId, folderName, folderItem)),
            rawItems = emptyList(),
            items = emptyList(),
            inFolderSearchQuery = "",
            isSearchingInFolder = false,
            isLoading = true,
            selectedItemIds = emptySet(),
            workerLoadedTotalBytes = 0L,
            lastOpenedItemId = resolveLastOpenedId(tab = targetTab, folderId = folderId)
        )
        loadCurrentFolder(useCache = true)
    }

    fun openFileEntry(fileId: String, fileName: String, mimeType: String) {
        val existing = _uiState.value.items.find { it.id == fileId }
        if (existing != null) {
            openFileViewer(existing)
            return
        }
        val tempItem = DriveItem(
            id = fileId,
            name = fileName,
            mimeType = mimeType.ifBlank { "application/octet-stream" },
            size = 0L,
            modifiedTime = null,
            createdTime = null
        )
        openFileViewer(tempItem)
        viewModelScope.launch {
            val detailed = driveRepository.getItemInfo(fileId).getOrNull()
            if (detailed != null && _uiState.value.itemToView?.id == fileId) {
                _uiState.value = _uiState.value.copy(itemToView = detailed)
            }
        }
    }

    fun uploadFile(uri: Uri) {
        if (rejectWorkerMutationIfReadOnly()) return
        val targetFolder = currentFolderId
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            val result = driveRepository.uploadFile(uri, targetFolder)
            if (result.isSuccess) {
                val uploaded = result.getOrNull()
                val fileName = uploaded?.name ?: "File"
                _uiState.value = _uiState.value.copy(
                    successMessage = "Uploaded '$fileName' successfully!"
                )
                invalidateFolderCache(clearAll = true)
                loadCurrentFolder(useCache = false)
            } else {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = result.exceptionOrNull()?.message ?: "Upload failed"
                )
            }
        }
    }

    fun navigateBack(): Boolean {
        if (_uiState.value.isSelectionMode) {
            clearSelection()
            return true
        }
        if (_uiState.value.breadcrumbs.size > 1) {
            cancelInFolderSearchState()
            val newBreadcrumbs = _uiState.value.breadcrumbs.dropLast(1)
            val targetFolderId = newBreadcrumbs.lastOrNull()?.id ?: "root"
            val cached = folderCache[cacheKeyFor(folderId = targetFolderId)]
            if (cached != null) {
                val sorted = filterAndSortItems(cached, _uiState.value.activeFilter, _uiState.value.sortOption)
                _uiState.value = _uiState.value.copy(
                    breadcrumbs = newBreadcrumbs,
                    rawItems = cached,
                    items = sorted,
                    inFolderSearchQuery = "",
                    isSearchingInFolder = false,
                    isLoading = false,
                    isRefreshing = false,
                    errorMessage = null,
                    selectedItemIds = emptySet(),
                    workerLoadedTotalBytes = calculateWorkerFolderLoadedBytes(cached),
                    lastOpenedItemId = resolveLastOpenedId(folderId = targetFolderId)
                )
                return true
            }
            _uiState.value = _uiState.value.copy(
                breadcrumbs = newBreadcrumbs,
                rawItems = emptyList(),
                items = emptyList(),
                inFolderSearchQuery = "",
                isSearchingInFolder = false,
                isLoading = true,
                selectedItemIds = emptySet(),
                workerLoadedTotalBytes = 0L,
                lastOpenedItemId = resolveLastOpenedId(folderId = targetFolderId)
            )
            loadCurrentFolder(useCache = false)
            return true
        }
        return false
    }

    private val _recentSearches = MutableStateFlow<List<String>>(listOf("AnimeToki", "Haikyuu", "Fate", "Folder"))
    val recentSearches: StateFlow<List<String>> = _recentSearches.asStateFlow()

    fun addRecentSearch(query: String) {
        val trimmed = query.trim()
        if (trimmed.isBlank()) return
        val current = _recentSearches.value.toMutableList()
        current.remove(trimmed)
        current.add(0, trimmed)
        if (current.size > 10) current.removeAt(current.lastIndex)
        _recentSearches.value = current
    }

    fun onSearchQueryChange(query: String) {
        _uiState.value = _uiState.value.copy(searchQuery = query)
        triggerSearch()
    }

    fun clearSearchAndRestoreHome() {
        searchJob?.cancel()
        searchToken++
        _uiState.value = _uiState.value.copy(
            searchQuery = "",
            searchTypeFilters = emptySet(),
            searchPeopleFilters = emptySet(),
            searchModifiedFilter = null,
            searchResults = emptyList(),
            isSearching = false
        )
        if (_uiState.value.items.isEmpty() && !_uiState.value.isLoading) {
            loadCurrentFolder()
        }
    }

    fun toggleSearchTypeFilter(type: String) {
        val current = _uiState.value.searchTypeFilters.toMutableSet()
        if (current.contains(type)) current.remove(type) else current.add(type)
        _uiState.value = _uiState.value.copy(searchTypeFilters = current)
        triggerSearch()
    }

    fun toggleSearchPeopleFilter(email: String) {
        val current = _uiState.value.searchPeopleFilters.toMutableSet()
        if (current.contains(email)) current.remove(email) else current.add(email)
        _uiState.value = _uiState.value.copy(searchPeopleFilters = current)
        triggerSearch()
    }

    fun setSearchModifiedFilter(filter: String?) {
        _uiState.value = _uiState.value.copy(searchModifiedFilter = if (_uiState.value.searchModifiedFilter == filter) null else filter)
        triggerSearch()
    }

    private fun triggerSearch() {
        searchJob?.cancel()
        val token = ++searchToken
        val query = _uiState.value.searchQuery.trim()
        val hasFilters = _uiState.value.searchTypeFilters.isNotEmpty() ||
            _uiState.value.searchPeopleFilters.isNotEmpty() ||
            _uiState.value.searchModifiedFilter != null

        if (query.isBlank() && !hasFilters) {
            _uiState.value = _uiState.value.copy(
                searchResults = emptyList(),
                isSearching = false
            )
            return
        }

        searchJob = viewModelScope.launch {
            delay(350)
            if (token != searchToken) return@launch
            _uiState.value = _uiState.value.copy(isSearching = true, errorMessage = null)

            try {
                val result = driveRepository.globalSearch(
                    searchQuery = query,
                    typeFilters = _uiState.value.searchTypeFilters,
                    peopleFilters = _uiState.value.searchPeopleFilters,
                    modifiedFilter = _uiState.value.searchModifiedFilter,
                    accountId = activeAccount.value?.id
                )
                if (token != searchToken) return@launch

                if (result.isSuccess) {
                    val raw = result.getOrDefault(emptyList())
                    val sorted = sortItems(raw, _uiState.value.sortOption)
                    _uiState.value = _uiState.value.copy(
                        searchResults = sorted,
                        isSearching = false
                    )
                    if (query.isNotBlank()) {
                        addRecentSearch(query)
                    }
                } else {
                    _uiState.value = _uiState.value.copy(
                        isSearching = false,
                        errorMessage = result.exceptionOrNull()?.message ?: "Failed to search files"
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (token == searchToken) {
                    _uiState.value = _uiState.value.copy(
                        isSearching = false,
                        errorMessage = e.message ?: "Failed to search files"
                    )
                }
            }
        }
    }

    fun onInFolderSearchQueryChange(query: String) {
        inFolderSearchJob?.cancel()
        val token = ++inFolderSearchToken
        val trimmed = query.trim()

        if (trimmed.isBlank()) {
            inFolderSearchMatches = emptyList()
            val restored = filterAndSortItems(_uiState.value.rawItems, _uiState.value.activeFilter, _uiState.value.sortOption)
            _uiState.value = _uiState.value.copy(
                inFolderSearchQuery = "",
                isSearchingInFolder = false,
                items = restored
            )
            return
        }

        val targetFolderId = currentFolderId
        val targetTab = _uiState.value.selectedTab
        val localMatches = _uiState.value.rawItems.filter { it.name.contains(trimmed, ignoreCase = true) }
        inFolderSearchMatches = localMatches
        val sortedLocal = filterAndSortItems(localMatches, _uiState.value.activeFilter, _uiState.value.sortOption)
        _uiState.value = _uiState.value.copy(
            inFolderSearchQuery = query,
            items = sortedLocal,
            isSearchingInFolder = true
        )

        val repoTab = when (targetTab) {
            DriveTab.MY_DRIVE -> DriveFolderTab.MY_DRIVE
            DriveTab.SHARED_DRIVES -> DriveFolderTab.SHARED_DRIVES
            DriveTab.SHARED_WITH_ME -> DriveFolderTab.SHARED_WITH_ME
        }

        inFolderSearchJob = viewModelScope.launch {
            delay(220)
            if (token != inFolderSearchToken || currentFolderId != targetFolderId || _uiState.value.selectedTab != targetTab) {
                return@launch
            }
            try {
                val effectiveAccountId = _uiState.value.breadcrumbs.lastOrNull()?.item?.workerId ?: activeAccount.value?.id
                val result = driveRepository.searchInsideFolderRecursively(
                    rootFolderId = targetFolderId,
                    searchQuery = trimmed,
                    accountId = effectiveAccountId,
                    tab = repoTab,
                    onProgress = { discovered ->
                        if (token == inFolderSearchToken && currentFolderId == targetFolderId && _uiState.value.selectedTab == targetTab) {
                            val merged = (localMatches + discovered).distinctBy { "${it.workerId.orEmpty()}_${it.id}_${it.workerNodeIndex ?: -1}" }
                            inFolderSearchMatches = merged
                            val sorted = filterAndSortItems(merged, _uiState.value.activeFilter, _uiState.value.sortOption)
                            _uiState.value = _uiState.value.copy(items = sorted)
                        }
                    }
                )
                if (token != inFolderSearchToken || currentFolderId != targetFolderId || _uiState.value.selectedTab != targetTab) {
                    return@launch
                }
                if (result.isSuccess) {
                    val merged = (localMatches + result.getOrDefault(emptyList())).distinctBy { "${it.workerId.orEmpty()}_${it.id}_${it.workerNodeIndex ?: -1}" }
                    inFolderSearchMatches = merged
                    val sorted = filterAndSortItems(merged, _uiState.value.activeFilter, _uiState.value.sortOption)
                    _uiState.value = _uiState.value.copy(
                        items = sorted,
                        isSearchingInFolder = false
                    )
                } else {
                    _uiState.value = _uiState.value.copy(
                        isSearchingInFolder = false
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (token == inFolderSearchToken) {
                    _uiState.value = _uiState.value.copy(isSearchingInFolder = false)
                }
            }
        }
    }

    fun clearInFolderSearch() {
        onInFolderSearchQueryChange("")
    }

    fun toggleViewMode() {
        _uiState.value = _uiState.value.copy(isGridView = !_uiState.value.isGridView)
    }

    fun toggleShowFullNames() {
        val next = !_uiState.value.showFullNames
        _uiState.value = _uiState.value.copy(showFullNames = next)
        uiPrefs?.edit()?.putBoolean(KEY_SHOW_FULL_NAMES, next)?.apply()
    }

    fun createFolder(name: String) {
        if (name.isBlank()) return
        if (rejectWorkerMutationIfReadOnly()) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            val isSharedDrivesRoot = _uiState.value.selectedTab == DriveTab.SHARED_DRIVES && currentFolderId == "root"
            val result = if (isSharedDrivesRoot) {
                driveRepository.createSharedDrive(name)
            } else {
                driveRepository.createFolder(name = name, parentFolderId = currentFolderId)
            }
            if (result.isSuccess) {
                val successText = if (isSharedDrivesRoot) "Shared Drive '$name' created" else "Folder '$name' created"
                _uiState.value = _uiState.value.copy(
                    successMessage = successText
                )
                _mainFeedbackMessage.value = successText
                invalidateFolderCache(clearAll = true)
                loadCurrentFolder(useCache = false)
            } else {
                val errText = result.exceptionOrNull()?.message ?: "Failed to create folder"
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = errText
                )
                _mainFeedbackMessage.value = errText
            }
        }
    }

    fun renameItem(item: DriveItem, newName: String) {
        if (newName.isBlank() || newName == item.name) return
        if (rejectWorkerMutationIfReadOnly(item)) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            val result = driveRepository.renameFile(item.id, newName)
            if (result.isSuccess) {
                val msg = "Renamed to '$newName'"
                _uiState.value = _uiState.value.copy(
                    successMessage = msg
                )
                _mainFeedbackMessage.value = msg
                invalidateFolderCache(clearAll = true)
                loadCurrentFolder(useCache = false)
            } else {
                val err = result.exceptionOrNull()?.message ?: "Failed to rename"
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = err
                )
                _mainFeedbackMessage.value = err
            }
        }
    }

    fun trashItem(item: DriveItem) {
        if (rejectWorkerMutationIfReadOnly(item)) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            val result = driveRepository.moveToTrash(item.id)
            if (result.isSuccess) {
                val msg = "Moved '${item.name}' to trash"
                _uiState.value = _uiState.value.copy(
                    successMessage = msg
                )
                _mainFeedbackMessage.value = msg
                invalidateFolderCache(clearAll = true)
                loadCurrentFolder(useCache = false)
            } else {
                val err = result.exceptionOrNull()?.message ?: "Failed to delete"
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = err
                )
                _mainFeedbackMessage.value = err
            }
        }
    }

    private val _mainFeedbackMessage = MutableStateFlow<String?>(null)
    val mainFeedbackMessage: StateFlow<String?> = _mainFeedbackMessage.asStateFlow()

    fun clearMainFeedback() {
        _mainFeedbackMessage.value = null
    }

    fun showMainFeedback(message: String) {
        _mainFeedbackMessage.value = message
    }

    private val _trashedItems = MutableStateFlow<List<DriveItem>>(emptyList())
    val trashedItems: StateFlow<List<DriveItem>> = _trashedItems.asStateFlow()

    private val _trashDrives = MutableStateFlow<List<DriveItem>>(emptyList())
    val trashDrives: StateFlow<List<DriveItem>> = _trashDrives.asStateFlow()

    private val _selectedTrashDriveId = MutableStateFlow<String?>(null)
    val selectedTrashDriveId: StateFlow<String?> = _selectedTrashDriveId.asStateFlow()

    private val _isLoadingTrash = MutableStateFlow(false)
    val isLoadingTrash: StateFlow<Boolean> = _isLoadingTrash.asStateFlow()

    private val _selectedTrashItemIds = MutableStateFlow<Set<String>>(emptySet())
    val selectedTrashItemIds: StateFlow<Set<String>> = _selectedTrashItemIds.asStateFlow()

    private val _trashFeedbackMessage = MutableStateFlow<String?>(null)
    val trashFeedbackMessage: StateFlow<String?> = _trashFeedbackMessage.asStateFlow()

    fun clearTrashFeedback() {
        _trashFeedbackMessage.value = null
    }

    fun startTrashSelection(itemId: String) {
        _selectedTrashItemIds.value = setOf(itemId)
    }

    fun toggleTrashItemSelection(itemId: String) {
        val current = _selectedTrashItemIds.value.toMutableSet()
        if (current.contains(itemId)) {
            current.remove(itemId)
        } else {
            current.add(itemId)
        }
        _selectedTrashItemIds.value = current
    }

    fun selectAllTrash() {
        val visibleTrash = _trashedItems.value.filter { it.explicitlyTrashed }
        val trashIds = if (visibleTrash.isNotEmpty()) {
            visibleTrash.map { it.id }.toSet()
        } else {
            _trashedItems.value.map { it.id }.toSet()
        }
        if (_selectedTrashItemIds.value.size >= trashIds.size && trashIds.isNotEmpty()) {
            _selectedTrashItemIds.value = emptySet()
        } else {
            _selectedTrashItemIds.value = trashIds
        }
    }

    fun clearTrashSelection() {
        _selectedTrashItemIds.value = emptySet()
    }

    private val _recentItems = MutableStateFlow<List<DriveItem>>(emptyList())
    val recentItems: StateFlow<List<DriveItem>> = _recentItems.asStateFlow()

    private val _isLoadingRecent = MutableStateFlow(false)
    val isLoadingRecent: StateFlow<Boolean> = _isLoadingRecent.asStateFlow()

    fun loadRecentItems() {
        viewModelScope.launch {
            _isLoadingRecent.value = true
            val result = driveRepository.getRecentItems()
            if (result.isSuccess) {
                _recentItems.value = result.getOrDefault(emptyList())
            } else {
                _mainFeedbackMessage.value = result.exceptionOrNull()?.message ?: "Failed to load Drive recent files"
            }
            _isLoadingRecent.value = false
        }
    }

    fun removeRecentEntry(entryKey: String) {
        viewModelScope.launch(Dispatchers.IO) {
            recentHistoryRepository?.removeEntry(entryKey)
        }
    }

    fun removeRecentEntries(entryKeys: Collection<String>) {
        if (entryKeys.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            entryKeys.forEach { key ->
                recentHistoryRepository?.removeEntry(key)
            }
        }
    }

    fun clearRecentHistory() {
        viewModelScope.launch(Dispatchers.IO) {
            recentHistoryRepository?.clearAll()
        }
    }

    fun touchHistoryEntry(entryKey: String) {
        viewModelScope.launch(Dispatchers.IO) {
            recentHistoryRepository?.touchEntryViewed(entryKey)
        }
    }

    fun openRecentEntry(entry: RecentViewEntity) {
        viewModelScope.launch {
            if (entry.parsedSourceKind == RecentSourceKind.GOOGLE_DRIVE &&
                !entry.driveAccountId.isNullOrBlank() &&
                activeAccount.value?.id != entry.driveAccountId
            ) {
                runCatching {
                    authRepository.switchActiveAccount(entry.driveAccountId)
                }
            }
            openFileViewer(entry.toDriveItem())
        }
    }

    fun loadTrashedItems() {
        viewModelScope.launch {
            _isLoadingTrash.value = true
            _selectedTrashItemIds.value = emptySet()
            
            // Also load shared drives for the drop-down if not loaded yet
            if (_trashDrives.value.isEmpty()) {
                val drivesRes = driveRepository.getSharedDrivesList()
                if (drivesRes.isSuccess) {
                    _trashDrives.value = drivesRes.getOrDefault(emptyList())
                }
            }

            val result = driveRepository.getTrashedItems(_selectedTrashDriveId.value)
            if (result.isSuccess) {
                _trashedItems.value = result.getOrDefault(emptyList())
            } else {
                _trashFeedbackMessage.value = result.exceptionOrNull()?.message ?: "Failed to load trash"
            }
            _isLoadingTrash.value = false
        }
    }

    fun switchTrashDrive(driveId: String?) {
        _selectedTrashDriveId.value = driveId
        _selectedTrashItemIds.value = emptySet()
        loadTrashedItems()
    }

    fun restoreItem(item: DriveItem) {
        viewModelScope.launch {
            val result = driveRepository.restoreFromTrash(item.id)
            if (result.isSuccess) {
                _trashedItems.value = _trashedItems.value.filter { it.id != item.id }
                _trashFeedbackMessage.value = "Restored '${item.name}'"
                invalidateFolderCache(clearAll = true)
                loadCurrentFolder(useCache = false)
            } else {
                _trashFeedbackMessage.value = result.exceptionOrNull()?.message ?: "Failed to restore item"
            }
        }
    }

    fun restoreSelectedFromTrash() {
        val selectedIds = _selectedTrashItemIds.value
        if (selectedIds.isEmpty()) return
        viewModelScope.launch {
            _isLoadingTrash.value = true
            var hasError = false
            for (id in selectedIds) {
                val res = driveRepository.restoreFromTrash(id)
                if (res.isFailure) hasError = true
            }
            if (hasError) {
                _trashFeedbackMessage.value = "Failed to restore some items"
            } else {
                _trashFeedbackMessage.value = "Restored ${selectedIds.size} item(s)"
            }
            clearTrashSelection()
            loadTrashedItems()
            invalidateFolderCache(clearAll = true)
            loadCurrentFolder(useCache = false)
        }
    }

    fun deleteSelectedFromTrash() {
        val selectedIds = _selectedTrashItemIds.value
        if (selectedIds.isEmpty()) return
        viewModelScope.launch {
            _isLoadingTrash.value = true
            var hasError = false
            for (id in selectedIds) {
                val res = driveRepository.deletePermanently(id)
                if (res.isFailure) hasError = true
            }
            if (hasError) {
                _trashFeedbackMessage.value = "Failed to permanently delete some items"
            } else {
                _trashFeedbackMessage.value = "Permanently deleted ${selectedIds.size} item(s)"
            }
            clearTrashSelection()
            loadTrashedItems()
        }
    }

    fun permanentlyDeleteItem(item: DriveItem) {
        viewModelScope.launch {
            val result = driveRepository.deletePermanently(item.id)
            if (result.isSuccess) {
                _trashedItems.value = _trashedItems.value.filter { it.id != item.id }
                _trashFeedbackMessage.value = "Permanently deleted '${item.name}'"
            } else {
                _trashFeedbackMessage.value = result.exceptionOrNull()?.message ?: "Failed to delete permanently"
            }
        }
    }

    fun emptyTrash() {
        viewModelScope.launch {
            val result = driveRepository.emptyTrash(_selectedTrashDriveId.value)
            if (result.isSuccess) {
                _trashedItems.value = emptyList()
                _trashFeedbackMessage.value = "Recycle bin emptied"
            } else {
                _trashFeedbackMessage.value = result.exceptionOrNull()?.message ?: "Failed to empty recycle bin"
            }
        }
    }

    fun selectItemForClone(item: DriveItem?) {
        _uiState.value = _uiState.value.copy(
            selectedItemForClone = item,
            selectedCloneSourceAccount = if (item == null) null else _uiState.value.selectedCloneSourceAccount
        )
    }

    // --- File Management Actions ---

    fun showItemInfo(item: DriveItem?) {
        if (item == null) {
            _uiState.value = _uiState.value.copy(
                itemForInfo = null,
                itemInfoPermissions = emptyList(),
                itemInfoActivities = emptyList(),
                isLoadingActivities = false
            )
            return
        }

        val currentBreadcrumbName = _uiState.value.breadcrumbs.lastOrNull()?.name
        val resolvedParentFromBreadcrumbs = when {
            item.parentId == currentFolderId -> currentBreadcrumbName
            item.parentId != null -> _uiState.value.breadcrumbs.find { it.id == item.parentId }?.name
            else -> null
        }
        val initialItem = if (!resolvedParentFromBreadcrumbs.isNullOrBlank() && item.parentName.isNullOrBlank()) {
            item.copy(parentName = resolvedParentFromBreadcrumbs)
        } else item

        _uiState.value = _uiState.value.copy(
            itemForInfo = initialItem,
            itemInfoPermissions = emptyList(),
            itemInfoActivities = emptyList(),
            isLoadingActivities = !item.isWorkerItem
        )
        if (item.isWorkerItem) {
            return
        }
        viewModelScope.launch {
            val detailedItem = driveRepository.getItemInfo(item.id, knownIsSharedDriveRoot = item.isSharedDriveRoot).getOrNull()
            val mergedItem = if (detailedItem != null) {
                val base = if (item.isSharedDriveRoot || item.id.startsWith("0A")) {
                    detailedItem.copy(
                        isSharedDriveRoot = true,
                        name = if (detailedItem.name == "Drive" || detailedItem.name.isBlank()) item.name else detailedItem.name,
                        sharedDriveOrgName = item.sharedDriveOrgName ?: detailedItem.sharedDriveOrgName,
                        sharedDriveStorageText = item.sharedDriveStorageText ?: detailedItem.sharedDriveStorageText,
                        sharedDriveGroupsCount = if (item.sharedDriveGroupsCount > 0) item.sharedDriveGroupsCount else detailedItem.sharedDriveGroupsCount,
                        sharedDrivePeopleCount = if (item.sharedDrivePeopleCount > 0) item.sharedDrivePeopleCount else detailedItem.sharedDrivePeopleCount,
                        sharedDriveTotalSizeBytes = if (item.sharedDriveTotalSizeBytes > 0) item.sharedDriveTotalSizeBytes else detailedItem.sharedDriveTotalSizeBytes,
                        sharedDriveQuotaBytes = if (item.sharedDriveQuotaBytes > 0) item.sharedDriveQuotaBytes else detailedItem.sharedDriveQuotaBytes
                    )
                } else {
                    detailedItem
                }
                if (base.parentName.isNullOrBlank() && !resolvedParentFromBreadcrumbs.isNullOrBlank()) {
                    base.copy(parentName = resolvedParentFromBreadcrumbs)
                } else base
            } else {
                initialItem
            }

            val perms = driveRepository.listFilePermissions(item.id).getOrDefault(emptyList())

            val activities = driveRepository.getItemActivity(mergedItem).getOrDefault(emptyList())

            val currentItem = _uiState.value.itemForInfo ?: mergedItem
            val currentAccount = activeAccount.value
            val ownerPerm = perms.firstOrNull { it.role == "owner" || it.role == "organizer" }
            val isAnyone = perms.any { it.type == "anyone" }
            val hasPeople = perms.any { (it.type == "user" || it.type == "group") && it.role != "owner" }

            val resolvedOrgName = currentItem.sharedDriveOrgName?.takeIf { it.isNotBlank() }
                ?: if (currentItem.isSharedDriveRoot || currentItem.isSharedDriveItem || !currentItem.driveId.isNullOrBlank()) {
                    DriveRepository.resolveSharedDriveOrgName(currentAccount?.email, perms)
                        ?: driveRepository.resolveSharedDriveOrgNameByDriveId(currentItem.driveId ?: currentItem.id)
                } else null

            val resolvedOwnerName = currentItem.ownerDisplayName
                ?: ownerPerm?.displayName
                ?: resolvedOrgName
                ?: if (currentItem.isOwnedByMe) currentAccount?.displayName else null

            val resolvedOwnerEmail = currentItem.ownerEmail
                ?: ownerPerm?.emailAddress
                ?: resolvedOrgName?.let { "$it Administrator" }
                ?: if (currentItem.isOwnedByMe) currentAccount?.email else null

            val resolvedOwnerPhoto = currentItem.ownerPhotoUrl
                ?: ownerPerm?.photoLink
                ?: if (currentItem.isOwnedByMe) currentAccount?.photoUrl else null

            val updatedItem = currentItem.copy(
                sharedDriveOrgName = resolvedOrgName ?: currentItem.sharedDriveOrgName,
                ownerDisplayName = resolvedOwnerName,
                ownerEmail = resolvedOwnerEmail,
                ownerPhotoUrl = resolvedOwnerPhoto,
                isPublic = isAnyone || currentItem.isPublic,
                isSharedWithPeople = hasPeople || currentItem.isSharedWithPeople
            )

            _uiState.value = _uiState.value.copy(
                itemForInfo = updatedItem,
                itemInfoPermissions = perms,
                itemInfoActivities = activities,
                isLoadingActivities = false
            )
        }
    }

    fun openFileViewer(item: DriveItem, siblingPool: List<DriveItem>? = null, forceViewer: Boolean = false) {
        val currentState = _uiState.value
        val activeFolderId = currentFolderId
        val activeTab = currentState.selectedTab
        val inCurrentFolder = currentState.items.any { it.id == item.id } ||
            item.parentId == activeFolderId
        if (inCurrentFolder) {
            persistLastOpenedAsync(
                accountId = activeAccount.value?.id,
                tab = activeTab,
                folderId = activeFolderId,
                itemId = item.id
            )
        }
        item.parentId?.takeIf { it.isNotBlank() && it != activeFolderId }?.let { parentId ->
            persistLastOpenedAsync(
                accountId = activeAccount.value?.id,
                tab = activeTab,
                folderId = parentId,
                itemId = item.id
            )
        }

        val nextLastOpenedId = if (inCurrentFolder) item.id else currentState.lastOpenedItemId

        if (!item.isFolder && (!item.isApkFile() || forceViewer)) {
            val currentAcc = activeAccount.value
            viewModelScope.launch(Dispatchers.IO) {
                recentHistoryRepository?.recordDriveOrWorkerItem(item, currentAcc)
            }
        }

        if (!forceViewer && item.isApkFile()) {
            _uiState.value = currentState.copy(
                lastOpenedItemId = nextLastOpenedId,
                pendingApkInstallItem = item
            )
            return
        }
        if (item.fileType == DriveFileType.VIDEO) {
            val resolvedPool = siblingPool ?: when {
                currentState.breadcrumbs.size > 1 && currentState.items.any { it.id == item.id } -> currentState.items
                currentState.searchResults.any { it.id == item.id } -> currentState.searchResults
                currentState.items.any { it.id == item.id } -> currentState.items
                _recentItems.value.any { it.id == item.id } -> _recentItems.value
                _starredItems.value.any { it.id == item.id } -> _starredItems.value
                else -> emptyList()
            }
            val playlist = VideoPlaylistBuilder.fromDriveSelection(item, resolvedPool)
            _uiState.value = currentState.copy(
                lastOpenedItemId = nextLastOpenedId,
                videoPlaylistToPlay = playlist
            )
        } else {
            _uiState.value = currentState.copy(
                lastOpenedItemId = nextLastOpenedId,
                itemToView = item
            )
        }
    }

    fun requestApkInstall(item: DriveItem) {
        _uiState.value = _uiState.value.copy(pendingApkInstallItem = item)
    }

    fun dismissApkInstallPrompt() {
        _uiState.value = _uiState.value.copy(pendingApkInstallItem = null)
    }

    fun consumeVideoPlaybackRequest() {
        if (_uiState.value.videoPlaylistToPlay != null) {
            _uiState.value = _uiState.value.copy(videoPlaylistToPlay = null)
        }
    }

    fun requestCloneById(fileId: String) {
        val localMatch = _uiState.value.items.find { it.id == fileId }
            ?: _recentItems.value.find { it.id == fileId }
            ?: _starredItems.value.find { it.id == fileId }
        if (localMatch != null) {
            selectItemForClone(localMatch)
            return
        }
        viewModelScope.launch {
            val remoteMatch = driveRepository.getItemInfo(fileId).getOrNull()
            if (remoteMatch != null) {
                selectItemForClone(remoteMatch)
            }
        }
    }

    fun closeFileViewer() {
        _uiState.value = _uiState.value.copy(itemToView = null)
    }

    fun startMove(item: DriveItem) {
        if (rejectWorkerMutationIfReadOnly(item)) return
        if (item.isSharedDriveRoot) {
            _uiState.value = _uiState.value.copy(
                errorMessage = "Google Drive Policy: Shared Drive roots cannot be moved."
            )
            return
        }
        _uiState.value = _uiState.value.copy(
            isMoveMode = true,
            isCopyMode = false,
            itemToMoveOrCopy = item,
            successMessage = "Navigate to destination folder and tap 'Move Here'"
        )
    }

    fun startCopy(item: DriveItem) {
        if (rejectWorkerMutationIfReadOnly(item)) return
        if (item.isSharedDriveRoot) {
            _uiState.value = _uiState.value.copy(
                errorMessage = "Shared Drives cannot be copied directly. Use 'Clone to Another Drive' instead."
            )
            return
        }
        if (item.isFolder) {
            _uiState.value = _uiState.value.copy(
                errorMessage = "Drive API copies individual files only. Use 'Clone Folder' to copy folder contents."
            )
            return
        }
        _uiState.value = _uiState.value.copy(
            isCopyMode = true,
            isMoveMode = false,
            itemToMoveOrCopy = item,
            successMessage = "Navigate to destination folder and tap 'Copy Here'"
        )
    }

    fun cancelMoveOrCopy() {
        _uiState.value = _uiState.value.copy(
            isMoveMode = false,
            isCopyMode = false,
            itemToMoveOrCopy = null,
            successMessage = null
        )
    }

    fun executeMoveHere() {
        val item = _uiState.value.itemToMoveOrCopy ?: return
        val currentFolderId = this.currentFolderId // The destination

        // Google Drive policy checks
        if (item.isSharedDriveRoot) {
            _uiState.value = _uiState.value.copy(
                isMoveMode = false,
                itemToMoveOrCopy = null,
                errorMessage = "Google Drive Policy: Shared Drive roots cannot be moved."
            )
            return
        }

        if (item.isFolder) {
            val sourceInSharedDrive = item.isSharedDriveItem || item.driveId != null
            val destInSharedDrive = _uiState.value.selectedTab == DriveTab.SHARED_DRIVES
            if (sourceInSharedDrive != destInSharedDrive) {
                _uiState.value = _uiState.value.copy(
                    isMoveMode = false,
                    itemToMoveOrCopy = null,
                    errorMessage = "Google Drive Policy: Folders cannot be moved across drives (My Drive ↔ Shared Drive). Please use 'Clone' instead."
                )
                return
            }
        }
        
        // Find current parent of the item from the item object (first parent)
        val originalParentId = item.parentId ?: "root"

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isActionInProgress = true)
            val result = driveRepository.moveItem(
                fileId = item.id,
                currentParentId = originalParentId,
                newParentId = currentFolderId
            )
            
            if (result.isSuccess) {
                _uiState.value = _uiState.value.copy(
                    isActionInProgress = false,
                    isMoveMode = false,
                    itemToMoveOrCopy = null,
                    successMessage = "Moved '${item.name}' successfully"
                )
                invalidateFolderCache(clearAll = true)
                loadCurrentFolder(useCache = false)
            } else {
                val errorRaw = result.exceptionOrNull()?.message.orEmpty()
                val friendlyMsg = when {
                    errorRaw.contains("cannotMoveFoldersBetweenDrives", ignoreCase = true) || errorRaw.contains("teamDrivesFolderMoveInNotSupported", ignoreCase = true) ->
                        "Google Drive Policy: Folders cannot be moved between My Drive and Shared Drives. Use 'Clone' instead."
                    errorRaw.contains("403") || errorRaw.contains("insufficientFilePermissions", ignoreCase = true) ->
                        "Permission denied: You do not have permission to move items to this folder."
                    else -> errorRaw.ifBlank { "Move failed" }
                }
                _uiState.value = _uiState.value.copy(
                    isActionInProgress = false,
                    errorMessage = friendlyMsg
                )
            }
        }
    }

    fun executeCopyHere() {
        val item = _uiState.value.itemToMoveOrCopy ?: return
        val currentFolderId = this.currentFolderId // The destination

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isActionInProgress = true)
            val result = driveRepository.copyItem(
                fileId = item.id,
                newParentId = currentFolderId
            )
            
            if (result.isSuccess) {
                _uiState.value = _uiState.value.copy(
                    isActionInProgress = false,
                    isCopyMode = false,
                    itemToMoveOrCopy = null,
                    successMessage = "Copied '${item.name}' successfully"
                )
                invalidateFolderCache(clearAll = true)
                loadCurrentFolder(useCache = false)
            } else {
                _uiState.value = _uiState.value.copy(
                    isActionInProgress = false,
                    errorMessage = result.exceptionOrNull()?.message ?: "Copy failed"
                )
            }
        }
    }

    // --- Starred Items ---
    private val _starredItems = MutableStateFlow<List<DriveItem>>(emptyList())
    val starredItems: StateFlow<List<DriveItem>> = _starredItems.asStateFlow()

    private val _isLoadingStarred = MutableStateFlow(false)
    val isLoadingStarred: StateFlow<Boolean> = _isLoadingStarred.asStateFlow()

    fun loadStarredItems() {
        viewModelScope.launch {
            _isLoadingStarred.value = true
            val result = driveRepository.listStarredFiles()
            if (result.isSuccess) {
                _starredItems.value = result.getOrDefault(emptyList())
            }
            _isLoadingStarred.value = false
        }
    }

    fun toggleStar(item: DriveItem) {
        if (rejectWorkerMutationIfReadOnly(item)) return
        viewModelScope.launch {
            val targetStarred = !item.starred
            val res = driveRepository.updateStarred(item.id, targetStarred)
            if (res.isSuccess) {
                // Keep cached folder entries in sync without discarding cache
                folderCache.entries.forEach { entry ->
                    if (entry.value.any { it.id == item.id }) {
                        entry.setValue(entry.value.map { if (it.id == item.id) it.copy(starred = targetStarred) else it })
                    }
                }
                val updatedRaw = _uiState.value.rawItems.map {
                    if (it.id == item.id) it.copy(starred = targetStarred) else it
                }
                val updatedItems = _uiState.value.items.map {
                    if (it.id == item.id) it.copy(starred = targetStarred) else it
                }
                val updatedSearch = _uiState.value.searchResults.map {
                    if (it.id == item.id) it.copy(starred = targetStarred) else it
                }
                _uiState.value = _uiState.value.copy(
                    rawItems = updatedRaw,
                    items = updatedItems,
                    searchResults = updatedSearch
                )

                // Update recent items list in memory immediately
                _recentItems.value = _recentItems.value.map {
                    if (it.id == item.id) it.copy(starred = targetStarred) else it
                }

                if (targetStarred) {
                    _starredItems.value = listOf(item.copy(starred = true)) + _starredItems.value.filter { it.id != item.id }
                    showMainFeedback("Added to Starred")
                } else {
                    _starredItems.value = _starredItems.value.filter { it.id != item.id }
                    showMainFeedback("Removed from Starred")
                }
            } else {
                showMainFeedback("Failed to update starred")
            }
        }
    }

    fun moveItemDirectly(item: DriveItem, targetFolderId: String, targetFolderName: String) {
        if (rejectWorkerMutationIfReadOnly(item)) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isActionInProgress = true)
            val currentParent = item.parentId ?: "root"
            val targetParent = if (targetFolderId == "root") "root" else targetFolderId
            val result = driveRepository.moveItem(
                fileId = item.id,
                currentParentId = currentParent,
                newParentId = targetParent,
                fileName = item.name
            )
            _uiState.value = _uiState.value.copy(isActionInProgress = false)
            if (result.isSuccess) {
                showMainFeedback("Moved '${item.name}' to $targetFolderName")
                invalidateFolderCache(clearAll = true)
                loadCurrentFolder(useCache = false)
            } else {
                showMainFeedback(result.exceptionOrNull()?.message ?: "Failed to move item")
            }
        }
    }

    fun moveMultipleItems(itemsToMove: List<DriveItem>, targetFolderId: String, targetFolderName: String) {
        if (itemsToMove.isEmpty()) return
        if (rejectWorkerMutationIfReadOnly(itemsToMove.firstOrNull())) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isActionInProgress = true)
            var successCount = 0
            var failCount = 0
            val targetParent = if (targetFolderId == "root") "root" else targetFolderId

            itemsToMove.forEach { item ->
                val currentParent = item.parentId ?: "root"
                val result = driveRepository.moveItem(
                    fileId = item.id,
                    currentParentId = currentParent,
                    newParentId = targetParent,
                    fileName = item.name
                )
                if (result.isSuccess) successCount++ else failCount++
            }

            _uiState.value = _uiState.value.copy(isActionInProgress = false)
            clearSelection()
            if (failCount == 0) {
                showMainFeedback("Moved $successCount items to $targetFolderName")
            } else {
                showMainFeedback("Moved $successCount items, $failCount failed")
            }
            invalidateFolderCache(clearAll = true)
            loadCurrentFolder(useCache = false)
            loadRecentItems()
            loadStarredItems()
        }
    }

    fun deleteMultipleItems(itemsToDelete: List<DriveItem>) {
        if (itemsToDelete.isEmpty()) return
        if (rejectWorkerMutationIfReadOnly(itemsToDelete.firstOrNull())) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            var successCount = 0
            var failCount = 0
            itemsToDelete.forEach { item ->
                val res = driveRepository.moveToTrash(item.id)
                if (res.isSuccess) successCount++ else failCount++
            }
            val msg = if (failCount == 0) {
                "Moved $successCount item(s) to trash"
            } else {
                "Moved $successCount item(s), $failCount failed"
            }
            _uiState.value = _uiState.value.copy(
                isLoading = false,
                successMessage = if (failCount == 0) msg else null,
                errorMessage = if (failCount > 0) msg else null
            )
            showMainFeedback(msg)
            clearSelection()
            invalidateFolderCache(clearAll = true)
            loadCurrentFolder(useCache = false)
            loadRecentItems()
            loadStarredItems()
        }
    }

    fun copyItemDirectly(item: DriveItem, targetFolderId: String, targetFolderName: String) {
        if (rejectWorkerMutationIfReadOnly(item)) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isActionInProgress = true)
            val targetParent = if (targetFolderId == "root") "root" else targetFolderId
            val isSameFolder = targetParent == item.parentId || (targetParent == "root" && item.parentId == null)
            val newName = if (isSameFolder) "Copy of ${item.name}" else item.name
            val result = driveRepository.copyItem(
                fileId = item.id,
                newParentId = targetParent,
                newName = newName
            )
            _uiState.value = _uiState.value.copy(isActionInProgress = false)
            if (result.isSuccess) {
                showMainFeedback("Copied '${item.name}' to $targetFolderName")
                invalidateFolderCache(clearAll = true)
                loadCurrentFolder(useCache = false)
            } else {
                showMainFeedback(result.exceptionOrNull()?.message ?: "Failed to copy item")
            }
        }
    }

    fun createShortcutDirectly(item: DriveItem, targetFolderId: String, targetFolderName: String) {
        if (rejectWorkerMutationIfReadOnly(item)) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isActionInProgress = true)
            val result = driveRepository.createShortcut(
                name = item.name,
                targetId = item.id,
                parentFolderId = if (targetFolderId == "root") null else targetFolderId
            )
            _uiState.value = _uiState.value.copy(isActionInProgress = false)
            if (result.isSuccess) {
                showMainFeedback("Shortcut created in $targetFolderName")
                invalidateFolderCache(clearAll = true)
                loadCurrentFolder(useCache = false)
            } else {
                showMainFeedback(result.exceptionOrNull()?.message ?: "Failed to create shortcut")
            }
        }
    }

    fun enqueueUploads(
        uris: List<Uri>,
        targetFolderId: String = currentFolderId,
        targetFolderName: String = _uiState.value.breadcrumbs.lastOrNull()?.name ?: "My Drive"
    ) {
        if (uris.isEmpty()) return
        if (rejectWorkerMutationIfReadOnly()) return
        uploadManager.enqueueUploads(uris, targetFolderId, targetFolderName)
        showMainFeedback("Added ${uris.size} file(s) to upload queue for '$targetFolderName'")
    }

    fun pauseUpload(taskId: String) = uploadManager.pauseUpload(taskId)
    fun resumeUpload(taskId: String) = uploadManager.resumeUpload(taskId)
    fun cancelUpload(taskId: String) = uploadManager.cancelUpload(taskId)
    fun retryUpload(taskId: String) = uploadManager.retryUpload(taskId)
    fun pauseAllUploads() = uploadManager.pauseAll()
    fun resumeAllUploads() = uploadManager.resumeAll()
    fun clearCompletedUploads() = uploadManager.clearCompleted()
    fun setMaxConcurrentUploads(count: Int) = uploadManager.setMaxConcurrent(count)

    fun clearMessages() {
        _uiState.value = _uiState.value.copy(errorMessage = null, successMessage = null)
    }

    companion object {
        const val PREFS_NAME = "explorer_ui_prefs"
        const val KEY_SHOW_FULL_NAMES = "show_full_names"
    }

    class Factory(
        private val driveRepository: DriveRepository,
        private val authRepository: AuthRepository,
        private val uploadManager: UploadManager,
        private val lastOpenedMarkerStore: LastOpenedMarkerStore? = null,
        private val uiPrefs: android.content.SharedPreferences? = null,
        private val recentHistoryRepository: RecentHistoryRepository? = null
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ExplorerViewModel(
                driveRepository,
                authRepository,
                uploadManager,
                lastOpenedMarkerStore,
                uiPrefs,
                recentHistoryRepository
            ) as T
        }
    }
}
