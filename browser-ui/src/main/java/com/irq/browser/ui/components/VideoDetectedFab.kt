package com.irq.browser.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.irq.browser.downloadbridge.DownloadQualityPreset
import com.irq.browser.ui.R
import com.irq.browser.urldetector.VideoType
import com.irq.browser.urldetector.VideoUrlInfo

@Composable
fun VideoDetectedFab(
  detectedVideo: VideoUrlInfo?,
  selectedQuality: DownloadQualityPreset = DownloadQualityPreset.HD_720P,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  AnimatedVisibility(
    visible = detectedVideo != null,
    enter = scaleIn(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
    exit = scaleOut() + fadeOut(),
    modifier = modifier
  ) {
    val video = detectedVideo ?: return@AnimatedVisibility
    val shape = RoundedCornerShape(24.dp)
    val gradientBrush = Brush.horizontalGradient(
      colors = listOf(
        MaterialTheme.colorScheme.primary,
        MaterialTheme.colorScheme.secondary
      )
    )

    Surface(
      shape = shape,
      color = Color.Transparent,
      border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
      modifier = Modifier
        .shadow(elevation = 10.dp, shape = shape, clip = false)
        .clip(shape)
        .background(gradientBrush)
        .minimumInteractiveComponentSize()
        .clickable(onClick = onClick)
        .testTag("video_detected_fab")
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Box(
          modifier = Modifier
            .size(30.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(Color.White.copy(alpha = 0.20f)),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = Icons.Rounded.Download,
            contentDescription = stringResource(R.string.video_detected_fab),
            tint = Color.White,
            modifier = Modifier.size(20.dp)
          )
        }

        Text(
          text = stringResource(R.string.video_detected_download_cta, selectedQuality.shortLabel),
          style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
          color = Color.White
        )

        Surface(
          color = Color.Black.copy(alpha = 0.24f),
          shape = RoundedCornerShape(10.dp)
        ) {
          Text(
            text = stringResource(videoTypeLabelRes(video.type)),
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
          )
        }
      }
    }
  }
}

fun videoTypeLabelRes(type: VideoType): Int = when (type) {
  VideoType.WATCH -> R.string.video_type_watch
  VideoType.SHORTS -> R.string.video_type_shorts
  VideoType.LIVE -> R.string.video_type_live
  VideoType.SHORT_LINK -> R.string.video_type_short_link
  VideoType.EMBED -> R.string.video_type_embed
}
