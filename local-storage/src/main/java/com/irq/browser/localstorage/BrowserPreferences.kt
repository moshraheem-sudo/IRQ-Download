package com.irq.browser.localstorage

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.irq.browser.downloadbridge.DownloadQualityPreset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.browserDataStore: DataStore<Preferences> by preferencesDataStore(
  name = "irq_browser_preferences"
)

enum class ThemeMode {
  SYSTEM,
  LIGHT,
  DARK
}

enum class AppLanguage(val tag: String?) {
  SYSTEM(null),
  ARABIC("ar"),
  ENGLISH("en")
}

enum class YouTubeEntryMode(val homeUrl: String) {
  MOBILE("https://m.youtube.com/"),
  DESKTOP("https://www.youtube.com/")
}

data class BrowserUserPreferences(
  val themeMode: ThemeMode = ThemeMode.SYSTEM,
  val language: AppLanguage = AppLanguage.SYSTEM,
  val entryMode: YouTubeEntryMode = YouTubeEntryMode.MOBILE,
  val defaultQuality: DownloadQualityPreset = DownloadQualityPreset.HD_720P,
  val showQuickBar: Boolean = true
)

class BrowserPreferencesRepository(
  private val context: Context
) {
  private val dataStore = context.applicationContext.browserDataStore

  val preferences: Flow<BrowserUserPreferences> = dataStore.data.map { prefs ->
    BrowserUserPreferences(
      themeMode = prefs[KEY_THEME_MODE]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
        ?: ThemeMode.SYSTEM,
      language = prefs[KEY_LANGUAGE]?.let { runCatching { AppLanguage.valueOf(it) }.getOrNull() }
        ?: AppLanguage.SYSTEM,
      entryMode = prefs[KEY_ENTRY_MODE]?.let { runCatching { YouTubeEntryMode.valueOf(it) }.getOrNull() }
        ?: YouTubeEntryMode.MOBILE,
      defaultQuality = prefs[KEY_DEFAULT_QUALITY]?.let {
        runCatching { DownloadQualityPreset.valueOf(it) }.getOrNull()
      } ?: DownloadQualityPreset.HD_720P,
      showQuickBar = prefs[KEY_SHOW_QUICK_BAR] ?: true
    )
  }

  suspend fun setThemeMode(mode: ThemeMode) {
    dataStore.edit { it[KEY_THEME_MODE] = mode.name }
  }

  suspend fun setLanguage(language: AppLanguage) {
    dataStore.edit { it[KEY_LANGUAGE] = language.name }
  }

  suspend fun setEntryMode(mode: YouTubeEntryMode) {
    dataStore.edit { it[KEY_ENTRY_MODE] = mode.name }
  }

  suspend fun setDefaultQuality(quality: DownloadQualityPreset) {
    dataStore.edit { it[KEY_DEFAULT_QUALITY] = quality.name }
  }

  suspend fun setShowQuickBar(show: Boolean) {
    dataStore.edit { it[KEY_SHOW_QUICK_BAR] = show }
  }

  companion object {
    private val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
    private val KEY_LANGUAGE = stringPreferencesKey("app_language")
    private val KEY_ENTRY_MODE = stringPreferencesKey("youtube_entry_mode")
    private val KEY_DEFAULT_QUALITY = stringPreferencesKey("default_download_quality")
    private val KEY_SHOW_QUICK_BAR = booleanPreferencesKey("show_quick_bar")
  }
}
