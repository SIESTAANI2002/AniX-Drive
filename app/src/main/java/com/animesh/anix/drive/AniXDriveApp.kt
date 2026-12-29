package com.animesh.anix.drive

import android.app.Application
import com.animesh.anix.drive.di.AppContainer

class AniXDriveApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        com.animesh.anix.drive.ui.theme.ThemeManager.init(this)
        container = AppContainer(this)
        com.animesh.anix.drive.data.cache.CacheCleanupManager.cleanExpiredCachesAsync(this, force = true)
    }
}
