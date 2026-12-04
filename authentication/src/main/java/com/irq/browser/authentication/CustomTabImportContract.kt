package com.irq.browser.authentication

import android.content.Intent
import com.irq.browser.urldetector.VideoUrlDetector
import com.irq.browser.urldetector.YouTubeVideoUrlDetector

/**
 * Defines safe, non-intrusive URL handoff contracts between Chrome Custom Tabs and IRQ Browser.
 * Never reads or intercepts authentication tokens, passwords, or session cookies.
 */
object CustomTabImportContract {
  const val ACTION_IMPORT_FROM_CUSTOM_TAB = "com.irq.browser.action.IMPORT_FROM_CUSTOM_TAB"
  const val EXTRA_SOURCE_URL = "com.irq.browser.extra.SOURCE_URL"

  private val urlRegex = Regex("""https?://[^\s<>"{}|\\^`\[\]]+""", RegexOption.IGNORE_CASE)

  /**
   * Extracts a clean HTTP/HTTPS URL from incoming [Intent.ACTION_SEND], [Intent.ACTION_VIEW],
   * or Custom Tabs action button intents.
   */
  fun extractUrlFromIntent(
    intent: Intent?,
    detector: VideoUrlDetector = YouTubeVideoUrlDetector()
  ): String? {
    if (intent == null) return null

    val directExtra = intent.getStringExtra(EXTRA_SOURCE_URL)?.trim()
    if (!directExtra.isNullOrEmpty() && isWebUrl(directExtra)) {
      return detector.normalizeUrl(directExtra)
    }

    if (intent.action == Intent.ACTION_VIEW || intent.action == ACTION_IMPORT_FROM_CUSTOM_TAB) {
      val dataString = intent.dataString?.trim()
      if (!dataString.isNullOrEmpty() && isWebUrl(dataString)) {
        return detector.normalizeUrl(dataString)
      }
    }

    if (intent.action == Intent.ACTION_SEND) {
      val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)?.trim().orEmpty()
      val matchedUrl = urlRegex.find(sharedText)?.value
      if (!matchedUrl.isNullOrEmpty() && isWebUrl(matchedUrl)) {
        return detector.normalizeUrl(matchedUrl)
      }
    }

    return null
  }

  private fun isWebUrl(url: String): Boolean =
    url.startsWith("https://", ignoreCase = true) || url.startsWith("http://", ignoreCase = true)
}
