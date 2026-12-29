package com.animesh.anix.drive.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AllInclusive
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.animesh.anix.drive.data.util.DailyQuotaInfo
import com.animesh.anix.drive.data.util.DailyQuotaManager
import com.animesh.anix.drive.domain.model.DriveAccount
import com.animesh.anix.drive.domain.model.DriveItem
import com.animesh.anix.drive.ui.cloner.CloneDestinationTab
import kotlinx.coroutines.launch
import java.util.Locale

private data class ClonerBreadcrumb(
    val id: String,
    val name: String,
    val sharedDriveId: String? = null
)

@Composable
fun CloneDialog(
    sourceItem: DriveItem,
    sourceAccount: DriveAccount,
    allAccounts: List<DriveAccount>,
    availableFolders: List<DriveItem>,
    isLoadingFolders: Boolean,
    isCreatingFolder: Boolean = false,
    folderErrorMessage: String? = null,
    onLoadFolders: (
        targetAccountId: String,
        parentFolderId: String,
        tab: CloneDestinationTab,
        sharedDriveId: String?,
        accountEmail: String?
    ) -> Unit,
    onCreateFolder: (
        suspend (
            targetAccountId: String,
            name: String,
            parentFolderId: String,
            sharedDriveId: String?
        ) -> Result<DriveItem>
    )? = null,
    onCalculateSize: (suspend (List<DriveItem>) -> Long)? = null,
    getRemainingQuotaBytes: (accountId: String) -> Long = { DailyQuotaManager.DAILY_LIMIT_BYTES },
    getQuotaInfo: ((accountId: String) -> DailyQuotaInfo)? = null,
    onConfirmClone: (targetAccount: DriveAccount, folderId: String, folderName: String, totalBytes: Long?) -> Unit,
    onDismiss: () -> Unit,
    onNavigateToAccounts: () -> Unit
) {
    CloneBatchDialog(
        sourceItems = listOf(sourceItem),
        sourceAccount = sourceAccount,
        allAccounts = allAccounts,
        availableFolders = availableFolders,
        isLoadingFolders = isLoadingFolders,
        isCreatingFolder = isCreatingFolder,
        folderErrorMessage = folderErrorMessage,
        onLoadFolders = onLoadFolders,
        onCreateFolder = onCreateFolder,
        onCalculateSize = onCalculateSize,
        getRemainingQuotaBytes = getRemainingQuotaBytes,
        getQuotaInfo = getQuotaInfo,
        onConfirmClone = onConfirmClone,
        onDismiss = onDismiss,
        onNavigateToAccounts = onNavigateToAccounts
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CloneBatchDialog(
    sourceItems: List<DriveItem>,
    sourceAccount: DriveAccount,
    allAccounts: List<DriveAccount>,
    availableFolders: List<DriveItem>,
    isLoadingFolders: Boolean,
    isCreatingFolder: Boolean = false,
    folderErrorMessage: String? = null,
    onLoadFolders: (
        targetAccountId: String,
        parentFolderId: String,
        tab: CloneDestinationTab,
        sharedDriveId: String?,
        accountEmail: String?
    ) -> Unit,
    onCreateFolder: (
        suspend (
            targetAccountId: String,
            name: String,
            parentFolderId: String,
            sharedDriveId: String?
        ) -> Result<DriveItem>
    )? = null,
    onCalculateSize: (suspend (List<DriveItem>) -> Long)? = null,
    getRemainingQuotaBytes: (accountId: String) -> Long = { DailyQuotaManager.DAILY_LIMIT_BYTES },
    getQuotaInfo: ((accountId: String) -> DailyQuotaInfo)? = null,
    allowSameAccount: Boolean = false,
    skipDailyQuotaCheck: Boolean = false,
    activeAccountId: String? = null,
    titleOverride: String? = null,
    subtitleOverride: String? = null,
    confirmLabelOverride: String? = null,
    onConfirmClone: (targetAccount: DriveAccount, folderId: String, folderName: String, totalBytes: Long?) -> Unit,
    onDismiss: () -> Unit,
    onNavigateToAccounts: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    val destinationCandidates = remember(allAccounts, sourceAccount, sourceItems, allowSameAccount, activeAccountId) {
        allAccounts
            .filter {
                it.isGoogleAccount && (allowSameAccount || it.id != sourceAccount.id || sourceItems.any { item -> item.isFromLinkOrId })
            }
            .sortedWith(
                compareByDescending<DriveAccount> { activeAccountId != null && it.id == activeAccountId }
                    .thenByDescending { it.isActive }
            )
    }

    var selectedTargetAccount by remember(destinationCandidates) {
        mutableStateOf(destinationCandidates.firstOrNull())
    }

    var selectedTab by remember { mutableStateOf(CloneDestinationTab.MY_DRIVE) }
    val breadcrumbs = remember {
        mutableStateListOf(ClonerBreadcrumb(id = "root", name = "My Drive (Root)"))
    }

    var showCreateFolderDialog by remember { mutableStateOf(false) }
    var newFolderNameInput by remember { mutableStateOf("") }
    var createFolderInlineError by remember { mutableStateOf<String?>(null) }

    val currentCrumb = breadcrumbs.lastOrNull() ?: ClonerBreadcrumb("root", "My Drive (Root)")
    val isAtTabVirtualRoot = currentCrumb.id == "root" && selectedTab != CloneDestinationTab.MY_DRIVE
    val canCloneToCurrentLocation = !isAtTabVirtualRoot
    val canCreateFolderHere = onCreateFolder != null && !isAtTabVirtualRoot

    val targetQuotaInfo = selectedTargetAccount?.let { acc ->
        getQuotaInfo?.invoke(acc.id)
    }
    val remainingQuotaBytes = targetQuotaInfo?.remainingBytes
        ?: selectedTargetAccount?.let { getRemainingQuotaBytes(it.id) }
        ?: DailyQuotaManager.DAILY_LIMIT_BYTES
    val isTargetQuotaUnlimited = targetQuotaInfo?.isUnlimited == true || remainingQuotaBytes == Long.MAX_VALUE

    var calculatedSizeBytes by remember { mutableStateOf<Long?>(null) }
    var isCalculatingSize by remember { mutableStateOf(false) }

    val sizeToCompare = calculatedSizeBytes ?: sourceItems.mapNotNull { it.size }.sum()
    val isQuotaExceeded = !skipDailyQuotaCheck &&
        !isTargetQuotaUnlimited &&
        !isCalculatingSize &&
        sizeToCompare > 0L &&
        sizeToCompare > remainingQuotaBytes

    LaunchedEffect(sourceItems) {
        val hasFolder = sourceItems.any { it.isFolder }
        if (hasFolder && onCalculateSize != null) {
            isCalculatingSize = true
            try {
                calculatedSizeBytes = onCalculateSize(sourceItems)
            } catch (_: Exception) {
                calculatedSizeBytes = 0L
            } finally {
                isCalculatingSize = false
            }
        } else {
            calculatedSizeBytes = sourceItems.mapNotNull { it.size }.sum()
            isCalculatingSize = false
        }
    }

    fun resetBreadcrumbsForTab(tab: CloneDestinationTab) {
        breadcrumbs.clear()
        val rootTitle = when (tab) {
            CloneDestinationTab.MY_DRIVE -> "My Drive (Root)"
            CloneDestinationTab.SHARED_DRIVES -> "Shared drives"
            CloneDestinationTab.STARRED -> "Starred"
        }
        breadcrumbs.add(ClonerBreadcrumb(id = "root", name = rootTitle))
    }

    LaunchedEffect(selectedTargetAccount?.id, selectedTab, breadcrumbs.size, currentCrumb.id) {
        val acc = selectedTargetAccount ?: return@LaunchedEffect
        onLoadFolders(
            acc.id,
            currentCrumb.id,
            selectedTab,
            currentCrumb.sharedDriveId,
            acc.email
        )
    }

    if (showCreateFolderDialog && selectedTargetAccount != null) {
        val targetAcc = selectedTargetAccount!!
        AnimatedStudioDialog(
            onDismissRequest = {
                if (!isCreatingFolder) {
                    showCreateFolderDialog = false
                    createFolderInlineError = null
                }
            },
            dismissOnBackPress = !isCreatingFolder,
            dismissOnClickOutside = !isCreatingFolder,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.CreateNewFolder,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "New Destination Folder",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Inside: ${currentCrumb.name}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = newFolderNameInput,
                        onValueChange = {
                            newFolderNameInput = it
                            createFolderInlineError = null
                        },
                        label = { Text("Folder name") },
                        singleLine = true,
                        enabled = !isCreatingFolder,
                        isError = createFolderInlineError != null,
                        supportingText = createFolderInlineError?.let { msg -> { Text(msg) } },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_cloner_new_folder_name")
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = newFolderNameInput.isNotBlank() && !isCreatingFolder,
                    onClick = {
                        val trimmed = newFolderNameInput.trim()
                        if (trimmed.isEmpty()) return@Button
                        scope.launch {
                            val result = onCreateFolder?.invoke(
                                targetAcc.id,
                                trimmed,
                                currentCrumb.id,
                                currentCrumb.sharedDriveId
                            )
                            if (result != null && result.isSuccess) {
                                val created = result.getOrThrow()
                                breadcrumbs.add(
                                    ClonerBreadcrumb(
                                        id = created.id,
                                        name = created.name,
                                        sharedDriveId = currentCrumb.sharedDriveId ?: created.driveId
                                    )
                                )
                                newFolderNameInput = ""
                                createFolderInlineError = null
                                showCreateFolderDialog = false
                            } else {
                                createFolderInlineError = result?.exceptionOrNull()?.message
                                    ?: "Could not create folder"
                            }
                        }
                    },
                    modifier = Modifier.testTag("btn_confirm_cloner_new_folder")
                ) {
                    if (isCreatingFolder) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text("Create & Open")
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !isCreatingFolder,
                    onClick = {
                        showCreateFolderDialog = false
                        createFolderInlineError = null
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = null,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
        modifier = Modifier.testTag("cloner_modal_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.92f)
                .navigationBarsPadding()
        ) {
            // Drag Handle + Top Studio Header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp, bottom = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.outlineVariant,
                    shape = RoundedCornerShape(2.dp),
                    modifier = Modifier
                        .width(36.dp)
                        .height(4.dp)
                ) {}
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.CloudSync,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = titleOverride ?: if (sourceItems.size > 1) "Clone ${sourceItems.size} Items" else "Server-Side Cloner",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = subtitleOverride ?: "Zero device bandwidth • Drive-to-Drive",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("btn_close_cloner_sheet")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close Cloner"
                    )
                }
            }

            if (destinationCandidates.isEmpty()) {
                ClonerSourceSummaryCard(
                    sourceItems = sourceItems,
                    sourceAccount = sourceAccount,
                    calculatedSizeBytes = calculatedSizeBytes,
                    isCalculatingSize = isCalculatingSize
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(18.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val hasWorkerOnly = allAccounts.any { it.isCloudflareWorker }
                        Column(modifier = Modifier.padding(18.dp)) {
                            Text(
                                text = if (allowSameAccount) "Sign in to Google Drive" else "Add a Destination Drive Account",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = when {
                                    allowSameAccount && hasWorkerOnly ->
                                        "Cloudflare Worker drives are read-only sources. Sign in with a Google Drive account in Accounts to sync/upload History files."
                                    allowSameAccount ->
                                        "Connect a Google Drive account in the Accounts tab to sync files from History."
                                    else ->
                                        "Connect a second Google Drive account in the Accounts tab to clone files across accounts, or open shared links/IDs to copy directly."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedButton(onClick = onDismiss) {
                                    Text("Cancel")
                                }
                                Button(
                                    onClick = {
                                        onDismiss()
                                        onNavigateToAccounts()
                                    },
                                    modifier = Modifier.testTag("btn_add_second_account")
                                ) {
                                    Text(if (allowSameAccount) "Open Accounts" else "Add Account B")
                                }
                            }
                        }
                    }
                }
                return@ModalBottomSheet
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("cloner_content_list"),
                contentPadding = PaddingValues(bottom = 8.dp)
            ) {
                item(key = "source_summary") {
                    ClonerSourceSummaryCard(
                        sourceItems = sourceItems,
                        sourceAccount = sourceAccount,
                        calculatedSizeBytes = calculatedSizeBytes,
                        isCalculatingSize = isCalculatingSize
                    )
                }

                item(key = "destination_accounts") {
                    // Section 1: Destination Account Strip
                    Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 4.dp)) {
                        Text(
                            text = "1. Destination Account",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(destinationCandidates, key = { it.id }) { candidate ->
                                val isSelected = selectedTargetAccount?.id == candidate.id
                                val accQuota = getQuotaInfo?.invoke(candidate.id)
                                val accRemBytes = accQuota?.remainingBytes ?: getRemainingQuotaBytes(candidate.id)
                                val accUnlimited = accQuota?.isUnlimited == true || accRemBytes == Long.MAX_VALUE

                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                                    },
                                    border = BorderStroke(
                                        width = if (isSelected) 1.6.dp else 1.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            if (selectedTargetAccount?.id != candidate.id) {
                                                selectedTargetAccount = candidate
                                                selectedTab = CloneDestinationTab.MY_DRIVE
                                                resetBreadcrumbsForTab(CloneDestinationTab.MY_DRIVE)
                                            }
                                        }
                                        .testTag("cloner_account_${candidate.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = if (isSelected) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                            contentDescription = null,
                                            tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = candidate.displayName,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (candidate.id == activeAccountId || (activeAccountId == null && candidate.isActive)) {
                                                    Surface(
                                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                                        shape = RoundedCornerShape(6.dp)
                                                    ) {
                                                        Text(
                                                            text = "Current",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontSize = 10.sp,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = MaterialTheme.colorScheme.primary,
                                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                        )
                                                    }
                                                }
                                            }
                                            Text(
                                                text = candidate.email,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Surface(
                                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                if (accUnlimited) {
                                                    Icon(
                                                        imageVector = Icons.Default.AllInclusive,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(12.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(3.dp))
                                                    Text(
                                                        text = "Unlimited",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                } else {
                                                    Text(
                                                        text = "${formatBytes(accRemBytes)} left",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item(key = "destination_tabs_and_breadcrumbs") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "2. Destination Location",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        val tabs = CloneDestinationTab.entries
                        TabRow(
                            selectedTabIndex = tabs.indexOf(selectedTab).coerceAtLeast(0),
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            contentColor = MaterialTheme.colorScheme.primary,
                            indicator = { tabPositions ->
                                val idx = tabs.indexOf(selectedTab).coerceAtLeast(0)
                                TabRowDefaults.SecondaryIndicator(
                                    modifier = Modifier.tabIndicatorOffset(tabPositions[idx]),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                        ) {
                            tabs.forEach { tab ->
                                val isTabSelected = tab == selectedTab
                                Tab(
                                    selected = isTabSelected,
                                    onClick = {
                                        if (selectedTab != tab) {
                                            selectedTab = tab
                                            resetBreadcrumbsForTab(tab)
                                        }
                                    },
                                    text = {
                                        Text(
                                            text = tab.label,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (isTabSelected) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    modifier = Modifier.testTag("cloner_tab_${tab.name}")
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Breadcrumb trail + Up + New Folder button
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (breadcrumbs.size > 1) {
                                IconButton(
                                    onClick = {
                                        if (breadcrumbs.size > 1) {
                                            breadcrumbs.removeAt(breadcrumbs.lastIndex)
                                        }
                                    },
                                    modifier = Modifier.testTag("btn_cloner_breadcrumb_up")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Parent folder",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            val breadcrumbListState = rememberLazyListState()
                            LaunchedEffect(breadcrumbs.size) {
                                if (breadcrumbs.isNotEmpty()) {
                                    breadcrumbListState.animateScrollToItem(breadcrumbs.lastIndex)
                                }
                            }
                            LazyRow(
                                state = breadcrumbListState,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("cloner_breadcrumb_bar"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                itemsIndexed(breadcrumbs) { idx, crumb ->
                                    val isCurrent = idx == breadcrumbs.lastIndex
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Surface(
                                            color = if (isCurrent) {
                                                MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                            } else {
                                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                            },
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable(enabled = !isCurrent) {
                                                    while (breadcrumbs.size > idx + 1) {
                                                        breadcrumbs.removeAt(breadcrumbs.lastIndex)
                                                    }
                                                }
                                                .testTag("cloner_breadcrumb_$idx")
                                        ) {
                                            Text(
                                                text = crumb.name,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                            )
                                        }
                                        if (!isCurrent) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.width(6.dp))

                            FilledTonalButton(
                                enabled = canCreateFolderHere && !isLoadingFolders,
                                onClick = {
                                    newFolderNameInput = ""
                                    createFolderInlineError = null
                                    showCreateFolderDialog = true
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("btn_cloner_new_folder")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CreateNewFolder,
                                    contentDescription = "New Folder",
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "New Folder",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        // Current target banner
                        Surface(
                            color = if (canCloneToCurrentLocation) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                            },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = when {
                                        selectedTab == CloneDestinationTab.SHARED_DRIVES && currentCrumb.id == "root" -> Icons.Default.Dns
                                        selectedTab == CloneDestinationTab.STARRED && currentCrumb.id == "root" -> Icons.Default.Star
                                        else -> Icons.Default.Folder
                                    },
                                    contentDescription = null,
                                    tint = if (canCloneToCurrentLocation) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (canCloneToCurrentLocation) {
                                        "Cloning into: ${currentCrumb.name}"
                                    } else {
                                        "Select a ${if (selectedTab == CloneDestinationTab.SHARED_DRIVES) "Shared Drive" else "Starred folder"} below"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (canCloneToCurrentLocation) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                when {
                    isLoadingFolders -> {
                        item(key = "folders_loading") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 28.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(28.dp))
                            }
                        }
                    }
                    !folderErrorMessage.isNullOrBlank() -> {
                        item(key = "folders_error") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 20.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        imageVector = Icons.Default.Warning,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = folderErrorMessage,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    TextButton(
                                        onClick = {
                                            selectedTargetAccount?.let { acc ->
                                                onLoadFolders(
                                                    acc.id,
                                                    currentCrumb.id,
                                                    selectedTab,
                                                    currentCrumb.sharedDriveId,
                                                    acc.email
                                                )
                                            }
                                        }
                                    ) {
                                        Text("Retry")
                                    }
                                }
                            }
                        }
                    }
                    availableFolders.isEmpty() -> {
                        item(key = "folders_empty") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 22.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        imageVector = Icons.Default.Folder,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                                        modifier = Modifier.size(32.dp)
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = when {
                                            isAtTabVirtualRoot && selectedTab == CloneDestinationTab.SHARED_DRIVES -> "No Shared Drives found"
                                            isAtTabVirtualRoot && selectedTab == CloneDestinationTab.STARRED -> "No Starred folders found"
                                            else -> "No subfolders here"
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (canCreateFolderHere) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "Tap '+ New Folder' to create one or clone directly here",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                    else -> {
                        items(availableFolders, key = { it.id }) { folder ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 2.dp)
                            ) {
                                DestinationFolderDrillRow(
                                    folder = folder,
                                    onOpenFolder = {
                                        val nextSharedDriveId = when {
                                            folder.isSharedDriveRoot -> folder.id
                                            !currentCrumb.sharedDriveId.isNullOrBlank() -> currentCrumb.sharedDriveId
                                            else -> folder.driveId
                                        }
                                        breadcrumbs.add(
                                            ClonerBreadcrumb(
                                                id = folder.id,
                                                name = folder.name,
                                                sharedDriveId = nextSharedDriveId
                                            )
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Bottom Info, Quota Warning & Sticky Action Buttons
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 10.dp)
            ) {
                if (isQuotaExceeded) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = "Quota Exceeded",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "Daily Quota Exceeded",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                                Text(
                                    text = "Selected size (${formatBytes(sizeToCompare)}) exceeds remaining ${formatBytes(remainingQuotaBytes)} for ${selectedTargetAccount?.email}. You can adjust the limit in Transfers Settings.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                    }
                } else {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Path: ${breadcrumbs.joinToString(" / ") { it.name }}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = {
                            selectedTargetAccount?.let { targetAcc ->
                                onConfirmClone(
                                    targetAcc,
                                    currentCrumb.id,
                                    currentCrumb.name,
                                    calculatedSizeBytes
                                )
                            }
                        },
                        enabled = canCloneToCurrentLocation &&
                            selectedTargetAccount != null &&
                            !isQuotaExceeded &&
                            !isCalculatingSize &&
                            !isCreatingFolder,
                        colors = if (isQuotaExceeded) {
                            ButtonDefaults.buttonColors(
                                disabledContainerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f),
                                disabledContentColor = MaterialTheme.colorScheme.error
                            )
                        } else {
                            ButtonDefaults.buttonColors()
                        },
                        modifier = Modifier
                            .weight(1.6f)
                            .testTag("btn_confirm_clone")
                    ) {
                        Text(
                            text = when {
                                isQuotaExceeded -> "Daily Quota Exceeded"
                                isCalculatingSize -> "Calculating Size..."
                                !canCloneToCurrentLocation -> "Select a Folder"
                                confirmLabelOverride != null -> confirmLabelOverride
                                sourceItems.size > 1 -> "Clone ${sourceItems.size} Here"
                                else -> "Clone Here"
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DestinationFolderDrillRow(
    folder: DriveItem,
    onOpenFolder: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onOpenFolder)
            .testTag("cloner_folder_row_${folder.id}")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = if (folder.isSharedDriveRoot) {
                    Color(0xFF004D40).copy(alpha = 0.14f)
                } else {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                },
                shape = CircleShape,
                modifier = Modifier.size(34.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (folder.isSharedDriveRoot) Icons.Default.Dns else Icons.Default.Folder,
                        contentDescription = null,
                        tint = if (folder.isSharedDriveRoot) Color(0xFF00695C) else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = folder.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val sub = when {
                    folder.isSharedDriveRoot -> "Shared Drive • Tap to browse"
                    folder.formattedModifiedDate.isNotBlank() -> "Modified ${folder.formattedModifiedDate} • Tap to open"
                    else -> "Tap to open"
                }
                Text(
                    text = sub,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Open folder",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun ClonerSourceSummaryCard(
    sourceItems: List<DriveItem>,
    sourceAccount: DriveAccount,
    calculatedSizeBytes: Long?,
    isCalculatingSize: Boolean
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 6.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (sourceItems.size == 1) {
                val singleItem = sourceItems.first()
                val (icon, tint) = getFileTypeIconAndColor(singleItem.fileType)
                Surface(
                    color = tint.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = tint,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = singleItem.name,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val sizeText = when {
                            isCalculatingSize -> "Calculating size..."
                            calculatedSizeBytes != null && calculatedSizeBytes > 0L -> formatBytes(calculatedSizeBytes)
                            singleItem.size > 0L -> singleItem.formattedSize
                            singleItem.isFolder -> "Empty folder"
                            else -> "0 B"
                        }
                        if (isCalculatingSize) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(10.dp),
                                strokeWidth = 1.5.dp,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                        }
                        Text(
                            text = "From: ${sourceAccount.email} • $sizeText",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            } else {
                Surface(
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Folder,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${sourceItems.size} items selected",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val sizeText = when {
                            isCalculatingSize -> "Calculating size..."
                            calculatedSizeBytes != null && calculatedSizeBytes > 0L -> formatBytes(calculatedSizeBytes)
                            else -> "0 B"
                        }
                        if (isCalculatingSize) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(10.dp),
                                strokeWidth = 1.5.dp,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                        }
                        Text(
                            text = "From: ${sourceAccount.email} • $sizeText",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

private fun formatBytes(bytes: Long): String {
    if (bytes <= 0) return "0 B"
    val units = arrayOf("B", "KB", "MB", "GB", "TB")
    val digitGroups = (Math.log10(bytes.toDouble()) / Math.log10(1024.0)).toInt()
    val value = bytes / Math.pow(1024.0, digitGroups.toDouble())
    return String.format(Locale.US, "%.1f %s", value, units[digitGroups.coerceIn(0, units.size - 1)])
}
