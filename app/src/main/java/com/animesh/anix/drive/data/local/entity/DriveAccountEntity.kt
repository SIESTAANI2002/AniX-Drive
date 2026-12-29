package com.animesh.anix.drive.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.animesh.anix.drive.domain.model.AccountSourceType

@Entity(tableName = "drive_accounts")
data class DriveAccountEntity(
    @PrimaryKey
    val id: String, // email or worker id
    val email: String,
    val displayName: String,
    val photoUrl: String?,
    val isActive: Boolean = false,
    val totalQuotaBytes: Long = 0L,
    val usedQuotaBytes: Long = 0L,
    val addedAt: Long = System.currentTimeMillis(),
    val sourceType: String = AccountSourceType.GOOGLE_OAUTH.name,
    val workerBaseUrl: String? = null,
    val workerRootPrefix: String = "/0:",
    val workerLastNodeIndex: Int? = null,
    val hasWorkerAdminKey: Boolean = false,
    val workerDiscoveredNodes: String = "",
    val workerSelectedNodeIndex: Int? = null,
    val workerCustomStartPath: String? = null,
    val workerIsDirectBackend: Boolean = false,
    val hasWorkerNodeAuth: Boolean = false
)

fun String.toNodeIndexList(): List<Int> =
    split(',')
        .mapNotNull { it.trim().toIntOrNull() }
        .filter { it >= 0 }
        .distinct()
        .sorted()

fun List<Int>.toNodeStorageString(): String =
    filter { it >= 0 }.distinct().sorted().joinToString(",")
