package io.github.alihabibian.taskchin.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Color(0xFF245B55),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFC9E9E1),
    onPrimaryContainer = Color(0xFF07201D),
    secondary = Color(0xFF52615E),
    tertiary = Color(0xFF59638C),
    background = Color(0xFFF7F8F5),
    surface = Color(0xFFF7F8F5),
    surfaceVariant = Color(0xFFE0E5E1),
    error = Color(0xFFBA1A1A),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF9CD0C4),
    onPrimary = Color(0xFF003731),
    primaryContainer = Color(0xFF214F49),
    onPrimaryContainer = Color(0xFFC9E9E1),
    secondary = Color(0xFFB7CCC7),
    tertiary = Color(0xFFC0C6F2),
)

@Composable
fun TaskChinTheme(content: @Composable () -> Unit) {
    val colorScheme = if (androidx.compose.foundation.isSystemInDarkTheme()) DarkColors else LightColors
    MaterialTheme(colorScheme = colorScheme, content = content)
}
