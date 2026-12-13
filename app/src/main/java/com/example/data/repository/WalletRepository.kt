package com.example.data.repository

import com.example.data.local.PreferencesManager
import com.example.data.local.SyncLogEntity
import com.example.data.local.TransactionDao
import com.example.data.local.TransactionEntity
import com.example.data.local.WalletPreferences
import com.example.domain.FinancialCalculator
import com.example.domain.model.BalanceState
import com.example.domain.model.ImportResultSummary
import com.example.domain.model.TransactionSource
import com.example.domain.model.WalletTransaction
import com.example.sms.PasargadSmsParser
import com.example.sms.RawSmsMessage
import com.example.sms.SmsInboxDataSource
import com.example.sms.SmsParseResult
import com.example.util.CurrencyUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

sealed interface InboxSyncOutcome {
  data class Success(val summary: ImportResultSummary) : InboxSyncOutcome
  data object PermissionDenied : InboxSyncOutcome
  data class Error(val message: String) : InboxSyncOutcome
}

class WalletRepository(
  private val transactionDao: TransactionDao,
  private val preferencesManager: PreferencesManager,
  private val smsInboxDataSource: SmsInboxDataSource,
  private val onWidgetRefreshRequested: () -> Unit = {},
) {

  val transactionsFlow: Flow<List<WalletTransaction>> =
    transactionDao.observeAllTransactions().map { list -> list.map { it.toDomain() } }

  val preferencesFlow: Flow<WalletPreferences> = preferencesManager.preferencesFlow

  val recentSyncLogsFlow: Flow<List<SyncLogEntity>> = transactionDao.observeRecentSyncLogs()

  suspend fun getCurrentBalanceState(
    referenceTimeMillis: Long = System.currentTimeMillis(),
  ): BalanceState =
    withContext(Dispatchers.IO) {
      val txs = transactionDao.getAllTransactionsOnce().map { it.toDomain() }
      FinancialCalculator.computeBalanceState(txs, referenceTimeMillis)
    }

  suspend fun getCurrentPreferences(): WalletPreferences = preferencesManager.getCurrentPreferences()

  suspend fun importManualSmsText(rawText: String): ImportResultSummary =
    withContext(Dispatchers.IO) {
      val now = System.currentTimeMillis()
      val results =
        PasargadSmsParser.parseMultiple(
          bulkText = rawText,
          senderAddress = "بانک پاسارگاد",
          receivedAtMillis = now,
          source = TransactionSource.SMS_MANUAL,
        )
      persistParsedResults(results, TransactionSource.SMS_MANUAL, now)
    }

  suspend fun processIncomingSms(
    senderAddress: String,
    rawBody: String,
    receivedAtMillis: Long,
  ): ImportResultSummary =
    withContext(Dispatchers.IO) {
      val result =
        PasargadSmsParser.parse(
          rawBody = rawBody,
          senderAddress = senderAddress,
          receivedAtMillis = receivedAtMillis,
          source = TransactionSource.SMS_LIVE,
          requirePasargadSignature = true,
        )
      persistParsedResults(listOf(result), TransactionSource.SMS_LIVE, receivedAtMillis)
    }

  suspend fun syncFromInbox(limit: Int = 500): InboxSyncOutcome =
    withContext(Dispatchers.IO) {
      if (!smsInboxDataSource.hasReadSmsPermission()) {
        return@withContext InboxSyncOutcome.PermissionDenied
      }
      return@withContext try {
        val rawMessages: List<RawSmsMessage> = smsInboxDataSource.readRecentInboxMessages(limit)
        val parsedResults =
          rawMessages
            .filter { PasargadSmsParser.isPasargadMessage(it.address, it.body) }
            .map { msg ->
              PasargadSmsParser.parse(
                rawBody = msg.body,
                senderAddress = msg.address,
                receivedAtMillis = msg.dateMillis,
                source = TransactionSource.SMS_INBOX,
                requirePasargadSignature = true,
              )
            }
        val now = System.currentTimeMillis()
        val summary = persistParsedResults(parsedResults, TransactionSource.SMS_INBOX, now)
        preferencesManager.setLastSyncTimestamp(now)
        InboxSyncOutcome.Success(summary)
      } catch (_: SecurityException) {
        InboxSyncOutcome.PermissionDenied
      } catch (e: Exception) {
        InboxSyncOutcome.Error("خطا در همگام‌سازی پیامک‌ها")
      }
    }

  private suspend fun persistParsedResults(
    results: List<SmsParseResult>,
    source: TransactionSource,
    timestampMillis: Long,
  ): ImportResultSummary {
    val parsedTransactions = mutableListOf<WalletTransaction>()
    var ignoredCount = 0

    for (item in results) {
      when (item) {
        is SmsParseResult.Parsed -> parsedTransactions.add(item.transaction)
        is SmsParseResult.Ignored -> ignoredCount++
      }
    }

    var newlyImported = 0
    var duplicateCount = 0
    var latestBalance: Long? = null

    if (parsedTransactions.isNotEmpty()) {
      // Also deduplicate within the same batch before hitting SQLite
      val seenInBatch = HashSet<String>()
      val entitiesToInsert = mutableListOf<TransactionEntity>()
      for (tx in parsedTransactions) {
        if (seenInBatch.add(tx.fingerprint)) {
          entitiesToInsert.add(TransactionEntity.fromDomain(tx))
        } else {
          duplicateCount++
        }
      }

      val insertRowIds = transactionDao.insertAllIgnore(entitiesToInsert)
      for (idx in insertRowIds.indices) {
        if (insertRowIds[idx] != -1L) {
          newlyImported++
          val bal = entitiesToInsert[idx].balanceAfterRials
          if (bal != null) latestBalance = bal
        } else {
          duplicateCount++
        }
      }

      if (newlyImported > 0 || duplicateCount > 0) {
        transactionDao.insertSyncLog(
          SyncLogEntity(
            syncedAtMillis = timestampMillis,
            source = source.name,
            importedCount = newlyImported,
            duplicateCount = duplicateCount,
          )
        )
      }

      if (newlyImported > 0) {
        onWidgetRefreshRequested()
      }
    }

    return ImportResultSummary(
      totalMessagesDetected = results.size,
      newlyImportedCount = newlyImported,
      duplicateCount = duplicateCount,
      ignoredOrInvalidCount = ignoredCount,
      latestImportedBalanceRials = latestBalance,
    )
  }

  suspend fun deleteTransactionById(id: Long) =
    withContext(Dispatchers.IO) {
      transactionDao.deleteById(id)
      onWidgetRefreshRequested()
    }

  suspend fun clearAllLocalData() =
    withContext(Dispatchers.IO) {
      transactionDao.deleteAllTransactions()
      transactionDao.deleteAllSyncLogs()
      preferencesManager.setLastSyncTimestamp(0L)
      onWidgetRefreshRequested()
    }

  suspend fun setCurrencyUnit(unit: CurrencyUnit) {
    preferencesManager.setCurrencyUnit(unit)
    onWidgetRefreshRequested()
  }

  suspend fun setAutoSyncEnabled(enabled: Boolean) {
    preferencesManager.setAutoSyncEnabled(enabled)
  }

  suspend fun setHideBalance(hidden: Boolean) {
    preferencesManager.setHideBalance(hidden)
  }

  suspend fun setWidgetShowTodayExpense(show: Boolean) {
    preferencesManager.setWidgetShowTodayExpense(show)
    onWidgetRefreshRequested()
  }
}
