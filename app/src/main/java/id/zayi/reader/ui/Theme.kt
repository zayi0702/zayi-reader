package id.zayi.reader.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Design read: a personal library and reader for one reader with 4,000+ long
 * novels. Main job: resume reading fast, then find the next book.
 *
 * House tokens from the books server (design-no-slop skill, measured
 * 2026-12-06). Do not invent new colours. Radius 12. No gradients, no glass,
 * no emoji icons. Labels are plain, ASD-STE100 style.
 */
object House {
    // Dark (default)
    val Bg = Color(0xFF14161A)
    val Panel = Color(0xFF1C1F25)
    val Bar = Color(0xFF262B33)
    val Line = Color(0xFF2C313A)
    val Text = Color(0xFFD9D4CB)
    val Muted = Color(0xFF9A948A)
    val Copper = Color(0xFFD08A4E)
    val OnCopper = Color(0xFF1C130A)
    val Danger = Color(0xFFE08A7A)

    // Light reading theme
    val LightBg = Color(0xFFF6F1E7)
    val LightPanel = Color(0xFFFFFDF8)
    val LightText = Color(0xFF24211C)
    val LightMuted = Color(0xFF6B6455)
    val LightAccent = Color(0xFF8A4B1F)
    val LightLine = Color(0xFFDDD2BE)

    // Sepia reading theme
    val SepiaBg = Color(0xFFEFE2C8)
    val SepiaPanel = Color(0xFFF7ECD6)
    val SepiaText = Color(0xFF3A2F20)
    val SepiaMuted = Color(0xFF7A6A50)
    val SepiaAccent = Color(0xFF9A5B2C)
    val SepiaLine = Color(0xFFD8C49C)

    val Radius = 12.dp
    val MinTarget = 48.dp
    val EinkRow = 56.dp
    val EinkTarget = 52.dp
}

enum class AppTheme { DARK, LIGHT, SEPIA, EINK }
enum class ReaderTheme { DARK, LIGHT, SEPIA, EINK }

/** True in e-ink mode: pure black on white, no animation, 56dp rows. */
val LocalEink = staticCompositionLocalOf { false }

private fun schemeFor(theme: AppTheme): ColorScheme = when (theme) {
    AppTheme.DARK -> darkColorScheme(
        primary = House.Copper, onPrimary = House.OnCopper,
        background = House.Bg, onBackground = House.Text,
        surface = House.Panel, onSurface = House.Text,
        surfaceVariant = House.Bar, onSurfaceVariant = House.Muted,
        outline = House.Line, error = House.Danger,
    )
    AppTheme.LIGHT -> lightColorScheme(
        primary = House.LightAccent, onPrimary = Color.White,
        background = House.LightBg, onBackground = House.LightText,
        surface = House.LightPanel, onSurface = House.LightText,
        surfaceVariant = House.LightBg, onSurfaceVariant = House.LightMuted,
        outline = House.LightLine,
    )
    AppTheme.SEPIA -> lightColorScheme(
        primary = House.SepiaAccent, onPrimary = Color.White,
        background = House.SepiaBg, onBackground = House.SepiaText,
        surface = House.SepiaPanel, onSurface = House.SepiaText,
        surfaceVariant = House.SepiaBg, onSurfaceVariant = House.SepiaMuted,
        outline = House.SepiaLine,
    )
    // E-ink: pure black on pure white, at most a few greys, no colour meaning.
    AppTheme.EINK -> lightColorScheme(
        primary = Color.Black, onPrimary = Color.White,
        background = Color.White, onBackground = Color.Black,
        surface = Color.White, onSurface = Color.Black,
        surfaceVariant = Color(0xFFE8E8E8), onSurfaceVariant = Color(0xFF333333),
        outline = Color.Black, error = Color.Black,
    )
}

private val houseTypography = Typography(
    headlineMedium = TextStyle(fontSize = 24.sp, lineHeight = 32.sp, fontWeight = FontWeight.SemiBold),
    titleLarge = TextStyle(fontSize = 20.sp, lineHeight = 28.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontSize = 16.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontSize = 12.sp, lineHeight = 16.sp),
    labelLarge = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium),
    labelMedium = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium),
)

@Composable
fun ZayiTheme(theme: AppTheme, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalEink provides (theme == AppTheme.EINK)) {
        MaterialTheme(
            colorScheme = schemeFor(theme),
            typography = houseTypography,
            shapes = Shapes(
                small = RoundedCornerShape(House.Radius),
                medium = RoundedCornerShape(House.Radius),
                large = RoundedCornerShape(House.Radius),
            ),
            content = content,
        )
    }
}

/** Reader colours per theme, shared by the reader chrome and Readium prefs. */
data class ReaderColors(val bg: Color, val text: Color, val muted: Color, val accent: Color, val panel: Color, val line: Color)

fun readerColors(theme: ReaderTheme): ReaderColors = when (theme) {
    ReaderTheme.DARK -> ReaderColors(House.Bg, House.Text, House.Muted, House.Copper, House.Panel, House.Line)
    ReaderTheme.LIGHT -> ReaderColors(House.LightBg, House.LightText, House.LightMuted, House.LightAccent, House.LightPanel, House.LightLine)
    ReaderTheme.SEPIA -> ReaderColors(House.SepiaBg, House.SepiaText, House.SepiaMuted, House.SepiaAccent, House.SepiaPanel, House.SepiaLine)
    ReaderTheme.EINK -> ReaderColors(Color.White, Color.Black, Color(0xFF333333), Color.Black, Color.White, Color.Black)
}

val SerifFamily = FontFamily.Serif
val SansFamily = FontFamily.SansSerif
