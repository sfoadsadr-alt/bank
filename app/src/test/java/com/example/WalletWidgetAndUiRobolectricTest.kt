package com.example

import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.PreferencesManager
import com.example.data.local.WalletDatabase
import com.example.data.local.WalletPreferences
import com.example.data.repository.WalletRepository
import com.example.domain.FinancialCalculator
import com.example.domain.model.TransactionType
import com.example.domain.model.WalletTransaction
import com.example.receiver.BootReceiver
import com.example.sms.RawSmsMessage
import com.example.sms.SmsInboxDataSource
import com.example.ui.PasargadWalletAppScreen
import com.example.ui.WalletViewModel
import com.example.ui.theme.PasargadWalletTheme
import com.example.util.CurrencyUnit
import com.example.widget.WalletBalanceWidgetProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WalletWidgetAndUiRobolectricTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  @Test
  fun `widget renders verified, stale, unavailable, and hidden expense states accurately`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val today = com.example.util.JalaliCalendar.fromTimestamp(System.currentTimeMillis())

    // 1. Unavailable balance state
    val emptyBalance = FinancialCalculator.computeBalanceState(emptyList())
    val emptyViews =
      WalletBalanceWidgetProvider.buildRemoteViews(context, emptyBalance, WalletPreferences())
    val emptyContainer = FrameLayout(context)
    val emptyInflated = emptyViews.apply(context, emptyContainer)
    val emptyBalText =
      emptyInflated.findViewById<TextView>(R.id.widget_balance_value).text.toString()
    assertEquals("موجودی تاییدشده موجود نیست", emptyBalText)

    // 2. Verified balance + today's expense
    val txVerified =
      WalletTransaction(
        id = 1L,
        fingerprint = "w1",
        type = TransactionType.WITHDRAWAL,
        amountRials = 1_250_000L,
        balanceAfterRials = 34_000_000L,
        hasVerifiedBalance = true,
        accountNumber = "201.1.1.1",
        timestampMillis = today.toMillisWithTime(11, 30),
        jalaliDateText = today.formatShort(),
        jalaliTimeText = "۱۱:۳۰",
        jalaliYear = today.year,
        jalaliMonth = today.month,
        jalaliDay = today.day,
        category = com.example.domain.model.TransactionCategory.PURCHASE,
        description = "خرید",
        senderAddress = "20002020",
        rawSmsBody = "raw",
        source = com.example.domain.model.TransactionSource.SMS_LIVE,
      )
    val verifiedState = FinancialCalculator.computeBalanceState(listOf(txVerified))
    val verifiedViews =
      WalletBalanceWidgetProvider.buildRemoteViews(
        context,
        verifiedState,
        WalletPreferences(currencyUnit = CurrencyUnit.RIAL, widgetShowTodayExpense = true),
      )
    val verifiedInflated = verifiedViews.apply(context, FrameLayout(context))
    assertEquals(
      "۳۴,۰۰۰,۰۰۰ ریال",
      verifiedInflated.findViewById<TextView>(R.id.widget_balance_value).text.toString(),
    )
    assertEquals(
      "۱,۲۵۰,۰۰۰ ریال",
      verifiedInflated.findViewById<TextView>(R.id.widget_today_expense_value).text.toString(),
    )
    assertTrue(
      verifiedInflated.findViewById<TextView>(R.id.widget_status_badge).text.toString().contains("تاییدشده")
    )

    // 3. Stale balance (newer transaction without balance)
    val txNoBalance =
      txVerified.copy(
        id = 2L,
        fingerprint = "w2",
        amountRials = 500_000L,
        balanceAfterRials = null,
        hasVerifiedBalance = false,
        timestampMillis = today.toMillisWithTime(15, 0),
      )
    val staleState = FinancialCalculator.computeBalanceState(listOf(txVerified, txNoBalance))
    val staleViews =
      WalletBalanceWidgetProvider.buildRemoteViews(
        context,
        staleState,
        WalletPreferences(widgetShowTodayExpense = false),
      )
    val staleInflated = staleViews.apply(context, FrameLayout(context))
    assertTrue(
      staleInflated.findViewById<TextView>(R.id.widget_status_badge).text.toString().contains("قدیمی")
    )
    assertEquals(
      View.GONE,
      staleInflated.findViewById<View>(R.id.widget_today_expense_row).visibility,
    )
  }

  @Test
  fun `boot receiver handles BOOT_COMPLETED safely`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val receiver = BootReceiver()
    receiver.onReceive(context, Intent(Intent.ACTION_BOOT_COMPLETED))
  }

  @Test
  fun `compose UI supports manual sms import, rtl navigation, filtering, and unit toggle`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db =
      Room.inMemoryDatabaseBuilder(context, WalletDatabase::class.java)
        .allowMainThreadQueries()
        .build()
    val prefs = PreferencesManager(context)
    val fakeSource =
      object : SmsInboxDataSource {
        override fun hasReadSmsPermission(): Boolean = false
        override fun readRecentInboxMessages(limit: Int): List<RawSmsMessage> = emptyList()
      }
    val repo = WalletRepository(db.transactionDao(), prefs, fakeSource)
    val viewModel = WalletViewModel(repo)
    viewModel.updatePermissionStatus(hasReadSms = false, hasReceiveSms = false)

    composeTestRule.setContent {
      PasargadWalletTheme {
        PasargadWalletAppScreen(
          viewModel = viewModel,
          onRequestSmsPermission = {},
          onOpenAppSettings = {},
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("hero_balance_card").assertIsDisplayed()
    composeTestRule.onNodeWithTag("dashboard_lazy_column")
      .performScrollToNode(hasTestTag("open_manual_import_button"))

    // Open manual SMS import sheet and submit realistic Pasargad SMS
    composeTestRule.onNodeWithTag("open_manual_import_button").performClick()
    composeTestRule.waitForIdle()

    val smsBody =
      """
      بانک پاسارگاد
      واریز به حساب: 201.8100.123456.1
      مبلغ: 8,000,000 ریال
      1405/09/22 10:00
      موجودی: 18,000,000 ریال
      """.trimIndent()
    composeTestRule.onNodeWithTag("manual_sms_input").performTextInput(smsBody)
    composeTestRule.onNodeWithTag("confirm_manual_import_btn").performClick()
    composeTestRule.waitUntil(timeoutMillis = 5_000) {
      composeTestRule.onAllNodesWithText("۱۸,۰۰۰,۰۰۰ ریال").fetchSemanticsNodes().isNotEmpty()
    }

    // Scroll back to top of dashboard to check Hero Balance updated to 18,000,000 Rials
    composeTestRule.onNodeWithTag("dashboard_lazy_column")
      .performScrollToNode(hasTestTag("hero_balance_card"))
    composeTestRule.onNodeWithText("۱۸,۰۰۰,۰۰۰ ریال").assertIsDisplayed()

    // Toggle currency to Toman -> 1,800,000 Toman
    composeTestRule.onNodeWithTag("currency_toggle_chip").performClick()
    composeTestRule.waitUntil(timeoutMillis = 5_000) {
      composeTestRule.onAllNodesWithText("۱,۸۰۰,۰۰۰ تومان").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithText("۱,۸۰۰,۰۰۰ تومان").assertIsDisplayed()

    // Toggle privacy mask -> hidden dots
    composeTestRule.onNodeWithTag("toggle_privacy_button").performClick()
    composeTestRule.waitUntil(timeoutMillis = 5_000) {
      composeTestRule.onAllNodesWithText("••••••••••").fetchSemanticsNodes().isNotEmpty()
    }
    composeTestRule.onNodeWithText("••••••••••").assertIsDisplayed()
    composeTestRule.onNodeWithTag("toggle_privacy_button").performClick()
    composeTestRule.waitForIdle()

    // Navigate to Transactions, filter by deposit & withdrawal
    composeTestRule.onNodeWithTag("nav_transactions").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("transactions_search_input").assertIsDisplayed()
    composeTestRule.onNodeWithTag("filter_chip_withdrawal").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("transactions_empty_state").assertIsDisplayed()
    composeTestRule.onNodeWithTag("filter_chip_deposit").performClick()
    composeTestRule.waitForIdle()

    // Navigate to Analytics and Settings tabs
    composeTestRule.onNodeWithTag("nav_analytics").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("balance_history_chart_card").assertIsDisplayed()

    composeTestRule.onNodeWithTag("nav_settings").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("settings_lazy_column")
      .performScrollToNode(hasTestTag("clear_all_data_btn"))
    composeTestRule.onNodeWithTag("clear_all_data_btn").assertIsDisplayed()

    db.close()
  }
}
