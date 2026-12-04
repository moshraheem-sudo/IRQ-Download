package com.irq.browser.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.irq.browser.localstorage.ThemeMode

private val IrqDarkColorScheme = darkColorScheme(
  primary = Color(0xFFFB7185),
  onPrimary = Color(0xFF4C0519),
  primaryContainer = Color(0xFF881337),
  onPrimaryContainer = Color(0xFFFFE4E6),
  secondary = Color(0xFF60A5FA),
  onSecondary = Color(0xFF0B2545),
  secondaryContainer = Color(0xFF1E3A5F),
  onSecondaryContainer = Color(0xFFDBEAFE),
  tertiary = Color(0xFF34D399),
  onTertiary = Color(0xFF022C22),
  background = Color(0xFF0B0F17),
  onBackground = Color(0xFFF1F5F9),
  surface = Color(0xFF0F1623),
  onSurface = Color(0xFFF1F5F9),
  surfaceVariant = Color(0xFF1B2434),
  onSurfaceVariant = Color(0xFF94A3B8),
  surfaceContainerLow = Color(0xFF131A26),
  surfaceContainer = Color(0xFF172030),
  surfaceContainerHigh = Color(0xFF1E293B),
  outline = Color(0xFF334155),
  error = Color(0xFFF87171),
  onError = Color(0xFF450A0A)
)

private val IrqLightColorScheme = lightColorScheme(
  primary = Color(0xFFE11D48),
  onPrimary = Color(0xFFFFFFFF),
  primaryContainer = Color(0xFFFFE4E6),
  onPrimaryContainer = Color(0xFF881337),
  secondary = Color(0xFF2563EB),
  onSecondary = Color(0xFFFFFFFF),
  secondaryContainer = Color(0xFFDBEAFE),
  onSecondaryContainer = Color(0xFF1E3A8A),
  tertiary = Color(0xFF059669),
  onTertiary = Color(0xFFFFFFFF),
  background = Color(0xFFF8FAFC),
  onBackground = Color(0xFF0F172A),
  surface = Color(0xFFFFFFFF),
  onSurface = Color(0xFF0F172A),
  surfaceVariant = Color(0xFFE2E8F0),
  onSurfaceVariant = Color(0xFF475569),
  surfaceContainerLow = Color(0xFFF1F5F9),
  surfaceContainer = Color(0xFFEFF4F9),
  surfaceContainerHigh = Color(0xFFE2E8F0),
  outline = Color(0xFFCBD5E1),
  error = Color(0xFFDC2626),
  onError = Color(0xFFFFFFFF)
)

@Composable
fun IrqBrowserTheme(
  themeMode: ThemeMode = ThemeMode.SYSTEM,
  dynamicColor: Boolean = false,
  typography: Typography = Typography(),
  content: @Composable () -> Unit
) {
  val isDark = when (themeMode) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
  }

  val colorScheme = when {
    dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
      val context = LocalContext.current
      if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    }
    isDark -> IrqDarkColorScheme
    else -> IrqLightColorScheme
  }

  MaterialTheme(
    colorScheme = colorScheme,
    typography = typography,
    content = content
  )
}
