package com.irq.browser.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPasteGo
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Subscriptions
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.irq.browser.core.BrowserSecurityState
import com.irq.browser.ui.R

private data class QuickShortcut(
  val labelRes: Int,
  val icon: ImageVector,
  val url: String,
  val matchToken: String,
  val testTag: String
)

private val QuickYouTubeShortcuts = listOf(
  QuickShortcut(R.string.quick_home, Icons.Rounded.Home, "https://m.youtube.com/", "m.youtube.com/$", "quick_home_chip"),
  QuickShortcut(R.string.quick_shorts, Icons.Rounded.PlayArrow, "https://m.youtube.com/shorts", "/shorts", "quick_shorts_chip"),
  QuickShortcut(R.string.quick_trending, Icons.Rounded.LocalFireDepartment, "https://m.youtube.com/feed/trending", "/feed/trending", "quick_trending_chip"),
  QuickShortcut(R.string.quick_music, Icons.Rounded.MusicNote, "https://music.youtube.com/", "music.youtube.com", "quick_music_chip"),
  QuickShortcut(R.string.quick_live, Icons.Rounded.Sensors, "https://m.youtube.com/live", "/live", "quick_live_chip"),
  QuickShortcut(R.string.quick_subscriptions, Icons.Rounded.Subscriptions, "https://m.youtube.com/feed/subscriptions", "/feed/subscriptions", "quick_subs_chip")
)

@Composable
fun SmartAddressBar(
  currentUrl: String,
  pageTitle: String,
  security: BrowserSecurityState,
  isLoading: Boolean,
  loadingProgress: Int,
  isBookmarked: Boolean,
  showQuickBar: Boolean = true,
  onSubmit: (String) -> Unit,
  onPasteAndGo: () -> Unit = {},
  onQuickNavigate: (String) -> Unit = onSubmit,
  onToggleBookmark: () -> Unit,
  onOpenCustomTabs: () -> Unit,
  modifier: Modifier = Modifier
) {
  val focusManager = LocalFocusManager.current
  val focusRequester = remember { FocusRequester() }
  val clickInteractionSource = remember { MutableInteractionSource() }
  var isFocused by remember { mutableStateOf(false) }
  var textValue by remember(currentUrl) { mutableStateOf(currentUrl) }

  LaunchedEffect(currentUrl, isFocused) {
    if (!isFocused) {
      textValue = currentUrl
    }
  }

  Surface(
    color = MaterialTheme.colorScheme.surface,
    tonalElevation = 2.dp,
    shadowElevation = 2.dp,
    modifier = modifier.fillMaxWidth()
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .statusBarsPadding()
        .padding(horizontal = 12.dp, vertical = 6.dp),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      Surface(
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier
          .widthIn(max = 840.dp)
          .fillMaxWidth()
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 2.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
          val isSecure = security.isSecure || currentUrl.startsWith("https://", ignoreCase = true)
          Box(
            modifier = Modifier
              .size(36.dp)
              .clip(RoundedCornerShape(18.dp))
              .background(
                if (isSecure) {
                  MaterialTheme.colorScheme.tertiary.copy(alpha = 0.14f)
                } else {
                  MaterialTheme.colorScheme.error.copy(alpha = 0.14f)
                }
              ),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = if (isSecure) Icons.Rounded.Lock else Icons.Rounded.Warning,
              contentDescription = stringResource(
                if (isSecure) R.string.security_secure_cd else R.string.security_insecure_cd
              ),
              tint = if (isSecure) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error,
              modifier = Modifier.size(18.dp)
            )
          }

          Box(
            modifier = Modifier
              .weight(1f)
              .clickable(
                interactionSource = clickInteractionSource,
                indication = null,
                onClick = { focusRequester.requestFocus() }
              )
              .padding(horizontal = 4.dp),
            contentAlignment = Alignment.CenterStart
          ) {
            if (!isFocused) {
              Column(modifier = Modifier.fillMaxWidth()) {
                if (pageTitle.isNotBlank()) {
                  Text(
                    text = pageTitle,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                }
                Text(
                  text = currentUrl,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
              }
            }

            BasicTextField(
              value = textValue,
              onValueChange = { textValue = it },
              singleLine = true,
              textStyle = MaterialTheme.typography.bodyMedium.copy(
                color = if (isFocused) {
                  MaterialTheme.colorScheme.onSurface
                } else {
                  MaterialTheme.colorScheme.onSurface.copy(alpha = 0f)
                }
              ),
              cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
              keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Uri,
                imeAction = ImeAction.Go
              ),
              keyboardActions = KeyboardActions(
                onGo = {
                  focusManager.clearFocus()
                  onSubmit(textValue)
                }
              ),
              modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .focusRequester(focusRequester)
                .testTag("address_bar_input")
                .onFocusChanged { focusState ->
                  isFocused = focusState.isFocused
                  if (focusState.isFocused) {
                    textValue = currentUrl
                  }
                }
            ) { innerTextField ->
              if (isFocused && textValue.isEmpty()) {
                Text(
                  text = stringResource(R.string.address_bar_placeholder),
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
              }
              innerTextField()
            }
          }

          if (isFocused && textValue.isNotEmpty()) {
            IconButton(
              onClick = { textValue = "" },
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("address_bar_clear_button")
            ) {
              Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = stringResource(R.string.clear_input_cd),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          } else {
            IconButton(
              onClick = {
                focusManager.clearFocus()
                onPasteAndGo()
              },
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("paste_and_go_button")
            ) {
              Icon(
                imageVector = Icons.Rounded.ContentPasteGo,
                contentDescription = stringResource(R.string.action_paste_cd),
                tint = MaterialTheme.colorScheme.primary
              )
            }

            IconButton(
              onClick = onToggleBookmark,
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("bookmark_toggle_button")
            ) {
              Icon(
                imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                contentDescription = stringResource(
                  if (isBookmarked) R.string.bookmark_remove_cd else R.string.bookmark_add_cd
                ),
                tint = if (isBookmarked) {
                  MaterialTheme.colorScheme.primary
                } else {
                  MaterialTheme.colorScheme.onSurfaceVariant
                }
              )
            }

            IconButton(
              onClick = onOpenCustomTabs,
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("open_custom_tabs_button")
            ) {
              Icon(
                imageVector = Icons.Rounded.OpenInBrowser,
                contentDescription = stringResource(R.string.open_custom_tabs_cd),
                tint = MaterialTheme.colorScheme.secondary
              )
            }
          }
        }
      }

      AnimatedVisibility(
        visible = showQuickBar && !isFocused,
        enter = fadeIn(),
        exit = fadeOut()
      ) {
        Row(
          modifier = Modifier
            .widthIn(max = 840.dp)
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(top = 6.dp)
            .testTag("quick_youtube_bar"),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          QuickYouTubeShortcuts.forEach { shortcut ->
            val isSelected = if (shortcut.matchToken.endsWith("$")) {
              currentUrl.trimEnd('/') == "https://m.youtube.com" || currentUrl.trimEnd('/') == "https://www.youtube.com"
            } else {
              currentUrl.contains(shortcut.matchToken, ignoreCase = true)
            }

            FilterChip(
              selected = isSelected,
              onClick = { onQuickNavigate(shortcut.url) },
              leadingIcon = {
                Icon(
                  imageVector = shortcut.icon,
                  contentDescription = null,
                  modifier = Modifier.size(16.dp)
                )
              },
              label = {
                Text(
                  text = stringResource(shortcut.labelRes),
                  style = MaterialTheme.typography.labelMedium
                )
              },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                selectedLeadingIconColor = MaterialTheme.colorScheme.primary
              ),
              shape = RoundedCornerShape(16.dp),
              modifier = Modifier.testTag(shortcut.testTag)
            )
          }
        }
      }

      AnimatedVisibility(
        visible = isLoading,
        enter = fadeIn(),
        exit = fadeOut()
      ) {
        LinearProgressIndicator(
          progress = { (loadingProgress.coerceIn(5, 100)) / 100f },
          color = MaterialTheme.colorScheme.primary,
          trackColor = MaterialTheme.colorScheme.surfaceVariant,
          modifier = Modifier
            .widthIn(max = 820.dp)
            .fillMaxWidth()
            .padding(top = 6.dp)
            .height(3.dp)
            .clip(RoundedCornerShape(2.dp))
            .testTag("browser_progress_bar")
        )
      }
    }
  }
}
