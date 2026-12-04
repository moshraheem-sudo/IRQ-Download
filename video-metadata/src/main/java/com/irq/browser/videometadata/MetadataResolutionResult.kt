package com.irq.browser.videometadata

/**
 * Result of resolving public video metadata.
 */
sealed class MetadataResolutionResult {
  data class Success(val metadata: VideoMetadata) : MetadataResolutionResult()
  data class Unavailable(val videoId: String, val reason: String) : MetadataResolutionResult()
  data class NetworkError(
    val videoId: String,
    val message: String,
    val cause: Throwable? = null
  ) : MetadataResolutionResult()
}
