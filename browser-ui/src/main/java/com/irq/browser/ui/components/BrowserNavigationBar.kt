package com.irq.browser.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.irq.browser.ui.R

@Composable
fun BrowserNavigationBar(
  canGoBack: Boolean,
  canGoForward: Boolean,
  isLoading: Boolean,
  bridgeQueueCount: Int = 0,
  onBack: () -> Unit,
  onForward: () -> Unit,
  onReloadOrStop: () -> Unit,
  onHome: () -> Unit,
  onOpenLibrary: () -> Unit,
  onOpenSettings: () -> Unit,
  modifier: Modifier = Modifier
) {
  Surface(
    color = MaterialTheme.colorScheme.surface,
    tonalElevation = 4.dp,
    shadowElevation = 6.dp,
    modifier = modifier.fillMaxWidth()
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .navigationBarsPadding()
        .padding(horizontal = 8.dp, vertical = 4.dp),
      horizontalArrangement = Arrangement.Center,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Row(
        modifier = Modifier
          .widthIn(max = 720.dp)
          .fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
      ) {
        IconButton(
          onClick = onBack,
          enabled = canGoBack,
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("nav_back_button")
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = stringResource(R.string.nav_back_cd),
            tint = if (canGoBack) {
              MaterialTheme.colorScheme.onSurface
            } else {
              MaterialTheme.colorScheme.onSurface.copy(alpha = 0.32f)
            }
          )
        }

        IconButton(
          onClick = onForward,
          enabled = canGoForward,
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("nav_forward_button")
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
            contentDescription = stringResource(R.string.nav_forward_cd),
            tint = if (canGoForward) {
              MaterialTheme.colorScheme.onSurface
            } else {
              MaterialTheme.colorScheme.onSurface.copy(alpha = 0.32f)
            }
          )
        }

        IconButton(
          onClick = onReloadOrStop,
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("nav_reload_button")
        ) {
          Icon(
            imageVector = if (isLoading) Icons.Rounded.Close else Icons.Rounded.Refresh,
            contentDescription = stringResource(
              if (isLoading) R.string.nav_stop_cd else R.string.nav_refresh_cd
            ),
            tint = MaterialTheme.colorScheme.onSurface
          )
        }

        IconButton(
          onClick = onHome,
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("nav_home_button")
        ) {
          Icon(
            imageVector = Icons.Rounded.Home,
            contentDescription = stringResource(R.string.nav_home_cd),
            tint = MaterialTheme.colorScheme.primary
          )
        }

        IconButton(
          onClick = onOpenLibrary,
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("nav_library_button")
        ) {
          Icon(
            imageVector = Icons.Rounded.Bookmarks,
            contentDescription = stringResource(R.string.nav_library_cd),
            tint = MaterialTheme.colorScheme.onSurface
          )
        }

        IconButton(
          onClick = onOpenSettings,
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("nav_settings_button")
        ) {
          BadgedBox(
            badge = {
              if (bridgeQueueCount > 0) {
                Badge(
                  containerColor = MaterialTheme.colorScheme.primary,
                  contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                  Text(text = if (bridgeQueueCount > 99) "99+" else bridgeQueueCount.toString())
                }
              }
            }
          ) {
            Icon(
              imageVector = Icons.Rounded.Tune,
              contentDescription = stringResource(R.string.nav_settings_cd),
              tint = MaterialTheme.colorScheme.onSurface
            )
          }
        }
      }
    }
  }
}
