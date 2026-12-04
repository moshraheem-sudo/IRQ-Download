package com.irq.browser.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Hd
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Sd
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import com.irq.browser.downloadbridge.DownloadQualityPreset
import com.irq.browser.ui.R
import com.irq.browser.ui.VideoMetadataSheetState
import com.irq.browser.urldetector.VideoUrlInfo

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VideoMetadataBottomSheet(
  videoInfo: VideoUrlInfo,
  sheetState: VideoMetadataSheetState,
  selectedQuality: DownloadQualityPreset,
  monoFontFamily: FontFamily = FontFamily.Monospace,
  onSelectQuality: (DownloadQualityPreset) -> Unit,
  onDismiss: () -> Unit,
  onRetry: () -> Unit,
  onCopyLink: (String) -> Unit,
  onShareLink: (String, String?) -> Unit,
  onSendToBridge: () -> Unit,
  onOpenCustomTabs: (String) -> Unit
) {
  val modalState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = modalState,
    containerColor = MaterialTheme.colorScheme.surface,
    modifier = Modifier.testTag("video_metadata_bottom_sheet")
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .navigationBarsPadding()
        .padding(horizontal = 20.dp)
        .padding(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = stringResource(R.string.sheet_video_details_title),
          style = MaterialTheme.typography.titleLarge
        )

        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.primaryContainer
        ) {
          Text(
            text = stringResource(videoTypeLabelRes(videoInfo.type)),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
          )
        }
      }

      when (sheetState) {
        VideoMetadataSheetState.Hidden -> Unit

        VideoMetadataSheetState.Loading -> {
          Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier
              .fillMaxWidth()
              .height(170.dp)
          ) {
            Column(
              modifier = Modifier.fillMaxSize(),
              verticalArrangement = Arrangement.Center,
              horizontalAlignment = Alignment.CenterHorizontally
            ) {
              CircularProgressIndicator(modifier = Modifier.size(32.dp))
              Spacer(modifier = Modifier.height(12.dp))
              Text(
                text = stringResource(R.string.sheet_video_loading),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }
        }

        is VideoMetadataSheetState.Loaded -> {
          val metadata = sheetState.metadata
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .aspectRatio(16f / 9f)
              .clip(RoundedCornerShape(18.dp))
              .background(MaterialTheme.colorScheme.surfaceContainerHigh)
          ) {
            SubcomposeAsyncImage(
              model = metadata.thumbnailUrl,
              contentDescription = metadata.title,
              contentScale = ContentScale.Crop,
              loading = {
                Box(
                  modifier = Modifier.fillMaxSize(),
                  contentAlignment = Alignment.Center
                ) {
                  CircularProgressIndicator(modifier = Modifier.size(28.dp))
                }
              },
              error = {
                Box(
                  modifier = Modifier.fillMaxSize(),
                  contentAlignment = Alignment.Center
                ) {
                  Icon(
                    imageVector = Icons.Rounded.PlayCircleOutline,
                    contentDescription = null,
                    modifier = Modifier.size(48.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                }
              },
              modifier = Modifier.fillMaxSize()
            )

            Box(
              modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .align(Alignment.BottomCenter)
                .background(
                  Brush.verticalGradient(
                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.65f))
                  )
                )
            )

            Surface(
              color = Color.Black.copy(alpha = 0.62f),
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(10.dp)
            ) {
              Text(
                text = videoInfo.videoId,
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = monoFontFamily),
                color = Color.White,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
              )
            }
          }

          Text(
            text = metadata.title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.testTag("video_metadata_title")
          )

          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Icon(
              imageVector = Icons.Rounded.Person,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(18.dp)
            )
            Text(
              text = metadata.authorName,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.testTag("video_metadata_author")
            )
          }
        }

        is VideoMetadataSheetState.Unavailable -> {
          Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
            modifier = Modifier.fillMaxWidth()
          ) {
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              Text(
                text = stringResource(R.string.sheet_video_unavailable),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onErrorContainer
              )
              Text(
                text = sheetState.reason,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.85f)
              )
              OutlinedButton(
                onClick = onRetry,
                modifier = Modifier.testTag("retry_metadata_button")
              ) {
                Icon(imageVector = Icons.Rounded.Refresh, contentDescription = null)
                Text(
                  text = stringResource(R.string.action_retry),
                  modifier = Modifier.padding(start = 6.dp)
                )
              }
            }
          }
        }
      }

      // Download Quality & Format Picker Grid
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = stringResource(R.string.quality_section_title),
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onSurface
        )

        val qualityRows = DownloadQualityPreset.entries.chunked(2)
        qualityRows.forEach { rowPresets ->
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            rowPresets.forEach { preset ->
              QualityPresetCard(
                preset = preset,
                selected = preset == selectedQuality,
                onClick = { onSelectQuality(preset) },
                modifier = Modifier.weight(1f)
              )
            }
          }
        }
      }

      // Distinctive Gradient Primary Download CTA Button
      val chosenLabel = stringResource(qualityLabelRes(selectedQuality))
      val ctaShape = RoundedCornerShape(18.dp)
      val ctaBrush = Brush.horizontalGradient(
        colors = listOf(
          MaterialTheme.colorScheme.primary,
          MaterialTheme.colorScheme.secondary
        )
      )

      Surface(
        shape = ctaShape,
        color = Color.Transparent,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
        modifier = Modifier
          .fillMaxWidth()
          .shadow(elevation = 8.dp, shape = ctaShape, clip = false)
          .clip(ctaShape)
          .background(ctaBrush)
          .minimumInteractiveComponentSize()
          .clickable(onClick = onSendToBridge)
          .testTag("send_to_bridge_button")
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 14.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.Center
        ) {
          Box(
            modifier = Modifier
              .size(28.dp)
              .clip(RoundedCornerShape(8.dp))
              .background(Color.White.copy(alpha = 0.22f)),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = Icons.Rounded.Download,
              contentDescription = null,
              tint = Color.White,
              modifier = Modifier.size(18.dp)
            )
          }
          Text(
            text = stringResource(R.string.action_download_with_quality, chosenLabel),
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 10.dp)
          )
        }
      }

      // Clean Canonical URL & Video ID inspection card
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
      ) {
        Column(
          modifier = Modifier.padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = stringResource(R.string.sheet_video_id_label),
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
              text = videoInfo.videoId,
              style = MaterialTheme.typography.labelLarge.copy(fontFamily = monoFontFamily),
              color = MaterialTheme.colorScheme.primary
            )
          }

          Text(
            text = stringResource(R.string.sheet_canonical_url_label),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )

          Text(
            text = videoInfo.canonicalUrl,
            style = MaterialTheme.typography.bodySmall.copy(fontFamily = monoFontFamily),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.testTag("video_canonical_url_text")
          )

          if (videoInfo.strippedTrackingParams.isNotEmpty()) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              Icon(
                imageVector = Icons.Rounded.VerifiedUser,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.size(16.dp)
              )
              Text(
                text = stringResource(
                  R.string.sheet_tracking_stripped,
                  videoInfo.strippedTrackingParams.size
                ),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.tertiary
              )
            }
          }
        }
      }

      val shareTitle = (sheetState as? VideoMetadataSheetState.Loaded)?.metadata?.title

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        FilledTonalButton(
          onClick = { onCopyLink(videoInfo.canonicalUrl) },
          modifier = Modifier
            .weight(1f)
            .height(48.dp)
            .testTag("copy_link_button"),
          shape = RoundedCornerShape(14.dp)
        ) {
          Icon(
            imageVector = Icons.Rounded.ContentCopy,
            contentDescription = null,
            modifier = Modifier.size(18.dp)
          )
          Text(
            text = stringResource(R.string.action_copy_link),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 6.dp)
          )
        }

        FilledTonalButton(
          onClick = { onShareLink(videoInfo.canonicalUrl, shareTitle) },
          modifier = Modifier
            .weight(1f)
            .height(48.dp)
            .testTag("share_link_button"),
          shape = RoundedCornerShape(14.dp)
        ) {
          Icon(
            imageVector = Icons.Rounded.Share,
            contentDescription = null,
            modifier = Modifier.size(18.dp)
          )
          Text(
            text = stringResource(R.string.action_share_link),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 6.dp)
          )
        }
      }

      OutlinedButton(
        onClick = { onOpenCustomTabs(videoInfo.canonicalUrl) },
        modifier = Modifier
          .fillMaxWidth()
          .height(48.dp)
          .testTag("sheet_custom_tabs_button"),
        shape = RoundedCornerShape(14.dp)
      ) {
        Icon(imageVector = Icons.Rounded.OpenInBrowser, contentDescription = null)
        Text(
          text = stringResource(R.string.action_open_custom_tabs),
          modifier = Modifier.padding(start = 8.dp)
        )
      }
    }
  }
}

@Composable
private fun QualityPresetCard(
  preset: DownloadQualityPreset,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  val containerColor = if (selected) {
    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
  } else {
    MaterialTheme.colorScheme.surfaceContainerLow
  }
  val border = if (selected) {
    BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
  } else {
    BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
  }

  Surface(
    shape = RoundedCornerShape(14.dp),
    color = containerColor,
    border = border,
    modifier = modifier
      .clip(RoundedCornerShape(14.dp))
      .minimumInteractiveComponentSize()
      .clickable(onClick = onClick)
      .testTag("quality_option_${preset.name}")
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      Icon(
        imageVector = qualityIcon(preset),
        contentDescription = null,
        tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(20.dp)
      )
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = stringResource(qualityLabelRes(preset)),
          style = MaterialTheme.typography.labelLarge,
          color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
        Text(
          text = stringResource(qualityDescRes(preset)),
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
      }
      if (selected) {
        Icon(
          imageVector = Icons.Rounded.CheckCircle,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(16.dp)
        )
      }
    }
  }
}

fun qualityIcon(preset: DownloadQualityPreset): ImageVector = when (preset) {
  DownloadQualityPreset.BEST_AVAILABLE -> Icons.Rounded.AutoAwesome
  DownloadQualityPreset.FHD_1080P -> Icons.Rounded.HighQuality
  DownloadQualityPreset.HD_720P -> Icons.Rounded.Hd
  DownloadQualityPreset.SD_480P -> Icons.Rounded.Sd
  DownloadQualityPreset.DATA_SAVER_360P -> Icons.Rounded.Speed
  DownloadQualityPreset.AUDIO_ONLY -> Icons.Rounded.MusicNote
}

fun qualityLabelRes(preset: DownloadQualityPreset): Int = when (preset) {
  DownloadQualityPreset.BEST_AVAILABLE -> R.string.quality_best_label
  DownloadQualityPreset.FHD_1080P -> R.string.quality_1080p_label
  DownloadQualityPreset.HD_720P -> R.string.quality_720p_label
  DownloadQualityPreset.SD_480P -> R.string.quality_480p_label
  DownloadQualityPreset.DATA_SAVER_360P -> R.string.quality_360p_label
  DownloadQualityPreset.AUDIO_ONLY -> R.string.quality_audio_label
}

fun qualityDescRes(preset: DownloadQualityPreset): Int = when (preset) {
  DownloadQualityPreset.BEST_AVAILABLE -> R.string.quality_best_desc
  DownloadQualityPreset.FHD_1080P -> R.string.quality_1080p_desc
  DownloadQualityPreset.HD_720P -> R.string.quality_720p_desc
  DownloadQualityPreset.SD_480P -> R.string.quality_480p_desc
  DownloadQualityPreset.DATA_SAVER_360P -> R.string.quality_360p_desc
  DownloadQualityPreset.AUDIO_ONLY -> R.string.quality_audio_desc
}
