package com.irq.browser.core

import android.content.Context
import android.view.View
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Decoupled browser engine contract allowing IRQ Browser core to be embedded into IRQ Download
 * or swapped/tested independently of the main application module.
 */
interface BrowserEngine {
  val engineName: String
  val state: StateFlow<BrowserState>
  val directDownloads: SharedFlow<DirectDownloadCandidate>
  val visitedPages: SharedFlow<VisitedPageEvent>

  fun checkCompatibility(context: Context): EngineCompatibilityResult
  fun initialize(context: Context)
  fun createPlatformView(context: Context): View
  fun detachPlatformView()
  fun loadUrl(url: String)
  fun searchYouTube(query: String)
  fun goBack(): Boolean
  fun goForward(): Boolean
  fun reload()
  fun stopLoading()
  fun goHome(homeUrl: String = BrowserState.DEFAULT_YOUTUBE_HOME_URL)
  fun exitFullscreen()
  fun clearError()
  fun release()
}
