package com.repwise.app.core.designsystem

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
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
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.repwise.app.R as AppR

/**
 * Repwise design tokens.
 *
 * Palette: "Iron" (dark) and "Chalk" (light) — graphite and chalk surfaces from the gym floor, one
 * ember accent reserved for the primary action and the working muscle, and competition-plate colours
 * (blue, yellow, green) for nutrition data. Selection states are monochrome so the accent stays rare.
 */
@Immutable
data class RColors(
    val bg: Color,
    val surface: Color,
    val surfaceAlt: Color,
    val surfaceHigh: Color,
    val line: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    /** Fill colour for the primary action, rings and the working muscle. */
    val accent: Color,
    /** Accent used for text and small icons (contrast-safe on [bg]/[surface]). */
    val accentInk: Color,
    val accentSoft: Color,
    val onAccent: Color,
    /** Inverted selection: chips, segmented thumbs, toggles. */
    val selected: Color,
    val onSelected: Color,
    val positive: Color,
    val caution: Color,
    val critical: Color,
    val protein: Color,
    val carbs: Color,
    val fat: Color,
    val fibre: Color,
    val water: Color,
    val figure: Color,
    val figureShade: Color,
    val figureFar: Color,
    val equipment: Color,
    val stage: Color,
    val isDark: Boolean,
)

val DarkColors = RColors(
    bg = Color(0xFF0E0F12), surface = Color(0xFF17191D), surfaceAlt = Color(0xFF202328), surfaceHigh = Color(0xFF2A2E35),
    line = Color(0xFF2A2D33),
    textPrimary = Color(0xFFF2F1EE), textSecondary = Color(0xFFA3A5AC), textTertiary = Color(0xFF6C6F77),
    accent = Color(0xFFFF6A33), accentInk = Color(0xFFFF8A5C), accentSoft = Color(0xFF35211A), onAccent = Color(0xFF1A0B04),
    selected = Color(0xFFF2F1EE), onSelected = Color(0xFF0E0F12),
    positive = Color(0xFF3DD68C), caution = Color(0xFFF5B921), critical = Color(0xFFFF6464),
    protein = Color(0xFF5B95FF), carbs = Color(0xFFF5B921), fat = Color(0xFF3BC27A), fibre = Color(0xFF9B8CFF), water = Color(0xFF38C2DB),
    figure = Color(0xFFEDECE8), figureShade = Color(0xFFB9BBC2), figureFar = Color(0xFF3A3E46), equipment = Color(0xFF8B8F98),
    stage = Color(0xFF14161A),
    isDark = true,
)

val LightColors = RColors(
    bg = Color(0xFFF2F2F0), surface = Color(0xFFFFFFFF), surfaceAlt = Color(0xFFEBEBE8), surfaceHigh = Color(0xFFE0E0DC),
    line = Color(0xFFE3E3DF),
    textPrimary = Color(0xFF131418), textSecondary = Color(0xFF5C5F66), textTertiary = Color(0xFF8E9198),
    accent = Color(0xFFF0561D), accentInk = Color(0xFFC9420C), accentSoft = Color(0xFFFDE8DE), onAccent = Color(0xFFFFFFFF),
    selected = Color(0xFF131418), onSelected = Color(0xFFFFFFFF),
    positive = Color(0xFF178A55), caution = Color(0xFFB7791F), critical = Color(0xFFCF3434),
    protein = Color(0xFF2F6BEA), carbs = Color(0xFFD99A0B), fat = Color(0xFF22A060), fibre = Color(0xFF6E5CE6), water = Color(0xFF1A9BB3),
    figure = Color(0xFF1D1F24), figureShade = Color(0xFF4A4D55), figureFar = Color(0xFFC6C9CF), equipment = Color(0xFF8A8D94),
    stage = Color(0xFFF7F7F5),
    isDark = false,
)

private val Archivo = FontFamily(
    Font(AppR.font.archivo_regular, FontWeight.Normal),
    Font(AppR.font.archivo_medium, FontWeight.Medium),
    Font(AppR.font.archivo_semibold, FontWeight.SemiBold),
    Font(AppR.font.archivo_bold, FontWeight.Bold),
)

/** Condensed cut of the same family: scoreboard numerals and display headings. */
private val ArchivoCondensed = FontFamily(
    Font(AppR.font.archivo_condensed_bold, FontWeight.Bold),
    Font(AppR.font.archivo_condensed_black, FontWeight.Black),
)

@Immutable
data class RType(
    /** Giant numerals: rest timer, set weight. */
    val hero: TextStyle,
    /** Screen and card headlines in the condensed cut. */
    val display: TextStyle,
    val displaySmall: TextStyle,
    val title: TextStyle,
    val headline: TextStyle,
    val body: TextStyle,
    val bodyStrong: TextStyle,
    val label: TextStyle,
    val caption: TextStyle,
    /** Small section heading (sentence case). */
    val overline: TextStyle,
    val number: TextStyle,
    val numberLarge: TextStyle,
)

private val sans = TextStyle(fontFamily = Archivo, fontFeatureSettings = "tnum")
private val cond = TextStyle(fontFamily = ArchivoCondensed, fontFeatureSettings = "tnum")

val RepwiseType = RType(
    hero = cond.copy(fontSize = 76.sp, lineHeight = 76.sp, fontWeight = FontWeight.Black, letterSpacing = (-1).sp),
    display = cond.copy(fontSize = 40.sp, lineHeight = 42.sp, fontWeight = FontWeight.Black, letterSpacing = (-0.4).sp),
    displaySmall = cond.copy(fontSize = 30.sp, lineHeight = 32.sp, fontWeight = FontWeight.Black, letterSpacing = (-0.2).sp),
    title = sans.copy(fontSize = 21.sp, lineHeight = 27.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.2).sp),
    headline = sans.copy(fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.1).sp),
    body = sans.copy(fontSize = 15.sp, lineHeight = 22.sp),
    bodyStrong = sans.copy(fontSize = 15.sp, lineHeight = 22.sp, fontWeight = FontWeight.Medium),
    label = sans.copy(fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium),
    caption = sans.copy(fontSize = 12.sp, lineHeight = 16.sp),
    overline = sans.copy(fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold),
    number = cond.copy(fontSize = 24.sp, lineHeight = 26.sp, fontWeight = FontWeight.Bold),
    numberLarge = cond.copy(fontSize = 36.sp, lineHeight = 38.sp, fontWeight = FontWeight.Black),
)

object Spacing {
    val xs = 4.dp
    val s = 8.dp
    val m = 12.dp
    val l = 16.dp
    val xl = 24.dp
    val xxl = 32.dp
    val gutter = 20.dp
    val cardRadius = 24.dp
    val controlRadius = 16.dp
    val touch = 48.dp
    val bigTouch = 56.dp
}

/** Motion tokens. Springs for anything that responds to touch; one easing for orchestrated reveals. */
object RMotion {
    val press = spring<Float>(dampingRatio = 0.6f, stiffness = 900f)
    val snappy = spring<Float>(dampingRatio = 0.82f, stiffness = 700f)
    val bouncy = spring<Float>(dampingRatio = 0.55f, stiffness = 420f)
    val gentle = spring<Float>(dampingRatio = 1f, stiffness = 140f)
    val offset = spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow, visibilityThreshold = IntOffset(1, 1))
    val emphasized = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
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
        outline = c.line, error = c.critical, secondaryContainer = c.accentSoft, onSecondaryContainer = c.accentInk,
        surfaceContainer = c.surface, surfaceContainerHigh = c.surfaceAlt, surfaceContainerHighest = c.surfaceHigh,
        surfaceContainerLow = c.surface, surfaceContainerLowest = c.bg,
    ) else lightColorScheme(
        primary = c.accent, onPrimary = c.onAccent, background = c.bg, onBackground = c.textPrimary,
        surface = c.surface, onSurface = c.textPrimary, surfaceVariant = c.surfaceAlt, onSurfaceVariant = c.textSecondary,
        outline = c.line, error = c.critical, secondaryContainer = c.accentSoft, onSecondaryContainer = c.accentInk,
        surfaceContainer = c.surface, surfaceContainerHigh = c.surfaceAlt, surfaceContainerHighest = c.surfaceHigh,
        surfaceContainerLow = c.surface, surfaceContainerLowest = c.bg,
    )
    val typography = Typography(
        displaySmall = RepwiseType.display, headlineLarge = RepwiseType.display, headlineMedium = RepwiseType.displaySmall,
        headlineSmall = RepwiseType.title, titleLarge = RepwiseType.title, titleMedium = RepwiseType.headline, titleSmall = RepwiseType.bodyStrong,
        bodyLarge = RepwiseType.body, bodyMedium = RepwiseType.body, bodySmall = RepwiseType.caption,
        labelLarge = RepwiseType.label, labelMedium = RepwiseType.label, labelSmall = RepwiseType.caption,
    )
    CompositionLocalProvider(LocalRColors provides c, LocalRType provides RepwiseType) {
        MaterialTheme(colorScheme = scheme, typography = typography, content = content)
    }
}
