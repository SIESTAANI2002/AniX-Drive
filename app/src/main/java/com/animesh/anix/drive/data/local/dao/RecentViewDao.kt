package com.animesh.anix.drive.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.animesh.anix.drive.data.local.entity.RecentViewEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface RecentViewDao {
    @Query("SELECT * FROM recent_views ORDER BY lastViewedAtMs DESC LIMIT 300")
    fun observeAll(): Flow<List<RecentViewEntity>>

    @Query("SELECT * FROM recent_views ORDER BY lastViewedAtMs DESC LIMIT 300")
    suspend fun getAllOnce(): List<RecentViewEntity>

    @Query("SELECT * FROM recent_views WHERE entryKey = :entryKey LIMIT 1")
    suspend fun getByKey(entryKey: String): RecentViewEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: RecentViewEntity)

    @Transaction
    suspend fun recordView(entity: RecentViewEntity) {
        val existing = getByKey(entity.entryKey)
        val updated = if (existing != null) {
            entity.copy(
                viewCount = existing.viewCount + 1,
                lastViewedAtMs = maxOf(entity.lastViewedAtMs, existing.lastViewedAtMs),
                sizeBytes = if (entity.sizeBytes > 0L) entity.sizeBytes else existing.sizeBytes,
                driveAccountEmail = entity.driveAccountEmail ?: existing.driveAccountEmail,
                driveAccountDisplayName = entity.driveAccountDisplayName ?: existing.driveAccountDisplayName,
                workerLabel = entity.workerLabel ?: existing.workerLabel,
                thumbnailLink = entity.thumbnailLink ?: existing.thumbnailLink,
                fallbackCachePath = entity.fallbackCachePath ?: existing.fallbackCachePath
            )
        } else {
            entity
        }
        insert(updated)
    }

    @Query("UPDATE recent_views SET lastViewedAtMs = :timestampMs, viewCount = viewCount + 1 WHERE entryKey = :entryKey")
    suspend fun touchViewed(entryKey: String, timestampMs: Long)

    @Query("DELETE FROM recent_views WHERE entryKey = :entryKey")
    suspend fun deleteByKey(entryKey: String)

    @Query("DELETE FROM recent_views")
    suspend fun deleteAll()
}
