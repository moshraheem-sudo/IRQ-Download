package com.irq.browser.core

import kotlinx.coroutines.flow.StateFlow

/**
 * Manages browser engine session lifecycle and isolated session state persistence without
 * exposing cookies, tokens, or credentials to external modules.
 */
interface BrowserSessionManager {
  val activeSessionId: StateFlow<String?>
  val hasActiveSession: StateFlow<Boolean>

  fun ensureSession(initialUrl: String? = null)
  fun saveSnapshotUrl(url: String)
  fun getLastRestorableUrl(): String?
  fun resetSession(clearSiteData: Boolean = false)
}
