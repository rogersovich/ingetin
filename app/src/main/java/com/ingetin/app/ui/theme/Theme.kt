package com.ingetin.app.ui.theme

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
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.ingetin.app.R

@Immutable
data class Palette(
    val paper: Color,
    val surface: Color,
    val line: Color,
    val ink: Color,
    val muted: Color,
    val accent: Color = Color(0xFFFF6B2C),
    val accentDeep: Color = Color(0xFFD9541B),
    val onAccent: Color = Color.White,
    val mint: Color = Color(0xFF1FAF6E),
    val mintDeep: Color = Color(0xFF168A55),
    val rose: Color,
    val roseSoft: Color,
    /** Accent of the Keuangan space only: cool cobalt so money never reads as a bill reminder. */
    val money: Color = Color(0xFF3E63DD),
    val moneyDeep: Color = Color(0xFF2F4FB8),
    /** Cobalt for text and icons on paper/surface, tuned per theme for AA contrast. */
    val moneyText: Color,
    val isDark: Boolean,
)

private val Light = Palette(
    paper = Color(0xFFFAF7F2),
    surface = Color(0xFFFFFFFF),
    line = Color(0xFFECE6DC),
    ink = Color(0xFF1D2230),
    muted = Color(0xFF6E7383),
    rose = Color(0xFFE5484D),
    roseSoft = Color(0xFFFDECEC),
    moneyText = Color(0xFF3451C7),
    isDark = false,
)

private val Dark = Palette(
    paper = Color(0xFF14161C),
    surface = Color(0xFF1E2129),
    line = Color(0xFF2C303A),
    ink = Color(0xFFF2EFEA),
    muted = Color(0xFF9CA1AF),
    rose = Color(0xFFFF6B70),
    roseSoft = Color(0xFF3A2125),
    moneyText = Color(0xFF8EA6FF),
    isDark = true,
)

val LocalPalette = staticCompositionLocalOf { Light }

@OptIn(ExperimentalTextApi::class)
private fun nunito(w: Int) = Font(R.font.nunito, FontWeight(w), variationSettings = FontVariation.Settings(FontVariation.weight(w)))

val Nunito = FontFamily(nunito(500), nunito(600), nunito(700), nunito(800), nunito(900))

private fun style(size: Int, weight: Int, line: Int, spacing: Float = 0f) = TextStyle(
    fontFamily = Nunito,
    fontWeight = FontWeight(weight),
    fontSize = size.sp,
    lineHeight = line.sp,
    letterSpacing = spacing.sp,
)

private val Type = Typography(
    displaySmall = style(34, 900, 40, -0.5f),
    headlineMedium = style(28, 900, 34, -0.3f),
    headlineSmall = style(22, 800, 28),
    titleLarge = style(20, 800, 26),
    titleMedium = style(17, 800, 22),
    titleSmall = style(15, 700, 20),
    bodyLarge = style(16, 500, 23),
    bodyMedium = style(15, 500, 21),
    bodySmall = style(13, 600, 18),
    labelLarge = style(16, 800, 20),
    labelMedium = style(13, 700, 16),
    labelSmall = style(12, 700, 15),
)

@Composable
fun IngetinTheme(content: @Composable () -> Unit) {
    val p = if (isSystemInDarkTheme()) Dark else Light
    val scheme = if (p.isDark) {
        darkColorScheme(
            primary = p.accent, onPrimary = p.onAccent, background = p.paper, onBackground = p.ink,
            surface = p.surface, onSurface = p.ink, onSurfaceVariant = p.muted, outline = p.line,
            surfaceContainerHigh = p.surface, surfaceContainerHighest = p.surface, error = p.rose,
        )
    } else {
        lightColorScheme(
            primary = p.accent, onPrimary = p.onAccent, background = p.paper, onBackground = p.ink,
            surface = p.surface, onSurface = p.ink, onSurfaceVariant = p.muted, outline = p.line,
            surfaceContainerHigh = p.surface, surfaceContainerHighest = p.surface, error = p.rose,
        )
    }
    CompositionLocalProvider(LocalPalette provides p) {
        MaterialTheme(colorScheme = scheme, typography = Type, content = content)
    }
}
