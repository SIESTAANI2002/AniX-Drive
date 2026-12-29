package com.animesh.anix.drive.ui.accounts

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.animesh.anix.drive.R
import com.animesh.anix.drive.data.remote.InAppOAuthClientType
import com.animesh.anix.drive.data.remote.InAppOAuthManager
import com.animesh.anix.drive.data.remote.SavedOAuthClientConfig
import com.animesh.anix.drive.data.util.AppSigningFingerprints
import com.animesh.anix.drive.data.util.AppSigningInfo
import com.animesh.anix.drive.ui.theme.LocalStudioDesign

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ConnectGoogleAccountDialog(
    oauthClientConfig: SavedOAuthClientConfig = SavedOAuthClientConfig(),
    isBrowserOAuthPending: Boolean = false,
    signingFingerprints: AppSigningFingerprints = AppSigningInfo.getFingerprints(LocalContext.current),
    initialShowManualTokenEntry: Boolean = false,
    onDeviceSignInClick: () -> Unit,
    onBrowserOAuthClick: (clientId: String?, clientSecret: String?, clientType: InAppOAuthClientType) -> Unit = { _, _, _ -> },
    onClearOAuthClient: () -> Unit = {},
    onCancelBrowserOAuth: () -> Unit = {},
    onDirectTokenSave: (String, String, String, String?) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val studio = LocalStudioDesign.current

    var showBrowserOAuthSetup by remember(oauthClientConfig.isConfigured) {
        mutableStateOf(false)
    }
    var showManualTokenEntry by remember(initialShowManualTokenEntry) {
        mutableStateOf(initialShowManualTokenEntry)
    }
    var showDevInfo by remember { mutableStateOf(false) }

    var oauthClientId by remember(oauthClientConfig.clientId) {
        mutableStateOf(oauthClientConfig.clientId)
    }
    var oauthClientSecret by remember(oauthClientConfig.clientSecret) {
        mutableStateOf(oauthClientConfig.clientSecret)
    }
    var oauthClientType by remember(oauthClientConfig.clientType) {
        mutableStateOf(oauthClientConfig.clientType)
    }
    var showClientSecret by remember { mutableStateOf(false) }

    var manualEmail by remember { mutableStateOf("") }
    var manualName by remember { mutableStateOf("") }
    var manualToken by remember { mutableStateOf("") }
    var manualRefreshToken by remember { mutableStateOf("") }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnClickOutside = false
        )
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .testTag("sheet_connect_google_drive"),
            color = MaterialTheme.colorScheme.background
        ) {
            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                topBar = {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = onDismiss,
                                    modifier = Modifier.testTag("btn_close_connect_drive")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Close Connect Google Drive"
                                    )
                                }
                                Image(
                                    painter = painterResource(id = R.drawable.ic_google_logo),
                                    contentDescription = null,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Connect Google Drive",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Choose any method below • Encrypted local tokens",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                    }
                }
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Scope info strip
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Full Drive Access Scope (Required for Clone & Upload)",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = InAppOAuthManager.DRIVE_SCOPE,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }

                    // CARD 1: Device Google Account (1-step chooser)
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        ),
                        border = BorderStroke(1.dp, studio.cardBorderColor),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("card_method_device_account")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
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
                                        imageVector = Icons.Default.AccountCircle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "1. Phone Google Account",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Surface(
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = "1-Tap Chooser",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }

                            Text(
                                text = "Best if the Gmail account is already signed into this phone. Opens Android's account list once, then asks Drive permission on first login.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            if (!oauthClientConfig.isConfigured) {
                                NativeGoogleSignInButton(
                                    onClick = onDeviceSignInClick,
                                    enabled = !isBrowserOAuthPending,
                                    label = "Sign in with Google",
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("btn_primary_google_signin")
                                )
                            } else {
                                OutlinedButton(
                                    onClick = onDeviceSignInClick,
                                    enabled = !isBrowserOAuthPending,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("btn_device_account_fallback")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AccountCircle,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Use device Google account instead")
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clickable { showDevInfo = !showDevInfo }
                                    .padding(vertical = 4.dp)
                                    .testTag("row_toggle_dev_sha1"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (showDevInfo) {
                                        "Hide App Package & SHA-1"
                                    } else {
                                        "View App Package & SHA-1"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    imageVector = if (showDevInfo) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }

                            AnimatedVisibility(visible = showDevInfo) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Note for Phone Sign-In: If Google Play Services shows Developer Error 10, register an Android OAuth client in Google Cloud Console using the exact Package Name & SHA-1 below.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    CopyableCodeRow(
                                        label = "Package Name",
                                        value = signingFingerprints.packageName,
                                        testTag = "dev_info_package_name",
                                        onCopy = {
                                            clipboardManager.setText(AnnotatedString(signingFingerprints.packageName))
                                        }
                                    )
                                    CopyableCodeRow(
                                        label = "Installed APK SHA-1 Fingerprint",
                                        value = signingFingerprints.sha1,
                                        testTag = "dev_info_sha1",
                                        onCopy = {
                                            clipboardManager.setText(AnnotatedString(signingFingerprints.sha1))
                                        }
                                    )
                                    CopyableCodeRow(
                                        label = "Installed APK SHA-256 Fingerprint",
                                        value = signingFingerprints.sha256,
                                        testTag = "dev_info_sha256",
                                        onCopy = {
                                            clipboardManager.setText(AnnotatedString(signingFingerprints.sha256))
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // CARD 2: In-App Isolated Browser Login (Desktop / Android Client ID)
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        ),
                        border = BorderStroke(
                            width = if (oauthClientConfig.isConfigured) 1.5.dp else 1.dp,
                            color = if (oauthClientConfig.isConfigured) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                studio.cardBorderColor
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("card_method_inapp_client")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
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
                                        imageVector = Icons.Default.Lock,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "2. In-App Login (Client ID)",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = "App-Only • Isolated",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }

                            Text(
                                text = "Signs in inside AniX Drive only—never adds your Gmail to Android Settings or Chrome history. Great if you want full separation or want to share an APK with others.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            if (oauthClientConfig.isConfigured) {
                                NativeGoogleSignInButton(
                                    onClick = {
                                        onBrowserOAuthClick(
                                            oauthClientConfig.clientId,
                                            oauthClientConfig.clientSecret.ifBlank { null },
                                            oauthClientConfig.clientType
                                        )
                                    },
                                    enabled = !isBrowserOAuthPending,
                                    label = "Sign in with Browser (App-Only)",
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("btn_primary_google_signin")
                                )
                            }

                            if (isBrowserOAuthPending) {
                                Surface(
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("browser_oauth_pending_banner")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = "Waiting for isolated in-app Google sign-in...",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.weight(1f)
                                        )
                                        TextButton(
                                            onClick = onCancelBrowserOAuth,
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("btn_cancel_browser_oauth")
                                        ) {
                                            Text("Stop")
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clickable { showBrowserOAuthSetup = !showBrowserOAuthSetup }
                                    .padding(vertical = 4.dp)
                                    .testTag("row_toggle_browser_oauth_setup"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (showBrowserOAuthSetup) {
                                            "Hide In-App Browser Login"
                                        } else {
                                            "In-App Browser Login (Client ID)"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = if (oauthClientConfig.isConfigured) {
                                            "Saved: ${oauthClientConfig.clientType.name.lowercase()} client — tap to edit or view steps"
                                        } else {
                                            "Tap to set Desktop Client (No SHA-1) or Android Client"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(
                                    imageVector = if (showBrowserOAuthSetup) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }

                            AnimatedVisibility(visible = showBrowserOAuthSetup) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(
                                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
                                            RoundedCornerShape(14.dp)
                                        )
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Select Client Type:",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold
                                    )

                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        FilterChip(
                                            selected = oauthClientType == InAppOAuthClientType.DESKTOP,
                                            onClick = { oauthClientType = InAppOAuthClientType.DESKTOP },
                                            label = { Text("Desktop Client (No SHA-1)") },
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("chip_oauth_type_desktop")
                                        )
                                        FilterChip(
                                            selected = oauthClientType == InAppOAuthClientType.ANDROID,
                                            onClick = { oauthClientType = InAppOAuthClientType.ANDROID },
                                            label = { Text("Android Client") },
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("chip_oauth_type_android")
                                        )
                                    }

                                    Surface(
                                        color = MaterialTheme.colorScheme.surface,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = if (oauthClientType == InAppOAuthClientType.DESKTOP) {
                                                    "How Desktop Client Works (Recommended to Share)"
                                                } else {
                                                    "How Android Client Works"
                                                },
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = if (oauthClientType == InAppOAuthClientType.DESKTOP) {
                                                    "1. Google Cloud Console > APIs & Services > Library > Enable 'Google Drive API'.\n" +
                                                        "2. OAuth consent screen > Add user Gmail under Test users (if Testing mode).\n" +
                                                        "3. Credentials > Create Credentials > OAuth client ID > Application type: Desktop app.\n" +
                                                        "4. Paste BOTH Client ID and Client Secret (GOCSPX-...). No SHA-1 needed—works on every phone/APK using localhost PKCE (127.0.0.1)."
                                                } else {
                                                    "1. Google Cloud Console > APIs & Services > Credentials > Create OAuth client ID > Application type: Android.\n" +
                                                        "2. Enter Package Name (${signingFingerprints.packageName}) and APK SHA-1 (shown in Card 1).\n" +
                                                        "3. Paste the Client ID below (Client Secret is optional/not issued for Android).\n" +
                                                        "4. Redirects back via ${InAppOAuthManager.ANDROID_REDIRECT_URI}."
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    OutlinedTextField(
                                        value = oauthClientId,
                                        onValueChange = { oauthClientId = it },
                                        label = { Text("Google OAuth Client ID") },
                                        placeholder = { Text("123456-xxxx.apps.googleusercontent.com") },
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("input_oauth_client_id")
                                    )

                                    OutlinedTextField(
                                        value = oauthClientSecret,
                                        onValueChange = { oauthClientSecret = it },
                                        label = {
                                            Text(
                                                if (oauthClientType == InAppOAuthClientType.DESKTOP) {
                                                    "Client Secret (Required for Desktop)"
                                                } else {
                                                    "Client Secret (Optional)"
                                                }
                                            )
                                        },
                                        placeholder = { Text("GOCSPX-...") },
                                        singleLine = true,
                                        visualTransformation = if (showClientSecret) {
                                            VisualTransformation.None
                                        } else {
                                            PasswordVisualTransformation()
                                        },
                                        trailingIcon = {
                                            IconButton(
                                                onClick = { showClientSecret = !showClientSecret }
                                            ) {
                                                Icon(
                                                    imageVector = if (showClientSecret) {
                                                        Icons.Default.VisibilityOff
                                                    } else {
                                                        Icons.Default.Visibility
                                                    },
                                                    contentDescription = if (showClientSecret) "Hide secret" else "Show secret"
                                                )
                                            }
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("input_oauth_client_secret")
                                    )

                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Button(
                                            onClick = {
                                                onBrowserOAuthClick(
                                                    oauthClientId.trim(),
                                                    oauthClientSecret.trim().ifBlank { null },
                                                    oauthClientType
                                                )
                                            },
                                            enabled = oauthClientId.isNotBlank() && !isBrowserOAuthPending,
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("btn_save_and_browser_signin")
                                        ) {
                                            Text("Save & Sign in")
                                        }
                                        if (oauthClientConfig.isConfigured) {
                                            OutlinedButton(
                                                onClick = {
                                                    oauthClientId = ""
                                                    oauthClientSecret = ""
                                                    onClearOAuthClient()
                                                },
                                                enabled = !isBrowserOAuthPending,
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .testTag("btn_clear_oauth_client")
                                            ) {
                                                Text("Clear")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // CARD 3: Paste OAuth Token Directly
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        ),
                        border = BorderStroke(1.dp, studio.cardBorderColor),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("card_method_direct_token")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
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
                                        imageVector = Icons.Default.Key,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "3. Paste OAuth Token Directly",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = "No Cloud Setup",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }

                            Text(
                                text = "Paste a temporary Drive Access Token (ya29...) from Google OAuth Playground. Ideal for instant testing without creating a Client ID.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clickable { showManualTokenEntry = !showManualTokenEntry }
                                    .padding(vertical = 4.dp)
                                    .testTag("row_toggle_direct_token"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (showManualTokenEntry) {
                                        "Hide Manual Token Entry"
                                    } else {
                                        "Advanced: Paste OAuth Token Directly"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    imageVector = if (showManualTokenEntry) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }

                            AnimatedVisibility(visible = showManualTokenEntry) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = "How to get a Direct OAuth Token (OAuth Playground):",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = "1. Open developers.google.com/oauthplayground\n" +
                                                    "2. In Step 1, paste scope: ${InAppOAuthManager.DRIVE_SCOPE}\n" +
                                                    "3. Authorize APIs > Exchange authorization code for tokens\n" +
                                                    "4. Paste the Access token (ya29...) below. Lasts ~1 hour (add Refresh token 1//... + saved Client ID for auto-renewal).",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                OutlinedButton(
                                                    onClick = {
                                                        clipboardManager.setText(AnnotatedString(InAppOAuthManager.DRIVE_SCOPE))
                                                    },
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .heightIn(min = 48.dp)
                                                ) {
                                                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text("Copy Scope", style = MaterialTheme.typography.labelSmall)
                                                }
                                                OutlinedButton(
                                                    onClick = {
                                                        runCatching {
                                                            context.startActivity(
                                                                Intent(
                                                                    Intent.ACTION_VIEW,
                                                                    Uri.parse("https://developers.google.com/oauthplayground")
                                                                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                            )
                                                        }
                                                    },
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .heightIn(min = 48.dp)
                                                ) {
                                                    Icon(Icons.Default.OpenInBrowser, contentDescription = null, modifier = Modifier.size(15.dp))
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text("Playground", style = MaterialTheme.typography.labelSmall)
                                                }
                                            }
                                        }
                                    }

                                    OutlinedTextField(
                                        value = manualEmail,
                                        onValueChange = { manualEmail = it },
                                        label = { Text("Gmail Address") },
                                        placeholder = { Text("e.g. user@gmail.com") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = manualName,
                                        onValueChange = { manualName = it },
                                        label = { Text("Display Name (Optional)") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = manualToken,
                                        onValueChange = { manualToken = it },
                                        label = { Text("Drive Bearer Access Token") },
                                        placeholder = { Text("ya29.a0A...") },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = manualRefreshToken,
                                        onValueChange = { manualRefreshToken = it },
                                        label = { Text("Refresh Token (Optional)") },
                                        placeholder = { Text("1//0g...") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Button(
                                        onClick = {
                                            if (manualEmail.isNotBlank() && manualToken.isNotBlank()) {
                                                onDirectTokenSave(
                                                    manualEmail.trim(),
                                                    manualName.trim(),
                                                    manualToken.trim(),
                                                    manualRefreshToken.trim().ifBlank { null }
                                                )
                                            }
                                        },
                                        enabled = manualEmail.isNotBlank() && manualToken.isNotBlank(),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                    ) {
                                        Text("Save Direct Token")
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

@Composable
private fun CopyableCodeRow(
    label: String,
    value: String,
    testTag: String,
    onCopy: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onCopy) {
                Icon(
                    imageVector = Icons.Default.ContentCopy,
                    contentDescription = "Copy $label",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
