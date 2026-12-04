package com.irq.browser.videometadata

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Query

@JsonClass(generateAdapter = true)
internal data class OEmbedResponseDto(
  @Json(name = "title") val title: String?,
  @Json(name = "author_name") val authorName: String?,
  @Json(name = "author_url") val authorUrl: String?,
  @Json(name = "provider_name") val providerName: String?,
  @Json(name = "thumbnail_url") val thumbnailUrl: String?,
  @Json(name = "width") val width: Int?,
  @Json(name = "height") val height: Int?
)

internal interface YouTubeOEmbedService {
  @GET("oembed")
  suspend fun getOEmbed(
    @Query("url") videoUrl: String,
    @Query("format") format: String = "json"
  ): Response<OEmbedResponseDto>
}
