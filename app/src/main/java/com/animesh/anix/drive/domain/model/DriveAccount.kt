package com.animesh.anix.drive.domain.model

import java.net.URI
import java.util.Locale

enum class AccountSourceType {
    GOOGLE_OAUTH,
    CLOUDFLARE_WORKER;

    companion object {
        fun fromStorage(raw: String?): AccountSourceType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: GOOGLE_OAUTH
    }
}

data class DriveAccount(
    val id: String,
    val email: String,
    val displayName: String,
    val photoUrl: String?,
    val isActive: Boolean,
    val totalQuotaBytes: Long = 0L,
    val usedQuotaBytes: Long = 0L,
    val sourceType: AccountSourceType = AccountSourceType.GOOGLE_OAUTH,
    val workerBaseUrl: String? = null,
    val workerRootPrefix: String = "/0:",
    val workerLastNodeIndex: Int? = null,
    val hasWorkerAdminKey: Boolean = false,
    val workerDiscoveredNodes: List<Int> = emptyList(),
    val workerSelectedNodeIndex: Int? = null,
    val workerCustomStartPath: String? = null,
    val workerIsDirectBackend: Boolean = false,
    val hasWorkerNodeAuth: Boolean = false
) {
    val isAllWorkersMode: Boolean
        get() = id == ALL_WORKERS_VIRTUAL_ID

    val isCloudflareWorker: Boolean
        get() = sourceType == AccountSourceType.CLOUDFLARE_WORKER

    val isGoogleAccount: Boolean
        get() = sourceType == AccountSourceType.GOOGLE_OAUTH

    val sourceHost: String?
        get() = workerBaseUrl?.let { raw ->
            runCatching { URI(raw).host }.getOrNull()?.takeIf { it.isNotBlank() }
        }

    val workerHostLabel: String
        get() = if (isAllWorkersMode) {
            workerBaseUrl?.takeIf { it.isNotBlank() } ?: "All Workers"
        } else {
            sourceHost ?: workerBaseUrl?.takeIf { it.isNotBlank() } ?: email
        }

    val effectiveWorkerNodeIndex: Int?
        get() = workerSelectedNodeIndex ?: workerLastNodeIndex

    val usedPercentage: Float
        get() = if (totalQuotaBytes > 0) (usedQuotaBytes.toFloat() / totalQuotaBytes.toFloat()).coerceIn(0f, 1f) else 0f

    val formattedQuota: String
        get() {
            if (isAllWorkersMode) {
                val nodesCount = workerDiscoveredNodes.size
                return buildList {
                    add(workerHostLabel)
                    if (nodesCount > 0) add("$nodesCount Nodes")
                }.joinToString(" • ")
            }
            if (isCloudflareWorker) {
                val nodeSummary = when {
                    workerSelectedNodeIndex != null -> "Node #$workerSelectedNodeIndex"
                    workerDiscoveredNodes.size > 1 -> "${workerDiscoveredNodes.size} Nodes (Merged)"
                    workerDiscoveredNodes.size == 1 -> "Node #${workerDiscoveredNodes.first()}"
                    workerLastNodeIndex != null -> "Node #$workerLastNodeIndex"
                    else -> null
                }
                val subpath = workerCustomStartPath?.trim()?.takeIf { it.isNotBlank() && it != "/" }
                val parts = buildList {
                    add("Root $workerRootPrefix")
                    if (subpath != null) add(subpath)
                    if (nodeSummary != null) add(nodeSummary)
                }
                return parts.joinToString(" • ")
            }
            if (totalQuotaBytes <= 0) return "Unlimited / Unknown"
            return "$formattedUsed of $formattedTotal used"
        }

    val formattedUsed: String
        get() = formatDriveStorageBytes(usedQuotaBytes)

    val formattedTotal: String
        get() {
            if (totalQuotaBytes <= 0) return "15 GB"
            return formatDriveStorageBytes(totalQuotaBytes)
        }

    companion object {
        const val ALL_WORKERS_VIRTUAL_ID = "__all_workers_merged__"

        fun allWorkersVirtual(workers: List<DriveAccount>): DriveAccount {
            val allNodes = workers.flatMap { it.workerDiscoveredNodes }.distinct().sorted()
            val hosts = workers.map { it.workerHostLabel }.distinct()
            val summaryHost = when {
                hosts.isEmpty() -> "All Workers"
                hosts.size <= 2 -> hosts.joinToString(" + ")
                else -> "${workers.size} Worker Domains"
            }
            return DriveAccount(
                id = ALL_WORKERS_VIRTUAL_ID,
                email = summaryHost,
                displayName = "All Workers (${workers.size})",
                photoUrl = null,
                isActive = true,
                sourceType = AccountSourceType.CLOUDFLARE_WORKER,
                workerBaseUrl = summaryHost,
                workerRootPrefix = "/0:",
                workerDiscoveredNodes = allNodes,
                workerSelectedNodeIndex = null,
                hasWorkerAdminKey = workers.any { it.hasWorkerAdminKey },
                hasWorkerNodeAuth = workers.any { it.hasWorkerNodeAuth }
            )
        }
    }
}

fun formatDriveStorageBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 GB"
    val gb = bytes.toDouble() / (1024.0 * 1024.0 * 1024.0)
    return when {
        gb >= 1000.0 -> String.format(Locale.US, "%.1f TB", gb / 1024.0)
        gb >= 1.0 -> String.format(Locale.US, "%.1f GB", gb)
        else -> {
            val mb = bytes.toDouble() / (1024.0 * 1024.0)
            String.format(Locale.US, "%.0f MB", mb)
        }
    }
}

fun formatCompactStorageQuota(bytes: Long): String {
    if (bytes <= 0L) return "Unlimited"
    val gb = bytes.toDouble() / (1024.0 * 1024.0 * 1024.0)
    return when {
        gb >= 1000.0 -> {
            val tb = gb / 1024.0
            if (kotlin.math.abs(tb - kotlin.math.round(tb)) < 0.05) {
                "${kotlin.math.round(tb).toInt()}TB"
            } else {
                String.format(Locale.US, "%.1fTB", tb)
            }
        }
        gb >= 1.0 -> {
            if (kotlin.math.abs(gb - kotlin.math.round(gb)) < 0.05) {
                "${kotlin.math.round(gb).toInt()}GB"
            } else {
                String.format(Locale.US, "%.1fGB", gb)
            }
        }
        else -> {
            val mb = (bytes.toDouble() / (1024.0 * 1024.0)).coerceAtLeast(1.0)
            "${kotlin.math.round(mb).toInt()}MB"
        }
    }
}
