package io.github.alihabibian.taskchin.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Color(0xFF176B5C),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD8EEE7),
    onPrimaryContainer = Color(0xFF102520),
    secondary = Color(0xFF50645E),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDDEBE5),
    onSecondaryContainer = Color(0xFF17231F),
    tertiary = Color(0xFF4D627B),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFDCE6F3),
    onTertiaryContainer = Color(0xFF172333),
    background = Color(0xFFF5F8F6),
    onBackground = Color(0xFF191E1C),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF191E1C),
    surfaceVariant = Color(0xFFE8EFEB),
    onSurfaceVariant = Color(0xFF414D48),
    outline = Color(0xFF707D76),
    outlineVariant = Color(0xFFC4D0C9),
    error = Color(0xFFBA1A1A),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF9FD5C8),
    onPrimary = Color(0xFF00372F),
    primaryContainer = Color(0xFF23534B),
    onPrimaryContainer = Color(0xFFD9F2EA),
    secondary = Color(0xFFB7CCC4),
    onSecondary = Color(0xFF22332E),
    secondaryContainer = Color(0xFF394A44),
    onSecondaryContainer = Color(0xFFD3E7DF),
    tertiary = Color(0xFFB8CAE3),
    onTertiary = Color(0xFF243247),
    tertiaryContainer = Color(0xFF3B4A60),
    onTertiaryContainer = Color(0xFFD8E3F7),
    background = Color(0xFF101614),
    onBackground = Color(0xFFE2E8E4),
    surface = Color(0xFF171F1C),
    onSurface = Color(0xFFE2E8E4),
    surfaceVariant = Color(0xFF3E4944),
    onSurfaceVariant = Color(0xFFC1CCC6),
    outline = Color(0xFF8B9790),
    outlineVariant = Color(0xFF414C46),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
)

@Composable
fun TaskChinTheme(content: @Composable () -> Unit) {
    val colorScheme = if (androidx.compose.foundation.isSystemInDarkTheme()) DarkColors else LightColors
    MaterialTheme(colorScheme = colorScheme, content = content)
}
