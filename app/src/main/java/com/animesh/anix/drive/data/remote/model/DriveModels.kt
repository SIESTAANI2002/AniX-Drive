package com.animesh.anix.drive.data.remote.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class DriveFileListDto(
    @Json(name = "files") val files: List<DriveFileDto>? = null,
    @Json(name = "nextPageToken") val nextPageToken: String? = null
)

@JsonClass(generateAdapter = true)
data class FileCapabilitiesDto(
    @Json(name = "canAddChildren") val canAddChildren: Boolean? = null,
    @Json(name = "canCopy") val canCopy: Boolean? = null,
    @Json(name = "canDelete") val canDelete: Boolean? = null,
    @Json(name = "canDownload") val canDownload: Boolean? = null,
    @Json(name = "canEdit") val canEdit: Boolean? = null,
    @Json(name = "canMoveItemIntoTeamDrive") val canMoveItemIntoTeamDrive: Boolean? = null,
    @Json(name = "canMoveItemOutOfDrive") val canMoveItemOutOfDrive: Boolean? = null,
    @Json(name = "canMoveItemWithinDrive") val canMoveItemWithinDrive: Boolean? = null,
    @Json(name = "canRename") val canRename: Boolean? = null,
    @Json(name = "canShare") val canShare: Boolean? = null,
    @Json(name = "canTrash") val canTrash: Boolean? = null
)

@JsonClass(generateAdapter = true)
data class SharedDriveCapabilitiesDto(
    @Json(name = "canAddChildren") val canAddChildren: Boolean? = null,
    @Json(name = "canComment") val canComment: Boolean? = null,
    @Json(name = "canCopy") val canCopy: Boolean? = null,
    @Json(name = "canDeleteDrive") val canDeleteDrive: Boolean? = null,
    @Json(name = "canDownload") val canDownload: Boolean? = null,
    @Json(name = "canEdit") val canEdit: Boolean? = null,
    @Json(name = "canListChildren") val canListChildren: Boolean? = null,
    @Json(name = "canManageMembers") val canManageMembers: Boolean? = null,
    @Json(name = "canRenameDrive") val canRenameDrive: Boolean? = null,
    @Json(name = "canTrashChildren") val canTrashChildren: Boolean? = null
)

@JsonClass(generateAdapter = true)
data class SharedDriveRestrictionsDto(
    @Json(name = "adminManaged") val adminManaged: Boolean? = null,
    @Json(name = "copyRequiresWriterPermission") val copyRequiresWriterPermission: Boolean? = null,
    @Json(name = "domainUsersOnly") val domainUsersOnly: Boolean? = null,
    @Json(name = "sharingFoldersRequiresOrganizerPermission") val sharingFoldersRequiresOrganizerPermission: Boolean? = null
)

@JsonClass(generateAdapter = true)
data class ShortcutDetailsDto(
    @Json(name = "targetId") val targetId: String? = null,
    @Json(name = "targetMimeType") val targetMimeType: String? = null
)

@JsonClass(generateAdapter = true)
data class DriveFileDto(
    @Json(name = "id") val id: String,
    @Json(name = "name") val name: String,
    @Json(name = "mimeType") val mimeType: String,
    @Json(name = "size") val size: Long? = null,
    @Json(name = "modifiedTime") val modifiedTime: String? = null,
    @Json(name = "createdTime") val createdTime: String? = null,
    @Json(name = "iconLink") val iconLink: String? = null,
    @Json(name = "thumbnailLink") val thumbnailLink: String? = null,
    @Json(name = "webViewLink") val webViewLink: String? = null,
    @Json(name = "webContentLink") val webContentLink: String? = null,
    @Json(name = "trashed") val trashed: Boolean? = null,
    @Json(name = "explicitlyTrashed") val explicitlyTrashed: Boolean? = null,
    @Json(name = "parents") val parents: List<String>? = null,
    @Json(name = "driveId") val driveId: String? = null,
    @Json(name = "shared") val shared: Boolean? = null,
    @Json(name = "ownedByMe") val ownedByMe: Boolean? = null,
    @Json(name = "starred") val starred: Boolean? = null,
    @Json(name = "shortcutDetails") val shortcutDetails: ShortcutDetailsDto? = null,
    @Json(name = "permissions") val permissions: List<PermissionDto>? = null,
    @Json(name = "hasAugmentedPermissions") val hasAugmentedPermissions: Boolean? = null,
    @Json(name = "owners") val owners: List<DriveUserDto>? = null,
    @Json(name = "sharingUser") val sharingUser: DriveUserDto? = null,
    @Json(name = "lastModifyingUser") val lastModifyingUser: DriveUserDto? = null,
    @Json(name = "capabilities") val capabilities: FileCapabilitiesDto? = null
)

@JsonClass(generateAdapter = true)
data class CreateFolderRequest(
    @Json(name = "name") val name: String,
    @Json(name = "mimeType") val mimeType: String = "application/vnd.google-apps.folder",
    @Json(name = "parents") val parents: List<String>? = null
)

@JsonClass(generateAdapter = true)
data class CreateShortcutRequest(
    @Json(name = "name") val name: String,
    @Json(name = "mimeType") val mimeType: String = "application/vnd.google-apps.shortcut",
    @Json(name = "parents") val parents: List<String>? = null,
    @Json(name = "shortcutDetails") val shortcutDetails: ShortcutDetailsDto
)

@JsonClass(generateAdapter = true)
data class UpdateFileRequest(
    @Json(name = "name") val name: String? = null,
    @Json(name = "trashed") val trashed: Boolean? = null,
    @Json(name = "starred") val starred: Boolean? = null
)

@JsonClass(generateAdapter = true)
data class CopyFileRequest(
    @Json(name = "name") val name: String,
    @Json(name = "parents") val parents: List<String>? = null
)

@JsonClass(generateAdapter = true)
data class CreatePermissionRequest(
    @Json(name = "role") val role: String = "reader",
    @Json(name = "type") val type: String = "user",
    @Json(name = "emailAddress") val emailAddress: String? = null,
    @Json(name = "allowFileDiscovery") val allowFileDiscovery: Boolean? = null
)

@JsonClass(generateAdapter = true)
data class UpdatePermissionRequest(
    @Json(name = "role") val role: String
)

@JsonClass(generateAdapter = true)
data class PermissionListDto(
    @Json(name = "permissions") val permissions: List<PermissionDto>? = null,
    @Json(name = "nextPageToken") val nextPageToken: String? = null
)

@JsonClass(generateAdapter = true)
data class PermissionDetailDto(
    @Json(name = "permissionType") val permissionType: String? = null,
    @Json(name = "role") val role: String? = null,
    @Json(name = "inherited") val inherited: Boolean? = null,
    @Json(name = "inheritedFrom") val inheritedFrom: String? = null
)

@JsonClass(generateAdapter = true)
data class PermissionDto(
    @Json(name = "id") val id: String? = null,
    @Json(name = "type") val type: String? = null,
    @Json(name = "role") val role: String? = null,
    @Json(name = "emailAddress") val emailAddress: String? = null,
    @Json(name = "displayName") val displayName: String? = null,
    @Json(name = "photoLink") val photoLink: String? = null,
    @Json(name = "domain") val domain: String? = null,
    @Json(name = "permissionDetails") val permissionDetails: List<PermissionDetailDto>? = null
)

data class SharedDriveActivityItem(
    val id: String,
    val actorDisplayName: String,
    val actorPhotoUrl: String? = null,
    val actionText: String,
    val timestampText: String,
    val items: List<ActivityFileEntry> = emptyList()
)

data class ActivityFileEntry(
    val id: String,
    val name: String,
    val isFolder: Boolean,
    val mimeType: String
)

@JsonClass(generateAdapter = true)
data class AboutDto(
    @Json(name = "user") val user: DriveUserDto? = null,
    @Json(name = "storageQuota") val storageQuota: StorageQuotaDto? = null
)

@JsonClass(generateAdapter = true)
data class DriveUserDto(
    @Json(name = "displayName") val displayName: String? = null,
    @Json(name = "emailAddress") val emailAddress: String? = null,
    @Json(name = "photoLink") val photoLink: String? = null,
    @Json(name = "me") val me: Boolean? = null
)

@JsonClass(generateAdapter = true)
data class StorageQuotaDto(
    @Json(name = "limit") val limit: String? = null,
    @Json(name = "usage") val usage: String? = null,
    @Json(name = "usageInDrive") val usageInDrive: String? = null,
    @Json(name = "usageInDriveTrash") val usageInDriveTrash: String? = null
)

@JsonClass(generateAdapter = true)
data class TokenResponseDto(
    @Json(name = "access_token") val accessToken: String,
    @Json(name = "expires_in") val expiresIn: Long? = 3600L,
    @Json(name = "token_type") val tokenType: String? = null,
    @Json(name = "refresh_token") val refreshToken: String? = null
)

@JsonClass(generateAdapter = true)
data class GoogleUserInfo(
    @Json(name = "id") val id: String? = null,
    @Json(name = "email") val email: String? = null,
    @Json(name = "name") val name: String? = null,
    @Json(name = "picture") val picture: String? = null
)

@JsonClass(generateAdapter = true)
data class SharedDriveListDto(
    @Json(name = "drives") val drives: List<SharedDriveDto>? = null,
    @Json(name = "nextPageToken") val nextPageToken: String? = null
)

@JsonClass(generateAdapter = true)
data class SharedDriveDto(
    @Json(name = "id") val id: String,
    @Json(name = "name") val name: String,
    @Json(name = "kind") val kind: String? = null,
    @Json(name = "colorRgb") val colorRgb: String? = null,
    @Json(name = "backgroundImageLink") val backgroundImageLink: String? = null,
    @Json(name = "createdTime") val createdTime: String? = null,
    @Json(name = "orgUnitId") val orgUnitId: String? = null,
    @Json(name = "hidden") val hidden: Boolean? = null,
    @Json(name = "capabilities") val capabilities: SharedDriveCapabilitiesDto? = null,
    @Json(name = "restrictions") val restrictions: SharedDriveRestrictionsDto? = null
)

@JsonClass(generateAdapter = true)
data class DriveListDto(
    @Json(name = "drives") val drives: List<DriveDto>? = null,
    @Json(name = "nextPageToken") val nextPageToken: String? = null
)

@JsonClass(generateAdapter = true)
data class DriveDto(
    @Json(name = "id") val id: String,
    @Json(name = "name") val name: String,
    @Json(name = "kind") val kind: String? = null,
    @Json(name = "colorRgb") val colorRgb: String? = null,
    @Json(name = "backgroundImageLink") val backgroundImageLink: String? = null,
    @Json(name = "createdTime") val createdTime: String? = null,
    @Json(name = "orgUnitId") val orgUnitId: String? = null,
    @Json(name = "hidden") val hidden: Boolean? = null,
    @Json(name = "capabilities") val capabilities: SharedDriveCapabilitiesDto? = null,
    @Json(name = "restrictions") val restrictions: SharedDriveRestrictionsDto? = null
)
