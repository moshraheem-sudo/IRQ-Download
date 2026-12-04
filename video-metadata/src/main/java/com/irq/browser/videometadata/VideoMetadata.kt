package com.irq.browser.videometadata

import com.irq.browser.urldetector.VideoType

/**
 * Public metadata resolved from official YouTube endpoints.
 */
data class VideoMetadata(
  val videoId: String,
  val title: String,
  val authorName: String,
  val authorUrl: String?,
  val thumbnailUrl: String,
  val canonicalUrl: String,
  val videoType: VideoType,
  val providerName: String = "YouTube",
  val width: Int? = null,
  val height: Int? = null,
  val fetchedAtEpochMs: Long = System.currentTimeMillis()
)
