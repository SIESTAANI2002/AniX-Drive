package com.animesh.anix.drive.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.animesh.anix.drive.data.remote.model.PermissionDto
import com.animesh.anix.drive.data.repository.DriveRepository
import com.animesh.anix.drive.domain.model.DriveItem
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManageAccessBottomSheet(
    item: DriveItem,
    driveRepository: DriveRepository,
    onDismiss: () -> Unit,
    onPermissionsUpdated: () -> Unit = {}
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var isLoading by remember { mutableStateOf(true) }
    var permissionsList by remember { mutableStateOf<List<PermissionDto>>(emptyList()) }
    var isAnyoneWithLink by remember { mutableStateOf(item.isPublic) }
    var anyoneRole by remember { mutableStateOf("reader") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    // Dialog state for changing a member's role or removing them
    var selectedMemberForAction by remember { mutableStateOf<PermissionDto?>(null) }
    // Dialog state for general access (Restricted vs Anyone with link)
    var showGeneralAccessSelector by remember { mutableStateOf(false) }
    // Dialog state for Add Person/Share
    var showAddPersonDialog by remember { mutableStateOf(false) }

    fun copyItemLink() {
        val link = if (item.isFolder) {
            "https://drive.google.com/drive/folders/${item.id}?usp=sharing"
        } else {
            "https://drive.google.com/file/d/${item.id}/view?usp=sharing"
        }
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        val clip = ClipData.newPlainText("Drive Link", link)
        clipboard?.setPrimaryClip(clip)
        Toast.makeText(context, "Link copied to clipboard", Toast.LENGTH_SHORT).show()
    }

    fun loadPermissions() {
        scope.launch {
            isLoading = true
            errorMessage = null
            val res = driveRepository.listFilePermissions(item.id)
            if (res.isSuccess) {
                val list = res.getOrThrow()
                permissionsList = list
                val anyonePerm = list.firstOrNull { it.type == "anyone" }
                isAnyoneWithLink = anyonePerm != null
                anyoneRole = anyonePerm?.role ?: "reader"
            } else {
                errorMessage = res.exceptionOrNull()?.message ?: "Failed to load permissions"
            }
            isLoading = false
        }
    }

    LaunchedEffect(item.id) {
        loadPermissions()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .navigationBarsPadding()
                .padding(bottom = 20.dp)
        ) {
            // Top Header: Back, Title, Add Person, Copy Link
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onDismiss, modifier = Modifier.size(36.dp)) {
                    Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Back")
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Manage access",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )

                // Add Person icon
                IconButton(onClick = { showAddPersonDialog = true }) {
                    Icon(
                        imageVector = Icons.Default.PersonAdd,
                        contentDescription = "Add Person",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }

                // Copy Link icon
                IconButton(onClick = { copyItemLink() }) {
                    Icon(
                        imageVector = Icons.Default.Link,
                        contentDescription = "Copy Link",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Item banner (Folder/File icon + name)
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (item.isFolder) Icons.Default.Folder else Icons.Default.InsertDriveFile,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            } else {
                errorMessage?.let { err ->
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp)
                    ) {
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                Text(
                    text = "People with access",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))

                // List of members with access
                val userMembers = permissionsList.filter { it.type == "user" || it.type == "group" }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 280.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (userMembers.isEmpty()) {
                        item {
                            Text(
                                text = "Only you have access",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 6.dp)
                            )
                        }
                    } else {
                        items(userMembers, key = { it.id ?: it.emailAddress ?: it.hashCode().toString() }) { member ->
                            MemberAccessRow(
                                member = member,
                                isOwner = member.role == "owner",
                                onClick = {
                                    if (member.role != "owner") {
                                        selectedMemberForAction = member
                                    }
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(12.dp))

                // General access Section (Restricted / Anyone with link)
                Text(
                    text = "General access",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))

                GeneralAccessRow(
                    isAnyoneWithLink = isAnyoneWithLink,
                    currentRole = anyoneRole,
                    onChangeClick = { showGeneralAccessSelector = true }
                )
            }
        }
    }

    // Role selection / Remove bottom sheet for a selected member
    selectedMemberForAction?.let { member ->
        MemberRoleBottomSheet(
            member = member,
            onDismiss = { selectedMemberForAction = null },
            onSelectRole = { newRole ->
                selectedMemberForAction = null
                val permId = member.id ?: return@MemberRoleBottomSheet
                scope.launch {
                    isLoading = true
                    val res = driveRepository.updateUserPermissionRole(item.id, permId, newRole)
                    if (res.isFailure) {
                        errorMessage = res.exceptionOrNull()?.message ?: "Failed to update role"
                    }
                    loadPermissions()
                    onPermissionsUpdated()
                }
            },
            onRemove = {
                selectedMemberForAction = null
                val permId = member.id ?: return@MemberRoleBottomSheet
                scope.launch {
                    isLoading = true
                    val res = driveRepository.removePermission(item.id, permId)
                    if (res.isFailure) {
                        errorMessage = res.exceptionOrNull()?.message ?: "Failed to remove member"
                    }
                    loadPermissions()
                    onPermissionsUpdated()
                }
            }
        )
    }

    // General access selector (Restricted vs Anyone with the link)
    if (showGeneralAccessSelector) {
        GeneralAccessSelectBottomSheet(
            currentIsAnyoneWithLink = isAnyoneWithLink,
            currentRole = anyoneRole,
            onDismiss = { showGeneralAccessSelector = false },
            onSelect = { isAnyone, role ->
                showGeneralAccessSelector = false
                scope.launch {
                    isLoading = true
                    val res = driveRepository.updateGeneralAccess(item.id, isAnyone, role)
                    if (res.isFailure) {
                        errorMessage = res.exceptionOrNull()?.message ?: "Failed to update general access"
                    }
                    loadPermissions()
                    onPermissionsUpdated()
                }
            }
        )
    }

    // Add Person Dialog
    if (showAddPersonDialog) {
        AddPersonDialog(
            itemName = item.name,
            onDismiss = { showAddPersonDialog = false },
            onAdd = { email, role ->
                showAddPersonDialog = false
                scope.launch {
                    isLoading = true
                    val res = driveRepository.shareWithUser(item.id, email, role)
                    if (res.isFailure) {
                        errorMessage = res.exceptionOrNull()?.message ?: "Failed to share with $email"
                    }
                    loadPermissions()
                    onPermissionsUpdated()
                }
            }
        )
    }
}

/**
 * Dedicated Share Bottom Sheet matching Google Drive's "Share" screen.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShareBottomSheet(
    item: DriveItem,
    driveRepository: DriveRepository,
    onDismiss: () -> Unit,
    onOpenManageAccess: () -> Unit,
    onPermissionsUpdated: () -> Unit = {}
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var emailInput by remember { mutableStateOf("") }
    var selectedRole by remember { mutableStateOf("writer") }
    var isRoleMenuOpen by remember { mutableStateOf(false) }
    var isSharing by remember { mutableStateOf(false) }
    var shareError by remember { mutableStateOf<String?>(null) }

    val roles = listOf(
        "reader" to "Viewer",
        "commenter" to "Commenter",
        "writer" to "Editor",
        "fileOrganizer" to "Content manager",
        "organizer" to "Manager"
    )

    fun copyItemLink() {
        val link = if (item.isFolder) {
            "https://drive.google.com/drive/folders/${item.id}?usp=sharing"
        } else {
            "https://drive.google.com/file/d/${item.id}/view?usp=sharing"
        }
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        val clip = ClipData.newPlainText("Drive Link", link)
        clipboard?.setPrimaryClip(clip)
        Toast.makeText(context, "Link copied to clipboard", Toast.LENGTH_SHORT).show()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 20.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onDismiss, modifier = Modifier.size(36.dp)) {
                    Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Back")
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Share",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )

                IconButton(onClick = { copyItemLink() }) {
                    Icon(imageVector = Icons.Default.Link, contentDescription = "Copy Link")
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Item preview
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (item.isFolder) Icons.Default.Folder else Icons.Default.InsertDriveFile,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            shareError?.let { err ->
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                ) {
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            // Add email input field
            OutlinedTextField(
                value = emailInput,
                onValueChange = { emailInput = it },
                label = { Text("Add people or groups") },
                placeholder = { Text("username@gmail.com") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                trailingIcon = {
                    Box {
                        TextButton(onClick = { isRoleMenuOpen = true }) {
                            Text(roles.firstOrNull { it.first == selectedRole }?.second ?: "Editor")
                            Icon(imageVector = Icons.Default.ArrowDropDown, contentDescription = null)
                        }
                        DropdownMenu(
                            expanded = isRoleMenuOpen,
                            onDismissRequest = { isRoleMenuOpen = false }
                        ) {
                            roles.forEach { (roleKey, title) ->
                                DropdownMenuItem(
                                    text = { Text(title) },
                                    onClick = {
                                        selectedRole = roleKey
                                        isRoleMenuOpen = false
                                    }
                                )
                            }
                        }
                    }
                }
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Action row: Share Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isSharing) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp))
                } else {
                    Button(
                        onClick = {
                            val email = emailInput.trim()
                            if (email.isNotBlank()) {
                                isSharing = true
                                shareError = null
                                scope.launch {
                                    val res = driveRepository.shareWithUser(item.id, email, selectedRole)
                                    isSharing = false
                                    if (res.isSuccess) {
                                        Toast.makeText(context, "Shared with $email", Toast.LENGTH_SHORT).show()
                                        onPermissionsUpdated()
                                        onDismiss()
                                    } else {
                                        shareError = res.exceptionOrNull()?.message ?: "Failed to share"
                                    }
                                }
                            }
                        },
                        enabled = emailInput.isNotBlank()
                    ) {
                        Icon(imageVector = Icons.Default.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Share")
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(14.dp))

            // Manage access quick row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenManageAccess() }
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = CircleShape,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Manage access",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Control who can access and what they can do",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = "Manage",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun MemberAccessRow(
    member: PermissionDto,
    isOwner: Boolean,
    onClick: () -> Unit
) {
    val displayName = member.displayName?.ifBlank { null }
        ?: member.emailAddress?.substringBefore('@')
        ?: "User"
    val email = member.emailAddress ?: ""
    val roleDisplay = when (member.role) {
        "owner" -> "Owner"
        "organizer" -> "Manager"
        "fileOrganizer" -> "Content manager"
        "writer" -> "Editor"
        "commenter" -> "Commenter"
        "reader" -> "Viewer"
        else -> member.role?.replaceFirstChar { it.uppercase() } ?: "Viewer"
    }

    val photoUrl = member.photoLink?.let { link ->
        if (link.startsWith("//")) "https:$link" else link
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !isOwner) { onClick() }
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (!photoUrl.isNullOrBlank()) {
            AsyncImage(
                model = photoUrl,
                contentDescription = displayName,
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
            )
        } else {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = CircleShape,
                modifier = Modifier.size(42.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = (email.ifBlank { displayName }).take(1).uppercase(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            if (displayName.isNotBlank() && displayName != email) {
                Text(
                    text = displayName,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (email.isNotBlank()) {
                Text(
                    text = email,
                    style = if (displayName.isNotBlank() && displayName != email) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium,
                    fontWeight = if (displayName.isNotBlank() && displayName != email) FontWeight.Normal else FontWeight.SemiBold,
                    color = if (displayName.isNotBlank() && displayName != email) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = roleDisplay,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium,
                    color = if (isOwner) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (!isOwner) {
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Default.ArrowDropDown,
                        contentDescription = "Change role",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun GeneralAccessRow(
    isAnyoneWithLink: Boolean,
    currentRole: String,
    onChangeClick: () -> Unit
) {
    val roleDisplay = when (currentRole) {
        "writer" -> "Editor"
        "commenter" -> "Commenter"
        else -> "Viewer"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onChangeClick() }
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            color = if (isAnyoneWithLink) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surfaceVariant,
            shape = CircleShape,
            modifier = Modifier.size(42.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (isAnyoneWithLink) Icons.Default.Public else Icons.Default.Lock,
                    contentDescription = null,
                    tint = if (isAnyoneWithLink) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = if (isAnyoneWithLink) "Anyone with the link" else "Restricted",
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = if (isAnyoneWithLink) "Anyone on the internet with this link can view ($roleDisplay)" else "Only people added can open with the link",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Change",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Icon(
                    imageVector = Icons.Default.ArrowDropDown,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MemberRoleBottomSheet(
    member: PermissionDto,
    onDismiss: () -> Unit,
    onSelectRole: (String) -> Unit,
    onRemove: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val roles = listOf(
        Triple("reader", "Viewer", "Can view files"),
        Triple("commenter", "Commenter", "Can comment on files"),
        Triple("writer", "Editor", "Organise, add and edit files"),
        Triple("fileOrganizer", "Content manager", "Add, edit, move, delete and share content"),
        Triple("organizer", "Manager", "Manage content, members and settings")
    )

    val photoUrl = member.photoLink?.let { link ->
        if (link.startsWith("//")) "https:$link" else link
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .navigationBarsPadding()
                .padding(bottom = 20.dp)
        ) {
            // Header showing user info
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!photoUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = photoUrl,
                        contentDescription = null,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                    )
                } else {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = CircleShape,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = (member.emailAddress ?: member.displayName ?: "U").take(1).uppercase(),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = member.displayName ?: member.emailAddress ?: "User",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    member.emailAddress?.let {
                        Text(text = it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(8.dp))

            roles.forEach { (roleKey, title, desc) ->
                val isSelected = member.role == roleKey
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectRole(roleKey) }
                        .padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isSelected) {
                        Icon(imageVector = Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    } else {
                        Spacer(modifier = Modifier.size(24.dp))
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                        )
                        Text(
                            text = desc,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            HorizontalDivider()
            Spacer(modifier = Modifier.height(10.dp))

            // Remove option - safe padded card so it stays safely above phone navigation bar
            Surface(
                onClick = onRemove,
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.25f),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Remove access",
                        tint = MaterialTheme.colorScheme.error
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Remove",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GeneralAccessSelectBottomSheet(
    currentIsAnyoneWithLink: Boolean,
    currentRole: String,
    onDismiss: () -> Unit,
    onSelect: (isAnyone: Boolean, role: String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedIsAnyone by remember { mutableStateOf(currentIsAnyoneWithLink) }
    var selectedRole by remember { mutableStateOf(if (currentRole.isNotBlank()) currentRole else "reader") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .navigationBarsPadding()
                .padding(bottom = 20.dp)
        ) {
            Text(
                text = "General access",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(14.dp))

            // Restricted option
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        onSelect(false, "reader")
                    }
                    .padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!currentIsAnyoneWithLink) {
                    Icon(imageVector = Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                } else {
                    Spacer(modifier = Modifier.size(24.dp))
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Restricted",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = if (!currentIsAnyoneWithLink) FontWeight.Bold else FontWeight.Normal
                    )
                    Text(
                        text = "Only people added can open with the link",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Anyone with the link option
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        onSelect(true, selectedRole)
                    }
                    .padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (currentIsAnyoneWithLink) {
                    Icon(imageVector = Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                } else {
                    Spacer(modifier = Modifier.size(24.dp))
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Anyone with the link",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = if (currentIsAnyoneWithLink) FontWeight.Bold else FontWeight.Normal
                    )
                    Text(
                        text = "Anyone on the internet with this link can view",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // If Anyone with link is active, allow changing role
            if (currentIsAnyoneWithLink) {
                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Role for link viewers",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                val linkRoles = listOf(
                    "reader" to "Viewer",
                    "commenter" to "Commenter",
                    "writer" to "Editor"
                )
                linkRoles.forEach { (roleKey, title) ->
                    val isRoleSelected = currentRole == roleKey
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onSelect(true, roleKey)
                            }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isRoleSelected) {
                            Icon(imageVector = Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        } else {
                            Spacer(modifier = Modifier.size(24.dp))
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = title,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (isRoleSelected) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AddPersonDialog(
    itemName: String,
    onDismiss: () -> Unit,
    onAdd: (email: String, role: String) -> Unit
) {
    var email by remember { mutableStateOf("") }
    var selectedRole by remember { mutableStateOf("reader") }
    var isRoleMenuOpen by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(150)
        focusRequester.requestFocus()
        keyboardController?.show()
    }

    val roles = listOf(
        "reader" to "Viewer",
        "commenter" to "Commenter",
        "writer" to "Editor",
        "fileOrganizer" to "Content manager",
        "organizer" to "Manager"
    )

    AnimatedStudioDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(text = "Add people to \"$itemName\"", fontWeight = FontWeight.Bold)
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email address") },
                    placeholder = { Text("example@gmail.com") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                )

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(text = "Role:", style = MaterialTheme.typography.bodyMedium)
                    Box {
                        TextButton(onClick = { isRoleMenuOpen = true }) {
                            Text(roles.firstOrNull { it.first == selectedRole }?.second ?: "Viewer")
                            Icon(imageVector = Icons.Default.ArrowDropDown, contentDescription = null)
                        }
                        DropdownMenu(
                            expanded = isRoleMenuOpen,
                            onDismissRequest = { isRoleMenuOpen = false }
                        ) {
                            roles.forEach { (roleKey, title) ->
                                DropdownMenuItem(
                                    text = { Text(title) },
                                    onClick = {
                                        selectedRole = roleKey
                                        isRoleMenuOpen = false
                                    }
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { if (email.isNotBlank()) onAdd(email.trim(), selectedRole) },
                enabled = email.isNotBlank()
            ) {
                Text("Add")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
