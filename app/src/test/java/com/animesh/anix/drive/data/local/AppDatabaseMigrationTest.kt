package com.animesh.anix.drive.data.local

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.animesh.anix.drive.data.download.DownloadStatus
import com.animesh.anix.drive.data.local.entity.DownloadTaskEntity
import com.animesh.anix.drive.data.local.entity.DriveAccountEntity
import com.animesh.anix.drive.domain.model.AccountSourceType
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppDatabaseMigrationTest {

    @Test
    fun migration7To8_preservesGoogleDataAndSupportsWorkerAccountsAndDownloads() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "migration_7_8_test.db"
        context.deleteDatabase(dbName)

        val callback = object : SupportSQLiteOpenHelper.Callback(7) {
            override fun onCreate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS drive_accounts (
                        id TEXT NOT NULL PRIMARY KEY,
                        email TEXT NOT NULL,
                        displayName TEXT NOT NULL,
                        photoUrl TEXT,
                        isActive INTEGER NOT NULL,
                        totalQuotaBytes INTEGER NOT NULL,
                        usedQuotaBytes INTEGER NOT NULL,
                        addedAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS clone_tasks (
                        id TEXT NOT NULL PRIMARY KEY,
                        sourceAccountId TEXT NOT NULL,
                        sourceAccountEmail TEXT NOT NULL,
                        targetAccountId TEXT NOT NULL,
                        targetAccountEmail TEXT NOT NULL,
                        sourceFileId TEXT NOT NULL,
                        sourceFileName TEXT NOT NULL,
                        sourceMimeType TEXT NOT NULL,
                        isFolder INTEGER NOT NULL,
                        skipSourcePermissionGrant INTEGER NOT NULL,
                        targetFolderId TEXT NOT NULL,
                        targetFolderName TEXT NOT NULL,
                        status TEXT NOT NULL,
                        progressPercent INTEGER NOT NULL,
                        currentStepMessage TEXT NOT NULL,
                        errorMessage TEXT,
                        totalItems INTEGER NOT NULL,
                        completedItems INTEGER NOT NULL,
                        totalBytes INTEGER NOT NULL,
                        copiedBytes INTEGER NOT NULL,
                        transferSpeed TEXT NOT NULL,
                        etaFormatted TEXT NOT NULL,
                        currentAction TEXT NOT NULL,
                        currentFile TEXT NOT NULL,
                        targetCreatedItemId TEXT,
                        failedFilesJson TEXT,
                        createdAt INTEGER NOT NULL,
                        completedAt INTEGER
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS downloads (
                        id TEXT NOT NULL PRIMARY KEY,
                        driveFileId TEXT NOT NULL,
                        accountId TEXT NOT NULL,
                        fileName TEXT NOT NULL,
                        mimeType TEXT NOT NULL,
                        filePath TEXT NOT NULL,
                        totalBytes INTEGER NOT NULL,
                        downloadedBytes INTEGER NOT NULL,
                        speedBps INTEGER NOT NULL,
                        etaSeconds INTEGER NOT NULL,
                        status TEXT NOT NULL,
                        errorMessage TEXT,
                        createdAt INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }

            override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
        }

        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(callback)
                .build()
        )

        helper.writableDatabase.use { v7Db ->
            v7Db.execSQL(
                """
                INSERT INTO drive_accounts (id, email, displayName, photoUrl, isActive, totalQuotaBytes, usedQuotaBytes, addedAt)
                VALUES ('user@gmail.com', 'user@gmail.com', 'Test User', NULL, 1, 15000000000, 1024, 1000)
                """.trimIndent()
            )
            v7Db.execSQL(
                """
                INSERT INTO downloads (id, driveFileId, accountId, fileName, mimeType, filePath, totalBytes, downloadedBytes, speedBps, etaSeconds, status, errorMessage, createdAt, updatedAt)
                VALUES ('dl_legacy', 'file_1', 'user@gmail.com', 'notes.pdf', 'application/pdf', '/tmp/notes.pdf', 1000, 1000, 0, 0, 'COMPLETED', NULL, 1000, 2000)
                """.trimIndent()
            )
        }
        helper.close()

        val roomDb = Room.databaseBuilder(context, AppDatabase::class.java, dbName)
            .addMigrations(
                AppDatabase.MIGRATION_7_8,
                AppDatabase.MIGRATION_8_9,
                AppDatabase.MIGRATION_9_10,
                AppDatabase.MIGRATION_10_11
            )
            .allowMainThreadQueries()
            .build()

        try {
            val migratedAccount = roomDb.accountDao().getAccountById("user@gmail.com")!!
            assertEquals(AccountSourceType.GOOGLE_OAUTH.name, migratedAccount.sourceType)
            assertNull(migratedAccount.workerBaseUrl)
            assertEquals("/0:", migratedAccount.workerRootPrefix)
            assertFalse(migratedAccount.hasWorkerAdminKey)
            assertEquals("", migratedAccount.workerDiscoveredNodes)
            assertNull(migratedAccount.workerSelectedNodeIndex)
            assertNull(migratedAccount.workerCustomStartPath)
            assertFalse(migratedAccount.workerIsDirectBackend)
            assertFalse(migratedAccount.hasWorkerNodeAuth)

            val migratedDownload = roomDb.downloadTaskDao().getById("dl_legacy")!!
            assertEquals(AccountSourceType.GOOGLE_OAUTH.name, migratedDownload.sourceType)
            assertNull(migratedDownload.directUrl)
            assertNull(migratedDownload.workerId)

            val workerAccount = DriveAccountEntity(
                id = "worker_cdn1",
                email = "cdn1.example.com",
                displayName = "Anime CDN 1",
                photoUrl = null,
                isActive = false,
                sourceType = AccountSourceType.CLOUDFLARE_WORKER.name,
                workerBaseUrl = "https://cdn1.example.com",
                workerRootPrefix = "/2:",
                workerLastNodeIndex = 2,
                hasWorkerAdminKey = true,
                workerDiscoveredNodes = "0,1,2",
                workerSelectedNodeIndex = 1,
                workerCustomStartPath = "/Ongoing/",
                workerIsDirectBackend = false,
                hasWorkerNodeAuth = true
            )
            roomDb.accountDao().insertAccount(workerAccount)

            val workerDownload = DownloadTaskEntity(
                id = "dl_worker_1",
                driveFileId = "file_worker_9",
                accountId = "worker_cdn1",
                fileName = "Movie.mkv",
                mimeType = "video/x-matroska",
                filePath = "/tmp/Movie.mkv",
                totalBytes = 5000L,
                status = DownloadStatus.QUEUED.name,
                directUrl = "https://cdn1.example.com/?a=download&id=file_worker_9&name=TW92aWUubWt2",
                workerId = "worker_cdn1",
                sourceType = AccountSourceType.CLOUDFLARE_WORKER.name
            )
            roomDb.downloadTaskDao().insert(workerDownload)

            val loadedWorker = roomDb.accountDao().getAccountById("worker_cdn1")!!
            assertEquals("https://cdn1.example.com", loadedWorker.workerBaseUrl)
            assertEquals("/2:", loadedWorker.workerRootPrefix)
            assertEquals(2, loadedWorker.workerLastNodeIndex)
            assertTrue(loadedWorker.hasWorkerAdminKey)
            assertEquals("0,1,2", loadedWorker.workerDiscoveredNodes)
            assertEquals(1, loadedWorker.workerSelectedNodeIndex)
            assertEquals("/Ongoing/", loadedWorker.workerCustomStartPath)
            assertFalse(loadedWorker.workerIsDirectBackend)
            assertTrue(loadedWorker.hasWorkerNodeAuth)

            val loadedWorkerTask = roomDb.downloadTaskDao().getById("dl_worker_1")!!.toDownloadTask()
            assertEquals(AccountSourceType.CLOUDFLARE_WORKER, loadedWorkerTask.sourceType)
            assertEquals("worker_cdn1", loadedWorkerTask.workerId)
            assertEquals(
                "https://cdn1.example.com/?a=download&id=file_worker_9&name=TW92aWUubWt2",
                loadedWorkerTask.directUrl
            )
        } finally {
            roomDb.close()
            context.deleteDatabase(dbName)
        }
    }
}
