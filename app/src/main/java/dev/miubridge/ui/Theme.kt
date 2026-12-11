package dev.miubridge.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/**
 * Material 3 with the blue-and-neutral palette Google's own apps use. A fixed palette rather than
 * wallpaper colours, so the app looks the same on every phone (dynamic colour is unreliable on
 * HarmonyOS and other vendor skins).
 */
internal fun bridgePalette(dark: Boolean): androidx.compose.material3.ColorScheme {
    fun tone(light: Long, night: Long) = Color(if (dark) night else light)
    val primary = tone(0xFF0B57D0, 0xFFA8C7FA)
    val base = if (dark) darkColorScheme(primary = primary) else lightColorScheme(primary = primary)
    return base.copy(
        onPrimary = tone(0xFFFFFFFF, 0xFF062E6F),
        primaryContainer = tone(0xFFD3E3FD, 0xFF0842A0),
        onPrimaryContainer = tone(0xFF041E49, 0xFFD3E3FD),
        secondary = tone(0xFF00639B, 0xFF7FCFFF),
        onSecondary = tone(0xFFFFFFFF, 0xFF003355),
        secondaryContainer = tone(0xFFC2E7FF, 0xFF004A77),
        onSecondaryContainer = tone(0xFF001D35, 0xFFC2E7FF),
        tertiary = tone(0xFF146C2E, 0xFF6DD58C),
        onTertiary = tone(0xFFFFFFFF, 0xFF0A3818),
        tertiaryContainer = tone(0xFFC4EED0, 0xFF0F5223),
        onTertiaryContainer = tone(0xFF072711, 0xFFC4EED0),
        error = tone(0xFFB3261E, 0xFFF2B8B5),
        onError = tone(0xFFFFFFFF, 0xFF601410),
        errorContainer = tone(0xFFF9DEDC, 0xFF8C1D18),
        onErrorContainer = tone(0xFF410E0B, 0xFFF9DEDC),
        background = tone(0xFFF8FAFD, 0xFF131314),
        onBackground = tone(0xFF1F1F1F, 0xFFE3E3E3),
        surface = tone(0xFFF8FAFD, 0xFF131314),
        onSurface = tone(0xFF1F1F1F, 0xFFE3E3E3),
        surfaceVariant = tone(0xFFE1E3E1, 0xFF444746),
        onSurfaceVariant = tone(0xFF444746, 0xFFC4C7C5),
        surfaceContainerLowest = tone(0xFFFFFFFF, 0xFF0E0E0E),
        surfaceContainerLow = tone(0xFFF3F6FC, 0xFF1B1B1B),
        surfaceContainer = tone(0xFFF0F4F9, 0xFF1E1F20),
        surfaceContainerHigh = tone(0xFFE9EEF6, 0xFF282A2C),
        surfaceContainerHighest = tone(0xFFDDE3EA, 0xFF333537),
        outline = tone(0xFF747775, 0xFF8E918F),
        outlineVariant = tone(0xFFC4C7C5, 0xFF444746),
        inverseSurface = tone(0xFF303030, 0xFFE3E3E3),
        inverseOnSurface = tone(0xFFF2F2F2, 0xFF303030),
    )
}

private val Light = bridgePalette(dark = false)
private val Dark = bridgePalette(dark = true)

@Composable
fun MiuBridgeTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) Dark else Light, content = content)
}
