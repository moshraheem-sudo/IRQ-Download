package com.irq.browser.authentication

import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.net.Uri
import androidx.annotation.ColorInt
import androidx.browser.customtabs.CustomTabColorSchemeParams
import androidx.browser.customtabs.CustomTabsCallback
import androidx.browser.customtabs.CustomTabsClient
import androidx.browser.customtabs.CustomTabsIntent
import androidx.browser.customtabs.CustomTabsServiceConnection
import androidx.browser.customtabs.CustomTabsSession

sealed class CustomTabLaunchResult {
  data class Launched(val providerPackage: String, val url: String) : CustomTabLaunchResult()
  data class FallbackUsed(val url: String, val reason: String) : CustomTabLaunchResult()
  data class Failed(val reason: String) : CustomTabLaunchResult()
}

/**
 * Official Chrome Custom Tabs launcher for Google/YouTube Sign-In and verified external browsing.
 *
 * Security & privacy model:
 * - Relies exclusively on AndroidX Browser Custom Tabs (`androidx.browser:browser`).
 * - Never intercepts credentials, passwords, cookies, or OAuth tokens.
 * - Includes an explicit "Import link to IRQ Browser" action button and system share support.
 */
class CustomTabAuthLauncher(
  private val context: Context
) {
  private val appContext = context.applicationContext
  private var customTabsClient: CustomTabsClient? = null
  private var customTabsSession: CustomTabsSession? = null
  private var isBound = false

  private val serviceConnection = object : CustomTabsServiceConnection() {
    override fun onCustomTabsServiceConnected(name: ComponentName, client: CustomTabsClient) {
      customTabsClient = client
      client.warmup(0L)
      customTabsSession = client.newSession(CustomTabsCallback())?.also { session ->
        session.mayLaunchUrl(Uri.parse(YOUTUBE_MOBILE_URL), null, null)
      }
    }

    override fun onServiceDisconnected(name: ComponentName) {
      customTabsClient = null
      customTabsSession = null
    }
  }

  fun bindAndWarmup(): Boolean {
    if (isBound) return true
    val provider = runCatching { resolveCustomTabsPackage() }.getOrNull() ?: return false
    isBound = runCatching {
      CustomTabsClient.bindCustomTabsService(appContext, provider, serviceConnection)
    }.getOrDefault(false)
    return isBound
  }

  fun unbind() {
    if (isBound) {
      runCatching { appContext.unbindService(serviceConnection) }
      isBound = false
      customTabsClient = null
      customTabsSession = null
    }
  }

  fun resolveCustomTabsPackage(): String? =
    CustomTabsClient.getPackageName(appContext, PREFERRED_PACKAGES, false)
      ?: CustomTabsClient.getPackageName(appContext, emptyList(), false)

  fun launchOfficialSignIn(
    launcherContext: Context,
    @ColorInt toolbarColor: Int,
    @ColorInt secondaryColor: Int,
    importActionLabel: String,
    importPendingIntent: PendingIntent? = null
  ): CustomTabLaunchResult =
    launchUrl(
      launcherContext = launcherContext,
      url = OFFICIAL_GOOGLE_YOUTUBE_SIGNIN_URL,
      toolbarColor = toolbarColor,
      secondaryColor = secondaryColor,
      importActionLabel = importActionLabel,
      importPendingIntent = importPendingIntent
    )

  fun launchUrl(
    launcherContext: Context,
    url: String,
    @ColorInt toolbarColor: Int,
    @ColorInt secondaryColor: Int,
    importActionLabel: String,
    importPendingIntent: PendingIntent? = null
  ): CustomTabLaunchResult {
    val safeUrl = url.trim().takeIf {
      it.startsWith("https://", ignoreCase = true) || it.startsWith("http://", ignoreCase = true)
    } ?: return CustomTabLaunchResult.Failed("Only HTTP/HTTPS URLs can be opened in Custom Tabs.")

    val providerPackage = resolveCustomTabsPackage()
    val colorSchemeParams = CustomTabColorSchemeParams.Builder()
      .setToolbarColor(toolbarColor)
      .setSecondaryToolbarColor(secondaryColor)
      .build()

    val builder = CustomTabsIntent.Builder(customTabsSession)
      .setDefaultColorSchemeParams(colorSchemeParams)
      .setShareState(CustomTabsIntent.SHARE_STATE_ON)
      .setShowTitle(true)
      .setUrlBarHidingEnabled(true)

    if (importPendingIntent != null) {
      builder.setActionButton(
        createImportIconBitmap(),
        importActionLabel,
        importPendingIntent,
        true
      )
      builder.addMenuItem(importActionLabel, importPendingIntent)
    }

    val customTabsIntent = builder.build()
    if (launcherContext !is android.app.Activity) {
      customTabsIntent.intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    if (providerPackage != null) {
      customTabsIntent.intent.`package` = providerPackage
    }

    return try {
      customTabsIntent.launchUrl(launcherContext, Uri.parse(safeUrl))
      if (providerPackage != null) {
        CustomTabLaunchResult.Launched(providerPackage, safeUrl)
      } else {
        CustomTabLaunchResult.FallbackUsed(
          url = safeUrl,
          reason = "No Custom Tabs provider found; opened via default system browser."
        )
      }
    } catch (t: Throwable) {
      try {
        val fallbackIntent = Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl)).apply {
          if (launcherContext !is android.app.Activity) {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
          }
        }
        launcherContext.startActivity(fallbackIntent)
        CustomTabLaunchResult.FallbackUsed(
          url = safeUrl,
          reason = t.message ?: "Custom Tabs launch fell back to system browser."
        )
      } catch (fallbackError: Throwable) {
        CustomTabLaunchResult.Failed(
          fallbackError.message ?: "Unable to launch an external browser or Custom Tab."
        )
      }
    }
  }

  private fun createImportIconBitmap(): Bitmap {
    val size = 64
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = android.graphics.Color.WHITE
      style = Paint.Style.STROKE
      strokeWidth = 5f
      strokeCap = Paint.Cap.ROUND
      strokeJoin = Paint.Join.ROUND
    }
    val path = Path().apply {
      moveTo(32f, 12f)
      lineTo(32f, 40f)
      moveTo(20f, 28f)
      lineTo(32f, 40f)
      lineTo(44f, 28f)
      moveTo(14f, 48f)
      lineTo(50f, 48f)
    }
    canvas.drawPath(path, paint)
    return bitmap
  }

  companion object {
    const val YOUTUBE_MOBILE_URL = "https://m.youtube.com/"
    const val OFFICIAL_GOOGLE_YOUTUBE_SIGNIN_URL =
      "https://accounts.google.com/ServiceLogin?service=youtube&continue=https%3A%2F%2Fm.youtube.com%2F"

    private val PREFERRED_PACKAGES = listOf(
      "com.android.chrome",
      "com.chrome.beta",
      "com.chrome.dev",
      "org.mozilla.firefox",
      "com.microsoft.emmx"
    )
  }
}
