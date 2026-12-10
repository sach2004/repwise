package com.repwise.app.core.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Immutable
data class RColors(
    val bg: Color,
    val surface: Color,
    val surfaceAlt: Color,
    val line: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val accent: Color,
    val accentSoft: Color,
    val onAccent: Color,
    val positive: Color,
    val caution: Color,
    val critical: Color,
    val protein: Color,
    val carbs: Color,
    val fat: Color,
    val fibre: Color,
    val figure: Color,
    val figureFar: Color,
    val equipment: Color,
    val isDark: Boolean,
)

val LightColors = RColors(
    bg = Color(0xFFF6F6F4), surface = Color(0xFFFFFFFF), surfaceAlt = Color(0xFFEEEEEB), line = Color(0xFFE2E2DE),
    textPrimary = Color(0xFF121316), textSecondary = Color(0xFF5E6066), textTertiary = Color(0xFF8E9096),
    accent = Color(0xFF2F5BEA), accentSoft = Color(0xFFE6ECFD), onAccent = Color.White,
    positive = Color(0xFF1F8A5B), caution = Color(0xFFB7791F), critical = Color(0xFFC2412D),
    protein = Color(0xFF2F5BEA), carbs = Color(0xFFD08A1E), fat = Color(0xFFC8507A), fibre = Color(0xFF2E9C8F),
    figure = Color(0xFF23262D), figureFar = Color(0xFFBFC3CC), equipment = Color(0xFF8A8D94), isDark = false,
)

val DarkColors = RColors(
    bg = Color(0xFF0E0F11), surface = Color(0xFF17181B), surfaceAlt = Color(0xFF1F2024), line = Color(0xFF2A2C31),
    textPrimary = Color(0xFFF2F2EF), textSecondary = Color(0xFFA3A5AB), textTertiary = Color(0xFF6F7177),
    accent = Color(0xFF6E8FFF), accentSoft = Color(0xFF1C2440), onAccent = Color(0xFF0E0F11),
    positive = Color(0xFF4CC38A), caution = Color(0xFFE3B341), critical = Color(0xFFFF7A66),
    protein = Color(0xFF6E8FFF), carbs = Color(0xFFE7A84A), fat = Color(0xFFE77FA3), fibre = Color(0xFF4FC2B3),
    figure = Color(0xFFE6E6E2), figureFar = Color(0xFF4A4D55), equipment = Color(0xFF7D8088), isDark = true,
)

@Immutable
data class RType(
    val display: TextStyle,
    val title: TextStyle,
    val headline: TextStyle,
    val body: TextStyle,
    val bodyStrong: TextStyle,
    val label: TextStyle,
    val caption: TextStyle,
    val overline: TextStyle,
    val number: TextStyle,
)

private val base = TextStyle(fontFamily = FontFamily.Default, fontFeatureSettings = "tnum")

val RepwiseType = RType(
    display = base.copy(fontSize = 34.sp, lineHeight = 40.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.5).sp),
    title = base.copy(fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.2).sp),
    headline = base.copy(fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold),
    body = base.copy(fontSize = 15.sp, lineHeight = 21.sp),
    bodyStrong = base.copy(fontSize = 15.sp, lineHeight = 21.sp, fontWeight = FontWeight.Medium),
    label = base.copy(fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium),
    caption = base.copy(fontSize = 12.sp, lineHeight = 16.sp),
    overline = base.copy(fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.6.sp),
    number = base.copy(fontSize = 20.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold),
)

object Spacing {
    val xs = 4.dp
    val s = 8.dp
    val m = 12.dp
    val l = 16.dp
    val xl = 24.dp
    val xxl = 32.dp
    val gutter = 20.dp
    val cardRadius = 12.dp
    val controlRadius = 10.dp
    val touch = 48.dp
    val bigTouch = 56.dp
}

val LocalRColors = staticCompositionLocalOf { LightColors }
val LocalRType = staticCompositionLocalOf { RepwiseType }

object R {
    val colors: RColors @Composable get() = LocalRColors.current
    val type: RType @Composable get() = LocalRType.current
}

@Composable
fun RepwiseTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val c = if (dark) DarkColors else LightColors
    val scheme = if (dark) darkColorScheme(
        primary = c.accent, onPrimary = c.onAccent, background = c.bg, onBackground = c.textPrimary,
        surface = c.surface, onSurface = c.textPrimary, surfaceVariant = c.surfaceAlt, onSurfaceVariant = c.textSecondary,
        outline = c.line, error = c.critical, secondaryContainer = c.accentSoft, onSecondaryContainer = c.accent,
        surfaceContainer = c.surface, surfaceContainerHigh = c.surfaceAlt, surfaceContainerLow = c.surface,
    ) else lightColorScheme(
        primary = c.accent, onPrimary = c.onAccent, background = c.bg, onBackground = c.textPrimary,
        surface = c.surface, onSurface = c.textPrimary, surfaceVariant = c.surfaceAlt, onSurfaceVariant = c.textSecondary,
        outline = c.line, error = c.critical, secondaryContainer = c.accentSoft, onSecondaryContainer = c.accent,
        surfaceContainer = c.surface, surfaceContainerHigh = c.surfaceAlt, surfaceContainerLow = c.surface,
    )
    val typography = Typography(
        headlineMedium = RepwiseType.title, titleLarge = RepwiseType.title, titleMedium = RepwiseType.headline,
        bodyLarge = RepwiseType.body, bodyMedium = RepwiseType.body, labelLarge = RepwiseType.label,
        labelMedium = RepwiseType.label, bodySmall = RepwiseType.caption,
    )
    CompositionLocalProvider(LocalRColors provides c, LocalRType provides RepwiseType) {
        MaterialTheme(colorScheme = scheme, typography = typography, content = content)
    }
}
