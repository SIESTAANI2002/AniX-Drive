package com.animesh.anix.drive.ui.explorer

import android.content.Context
import android.content.SharedPreferences

import java.util.concurrent.ConcurrentHashMap

class LastOpenedMarkerStore(
    private val prefs: SharedPreferences? = null
) {
    constructor(context: Context) : this(
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    )

    private val inMemoryFallback = ConcurrentHashMap<String, String>()

    fun recordLastOpened(
        accountId: String?,
        tab: DriveTab,
        folderId: String,
        itemId: String
    ) {
        if (itemId.isBlank()) return
        val key = buildFolderKey(accountId, tab, folderId)
        inMemoryFallback[key] = itemId
        prefs?.edit()?.putString(key, itemId)?.apply()
    }

    fun getLastOpenedItemId(
        accountId: String?,
        tab: DriveTab,
        folderId: String
    ): String? {
        val key = buildFolderKey(accountId, tab, folderId)
        return prefs?.getString(key, null) ?: inMemoryFallback[key]
    }

    fun clearAll() {
        inMemoryFallback.clear()
        prefs?.edit()?.clear()?.apply()
    }

    companion object {
        private const val PREFS_NAME = "drive_last_opened_markers"

        fun buildFolderKey(
            accountId: String?,
            tab: DriveTab,
            folderId: String
        ): String {
            val safeAccount = accountId?.takeIf { it.isNotBlank() } ?: "default"
            val normalizedFolder = if (folderId.isBlank() || folderId == "root") {
                "root_${tab.name}"
            } else {
                folderId
            }
            return "$safeAccount::$normalizedFolder"
        }
    }
}
