package com.rafto.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val RaftoBlue = Color(0xFF1565C0)
val RaftoBlueDark = Color(0xFF0D47A1)
val RaftoBlueLight = Color(0xFFE3F2FD)
val RaftoTeal = Color(0xFF00897B)
val RaftoGreen = Color(0xFF2E7D32)
val RaftoRed = Color(0xFFC62828)
val RaftoAmber = Color(0xFFEF6C00)

private val LightColors = lightColorScheme(
    primary = RaftoBlue,
    onPrimary = Color.White,
    primaryContainer = RaftoBlueLight,
    onPrimaryContainer = RaftoBlueDark,
    secondary = RaftoTeal,
    onSecondary = Color.White,
    background = Color(0xFFF8FAFC),
    onBackground = Color(0xFF0F172A),
    surface = Color.White,
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFF1F5F9),
    onSurfaceVariant = Color(0xFF475569),
    error = RaftoRed
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF60A5FA),
    onPrimary = Color(0xFF0F172A),
    primaryContainer = Color(0xFF1E3A8A),
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary = Color(0xFF2DD4BF),
    onSecondary = Color(0xFF0F172A),
    background = Color(0xFF0F172A),
    onBackground = Color(0xFFF8FAFC),
    surface = Color(0xFF1E293B),
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = Color(0xFF334155),
    onSurfaceVariant = Color(0xFFCBD5E1),
    error = Color(0xFFF87171)
)

@Composable
fun RaftoTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content
    )
}
