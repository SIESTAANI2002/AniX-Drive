package com.animesh.anix.drive.ui.accounts

import android.accounts.AccountManager
import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.text.KeyboardOptions
import coil.compose.AsyncImage
import com.animesh.anix.drive.R
import com.animesh.anix.drive.data.remote.CloudflareWorkerProtocol
import com.animesh.anix.drive.data.remote.InAppOAuthClientType
import com.animesh.anix.drive.data.remote.SavedOAuthClientConfig
import com.animesh.anix.drive.data.util.AppSigningFingerprints
import com.animesh.anix.drive.data.util.AppSigningInfo
import com.animesh.anix.drive.domain.model.DriveAccount
import com.animesh.anix.drive.domain.model.formatDriveStorageBytes
import com.animesh.anix.drive.ui.components.AnimatedStudioDialog
import com.animesh.anix.drive.ui.components.StudioSnackbarHost
import com.animesh.anix.drive.ui.theme.LocalStudioDesign
import kotlin.math.roundToInt

@Composable
fun AccountsScreen(
    viewModel: AccountsViewModel,
    onOpenDrawer: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val accounts by viewModel.accounts.collectAsState()
    val activeAccount by viewModel.activeAccount.collectAsState()
    val uiState by viewModel.uiState.collectAsState()
    val workerTestState by viewModel.workerTestState.collectAsState()
    val oauthClientConfig by viewModel.oauthClientConfig.collectAsState()
    val isBrowserOAuthPending by viewModel.isBrowserOAuthPending.collectAsState()
    val activeBrowserAuthSession by viewModel.activeBrowserAuthSession.collectAsState()
    val signingFingerprints = remember(context) { AppSigningInfo.getFingerprints(context) }

    val googleAccounts = remember(accounts) { accounts.filter { it.isGoogleAccount } }
    val workerAccounts = remember(accounts) { accounts.filter { it.isCloudflareWorker } }

    var showSourceChooserDialog by remember { mutableStateOf(false) }
    var showConnectDialog by remember { mutableStateOf(false) }
    var openConnectWithManualToken by remember { mutableStateOf(false) }
    var showWorkerDialog by remember { mutableStateOf(false) }
    var editingWorkerAccount by remember { mutableStateOf<DriveAccount?>(null) }
    var showError10Dialog by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    val consentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        viewModel.onConsentResult(context, result.resultCode == Activity.RESULT_OK)
    }

    LaunchedEffect(uiState.consentIntent) {
        uiState.consentIntent?.let { intent ->
            consentLauncher.launch(intent)
            viewModel.clearConsentIntent()
        }
    }

    LaunchedEffect(uiState.requiresDeveloperRegistrationPrompt) {
        if (uiState.requiresDeveloperRegistrationPrompt) {
            showError10Dialog = true
            viewModel.clearDeveloperRegistrationPrompt()
        }
    }

    val systemAccountPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        showConnectDialog = false
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            val accountName = result.data?.getStringExtra(AccountManager.KEY_ACCOUNT_NAME)
            if (!accountName.isNullOrBlank()) {
                viewModel.handleGoogleAccountSelected(
                    context = context,
                    email = accountName,
                    displayName = accountName.substringBefore("@"),
                    photoUrl = null
                )
            }
        }
    }

    fun startSystemAccountPicker() {
        try {
            val intent = AccountManager.newChooseAccountIntent(
                null,
                null,
                arrayOf("com.google"),
                null,
                null,
                null,
                null
            )
            systemAccountPickerLauncher.launch(intent)
        } catch (e: Exception) {
            viewModel.setErrorMessage("Cannot open system account picker: ${e.message}")
        }
    }

    LaunchedEffect(uiState.errorMessage, uiState.successMessage) {
        uiState.errorMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessages()
        }
        uiState.successMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessages()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { StudioSnackbarHost(snackbarHostState) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showSourceChooserDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(18.dp),
                icon = {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Add Cloud Source"
                    )
                },
                text = {
                    Text(
                        text = "Add Source",
                        fontWeight = FontWeight.SemiBold
                    )
                },
                modifier = Modifier.testTag("fab_add_account")
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(top = 10.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Studio Header Strip
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Accounts Studio",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Server-side Drive cloning across personal & Workspace vaults",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Hero Storage Gauge Card (when Google accounts or Workers exist)
            if (accounts.isNotEmpty()) {
                item {
                    AccountsStudioHeroCard(
                        accounts = googleAccounts,
                        workerCount = workerAccounts.size,
                        activeAccount = activeAccount
                    )
                }
            }

            // Loading strip
            if (uiState.isLoading) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.5.dp,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Syncing cloud source profile...",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }

            if (accounts.isEmpty() && !uiState.isLoading) {
                item {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 32.dp)
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                                shape = CircleShape,
                                modifier = Modifier.size(76.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Cloud,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(40.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = "No Cloud Sources Connected",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Connect Google Drive accounts for cloud cloning, or add your Cloudflare Index Worker domains to browse, stream, download, and copy Worker links.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(22.dp))
                            NativeGoogleSignInButton(
                                onClick = { showConnectDialog = true },
                                modifier = Modifier.testTag("btn_empty_google_signin")
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            OutlinedButton(
                                onClick = {
                                    viewModel.clearWorkerTestState()
                                    editingWorkerAccount = null
                                    showWorkerDialog = true
                                },
                                shape = RoundedCornerShape(24.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("btn_empty_add_worker")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Public,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Add Cloudflare Worker")
                            }
                        }
                    }
                }
            } else if (accounts.isNotEmpty()) {
                val isAllWorkersActive = activeAccount?.isAllWorkersMode == true
                if (googleAccounts.isNotEmpty()) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Connected Drives (${googleAccounts.size})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Tap a card to switch active Drive",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    items(googleAccounts, key = { it.id }) { account ->
                        AccountCard(
                            account = account,
                            isActive = !isAllWorkersActive && (activeAccount?.id == account.id || account.isActive),
                            onSelect = { viewModel.switchAccount(account.id) },
                            onRefresh = { viewModel.refreshAccount(account.id) },
                            onDelete = { viewModel.removeAccount(account.id) }
                        )
                    }
                }

                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = if (googleAccounts.isNotEmpty()) 8.dp else 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Cloudflare Index Workers (${workerAccounts.size})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Browse, stream, download & generate links",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TextButton(
                            onClick = {
                                viewModel.clearWorkerTestState()
                                editingWorkerAccount = null
                                showWorkerDialog = true
                            },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("btn_add_another_worker")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Add Worker")
                        }
                    }
                }

                if (workerAccounts.isEmpty()) {
                    item {
                        Surface(
                            onClick = {
                                viewModel.clearWorkerTestState()
                                editingWorkerAccount = null
                                showWorkerDialog = true
                            },
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Public,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = "No Cloudflare Index Workers added yet. Tap to connect a domain.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    if (workerAccounts.size >= 2) {
                        item(key = "all_workers_merged_card") {
                            AllWorkersMergedCard(
                                workers = workerAccounts,
                                isActive = isAllWorkersActive,
                                onSelect = { viewModel.switchAccount(DriveAccount.ALL_WORKERS_VIRTUAL_ID) }
                            )
                        }
                    }
                    items(workerAccounts, key = { it.id }) { worker ->
                        WorkerAccountCard(
                            account = worker,
                            isActive = !isAllWorkersActive && (activeAccount?.id == worker.id || worker.isActive),
                            onSelect = { viewModel.switchAccount(worker.id) },
                            onEdit = {
                                viewModel.clearWorkerTestState()
                                editingWorkerAccount = worker
                                showWorkerDialog = true
                            },
                            onRefresh = { viewModel.refreshAccount(worker.id) },
                            onDelete = { viewModel.removeAccount(worker.id) }
                        )
                    }
                }
            }
        }
    }

    if (showSourceChooserDialog) {
        AddSourceChooserDialog(
            onChooseGoogleDrive = {
                showSourceChooserDialog = false
                showConnectDialog = true
            },
            onChooseCloudflareWorker = {
                showSourceChooserDialog = false
                viewModel.clearWorkerTestState()
                editingWorkerAccount = null
                showWorkerDialog = true
            },
            onDismiss = { showSourceChooserDialog = false }
        )
    }

    if (showWorkerDialog) {
        AddEditWorkerDialog(
            existingWorker = editingWorkerAccount,
            testState = workerTestState,
            onTestConnection = { url, root, adminKey, nodeUser, nodePass, customPath, isDirectBackend ->
                viewModel.testWorkerConnection(
                    rawUrl = url,
                    rootPrefix = root,
                    adminKey = adminKey,
                    existingWorkerId = editingWorkerAccount?.id,
                    nodeUsername = nodeUser,
                    nodePassword = nodePass,
                    customStartPath = customPath,
                    isDirectBackend = isDirectBackend
                )
            },
            onSave = { label, url, root, adminKey, clearKey, nodeUser, nodePass, clearNodeAuth, customPath, isDirectBackend, discoveredNodes ->
                viewModel.saveWorkerAccount(
                    workerId = editingWorkerAccount?.id,
                    label = label,
                    rawUrl = url,
                    rootPrefix = root,
                    adminKey = adminKey,
                    clearAdminKey = clearKey,
                    nodeUsername = nodeUser,
                    nodePassword = nodePass,
                    clearNodeAuth = clearNodeAuth,
                    customStartPath = customPath,
                    isDirectBackend = isDirectBackend,
                    discoveredNodes = discoveredNodes,
                    activate = true,
                    onSaved = {
                        showWorkerDialog = false
                        editingWorkerAccount = null
                    }
                )
            },
            onDismiss = {
                viewModel.clearWorkerTestState()
                showWorkerDialog = false
                editingWorkerAccount = null
            }
        )
    }

    if (showConnectDialog) {
        ConnectGoogleAccountDialog(
            oauthClientConfig = oauthClientConfig,
            isBrowserOAuthPending = isBrowserOAuthPending,
            signingFingerprints = signingFingerprints,
            initialShowManualTokenEntry = openConnectWithManualToken,
            onDeviceSignInClick = {
                startSystemAccountPicker()
            },
            onBrowserOAuthClick = { clientId, clientSecret, clientType ->
                openConnectWithManualToken = false
                viewModel.startBrowserOAuthLogin(
                    context = context,
                    clientIdOverride = clientId,
                    clientSecretOverride = clientSecret,
                    clientTypeOverride = clientType,
                    onComplete = {
                        openConnectWithManualToken = false
                        showConnectDialog = false
                    }
                )
            },
            onClearOAuthClient = { viewModel.clearOAuthClientConfig() },
            onCancelBrowserOAuth = { viewModel.cancelBrowserOAuthLogin() },
            onDirectTokenSave = { email, displayName, accessToken, refreshToken ->
                viewModel.addAccountWithDirectToken(email, displayName, accessToken, refreshToken)
                openConnectWithManualToken = false
                showConnectDialog = false
            },
            onDismiss = {
                if (isBrowserOAuthPending) {
                    viewModel.cancelBrowserOAuthLogin()
                }
                openConnectWithManualToken = false
                showConnectDialog = false
            }
        )
    }

    activeBrowserAuthSession?.let { session ->
        InAppGoogleAuthDialog(
            session = session,
            onRedirectIntercepted = { redirectUrl ->
                viewModel.submitInAppAuthRedirectUri(redirectUrl)
            },
            onOpenEphemeralTabError = { msg ->
                viewModel.setErrorMessage(msg)
            },
            onFallbackToManualToken = {
                viewModel.cancelBrowserOAuthLogin()
                openConnectWithManualToken = true
                showConnectDialog = true
            },
            onDismiss = {
                viewModel.cancelBrowserOAuthLogin()
            }
        )
    }

    if (showError10Dialog) {
        DeveloperError10Dialog(
            signingFingerprints = signingFingerprints,
            onOpenCloudConsole = {
                try {
                    val intent = Intent(
                        Intent.ACTION_VIEW,
                        Uri.parse("https://console.cloud.google.com/apis/credentials")
                    )
                    context.startActivity(intent)
                } catch (e: Exception) {
                    viewModel.setErrorMessage("Could not open browser: ${e.message}")
                }
            },
            onTryDevicePicker = {
                showError10Dialog = false
                startSystemAccountPicker()
            },
            onManualToken = {
                showError10Dialog = false
                openConnectWithManualToken = true
                showConnectDialog = true
            },
            onDismiss = { showError10Dialog = false }
        )
    }
}

@Composable
internal fun AccountsStudioHeroCard(
    accounts: List<DriveAccount>,
    workerCount: Int = 0,
    activeAccount: DriveAccount?,
    modifier: Modifier = Modifier
) {
    val totalQuotaAll = accounts.sumOf { it.totalQuotaBytes.coerceAtLeast(0L) }
    val usedQuotaAll = accounts.sumOf { it.usedQuotaBytes.coerceAtLeast(0L) }
    val freeQuotaAll = (totalQuotaAll - usedQuotaAll).coerceAtLeast(0L)
    val rawPercent = if (totalQuotaAll > 0L) {
        (usedQuotaAll.toFloat() / totalQuotaAll.toFloat()).coerceIn(0f, 1f)
    } else 0f

    var gaugeTarget by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(rawPercent) {
        gaugeTarget = rawPercent
    }
    val animatedFraction by animateFloatAsState(
        targetValue = gaugeTarget,
        animationSpec = tween(durationMillis = 800, easing = FastOutSlowInEasing),
        label = "HeroStorageGaugeFraction"
    )

    val studio = LocalStudioDesign.current
    val isCloneReady = accounts.size >= 2
    val gaugeColor = when {
        rawPercent >= 0.90f -> MaterialTheme.colorScheme.error
        rawPercent >= 0.75f -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.primary
    }
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    Surface(
        shape = RoundedCornerShape(studio.cardCornerRadius + 6.dp),
        color = studio.heroGradientEnd,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = BorderStroke(1.2.dp, studio.cardBorderColor),
        modifier = modifier
            .fillMaxWidth()
            .testTag("card_global_storage_overview")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            studio.heroGradientStart,
                            studio.heroGradientEnd
                        )
                    )
                )
                .padding(18.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        // Radial Storage Gauge
                        Box(
                            modifier = Modifier.size(86.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val strokePx = 9.dp.toPx()
                                val inset = strokePx / 2f
                                val arcSize = Size(size.width - strokePx, size.height - strokePx)
                                val topLeft = Offset(inset, inset)

                                drawArc(
                                    color = trackColor,
                                    startAngle = -90f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                                )
                                drawArc(
                                    color = gaugeColor,
                                    startAngle = -90f,
                                    sweepAngle = (animatedFraction * 360f).coerceIn(0f, 360f),
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                                )
                            }

                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "${(animatedFraction * 100f).roundToInt()}%",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = gaugeColor
                                )
                                Text(
                                    text = "USED",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 9.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = if (accounts.isNotEmpty()) "Combined Cloud Pool" else "Cloudflare Index Workers",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (accounts.isNotEmpty()) {
                                    "${formatStorageBytes(usedQuotaAll)} of ${formatStorageBytes(totalQuotaAll)}"
                                } else {
                                    "$workerCount Active Worker ${if (workerCount == 1) "Library" else "Libraries"}"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            val workerSuffix = if (workerCount > 0 && accounts.isNotEmpty()) " • $workerCount CF" else ""
                            Text(
                                text = if (accounts.isNotEmpty()) {
                                    "${formatStorageBytes(freeQuotaAll)} free • ${accounts.size} ${if (accounts.size == 1) "Drive" else "Drives"}$workerSuffix"
                                } else {
                                    "Stream, download & share index links"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CloudDone,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = activeAccount?.email ?: "Select an active Drive",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Surface(
                        color = if (isCloneReady) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.secondaryContainer
                        },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Icon(
                                imageVector = if (isCloneReady) Icons.Default.CloudSync else Icons.Default.Add,
                                contentDescription = null,
                                tint = if (isCloneReady) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                },
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isCloneReady) "Clone Ready" else "Add 2nd Drive",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isCloneReady) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NativeGoogleSignInButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    label: String = "Sign in with Google"
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(24.dp),
        color = Color.White,
        shadowElevation = 2.dp,
        modifier = modifier
            .border(width = 1.dp, color = Color(0xFFDADCE0), shape = RoundedCornerShape(24.dp))
            .height(48.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_google_logo),
                contentDescription = "Google Logo",
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(14.dp))
            Text(
                text = label,
                color = Color(0xFF3C4043),
                fontWeight = FontWeight.Medium,
                fontSize = 15.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun AccountCard(
    account: DriveAccount,
    isActive: Boolean = account.isActive,
    onSelect: () -> Unit = {},
    onRefresh: () -> Unit,
    onDelete: () -> Unit
) {
    val hasGoogleOne = account.totalQuotaBytes > (16L * 1024 * 1024 * 1024)
    var quotaTarget by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(account.usedPercentage) {
        quotaTarget = account.usedPercentage.coerceIn(0f, 1f)
    }
    val animatedQuota by animateFloatAsState(
        targetValue = quotaTarget,
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "AccountQuotaProgress_${account.id}"
    )
    val progressColor = when {
        account.usedPercentage >= 0.9f -> MaterialTheme.colorScheme.error
        account.usedPercentage >= 0.75f -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.primary
    }

    val studio = LocalStudioDesign.current
    Card(
        onClick = onSelect,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("account_card_${account.id}"),
        colors = CardDefaults.cardColors(
            containerColor = if (isActive) {
                studio.activeAccountCardColor
            } else {
                studio.unselectedCardColor
            }
        ),
        shape = RoundedCornerShape(studio.cardCornerRadius + 4.dp),
        border = BorderStroke(
            width = if (isActive) studio.activeBorderWidth else studio.cardBorderWidth,
            color = if (isActive) {
                MaterialTheme.colorScheme.primary
            } else {
                studio.cardBorderColor
            }
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    border = if (hasGoogleOne) {
                        BorderStroke(
                            2.5.dp,
                            Brush.sweepGradient(
                                colors = listOf(
                                    Color(0xFF1A73E8),
                                    Color(0xFFD93025),
                                    Color(0xFFF9AB00),
                                    Color(0xFF188038),
                                    Color(0xFF1A73E8)
                                )
                            )
                        )
                    } else if (isActive) {
                        BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
                    } else {
                        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    },
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(50.dp)
                ) {
                    val normalizedPhoto = account.photoUrl?.let { if (it.startsWith("//")) "https:$it" else it }
                    if (!normalizedPhoto.isNullOrEmpty()) {
                        AsyncImage(
                            model = normalizedPhoto,
                            contentDescription = account.displayName,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(if (hasGoogleOne) 2.dp else 0.dp)
                                .clip(CircleShape),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = account.displayName.ifBlank { account.email }.take(1).uppercase(),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = account.displayName.ifBlank { account.email.substringBefore("@") },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (isActive) {
                            Surface(
                                color = MaterialTheme.colorScheme.primary,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "Active Drive",
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        text = "Active",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = account.email,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (!isActive) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SwapHoriz,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = "Tap to use",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }
                }

                IconButton(onClick = onRefresh) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Refresh account storage",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }

                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Remove account",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Drive Storage • ${(account.usedPercentage * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = account.formattedQuota,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { animatedQuota },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = progressColor,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
            }
        }
    }
}

@Composable
fun DeveloperError10Dialog(
    signingFingerprints: AppSigningFingerprints = AppSigningInfo.getFingerprints(LocalContext.current),
    onOpenCloudConsole: () -> Unit,
    onTryDevicePicker: () -> Unit,
    onManualToken: () -> Unit,
    onDismiss: () -> Unit
) {
    val clipboardManager = LocalClipboardManager.current
    var copiedItem by remember { mutableStateOf<String?>(null) }

    AnimatedStudioDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Default.Warning,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(28.dp)
            )
        },
        title = {
            Text(
                text = "Developer Error 10 Fix",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Google Play Services requires this installed APK's exact package name and SHA-1 in your Google Cloud Console Android OAuth client before device Google Sign-In can issue tokens.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "1. Package Name",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = signingFingerprints.packageName,
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("error10_package_name")
                            )
                            IconButton(
                                onClick = {
                                    clipboardManager.setText(AnnotatedString(signingFingerprints.packageName))
                                    copiedItem = "Package name copied!"
                                }
                            ) {
                                Icon(Icons.Default.ContentCopy, contentDescription = "Copy package name", modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "2. Installed APK SHA-1 Fingerprint",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = signingFingerprints.sha1,
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("error10_sha1")
                            )
                            IconButton(
                                onClick = {
                                    clipboardManager.setText(AnnotatedString(signingFingerprints.sha1))
                                    copiedItem = "SHA-1 copied!"
                                }
                            ) {
                                Icon(Icons.Default.ContentCopy, contentDescription = "Copy SHA-1", modifier = Modifier.size(16.dp))
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = "Installed APK SHA-256 Fingerprint:",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = signingFingerprints.sha256,
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("error10_sha256")
                            )
                            IconButton(
                                onClick = {
                                    clipboardManager.setText(AnnotatedString(signingFingerprints.sha256))
                                    copiedItem = "SHA-256 copied!"
                                }
                            ) {
                                Icon(Icons.Default.ContentCopy, contentDescription = "Copy SHA-256", modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                copiedItem?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }

                Text(
                    text = "Quick Setup in Google Cloud Console:\n" +
                        "1. Go to APIs & Services > Credentials\n" +
                        "2. Click Create Credentials > OAuth client ID > Android\n" +
                        "3. Paste the Package Name & SHA-1 above.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Button(
                    onClick = onOpenCloudConsole,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(imageVector = Icons.Default.OpenInBrowser, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Open Google Cloud Credentials")
                }

                OutlinedButton(
                    onClick = onTryDevicePicker,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(imageVector = Icons.Default.AccountCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Try Device Account Chooser")
                }

                TextButton(
                    onClick = onManualToken,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Enter Access Token Manually")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Dismiss")
            }
        }
    )
}

@Composable
internal fun AddSourceChooserDialog(
    onChooseGoogleDrive: () -> Unit,
    onChooseCloudflareWorker: () -> Unit,
    onDismiss: () -> Unit
) {
    val studio = LocalStudioDesign.current
    AnimatedStudioDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Add Cloud Source",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Choose the type of cloud source you want to connect:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Surface(
                    onClick = onChooseGoogleDrive,
                    shape = RoundedCornerShape(16.dp),
                    color = studio.unselectedCardColor,
                    border = BorderStroke(1.dp, studio.cardBorderColor),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 64.dp)
                        .testTag("btn_choose_google_source")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_google_logo),
                            contentDescription = null,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Google Drive Account",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "OAuth sign-in for My Drive, Shared Drives & server-side cloning",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Surface(
                    onClick = onChooseCloudflareWorker,
                    shape = RoundedCornerShape(16.dp),
                    color = studio.unselectedCardColor,
                    border = BorderStroke(1.dp, studio.cardBorderColor),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 64.dp)
                        .testTag("btn_choose_worker_source")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Image(
                                    painter = painterResource(id = R.drawable.ic_cloudflare_logo),
                                    contentDescription = "Cloudflare Worker",
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Cloudflare Index Worker",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Add cloud.animetoki.com or any GoIndex multi-node domain (/0:, /1:, /2:+)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AllWorkersMergedCard(
    workers: List<DriveAccount>,
    isActive: Boolean,
    onSelect: () -> Unit
) {
    val studio = LocalStudioDesign.current
    val totalNodes = remember(workers) {
        workers.sumOf { if (it.workerDiscoveredNodes.isNotEmpty()) it.workerDiscoveredNodes.size else 1 }
    }
    val hostsPreview = remember(workers) {
        workers.joinToString(" • ") { it.workerHostLabel }
    }

    Card(
        onClick = onSelect,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("card_all_workers_merged"),
        colors = CardDefaults.cardColors(
            containerColor = if (isActive) {
                studio.activeAccountCardColor
            } else {
                studio.unselectedCardColor
            }
        ),
        shape = RoundedCornerShape(studio.cardCornerRadius + 4.dp),
        border = BorderStroke(
            width = if (isActive) studio.activeBorderWidth else studio.cardBorderWidth,
            color = if (isActive) MaterialTheme.colorScheme.primary else studio.cardBorderColor
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.85f),
                    border = BorderStroke(
                        width = if (isActive) 2.dp else 1.dp,
                        color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier.size(46.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_cloudflare_logo),
                            contentDescription = "All Workers Merged",
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "All Workers (Merged)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (isActive) {
                            Surface(
                                color = MaterialTheme.colorScheme.primary,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "Active All Workers",
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        text = "Active",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp,
                                        maxLines = 1,
                                        softWrap = false,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = hostsPreview,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (!isActive) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SwapHoriz,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = "Tap to view all together",
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    softWrap = false,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "UNIFIED VIEW",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "${workers.size} Workers",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Surface(
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.75f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "$totalNodes Nodes Total",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun WorkerAccountCard(
    account: DriveAccount,
    isActive: Boolean = account.isActive,
    onSelect: () -> Unit,
    onEdit: () -> Unit,
    onRefresh: () -> Unit,
    onDelete: () -> Unit
) {
    val studio = LocalStudioDesign.current
    Card(
        onClick = onSelect,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("worker_account_card_${account.id}"),
        colors = CardDefaults.cardColors(
            containerColor = if (isActive) {
                studio.activeAccountCardColor
            } else {
                studio.unselectedCardColor
            }
        ),
        shape = RoundedCornerShape(studio.cardCornerRadius + 4.dp),
        border = BorderStroke(
            width = if (isActive) studio.activeBorderWidth else studio.cardBorderWidth,
            color = if (isActive) MaterialTheme.colorScheme.primary else studio.cardBorderColor
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                    border = BorderStroke(
                        width = if (isActive) 2.dp else 1.dp,
                        color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier.size(46.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_cloudflare_logo),
                            contentDescription = "Cloudflare Worker",
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = account.displayName.ifBlank { account.email },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (isActive) {
                            Surface(
                                color = MaterialTheme.colorScheme.primary,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "Active Worker",
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        text = "Active",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp,
                                        maxLines = 1,
                                        softWrap = false,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = account.workerBaseUrl ?: "https://${account.email}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (!isActive) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SwapHoriz,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = "Tap to use",
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    softWrap = false,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }
                }

                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.testTag("btn_edit_worker_${account.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Edit Worker domain",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(19.dp)
                    )
                }

                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier.testTag("btn_refresh_worker_${account.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Test Worker connection",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(19.dp)
                    )
                }

                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("btn_delete_worker_${account.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Remove Worker domain",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "CF WORKER",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "Root ${account.workerRootPrefix}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                if (account.workerDiscoveredNodes.isNotEmpty()) {
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.75f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = if (account.workerDiscoveredNodes.size > 1) {
                                "${account.workerDiscoveredNodes.size} Nodes"
                            } else {
                                "Node #${account.workerDiscoveredNodes.first()}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                if (account.hasWorkerAdminKey || account.hasWorkerNodeAuth) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(11.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = if (account.hasWorkerNodeAuth) "Protected Auth" else "Admin Key",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AddEditWorkerDialog(
    existingWorker: DriveAccount?,
    testState: WorkerConnectionTestState,
    onTestConnection: (
        url: String,
        rootPrefix: String,
        adminKey: String?,
        nodeUsername: String?,
        nodePassword: String?,
        customStartPath: String?,
        isDirectBackend: Boolean
    ) -> Unit,
    onSave: (
        label: String,
        url: String,
        rootPrefix: String,
        adminKey: String?,
        clearAdminKey: Boolean,
        nodeUsername: String?,
        nodePassword: String?,
        clearNodeAuth: Boolean,
        customStartPath: String?,
        isDirectBackend: Boolean,
        discoveredNodes: List<Int>
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val presetRoots = listOf("/0:", "/1:", "/2:")
    val initialRoot = existingWorker?.workerRootPrefix ?: CloudflareWorkerProtocol.DEFAULT_ROOT_PREFIX
    var label by remember(existingWorker?.id) { mutableStateOf(existingWorker?.displayName.orEmpty()) }
    var urlInput by remember(existingWorker?.id) { mutableStateOf(existingWorker?.workerBaseUrl.orEmpty()) }
    var rootPrefix by remember(existingWorker?.id) { mutableStateOf(initialRoot) }
    var customRootMode by remember(existingWorker?.id) { mutableStateOf(initialRoot !in presetRoots) }
    var customRootInput by remember(existingWorker?.id) {
        mutableStateOf(if (initialRoot !in presetRoots) initialRoot else "/3:")
    }
    var customStartPath by remember(existingWorker?.id) {
        mutableStateOf(existingWorker?.workerCustomStartPath.orEmpty())
    }
    var isDirectBackend by remember(existingWorker?.id) {
        mutableStateOf(existingWorker?.workerIsDirectBackend ?: false)
    }
    var adminKey by remember(existingWorker?.id) { mutableStateOf("") }
    var clearStoredAdminKey by remember(existingWorker?.id) { mutableStateOf(false) }
    var showAdminKey by remember { mutableStateOf(false) }

    var nodeUsername by remember(existingWorker?.id) { mutableStateOf("") }
    var nodePassword by remember(existingWorker?.id) { mutableStateOf("") }
    var clearStoredNodeAuth by remember(existingWorker?.id) { mutableStateOf(false) }
    var showNodePassword by remember { mutableStateOf(false) }
    var showAuthFields by remember(existingWorker?.id) {
        mutableStateOf(
            existingWorker?.hasWorkerAdminKey == true || existingWorker?.hasWorkerNodeAuth == true
        )
    }

    val effectiveRoot = remember(rootPrefix, customRootMode, customRootInput) {
        if (customRootMode) {
            CloudflareWorkerProtocol.normalizeRootPrefix(customRootInput)
        } else {
            CloudflareWorkerProtocol.normalizeRootPrefix(rootPrefix)
        }
    }

    val urlValidationError = remember(urlInput) {
        if (urlInput.isBlank()) null
        else CloudflareWorkerProtocol.validateAndNormalizeBaseUrl(urlInput).exceptionOrNull()?.message
    }
    val canProceed = urlInput.isNotBlank() && urlValidationError == null && !testState.isTesting

    AnimatedStudioDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Public,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = if (existingWorker == null) "Add Cloudflare Worker" else "Edit Cloudflare Worker",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            // Do NOT apply verticalScroll here: AnimatedStudioDialog already wraps text in verticalScroll.
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Library Label (Optional)") },
                    placeholder = { Text("e.g. AnimeToki Cloud") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_worker_label")
                )

                OutlinedTextField(
                    value = urlInput,
                    onValueChange = { urlInput = it },
                    label = { Text("Worker Domain URL") },
                    placeholder = { Text("https://cloud.animetoki.com") },
                    singleLine = true,
                    isError = urlValidationError != null,
                    supportingText = urlValidationError?.let { msg -> { Text(msg) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_worker_url")
                )

                Text(
                    text = "Drive Root",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    FilterChip(
                        selected = !customRootMode && rootPrefix == "/0:",
                        onClick = {
                            customRootMode = false
                            rootPrefix = "/0:"
                        },
                        label = { Text("/0: Primary") },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("chip_worker_root_0")
                    )
                    FilterChip(
                        selected = !customRootMode && rootPrefix == "/1:",
                        onClick = {
                            customRootMode = false
                            rootPrefix = "/1:"
                        },
                        label = { Text("/1: Drive 2") },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("chip_worker_root_1")
                    )
                    FilterChip(
                        selected = !customRootMode && rootPrefix == "/2:",
                        onClick = {
                            customRootMode = false
                            rootPrefix = "/2:"
                        },
                        label = { Text("/2: Drive 3") },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("chip_worker_root_2")
                    )
                    FilterChip(
                        selected = customRootMode,
                        onClick = { customRootMode = true },
                        label = { Text("Custom /N:") },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("chip_worker_root_custom")
                    )
                }

                if (customRootMode) {
                    OutlinedTextField(
                        value = customRootInput,
                        onValueChange = { customRootInput = it },
                        label = { Text("Custom Drive Root Index") },
                        placeholder = { Text("/3: or 4") },
                        supportingText = { Text("Normalized root: $effectiveRoot") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_worker_custom_root")
                    )
                }

                OutlinedTextField(
                    value = customStartPath,
                    onValueChange = { customStartPath = it },
                    label = { Text("Custom Base Subpath (Optional)") },
                    placeholder = { Text("e.g. /Anime/Ongoing (no /0: needed)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_worker_custom_path")
                )

                Text(
                    text = "Worker Architecture",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    FilterChip(
                        selected = !isDirectBackend,
                        onClick = { isDirectBackend = false },
                        label = { Text("Proxy (Multi-Node)") },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("chip_worker_mode_proxy")
                    )
                    FilterChip(
                        selected = isDirectBackend,
                        onClick = { isDirectBackend = true },
                        label = { Text("Direct Backend") },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("chip_worker_mode_direct")
                    )
                }

                TextButton(
                    onClick = { showAuthFields = !showAuthFields },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("btn_toggle_worker_auth_fields")
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        if (showAuthFields) "Hide Folder Login & Admin Key"
                        else "Protected Folders & Admin Key (Optional)"
                    )
                }

                if (showAuthFields) {
                    OutlinedTextField(
                        value = nodeUsername,
                        onValueChange = {
                            nodeUsername = it
                            if (it.isNotBlank()) clearStoredNodeAuth = false
                        },
                        label = { Text("Node Folder Username (Optional)") },
                        placeholder = {
                            Text(
                                if (existingWorker?.hasWorkerNodeAuth == true) {
                                    "Saved securely (enter to replace)"
                                } else {
                                    "For protected folder login (at_node_auth)"
                                }
                            )
                        },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_worker_node_user")
                    )

                    OutlinedTextField(
                        value = nodePassword,
                        onValueChange = {
                            nodePassword = it
                            if (it.isNotBlank()) clearStoredNodeAuth = false
                        },
                        label = { Text("Node Folder Password (Optional)") },
                        singleLine = true,
                        visualTransformation = if (showNodePassword) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showNodePassword = !showNodePassword }) {
                                Icon(
                                    imageVector = if (showNodePassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = if (showNodePassword) "Hide password" else "Show password"
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_worker_node_pass")
                    )

                    if (existingWorker?.hasWorkerNodeAuth == true && nodeUsername.isBlank() && nodePassword.isBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable { clearStoredNodeAuth = !clearStoredNodeAuth }
                        ) {
                            Checkbox(
                                checked = clearStoredNodeAuth,
                                onCheckedChange = { clearStoredNodeAuth = it }
                            )
                            Text(
                                text = "Remove stored folder username & password",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    OutlinedTextField(
                        value = adminKey,
                        onValueChange = {
                            adminKey = it
                            if (it.isNotBlank()) clearStoredAdminKey = false
                        },
                        label = { Text("Admin Key (Optional)") },
                        placeholder = {
                            Text(
                                if (existingWorker?.hasWorkerAdminKey == true) {
                                    "Stored securely (enter new key to replace)"
                                } else {
                                    "Proxy maintenance / restriction bypass"
                                }
                            )
                        },
                        singleLine = true,
                        visualTransformation = if (showAdminKey) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showAdminKey = !showAdminKey }) {
                                Icon(
                                    imageVector = if (showAdminKey) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = if (showAdminKey) "Hide Admin key" else "Show Admin key"
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_worker_admin_key")
                    )

                    if (existingWorker?.hasWorkerAdminKey == true && adminKey.isBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable { clearStoredAdminKey = !clearStoredAdminKey }
                        ) {
                            Checkbox(
                                checked = clearStoredAdminKey,
                                onCheckedChange = { clearStoredAdminKey = it }
                            )
                            Text(
                                text = "Remove stored Admin key",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                OutlinedButton(
                    onClick = {
                        onTestConnection(
                            urlInput,
                            effectiveRoot,
                            if (clearStoredAdminKey) null else adminKey.ifBlank { null },
                            if (clearStoredNodeAuth) null else nodeUsername.ifBlank { null },
                            if (clearStoredNodeAuth) null else nodePassword.ifBlank { null },
                            customStartPath.ifBlank { null },
                            isDirectBackend
                        )
                    },
                    enabled = canProceed,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("btn_test_worker_connection")
                ) {
                    if (testState.isTesting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Discovering nodes...")
                    } else {
                        Icon(
                            imageVector = Icons.Default.Dns,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Test & Discover Nodes")
                    }
                }

                testState.result?.let { res ->
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("worker_test_success_card")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Connected (${res.rootPrefix})",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                val nodesSummary = when {
                                    res.discoveredNodes.size > 1 ->
                                        "Discovered ${res.discoveredNodes.size} nodes (${res.discoveredNodes.joinToString(", ") { "#$it" }})"
                                    res.discoveredNodes.size == 1 ->
                                        "Node #${res.discoveredNodes.first()}"
                                    res.nodeIndex != null -> "Node #${res.nodeIndex}"
                                    else -> "Single endpoint"
                                }
                                Text(
                                    text = "Loaded ${res.rootItemCount} item(s) • $nodesSummary",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                }

                testState.errorMessage?.let { err ->
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("worker_test_error_card")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = err,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        label,
                        urlInput,
                        effectiveRoot,
                        adminKey.ifBlank { null },
                        clearStoredAdminKey,
                        nodeUsername.ifBlank { null },
                        nodePassword.ifBlank { null },
                        clearStoredNodeAuth,
                        customStartPath.ifBlank { null },
                        isDirectBackend,
                        testState.result?.discoveredNodes.orEmpty()
                    )
                },
                enabled = urlInput.isNotBlank() && urlValidationError == null,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("btn_save_worker")
            ) {
                Text("Save & Activate")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Cancel")
            }
        }
    )
}

internal fun formatStorageBytes(bytes: Long): String = formatDriveStorageBytes(bytes)
