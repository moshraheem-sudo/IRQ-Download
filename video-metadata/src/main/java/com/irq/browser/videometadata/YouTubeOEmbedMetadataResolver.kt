package com.irq.browser.videometadata

import com.irq.browser.urldetector.VideoUrlInfo
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

/**
 * Fetches official public metadata from YouTube's oEmbed endpoint without using user cookies,
 * auth headers, or private scraping APIs.
 */
class YouTubeOEmbedMetadataResolver(
  baseUrl: String = OFFICIAL_YOUTUBE_BASE_URL,
  httpClient: OkHttpClient = defaultCookielessClient()
) : VideoMetadataResolver {

  private val cache = ConcurrentHashMap<String, VideoMetadata>()

  private val service: YouTubeOEmbedService by lazy {
    val moshi = Moshi.Builder()
      .addLast(KotlinJsonAdapterFactory())
      .build()

    Retrofit.Builder()
      .baseUrl(baseUrl)
      .client(httpClient)
      .addConverterFactory(MoshiConverterFactory.create(moshi))
      .build()
      .create(YouTubeOEmbedService::class.java)
  }

  override suspend fun resolve(videoInfo: VideoUrlInfo): MetadataResolutionResult {
    cache[videoInfo.videoId]?.let { cached ->
      return MetadataResolutionResult.Success(cached.copy(videoType = videoInfo.type))
    }

    return withContext(Dispatchers.IO) {
      try {
        val response = service.getOEmbed(videoUrl = videoInfo.canonicalUrl)
        if (!response.isSuccessful) {
          return@withContext when (response.code()) {
            401, 403, 404 -> MetadataResolutionResult.Unavailable(
              videoId = videoInfo.videoId,
              reason = "Public metadata unavailable (HTTP ${response.code()})."
            )
            else -> MetadataResolutionResult.NetworkError(
              videoId = videoInfo.videoId,
              message = "oEmbed request failed with HTTP ${response.code()}."
            )
          }
        }

        val body = response.body()
        if (body == null || body.title.isNullOrBlank()) {
          return@withContext MetadataResolutionResult.Unavailable(
            videoId = videoInfo.videoId,
            reason = "YouTube oEmbed returned empty metadata."
          )
        }

        val resolvedThumbnail = sanitizeHttpsUrl(body.thumbnailUrl)
          ?: "https://i.ytimg.com/vi/${videoInfo.videoId}/hqdefault.jpg"

        val metadata = VideoMetadata(
          videoId = videoInfo.videoId,
          title = body.title.trim(),
          authorName = body.authorName?.trim().orEmpty().ifEmpty { "YouTube Creator" },
          authorUrl = sanitizeHttpsUrl(body.authorUrl),
          thumbnailUrl = resolvedThumbnail,
          canonicalUrl = videoInfo.canonicalUrl,
          videoType = videoInfo.type,
          providerName = body.providerName?.trim().orEmpty().ifEmpty { "YouTube" },
          width = body.width,
          height = body.height
        )
        cache[videoInfo.videoId] = metadata
        MetadataResolutionResult.Success(metadata)
      } catch (cancel: CancellationException) {
        throw cancel
      } catch (t: Throwable) {
        MetadataResolutionResult.NetworkError(
          videoId = videoInfo.videoId,
          message = t.message ?: "Unable to fetch video metadata.",
          cause = t
        )
      }
    }
  }

  override fun clearCache() {
    cache.clear()
  }

  private fun sanitizeHttpsUrl(raw: String?): String? {
    val trimmed = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    return when {
      trimmed.startsWith("https://", ignoreCase = true) -> trimmed
      trimmed.startsWith("http://", ignoreCase = true) -> "https://" + trimmed.removePrefix("http://")
      else -> null
    }
  }

  companion object {
    const val OFFICIAL_YOUTUBE_BASE_URL = "https://www.youtube.com/"

    /**
     * Cookieless HTTP client with no session cookies or authorization tokens.
     */
    fun defaultCookielessClient(): OkHttpClient =
      OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()
  }
}
