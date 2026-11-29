package com.rozin.exifremover.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rozin.exifremover.core.ThemeMode

// Quiet glass: a faint backdrop (see Glass.kt) seen through translucent surfaces. Colour comes from one muted blue
// for actions and a warm coral reserved for location. Background values match res/values*/colors.xml.

private val LightColors = lightColorScheme(
    primary = Color(0xFF2B5FD0),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE8FF),
    onPrimaryContainer = Color(0xFF00296B),
    secondary = Color(0xFF5B6475),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE6EAF2),
    onSecondaryContainer = Color(0xFF1F2633),
    tertiary = Color(0xFFD5480E),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFE6DA),
    onTertiaryContainer = Color(0xFF7A2300),
    error = Color(0xFFD92D20),
    onError = Color.White,
    errorContainer = Color(0xFFFFE4E1),
    onErrorContainer = Color(0xFF8A1C12),
    background = Color(0xFFEEF1F7),
    onBackground = Color(0xFF0E1320),
    surface = Color(0xFFF6F8FC),
    onSurface = Color(0xFF0E1320),
    surfaceVariant = Color(0xFFE6EAF2),
    onSurfaceVariant = Color(0xFF5E6778),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFAFBFE),
    surfaceContainer = Color(0xFFF0F3F9),
    surfaceContainerHigh = Color(0xFFE8ECF4),
    surfaceContainerHighest = Color(0xFFDFE4EE),
    outline = Color(0xFF9AA3B5),
    outlineVariant = Color(0xFFD9DEE8),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF8DAEF5),
    onPrimary = Color(0xFF0C1A3A),
    primaryContainer = Color(0xFF0F2A55),
    onPrimaryContainer = Color(0xFFD6E4FF),
    secondary = Color(0xFFA4ADBF),
    onSecondary = Color(0xFF111620),
    secondaryContainer = Color(0xFF1C2230),
    onSecondaryContainer = Color(0xFFE2E6EF),
    tertiary = Color(0xFFFF8F57),
    onTertiary = Color(0xFF3D1300),
    tertiaryContainer = Color(0xFF3A1D10),
    onTertiaryContainer = Color(0xFFFFD5C2),
    error = Color(0xFFFF7A70),
    onError = Color(0xFF3B0A06),
    errorContainer = Color(0xFF3A1714),
    onErrorContainer = Color(0xFFFFC9C3),
    background = Color(0xFF07080C),
    onBackground = Color(0xFFF1F3F8),
    surface = Color(0xFF0E1016),
    onSurface = Color(0xFFF1F3F8),
    surfaceVariant = Color(0xFF1A1E28),
    onSurfaceVariant = Color(0xFF99A1B3),
    surfaceContainerLowest = Color(0xFF05060A),
    surfaceContainerLow = Color(0xFF12151D),
    surfaceContainer = Color(0xFF171B24),
    surfaceContainerHigh = Color(0xFF1E232E),
    surfaceContainerHighest = Color(0xFF272D3A),
    outline = Color(0xFF5D6577),
    outlineVariant = Color(0xFF262B37),
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(30.dp),
    extraLarge = RoundedCornerShape(36.dp),
)

private val AppTypography = Typography().run {
    copy(
        // Large titles: semibold and gently tracked, so they lead without shouting.
        headlineMedium = headlineMedium.copy(fontWeight = FontWeight.SemiBold, fontSize = 29.sp, lineHeight = 35.sp, letterSpacing = (-0.6).sp),
        headlineSmall = headlineSmall.copy(fontWeight = FontWeight.SemiBold, fontSize = 23.sp, lineHeight = 29.sp, letterSpacing = (-0.4).sp),
        titleLarge = titleLarge.copy(fontWeight = FontWeight.Medium, fontSize = 20.sp, letterSpacing = (-0.25).sp),
        titleMedium = titleMedium.copy(fontWeight = FontWeight.SemiBold, letterSpacing = (-0.15).sp),
        titleSmall = titleSmall.copy(fontWeight = FontWeight.Medium, fontSize = 15.sp, letterSpacing = (-0.1).sp),
        bodyLarge = bodyLarge.copy(fontSize = 16.sp, lineHeight = 24.sp, letterSpacing = (-0.1).sp),
        bodyMedium = bodyMedium.copy(fontSize = 15.sp, lineHeight = 21.sp, letterSpacing = (-0.1).sp),
        labelLarge = labelLarge.copy(fontWeight = FontWeight.Medium, fontSize = 15.sp, letterSpacing = 0.sp),
        labelMedium = labelMedium.copy(fontWeight = FontWeight.Medium),
        labelSmall = labelSmall.copy(fontWeight = FontWeight.Medium, letterSpacing = 0.8.sp),
    )
}

/** Whether [mode] resolves to dark right now; SYSTEM follows the device setting live. */
@Composable
fun ThemeMode.isDark(): Boolean = when (this) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}

@Composable
fun AppTheme(mode: ThemeMode, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (mode.isDark()) DarkColors else LightColors,
        shapes = AppShapes,
        typography = AppTypography,
        content = content,
    )
}
