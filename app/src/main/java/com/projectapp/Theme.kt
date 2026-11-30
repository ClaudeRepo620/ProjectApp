package com.projectapp

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Color(0xFF4F46E5),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE0E7FF),
    onPrimaryContainer = Color(0xFF1E1B4B),
    secondary = Color(0xFF7C3AED),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEDE9FE),
    onSecondaryContainer = Color(0xFF3B0764),
    tertiary = Color(0xFF16A34A),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFDCFCE7),
    onTertiaryContainer = Color(0xFF14532D),
    background = Color(0xFFF5F5FA),
    onBackground = Color(0xFF17171F),
    surface = Color(0xFFF5F5FA),
    onSurface = Color(0xFF17171F),
    surfaceVariant = Color(0xFFE4E4EE),
    onSurfaceVariant = Color(0xFF5A5A6A),
    outline = Color(0xFF9494A6),
    outlineVariant = Color(0xFFDADAE6),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFBFBFE),
    surfaceContainer = Color(0xFFEFEFF6),
    surfaceContainerHigh = Color(0xFFE9E9F2),
    surfaceContainerHighest = Color(0xFFE3E3EE),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFA5B4FC),
    onPrimary = Color(0xFF1E1B4B),
    primaryContainer = Color(0xFF3730A3),
    onPrimaryContainer = Color(0xFFE0E7FF),
    secondary = Color(0xFFC4B5FD),
    onSecondary = Color(0xFF2E1065),
    secondaryContainer = Color(0xFF4C1D95),
    onSecondaryContainer = Color(0xFFEDE9FE),
    tertiary = Color(0xFF4ADE80),
    onTertiary = Color(0xFF052E16),
    tertiaryContainer = Color(0xFF14532D),
    onTertiaryContainer = Color(0xFFDCFCE7),
    background = Color(0xFF111118),
    onBackground = Color(0xFFE8E8F0),
    surface = Color(0xFF111118),
    onSurface = Color(0xFFE8E8F0),
    surfaceVariant = Color(0xFF2E2E3A),
    onSurfaceVariant = Color(0xFFB4B4C4),
    outline = Color(0xFF6E6E80),
    outlineVariant = Color(0xFF34343F),
    surfaceContainerLowest = Color(0xFF1B1B24),
    surfaceContainerLow = Color(0xFF1D1D27),
    surfaceContainer = Color(0xFF22222C),
    surfaceContainerHigh = Color(0xFF2A2A35),
    surfaceContainerHighest = Color(0xFF33333F),
)

@Immutable
data class NoteColors(val background: Color, val text: Color, val meta: Color)

private val LightNotes = NoteColors(Color(0xFFFFF4D6), Color(0xFF3B2F0B), Color(0xFF8A6D1F))
private val DarkNotes = NoteColors(Color(0xFF3A321F), Color(0xFFFFF1CC), Color(0xFFD9BF7A))

val LocalNoteColors = staticCompositionLocalOf { LightNotes }

@Composable
fun ProjectTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    androidx.compose.runtime.CompositionLocalProvider(LocalNoteColors provides if (dark) DarkNotes else LightNotes) {
        MaterialTheme(colorScheme = if (dark) DarkColors else LightColors, content = content)
    }
}
