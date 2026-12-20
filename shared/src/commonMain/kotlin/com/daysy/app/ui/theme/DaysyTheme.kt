package com.daysy.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.daysy.app.domain.SurfaceStyle

/** Stitch Daysy Material You seed color (terracotta). */
val DaysySeedColor: Color = Color(0xFFB5492B)

/**
 * Font family hooks for optional bundled Compose resources.
 * Swap these with `FontFamily(Font(Res.font.<name>))` if custom fonts
 * (`Red Hat Display`, `Instrument Sans`, `Source Code Pro`) are added later.
 */
private val DisplayFontFamily: FontFamily = FontFamily.SansSerif
private val BodyFontFamily: FontFamily = FontFamily.SansSerif
private val MonoFontFamily: FontFamily = FontFamily.Monospace

val DaysyLightColorScheme: ColorScheme = lightColorScheme(
    primary = Color(0xFF953216),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFDBD1),
    onPrimaryContainer = Color(0xFF3A0A00),
    secondary = Color(0xFF77574E),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFFDBD1),
    onSecondaryContainer = Color(0xFF2C150F),
    tertiary = Color(0xFF005C6E),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFB1EBFF),
    onTertiaryContainer = Color(0xFF001F27),
    background = Color(0xFFFFF8F6),
    onBackground = Color(0xFF231917),
    surface = Color(0xFFFFF8F6),
    onSurface = Color(0xFF231917),
    surfaceVariant = Color(0xFFF5DDD7),
    onSurfaceVariant = Color(0xFF53433F),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFFF1ED),
    surfaceContainer = Color(0xFFFFE9E4),
    surfaceContainerHigh = Color(0xFFFBE2DC),
    surfaceContainerHighest = Color(0xFFF5DCD6),
    outline = Color(0xFF85736E),
    outlineVariant = Color(0xFFD8C2BC),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002)
)

val DaysyDarkColorScheme: ColorScheme = darkColorScheme(
    primary = Color(0xFFFFB5A1),
    onPrimary = Color(0xFF5A1B07),
    primaryContainer = Color(0xFF782811),
    onPrimaryContainer = Color(0xFFFFDBD1),
    secondary = Color(0xFFE7BDB2),
    onSecondary = Color(0xFF442A22),
    secondaryContainer = Color(0xFF5D4037),
    onSecondaryContainer = Color(0xFFFFDBD1),
    tertiary = Color(0xFF7DD2EC),
    onTertiary = Color(0xFF003541),
    tertiaryContainer = Color(0xFF004E5E),
    onTertiaryContainer = Color(0xFFB1EBFF),
    background = Color(0xFF1B110E),
    onBackground = Color(0xFFF1DFDA),
    surface = Color(0xFF1B110E),
    onSurface = Color(0xFFF1DFDA),
    surfaceVariant = Color(0xFF53433F),
    onSurfaceVariant = Color(0xFFD8C2BC),
    surfaceContainerLowest = Color(0xFF150C0A),
    surfaceContainerLow = Color(0xFF231917),
    surfaceContainer = Color(0xFF281D1A),
    surfaceContainerHigh = Color(0xFF332724),
    surfaceContainerHighest = Color(0xFF3E322E),
    outline = Color(0xFFA08C87),
    outlineVariant = Color(0xFF53433F),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6)
)

val DaysyShapes: Shapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

val DaysyTypography: Typography = Typography(
    displayLarge = TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 57.sp,
        lineHeight = 64.sp,
        letterSpacing = (-0.25).sp,
        fontFeatureSettings = "tnum"
    ),
    displayMedium = TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 45.sp,
        lineHeight = 52.sp,
        letterSpacing = 0.sp,
        fontFeatureSettings = "tnum"
    ),
    displaySmall = TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 36.sp,
        lineHeight = 44.sp,
        letterSpacing = 0.sp,
        fontFeatureSettings = "tnum"
    ),
    headlineLarge = TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 32.sp,
        lineHeight = 40.sp,
        letterSpacing = 0.sp,
        fontFeatureSettings = "tnum"
    ),
    headlineMedium = TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 28.sp,
        lineHeight = 36.sp,
        letterSpacing = 0.sp,
        fontFeatureSettings = "tnum"
    ),
    headlineSmall = TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 32.sp,
        letterSpacing = 0.sp,
        fontFeatureSettings = "tnum"
    ),
    titleLarge = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = 0.sp
    ),
    titleMedium = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.15.sp
    ),
    titleSmall = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.5.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.25.sp
    ),
    bodySmall = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.4.sp
    ),
    labelLarge = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp
    ),
    labelMedium = TextStyle(
        fontFamily = MonoFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.5.sp,
        fontFeatureSettings = "tnum"
    ),
    labelSmall = TextStyle(
        fontFamily = BodyFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.5.sp
    )
)

@Composable
fun DaysyTheme(
    darkTheme: Boolean,
    dynamicColorScheme: ColorScheme? = null,
    content: @Composable () -> Unit
) {
    val colorScheme = dynamicColorScheme ?: if (darkTheme) {
        DaysyDarkColorScheme
    } else {
        DaysyLightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = DaysyTypography,
        shapes = DaysyShapes,
        content = content
    )
}

data class WidgetSurfaceColors(
    val background: Long,
    val onSurface: Long,
    val onSurfaceVariant: Long,
    val accent: Long,
    val progressTrack: Long,
    val borderArgb: Long?
)

private val LightWidgetSurface = WidgetSurfaceColors(
    background = 0xFFFFF8F6L,
    onSurface = 0xFF231917L,
    onSurfaceVariant = 0xFF53433FL,
    accent = 0xFF953216L,
    progressTrack = 0xFFF5DDD7L,
    borderArgb = null
)

private val DarkWidgetSurface = WidgetSurfaceColors(
    background = 0xFF1B110EL,
    onSurface = 0xFFF1DFDAL,
    onSurfaceVariant = 0xFFD8C2BCL,
    accent = 0xFFFFB5A1L,
    progressTrack = 0xFF3E322EL,
    borderArgb = null
)

private val LightGlassWidgetSurface = WidgetSurfaceColors(
    background = 0xB8FFF8F6L,
    onSurface = 0xFF231917L,
    onSurfaceVariant = 0xFF53433FL,
    accent = 0xFF953216L,
    progressTrack = 0x4D231917L,
    borderArgb = 0x80FFFFFFL
)

private val DarkGlassWidgetSurface = WidgetSurfaceColors(
    background = 0xB81B110EL,
    onSurface = 0xFFF1DFDAL,
    onSurfaceVariant = 0xFFD8C2BCL,
    accent = 0xFFFFB5A1L,
    progressTrack = 0x4DFFFFFFL,
    borderArgb = 0x3DFFFFFFL
)

fun resolveWidgetSurfaceColors(style: SurfaceStyle, isDark: Boolean): WidgetSurfaceColors =
    when (style) {
        SurfaceStyle.LIGHT -> LightWidgetSurface
        SurfaceStyle.DARK -> DarkWidgetSurface
        SurfaceStyle.DYNAMIC -> if (isDark) DarkWidgetSurface else LightWidgetSurface
        SurfaceStyle.GLASS -> if (isDark) DarkGlassWidgetSurface else LightGlassWidgetSurface
    }
