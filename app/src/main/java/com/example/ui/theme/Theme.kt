package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme =
  darkColorScheme(
    primary = Purple80,
    secondary = Color(0xFF939099),
    tertiary = Color(0xFF381E72),
    background = Color(0xFF1A1C1E),
    surface = Color(0xFF2D2F31),
    onPrimary = Color(0xFF381E72),
    onSecondary = Color(0xFFE2E2E6),
    onTertiary = Color.White,
    onBackground = Color(0xFFE2E2E6),
    onSurface = Color(0xFFE2E2E6),
    outline = Color(0xFF49454F)
  )

private val LightColorScheme = DarkColorScheme // Elegant Dark is the uniform presentation

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = true,
  // Dynamic color is available on Android 12+
  dynamicColor: Boolean = false,
  content: @Composable () -> Unit,
) {
  val colorScheme = DarkColorScheme // Always enforce Elegant Dark
  
  MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}
