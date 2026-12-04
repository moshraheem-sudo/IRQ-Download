package com.irq.browser.videometadata

import com.irq.browser.urldetector.VideoUrlInfo

/**
 * Public contract for fetching official public metadata for a detected video.
 */
interface VideoMetadataResolver {
  suspend fun resolve(videoInfo: VideoUrlInfo): MetadataResolutionResult
  fun clearCache()
}
