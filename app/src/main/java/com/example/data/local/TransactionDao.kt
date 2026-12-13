package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {

  @Query("SELECT * FROM transactions ORDER BY timestamp_millis DESC, id DESC")
  fun observeAllTransactions(): Flow<List<TransactionEntity>>

  @Query("SELECT * FROM transactions ORDER BY timestamp_millis DESC, id DESC")
  suspend fun getAllTransactionsOnce(): List<TransactionEntity>

  @Query("SELECT EXISTS(SELECT 1 FROM transactions WHERE fingerprint = :fingerprint)")
  suspend fun existsByFingerprint(fingerprint: String): Boolean

  /**
   * Uses IGNORE conflict strategy against the unique fingerprint index so duplicate
   * transactions are never overwritten or counted twice. Returns -1L when ignored.
   */
  @Insert(onConflict = OnConflictStrategy.IGNORE)
  suspend fun insertIgnore(entity: TransactionEntity): Long

  @Insert(onConflict = OnConflictStrategy.IGNORE)
  suspend fun insertAllIgnore(entities: List<TransactionEntity>): List<Long>

  @Query("SELECT * FROM transactions WHERE id = :id LIMIT 1")
  suspend fun getById(id: Long): TransactionEntity?

  @Query("DELETE FROM transactions WHERE id = :id")
  suspend fun deleteById(id: Long)

  @Query("DELETE FROM transactions")
  suspend fun deleteAllTransactions()

  @Insert
  suspend fun insertSyncLog(log: SyncLogEntity): Long

  @Query("SELECT * FROM sync_logs ORDER BY synced_at_millis DESC LIMIT 20")
  fun observeRecentSyncLogs(): Flow<List<SyncLogEntity>>

  @Query("DELETE FROM sync_logs")
  suspend fun deleteAllSyncLogs()
}
