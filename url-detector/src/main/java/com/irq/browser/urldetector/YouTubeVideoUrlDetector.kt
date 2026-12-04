package com.irq.browser.urldetector

import java.net.URI
import java.net.URLDecoder
import java.net.URLEncoder

/**
 * Production implementation of [VideoUrlDetector] supporting YouTube watch, Shorts, Live,
 * youtu.be short links, embed, path-watch, SPA hash routes (`#/watch?v=`), Google redirects,
 * `vnd.youtube:` deep links, and tracking query parameter stripping.
 */
class YouTubeVideoUrlDetector : VideoUrlDetector {

  override fun detect(url: String?): VideoUrlInfo? = detectInternal(url, depth = 0)

  private fun detectInternal(url: String?, depth: Int): VideoUrlInfo? {
    if (depth > 3) return null
    val raw = url?.trim()?.takeIf { it.isNotEmpty() } ?: return null

    // Handle Android intent:// or vnd.youtube:// / youtube:// deep links if pasted or intercepted
    if (raw.startsWith("vnd.youtube:", ignoreCase = true) ||
      raw.startsWith("youtube:", ignoreCase = true)
    ) {
      val converted = convertDeepLinkToHttps(raw) ?: return null
      return detectInternal(converted, depth + 1)?.copy(originalUrl = raw)
    }

    if (raw.startsWith("intent://", ignoreCase = true)) {
      val fallbackOrHttps = extractHttpsFromIntentUri(raw) ?: return null
      return detectInternal(fallbackOrHttps, depth + 1)?.copy(originalUrl = raw)
    }

    val candidateUrl = normalizeSchemelessKnownYouTube(raw) ?: raw
    val uri = parseSafeUri(candidateUrl) ?: return null
    val scheme = uri.scheme?.lowercase() ?: return null
    if (scheme != "http" && scheme != "https") return null

    val host = uri.host?.lowercase()?.removePrefix("www.") ?: return null

    // Unwrap Google Search redirect links: https://www.google.com/url?q=https://www.youtube.com/watch?v=...
    if (host == "google.com" || host.endsWith(".google.com")) {
      if (uri.path == "/url") {
        val params = parseQueryParams(uri.rawQuery)
        val target = params["q"] ?: params["url"] ?: return null
        return detectInternal(target, depth + 1)?.copy(originalUrl = raw)
      }
      return null
    }

    if (host !in SUPPORTED_HOSTS) return null

    // Handle mobile SPA hash routes such as https://m.youtube.com/#/watch?v=ID or #/shorts/ID
    val fragment = uri.rawFragment?.trim()
    if (!fragment.isNullOrEmpty() && (fragment.startsWith("/") || fragment.startsWith("watch"))) {
      val normalizedFrag = if (fragment.startsWith("/")) fragment else "/$fragment"
      val fragmentResult = detectInternal("https://$host$normalizedFrag", depth + 1)
      if (fragmentResult != null) {
        return fragmentResult.copy(originalUrl = raw)
      }
    }

    val queryParams = parseQueryParams(uri.rawQuery)
    val strippedParams = queryParams.keys.filter { it.lowercase() in TRACKING_PARAMS }

    // Handle YouTube attribution redirect links like youtube.com/attribution_link?u=/watch?v=...
    if (host != "youtu.be" && uri.path == "/attribution_link") {
      val nested = queryParams["u"] ?: return null
      val decodedNested = decodeUrlComponent(nested)
      val nestedUrl = if (decodedNested.startsWith("http")) decodedNested else "https://www.youtube.com$decodedNested"
      return detectInternal(nestedUrl, depth + 1)?.copy(originalUrl = raw)
    }

    val segments = uri.path
      ?.split('/')
      ?.filter { it.isNotBlank() }
      .orEmpty()

    val extracted: Pair<String, VideoType>? = when {
      host == "youtu.be" -> {
        val candidate = segments.firstOrNull()
        if (isValidVideoId(candidate)) candidate!! to VideoType.SHORT_LINK else null
      }
      segments.firstOrNull() == "watch" -> {
        val candidate = queryParams["v"] ?: segments.getOrNull(1)
        if (isValidVideoId(candidate)) candidate!! to VideoType.WATCH else null
      }
      segments.size >= 2 && segments[0] == "shorts" -> {
        val candidate = segments[1]
        if (isValidVideoId(candidate)) candidate to VideoType.SHORTS else null
      }
      segments.size >= 2 && segments[0] == "live" -> {
        val candidate = segments[1]
        if (isValidVideoId(candidate)) candidate to VideoType.LIVE else null
      }
      segments.size >= 2 && (segments[0] == "embed" || segments[0] == "v" || segments[0] == "e") -> {
        val candidate = segments[1]
        if (isValidVideoId(candidate)) candidate to VideoType.EMBED else null
      }
      else -> null
    }

    val (videoId, type) = extracted ?: return null
    val canonicalUrl = when (type) {
      VideoType.SHORTS -> "https://www.youtube.com/shorts/$videoId"
      VideoType.LIVE -> "https://www.youtube.com/live/$videoId"
      VideoType.WATCH, VideoType.SHORT_LINK, VideoType.EMBED -> "https://www.youtube.com/watch?v=$videoId"
    }
    val shareUrl = "https://youtu.be/$videoId"
    val startSeconds = parseTimestampSeconds(queryParams["t"] ?: queryParams["start"])

    return VideoUrlInfo(
      videoId = videoId,
      type = type,
      originalUrl = raw,
      canonicalUrl = canonicalUrl,
      shareUrl = shareUrl,
      startSeconds = startSeconds,
      strippedTrackingParams = strippedParams
    )
  }

  override fun isSupportedYouTubeUrl(url: String?): Boolean {
    val raw = url?.trim()?.takeIf { it.isNotEmpty() } ?: return false
    val candidate = normalizeSchemelessKnownYouTube(raw) ?: raw
    val uri = parseSafeUri(candidate) ?: return false
    val scheme = uri.scheme?.lowercase() ?: return false
    if (scheme != "http" && scheme != "https") return false
    val host = uri.host?.lowercase()?.removePrefix("www.") ?: return false
    return host in SUPPORTED_HOSTS
  }

  override fun normalizeUrl(url: String): String {
    val detected = detect(url)
    if (detected != null) {
      return detected.canonicalUrl
    }

    val candidate = normalizeSchemelessKnownYouTube(url.trim()) ?: url.trim()
    val uri = parseSafeUri(candidate) ?: return url.trim()
    val host = uri.host?.lowercase()?.removePrefix("www.") ?: return url.trim()
    if (host !in SUPPORTED_HOSTS) return url.trim()

    val params = parseQueryParams(uri.rawQuery)
    val keptParams = params.filterKeys { it.lowercase() !in TRACKING_PARAMS }
    val normalizedQuery = if (keptParams.isEmpty()) {
      null
    } else {
      keptParams.entries.joinToString("&") { (k, v) ->
        "${encodeUrlComponent(k)}=${encodeUrlComponent(v)}"
      }
    }

    val normalizedScheme = if (uri.scheme.equals("http", ignoreCase = true)) "https" else (uri.scheme ?: "https")
    val path = uri.rawPath.orEmpty()
    return buildString {
      append(normalizedScheme)
      append("://")
      append(uri.host)
      append(path)
      if (!normalizedQuery.isNullOrEmpty()) {
        append("?")
        append(normalizedQuery)
      }
    }
  }

  private fun normalizeSchemelessKnownYouTube(raw: String): String? {
    if (raw.contains("://") || raw.contains(' ')) return null
    val hostCandidate = raw.substringBefore('/').substringBefore('?').lowercase().removePrefix("www.")
    return if (hostCandidate in SUPPORTED_HOSTS) "https://$raw" else null
  }

  private fun convertDeepLinkToHttps(raw: String): String? {
    val afterColon = raw.substringAfter(':').trimStart('/')
    if (afterColon.isEmpty()) return null
    val idOnly = afterColon.substringBefore('?').substringBefore('/')
    if (isValidVideoId(idOnly)) {
      val query = afterColon.substringAfter('?', "")
      return if (query.isNotEmpty()) "https://www.youtube.com/watch?v=$idOnly&$query" else "https://www.youtube.com/watch?v=$idOnly"
    }
    return when {
      afterColon.startsWith("www.youtube.com", ignoreCase = true) ||
        afterColon.startsWith("m.youtube.com", ignoreCase = true) ||
        afterColon.startsWith("youtube.com", ignoreCase = true) ||
        afterColon.startsWith("youtu.be", ignoreCase = true) -> "https://$afterColon"
      afterColon.startsWith("watch", ignoreCase = true) ||
        afterColon.startsWith("shorts/", ignoreCase = true) ||
        afterColon.startsWith("live/", ignoreCase = true) -> "https://www.youtube.com/$afterColon"
      else -> null
    }
  }

  private fun extractHttpsFromIntentUri(raw: String): String? {
    val fallbackRegex = Regex("""S\.browser_fallback_url=([^;]+)""")
    fallbackRegex.find(raw)?.groupValues?.getOrNull(1)?.let { encoded ->
      val decoded = decodeUrlComponent(encoded)
      if (decoded.startsWith("https://", ignoreCase = true) || decoded.startsWith("http://", ignoreCase = true)) {
        return decoded
      }
    }
    val hostAndPath = raw.removePrefix("intent://").substringBefore("#Intent")
    if (hostAndPath.isNotBlank() && !hostAndPath.contains(' ')) {
      return "https://$hostAndPath"
    }
    return null
  }

  private fun parseSafeUri(raw: String): URI? =
    try {
      URI(raw)
    } catch (_: Exception) {
      null
    }

  private fun parseQueryParams(rawQuery: String?): Map<String, String> {
    if (rawQuery.isNullOrBlank()) return emptyMap()
    val result = LinkedHashMap<String, String>()
    for (pair in rawQuery.split('&')) {
      if (pair.isBlank()) continue
      val idx = pair.indexOf('=')
      if (idx <= 0) continue
      val key = decodeUrlComponent(pair.substring(0, idx))
      val value = decodeUrlComponent(pair.substring(idx + 1))
      if (key.isNotBlank()) {
        result[key] = value
      }
    }
    return result
  }

  private fun parseTimestampSeconds(raw: String?): Long? {
    if (raw.isNullOrBlank()) return null
    val cleaned = raw.trim().lowercase()
    cleaned.toLongOrNull()?.let { return it.takeIf { sec -> sec >= 0 } }

    // Supports formats like 1h2m30s, 2m10s, 45s
    val match = DURATION_REGEX.matchEntire(cleaned) ?: return null
    val hours = match.groupValues[1].toLongOrNull() ?: 0L
    val minutes = match.groupValues[2].toLongOrNull() ?: 0L
    val seconds = match.groupValues[3].toLongOrNull() ?: 0L
    val total = hours * 3600L + minutes * 60L + seconds
    return total.takeIf { it > 0 }
  }

  private fun isValidVideoId(candidate: String?): Boolean =
    candidate != null && VIDEO_ID_REGEX.matches(candidate)

  private fun decodeUrlComponent(value: String): String =
    try {
      URLDecoder.decode(value, Charsets.UTF_8.name())
    } catch (_: Exception) {
      value
    }

  private fun encodeUrlComponent(value: String): String =
    try {
      URLEncoder.encode(value, Charsets.UTF_8.name())
    } catch (_: Exception) {
      value
    }

  companion object {
    private val VIDEO_ID_REGEX = Regex("^[A-Za-z0-9_-]{11}$")
    private val DURATION_REGEX = Regex("^(?:(\\d+)h)?(?:(\\d+)m)?(?:(\\d+)s)?$")

    private val SUPPORTED_HOSTS = setOf(
      "youtube.com",
      "m.youtube.com",
      "music.youtube.com",
      "gaming.youtube.com",
      "youtube-nocookie.com",
      "youtu.be"
    )

    private val TRACKING_PARAMS = setOf(
      "si",
      "pp",
      "feature",
      "ab_channel",
      "utm_source",
      "utm_medium",
      "utm_campaign",
      "utm_term",
      "utm_content",
      "fbclid",
      "gclid",
      "yclid",
      "mc_cid",
      "mc_eid",
      "app"
    )
  }
}
