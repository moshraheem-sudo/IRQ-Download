package com.irq.browser.localstorage

import android.content.Context

/**
 * Encapsulates Room database and DataStore initialization inside :local-storage so
 * downstream consumers do not need direct Room dependencies on their compile classpath.
 */
class LocalStorageProvider(context: Context) {
  private val appContext = context.applicationContext
  private val database: BrowserDatabase by lazy { BrowserDatabase.getInstance(appContext) }

  val historyRepository: BrowserHistoryRepository by lazy {
    BrowserHistoryRepository(database.historyDao())
  }

  val bookmarkRepository: BookmarkRepository by lazy {
    BookmarkRepository(database.bookmarkDao())
  }

  val bridgeQueueRepository: BridgeQueueRepository by lazy {
    BridgeQueueRepository(database.bridgeQueueDao())
  }

  val preferencesRepository: BrowserPreferencesRepository by lazy {
    BrowserPreferencesRepository(appContext)
  }
}
