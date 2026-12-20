package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.DisplayMode
import java.util.Calendar

private val NexNeonColorScheme = darkColorScheme(
    primary = NeonCyan,
    onPrimary = ObsidianBg,
    primaryContainer = GlassSurfaceEmerald,
    onPrimaryContainer = NeonCyanSoft,
    secondary = CyberEmerald,
    onSecondary = ObsidianBg,
    secondaryContainer = Color(0xFF103018),
    onSecondaryContainer = Color(0xFF96FF85),
    tertiary = ElectricViolet,
    onTertiary = IceWhite,
    background = ObsidianBg,
    onBackground = IceWhite,
    surface = GlassSurface,
    onSurface = IceWhite,
    surfaceVariant = GlassSurfaceHigh,
    onSurfaceVariant = CoolSlate,
    outline = GlassBorder,
    outlineVariant = Color(0xFF152736),
    error = CoralAlert,
    onError = Color.White
)

private val NexPureDarkColorScheme = darkColorScheme(
    primary = NeonCyan,
    onPrimary = PureDarkBg,
    primaryContainer = Color(0xFF123035),
    onPrimaryContainer = NeonCyanSoft,
    secondary = ElectricBlue,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF162642),
    onSecondaryContainer = Color(0xFF99C2FF),
    tertiary = ElectricViolet,
    onTertiary = Color.White,
    background = PureDarkBg,
    onBackground = IceWhite,
    surface = PureDarkSurface,
    onSurface = IceWhite,
    surfaceVariant = PureDarkSurfaceHigh,
    onSurfaceVariant = CoolSlate,
    outline = Color(0xFF283242),
    outlineVariant = Color(0xFF1A222E),
    error = CoralAlert,
    onError = Color.White
)

private val NexDayColorScheme = lightColorScheme(
    primary = DayPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCCEFE8),
    onPrimaryContainer = Color(0xFF00382F),
    secondary = DaySecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD2F0D8),
    onSecondaryContainer = Color(0xFF0A3818),
    tertiary = ElectricViolet,
    onTertiary = Color.White,
    background = DayBg,
    onBackground = DayText,
    surface = DaySurface,
    onSurface = DayText,
    surfaceVariant = DaySurfaceHigh,
    onSurfaceVariant = DayTextMuted,
    outline = Color(0xFFC5D5E2),
    outlineVariant = Color(0xFFDCE6EE),
    error = CoralAlert,
    onError = Color.White
)

val NexShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun NexFileTheme(
    displayMode: DisplayMode = DisplayMode.DEFAULT_GLASS,
    forceDayMode: Boolean = false,
    content: @Composable () -> Unit
) {
    val isDayHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY) in 6..17
    val scheme = when {
        forceDayMode -> NexDayColorScheme
        displayMode == DisplayMode.DARK_CLEAN -> NexPureDarkColorScheme
        displayMode == DisplayMode.AUTO_MODE && isDayHour -> NexDayColorScheme
        else -> NexNeonColorScheme
    }

    MaterialTheme(
        colorScheme = scheme,
        typography = NexFileTypography,
        shapes = NexShapes,
        content = content
    )
}
