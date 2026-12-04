package com.irq.browser.urldetector

/**
 * Public contract for detecting and normalizing supported video URLs.
 */
interface VideoUrlDetector {
  /**
   * Parses [url] and returns normalized [VideoUrlInfo] if it represents a supported YouTube video,
   * or null if the URL is not a valid individual video page.
   */
  fun detect(url: String?): VideoUrlInfo?

  /**
   * Returns true if [url] belongs to a recognized YouTube domain.
   */
  fun isSupportedYouTubeUrl(url: String?): Boolean

  /**
   * Normalizes a YouTube URL by stripping known tracking parameters while preserving functional
   * query parameters such as `v`, `search_query`, `list`, `index`, and `t`.
   */
  fun normalizeUrl(url: String): String
}
