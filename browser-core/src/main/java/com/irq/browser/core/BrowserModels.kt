package com.irq.browser.core

import com.irq.browser.urldetector.VideoUrlInfo

/**
 * TLS and transport security details reported by the active browser engine.
 */
data class BrowserSecurityState(
  val isSecure: Boolean = false,
  val host: String? = null,
  val origin: String? = null
)

/**
 * Structured error model surfaced cleanly to UI layers without leaking sensitive tokens.
 */
sealed class BrowserError {
  data class NetworkError(
    val url: String,
    val errorCode: Int? = null,
    val message: String
  ) : BrowserError()

  data class SecurityError(
    val url: String,
    val reason: String
  ) : BrowserError()

  data class EngineUnavailable(
    val reason: String,
    val cause: Throwable? = null
  ) : BrowserError()

  data class PlaybackOrPageError(
    val url: String,
    val reason: String
  ) : BrowserError()
}

/**
 * Candidate direct file download intercepted from browser navigation (never a protected stream).
 */
data class DirectDownloadCandidate(
  val url: String,
  val suggestedFileName: String?,
  val mimeType: String?,
  val contentLengthBytes: Long?
)

/**
 * Emitted when a page completes loading or updates its title for history recording.
 */
data class VisitedPageEvent(
  val url: String,
  val title: String,
  val timestampEpochMs: Long = System.currentTimeMillis()
)

/**
 * Result of verifying whether the native browser engine is compatible with the current device/runtime.
 */
sealed class EngineCompatibilityResult {
  data class Compatible(
    val engineName: String,
    val supportedAbis: List<String>
  ) : EngineCompatibilityResult()

  data class Incompatible(
    val engineName: String,
    val reason: String
  ) : EngineCompatibilityResult()
}

/**
 * Reactive UI-ready snapshot of the active browser tab/session.
 */
data class BrowserState(
  val currentUrl: String = DEFAULT_YOUTUBE_HOME_URL,
  val pageTitle: String = "",
  val isLoading: Boolean = false,
  val loadingProgress: Int = 0,
  val canGoBack: Boolean = false,
  val canGoForward: Boolean = false,
  val isFullscreen: Boolean = false,
  val security: BrowserSecurityState = BrowserSecurityState(),
  val detectedVideo: VideoUrlInfo? = null,
  val isEngineReady: Boolean = false,
  val engineName: String = "GeckoView",
  val lastError: BrowserError? = null
) {
  companion object {
    const val DEFAULT_YOUTUBE_HOME_URL = "https://m.youtube.com/"
    const val DESKTOP_YOUTUBE_HOME_URL = "https://www.youtube.com/"
  }
}
