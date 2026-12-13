package com.example.domain

import com.example.domain.model.BalanceHistoryPoint
import com.example.domain.model.BalanceState
import com.example.domain.model.CategoryBreakdown
import com.example.domain.model.DailyFlowSummary
import com.example.domain.model.TransactionCategory
import com.example.domain.model.TransactionType
import com.example.domain.model.WalletTransaction
import com.example.util.JalaliCalendar
import com.example.util.JalaliDate
import com.example.util.PersianNumberFormatter

object FinancialCalculator {

  private const val STALE_THRESHOLD_MILLIS = 7L * 24L * 60L * 60L * 1000L

  fun computeBalanceState(
    transactions: List<WalletTransaction>,
    referenceTimeMillis: Long = System.currentTimeMillis(),
  ): BalanceState {
    if (transactions.isEmpty()) {
      return BalanceState(
        verifiedBalanceRials = null,
        lastVerifiedTimestampMillis = null,
        lastVerifiedJalaliText = null,
        hasAnyVerifiedBalance = false,
        isStale = false,
        newerTransactionsWithoutBalanceCount = 0,
        estimatedDeltaSinceVerifiedRials = 0L,
        todayExpenseRials = 0L,
        todayDepositRials = 0L,
        monthExpenseRials = 0L,
        monthDepositRials = 0L,
        totalDepositsRials = 0L,
        totalWithdrawalsRials = 0L,
        transactionCount = 0,
      )
    }

    val sortedDesc =
      transactions.sortedWith(
        compareByDescending<WalletTransaction> { it.timestampMillis }
          .thenByDescending { it.id }
      )

    val latestVerifiedTx = sortedDesc.firstOrNull { it.hasVerifiedBalance && it.balanceAfterRials != null }
    val latestVerifiedIndex =
      if (latestVerifiedTx != null) sortedDesc.indexOf(latestVerifiedTx) else -1

    val newerWithoutBalance =
      if (latestVerifiedIndex > 0) sortedDesc.subList(0, latestVerifiedIndex) else emptyList()

    var deltaSinceVerified = 0L
    for (tx in newerWithoutBalance) {
      deltaSinceVerified +=
        when (tx.type) {
          TransactionType.DEPOSIT -> tx.amountRials
          TransactionType.WITHDRAWAL -> -tx.amountRials
        }
    }

    val todayJalali = JalaliCalendar.fromTimestamp(referenceTimeMillis)

    var todayExpense = 0L
    var todayDeposit = 0L
    var monthExpense = 0L
    var monthDeposit = 0L
    var totalDeposits = 0L
    var totalWithdrawals = 0L

    for (tx in sortedDesc) {
      val amount = tx.amountRials.coerceAtLeast(0L)
      val isSameMonth = tx.jalaliYear == todayJalali.year && tx.jalaliMonth == todayJalali.month
      val isSameDay = isSameMonth && tx.jalaliDay == todayJalali.day

      when (tx.type) {
        TransactionType.DEPOSIT -> {
          totalDeposits += amount
          if (isSameMonth) monthDeposit += amount
          if (isSameDay) todayDeposit += amount
        }
        TransactionType.WITHDRAWAL -> {
          totalWithdrawals += amount
          if (isSameMonth) monthExpense += amount
          if (isSameDay) todayExpense += amount
        }
      }
    }

    val verifiedBalance = latestVerifiedTx?.balanceAfterRials
    val verifiedTimestamp = latestVerifiedTx?.timestampMillis
    val verifiedJalaliText =
      if (latestVerifiedTx != null) {
        "${latestVerifiedTx.jalaliDateText} - ${latestVerifiedTx.jalaliTimeText}"
      } else {
        null
      }

    val ageExceeded =
      verifiedTimestamp != null && (referenceTimeMillis - verifiedTimestamp) > STALE_THRESHOLD_MILLIS
    val isStale =
      verifiedBalance != null && (newerWithoutBalance.isNotEmpty() || ageExceeded)

    return BalanceState(
      verifiedBalanceRials = verifiedBalance,
      lastVerifiedTimestampMillis = verifiedTimestamp,
      lastVerifiedJalaliText = verifiedJalaliText,
      hasAnyVerifiedBalance = verifiedBalance != null,
      isStale = isStale,
      newerTransactionsWithoutBalanceCount = newerWithoutBalance.size,
      estimatedDeltaSinceVerifiedRials = deltaSinceVerified,
      todayExpenseRials = todayExpense,
      todayDepositRials = todayDeposit,
      monthExpenseRials = monthExpense,
      monthDepositRials = monthDeposit,
      totalDepositsRials = totalDeposits,
      totalWithdrawalsRials = totalWithdrawals,
      transactionCount = sortedDesc.size,
    )
  }

  fun computeBalanceHistory(transactions: List<WalletTransaction>): List<BalanceHistoryPoint> {
    return transactions
      .filter { it.hasVerifiedBalance && it.balanceAfterRials != null }
      .sortedWith(compareBy<WalletTransaction> { it.timestampMillis }.thenBy { it.id })
      .map { tx ->
        val date = JalaliDate(tx.jalaliYear, tx.jalaliMonth, tx.jalaliDay)
        BalanceHistoryPoint(
          timestampMillis = tx.timestampMillis,
          jalaliLabel = PersianNumberFormatter.toPersianDigits("${tx.jalaliMonth}/${tx.jalaliDay}"),
          balanceRials = tx.balanceAfterRials!!,
        )
      }
  }

  fun computeDailySummaries(
    transactions: List<WalletTransaction>,
    limitDays: Int = 7,
  ): List<DailyFlowSummary> {
    if (transactions.isEmpty()) return emptyList()
    val grouped =
      transactions
        .sortedWith(compareBy<WalletTransaction> { it.timestampMillis }.thenBy { it.id })
        .groupBy { Triple(it.jalaliYear, it.jalaliMonth, it.jalaliDay) }

    val orderedKeys =
      grouped.keys.sortedWith(
        compareBy<Triple<Int, Int, Int>> { it.first }
          .thenBy { it.second }
          .thenBy { it.third }
      )
    val recentKeys = orderedKeys.takeLast(limitDays)

    return recentKeys.map { key ->
      val dayTxs = grouped[key].orEmpty()
      val deposits = dayTxs.filter { it.type == TransactionType.DEPOSIT }.sumOf { it.amountRials }
      val withdrawals =
        dayTxs.filter { it.type == TransactionType.WITHDRAWAL }.sumOf { it.amountRials }
      val latestBal =
        dayTxs.lastOrNull { it.hasVerifiedBalance && it.balanceAfterRials != null }?.balanceAfterRials
      val dateKey =
        PersianNumberFormatter.toPersianDigits("%04d/%02d/%02d".format(key.first, key.second, key.third))
      val shortLabel =
        PersianNumberFormatter.toPersianDigits("${key.second}/${key.third}")
      DailyFlowSummary(
        jalaliDateKey = dateKey,
        shortLabel = shortLabel,
        depositRials = deposits,
        withdrawalRials = withdrawals,
        latestVerifiedBalanceRials = latestBal,
      )
    }
  }

  fun computeCategoryBreakdown(
    transactions: List<WalletTransaction>,
    type: TransactionType = TransactionType.WITHDRAWAL,
  ): List<CategoryBreakdown> {
    val filtered = transactions.filter { it.type == type }
    val grandTotal = filtered.sumOf { it.amountRials }
    if (grandTotal <= 0L) return emptyList()

    return filtered
      .groupBy { it.category }
      .map { (category, list) ->
        val sum = list.sumOf { it.amountRials }
        CategoryBreakdown(
          category = category,
          totalRials = sum,
          count = list.size,
          ratio = (sum.toDouble() / grandTotal.toDouble()).toFloat().coerceIn(0f, 1f),
        )
      }
      .sortedByDescending { it.totalRials }
  }
}
