package com.builttolast.app.ui.theme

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

private val Forge = Color(0xFFB4532A)
private val Steel = Color(0xFF3A4A5C)

private val Light = lightColorScheme(primary = Forge, secondary = Steel, tertiary = Color(0xFF5D7A3A))
private val Dark = darkColorScheme(primary = Color(0xFFFFB59A), secondary = Color(0xFFB7C8DC), tertiary = Color(0xFFB8D49A))

@Composable
fun BuiltToLastTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    // Android 12+ phones (like the Pixel) take colors from the wallpaper.
    val colors = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (dark) dynamicDarkColorScheme(LocalContext.current) else dynamicLightColorScheme(LocalContext.current)
        dark -> Dark
        else -> Light
    }
    MaterialTheme(colorScheme = colors, content = content)
}
