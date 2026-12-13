package com.example.domain.model

enum class TransactionType(val persianLabel: String) {
  DEPOSIT("واریز"),
  WITHDRAWAL("برداشت"),
}

enum class TransactionSource(val persianLabel: String) {
  SMS_INBOX("همگام‌سازی صندوق پیامک"),
  SMS_LIVE("پیامک دریافتی آنی"),
  SMS_MANUAL("ورود دستی پیامک"),
}

enum class TransactionCategory(val persianLabel: String) {
  PURCHASE("خرید"),
  TRANSFER("انتقال وجه"),
  BILL("پرداخت قبض"),
  ATM("خودپرداز"),
  SALARY_DEPOSIT("واریز درآمد / سود"),
  FEE("کارمزد بانکی"),
  OTHER("سایر"),
}

data class WalletTransaction(
  val id: Long = 0L,
  val fingerprint: String,
  val type: TransactionType,
  val amountRials: Long,
  val balanceAfterRials: Long?,
  val hasVerifiedBalance: Boolean,
  val accountNumber: String?,
  val timestampMillis: Long,
  val jalaliDateText: String,
  val jalaliTimeText: String,
  val jalaliYear: Int,
  val jalaliMonth: Int,
  val jalaliDay: Int,
  val category: TransactionCategory,
  val description: String,
  val senderAddress: String,
  val rawSmsBody: String,
  val source: TransactionSource,
  val createdAtMillis: Long = System.currentTimeMillis(),
)

data class BalanceState(
  val verifiedBalanceRials: Long?,
  val lastVerifiedTimestampMillis: Long?,
  val lastVerifiedJalaliText: String?,
  val hasAnyVerifiedBalance: Boolean,
  val isStale: Boolean,
  val newerTransactionsWithoutBalanceCount: Int,
  val estimatedDeltaSinceVerifiedRials: Long,
  val todayExpenseRials: Long,
  val todayDepositRials: Long,
  val monthExpenseRials: Long,
  val monthDepositRials: Long,
  val totalDepositsRials: Long,
  val totalWithdrawalsRials: Long,
  val transactionCount: Int,
)

data class DailyFlowSummary(
  val jalaliDateKey: String,
  val shortLabel: String,
  val depositRials: Long,
  val withdrawalRials: Long,
  val latestVerifiedBalanceRials: Long?,
)

data class BalanceHistoryPoint(
  val timestampMillis: Long,
  val jalaliLabel: String,
  val balanceRials: Long,
)

data class CategoryBreakdown(
  val category: TransactionCategory,
  val totalRials: Long,
  val count: Int,
  val ratio: Float,
)

data class ImportResultSummary(
  val totalMessagesDetected: Int,
  val newlyImportedCount: Int,
  val duplicateCount: Int,
  val ignoredOrInvalidCount: Int,
  val latestImportedBalanceRials: Long?,
)
