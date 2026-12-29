package com.animesh.anix.drive.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.animesh.anix.drive.data.local.dao.AccountDao
import com.animesh.anix.drive.data.local.dao.CloneTaskDao
import com.animesh.anix.drive.data.local.dao.DownloadTaskDao
import com.animesh.anix.drive.data.local.dao.RecentViewDao
import com.animesh.anix.drive.data.local.entity.CloneTaskEntity
import com.animesh.anix.drive.data.local.entity.DownloadTaskEntity
import com.animesh.anix.drive.data.local.entity.DriveAccountEntity
import com.animesh.anix.drive.data.local.entity.RecentViewEntity

@Database(
    entities = [
        DriveAccountEntity::class,
        CloneTaskEntity::class,
        DownloadTaskEntity::class,
        RecentViewEntity::class
    ],
    version = 11,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun accountDao(): AccountDao
    abstract fun cloneTaskDao(): CloneTaskDao
    abstract fun downloadTaskDao(): DownloadTaskDao
    abstract fun recentViewDao(): RecentViewDao

    companion object {
        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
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
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE clone_tasks ADD COLUMN skipSourcePermissionGrant INTEGER NOT NULL DEFAULT 0"
                )
            }
        }

        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE drive_accounts ADD COLUMN sourceType TEXT NOT NULL DEFAULT 'GOOGLE_OAUTH'")
                db.execSQL("ALTER TABLE drive_accounts ADD COLUMN workerBaseUrl TEXT")
                db.execSQL("ALTER TABLE drive_accounts ADD COLUMN workerRootPrefix TEXT NOT NULL DEFAULT '/0:'")
                db.execSQL("ALTER TABLE drive_accounts ADD COLUMN workerLastNodeIndex INTEGER")
                db.execSQL("ALTER TABLE drive_accounts ADD COLUMN hasWorkerAdminKey INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE downloads ADD COLUMN directUrl TEXT")
                db.execSQL("ALTER TABLE downloads ADD COLUMN workerId TEXT")
                db.execSQL("ALTER TABLE downloads ADD COLUMN sourceType TEXT NOT NULL DEFAULT 'GOOGLE_OAUTH'")
            }
        }

        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE drive_accounts ADD COLUMN workerDiscoveredNodes TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE drive_accounts ADD COLUMN workerSelectedNodeIndex INTEGER")
                db.execSQL("ALTER TABLE drive_accounts ADD COLUMN workerCustomStartPath TEXT")
                db.execSQL("ALTER TABLE drive_accounts ADD COLUMN workerIsDirectBackend INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE drive_accounts ADD COLUMN hasWorkerNodeAuth INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS recent_views (
                        entryKey TEXT NOT NULL PRIMARY KEY,
                        sourceKind TEXT NOT NULL,
                        fileName TEXT NOT NULL,
                        mimeType TEXT NOT NULL,
                        fileExtension TEXT NOT NULL DEFAULT '',
                        fileCategory TEXT NOT NULL DEFAULT 'OTHER',
                        sizeBytes INTEGER NOT NULL DEFAULT 0,
                        lastViewedAtMs INTEGER NOT NULL DEFAULT 0,
                        viewCount INTEGER NOT NULL DEFAULT 1,
                        localUri TEXT,
                        isFromDownloads INTEGER NOT NULL DEFAULT 0,
                        driveFileId TEXT,
                        driveAccountId TEXT,
                        driveAccountEmail TEXT,
                        driveAccountDisplayName TEXT,
                        workerId TEXT,
                        workerLabel TEXT,
                        workerBaseUrl TEXT,
                        workerNodeIndex INTEGER,
                        workerPath TEXT,
                        shortcutTargetId TEXT,
                        shortcutTargetMimeType TEXT,
                        webViewLink TEXT,
                        thumbnailLink TEXT,
                        canDownload INTEGER NOT NULL DEFAULT 0,
                        canCopy INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE recent_views ADD COLUMN fallbackCachePath TEXT")
            }
        }

        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "drive_cloner.db"
                )
                    .addMigrations(MIGRATION_5_6)
                    .addMigrations(MIGRATION_6_7)
                    .addMigrations(MIGRATION_7_8)
                    .addMigrations(MIGRATION_8_9)
                    .addMigrations(MIGRATION_9_10)
                    .addMigrations(MIGRATION_10_11)
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
