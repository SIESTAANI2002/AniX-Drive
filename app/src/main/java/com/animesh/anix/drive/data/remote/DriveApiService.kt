package com.animesh.anix.drive.data.remote

import com.animesh.anix.drive.data.remote.model.AboutDto
import com.animesh.anix.drive.data.remote.model.CopyFileRequest
import com.animesh.anix.drive.data.remote.model.CreateFolderRequest
import com.animesh.anix.drive.data.remote.model.CreatePermissionRequest
import com.animesh.anix.drive.data.remote.model.DriveFileDto
import com.animesh.anix.drive.data.remote.model.DriveFileListDto
import com.animesh.anix.drive.data.remote.model.DriveListDto
import com.animesh.anix.drive.data.remote.model.GoogleUserInfo
import com.animesh.anix.drive.data.remote.model.PermissionDto
import com.animesh.anix.drive.data.remote.model.PermissionListDto
import com.animesh.anix.drive.data.remote.model.SharedDriveDto
import com.animesh.anix.drive.data.remote.model.SharedDriveListDto
import com.animesh.anix.drive.data.remote.model.UpdateFileRequest
import com.animesh.anix.drive.data.remote.model.UpdatePermissionRequest
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Streaming

interface DriveApiService {

    @GET("drive/v3/files")
    suspend fun listFiles(
        @Header("Authorization") authHeader: String,
        @Query("q") query: String,
        @Query("fields") fields: String = "files(id, name, mimeType, size, modifiedTime, createdTime, iconLink, thumbnailLink, webViewLink, webContentLink, trashed, explicitlyTrashed, parents, driveId, shared, ownedByMe, starred, shortcutDetails(targetId,targetMimeType), capabilities, permissions(id, type, role, emailAddress, displayName, photoLink, domain), owners(displayName, emailAddress, photoLink, me), sharingUser(displayName, emailAddress, photoLink), lastModifyingUser(displayName, emailAddress, photoLink)), nextPageToken",
        @Query("pageSize") pageSize: Int = 100,
        @Query("orderBy") orderBy: String? = "folder,name",
        @Query("pageToken") pageToken: String? = null,
        @Query("includeItemsFromAllDrives") includeItemsFromAllDrives: Boolean = true,
        @Query("supportsAllDrives") supportsAllDrives: Boolean = true,
        @Query("corpora") corpora: String? = null,
        @Query("driveId") driveId: String? = null
    ): Response<DriveFileListDto>

    @GET("drive/v3/drives")
    suspend fun listSharedDrives(
        @Header("Authorization") authHeader: String,
        @Query("fields") fields: String = "drives(id, name, colorRgb, backgroundImageLink, createdTime, orgUnitId, hidden, capabilities, restrictions), nextPageToken",
        @Query("pageSize") pageSize: Int = 100,
        @Query("pageToken") pageToken: String? = null,
        @Query("q") q: String? = null
    ): Response<DriveListDto>

    @GET("drive/v3/drives/{driveId}")
    suspend fun getSharedDrive(
        @Header("Authorization") authHeader: String,
        @Path("driveId") driveId: String,
        @Query("fields") fields: String = "id, name, colorRgb, backgroundImageLink, createdTime, orgUnitId, hidden, capabilities, restrictions"
    ): Response<SharedDriveDto>

    @POST("drive/v3/drives")
    suspend fun createSharedDrive(
        @Header("Authorization") authHeader: String,
        @Query("requestId") requestId: String = java.util.UUID.randomUUID().toString(),
        @Body request: Map<String, String>
    ): Response<SharedDriveDto>

    @GET("drive/v3/files/{fileId}")
    @Streaming
    suspend fun downloadFile(
        @Header("Authorization") authHeader: String,
        @Path("fileId") fileId: String,
        @Query("alt") alt: String = "media",
        @Query("supportsAllDrives") supportsAllDrives: Boolean = true
    ): Response<ResponseBody>

    @GET("drive/v3/files/{fileId}/export")
    @Streaming
    suspend fun exportFile(
        @Header("Authorization") authHeader: String,
        @Path("fileId") fileId: String,
        @Query("mimeType") mimeType: String
    ): Response<ResponseBody>

    @GET("drive/v3/files/{fileId}")
    suspend fun getFile(
        @Header("Authorization") authHeader: String,
        @Path("fileId") fileId: String,
        @Query("fields") fields: String = "id, name, mimeType, size, parents, driveId, trashed, createdTime, modifiedTime, shared, ownedByMe, starred, shortcutDetails(targetId,targetMimeType), webViewLink, webContentLink, capabilities, owners(displayName, emailAddress, photoLink, me), sharingUser(displayName, emailAddress, photoLink), lastModifyingUser(displayName, emailAddress, photoLink), permissions(id, type, role, emailAddress, displayName, photoLink, domain)",
        @Query("supportsAllDrives") supportsAllDrives: Boolean = true
    ): Response<DriveFileDto>

    @POST("drive/v3/files")
    suspend fun createFolder(
        @Header("Authorization") authHeader: String,
        @Body request: CreateFolderRequest,
        @Query("supportsAllDrives") supportsAllDrives: Boolean = true
    ): Response<DriveFileDto>

    @POST("drive/v3/files")
    suspend fun createShortcut(
        @Header("Authorization") authHeader: String,
        @Body request: com.animesh.anix.drive.data.remote.model.CreateShortcutRequest,
        @Query("supportsAllDrives") supportsAllDrives: Boolean = true
    ): Response<DriveFileDto>

    @PATCH("drive/v3/files/{fileId}")
    suspend fun updateFile(
        @Header("Authorization") authHeader: String,
        @Path("fileId") fileId: String,
        @Body request: UpdateFileRequest,
        @Query("supportsAllDrives") supportsAllDrives: Boolean = true
    ): Response<DriveFileDto>

    @DELETE("drive/v3/files/{fileId}")
    suspend fun deleteFile(
        @Header("Authorization") authHeader: String,
        @Path("fileId") fileId: String,
        @Query("supportsAllDrives") supportsAllDrives: Boolean = true
    ): Response<Unit>

    @DELETE("drive/v3/files/trash")
    suspend fun emptyTrash(
        @Header("Authorization") authHeader: String
    ): Response<Unit>

    @PATCH("drive/v3/files/{fileId}")
    suspend fun moveFile(
        @Header("Authorization") authHeader: String,
        @Path("fileId") fileId: String,
        @Query("addParents") addParents: String,
        @Query("removeParents") removeParents: String,
        @Query("supportsAllDrives") supportsAllDrives: Boolean = true
    ): Response<DriveFileDto>

    @POST("drive/v3/files/{fileId}/copy")
    suspend fun copyFile(
        @Header("Authorization") authHeader: String,
        @Path("fileId") fileId: String,
        @Query("supportsAllDrives") supportsAllDrives: Boolean = true,
        @Body request: CopyFileRequest,
        @Query("fields") fields: String = "id, name, mimeType, size, modifiedTime, createdTime, webViewLink, webContentLink, iconLink, thumbnailLink, shared, permissions, parents, owners, shortcutDetails, capabilities"
    ): Response<DriveFileDto>

    @GET("drive/v3/files/{fileId}/permissions")
    suspend fun listPermissions(
        @Header("Authorization") authHeader: String,
        @Path("fileId") fileId: String,
        @Query("fields") fields: String = "permissions(id, type, role, emailAddress, displayName, photoLink, domain, permissionDetails(permissionType, role, inherited, inheritedFrom))",
        @Query("pageSize") pageSize: Int = 100,
        @Query("supportsAllDrives") supportsAllDrives: Boolean = true
    ): Response<PermissionListDto>

    @POST("drive/v3/files/{fileId}/permissions")
    suspend fun createPermission(
        @Header("Authorization") authHeader: String,
        @Path("fileId") fileId: String,
        @Query("sendNotificationEmail") sendNotificationEmail: Boolean = false,
        @Body request: CreatePermissionRequest,
        @Query("supportsAllDrives") supportsAllDrives: Boolean = true
    ): Response<PermissionDto>

    @PATCH("drive/v3/files/{fileId}/permissions/{permissionId}")
    suspend fun updatePermission(
        @Header("Authorization") authHeader: String,
        @Path("fileId") fileId: String,
        @Path("permissionId") permissionId: String,
        @Query("supportsAllDrives") supportsAllDrives: Boolean = true,
        @Body request: UpdatePermissionRequest
    ): Response<PermissionDto>

    @DELETE("drive/v3/files/{fileId}/permissions/{permissionId}")
    suspend fun deletePermission(
        @Header("Authorization") authHeader: String,
        @Path("fileId") fileId: String,
        @Path("permissionId") permissionId: String,
        @Query("supportsAllDrives") supportsAllDrives: Boolean = true
    ): Response<Unit>

    @GET("drive/v3/about")
    suspend fun getAbout(
        @Header("Authorization") authHeader: String,
        @Query("fields") fields: String = "user, storageQuota"
    ): Response<AboutDto>

    @GET("https://www.googleapis.com/oauth2/v2/userinfo")
    suspend fun getUserInfo(
        @Header("Authorization") authHeader: String
    ): Response<GoogleUserInfo>
}
