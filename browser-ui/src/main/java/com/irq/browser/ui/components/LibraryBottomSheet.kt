package com.irq.browser.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.irq.browser.localstorage.BookmarkEntity
import com.irq.browser.localstorage.HistoryEntryEntity
import com.irq.browser.ui.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryBottomSheet(
  history: List<HistoryEntryEntity>,
  bookmarks: List<BookmarkEntity>,
  onDismiss: () -> Unit,
  onSelectUrl: (String) -> Unit,
  onDeleteHistoryItem: (Long) -> Unit,
  onClearHistory: () -> Unit,
  onDeleteBookmark: (String) -> Unit
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var selectedTab by remember { mutableIntStateOf(0) }
  var searchQuery by remember { mutableStateOf("") }

  val filteredHistory = remember(history, searchQuery) {
    val q = searchQuery.trim().lowercase()
    if (q.isEmpty()) history
    else history.filter { it.title.lowercase().contains(q) || it.url.lowercase().contains(q) }
  }

  val filteredBookmarks = remember(bookmarks, searchQuery) {
    val q = searchQuery.trim().lowercase()
    if (q.isEmpty()) bookmarks
    else bookmarks.filter { it.title.lowercase().contains(q) || it.url.lowercase().contains(q) }
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surface,
    modifier = Modifier.testTag("library_bottom_sheet")
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .heightIn(min = 360.dp, max = 560.dp)
        .navigationBarsPadding()
        .padding(horizontal = 16.dp)
        .padding(bottom = 16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = stringResource(R.string.library_title),
          style = MaterialTheme.typography.titleLarge
        )
        if (selectedTab == 0 && history.isNotEmpty()) {
          TextButton(
            onClick = onClearHistory,
            modifier = Modifier.testTag("clear_history_button")
          ) {
            Text(text = stringResource(R.string.action_clear_history))
          }
        }
      }

      TabRow(selectedTabIndex = selectedTab) {
        Tab(
          selected = selectedTab == 0,
          onClick = { selectedTab = 0 },
          text = { Text(stringResource(R.string.tab_history)) },
          icon = { Icon(Icons.Rounded.History, contentDescription = null) },
          modifier = Modifier.testTag("history_tab")
        )
        Tab(
          selected = selectedTab == 1,
          onClick = { selectedTab = 1 },
          text = { Text(stringResource(R.string.tab_bookmarks)) },
          icon = { Icon(Icons.Rounded.Bookmark, contentDescription = null) },
          modifier = Modifier.testTag("bookmarks_tab")
        )
      }

      OutlinedTextField(
        value = searchQuery,
        onValueChange = { searchQuery = it },
        singleLine = true,
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
        placeholder = { Text(stringResource(R.string.search_library_hint)) },
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("library_search_input")
      )

      if (selectedTab == 0) {
        if (filteredHistory.isEmpty()) {
          Text(
            text = stringResource(R.string.empty_history),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = 24.dp)
          )
        } else {
          LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(filteredHistory, key = { it.id }) { item ->
              LibraryItemRow(
                title = item.title,
                url = item.url,
                onClick = { onSelectUrl(item.url) },
                onDelete = { onDeleteHistoryItem(item.id) }
              )
            }
          }
        }
      } else {
        if (filteredBookmarks.isEmpty()) {
          Text(
            text = stringResource(R.string.empty_bookmarks),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = 24.dp)
          )
        } else {
          LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(filteredBookmarks, key = { it.url }) { item ->
              LibraryItemRow(
                title = item.title,
                url = item.url,
                onClick = { onSelectUrl(item.url) },
                onDelete = { onDeleteBookmark(item.url) }
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun LibraryItemRow(
  title: String,
  url: String,
  onClick: () -> Unit,
  onDelete: () -> Unit
) {
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    modifier = Modifier
      .fillMaxWidth()
      .clickable(onClick = onClick)
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = title,
          style = MaterialTheme.typography.bodyLarge,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
        Text(
          text = url,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
      }
      IconButton(
        onClick = onDelete,
        modifier = Modifier.minimumInteractiveComponentSize()
      ) {
        Icon(
          imageVector = Icons.Rounded.DeleteOutline,
          contentDescription = stringResource(R.string.delete_item_cd),
          tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
      }
    }
  }
}
