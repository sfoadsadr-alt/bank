package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.view.View
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.PasargadWalletApp
import com.example.R
import com.example.data.local.WalletPreferences
import com.example.domain.model.BalanceState
import com.example.util.PersianNumberFormatter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

class WalletBalanceWidgetProvider : AppWidgetProvider() {

  override fun onUpdate(
    context: Context,
    appWidgetManager: AppWidgetManager,
    appWidgetIds: IntArray,
  ) {
    if (appWidgetIds.isEmpty()) return
    val pendingResult = goAsync()
    CoroutineScope(Dispatchers.IO).launch {
      try {
        withTimeoutOrNull(8_000L) {
          val app = context.applicationContext as? PasargadWalletApp ?: return@withTimeoutOrNull
          val balanceState = app.repository.getCurrentBalanceState()
          val prefs = app.repository.getCurrentPreferences()
          for (widgetId in appWidgetIds) {
            val views = buildRemoteViews(context, balanceState, prefs)
            appWidgetManager.updateAppWidget(widgetId, views)
          }
        }
      } finally {
        pendingResult.finish()
      }
    }
  }

  override fun onReceive(context: Context, intent: Intent) {
    super.onReceive(context, intent)
    if (intent.action == ACTION_REFRESH_WIDGET) {
      val manager = AppWidgetManager.getInstance(context)
      val component = ComponentName(context, WalletBalanceWidgetProvider::class.java)
      val ids = manager.getAppWidgetIds(component)
      if (ids.isNotEmpty()) {
        onUpdate(context, manager, ids)
      }
    }
  }

  companion object {
    const val ACTION_REFRESH_WIDGET = "com.example.widget.ACTION_REFRESH_WIDGET"

    fun requestWidgetUpdate(context: Context) {
      val manager = AppWidgetManager.getInstance(context)
      val component = ComponentName(context, WalletBalanceWidgetProvider::class.java)
      val ids = manager.getAppWidgetIds(component)
      if (ids.isEmpty()) return

      val updateIntent =
        Intent(context, WalletBalanceWidgetProvider::class.java).apply {
          action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
          putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
        }
      context.sendBroadcast(updateIntent)
    }

    fun buildRemoteViews(
      context: Context,
      balanceState: BalanceState,
      prefs: WalletPreferences,
    ): RemoteViews {
      val views = RemoteViews(context.packageName, R.layout.widget_pasargad_balance)

      // Launch app when tapping widget body
      val openAppIntent =
        Intent(context, MainActivity::class.java).apply {
          flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
      val openPendingIntent =
        PendingIntent.getActivity(
          context,
          101,
          openAppIntent,
          PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
      views.setOnClickPendingIntent(R.id.widget_root, openPendingIntent)

      // Refresh widget button
      val refreshIntent =
        Intent(context, WalletBalanceWidgetProvider::class.java).apply {
          action = ACTION_REFRESH_WIDGET
        }
      val refreshPendingIntent =
        PendingIntent.getBroadcast(
          context,
          102,
          refreshIntent,
          PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
      views.setOnClickPendingIntent(R.id.widget_refresh_btn, refreshPendingIntent)

      val unit = prefs.currencyUnit

      if (!balanceState.hasAnyVerifiedBalance || balanceState.verifiedBalanceRials == null) {
        views.setTextViewText(R.id.widget_balance_value, "موجودی تاییدشده موجود نیست")
        views.setTextColor(R.id.widget_balance_value, Color.parseColor("#CBD5E1"))
        views.setTextViewText(R.id.widget_status_badge, "فاقد مانده تاییدشده")
        views.setTextColor(R.id.widget_status_badge, Color.parseColor("#CBD5E1"))
        views.setInt(
          R.id.widget_status_badge,
          "setBackgroundResource",
          R.drawable.widget_badge_unavailable,
        )
      } else {
        val formattedBalance =
          PersianNumberFormatter.formatAmount(
            amountRials = balanceState.verifiedBalanceRials,
            unit = unit,
            includeUnit = true,
          )
        views.setTextViewText(R.id.widget_balance_value, formattedBalance)
        views.setTextColor(R.id.widget_balance_value, Color.parseColor("#F8FAFC"))

        if (balanceState.isStale) {
          val staleText =
            if (balanceState.newerTransactionsWithoutBalanceCount > 0) {
              "قدیمی • ${PersianNumberFormatter.formatIntegerPersian(balanceState.newerTransactionsWithoutBalanceCount)} تراکنش بدون مانده"
            } else {
              "قدیمی • ${balanceState.lastVerifiedJalaliText.orEmpty()}"
            }
          views.setTextViewText(R.id.widget_status_badge, staleText)
          views.setTextColor(R.id.widget_status_badge, Color.parseColor("#FCD34D"))
          views.setInt(
            R.id.widget_status_badge,
            "setBackgroundResource",
            R.drawable.widget_badge_stale,
          )
        } else {
          views.setTextViewText(
            R.id.widget_status_badge,
            "تاییدشده • ${balanceState.lastVerifiedJalaliText.orEmpty()}",
          )
          views.setTextColor(R.id.widget_status_badge, Color.parseColor("#34D399"))
          views.setInt(
            R.id.widget_status_badge,
            "setBackgroundResource",
            R.drawable.widget_badge_verified,
          )
        }
      }

      if (prefs.widgetShowTodayExpense) {
        views.setViewVisibility(R.id.widget_today_expense_row, View.VISIBLE)
        val todayExpenseFormatted =
          PersianNumberFormatter.formatAmount(
            amountRials = balanceState.todayExpenseRials,
            unit = unit,
            includeUnit = true,
          )
        views.setTextViewText(R.id.widget_today_expense_value, todayExpenseFormatted)
      } else {
        views.setViewVisibility(R.id.widget_today_expense_row, View.GONE)
      }

      return views
    }
  }
}
