package com.irq.browser.localstorage

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
  entities = [HistoryEntryEntity::class, BookmarkEntity::class, BridgeQueueEntity::class],
  version = 2,
  exportSchema = false
)
abstract class BrowserDatabase : RoomDatabase() {
  abstract fun historyDao(): HistoryDao
  abstract fun bookmarkDao(): BookmarkDao
  abstract fun bridgeQueueDao(): BridgeQueueDao

  companion object {
    @Volatile
    private var instance: BrowserDatabase? = null

    private val MIGRATION_1_2 = object : Migration(1, 2) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
          "ALTER TABLE bridge_queue ADD COLUMN preferredQuality TEXT NOT NULL DEFAULT 'HD_720P'"
        )
      }
    }

    fun getInstance(context: Context): BrowserDatabase {
      return instance ?: synchronized(this) {
        instance ?: Room.databaseBuilder(
          context.applicationContext,
          BrowserDatabase::class.java,
          "irq_browser_local.db"
        )
          .addMigrations(MIGRATION_1_2)
          .fallbackToDestructiveMigration(dropAllTables = true)
          .build()
          .also { instance = it }
      }
    }
  }
}
