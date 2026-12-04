package com.irq.browser.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.irq.browser.core.BrowserError
import com.irq.browser.core.DirectDownloadCandidate
import com.irq.browser.ui.R

@Composable
fun BrowserErrorCard(
  error: BrowserError,
  onRetry: () -> Unit,
  onGoHome: () -> Unit,
  onOpenCustomTabs: () -> Unit,
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier
) {
  val (titleRes, detailText, icon) = when (error) {
    is BrowserError.NetworkError -> Triple(
      R.string.error_network_title,
      error.message,
      Icons.Rounded.ErrorOutline
    )
    is BrowserError.SecurityError -> Triple(
      R.string.error_security_title,
      error.reason,
      Icons.Rounded.Security
    )
    is BrowserError.EngineUnavailable -> Triple(
      R.string.error_engine_title,
      error.reason,
      Icons.Rounded.ErrorOutline
    )
    is BrowserError.PlaybackOrPageError -> Triple(
      R.string.error_playback_title,
      error.reason,
      Icons.Rounded.ErrorOutline
    )
  }

  Card(
    colors = CardDefaults.cardColors(
      containerColor = MaterialTheme.colorScheme.errorContainer,
      contentColor = MaterialTheme.colorScheme.onErrorContainer
    ),
    shape = RoundedCornerShape(20.dp),
    modifier = modifier
      .widthIn(max = 560.dp)
      .fillMaxWidth()
      .padding(16.dp)
      .testTag("browser_error_card")
  ) {
    Column(
      modifier = Modifier.padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Icon(imageVector = icon, contentDescription = null)
        Text(
          text = stringResource(titleRes),
          style = MaterialTheme.typography.titleMedium
        )
      }

      Text(
        text = detailText,
        style = MaterialTheme.typography.bodyMedium
      )

      Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState())
      ) {
        if (error !is BrowserError.SecurityError) {
          Button(
            onClick = onRetry,
            modifier = Modifier.testTag("error_retry_button")
          ) {
            Icon(imageVector = Icons.Rounded.Refresh, contentDescription = null)
            Text(
              text = stringResource(R.string.action_retry),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.padding(start = 6.dp)
            )
          }
        } else {
          Button(
            onClick = onGoHome,
            modifier = Modifier.testTag("error_home_button")
          ) {
            Text(
              text = stringResource(R.string.action_go_home),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
        }

        FilledTonalButton(
          onClick = onOpenCustomTabs,
          modifier = Modifier.testTag("error_custom_tabs_button")
        ) {
          Icon(imageVector = Icons.Rounded.OpenInBrowser, contentDescription = null)
          Text(
            text = stringResource(R.string.action_open_custom_tabs),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 6.dp)
          )
        }

        OutlinedButton(onClick = onDismiss) {
          Text(
            text = stringResource(R.string.action_dismiss),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }
      }
    }
  }
}

@Composable
fun DirectDownloadConfirmDialog(
  candidate: DirectDownloadCandidate,
  onConfirm: () -> Unit,
  onDismiss: () -> Unit
) {
  val label = candidate.suggestedFileName ?: candidate.url
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(text = stringResource(R.string.direct_download_title)) },
    text = { Text(text = stringResource(R.string.direct_download_message, label)) },
    confirmButton = {
      Button(
        onClick = onConfirm,
        modifier = Modifier.testTag("confirm_direct_download_button")
      ) {
        Text(text = stringResource(R.string.action_download_now))
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text(text = stringResource(R.string.action_cancel))
      }
    }
  )
}
