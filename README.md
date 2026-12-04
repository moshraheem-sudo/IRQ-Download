# IRQ Browser

**IRQ Browser** is an independent, modular Android browser built with **Kotlin**, **Jetpack Compose**, **Material 3**, **Mozilla GeckoView**, and **Chrome Custom Tabs**. It is purpose-built for fast, privacy-preserving YouTube browsing, real-time video link detection across dynamic SPA navigation, public metadata preview via official oEmbed, and clean future integration with **IRQ Download**.

---

## Architecture Overview (8 Modules)

| Module | Responsibility |
| :--- | :--- |
| `:app` | Application entry point (`MainActivity`, `BrowserViewModel`, dependency container, intent filters, launcher icon, fonts). |
| `:browser-core` | Decoupled `BrowserEngine` and `BrowserSessionManager` contracts + Mozilla **GeckoView** implementation (`GeckoBrowserEngine`, `GeckoBrowserSessionManager`). Has **zero dependency** on `:app` or UI modules so it can be embedded directly into **IRQ Download** later. |
| `:browser-ui` | Material 3 Jetpack Compose UI components (`SmartAddressBar`, `BrowserNavigationBar`, `VideoDetectedFab`, `VideoMetadataBottomSheet`, `LibraryBottomSheet`, `SettingsAndBridgeSheet`, `BrowserErrorCard`) with full Arabic RTL & English LTR support. |
| `:authentication` | Official **Chrome Custom Tabs** (`androidx.browser:browser`) launcher for safe Google/YouTube Sign-In (`CustomTabAuthLauncher`) and explicit link import/share back (`CustomTabImportContract`). |
| `:url-detector` | `VideoUrlDetector` interface + `YouTubeVideoUrlDetector` supporting `watch?v=`, `m.youtube.com`, `Shorts`, `Live`, `youtu.be`, `embed`, and stripping tracking parameters (`si`, `pp`, `feature`, `utm_*`). |
| `:video-metadata` | `VideoMetadataResolver` interface + `YouTubeOEmbedMetadataResolver` using a cookieless Retrofit/OkHttp client to fetch official public metadata (`https://www.youtube.com/oembed`). |
| `:download-bridge` | `DownloadBridge` interface + `DefaultDownloadBridge` preparing sanitized, cookie-free `BridgeExportPayload` intents for future **IRQ Download** integration, plus safe cookieless `DownloadManager` handoff for permitted direct files. |
| `:local-storage` | Room (`HistoryDao`, `BookmarkDao`, `BridgeQueueDao`) + DataStore Preferences (`ThemeMode`, `AppLanguage`, `YouTubeEntryMode`). |

---

## Core Public Interfaces

- `com.irq.browser.core.BrowserEngine`
- `com.irq.browser.core.BrowserSessionManager`
- `com.irq.browser.urldetector.VideoUrlDetector`
- `com.irq.browser.videometadata.VideoMetadataResolver`
- `com.irq.browser.downloadbridge.DownloadBridge`

---

## Security & Privacy Guarantees

- **Strict TLS Verification:** Certificate errors are surfaced via `BrowserError.SecurityError` and are never bypassed.
- **Session Isolation:** Authenticated Google/YouTube sessions stay strictly inside GeckoView's private profile or Chrome Custom Tabs. Passwords, cookies, and OAuth tokens are never read, logged, or forwarded.
- **Cookieless Metadata & Bridge Payloads:** `YouTubeOEmbedMetadataResolver` and `DownloadBridge` operate without cookies or auth headers. `BridgeExportPayload` contains only public video IDs, canonical URLs, and oEmbed metadata.
- **No DRM / Stream Circumvention:** `DirectDownloadPolicy` explicitly blocks protected streaming hosts (`googlevideo.com`), `.m3u8`, `.mpd`, and `/videoplayback` endpoints. No `yt-dlp` or `FFmpeg` binaries are bundled.

---

## Building & Testing

### Prerequisites
- Android Studio / JDK 17
- Android SDK 36 (`minSdk = 26`, `targetSdk = 36`)

### Commands
```bash
# Run all Unit & Robolectric tests across every module
./gradlew testDebugUnitTest

# Build Debug APK
./gradlew :app:assembleDebug

# Run Instrumentation tests on a connected Android 15 device/emulator
./gradlew :app:connectedDebugAndroidTest
```

---

## Future Integration with IRQ Download

Because `:browser-core`, `:url-detector`, `:video-metadata`, and `:download-bridge` have zero dependency on `:app`, **IRQ Download** can either:
1. Include those library modules directly in `settings.gradle.kts` and host `BrowserEngine` inside an in-app browser tab, **or**
2. Register an activity handling `com.irq.download.ACTION_IMPORT_VIDEO` to receive sanitized `BridgeExportPayload` extras (`irq.extra.VIDEO_ID`, `irq.extra.CANONICAL_URL`, `irq.extra.TITLE`, `irq.extra.AUTHOR_NAME`, `irq.extra.THUMBNAIL_URL`, `irq.extra.VIDEO_TYPE`) from standalone **IRQ Browser**.
