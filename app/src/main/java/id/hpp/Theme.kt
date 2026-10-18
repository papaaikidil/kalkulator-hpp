package id.hpp

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Light = lightColorScheme(
    primary = Color(0xFF2C6B4E),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE3EFE8),
    onPrimaryContainer = Color(0xFF18221D),
    background = Color(0xFFF4F6F3),
    onBackground = Color(0xFF18221D),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF18221D),
    surfaceVariant = Color(0xFFEDF1ED),
    onSurfaceVariant = Color(0xFF667068),
    outline = Color(0xFFB9C3BB),
    outlineVariant = Color(0xFFDFE5DF),
    error = Color(0xFFB4432F),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFF7E6E1),
    onErrorContainer = Color(0xFF5A1E12),
    secondaryContainer = Color(0xFFE3EFE8),
    onSecondaryContainer = Color(0xFF1F5239),
)

private val Dark = darkColorScheme(
    primary = Color(0xFF6FC49A),
    onPrimary = Color(0xFF0D1A13),
    primaryContainer = Color(0xFF1D2E25),
    onPrimaryContainer = Color(0xFFE8EEE9),
    background = Color(0xFF0F1512),
    onBackground = Color(0xFFE8EEE9),
    surface = Color(0xFF18201C),
    onSurface = Color(0xFFE8EEE9),
    surfaceVariant = Color(0xFF212B26),
    onSurfaceVariant = Color(0xFF93A098),
    outline = Color(0xFF3A4840),
    outlineVariant = Color(0xFF26312B),
    error = Color(0xFFEE8F7A),
    onError = Color(0xFF3A120A),
    errorContainer = Color(0xFF33201C),
    onErrorContainer = Color(0xFFF7D9D1),
    secondaryContainer = Color(0xFF1D2E25),
    onSecondaryContainer = Color(0xFFBFE3D0),
)

@Composable
fun HppTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) Dark else Light,
        content = content,
    )
}
