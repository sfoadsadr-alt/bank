package com.example

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.PreferencesManager
import com.example.data.local.WalletDatabase
import com.example.data.repository.InboxSyncOutcome
import com.example.data.repository.WalletRepository
import com.example.domain.model.TransactionType
import com.example.sms.RawSmsMessage
import com.example.sms.SmsInboxDataSource
import com.example.util.CurrencyUnit
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DatabaseAndRepositoryRobolectricTest {

  private class FakeSmsInboxDataSource(
    var permissionGranted: Boolean,
    var messages: List<RawSmsMessage> = emptyList(),
  ) : SmsInboxDataSource {
    override fun hasReadSmsPermission(): Boolean = permissionGranted
    override fun readRecentInboxMessages(limit: Int): List<RawSmsMessage> {
      if (!permissionGranted) throw SecurityException("READ_SMS denied")
      return messages.take(limit)
    }
  }

  @Test
  fun `persists transactions across database reopen and deduplicates across restarts`() {
    runBlocking {
      val context = ApplicationProvider.getApplicationContext<Context>()
      val dbFile = context.getDatabasePath("test_persist_wallet.db")
      dbFile.delete()

      val prefs = PreferencesManager(context)
      val fakeInbox = FakeSmsInboxDataSource(permissionGranted = false)

      val db1 =
        Room.databaseBuilder(context, WalletDatabase::class.java, dbFile.name)
          .allowMainThreadQueries()
          .build()
      val repo1 = WalletRepository(db1.transactionDao(), prefs, fakeInbox)

      val sampleSms =
        """
        بانک پاسارگاد
        واریز به حساب: 201.8100.123456.1
        مبلغ: 5,000,000 ریال
        تاریخ: 1405/09/22 10:15
        موجودی: 25,000,000 ریال
        """.trimIndent()

      val firstImport = repo1.importManualSmsText(sampleSms)
      assertEquals(1, firstImport.newlyImportedCount)
      assertEquals(0, firstImport.duplicateCount)
      db1.close()

      // Reopen fresh DB instance simulating app restart
      val db2 =
        Room.databaseBuilder(context, WalletDatabase::class.java, dbFile.name)
          .allowMainThreadQueries()
          .build()
      val repo2 = WalletRepository(db2.transactionDao(), prefs, fakeInbox)

      val storedAfterRestart = repo2.transactionsFlow.first()
      assertEquals(1, storedAfterRestart.size)
      assertEquals(5_000_000L, storedAfterRestart.first().amountRials)
      assertEquals(25_000_000L, storedAfterRestart.first().balanceAfterRials)

      // Re-importing same SMS after restart must be detected as duplicate
      val secondImport = repo2.importManualSmsText(sampleSms)
      assertEquals(0, secondImport.newlyImportedCount)
      assertEquals(1, secondImport.duplicateCount)
      assertEquals(1, repo2.transactionsFlow.first().size)

      // Incoming live SMS from same sender with different time adds new record without affecting duplicate
      val liveSummary =
        repo2.processIncomingSms(
          senderAddress = "+9820002020",
          rawBody = "بانک پاسارگاد\nبرداشت از حساب: 201.8100.123456.1\nمبلغ: 1,000,000 ریال\n1405/09/22 16:40\nموجودی: 24,000,000 ریال",
          receivedAtMillis = 1765630000000L,
        )
      assertEquals(1, liveSummary.newlyImportedCount)
      assertEquals(2, repo2.transactionsFlow.first().size)

      db2.close()
      dbFile.delete()
    }
  }

  @Test
  fun `migration 1 to 2 preserves existing v1 transactions and creates sync_logs and unique index`() {
    runBlocking {
      val context = ApplicationProvider.getApplicationContext<Context>()
      val dbName = "test_migration_v1_v2.db"
      context.getDatabasePath(dbName).delete()

      // Create v1 SQLite database manually without sync_logs or unique index
      val helper =
        FrameworkSQLiteOpenHelperFactory().create(
          SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(dbName)
            .callback(
              object : SupportSQLiteOpenHelper.Callback(1) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                  db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `transactions` (
                      `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                      `fingerprint` TEXT NOT NULL,
                      `type` TEXT NOT NULL,
                      `amount_rials` INTEGER NOT NULL,
                      `balance_after_rials` INTEGER,
                      `has_verified_balance` INTEGER NOT NULL,
                      `account_number` TEXT,
                      `timestamp_millis` INTEGER NOT NULL,
                      `jalali_date_text` TEXT NOT NULL,
                      `jalali_time_text` TEXT NOT NULL,
                      `jalali_year` INTEGER NOT NULL,
                      `jalali_month` INTEGER NOT NULL,
                      `jalali_day` INTEGER NOT NULL,
                      `category` TEXT NOT NULL,
                      `description` TEXT NOT NULL,
                      `sender_address` TEXT NOT NULL,
                      `raw_sms_body` TEXT NOT NULL,
                      `source` TEXT NOT NULL,
                      `created_at_millis` INTEGER NOT NULL
                    )
                    """.trimIndent()
                  )
                  db.execSQL(
                    """
                    INSERT INTO `transactions` (
                      `fingerprint`, `type`, `amount_rials`, `balance_after_rials`,
                      `has_verified_balance`, `account_number`, `timestamp_millis`,
                      `jalali_date_text`, `jalali_time_text`, `jalali_year`, `jalali_month`, `jalali_day`,
                      `category`, `description`, `sender_address`, `raw_sms_body`, `source`, `created_at_millis`
                    ) VALUES (
                      'legacy_fp_1', 'DEPOSIT', 3000000, 12000000, 1, '201.1.1.1', 1765600000000,
                      '۱۴۰۵/۰۹/۲۲', '۱۱:۰۰', 1405, 9, 22, 'TRANSFER', 'واریز قدیمی',
                      '20002020', 'raw', 'SMS_INBOX', 1765600000000
                    )
                    """.trimIndent()
                  )
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
              }
            )
            .build()
        )
      helper.writableDatabase.close()

      // Open via Room with MIGRATION_1_2
      val migratedDb =
        Room.databaseBuilder(context, WalletDatabase::class.java, dbName)
          .addMigrations(WalletDatabase.MIGRATION_1_2)
          .allowMainThreadQueries()
          .build()

      val items = migratedDb.transactionDao().getAllTransactionsOnce()
      assertEquals(1, items.size)
      assertEquals(3_000_000L, items.first().amountRials)
      assertEquals(12_000_000L, items.first().balanceAfterRials)
      assertTrue(migratedDb.transactionDao().existsByFingerprint("legacy_fp_1"))

      migratedDb.close()
      context.getDatabasePath(dbName).delete()
    }
  }

  @Test
  fun `inbox sync handles permission denied safely and syncs pasargad messages when granted`() =
    runBlocking {
      val context = ApplicationProvider.getApplicationContext<Context>()
      val db = Room.inMemoryDatabaseBuilder(context, WalletDatabase::class.java).allowMainThreadQueries().build()
      val prefs = PreferencesManager(context)

      val fakeInbox =
        FakeSmsInboxDataSource(
          permissionGranted = false,
          messages =
            listOf(
              RawSmsMessage(
                address = "+9820002020",
                body = "بانک پاسارگاد\nبرداشت از حساب: 201.100.1.1\nمبلغ: 600,000 ریال\n1405/09/22 12:00\nموجودی: 9,400,000 ریال",
                dateMillis = 1765620000000L,
              ),
              RawSmsMessage(
                address = "Friend",
                body = "سلام چطوری؟",
                dateMillis = 1765620005000L,
              ),
            ),
        )

      val repo = WalletRepository(db.transactionDao(), prefs, fakeInbox)

      // Denied state must return PermissionDenied safely without crashing
      val deniedOutcome = repo.syncFromInbox()
      assertTrue(deniedOutcome is InboxSyncOutcome.PermissionDenied)
      assertEquals(0, repo.transactionsFlow.first().size)

      // Grant permission -> sync imports only Pasargad transaction
      fakeInbox.permissionGranted = true
      val grantedOutcome = repo.syncFromInbox()
      assertTrue(grantedOutcome is InboxSyncOutcome.Success)
      val summary = (grantedOutcome as InboxSyncOutcome.Success).summary
      assertEquals(1, summary.newlyImportedCount)
      assertEquals(0, summary.duplicateCount)

      val saved = repo.transactionsFlow.first()
      assertEquals(1, saved.size)
      assertEquals(TransactionType.WITHDRAWAL, saved.first().type)
      assertEquals(600_000L, saved.first().amountRials)

      // Second sync skips duplicate
      val secondSync = repo.syncFromInbox() as InboxSyncOutcome.Success
      assertEquals(0, secondSync.summary.newlyImportedCount)
      assertEquals(1, secondSync.summary.duplicateCount)

      // Preferences persistence check
      repo.setCurrencyUnit(CurrencyUnit.TOMAN)
      repo.setHideBalance(true)
      val updatedPrefs = repo.getCurrentPreferences()
      assertEquals(CurrencyUnit.TOMAN, updatedPrefs.currencyUnit)
      assertTrue(updatedPrefs.hideBalance)
      assertFalse(updatedPrefs.lastSyncTimestampMillis == 0L)

      db.close()
    }
}
