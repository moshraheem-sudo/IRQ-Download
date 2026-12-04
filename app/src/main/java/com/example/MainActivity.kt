package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.theme.IrqTypography
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.irq.browser.authentication.CustomTabImportContract
import com.irq.browser.localstorage.AppLanguage
import com.irq.browser.ui.components.IrqBrowserScreen
import com.irq.browser.ui.theme.IrqBrowserTheme

class MainActivity : AppCompatActivity() {

  private val viewModel: BrowserViewModel by viewModels {
    val app = application as IrqBrowserApplication
    BrowserViewModel.Factory(app, app.container)
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    viewModel.handleIncomingIntent(intent, showImportFeedback = false)

    setContent {
      val uiState by viewModel.uiState.collectAsStateWithLifecycle()

      val layoutDirection = when (uiState.preferences.language) {
        AppLanguage.ARABIC -> LayoutDirection.Rtl
        AppLanguage.ENGLISH -> LayoutDirection.Ltr
        AppLanguage.SYSTEM -> LocalLayoutDirection.current
      }

      CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        IrqBrowserTheme(
          themeMode = uiState.preferences.themeMode,
          typography = IrqTypography
        ) {
          IrqBrowserScreen(
            uiState = uiState,
            actions = viewModel,
            monoFontFamily = JetBrainsMonoFontFamily,
            browserViewport = { viewportModifier ->
              AndroidView(
                factory = { context ->
                  viewModel.browserEngine.createPlatformView(context)
                },
                onRelease = {
                  viewModel.browserEngine.detachPlatformView()
                },
                modifier = viewportModifier
              )
            }
          )
        }
      }
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    val isCustomTabImport = intent.action == CustomTabImportContract.ACTION_IMPORT_FROM_CUSTOM_TAB
    viewModel.handleIncomingIntent(intent, showImportFeedback = isCustomTabImport)
  }
}
