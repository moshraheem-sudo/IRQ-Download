package com.irq.browser.urldetector

/**
 * Normalized metadata extracted from a detected YouTube video URL.
 */
data class VideoUrlInfo(
  val videoId: String,
  val type: VideoType,
  val originalUrl: String,
  val canonicalUrl: String,
  val shareUrl: String,
  val startSeconds: Long? = null,
  val strippedTrackingParams: List<String> = emptyList()
)
