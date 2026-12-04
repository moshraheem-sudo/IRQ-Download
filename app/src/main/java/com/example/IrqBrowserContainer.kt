package com.example

import android.content.Context
import com.irq.browser.authentication.CustomTabAuthLauncher
import com.irq.browser.core.BrowserEngine
import com.irq.browser.core.BrowserSessionManager
import com.irq.browser.core.GeckoBrowserEngine
import com.irq.browser.core.GeckoBrowserSessionManager
import com.irq.browser.downloadbridge.DefaultDownloadBridge
import com.irq.browser.downloadbridge.DownloadBridge
import com.irq.browser.localstorage.BookmarkRepository
import com.irq.browser.localstorage.BridgeQueueRepository
import com.irq.browser.localstorage.BrowserHistoryRepository
import com.irq.browser.localstorage.BrowserPreferencesRepository
import com.irq.browser.localstorage.LocalStorageProvider
import com.irq.browser.urldetector.VideoUrlDetector
import com.irq.browser.urldetector.YouTubeVideoUrlDetector
import com.irq.browser.videometadata.VideoMetadataResolver
import com.irq.browser.videometadata.YouTubeOEmbedMetadataResolver

/**
 * Simple constructor-injected application dependency container connecting all decoupled modules.
 */
class IrqBrowserContainer(context: Context) {
  private val appContext = context.applicationContext

  val videoUrlDetector: VideoUrlDetector = YouTubeVideoUrlDetector()
  val videoMetadataResolver: VideoMetadataResolver = YouTubeOEmbedMetadataResolver()
  val downloadBridge: DownloadBridge = DefaultDownloadBridge()
  val customTabAuthLauncher: CustomTabAuthLauncher = CustomTabAuthLauncher(appContext)

  private val geckoSessionManager = GeckoBrowserSessionManager(appContext)
  val sessionManager: BrowserSessionManager = geckoSessionManager
  val browserEngine: BrowserEngine = GeckoBrowserEngine(
    sessionManager = geckoSessionManager,
    videoUrlDetector = videoUrlDetector
  )

  private val storageProvider = LocalStorageProvider(appContext)
  val historyRepository: BrowserHistoryRepository = storageProvider.historyRepository
  val bookmarkRepository: BookmarkRepository = storageProvider.bookmarkRepository
  val bridgeQueueRepository: BridgeQueueRepository = storageProvider.bridgeQueueRepository
  val preferencesRepository: BrowserPreferencesRepository = storageProvider.preferencesRepository
}
