package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.SyncLogEntity
import com.example.data.local.WalletPreferences
import com.example.data.repository.InboxSyncOutcome
import com.example.data.repository.WalletRepository
import com.example.domain.FinancialCalculator
import com.example.domain.model.BalanceHistoryPoint
import com.example.domain.model.BalanceState
import com.example.domain.model.CategoryBreakdown
import com.example.domain.model.DailyFlowSummary
import com.example.domain.model.TransactionType
import com.example.domain.model.WalletTransaction
import com.example.util.CurrencyUnit
import com.example.util.PersianNumberFormatter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class TransactionFilter(val label: String) {
  ALL("همه"),
  DEPOSIT("واریز"),
  WITHDRAWAL("برداشت"),
  WITH_BALANCE("دارای مانده"),
}

data class PermissionStatus(
  val hasReadSms: Boolean = false,
  val hasReceiveSms: Boolean = false,
) {
  val allGranted: Boolean get() = hasReadSms && hasReceiveSms
}

data class WalletUiState(
  val isLoading: Boolean = true,
  val isSyncing: Boolean = false,
  val transactions: List<WalletTransaction> = emptyList(),
  val filteredTransactions: List<WalletTransaction> = emptyList(),
  val balanceState: BalanceState = FinancialCalculator.computeBalanceState(emptyList()),
  val balanceHistory: List<BalanceHistoryPoint> = emptyList(),
  val dailySummaries: List<DailyFlowSummary> = emptyList(),
  val expenseCategories: List<CategoryBreakdown> = emptyList(),
  val preferences: WalletPreferences = WalletPreferences(),
  val syncLogs: List<SyncLogEntity> = emptyList(),
  val searchQuery: String = "",
  val activeFilter: TransactionFilter = TransactionFilter.ALL,
  val permissionStatus: PermissionStatus = PermissionStatus(),
  val selectedTransaction: WalletTransaction? = null,
  val isImportSheetOpen: Boolean = false,
  val feedbackMessage: String? = null,
)

private data class LocalUiControlState(
  val isSyncing: Boolean = false,
  val searchQuery: String = "",
  val activeFilter: TransactionFilter = TransactionFilter.ALL,
  val permissionStatus: PermissionStatus = PermissionStatus(),
  val selectedTransaction: WalletTransaction? = null,
  val isImportSheetOpen: Boolean = false,
  val feedbackMessage: String? = null,
)

class WalletViewModel(
  private val repository: WalletRepository,
) : ViewModel() {

  private val controlState = MutableStateFlow(LocalUiControlState())

  val uiState: StateFlow<WalletUiState> =
    combine(
      repository.transactionsFlow,
      repository.preferencesFlow,
      repository.recentSyncLogsFlow,
      controlState,
    ) { transactions, prefs, logs, controls ->
      val balanceState = FinancialCalculator.computeBalanceState(transactions)
      val filtered = applyFilters(transactions, controls.searchQuery, controls.activeFilter)
      val history = FinancialCalculator.computeBalanceHistory(transactions)
      val dailySummaries = FinancialCalculator.computeDailySummaries(transactions, limitDays = 7)
      val categories =
        FinancialCalculator.computeCategoryBreakdown(transactions, TransactionType.WITHDRAWAL)

      WalletUiState(
        isLoading = false,
        isSyncing = controls.isSyncing,
        transactions = transactions,
        filteredTransactions = filtered,
        balanceState = balanceState,
        balanceHistory = history,
        dailySummaries = dailySummaries,
        expenseCategories = categories,
        preferences = prefs,
        syncLogs = logs,
        searchQuery = controls.searchQuery,
        activeFilter = controls.activeFilter,
        permissionStatus = controls.permissionStatus,
        selectedTransaction = controls.selectedTransaction,
        isImportSheetOpen = controls.isImportSheetOpen,
        feedbackMessage = controls.feedbackMessage,
      )
    }.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5_000L),
      initialValue = WalletUiState(),
    )

  private fun applyFilters(
    transactions: List<WalletTransaction>,
    query: String,
    filter: TransactionFilter,
  ): List<WalletTransaction> {
    val normalizedQuery = PersianNumberFormatter.normalizePersianText(query).trim().lowercase()
    return transactions.filter { tx ->
      val matchesFilter =
        when (filter) {
          TransactionFilter.ALL -> true
          TransactionFilter.DEPOSIT -> tx.type == TransactionType.DEPOSIT
          TransactionFilter.WITHDRAWAL -> tx.type == TransactionType.WITHDRAWAL
          TransactionFilter.WITH_BALANCE -> tx.hasVerifiedBalance && tx.balanceAfterRials != null
        }
      if (!matchesFilter) return@filter false
      if (normalizedQuery.isEmpty()) return@filter true

      val searchable =
        listOfNotNull(
          tx.description,
          tx.category.persianLabel,
          tx.jalaliDateText,
          tx.accountNumber,
          tx.amountRials.toString(),
          PersianNumberFormatter.toLatinDigits(tx.rawSmsBody),
        ).joinToString(" ").lowercase()

      PersianNumberFormatter.normalizePersianText(searchable).contains(normalizedQuery)
    }
  }

  fun updatePermissionStatus(hasReadSms: Boolean, hasReceiveSms: Boolean) {
    controlState.update {
      it.copy(permissionStatus = PermissionStatus(hasReadSms = hasReadSms, hasReceiveSms = hasReceiveSms))
    }
  }

  fun syncInbox() {
    if (controlState.value.isSyncing) return
    viewModelScope.launch {
      controlState.update { it.copy(isSyncing = true) }
      when (val outcome = repository.syncFromInbox()) {
        is InboxSyncOutcome.Success -> {
          val s = outcome.summary
          val msg =
            when {
              s.newlyImportedCount > 0 ->
                "${PersianNumberFormatter.formatIntegerPersian(s.newlyImportedCount)} تراکنش جدید همگام‌سازی شد."
              s.duplicateCount > 0 ->
                "همه پیامک‌های پاسارگاد قبلاً ثبت شده‌اند (بدون تکرار)."
              else ->
                "پیامک تراکنش جدیدی از بانک پاسارگاد در صندوق پیامک یافت نشد."
            }
          controlState.update { it.copy(isSyncing = false, feedbackMessage = msg) }
        }
        InboxSyncOutcome.PermissionDenied -> {
          controlState.update {
            it.copy(
              isSyncing = false,
              feedbackMessage = "دسترسی خواندن پیامک فعال نیست. می‌توانید پیامک را به صورت دستی وارد کنید.",
            )
          }
        }
        is InboxSyncOutcome.Error -> {
          controlState.update { it.copy(isSyncing = false, feedbackMessage = outcome.message) }
        }
      }
    }
  }

  fun importManualSms(rawText: String) {
    if (rawText.isBlank()) {
      controlState.update { it.copy(feedbackMessage = "لطفاً متن پیامک بانک پاسارگاد را وارد کنید.") }
      return
    }
    viewModelScope.launch {
      val summary = repository.importManualSmsText(rawText)
      val msg =
        when {
          summary.newlyImportedCount > 0 && summary.duplicateCount > 0 ->
            "${PersianNumberFormatter.formatIntegerPersian(summary.newlyImportedCount)} تراکنش جدید ثبت و ${PersianNumberFormatter.formatIntegerPersian(summary.duplicateCount)} مورد تکراری نادیده گرفته شد."
          summary.newlyImportedCount > 0 ->
            "${PersianNumberFormatter.formatIntegerPersian(summary.newlyImportedCount)} تراکنش با موفقیت ثبت شد."
          summary.duplicateCount > 0 ->
            "این پیامک قبلاً ثبت شده است (جلوگیری از ثبت تکراری)."
          else ->
            "تراکنش معتبر بانک پاسارگاد در متن واردشده شناسایی نشد."
        }
      controlState.update {
        it.copy(
          isImportSheetOpen = if (summary.newlyImportedCount > 0) false else it.isImportSheetOpen,
          feedbackMessage = msg,
        )
      }
    }
  }

  fun openImportSheet() {
    controlState.update { it.copy(isImportSheetOpen = true) }
  }

  fun closeImportSheet() {
    controlState.update { it.copy(isImportSheetOpen = false) }
  }

  fun setSearchQuery(query: String) {
    controlState.update { it.copy(searchQuery = query) }
  }

  fun setFilter(filter: TransactionFilter) {
    controlState.update { it.copy(activeFilter = filter) }
  }

  fun selectTransaction(tx: WalletTransaction) {
    controlState.update { it.copy(selectedTransaction = tx) }
  }

  fun dismissTransactionDetail() {
    controlState.update { it.copy(selectedTransaction = null) }
  }

  fun deleteTransaction(id: Long) {
    viewModelScope.launch {
      repository.deleteTransactionById(id)
      controlState.update {
        it.copy(
          selectedTransaction = null,
          feedbackMessage = "تراکنش انتخاب‌شده حذف شد.",
        )
      }
    }
  }

  fun toggleCurrencyUnit() {
    viewModelScope.launch {
      val current = uiState.value.preferences.currencyUnit
      val next = if (current == CurrencyUnit.RIAL) CurrencyUnit.TOMAN else CurrencyUnit.RIAL
      repository.setCurrencyUnit(next)
    }
  }

  fun setCurrencyUnit(unit: CurrencyUnit) {
    viewModelScope.launch { repository.setCurrencyUnit(unit) }
  }

  fun toggleHideBalance() {
    viewModelScope.launch {
      repository.setHideBalance(!uiState.value.preferences.hideBalance)
    }
  }

  fun setHideBalance(hidden: Boolean) {
    viewModelScope.launch { repository.setHideBalance(hidden) }
  }

  fun setAutoSyncEnabled(enabled: Boolean) {
    viewModelScope.launch { repository.setAutoSyncEnabled(enabled) }
  }

  fun setWidgetShowTodayExpense(show: Boolean) {
    viewModelScope.launch { repository.setWidgetShowTodayExpense(show) }
  }

  fun clearAllLocalData() {
    viewModelScope.launch {
      repository.clearAllLocalData()
      controlState.update {
        it.copy(
          selectedTransaction = null,
          feedbackMessage = "تمام داده‌های محلی کیف پول پاک‌سازی شد.",
        )
      }
    }
  }

  fun dismissFeedbackMessage() {
    controlState.update { it.copy(feedbackMessage = null) }
  }

  class Factory(private val repository: WalletRepository) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      return WalletViewModel(repository) as T
    }
  }
}
