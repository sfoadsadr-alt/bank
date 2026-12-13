package com.example

import android.app.Application
import com.example.data.local.PreferencesManager
import com.example.data.local.WalletDatabase
import com.example.data.repository.WalletRepository
import com.example.sms.AndroidSmsInboxDataSource
import com.example.widget.WalletBalanceWidgetProvider

class PasargadWalletApp : Application() {

  val database: WalletDatabase by lazy { WalletDatabase.getInstance(this) }
  val preferencesManager: PreferencesManager by lazy { PreferencesManager(this) }
  val repository: WalletRepository by lazy {
    WalletRepository(
      transactionDao = database.transactionDao(),
      preferencesManager = preferencesManager,
      smsInboxDataSource = AndroidSmsInboxDataSource(this),
      onWidgetRefreshRequested = { WalletBalanceWidgetProvider.requestWidgetUpdate(this) },
    )
  }
}
