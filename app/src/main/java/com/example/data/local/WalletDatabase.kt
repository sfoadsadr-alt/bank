package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
  entities = [TransactionEntity::class, SyncLogEntity::class],
  version = 2,
  exportSchema = false,
)
abstract class WalletDatabase : RoomDatabase() {
  abstract fun transactionDao(): TransactionDao

  companion object {
    const val DATABASE_NAME = "pasargad_wallet.db"

    val MIGRATION_1_2 =
      object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `sync_logs` (
              `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
              `synced_at_millis` INTEGER NOT NULL,
              `source` TEXT NOT NULL,
              `imported_count` INTEGER NOT NULL,
              `duplicate_count` INTEGER NOT NULL
            )
            """.trimIndent()
          )
          db.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_transactions_fingerprint` ON `transactions` (`fingerprint`)"
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_transactions_timestamp_millis` ON `transactions` (`timestamp_millis`)"
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_transactions_jalali_year_jalali_month_jalali_day` ON `transactions` (`jalali_year`, `jalali_month`, `jalali_day`)"
          )
        }
      }

    @Volatile
    private var instance: WalletDatabase? = null

    fun getInstance(context: Context): WalletDatabase {
      return instance
        ?: synchronized(this) {
          instance
            ?: Room.databaseBuilder(
                context.applicationContext,
                WalletDatabase::class.java,
                DATABASE_NAME,
              )
              .addMigrations(MIGRATION_1_2)
              .build()
              .also { instance = it }
        }
    }
  }
}
