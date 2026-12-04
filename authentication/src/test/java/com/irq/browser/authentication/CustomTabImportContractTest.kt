package com.irq.browser.authentication

import android.content.Intent
import android.net.Uri
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CustomTabImportContractTest {

  @Test
  fun `extracts and normalizes URL from ACTION_SEND shared text`() {
    val intent = Intent(Intent.ACTION_SEND).apply {
      putExtra(Intent.EXTRA_TEXT, "Watch this: https://youtu.be/dQw4w9WgXcQ?si=track123")
    }
    val extracted = CustomTabImportContract.extractUrlFromIntent(intent)
    assertEquals("https://www.youtube.com/watch?v=dQw4w9WgXcQ", extracted)
  }

  @Test
  fun `extracts URL from Custom Tabs action button intent data`() {
    val intent = Intent(CustomTabImportContract.ACTION_IMPORT_FROM_CUSTOM_TAB).apply {
      data = Uri.parse("https://m.youtube.com/shorts/aqz-KE-bpKQ?si=abc")
    }
    val extracted = CustomTabImportContract.extractUrlFromIntent(intent)
    assertEquals("https://www.youtube.com/shorts/aqz-KE-bpKQ", extracted)
  }

  @Test
  fun `ignores non web scheme intents`() {
    val intent = Intent(Intent.ACTION_VIEW).apply {
      data = Uri.parse("javascript:alert(1)")
    }
    assertNull(CustomTabImportContract.extractUrlFromIntent(intent))
  }
}
