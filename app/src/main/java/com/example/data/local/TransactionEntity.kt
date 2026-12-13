package com.example.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.domain.model.TransactionCategory
import com.example.domain.model.TransactionSource
import com.example.domain.model.TransactionType
import com.example.domain.model.WalletTransaction

@Entity(
  tableName = "transactions",
  indices = [
    Index(value = ["fingerprint"], unique = true),
    Index(value = ["timestamp_millis"]),
    Index(value = ["jalali_year", "jalali_month", "jalali_day"]),
  ],
)
data class TransactionEntity(
  @PrimaryKey(autoGenerate = true)
  val id: Long = 0L,
  @ColumnInfo(name = "fingerprint")
  val fingerprint: String,
  @ColumnInfo(name = "type")
  val type: String,
  @ColumnInfo(name = "amount_rials")
  val amountRials: Long,
  @ColumnInfo(name = "balance_after_rials")
  val balanceAfterRials: Long?,
  @ColumnInfo(name = "has_verified_balance")
  val hasVerifiedBalance: Boolean,
  @ColumnInfo(name = "account_number")
  val accountNumber: String?,
  @ColumnInfo(name = "timestamp_millis")
  val timestampMillis: Long,
  @ColumnInfo(name = "jalali_date_text")
  val jalaliDateText: String,
  @ColumnInfo(name = "jalali_time_text")
  val jalaliTimeText: String,
  @ColumnInfo(name = "jalali_year")
  val jalaliYear: Int,
  @ColumnInfo(name = "jalali_month")
  val jalaliMonth: Int,
  @ColumnInfo(name = "jalali_day")
  val jalaliDay: Int,
  @ColumnInfo(name = "category")
  val category: String,
  @ColumnInfo(name = "description")
  val description: String,
  @ColumnInfo(name = "sender_address")
  val senderAddress: String,
  @ColumnInfo(name = "raw_sms_body")
  val rawSmsBody: String,
  @ColumnInfo(name = "source")
  val source: String,
  @ColumnInfo(name = "created_at_millis")
  val createdAtMillis: Long,
) {
  fun toDomain(): WalletTransaction {
    val parsedType = runCatching { TransactionType.valueOf(type) }.getOrDefault(TransactionType.WITHDRAWAL)
    val parsedCategory =
      runCatching { TransactionCategory.valueOf(category) }.getOrDefault(TransactionCategory.OTHER)
    val parsedSource =
      runCatching { TransactionSource.valueOf(source) }.getOrDefault(TransactionSource.SMS_MANUAL)
    return WalletTransaction(
      id = id,
      fingerprint = fingerprint,
      type = parsedType,
      amountRials = amountRials,
      balanceAfterRials = balanceAfterRials,
      hasVerifiedBalance = hasVerifiedBalance && balanceAfterRials != null,
      accountNumber = accountNumber,
      timestampMillis = timestampMillis,
      jalaliDateText = jalaliDateText,
      jalaliTimeText = jalaliTimeText,
      jalaliYear = jalaliYear,
      jalaliMonth = jalaliMonth,
      jalaliDay = jalaliDay,
      category = parsedCategory,
      description = description,
      senderAddress = senderAddress,
      rawSmsBody = rawSmsBody,
      source = parsedSource,
      createdAtMillis = createdAtMillis,
    )
  }

  companion object {
    fun fromDomain(tx: WalletTransaction): TransactionEntity =
      TransactionEntity(
        id = tx.id,
        fingerprint = tx.fingerprint,
        type = tx.type.name,
        amountRials = tx.amountRials,
        balanceAfterRials = tx.balanceAfterRials,
        hasVerifiedBalance = tx.hasVerifiedBalance && tx.balanceAfterRials != null,
        accountNumber = tx.accountNumber,
        timestampMillis = tx.timestampMillis,
        jalaliDateText = tx.jalaliDateText,
        jalaliTimeText = tx.jalaliTimeText,
        jalaliYear = tx.jalaliYear,
        jalaliMonth = tx.jalaliMonth,
        jalaliDay = tx.jalaliDay,
        category = tx.category.name,
        description = tx.description,
        senderAddress = tx.senderAddress,
        rawSmsBody = tx.rawSmsBody,
        source = tx.source.name,
        createdAtMillis = tx.createdAtMillis,
      )
  }
}

@Entity(tableName = "sync_logs")
data class SyncLogEntity(
  @PrimaryKey(autoGenerate = true)
  val id: Long = 0L,
  @ColumnInfo(name = "synced_at_millis")
  val syncedAtMillis: Long,
  @ColumnInfo(name = "source")
  val source: String,
  @ColumnInfo(name = "imported_count")
  val importedCount: Int,
  @ColumnInfo(name = "duplicate_count")
  val duplicateCount: Int,
)
