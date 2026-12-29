package com.animesh.anix.drive.ui.components

import android.view.WindowManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider

/**
 * Spring-animated Material 3 dialog wrapper with smooth backdrop fade, scale-in spring physics,
 * and modern rounded studio surfaces across the entire app.
 */
@Composable
fun AnimatedStudioDialog(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    dismissOnBackPress: Boolean = true,
    dismissOnClickOutside: Boolean = true,
    maxWidth: Dp = 440.dp,
    shape: Shape = RoundedCornerShape(26.dp),
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    icon: (@Composable () -> Unit)? = null,
    title: (@Composable () -> Unit)? = null,
    text: (@Composable ColumnScope.() -> Unit)? = null,
    confirmButton: (@Composable () -> Unit)? = null,
    dismissButton: (@Composable () -> Unit)? = null,
    actions: (@Composable RowScope.() -> Unit)? = null,
    content: (@Composable ColumnScope.() -> Unit)? = null
) {
    val visibleState = remember { MutableTransitionState(false).apply { targetState = true } }
    val requestAnimatedDismiss = {
        if (dismissOnBackPress || dismissOnClickOutside) {
            visibleState.targetState = false
        }
    }

    LaunchedEffect(visibleState.currentState, visibleState.isIdle) {
        if (!visibleState.currentState && visibleState.isIdle) {
            onDismissRequest()
        }
    }

    val scrimAlpha by animateFloatAsState(
        targetValue = if (visibleState.targetState) 0.48f else 0f,
        animationSpec = tween(durationMillis = 200),
        label = "StudioDialogScrimAlpha"
    )

    Dialog(
        onDismissRequest = {
            if (dismissOnBackPress) {
                visibleState.targetState = false
            }
        },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = dismissOnBackPress,
            dismissOnClickOutside = false
        )
    ) {
        val dialogWindow = (LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect {
            dialogWindow?.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            dialogWindow?.setDimAmount(0f)
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .background(Color.Black.copy(alpha = scrimAlpha))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    enabled = dismissOnClickOutside
                ) {
                    requestAnimatedDismiss()
                },
            contentAlignment = Alignment.Center
        ) {
            AnimatedVisibility(
                visibleState = visibleState,
                enter = scaleIn(
                    initialScale = 0.88f,
                    animationSpec = spring(
                        dampingRatio = 0.78f,
                        stiffness = Spring.StiffnessMediumLow
                    )
                ) + fadeIn(animationSpec = tween(durationMillis = 180)),
                exit = scaleOut(
                    targetScale = 0.92f,
                    animationSpec = tween(durationMillis = 140)
                ) + fadeOut(animationSpec = tween(durationMillis = 140))
            ) {
                Surface(
                    shape = shape,
                    color = containerColor,
                    tonalElevation = 6.dp,
                    shadowElevation = 16.dp,
                    border = BorderStroke(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f)
                    ),
                    modifier = modifier
                        .padding(horizontal = 20.dp, vertical = 24.dp)
                        .fillMaxWidth()
                        .widthIn(max = maxWidth)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { /* consume clicks inside card */ }
                ) {
                    if (content != null) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            content()
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(22.dp)
                        ) {
                            if (icon != null) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                        shape = CircleShape
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(12.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            icon()
                                        }
                                    }
                                }
                            }

                            if (title != null) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = if (text != null) 10.dp else 16.dp),
                                    contentAlignment = if (icon != null) Alignment.Center else Alignment.CenterStart
                                ) {
                                    CompositionLocalProvider(
                                        LocalContentColor provides MaterialTheme.colorScheme.onSurface
                                    ) {
                                        ProvideTextStyle(
                                            value = MaterialTheme.typography.titleLarge.copy(
                                                fontWeight = FontWeight.Bold
                                            )
                                        ) {
                                            title()
                                        }
                                    }
                                }
                            }

                            if (text != null) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 460.dp)
                                        .verticalScroll(rememberScrollState())
                                ) {
                                    CompositionLocalProvider(
                                        LocalContentColor provides MaterialTheme.colorScheme.onSurfaceVariant
                                    ) {
                                        ProvideTextStyle(value = MaterialTheme.typography.bodyMedium) {
                                            text()
                                        }
                                    }
                                }
                            }

                            val hasActionButtons = actions != null || confirmButton != null || dismissButton != null
                            if (hasActionButtons) {
                                Spacer(modifier = Modifier.height(18.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (actions != null) {
                                        actions()
                                    } else {
                                        dismissButton?.invoke()
                                        confirmButton?.invoke()
                                    }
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
 * Spring entrance animation container for custom full-card Dialog composables
 * (e.g., CloneDialog, CloneLogsDialog, DestinationPickerDialog).
 */
@Composable
fun StudioAnimatedDialogContent(
    modifier: Modifier = Modifier,
    initialScale: Float = 0.90f,
    content: @Composable () -> Unit
) {
    val visibleState = remember { MutableTransitionState(false).apply { targetState = true } }
    AnimatedVisibility(
        visibleState = visibleState,
        enter = scaleIn(
            initialScale = initialScale,
            animationSpec = spring(
                dampingRatio = 0.80f,
                stiffness = Spring.StiffnessMediumLow
            )
        ) + fadeIn(animationSpec = tween(durationMillis = 190)),
        exit = scaleOut(
            targetScale = 0.94f,
            animationSpec = tween(durationMillis = 130)
        ) + fadeOut(animationSpec = tween(durationMillis = 130)),
        modifier = modifier
    ) {
        content()
    }
}

/**
 * Animated Material 3 floating snackbar host for Downloading, Sync, Error, and Success feedback.
 */
@Composable
fun StudioSnackbarHost(
    hostState: SnackbarHostState,
    modifier: Modifier = Modifier
) {
    SnackbarHost(
        hostState = hostState,
        modifier = modifier
    ) { data ->
        StudioSnackbarCard(data = data)
    }
}

@Composable
private fun StudioSnackbarCard(data: SnackbarData) {
    val message = data.visuals.message
    val isError = message.contains("fail", ignoreCase = true) ||
        message.contains("error", ignoreCase = true) ||
        message.contains("denied", ignoreCase = true) ||
        message.contains("cancelled", ignoreCase = true) ||
        message.contains("couldn't", ignoreCase = true)
    val isDownload = message.contains("download", ignoreCase = true) ||
        message.contains("queued", ignoreCase = true)
    val isSuccess = !isError && (
        message.contains("success", ignoreCase = true) ||
            message.contains("connected", ignoreCase = true) ||
            message.contains("refreshed", ignoreCase = true) ||
            message.contains("copied", ignoreCase = true) ||
            message.contains("saved", ignoreCase = true) ||
            message.contains("completed", ignoreCase = true)
        )

    val containerColor = when {
        isError -> MaterialTheme.colorScheme.errorContainer
        isDownload || isSuccess -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.inverseSurface
    }
    val contentColor = when {
        isError -> MaterialTheme.colorScheme.onErrorContainer
        isDownload || isSuccess -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> MaterialTheme.colorScheme.inverseOnSurface
    }
    val icon = when {
        isError -> Icons.Default.Warning
        isDownload -> Icons.Default.Download
        isSuccess -> Icons.Default.CheckCircle
        else -> Icons.Default.Info
    }
    val iconTint = when {
        isError -> MaterialTheme.colorScheme.error
        isDownload || isSuccess -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.inversePrimary
    }

    val visibleState = remember(data) { MutableTransitionState(false).apply { targetState = true } }
    AnimatedVisibility(
        visibleState = visibleState,
        enter = slideInVertically(
            initialOffsetY = { it / 2 },
            animationSpec = spring(dampingRatio = 0.80f, stiffness = Spring.StiffnessMediumLow)
        ) + scaleIn(
            initialScale = 0.92f,
            animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow)
        ) + fadeIn(animationSpec = tween(160)),
        exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut(animationSpec = tween(120))
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = containerColor,
            contentColor = contentColor,
            tonalElevation = 6.dp,
            shadowElevation = 10.dp,
            border = BorderStroke(
                width = 1.dp,
                color = contentColor.copy(alpha = 0.14f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = iconTint.copy(alpha = 0.14f)
                ) {
                    Box(
                        modifier = Modifier.padding(7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = iconTint,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = contentColor,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                val actionLabel = data.visuals.actionLabel
                if (!actionLabel.isNullOrBlank()) {
                    TextButton(onClick = { data.performAction() }) {
                        Text(
                            text = actionLabel,
                            fontWeight = FontWeight.Bold,
                            color = iconTint
                        )
                    }
                }

                IconButton(onClick = { data.dismiss() }) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Dismiss notification",
                        tint = contentColor.copy(alpha = 0.72f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
