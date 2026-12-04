package com.irq.browser.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.irq.browser.downloadbridge.DownloadQualityPreset
import com.irq.browser.localstorage.AppLanguage
import com.irq.browser.localstorage.BridgeQueueEntity
import com.irq.browser.localstorage.BrowserUserPreferences
import com.irq.browser.localstorage.ThemeMode
import com.irq.browser.localstorage.YouTubeEntryMode
import com.irq.browser.ui.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsAndBridgeSheet(
  preferences: BrowserUserPreferences,
  bridgeQueue: List<BridgeQueueEntity>,
  monoFontFamily: FontFamily = FontFamily.Monospace,
  onDismiss: () -> Unit,
  onThemeModeSelected: (ThemeMode) -> Unit,
  onLanguageSelected: (AppLanguage) -> Unit,
  onEntryModeSelected: (YouTubeEntryMode) -> Unit,
  onDefaultQualitySelected: (DownloadQualityPreset) -> Unit,
  onToggleQuickBar: (Boolean) -> Unit,
  onLaunchOfficialSignIn: () -> Unit,
  onClearSessionData: () -> Unit,
  onResendQueueItem: (BridgeQueueEntity) -> Unit,
  onDeleteBridgeItem: (Long) -> Unit,
  onClearBridgeQueue: () -> Unit
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var selectedTab by remember { mutableIntStateOf(0) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surface,
    modifier = Modifier.testTag("settings_bridge_sheet")
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .heightIn(min = 380.dp, max = 620.dp)
        .navigationBarsPadding()
        .padding(horizontal = 16.dp)
        .padding(bottom = 16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      Text(
        text = stringResource(R.string.settings_title),
        style = MaterialTheme.typography.titleLarge
      )

      TabRow(selectedTabIndex = selectedTab) {
        Tab(
          selected = selectedTab == 0,
          onClick = { selectedTab = 0 },
          text = { Text(stringResource(R.string.tab_settings)) },
          icon = { Icon(Icons.Rounded.Tune, contentDescription = null) },
          modifier = Modifier.testTag("settings_tab")
        )
        Tab(
          selected = selectedTab == 1,
          onClick = { selectedTab = 1 },
          text = {
            val countSuffix = if (bridgeQueue.isNotEmpty()) " (${bridgeQueue.size})" else ""
            Text("${stringResource(R.string.tab_bridge_queue)}$countSuffix")
          },
          icon = { Icon(Icons.Rounded.DownloadForOffline, contentDescription = null) },
          modifier = Modifier.testTag("bridge_queue_tab")
        )
      }

      if (selectedTab == 0) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
          // Official Sign-In Card via Chrome Custom Tabs
          Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
            modifier = Modifier.fillMaxWidth()
          ) {
            Column(
              modifier = Modifier.padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                Icon(
                  imageVector = Icons.Rounded.AccountCircle,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.secondary
                )
                Text(
                  text = stringResource(R.string.auth_banner_title),
                  style = MaterialTheme.typography.titleSmall
                )
              }
              Text(
                text = stringResource(R.string.auth_banner_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
              Button(
                onClick = onLaunchOfficialSignIn,
                modifier = Modifier.testTag("official_signin_custom_tab_button")
              ) {
                Text(stringResource(R.string.auth_signin_button))
              }
            }
          }

          // Quick YouTube Bar toggle
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth()
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Text(
                text = stringResource(R.string.settings_quick_bar_label),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f)
              )
              Switch(
                checked = preferences.showQuickBar,
                onCheckedChange = onToggleQuickBar,
                modifier = Modifier.testTag("toggle_quick_bar_switch")
              )
            }
          }

          // Default Download Quality selection
          Text(
            text = stringResource(R.string.settings_default_quality_label),
            style = MaterialTheme.typography.labelLarge
          )
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            DownloadQualityPreset.entries.forEach { preset ->
              FilterChip(
                selected = preferences.defaultQuality == preset,
                onClick = { onDefaultQualitySelected(preset) },
                leadingIcon = {
                  Icon(
                    imageVector = qualityIcon(preset),
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                  )
                },
                label = { Text(stringResource(qualityLabelRes(preset))) },
                modifier = Modifier.testTag("default_quality_${preset.name}_chip")
              )
            }
          }

          // Theme selection
          Text(
            text = stringResource(R.string.settings_theme_label),
            style = MaterialTheme.typography.labelLarge
          )
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            FilterChip(
              selected = preferences.themeMode == ThemeMode.SYSTEM,
              onClick = { onThemeModeSelected(ThemeMode.SYSTEM) },
              label = { Text(stringResource(R.string.theme_system)) },
              modifier = Modifier.testTag("theme_system_chip")
            )
            FilterChip(
              selected = preferences.themeMode == ThemeMode.LIGHT,
              onClick = { onThemeModeSelected(ThemeMode.LIGHT) },
              label = { Text(stringResource(R.string.theme_light)) },
              modifier = Modifier.testTag("theme_light_chip")
            )
            FilterChip(
              selected = preferences.themeMode == ThemeMode.DARK,
              onClick = { onThemeModeSelected(ThemeMode.DARK) },
              label = { Text(stringResource(R.string.theme_dark)) },
              modifier = Modifier.testTag("theme_dark_chip")
            )
          }

          // Language selection
          Text(
            text = stringResource(R.string.settings_language_label),
            style = MaterialTheme.typography.labelLarge
          )
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            FilterChip(
              selected = preferences.language == AppLanguage.SYSTEM,
              onClick = { onLanguageSelected(AppLanguage.SYSTEM) },
              label = { Text(stringResource(R.string.lang_system)) },
              modifier = Modifier.testTag("lang_system_chip")
            )
            FilterChip(
              selected = preferences.language == AppLanguage.ARABIC,
              onClick = { onLanguageSelected(AppLanguage.ARABIC) },
              label = { Text(stringResource(R.string.lang_arabic)) },
              modifier = Modifier.testTag("lang_arabic_chip")
            )
            FilterChip(
              selected = preferences.language == AppLanguage.ENGLISH,
              onClick = { onLanguageSelected(AppLanguage.ENGLISH) },
              label = { Text(stringResource(R.string.lang_english)) },
              modifier = Modifier.testTag("lang_english_chip")
            )
          }

          // YouTube entry mode
          Text(
            text = stringResource(R.string.settings_youtube_entry_label),
            style = MaterialTheme.typography.labelLarge
          )
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            FilterChip(
              selected = preferences.entryMode == YouTubeEntryMode.MOBILE,
              onClick = { onEntryModeSelected(YouTubeEntryMode.MOBILE) },
              label = { Text(stringResource(R.string.entry_mobile)) }
            )
            FilterChip(
              selected = preferences.entryMode == YouTubeEntryMode.DESKTOP,
              onClick = { onEntryModeSelected(YouTubeEntryMode.DESKTOP) },
              label = { Text(stringResource(R.string.entry_desktop)) }
            )
          }

          // Security & Privacy summary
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
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                Icon(
                  imageVector = Icons.Rounded.Lock,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.tertiary
                )
                Text(
                  text = stringResource(R.string.settings_privacy_title),
                  style = MaterialTheme.typography.titleSmall
                )
              }
              Text(
                text = stringResource(R.string.settings_privacy_body),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
              OutlinedButton(
                onClick = onClearSessionData,
                modifier = Modifier.testTag("clear_session_data_button")
              ) {
                Text(stringResource(R.string.action_clear_session_data))
              }
            }
          }
        }
      } else {
        Column(
          modifier = Modifier.fillMaxWidth(),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          if (bridgeQueue.isNotEmpty()) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.End
            ) {
              TextButton(onClick = onClearBridgeQueue) {
                Text(stringResource(R.string.action_clear_bridge_queue))
              }
            }
          }

          if (bridgeQueue.isEmpty()) {
            Text(
              text = stringResource(R.string.empty_bridge_queue),
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(vertical = 24.dp)
            )
          } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              items(bridgeQueue, key = { it.id }) { item ->
                val qualityPreset = runCatching {
                  DownloadQualityPreset.valueOf(item.preferredQuality)
                }.getOrDefault(DownloadQualityPreset.HD_720P)

                Surface(
                  shape = RoundedCornerShape(14.dp),
                  color = MaterialTheme.colorScheme.surfaceContainerLow,
                  modifier = Modifier.fillMaxWidth()
                ) {
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    Column(
                      modifier = Modifier.weight(1f),
                      verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                      Text(
                        text = item.title ?: item.videoId,
                        style = MaterialTheme.typography.bodyLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                      )
                      Text(
                        text = item.canonicalUrl,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = monoFontFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                      )
                      Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                      ) {
                        Surface(
                          color = MaterialTheme.colorScheme.primaryContainer,
                          shape = RoundedCornerShape(8.dp)
                        ) {
                          Text(
                            text = "${qualityPreset.shortLabel} • ${qualityPreset.containerLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                          )
                        }
                        Icon(
                          imageVector = Icons.Rounded.VerifiedUser,
                          contentDescription = null,
                          tint = MaterialTheme.colorScheme.tertiary,
                          modifier = Modifier.size(14.dp)
                        )
                        Text(
                          text = stringResource(R.string.bridge_privacy_badge),
                          style = MaterialTheme.typography.labelSmall,
                          color = MaterialTheme.colorScheme.tertiary,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis
                        )
                      }
                    }

                    IconButton(
                      onClick = { onResendQueueItem(item) },
                      modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                      Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = stringResource(R.string.action_resend_bridge),
                        tint = MaterialTheme.colorScheme.primary
                      )
                    }

                    IconButton(
                      onClick = { onDeleteBridgeItem(item.id) },
                      modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                      Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = stringResource(R.string.delete_item_cd)
                      )
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}
