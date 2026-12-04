package com.irq.browser.core

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class GeckoBrowserEngineTest {

  @Test
  fun `sanitizes user url input and reports ABI compatibility`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val sessionManager = GeckoBrowserSessionManager(context)
    val engine = GeckoBrowserEngine(sessionManager = sessionManager)

    assertEquals("https://m.youtube.com/", engine.sanitizeInputToUrl(""))
    assertEquals("https://m.youtube.com", engine.sanitizeInputToUrl("m.youtube.com"))
    assertEquals("https://youtu.be/dQw4w9WgXcQ", engine.sanitizeInputToUrl("https://youtu.be/dQw4w9WgXcQ"))
    assertEquals(
      "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
      engine.sanitizeInputToUrl("vnd.youtube:dQw4w9WgXcQ")
    )
    assertEquals(
      "https://youtu.be/dQw4w9WgXcQ?si=share",
      engine.extractEmbeddedWebOrDeepLink("Watch this video https://youtu.be/dQw4w9WgXcQ?si=share")
    )

    val compatibility = engine.checkCompatibility(context)
    assertTrue(
      compatibility is EngineCompatibilityResult.Compatible ||
        compatibility is EngineCompatibilityResult.Incompatible
    )
  }
}
