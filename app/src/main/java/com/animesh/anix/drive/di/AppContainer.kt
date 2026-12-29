package com.animesh.anix.drive.di

import android.content.Context
import androidx.work.Data
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.animesh.anix.drive.data.local.AppDatabase
import com.animesh.anix.drive.data.download.DownloadManager
import com.animesh.anix.drive.data.local.security.EncryptedTokenStorage
import com.animesh.anix.drive.data.remote.CloudflareWorkerClient
import com.animesh.anix.drive.data.remote.DriveApiService
import com.animesh.anix.drive.data.remote.OAuthApiService
import com.animesh.anix.drive.data.remote.TokenManager
import com.animesh.anix.drive.data.repository.AuthRepository
import com.animesh.anix.drive.data.repository.ClonerRepository
import com.animesh.anix.drive.data.repository.DriveRepository
import com.animesh.anix.drive.data.repository.RecentHistoryRepository
import com.animesh.anix.drive.data.upload.UploadManager
import com.animesh.anix.drive.data.util.DailyQuotaManager
import com.animesh.anix.drive.worker.CloneWorker
import com.animesh.anix.drive.worker.NotificationHelper
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

class AppContainer(private val context: Context) {

    val database: AppDatabase by lazy {
        AppDatabase.getInstance(context)
    }

    val tokenStorage: EncryptedTokenStorage by lazy {
        EncryptedTokenStorage(context)
    }

    val notificationHelper: NotificationHelper by lazy {
        NotificationHelper(context)
    }

    val downloadManager: DownloadManager by lazy {
        DownloadManager(
            context = context,
            dao = database.downloadTaskDao(),
            tokenManager = tokenManager,
            workManager = WorkManager.getInstance(context),
            notifications = notificationHelper,
            accountDao = database.accountDao()
        )
    }

    val dailyQuotaManager: DailyQuotaManager by lazy {
        DailyQuotaManager(context)
    }

    private val moshi: Moshi by lazy {
        Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }

    private val okHttpClient: OkHttpClient by lazy {
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        }
        OkHttpClient.Builder()
            .addInterceptor(logging)
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .build()
    }

    val driveApiService: DriveApiService by lazy {
        Retrofit.Builder()
            .baseUrl("https://www.googleapis.com/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(DriveApiService::class.java)
    }

    val oAuthApiService: OAuthApiService by lazy {
        Retrofit.Builder()
            .baseUrl("https://oauth2.googleapis.com/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(OAuthApiService::class.java)
    }

    val tokenManager: TokenManager by lazy {
        TokenManager(
            context = context,
            accountDao = database.accountDao(),
            tokenStorage = tokenStorage,
            oAuthApiService = oAuthApiService
        )
    }

    val cloudflareWorkerClient: CloudflareWorkerClient by lazy {
        CloudflareWorkerClient(
            tokenStorage = tokenStorage,
            baseHttpClient = okHttpClient.newBuilder()
                .followRedirects(false)
                .build()
        )
    }

    val authRepository: AuthRepository by lazy {
        AuthRepository(
            accountDao = database.accountDao(),
            tokenStorage = tokenStorage,
            tokenManager = tokenManager,
            driveApiService = driveApiService,
            oAuthApiService = oAuthApiService,
            cloudflareWorkerClient = cloudflareWorkerClient
        )
    }

    val driveRepository: DriveRepository by lazy {
        DriveRepository(
            context = context,
            driveApiService = driveApiService,
            tokenManager = tokenManager,
            accountDao = database.accountDao(),
            cloudflareWorkerClient = cloudflareWorkerClient
        )
    }

    val uploadManager: UploadManager by lazy {
        UploadManager(
            context = context,
            tokenManager = tokenManager
        )
    }

    val clonerRepository: ClonerRepository by lazy {
        ClonerRepository(
            cloneTaskDao = database.cloneTaskDao(),
            driveApiService = driveApiService,
            tokenManager = tokenManager,
            dailyQuotaManager = dailyQuotaManager
        )
    }

    val recentHistoryRepository: RecentHistoryRepository by lazy {
        RecentHistoryRepository(
            recentViewDao = database.recentViewDao(),
            context = context
        )
    }

    fun enqueueCloneTask(taskId: String, fileName: String, targetEmail: String) {
        val inputData = Data.Builder()
            .putString(CloneWorker.KEY_TASK_ID, taskId)
            .putString(CloneWorker.KEY_FILE_NAME, fileName)
            .putString(CloneWorker.KEY_TARGET_EMAIL, targetEmail)
            .build()

        val workRequest = OneTimeWorkRequestBuilder<CloneWorker>()
            .setInputData(inputData)
            .addTag("clone_task_$taskId")
            .build()

        WorkManager.getInstance(context).enqueue(workRequest)
    }

    fun cancelCloneTask(taskId: String) {
        WorkManager.getInstance(context).cancelAllWorkByTag("clone_task_$taskId")
    }
}
