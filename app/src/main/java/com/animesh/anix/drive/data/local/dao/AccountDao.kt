package com.animesh.anix.drive.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.animesh.anix.drive.data.local.entity.DriveAccountEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AccountDao {

    @Query("SELECT * FROM drive_accounts ORDER BY addedAt ASC")
    fun getAllAccountsFlow(): Flow<List<DriveAccountEntity>>

    @Query("SELECT * FROM drive_accounts ORDER BY addedAt ASC")
    suspend fun getAllAccounts(): List<DriveAccountEntity>

    @Query("SELECT * FROM drive_accounts WHERE isActive = 1 LIMIT 1")
    fun getActiveAccountFlow(): Flow<DriveAccountEntity?>

    @Query("SELECT * FROM drive_accounts WHERE isActive = 1 LIMIT 1")
    suspend fun getActiveAccount(): DriveAccountEntity?

    @Query("SELECT * FROM drive_accounts WHERE id = :id LIMIT 1")
    suspend fun getAccountById(id: String): DriveAccountEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAccount(account: DriveAccountEntity)

    @Update
    suspend fun updateAccount(account: DriveAccountEntity)

    @Query("UPDATE drive_accounts SET isActive = CASE WHEN id = :accountId THEN 1 ELSE 0 END")
    suspend fun setActiveAccount(accountId: String)

    @Query("UPDATE drive_accounts SET totalQuotaBytes = :total, usedQuotaBytes = :used WHERE id = :accountId")
    suspend fun updateQuota(accountId: String, total: Long, used: Long)

    @Query("DELETE FROM drive_accounts WHERE id = :accountId")
    suspend fun deleteAccount(accountId: String)

    @Transaction
    suspend fun saveAndActivateAccount(account: DriveAccountEntity) {
        insertAccount(account)
        setActiveAccount(account.id)
    }
}
