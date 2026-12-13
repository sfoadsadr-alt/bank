package com.example

import com.example.domain.FinancialCalculator
import com.example.domain.model.TransactionCategory
import com.example.domain.model.TransactionSource
import com.example.domain.model.TransactionType
import com.example.domain.model.WalletTransaction
import com.example.util.JalaliDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FinancialCalculatorTest {

  private fun makeTx(
    id: Long,
    type: TransactionType,
    amountRials: Long,
    balanceAfterRials: Long?,
    year: Int,
    month: Int,
    day: Int,
    hour: Int,
    minute: Int,
    category: TransactionCategory = TransactionCategory.OTHER,
  ): WalletTransaction {
    val jDate = JalaliDate(year, month, day)
    return WalletTransaction(
      id = id,
      fingerprint = "fp_$id",
      type = type,
      amountRials = amountRials,
      balanceAfterRials = balanceAfterRials,
      hasVerifiedBalance = balanceAfterRials != null,
      accountNumber = "201.8100.123.1",
      timestampMillis = jDate.toMillisWithTime(hour, minute),
      jalaliDateText = jDate.formatShort(),
      jalaliTimeText = "%02d:%02d".format(hour, minute),
      jalaliYear = year,
      jalaliMonth = month,
      jalaliDay = day,
      category = category,
      description = "test",
      senderAddress = "بانک پاسارگاد",
      rawSmsBody = "raw",
      source = TransactionSource.SMS_MANUAL,
    )
  }

  @Test
  fun `calculates verified balance, daily and monthly totals accurately`() {
    val refTime = JalaliDate(1405, 9, 22).toMillisWithTime(20, 0)
    val txs =
      listOf(
        // Previous month (Aban)
        makeTx(1, TransactionType.DEPOSIT, 10_000_000L, 10_000_000L, 1405, 8, 29, 10, 0),
        // Same month (Azar), earlier day
        makeTx(2, TransactionType.WITHDRAWAL, 2_000_000L, 8_000_000L, 1405, 9, 10, 12, 0, TransactionCategory.PURCHASE),
        // Today (1405/09/22) deposit
        makeTx(3, TransactionType.DEPOSIT, 5_000_000L, 13_000_000L, 1405, 9, 22, 9, 0),
        // Today (1405/09/22) withdrawal
        makeTx(4, TransactionType.WITHDRAWAL, 1_500_000L, 11_500_000L, 1405, 9, 22, 14, 30, TransactionCategory.BILL),
      )

    val state = FinancialCalculator.computeBalanceState(txs, referenceTimeMillis = refTime)
    assertTrue(state.hasAnyVerifiedBalance)
    assertEquals(11_500_000L, state.verifiedBalanceRials)
    assertFalse(state.isStale)
    assertEquals(1_500_000L, state.todayExpenseRials)
    assertEquals(5_000_000L, state.todayDepositRials)
    assertEquals(3_500_000L, state.monthExpenseRials)
    assertEquals(5_000_000L, state.monthDepositRials)
    assertEquals(15_000_000L, state.totalDepositsRials)
    assertEquals(3_500_000L, state.totalWithdrawalsRials)
  }

  @Test
  fun `marks balance stale when newer transaction lacks verified balance`() {
    val refTime = JalaliDate(1405, 9, 22).toMillisWithTime(20, 0)
    val txs =
      listOf(
        makeTx(1, TransactionType.DEPOSIT, 10_000_000L, 10_000_000L, 1405, 9, 22, 10, 0),
        makeTx(2, TransactionType.WITHDRAWAL, 500_000L, null, 1405, 9, 22, 15, 0),
      )

    val state = FinancialCalculator.computeBalanceState(txs, referenceTimeMillis = refTime)
    assertEquals(10_000_000L, state.verifiedBalanceRials)
    assertTrue(state.isStale)
    assertEquals(1, state.newerTransactionsWithoutBalanceCount)
    assertEquals(-500_000L, state.estimatedDeltaSinceVerifiedRials)
    assertEquals(500_000L, state.todayExpenseRials)
  }

  @Test
  fun `never invents verified balance when all transactions lack balance`() {
    val refTime = JalaliDate(1405, 9, 22).toMillisWithTime(20, 0)
    val txs =
      listOf(
        makeTx(1, TransactionType.DEPOSIT, 5_000_000L, null, 1405, 9, 22, 10, 0),
        makeTx(2, TransactionType.WITHDRAWAL, 1_000_000L, null, 1405, 9, 22, 12, 0),
      )

    val state = FinancialCalculator.computeBalanceState(txs, referenceTimeMillis = refTime)
    assertFalse(state.hasAnyVerifiedBalance)
    assertNull(state.verifiedBalanceRials)
    assertEquals(1_000_000L, state.todayExpenseRials)
    assertEquals(5_000_000L, state.todayDepositRials)
  }
}
