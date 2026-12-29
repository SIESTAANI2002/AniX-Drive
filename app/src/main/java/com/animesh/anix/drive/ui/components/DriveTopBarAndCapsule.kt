package com.animesh.anix.drive.ui.components

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import kotlinx.coroutines.launch
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.Domain
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileCopy
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.FormatListBulleted
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShortText
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WrapText
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.animesh.anix.drive.R
import com.animesh.anix.drive.domain.model.DriveAccount
import com.animesh.anix.drive.domain.model.DriveItem
import com.animesh.anix.drive.domain.model.formatCompactStorageQuota
import com.animesh.anix.drive.domain.model.formatDriveStorageBytes
import com.animesh.anix.drive.ui.explorer.FileCategoryFilter
import com.animesh.anix.drive.ui.explorer.SortOption
import com.animesh.anix.drive.ui.theme.AppThemeMode
import com.animesh.anix.drive.ui.theme.LocalStudioDesign
import com.animesh.anix.drive.ui.theme.ThemeAppearanceMode
import com.animesh.anix.drive.ui.theme.ThemeManager
import com.animesh.anix.drive.ui.theme.previewThemeSpec
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

enum class SearchAnimState { GOOGLE_DRIVE, DOTS, SEARCH_HINTS }

object SearchHeaderAnimSession {
    @Volatile
    var hasPlayedIntro: Boolean = false

    fun resetForTesting() {
        hasPlayedIntro = false
    }
}

object FolderFilterHintSession {
    @Volatile
    var hasPlayedSlideHint: Boolean = false

    fun resetForTesting() {
        hasPlayedSlideHint = false
    }
}

@Composable
fun BouncingGoogleDots() {
    val dotColors = listOf(
        Color(0xFF4285F4), // Blue
        Color(0xFFEA4335), // Red
        Color(0xFFFBBC05), // Yellow
        Color(0xFF34A853)  // Green
    )
    
    val infiniteTransition = rememberInfiniteTransition(label = "DotsTransition")
    val offsets = dotColors.mapIndexed { index, _ ->
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = -8f,
            animationSpec = infiniteRepeatable(
                animation = tween(400, delayMillis = index * 100, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "DotOffset$index"
        )
    }
    
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        dotColors.forEachIndexed { index, color ->
            Box(
                modifier = Modifier
                    .offset(y = offsets[index].value.dp)
                    .size(10.dp)
                    .background(color, CircleShape)
            )
        }
    }
}

/**
 * Google Drive official Header matching screenshot:
 * Left: Hamburger Menu Icon (☰)
 * Center: Pill-shaped "Search in Drive"
 * Right: Profile Avatar with Google Blue ring
 * (No Gemini star icon as requested)
 */
@Composable
fun GoogleDriveTopHeader(
    activeAccount: DriveAccount?,
    storageUsageBytes: Long = 0L,
    storageLimitBytes: Long = -1L,
    workerLoadedTotalBytes: Long = 0L,
    onMenuClick: () -> Unit,
    onProfileClick: () -> Unit,
    onSearchClick: () -> Unit,
    onStorageClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
    ) {
        // Left: Hamburger Menu Icon
        IconButton(
            onClick = onMenuClick
        ) {
            Icon(
                imageVector = Icons.Default.Menu,
                contentDescription = "Menu",
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(26.dp)
            )
        }

        Spacer(modifier = Modifier.width(6.dp))

        val isWorkerActive = activeAccount?.isCloudflareWorker == true

        // Search Bar Animation States (plays intro only once per app launch for Google Drive)
        val shouldPlayIntro = remember(isWorkerActive) { !isWorkerActive && !SearchHeaderAnimSession.hasPlayedIntro }
        var searchAnimState by remember(isWorkerActive) {
            mutableStateOf(
                if (shouldPlayIntro) SearchAnimState.GOOGLE_DRIVE else SearchAnimState.SEARCH_HINTS
            )
        }
        val searchHints = remember(isWorkerActive, activeAccount?.displayName) {
            if (isWorkerActive) {
                listOf("Search ${activeAccount?.displayName?.ifBlank { "Worker" } ?: "Worker"}")
            } else {
                listOf(
                    "Search in Drive",
                    "Search \"PDFs\"",
                    "Search \"Photos & images\"",
                    "Search \"Documents\"",
                    "Search \"Spreadsheets\""
                )
            }
        }
        var currentHintIndex by remember(isWorkerActive) { mutableStateOf(0) }
        
        LaunchedEffect(shouldPlayIntro, isWorkerActive) {
            if (isWorkerActive || !shouldPlayIntro) {
                searchAnimState = SearchAnimState.SEARCH_HINTS
                currentHintIndex = 0
                return@LaunchedEffect
            }
            SearchHeaderAnimSession.hasPlayedIntro = true
            delay(1200) // 1. Show "Google Drive" initially
            searchAnimState = SearchAnimState.DOTS
            
            delay(1600) // 2. Show bouncing dots for a bit
            searchAnimState = SearchAnimState.SEARCH_HINTS // Shows "Search in Drive"
            
            // 3. Cycle through the hints exactly once
            for (i in 1 until searchHints.size) {
                delay(2500)
                currentHintIndex = i
            }
            
            // 4. Return to the main "Search in Drive" text and stop forever
            delay(2500)
            currentHintIndex = 0
        }

        // Center: Pill-shaped Search Bar
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            shape = RoundedCornerShape(26.dp),
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onSearchClick
                )
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp)
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    if (isWorkerActive) {
                        Text(
                            text = searchHints.first(),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                            fontSize = 16.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else {
                        AnimatedContent(
                            targetState = searchAnimState,
                            transitionSpec = {
                                if (targetState == SearchAnimState.SEARCH_HINTS && initialState == SearchAnimState.DOTS) {
                                    (scaleIn() + fadeIn()) togetherWith (scaleOut() + fadeOut())
                                } else if (targetState == SearchAnimState.DOTS && initialState == SearchAnimState.GOOGLE_DRIVE) {
                                    (scaleIn() + fadeIn()) togetherWith (scaleOut() + fadeOut())
                                } else {
                                    (fadeIn(tween(300))) togetherWith (fadeOut(tween(300)))
                                }
                            },
                            label = "SearchMorphAnimation"
                        ) { state ->
                            when (state) {
                                SearchAnimState.GOOGLE_DRIVE -> {
                                    Text(
                                        text = "Google Drive",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                SearchAnimState.DOTS -> {
                                    BouncingGoogleDots()
                                }
                                SearchAnimState.SEARCH_HINTS -> {
                                    AnimatedContent(
                                        targetState = searchHints[currentHintIndex.coerceIn(0, searchHints.lastIndex)],
                                        transitionSpec = {
                                            (slideInVertically { height -> height } + fadeIn(tween(300)))
                                                .togetherWith(slideOutVertically { height -> -height } + fadeOut(tween(300)))
                                        },
                                        label = "SearchHintAnimation"
                                    ) { targetHint ->
                                        Text(
                                            text = targetHint,
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                                            fontSize = 16.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (isWorkerActive) {
            if (workerLoadedTotalBytes > WORKER_TOP_BAR_MIN_BYTES) {
                Spacer(modifier = Modifier.width(4.dp))
                val workerBadgeText = formatDriveStorageBytes(workerLoadedTotalBytes)
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onProfileClick
                        )
                        .testTag("home_worker_badge"),
                    contentAlignment = Alignment.Center
                ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, Color(0xFFF38020).copy(alpha = 0.5f)),
                    modifier = Modifier.height(28.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 9.dp)
                    ) {
                        Text(
                            text = workerBadgeText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            softWrap = false,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.testTag("home_worker_size_label")
                        )
                        }
                    }
                }
            }
        } else {
            Spacer(modifier = Modifier.width(4.dp))
            // Storage Management Circular Ring + Total GB/TB label
            val storagePercentage = if (storageLimitBytes > 0) {
                (storageUsageBytes.toFloat() / storageLimitBytes.toFloat()).coerceIn(0f, 1f)
            } else 0f
            var animatedStorageTarget by remember { mutableFloatStateOf(0f) }
            LaunchedEffect(storagePercentage) {
                animatedStorageTarget = storagePercentage
            }
            val animatedStoragePercentage by animateFloatAsState(
                targetValue = animatedStorageTarget,
                animationSpec = tween(durationMillis = 800, easing = FastOutSlowInEasing),
                label = "HomeTopStorageGauge"
            )
            val totalQuotaLabel = remember(storageLimitBytes) {
                if (storageLimitBytes > 0L) formatCompactStorageQuota(storageLimitBytes) else "∞"
            }
            val ringColor = when {
                storagePercentage > 0.9f -> MaterialTheme.colorScheme.error
                storagePercentage > 0.7f -> Color(0xFFFBBC05)
                else -> MaterialTheme.colorScheme.primary
            }

            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onStorageClick
                    )
                    .testTag("home_storage_gauge"),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                    modifier = Modifier.height(34.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(start = 4.dp, end = 7.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(26.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            androidx.compose.material3.CircularProgressIndicator(
                                progress = { animatedStoragePercentage },
                                modifier = Modifier.fillMaxSize(),
                                color = ringColor,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                strokeWidth = 2.5.dp,
                                strokeCap = StrokeCap.Round
                            )
                            val percentText = (animatedStoragePercentage * 100f).roundToInt().toString()
                            Text(
                                text = "$percentText%",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        Text(
                            text = totalQuotaLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.testTag("home_storage_total_label")
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.width(6.dp))

        // Right: Profile Avatar (Cloudflare Logo when Worker active)
        val hasGoogleOne = activeAccount != null && !activeAccount.isCloudflareWorker &&
            activeAccount.totalQuotaBytes > (16L * 1024 * 1024 * 1024)
        Surface(
            onClick = onProfileClick,
            shape = CircleShape,
            border = when {
                activeAccount?.isCloudflareWorker == true ->
                    BorderStroke(1.5.dp, Color(0xFFF38020).copy(alpha = 0.75f))
                activeAccount != null && hasGoogleOne -> BorderStroke(3.dp, androidx.compose.ui.graphics.Brush.sweepGradient(
                    colors = listOf(
                        Color(0xFF1A73E8), // Deep Blue
                        Color(0xFFD93025), // Deep Red
                        Color(0xFFF9AB00), // Vibrant Gold
                        Color(0xFF188038), // Deep Green
                        Color(0xFF1A73E8)  // Deep Blue
                    )
                ))
                else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            },
            color = when {
                activeAccount == null -> MaterialTheme.colorScheme.surfaceVariant
                activeAccount.isCloudflareWorker -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.9f)
                else -> MaterialTheme.colorScheme.primaryContainer
            },
            modifier = Modifier
                .size(40.dp)
                .testTag("home_profile_avatar")
        ) {
            val photoUrl = activeAccount?.photoUrl?.let { if (it.startsWith("//")) "https:$it" else it }
            if (activeAccount?.isCloudflareWorker == true) {
                Box(contentAlignment = Alignment.Center) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_cloudflare_logo),
                        contentDescription = if (activeAccount.isAllWorkersMode) {
                            "All Cloudflare Workers profile"
                        } else {
                            "Cloudflare Worker profile"
                        },
                        modifier = Modifier
                            .size(25.dp)
                            .testTag("home_cloudflare_logo")
                    )
                }
            } else if (!photoUrl.isNullOrBlank()) {
                AsyncImage(
                    model = photoUrl,
                    contentDescription = "Account profile",
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(if (hasGoogleOne) 2.dp else 0.dp)
                        .clip(CircleShape),
                    contentScale = ContentScale.Crop
                )
            } else if (activeAccount != null) {
                val initial = activeAccount.displayName.ifBlank { activeAccount.email }.take(1).uppercase()
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = if (initial.isNotBlank()) initial else "?",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontSize = 17.sp
                    )
                }
            } else {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.AccountCircle,
                        contentDescription = "Account profile",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}

/**
 * Google Drive Sort and View Toggle row (matching screenshot):
 * Left: "Name ↑" sort pill button
 * Center: Folder back navigation pill if inside subfolder
 * Right: Connected List / Grid toggle pill buttons
 */
@Composable
fun GoogleDriveSortAndViewToggleRow(
    currentSortOption: SortOption,
    onSortOptionChange: (SortOption) -> Unit,
    isGridView: Boolean,
    onGridViewChange: (Boolean) -> Unit,
    showFullNames: Boolean = false,
    onToggleShowFullNames: (() -> Unit)? = null,
    canNavigateBack: Boolean = false,
    currentFolderName: String? = null,
    onBackClick: (() -> Unit)? = null,
    inlineFilter: FileCategoryFilter? = null,
    onInlineFilterSelected: ((FileCategoryFilter) -> Unit)? = null,
    filterHintTriggerKey: String? = null,
    modifier: Modifier = Modifier
) {
    val studio = LocalStudioDesign.current
    var showSortDropdown by remember { mutableStateOf(false) }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
    ) {
        // Left: "Name ↑" Sort Pill Button
        Box {
            Surface(
                onClick = { showSortDropdown = true },
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.height(34.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 10.dp)
                ) {
                    Text(
                        text = when (currentSortOption) {
                            SortOption.NAME -> "Name"
                            SortOption.DATE_MODIFIED -> "Date"
                            SortOption.SIZE -> "Size"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Default.ArrowUpward,
                        contentDescription = "Sort",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }

            DropdownMenu(
                expanded = showSortDropdown,
                onDismissRequest = { showSortDropdown = false }
            ) {
                SortOption.values().forEach { option ->
                    DropdownMenuItem(
                        text = { Text(option.label) },
                        trailingIcon = {
                            if (currentSortOption == option) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        },
                        onClick = {
                            onSortOptionChange(option)
                            showSortDropdown = false
                        }
                    )
                }
            }
        }

        // Center: If inside subfolder, show back navigation and current folder name
        if (canNavigateBack && !currentFolderName.isNullOrBlank() && onBackClick != null) {
            Surface(
                onClick = onBackClick,
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                modifier = Modifier.height(34.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Navigate back",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = currentFolderName,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 140.dp)
                    )
                }
            }
        } else if (inlineFilter != null && onInlineFilterSelected != null) {
            val filters = listOf(
                FileCategoryFilter.ALL to Icons.Default.Tune,
                FileCategoryFilter.FOLDERS to studio.folderIcon,
                FileCategoryFilter.VIDEOS to studio.videoIcon,
                FileCategoryFilter.PDFS to studio.pdfIcon,
                FileCategoryFilter.IMAGES to studio.imageIcon,
                FileCategoryFilter.DOCS to studio.docIcon,
                FileCategoryFilter.ARCHIVES to studio.archiveIcon
            )
            val filterRowState = rememberLazyListState()
            val resolvedHintKey = filterHintTriggerKey ?: currentFolderName ?: "subfolder"
            LaunchedEffect(resolvedHintKey) {
                FolderFilterHintSession.hasPlayedSlideHint = true
                try {
                    filterRowState.scrollToItem(0)
                    delay(240)
                    filterRowState.animateScrollBy(
                        value = 140f,
                        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing)
                    )
                    delay(150)
                    filterRowState.animateScrollBy(
                        value = -140f,
                        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing)
                    )
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Throwable) {
                    // Safe fallback if row unmounts or has zero overflow
                }
            }
            LazyRow(
                state = filterRowState,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically,
                contentPadding = PaddingValues(horizontal = 2.dp),
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 6.dp)
                    .testTag("inline_folder_filter_row")
            ) {
                items(filters, key = { it.first.name }) { (filter, icon) ->
                    val isSelected = inlineFilter == filter
                    Surface(
                        onClick = { onInlineFilterSelected(filter) },
                        shape = RoundedCornerShape(studio.cardCornerRadius + 2.dp),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            studio.unselectedCardColor
                        },
                        border = BorderStroke(
                            width = if (isSelected) 1.2.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else studio.cardBorderColor
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(width = 36.dp, height = 34.dp)
                            .testTag("inline_folder_filter_${filter.name}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = icon,
                                contentDescription = filter.label,
                                tint = if (isSelected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        } else {
            Spacer(modifier = Modifier.weight(1f))
        }

        // Right: Full-name wrap toggle + View Toggle (List vs Grid) connected pill buttons
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (onToggleShowFullNames != null) {
                Surface(
                    onClick = onToggleShowFullNames,
                    shape = RoundedCornerShape(16.dp),
                    color = if (showFullNames) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .height(34.dp)
                        .width(38.dp)
                        .testTag("btn_toggle_full_names")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (showFullNames) Icons.Default.WrapText else Icons.Default.ShortText,
                            contentDescription = if (showFullNames) "Show compact names" else "Show full names",
                            tint = if (showFullNames) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
            Surface(
                onClick = { onGridViewChange(false) },
                shape = RoundedCornerShape(topStart = 16.dp, bottomStart = 16.dp, topEnd = 4.dp, bottomEnd = 4.dp),
                color = if (!isGridView) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                },
                modifier = Modifier
                    .height(34.dp)
                    .width(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.FormatListBulleted,
                        contentDescription = "List view",
                        tint = if (!isGridView) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(17.dp)
                    )
                }
            }

            Surface(
                onClick = { onGridViewChange(true) },
                shape = RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp, topEnd = 16.dp, bottomEnd = 16.dp),
                color = if (isGridView) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                },
                modifier = Modifier
                    .height(34.dp)
                    .width(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.GridView,
                        contentDescription = "Grid view",
                        tint = if (isGridView) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
            }
        }
    }
}

/**
 * Clean Shared Drives root bar: left Hidden Shared Drives card toggle + right wrap-names & List/Grid toggles.
 */
@Composable
fun GoogleDriveSharedDrivesActionRow(
    isGridView: Boolean,
    onGridViewChange: (Boolean) -> Unit,
    showHiddenSharedDrives: Boolean,
    onToggleHiddenSharedDrives: (Boolean) -> Unit,
    showFullNames: Boolean = false,
    onToggleShowFullNames: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val studio = LocalStudioDesign.current

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
    ) {
        Surface(
            onClick = { onToggleHiddenSharedDrives(!showHiddenSharedDrives) },
            shape = RoundedCornerShape(studio.cardCornerRadius + 2.dp),
            color = if (showHiddenSharedDrives) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                studio.unselectedCardColor
            },
            border = BorderStroke(
                width = if (showHiddenSharedDrives) 1.2.dp else 1.dp,
                color = if (showHiddenSharedDrives) MaterialTheme.colorScheme.primary else studio.cardBorderColor
            ),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .height(36.dp)
                .testTag(if (showHiddenSharedDrives) "hidden_shared_drives_badge" else "shared_drives_hidden_toggle")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 12.dp)
            ) {
                Icon(
                    imageVector = if (showHiddenSharedDrives) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                    contentDescription = if (showHiddenSharedDrives) "Show active shared drives" else "View hidden shared drives",
                    tint = if (showHiddenSharedDrives) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (showHiddenSharedDrives) "Hidden drives" else "Hidden",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (showHiddenSharedDrives) FontWeight.Bold else FontWeight.SemiBold,
                    color = if (showHiddenSharedDrives) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                )
                if (showHiddenSharedDrives) {
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Exit hidden drives",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (onToggleShowFullNames != null) {
                Surface(
                    onClick = onToggleShowFullNames,
                    shape = RoundedCornerShape(18.dp),
                    color = if (showFullNames) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .height(36.dp)
                        .width(40.dp)
                        .testTag("shared_drives_full_names_btn")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (showFullNames) Icons.Default.WrapText else Icons.Default.ShortText,
                            contentDescription = if (showFullNames) "Show compact names" else "Show full names",
                            tint = if (showFullNames) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Surface(
                    onClick = { onGridViewChange(false) },
                    shape = RoundedCornerShape(topStart = 18.dp, bottomStart = 18.dp, topEnd = 4.dp, bottomEnd = 4.dp),
                    color = if (!isGridView) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .height(36.dp)
                        .width(40.dp)
                        .testTag("shared_drives_list_view_btn")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.FormatListBulleted,
                            contentDescription = "List view",
                            tint = if (!isGridView) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Surface(
                    onClick = { onGridViewChange(true) },
                    shape = RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp, topEnd = 18.dp, bottomEnd = 18.dp),
                    color = if (isGridView) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .height(36.dp)
                        .width(40.dp)
                        .testTag("shared_drives_grid_view_btn")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.GridView,
                            contentDescription = "Grid view",
                            tint = if (isGridView) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * 1. Google Drive style Floating Search & Profile Capsule (kept for compatibility)
 */
@Composable
fun GoogleDriveSearchCapsule(
    activeAccount: DriveAccount?,
    onProfileClick: () -> Unit,
    onSearchClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    GoogleDriveTopHeader(
        activeAccount = activeAccount,
        onMenuClick = onProfileClick,
        onProfileClick = onProfileClick,
        onSearchClick = onSearchClick,
        modifier = modifier
    )
}

/**
 * 2. Quick Filter Chips Bar
 */
@Composable
fun QuickFilterChipsRow(
    activeFilter: FileCategoryFilter,
    onFilterSelected: (FileCategoryFilter) -> Unit,
    modifier: Modifier = Modifier
) {
    val studio = LocalStudioDesign.current
    val filters = listOf(
        FileCategoryFilter.ALL to Icons.Default.Tune,
        FileCategoryFilter.FOLDERS to studio.folderIcon,
        FileCategoryFilter.VIDEOS to studio.videoIcon,
        FileCategoryFilter.PDFS to studio.pdfIcon,
        FileCategoryFilter.IMAGES to studio.imageIcon,
        FileCategoryFilter.DOCS to studio.docIcon,
        FileCategoryFilter.ARCHIVES to studio.archiveIcon
    )
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        items(filters, key = { it.first.name }) { (filter, icon) ->
            val isSelected = activeFilter == filter
            FilterChip(
                selected = isSelected,
                onClick = { onFilterSelected(filter) },
                label = {
                    Text(
                        text = filter.label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = if (isSelected) Icons.Default.Check else icon,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                shape = RoundedCornerShape(studio.cardCornerRadius + 2.dp),
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    containerColor = studio.unselectedCardColor
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = isSelected,
                    borderColor = studio.cardBorderColor,
                    selectedBorderColor = MaterialTheme.colorScheme.primary
                )
            )
        }
    }
}

data class SharedDriveSummaryChipData(
    val drivesCount: Int,
    val orgCount: Int,
    val totalUsedBytes: Long,
    val totalQuotaBytes: Long,
    val orgNames: List<String>
) {
    val totalFreeBytes: Long
        get() = (totalQuotaBytes - totalUsedBytes).coerceAtLeast(0L)

    val usageProgress: Float
        get() = if (totalQuotaBytes > 0L) {
            (totalUsedBytes.toFloat() / totalQuotaBytes.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }

    companion object {
        fun fromItems(items: List<DriveItem>): SharedDriveSummaryChipData {
            val roots = items.filter { it.isSharedDriveRoot || it.isFolder }
            val distinctOrgs = roots
                .mapNotNull { it.sharedDriveOrgName?.trim()?.takeIf { s -> s.isNotEmpty() } }
                .distinctBy { it.lowercase() }
            val usedSum = roots.sumOf { it.sharedDriveTotalSizeBytes.coerceAtLeast(0L) }
            val quotaSum = roots.sumOf { it.sharedDriveQuotaBytes.coerceAtLeast(0L) }
            return SharedDriveSummaryChipData(
                drivesCount = roots.size,
                orgCount = distinctOrgs.size,
                totalUsedBytes = usedSum,
                totalQuotaBytes = quotaSum,
                orgNames = distinctOrgs
            )
        }
    }
}

/**
 * Compact Shared Drives storage summary card showing total drives, Free & Total GB/TB,
 * and a rounded progress bar.
 */
@Composable
fun SharedDriveSummaryChipsRow(
    summary: SharedDriveSummaryChipData,
    showHiddenSharedDrives: Boolean,
    modifier: Modifier = Modifier
) {
    val studio = LocalStudioDesign.current
    val progressColor = when {
        summary.usageProgress >= 0.90f -> MaterialTheme.colorScheme.error
        summary.usageProgress >= 0.75f -> Color(0xFFF59E0B)
        else -> MaterialTheme.colorScheme.primary
    }
    val drivesLabel = if (showHiddenSharedDrives) {
        "${summary.drivesCount} Hidden ${if (summary.drivesCount == 1) "Drive" else "Drives"}"
    } else {
        "${summary.drivesCount} ${if (summary.drivesCount == 1) "Shared Drive" else "Shared Drives"}"
    }
    val storageLabel = when {
        summary.totalQuotaBytes > 0L ->
            "${formatDriveStorageBytes(summary.totalFreeBytes)} free / ${formatDriveStorageBytes(summary.totalQuotaBytes)}"
        summary.totalUsedBytes > 0L ->
            "${formatDriveStorageBytes(summary.totalUsedBytes)} used"
        else ->
            "Unlimited / calculating"
    }

    Surface(
        shape = RoundedCornerShape(studio.cardCornerRadius + 2.dp),
        color = studio.unselectedCardColor,
        border = BorderStroke(1.dp, studio.cardBorderColor),
        modifier = modifier
            .fillMaxWidth()
            .testTag("shared_drives_summary_row")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (showHiddenSharedDrives) Icons.Default.VisibilityOff else studio.sharedDriveIcon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = drivesLabel,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                }

                Text(
                    text = storageLabel,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("shared_drives_storage_text")
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            LinearProgressIndicator(
                progress = { summary.usageProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape)
                    .testTag("shared_drives_storage_progress"),
                color = progressColor,
                trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                strokeCap = StrokeCap.Round
            )
        }
    }
}

/**
 * 3. Drive Storage Visual Indicator (Storage Quota Bar)
 */
@Composable
fun DriveStorageQuotaBar(
    account: DriveAccount,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val studio = LocalStudioDesign.current
    val usedRatio = account.usedPercentage
    val barColor = when {
        usedRatio >= 0.90f -> MaterialTheme.colorScheme.error
        usedRatio >= 0.75f -> Color(0xFFFB8C00) // Amber Warning
        else -> MaterialTheme.colorScheme.primary
    }

    Surface(
        color = studio.unselectedCardColor,
        shape = RoundedCornerShape(studio.cardCornerRadius),
        border = BorderStroke(1.dp, studio.cardBorderColor),
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.CloudQueue,
                        contentDescription = null,
                        tint = barColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = account.formattedQuota,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Text(
                    text = "${(usedRatio * 100).toInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = barColor
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            LinearProgressIndicator(
                progress = { usedRatio },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = barColor,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
        }
    }
}

/**
 * Official Google Drive Subfolder TopBar matching screenshot:
 * Left: Back Arrow (<-)
 * Center: Folder Name (e.g. "AnimeToki 4")
 * Right: Search icon, 3-dots More menu icon
 * (No Gemini icon, as user requested)
 */
const val WORKER_TOP_BAR_MIN_BYTES = 100L * 1024L // 100 KB

@Composable
fun GoogleDriveSubfolderTopBar(
    folderName: String,
    onBackClick: () -> Unit,
    searchQuery: String = "",
    onSearchQueryChange: (String) -> Unit = {},
    onMoreOptionsClick: () -> Unit = {},
    isWorkerActive: Boolean = false,
    workerLoadedTotalBytes: Long = 0L,
    modifier: Modifier = Modifier
) {
    var isSearchActive by remember(folderName) { mutableStateOf(searchQuery.isNotEmpty()) }
    val searchFocusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    var userActivatedSearch by remember(folderName) { mutableStateOf(false) }

    LaunchedEffect(searchQuery) {
        if (searchQuery.isNotEmpty() && !isSearchActive) {
            isSearchActive = true
        }
    }

    LaunchedEffect(isSearchActive, userActivatedSearch) {
        if (isSearchActive && userActivatedSearch) {
            delay(120)
            runCatching { searchFocusRequester.requestFocus() }
            keyboardController?.show()
            userActivatedSearch = false
        }
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp)
    ) {
        // Back Button
        IconButton(
            onClick = {
                if (isSearchActive) {
                    isSearchActive = false
                    onSearchQueryChange("")
                } else {
                    onBackClick()
                }
            },
            modifier = Modifier.testTag("btn_subfolder_back")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Navigate back",
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(24.dp)
            )
        }

        if (isSearchActive) {
            // Pill search input with vertically centered BasicTextField to prevent descender clipping
            var isFocused by remember { mutableStateOf(false) }
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                border = if (isFocused) {
                    BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary)
                } else {
                    BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                },
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 44.dp)
                    .padding(end = 4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 2.dp, top = 2.dp, bottom = 2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        contentAlignment = Alignment.CenterStart,
                        modifier = Modifier
                            .weight(1f)
                            .padding(vertical = 8.dp)
                    ) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = "Search in $folderName",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = onSearchQueryChange,
                            singleLine = true,
                            textStyle = TextStyle(
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSize = 15.sp,
                                lineHeight = 20.sp,
                                fontWeight = FontWeight.Normal
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(searchFocusRequester)
                                .onFocusChanged { isFocused = it.isFocused }
                                .testTag("subfolder_search_input")
                        )
                    }
                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { onSearchQueryChange("") }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Clear,
                                contentDescription = "Clear search",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.width(12.dp))
                    }
                }
            }
        } else {
            val showSubfolderWorkerBadge = isWorkerActive && workerLoadedTotalBytes > WORKER_TOP_BAR_MIN_BYTES
            // Folder Title (matching screenshot: AnimeToki 4)
            Text(
                text = folderName,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                fontSize = if (showSubfolderWorkerBadge) 18.sp else 20.sp,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 4.dp)
            )

            // Right Actions:
            // 1. Search Icon
            IconButton(
                onClick = {
                    userActivatedSearch = true
                    isSearchActive = true
                },
                modifier = Modifier.testTag("btn_subfolder_search")
            ) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = "Search in folder",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
            }

            // 2. 3-dots More Menu Icon (Overflow)
            IconButton(
                onClick = onMoreOptionsClick,
                modifier = Modifier.testTag("btn_subfolder_more")
            ) {
                Icon(
                    imageVector = Icons.Default.MoreVert,
                    contentDescription = "More options",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
            }

            if (isWorkerActive && workerLoadedTotalBytes > WORKER_TOP_BAR_MIN_BYTES) {
                val workerFolderSizeLabel = formatDriveStorageBytes(workerLoadedTotalBytes)
                Box(
                    modifier = Modifier
                        .padding(end = 6.dp)
                        .testTag("subfolder_worker_badge"),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, Color(0xFFF38020).copy(alpha = 0.5f)),
                        modifier = Modifier.height(28.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        ) {
                            Text(
                                text = workerFolderSizeLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                softWrap = false,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.testTag("subfolder_worker_size_label")
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Google Drive style Account Switcher Dialog (matching official Google Drive UI)
 */
@Composable
fun DriveAccountSwitcherDialog(
    activeAccount: DriveAccount?,
    allAccounts: List<DriveAccount>,
    onSelectAccount: (DriveAccount) -> Unit,
    onManageAccountsClick: () -> Unit,
    onAddAccountClick: () -> Unit = onManageAccountsClick,
    onAddWorkerClick: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var isAccountsExpanded by remember { mutableStateOf(true) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.52f))
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() }
                ) { onDismiss() }
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            StudioAnimatedDialogContent(initialScale = 0.92f) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(
                            indication = null,
                            interactionSource = remember { MutableInteractionSource() }
                        ) { /* prevent dismiss when clicking dialog body */ }
                ) {
                    // Top Close 'X' Button
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 6.dp),
                        horizontalArrangement = Arrangement.End
                    ) {
                        IconButton(
                            onClick = onDismiss
                        ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                // Scrollable container for Google Account cards
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // 1. Main Accounts Card (Active Account + Other Connected Accounts)
                    Card(
                        shape = RoundedCornerShape(26.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        border = BorderStroke(1.dp, Color(0xFFC4C7C5)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            // Active Account Header
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, end = 12.dp, top = 16.dp, bottom = 14.dp)
                            ) {
                                if (activeAccount != null) {
                                    val isActiveWorker = activeAccount.isCloudflareWorker
                                    val activeHasGoogleOne = !isActiveWorker && activeAccount.totalQuotaBytes > (16L * 1024 * 1024 * 1024)
                                    // Avatar with Pro gradient ring or Google Blue ring
                                    Box(
                                        modifier = Modifier.size(58.dp)
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            border = when {
                                                isActiveWorker -> BorderStroke(2.dp, Color(0xFFF38020))
                                                activeHasGoogleOne -> BorderStroke(3.dp, androidx.compose.ui.graphics.Brush.sweepGradient(
                                                    colors = listOf(
                                                        Color(0xFF1A73E8),
                                                        Color(0xFFD93025),
                                                        Color(0xFFF9AB00),
                                                        Color(0xFF188038),
                                                        Color(0xFF1A73E8)
                                                    )
                                                ))
                                                else -> BorderStroke(2.5.dp, Color(0xFF1A73E8))
                                            },
                                            color = if (isActiveWorker) MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.9f) else MaterialTheme.colorScheme.primaryContainer,
                                            modifier = Modifier.fillMaxSize()
                                        ) {
                                            val photo = activeAccount.photoUrl?.let { if (it.startsWith("//")) "https:$it" else it }
                                            if (isActiveWorker) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Image(
                                                        painter = painterResource(id = R.drawable.ic_cloudflare_logo),
                                                        contentDescription = "Cloudflare Worker",
                                                        modifier = Modifier.size(34.dp)
                                                    )
                                                }
                                            } else if (!photo.isNullOrBlank()) {
                                                AsyncImage(
                                                    model = photo,
                                                    contentDescription = "Profile picture",
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .padding(if (activeHasGoogleOne) 3.dp else 1.dp)
                                                        .clip(CircleShape),
                                                    contentScale = ContentScale.Crop
                                                )
                                            } else {
                                                val initial = activeAccount.displayName.ifBlank { activeAccount.email }.take(1).uppercase()
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(
                                                        text = if (initial.isNotBlank()) initial else "?",
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 24.sp,
                                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(14.dp))

                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = activeAccount.displayName.ifBlank {
                                                    if (isActiveWorker) "Cloudflare Worker" else "Google Drive Account"
                                                },
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 16.5.sp,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )

                                            Spacer(modifier = Modifier.width(8.dp))

                                            // Active Account Indicator Badge
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = if (isActiveWorker) MaterialTheme.colorScheme.tertiaryContainer else Color(0xFFE8F0FE),
                                                border = BorderStroke(
                                                    1.dp,
                                                    if (isActiveWorker) Color(0xFFF38020).copy(alpha = 0.55f) else Color(0xFFAECBFA)
                                                )
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Check,
                                                        contentDescription = "Active account",
                                                        tint = if (isActiveWorker) MaterialTheme.colorScheme.onTertiaryContainer else Color(0xFF1967D2),
                                                        modifier = Modifier.size(12.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(3.dp))
                                                    Text(
                                                        text = when {
                                                            activeAccount.isAllWorkersMode -> "All CF"
                                                            isActiveWorker -> "CF Worker"
                                                            else -> "Active"
                                                        },
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 11.sp,
                                                        maxLines = 1,
                                                        softWrap = false,
                                                        color = if (isActiveWorker) MaterialTheme.colorScheme.onTertiaryContainer else Color(0xFF1967D2)
                                                    )
                                                }
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(2.dp))

                                        Text(
                                            text = when {
                                                activeAccount.isAllWorkersMode -> activeAccount.formattedQuota
                                                isActiveWorker -> "${activeAccount.workerHostLabel} · Root ${activeAccount.workerRootPrefix}"
                                                else -> activeAccount.email
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            fontSize = 13.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                } else {
                                    // When No Account is connected
                                    Surface(
                                        shape = CircleShape,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier.size(54.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Default.AccountCircle,
                                                contentDescription = "No account",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(36.dp)
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(14.dp))

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "No Account Connected",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 17.sp,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = "Sign in or add a Cloudflare Worker",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontSize = 13.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                // Expand / Collapse toggle chevron (only when accounts exist)
                                if (allAccounts.isNotEmpty()) {
                                    Surface(
                                        onClick = { isAccountsExpanded = !isAccountsExpanded },
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .size(34.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = if (isAccountsExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                                contentDescription = "Toggle accounts",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            // Expandable other accounts
                            AnimatedVisibility(visible = isAccountsExpanded) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    val workerAccounts = remember(allAccounts) {
                                        allAccounts.filter { it.isCloudflareWorker }
                                    }
                                    val filteredAccounts = remember(allAccounts, activeAccount?.id) {
                                        allAccounts.filter { it.id != activeAccount?.id }
                                    }
                                    val otherAccounts = remember(workerAccounts, filteredAccounts, activeAccount?.isAllWorkersMode) {
                                        if (workerAccounts.size >= 2 && activeAccount?.isAllWorkersMode != true) {
                                            listOf(DriveAccount.allWorkersVirtual(workerAccounts)) + filteredAccounts
                                        } else {
                                            filteredAccounts
                                        }
                                    }
                                    if (otherAccounts.isNotEmpty()) {
                                        HorizontalDivider(
                                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                                            thickness = 0.8.dp
                                        )
                                    }

                                    otherAccounts.forEachIndexed { index, account ->
                                        val isWorker = account.isCloudflareWorker
                                        val hasGoogleOne = !isWorker && account.totalQuotaBytes > (16L * 1024 * 1024 * 1024)
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    onSelectAccount(account)
                                                    onDismiss() // Close popup instantly on account switch!
                                                }
                                                .padding(horizontal = 16.dp, vertical = 12.dp)
                                                .testTag(if (account.isAllWorkersMode) "switcher_all_workers_item" else "switcher_account_${account.id}")
                                        ) {
                                            Box(
                                                modifier = Modifier.size(42.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Surface(
                                                    shape = CircleShape,
                                                    border = when {
                                                        isWorker -> BorderStroke(1.dp, Color(0xFFF38020).copy(alpha = 0.55f))
                                                        hasGoogleOne -> BorderStroke(3.dp, androidx.compose.ui.graphics.Brush.sweepGradient(
                                                            colors = listOf(
                                                                Color(0xFF1A73E8),
                                                                Color(0xFFD93025),
                                                                Color(0xFFF9AB00),
                                                                Color(0xFF188038),
                                                                Color(0xFF1A73E8)
                                                            )
                                                        ))
                                                        else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                                    },
                                                    color = if (isWorker) MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.9f) else MaterialTheme.colorScheme.surfaceVariant,
                                                    modifier = Modifier.size(if (hasGoogleOne) 42.dp else 38.dp)
                                                ) {
                                                    val photo = account.photoUrl?.let { if (it.startsWith("//")) "https:$it" else it }
                                                    if (isWorker) {
                                                        Box(contentAlignment = Alignment.Center) {
                                                            Image(
                                                                painter = painterResource(id = R.drawable.ic_cloudflare_logo),
                                                                contentDescription = null,
                                                                modifier = Modifier.size(22.dp)
                                                            )
                                                        }
                                                    } else if (!photo.isNullOrBlank()) {
                                                        AsyncImage(
                                                            model = photo,
                                                            contentDescription = null,
                                                            modifier = Modifier
                                                                .fillMaxSize()
                                                                .padding(if (hasGoogleOne) 2.dp else 0.dp)
                                                                .clip(CircleShape),
                                                            contentScale = ContentScale.Crop
                                                        )
                                                    } else {
                                                        Box(contentAlignment = Alignment.Center) {
                                                            Text(
                                                                text = account.displayName.take(1).uppercase(),
                                                                fontWeight = FontWeight.Bold,
                                                                fontSize = 16.sp,
                                                                color = MaterialTheme.colorScheme.primary
                                                            )
                                                        }
                                                    }
                                                }
                                            }

                                            Spacer(modifier = Modifier.width(14.dp))

                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Text(
                                                        text = account.displayName,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f, fill = false)
                                                    )
                                                    if (isWorker) {
                                                        Surface(
                                                            shape = RoundedCornerShape(6.dp),
                                                            color = MaterialTheme.colorScheme.tertiaryContainer
                                                        ) {
                                                            Text(
                                                                text = if (account.isAllWorkersMode) "ALL" else "CF",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                fontWeight = FontWeight.Bold,
                                                                fontSize = 10.sp,
                                                                maxLines = 1,
                                                                softWrap = false,
                                                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                                Text(
                                                    text = when {
                                                        account.isAllWorkersMode -> account.formattedQuota
                                                        isWorker -> "${account.workerHostLabel} · Root ${account.workerRootPrefix}"
                                                        else -> account.email
                                                    },
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }

                                        if (index < otherAccounts.size - 1) {
                                            HorizontalDivider(
                                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f),
                                                thickness = 0.6.dp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 2. Separate Card for Add Account & Manage Accounts Actions
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        border = BorderStroke(1.dp, Color(0xFFC4C7C5)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            // "+ Add another Google account" Row
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onAddAccountClick()
                                    }
                                    .padding(horizontal = 16.dp, vertical = 14.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Add,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(14.dp))

                                Text(
                                    text = if (activeAccount != null) "Add another Google account" else "Sign in / Add Google Account",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 15.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            if (onAddWorkerClick != null) {
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f),
                                    thickness = 0.6.dp
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            onDismiss()
                                            onAddWorkerClick()
                                        }
                                        .padding(horizontal = 16.dp, vertical = 14.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f),
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Default.Public,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                                modifier = Modifier.size(19.dp)
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(14.dp))

                                    Text(
                                        text = "Add / Manage Cloudflare Workers",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 15.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }

                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f),
                                thickness = 0.6.dp
                            )

                            // "Manage accounts on this device" Row
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onDismiss()
                                        onManageAccountsClick()
                                    }
                                    .padding(horizontal = 16.dp, vertical = 14.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.ManageAccounts,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(14.dp))

                                Text(
                                    text = "Manage accounts on this device",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 15.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    // 3. Manage your Google Account Pill Button (only for Google OAuth accounts)
                    if (activeAccount != null && !activeAccount.isCloudflareWorker) {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = MaterialTheme.colorScheme.surface,
                            shadowElevation = 2.dp,
                            border = BorderStroke(1.5.dp, Color(0xFF747775)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .clickable {
                                    try {
                                        val email = activeAccount.email
                                        val url = if (email.isNotEmpty()) {
                                            "https://myaccount.google.com/?authuser=$email"
                                        } else {
                                            "https://myaccount.google.com"
                                        }
                                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                                        context.startActivity(intent)
                                    } catch (e: Exception) {
                                        Toast.makeText(context, "Could not open Google Account page", Toast.LENGTH_SHORT).show()
                                    }
                                }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 16.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.ic_google_logo),
                                    contentDescription = "Google Logo",
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Manage your Google Account",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 14.5.sp,
                                    color = MaterialTheme.colorScheme.onSurface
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

/**
 * Clone From Google Drive Link / ID Dialog
 */
@Composable
fun CloneFromLinkDialog(
    onConfirm: (urlOrId: String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var inputUrl by remember { mutableStateOf("") }
    var isChecking by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    LaunchedEffect(Unit) {
        delay(150)
        focusRequester.requestFocus()
        keyboardController?.show()
    }

    AnimatedStudioDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(text = "Clone from Link or ID", fontWeight = FontWeight.Bold)
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Paste any Google Drive file or folder URL (or ID) to clone it directly to your Drive:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = inputUrl,
                    onValueChange = { inputUrl = it },
                    placeholder = { Text("https://drive.google.com/...") },
                    label = { Text("Drive URL or ID") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            if (inputUrl.isNotBlank()) {
                                onConfirm(inputUrl.trim())
                            }
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = {
                            val clipManager = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            val clip = clipManager?.primaryClip?.getItemAt(0)?.text?.toString()
                            if (!clip.isNullOrBlank()) {
                                inputUrl = clip.trim()
                            } else {
                                Toast.makeText(context, "Clipboard is empty", Toast.LENGTH_SHORT).show()
                            }
                        }
                    ) {
                        Text("Paste from Clipboard")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (inputUrl.isNotBlank()) {
                        onConfirm(inputUrl.trim())
                    }
                },
                enabled = inputUrl.isNotBlank() && !isChecking
            ) {
                Text("Continue to Clone")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

/**
 * Google Drive Left-Side Navigation Drawer (ModalDrawerSheet)
 * Menu Items: Theme, Recycle Bin, Storage Manage, Accounts, Clone Tasks
 */
@Composable
fun GoogleDriveLeftDrawerContent(
    activeAccount: DriveAccount?,
    onRecentClick: () -> Unit,
    onHistoryClick: () -> Unit = {},
    onStarredClick: () -> Unit = {},
    onUploadsClick: () -> Unit = {},
    activeUploadsCount: Int = 0,
    onRecycleBinClick: () -> Unit,
    onStorageManageClick: () -> Unit,
    onThemeClick: () -> Unit = {},
    onCloseDrawer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val studio = com.animesh.anix.drive.ui.theme.LocalStudioDesign.current
    val isAmoledActive = studio.isDark && studio.isAmoled
    ModalDrawerSheet(
        drawerContainerColor = if (isAmoledActive) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.surface,
        drawerContentColor = MaterialTheme.colorScheme.onSurface,
        drawerTonalElevation = if (isAmoledActive) 0.dp else 1.dp,
        windowInsets = WindowInsets(0, 0, 0, 0),
        modifier = modifier
            .widthIn(max = 320.dp)
            .fillMaxHeight()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(vertical = 12.dp)
        ) {
            // Header: Brand & Active Account Info
            val isDrawerWorker = activeAccount?.isCloudflareWorker == true
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isDrawerWorker) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_cloudflare_logo),
                            contentDescription = "Cloudflare Worker",
                            modifier = Modifier.size(24.dp)
                        )
                    } else {
                        Image(
                            painter = painterResource(id = R.drawable.ic_google_logo),
                            contentDescription = "Drive Logo",
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = if (isDrawerWorker) "Cloudflare Index" else "Google Drive",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Active Account Card in Drawer
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            border = when {
                                isDrawerWorker -> BorderStroke(1.5.dp, Color(0xFFF38020).copy(alpha = 0.75f))
                                activeAccount != null -> BorderStroke(1.5.dp, Color(0xFF1A73E8))
                                else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            },
                            color = when {
                                isDrawerWorker -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.9f)
                                activeAccount != null -> MaterialTheme.colorScheme.primaryContainer
                                else -> MaterialTheme.colorScheme.surfaceVariant
                            },
                            modifier = Modifier.size(42.dp)
                        ) {
                            val photo = activeAccount?.photoUrl?.let { if (it.startsWith("//")) "https:$it" else it }
                            if (isDrawerWorker) {
                                Box(contentAlignment = Alignment.Center) {
                                    Image(
                                        painter = painterResource(id = R.drawable.ic_cloudflare_logo),
                                        contentDescription = "Cloudflare Worker",
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            } else if (!photo.isNullOrBlank()) {
                                AsyncImage(
                                    model = photo,
                                    contentDescription = null,
                                    modifier = Modifier.fillMaxSize().clip(CircleShape),
                                    contentScale = ContentScale.Crop
                                )
                            } else if (activeAccount != null) {
                                val initial = activeAccount.displayName.ifBlank { activeAccount.email }.take(1).uppercase()
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = if (initial.isNotBlank()) initial else "?",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 17.sp,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            } else {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.AccountCircle,
                                        contentDescription = "No account",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = activeAccount?.displayName ?: "No Account",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isDrawerWorker && activeAccount != null) {
                                    "${activeAccount.workerHostLabel} · Root ${activeAccount.workerRootPrefix}"
                                } else {
                                    activeAccount?.email ?: "Tap to connect"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                modifier = Modifier.padding(vertical = 8.dp)
            )

            if (!isDrawerWorker) {
                // 1. Recent (Google Drive Recent Activity)
                NavigationDrawerItem(
                    label = { Text("Recent", fontWeight = FontWeight.Medium) },
                    icon = {
                        Icon(
                            imageVector = Icons.Default.Schedule,
                            contentDescription = "Recent",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    selected = false,
                    onClick = {
                        onCloseDrawer()
                        onRecentClick()
                    },
                    modifier = Modifier
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                        .testTag("drawer_recent")
                )

                // 2. Starred
                NavigationDrawerItem(
                    label = { Text("Starred", fontWeight = FontWeight.Medium) },
                    icon = {
                        Icon(
                            imageVector = Icons.Default.StarBorder,
                            contentDescription = "Starred",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    selected = false,
                    onClick = {
                        onCloseDrawer()
                        onStarredClick()
                    },
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp).testTag("drawer_starred")
                )

                // 3. Uploads
                NavigationDrawerItem(
                    label = {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Uploads", fontWeight = FontWeight.Medium)
                            if (activeUploadsCount > 0) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(end = 4.dp)
                                ) {
                                    Text(
                                        text = "$activeUploadsCount",
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    },
                    icon = {
                        Icon(
                            imageVector = Icons.Default.CloudUpload,
                            contentDescription = "Uploads",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    selected = false,
                    onClick = {
                        onCloseDrawer()
                        onUploadsClick()
                    },
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp).testTag("drawer_uploads")
                )

                // 4. Recycle Bin (Trash)
                NavigationDrawerItem(
                    label = { Text("Recycle bin", fontWeight = FontWeight.Medium) },
                    icon = {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "Recycle bin",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    selected = false,
                    onClick = {
                        onCloseDrawer()
                        onRecycleBinClick()
                    },
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )
            }

            // Theme
            val currentThemeMode by com.animesh.anix.drive.ui.theme.ThemeManager.themeMode.collectAsState()
            val currentAppearanceMode by com.animesh.anix.drive.ui.theme.ThemeManager.appearanceMode.collectAsState()
            val isAmoledBlack by com.animesh.anix.drive.ui.theme.ThemeManager.isAmoledBlack.collectAsState()
            val systemDarkDrawer = isSystemInDarkTheme()
            val activeThemeLabel = remember(currentThemeMode, currentAppearanceMode, isAmoledBlack, systemDarkDrawer) {
                ThemeManager.summaryLabel(systemDarkDrawer)
            }
            NavigationDrawerItem(
                label = { Text("Theme ($activeThemeLabel)", fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                icon = {
                    Icon(
                        imageVector = Icons.Default.Palette,
                        contentDescription = "Theme",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                selected = false,
                onClick = {
                    onCloseDrawer()
                    onThemeClick()
                },
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
            )

            // Spacer to push Storage section to the bottom
            Spacer(modifier = Modifier.weight(1f))

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                modifier = Modifier.padding(vertical = 4.dp)
            )

            // Storage / Worker Footer at bottom of Drawer
            if (activeAccount != null && isDrawerWorker) {
                Surface(
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.35f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (activeAccount.hasWorkerAdminKey) Icons.Default.Lock else Icons.Default.Public,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (activeAccount.isAllWorkersMode) "All Workers (Merged)" else "Cloudflare Worker Source",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (activeAccount.isAllWorkersMode) {
                                activeAccount.formattedQuota
                            } else {
                                "${activeAccount.workerHostLabel} · Root ${activeAccount.workerRootPrefix}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (activeAccount.hasWorkerAdminKey) "Admin key configured · Protected folders unlocked" else "Auto session cookie active",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }
            } else if (activeAccount != null) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .clickable {
                            onCloseDrawer()
                            onStorageManageClick()
                        }
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.CloudQueue,
                                    contentDescription = "Storage",
                                    tint = Color(0xFF1A73E8),
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Storage",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            val usedPercent = ((activeAccount.usedPercentage) * 100).toInt()
                            Text(
                                text = "$usedPercent% used",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { activeAccount.usedPercentage },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = Color(0xFF1A73E8),
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "${activeAccount.formattedUsed} of ${activeAccount.formattedTotal} used",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

/**
 * Recycle Bin (Trash) Dialog
 * Allows viewing trashed files, restoring them, or permanently deleting them / emptying trash.
 */
@Composable
fun RecycleBinDialog(
    trashedItems: List<DriveItem>,
    isLoading: Boolean,
    onRestore: (DriveItem) -> Unit,
    onDeleteForever: (DriveItem) -> Unit,
    onEmptyTrash: () -> Unit,
    onDismiss: () -> Unit
) {
    var showEmptyTrashConfirm by remember { mutableStateOf(false) }

    AnimatedStudioDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Recycle Bin", fontWeight = FontWeight.Bold)
                }

                if (trashedItems.isNotEmpty()) {
                    TextButton(
                        onClick = { showEmptyTrashConfirm = true },
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                    ) {
                        Text("Empty Bin", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(380.dp)
            ) {
                Text(
                    text = "Items in the recycle bin are deleted permanently after 30 days.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

                if (isLoading) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(32.dp), strokeWidth = 2.dp)
                    }
                } else if (trashedItems.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.DeleteSweep,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.size(54.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Recycle Bin is empty",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                    ) {
                        trashedItems.forEach { item ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp)
                            ) {
                                Icon(
                                    imageVector = if (item.isFolder) Icons.Default.Folder else Icons.Default.Description,
                                    contentDescription = null,
                                    tint = if (item.isFolder) Color(0xFFF9A825) else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = item.formattedSize,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                // Restore Action
                                IconButton(
                                    onClick = { onRestore(item) }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Restore,
                                        contentDescription = "Restore",
                                        tint = Color(0xFF1E88E5),
                                        modifier = Modifier.size(19.dp)
                                    )
                                }

                                // Delete Permanently Action
                                IconButton(
                                    onClick = { onDeleteForever(item) }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.DeleteForever,
                                        contentDescription = "Delete forever",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f))
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text("Close")
            }
        }
    )

    if (showEmptyTrashConfirm) {
        AnimatedStudioDialog(
            onDismissRequest = { showEmptyTrashConfirm = false },
            title = { Text("Empty Recycle Bin?") },
            text = { Text("All items in the recycle bin will be deleted permanently. You can't undo this action.") },
            confirmButton = {
                Button(
                    onClick = {
                        showEmptyTrashConfirm = false
                        onEmptyTrash()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete Forever")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEmptyTrashConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

/**
 * Storage Manage Dialog
 * Detailed Google Drive Quota overview with "Get storage" and "Clean up space" actions.
 */
@Composable
fun StorageManageDialog(
    account: DriveAccount?,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current

    AnimatedStudioDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.CloudQueue,
                    contentDescription = null,
                    tint = Color(0xFF1A73E8)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text("Storage Management", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth()
            ) {
                if (account != null) {
                    val usedRatio = account.usedPercentage.coerceIn(0f, 1f)
                    val percentInt = (usedRatio * 100).toInt()
                    val formattedUsed = account.formattedUsed
                    val formattedTotal = account.formattedTotal

                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "$percentInt% used",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "$formattedUsed of $formattedTotal used",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            LinearProgressIndicator(
                                progress = { usedRatio },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = when {
                                    usedRatio >= 0.90f -> MaterialTheme.colorScheme.error
                                    usedRatio >= 0.75f -> Color(0xFFFB8C00)
                                    else -> Color(0xFF1A73E8)
                                },
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = "Account: ${account.email}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // Get Storage Button
                    OutlinedButton(
                        onClick = {
                            try {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://one.google.com/storage"))
                                context.startActivity(intent)
                            } catch (e: Exception) {
                                Toast.makeText(context, "Storage info: $formattedUsed / $formattedTotal", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Cloud, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Get More Google Drive Storage")
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Clean up space Button
                    Button(
                        onClick = {
                            try {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://one.google.com/storage/management"))
                                context.startActivity(intent)
                            } catch (e: Exception) {
                                Toast.makeText(context, "Open storage manager", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(imageVector = Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Clean Up Storage Space")
                    }
                } else {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Default.CloudOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(40.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "No Account Connected",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Please sign in to a Google account to view and manage Drive storage.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}

/**
 * Visual Theme Studio Chooser Dialog
 * Features:
 * 1) Mode switch: System Default / Light / Dark
 * 2) Pure Black AMOLED toggle for OLED night viewing
 * 3) Curated full-spectrum themes with distinct icon packs, shapes, and non-duplicate palettes
 */
@Composable
fun ThemeChooserDialog(
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val currentThemeMode by ThemeManager.themeMode.collectAsState()
    val currentAppearance by ThemeManager.appearanceMode.collectAsState()
    val isAmoledBlack by ThemeManager.isAmoledBlack.collectAsState()
    val systemDark = isSystemInDarkTheme()
    val studio = LocalStudioDesign.current
    val effectiveDarkPreview = currentThemeMode.isDarkMode(systemDark, currentAppearance)

    val previews = remember(systemDark, currentAppearance, isAmoledBlack) {
        listOf(
            AppThemeMode.COBALT_MERIDIAN,
            AppThemeMode.TERRACOTTA_CLAY,
            AppThemeMode.SAFFRON_OCHRE,
            AppThemeMode.VIRIDIAN_MOSS,
            AppThemeMode.AMETHYST_DUSK,
            AppThemeMode.TITANIUM_SLATE,
            AppThemeMode.CRIMSON_VERMILION,
            AppThemeMode.CERULEAN_LAGOON,
            AppThemeMode.MINT_CELADON,
            AppThemeMode.COPPER_SIENNA,
            AppThemeMode.NEON_BERRY,
            AppThemeMode.DESERT_CORAL,
            AppThemeMode.SYSTEM
        ).map { mode ->
            previewThemeSpec(
                mode = mode,
                isSystemDark = systemDark,
                context = context,
                appearanceMode = currentAppearance,
                isAmoledBlack = isAmoledBlack
            )
        }
    }

    AnimatedStudioDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = studio.iconContainerShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Palette,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Theme Studio",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Mode, AMOLED black & distinct icon packs",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Control 1: Appearance Mode (System Default / Light / Dark)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, studio.cardBorderColor),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Appearance Mode",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ThemeAppearanceMode.entries.forEach { mode ->
                                val selected = currentAppearance == mode
                                val modeIcon = when (mode) {
                                    ThemeAppearanceMode.SYSTEM -> Icons.Default.BrightnessAuto
                                    ThemeAppearanceMode.LIGHT -> Icons.Default.LightMode
                                    ThemeAppearanceMode.DARK -> Icons.Default.DarkMode
                                }
                                Surface(
                                    onClick = { ThemeManager.setAppearanceMode(mode) },
                                    shape = RoundedCornerShape(11.dp),
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surface
                                    },
                                    border = BorderStroke(
                                        width = if (selected) 1.6.dp else 1.dp,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            studio.cardBorderColor
                                        }
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("appearance_mode_${mode.name}")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp)
                                    ) {
                                        Icon(
                                            imageVector = modeIcon,
                                            contentDescription = mode.displayName,
                                            tint = if (selected) {
                                                MaterialTheme.colorScheme.onPrimaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = mode.displayName,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (selected) {
                                                MaterialTheme.colorScheme.onPrimaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            },
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }

                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                        )

                        // Control 2: Pure Black AMOLED Toggle
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { ThemeManager.setAmoledBlack(!isAmoledBlack) }
                                .padding(horizontal = 4.dp, vertical = 4.dp)
                                .testTag("amoled_toggle_row")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Contrast,
                                contentDescription = null,
                                tint = if (isAmoledBlack) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Pure Black AMOLED",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = when {
                                        !effectiveDarkPreview -> "Applies #000000 OLED canvas when dark"
                                        isAmoledBlack -> "True #000000 OLED background active"
                                        else -> "Calm neutral charcoal dark active"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = isAmoledBlack,
                                onCheckedChange = { ThemeManager.setAmoledBlack(it) },
                                modifier = Modifier.testTag("amoled_black_switch")
                            )
                        }
                    }
                }

                Text(
                    text = "Color Palette & Icon Pack",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp)
                )

                previews.forEach { preview ->
                    val mode = preview.mode
                    val spec = preview.designSpec
                    val scheme = preview.colorScheme
                    val isSelected = currentThemeMode == mode

                    Surface(
                        onClick = { ThemeManager.setThemeMode(mode) },
                        shape = RoundedCornerShape(spec.cardCornerRadius),
                        color = if (isSelected) {
                            studio.selectedCardColor
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        border = when {
                            isSelected -> BorderStroke(spec.activeBorderWidth.coerceAtLeast(2.dp), MaterialTheme.colorScheme.primary)
                            spec.cardBorderWidth > 0.dp -> BorderStroke(spec.cardBorderWidth, spec.cardBorderColor)
                            else -> null
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("theme_option_${mode.name}")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                // Mini Theme Preview Card (Container Shape + Folder Icon + Theme Background)
                                Surface(
                                    shape = spec.iconContainerShape,
                                    color = scheme.background,
                                    border = if (spec.iconContainerBorderWidth > 0.dp) {
                                        BorderStroke(
                                            spec.iconContainerBorderWidth,
                                            spec.folderColor.copy(alpha = 0.72f)
                                        )
                                    } else {
                                        null
                                    },
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(spec.folderColor.copy(alpha = spec.iconContainerFillAlpha))
                                    ) {
                                        Icon(
                                            imageVector = spec.folderIcon,
                                            contentDescription = null,
                                            tint = spec.folderColor,
                                            modifier = Modifier.size(22.dp)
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
                                            text = preview.title,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(spec.badgeCornerRadius),
                                            color = scheme.primaryContainer
                                        ) {
                                            Text(
                                                text = preview.badgeLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = scheme.onPrimaryContainer,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = preview.subtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                Column(
                                    horizontalAlignment = Alignment.End,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                        listOf(scheme.primary, scheme.secondary, scheme.background).forEach { swatch ->
                                            Box(
                                                modifier = Modifier
                                                    .size(10.dp)
                                                    .clip(CircleShape)
                                                    .background(swatch)
                                                    .border(0.7.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                                            )
                                        }
                                    }
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "Selected",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }

                            // Mini preview strip of unique file-type icons bundled in this theme
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(scheme.surface.copy(alpha = 0.85f))
                                    .padding(horizontal = 8.dp, vertical = 5.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val miniIcons = listOf(
                                    spec.sharedDriveIcon to spec.sharedDriveColor,
                                    spec.videoIcon to spec.videoColor,
                                    spec.audioIcon to spec.audioColor,
                                    spec.imageIcon to spec.imageColor,
                                    spec.archiveIcon to spec.archiveColor,
                                    spec.apkIcon to spec.apkColor,
                                    spec.codeIcon to spec.codeColor
                                )
                                miniIcons.forEach { (miniIcon, miniTint) ->
                                    Icon(
                                        imageVector = miniIcon,
                                        contentDescription = null,
                                        tint = miniTint,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text("Done")
            }
        }
    )
}


