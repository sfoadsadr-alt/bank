package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.util.CurrencyUnit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.walletDataStore: DataStore<Preferences> by preferencesDataStore(
  name = "pasargad_wallet_prefs"
)

data class WalletPreferences(
  val currencyUnit: CurrencyUnit = CurrencyUnit.RIAL,
  val autoSyncEnabled: Boolean = true,
  val hideBalance: Boolean = false,
  val lastSyncTimestampMillis: Long = 0L,
  val widgetShowTodayExpense: Boolean = true,
)

class PreferencesManager(private val context: Context) {

  private object Keys {
    val CURRENCY_UNIT = stringPreferencesKey("currency_unit")
    val AUTO_SYNC_ENABLED = booleanPreferencesKey("auto_sync_enabled")
    val HIDE_BALANCE = booleanPreferencesKey("hide_balance")
    val LAST_SYNC_TIMESTAMP = longPreferencesKey("last_sync_timestamp")
    val WIDGET_SHOW_TODAY_EXPENSE = booleanPreferencesKey("widget_show_today_expense")
  }

  val preferencesFlow: Flow<WalletPreferences> =
    context.walletDataStore.data.map { prefs ->
      val unitName = prefs[Keys.CURRENCY_UNIT] ?: CurrencyUnit.RIAL.name
      val unit = runCatching { CurrencyUnit.valueOf(unitName) }.getOrDefault(CurrencyUnit.RIAL)
      WalletPreferences(
        currencyUnit = unit,
        autoSyncEnabled = prefs[Keys.AUTO_SYNC_ENABLED] ?: true,
        hideBalance = prefs[Keys.HIDE_BALANCE] ?: false,
        lastSyncTimestampMillis = prefs[Keys.LAST_SYNC_TIMESTAMP] ?: 0L,
        widgetShowTodayExpense = prefs[Keys.WIDGET_SHOW_TODAY_EXPENSE] ?: true,
      )
    }

  suspend fun getCurrentPreferences(): WalletPreferences = preferencesFlow.first()

  suspend fun setCurrencyUnit(unit: CurrencyUnit) {
    context.walletDataStore.edit { prefs -> prefs[Keys.CURRENCY_UNIT] = unit.name }
  }

  suspend fun setAutoSyncEnabled(enabled: Boolean) {
    context.walletDataStore.edit { prefs -> prefs[Keys.AUTO_SYNC_ENABLED] = enabled }
  }

  suspend fun setHideBalance(hidden: Boolean) {
    context.walletDataStore.edit { prefs -> prefs[Keys.HIDE_BALANCE] = hidden }
  }

  suspend fun setLastSyncTimestamp(timestampMillis: Long) {
    context.walletDataStore.edit { prefs -> prefs[Keys.LAST_SYNC_TIMESTAMP] = timestampMillis }
  }

  suspend fun setWidgetShowTodayExpense(show: Boolean) {
    context.walletDataStore.edit { prefs -> prefs[Keys.WIDGET_SHOW_TODAY_EXPENSE] = show }
  }
}
