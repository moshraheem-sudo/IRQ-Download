package com.example

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.irq.browser.authentication.CustomTabImportContract

/**
 * Receives the active URL when the user taps "Import to IRQ Browser" inside Chrome Custom Tabs
 * and forwards it cleanly into [MainActivity].
 */
class CustomTabImportReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent?) {
    val importedUrl = CustomTabImportContract.extractUrlFromIntent(intent) ?: return
    val openIntent = Intent(context, MainActivity::class.java).apply {
      action = CustomTabImportContract.ACTION_IMPORT_FROM_CUSTOM_TAB
      putExtra(CustomTabImportContract.EXTRA_SOURCE_URL, importedUrl)
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
    }
    context.startActivity(openIntent)
  }
}
