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
    // Boundary line for controls: 3.36:1 on Bg. Line stays hairline only.
    val Outline = Color(0xFF6E6A60)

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
    val SepiaMuted = Color(0xFF6F5F45)
    val SepiaAccent = Color(0xFF8A4B1F)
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

/**
 * Every Material 3 colour role is set from house tokens. Roles left unset
 * fall back to the Material baseline lavender (nav pill, slider track,
 * switch, chip, sheet scrim). That was the e-ink colour defect, and it
 * also leaked into the dark theme. E-ink gets black, white, and two greys
 * only, with a white scrim so no grey wash sits over the page.
 */
private fun fullScheme(
    dark: Boolean, primary: Color, onPrimary: Color, bg: Color, panel: Color,
    bar: Color, line: Color, text: Color, muted: Color, error: Color,
    scrim: Color, outline: Color = line,
): ColorScheme {
    val base = if (dark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = primary, onPrimary = onPrimary,
        primaryContainer = bar, onPrimaryContainer = text,
        inversePrimary = primary,
        secondary = muted, onSecondary = bg,
        secondaryContainer = primary, onSecondaryContainer = onPrimary,
        tertiary = primary, onTertiary = onPrimary,
        tertiaryContainer = bar, onTertiaryContainer = text,
        background = bg, onBackground = text,
        surface = panel, onSurface = text,
        surfaceVariant = bar, onSurfaceVariant = muted,
        surfaceTint = panel,
        inverseSurface = text, inverseOnSurface = bg,
        error = error, onError = bg,
        errorContainer = bar, onErrorContainer = error,
        outline = outline, outlineVariant = line, scrim = scrim,
        surfaceBright = bar, surfaceDim = bg,
        surfaceContainer = panel, surfaceContainerHigh = bar,
        surfaceContainerHighest = bar, surfaceContainerLow = panel,
        surfaceContainerLowest = bg,
    )
}

private fun schemeFor(theme: AppTheme): ColorScheme = when (theme) {
    AppTheme.DARK -> fullScheme(
        dark = true, primary = House.Copper, onPrimary = House.OnCopper,
        bg = House.Bg, panel = House.Panel, bar = House.Bar, line = House.Line,
        text = House.Text, muted = House.Muted, error = House.Danger,
        scrim = Color.Black, outline = House.Outline,
    )
    AppTheme.LIGHT -> fullScheme(
        dark = false, primary = House.LightAccent, onPrimary = Color.White,
        bg = House.LightBg, panel = House.LightPanel, bar = House.LightBg,
        line = House.LightLine, text = House.LightText,
        muted = House.LightMuted, error = House.LightAccent,
        scrim = House.LightText, outline = House.LightMuted,
    )
    AppTheme.SEPIA -> fullScheme(
        dark = false, primary = House.SepiaAccent, onPrimary = Color.White,
        bg = House.SepiaBg, panel = House.SepiaPanel, bar = House.SepiaBg,
        line = House.SepiaLine, text = House.SepiaText,
        muted = House.SepiaMuted, error = House.SepiaAccent,
        scrim = House.SepiaText, outline = House.SepiaMuted,
    )
    // E-ink: pure black on pure white, at most a few greys, no colour meaning.
    AppTheme.EINK -> fullScheme(
        dark = false, primary = Color.Black, onPrimary = Color.White,
        bg = Color.White, panel = Color.White, bar = Color(0xFFE8E8E8),
        line = Color.Black, text = Color.Black, muted = Color(0xFF333333),
        error = Color.Black, scrim = Color.White,
    )
}

// Serif for book and section titles, sans for body and labels.
// All 15 styles are set, so no Material default type leaks in.
private val houseTypography = Typography(
    displayLarge = TextStyle(fontFamily = FontFamily.Serif, fontSize = 57.sp, lineHeight = 64.sp),
    displayMedium = TextStyle(fontFamily = FontFamily.Serif, fontSize = 45.sp, lineHeight = 52.sp),
    displaySmall = TextStyle(fontFamily = FontFamily.Serif, fontSize = 36.sp, lineHeight = 44.sp),
    headlineLarge = TextStyle(fontFamily = FontFamily.Serif, fontSize = 32.sp, lineHeight = 40.sp, fontWeight = FontWeight.SemiBold),
    headlineMedium = TextStyle(fontFamily = FontFamily.Serif, fontSize = 24.sp, lineHeight = 32.sp, fontWeight = FontWeight.SemiBold),
    headlineSmall = TextStyle(fontFamily = FontFamily.Serif, fontSize = 24.sp, lineHeight = 32.sp, fontWeight = FontWeight.SemiBold),
    titleLarge = TextStyle(fontFamily = FontFamily.Serif, fontSize = 20.sp, lineHeight = 28.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontFamily = FontFamily.Serif, fontSize = 16.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold),
    titleSmall = TextStyle(fontFamily = FontFamily.Serif, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 12.sp, lineHeight = 16.sp),
    labelLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium),
    labelMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium),
    labelSmall = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 11.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium),
)

@Composable
fun ZayiTheme(theme: AppTheme, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalEink provides (theme == AppTheme.EINK)) {
        MaterialTheme(
            colorScheme = schemeFor(theme),
            typography = houseTypography,
            // E-ink: square corners and solid borders, no soft shapes.
            // All five shapes: dialogs and sheets use extraLarge,
            // chips and buttons use small. Radius 12, square in e-ink.
            shapes = Shapes(
                extraSmall = RoundedCornerShape(if (theme == AppTheme.EINK) 0.dp else House.Radius),
                small = RoundedCornerShape(if (theme == AppTheme.EINK) 0.dp else House.Radius),
                medium = RoundedCornerShape(if (theme == AppTheme.EINK) 0.dp else House.Radius),
                large = RoundedCornerShape(if (theme == AppTheme.EINK) 0.dp else House.Radius),
                extraLarge = RoundedCornerShape(if (theme == AppTheme.EINK) 0.dp else House.Radius),
            ),
            content = content,
        )
    }
}

/** Reader colours per theme, shared by the reader chrome and Readium prefs. */
data class ReaderColors(val bg: Color, val text: Color, val muted: Color, val accent: Color, val panel: Color, val line: Color)

fun readerColors(
    theme: ReaderTheme,
    background: id.zayi.reader.data.PageBackground =
        id.zayi.reader.data.PageBackground.THEME,
): ReaderColors {
    val base = when (theme) {
        ReaderTheme.DARK -> ReaderColors(House.Bg, House.Text, House.Muted, House.Copper, House.Panel, House.Line)
        ReaderTheme.LIGHT -> ReaderColors(House.LightBg, House.LightText, House.LightMuted, House.LightAccent, House.LightPanel, House.LightLine)
        ReaderTheme.SEPIA -> ReaderColors(House.SepiaBg, House.SepiaText, House.SepiaMuted, House.SepiaAccent, House.SepiaPanel, House.SepiaLine)
        ReaderTheme.EINK -> ReaderColors(Color.White, Color.Black, Color(0xFF333333), Color.Black, Color.White, Color.Black)
    }
    if (theme == ReaderTheme.EINK) return base
    // Custom page backgrounds. Text colour pairs with the background
    // so contrast stays readable in every choice.
    return when (background) {
        id.zayi.reader.data.PageBackground.THEME -> base
        id.zayi.reader.data.PageBackground.PAPER -> base.copy(
            bg = Color(0xFFFAF7F0), text = Color(0xFF22201C),
            muted = Color(0xFF6B665C), panel = Color(0xFFF1EBDD),
            line = Color(0xFFDDD3BE))
        id.zayi.reader.data.PageBackground.CREAM -> base.copy(
            bg = Color(0xFFF5E9D3), text = Color(0xFF3A2E1F),
            muted = Color(0xFF6B5C44), panel = Color(0xFFEDDCBE),
            line = Color(0xFFD9C49A))
        id.zayi.reader.data.PageBackground.SAND -> base.copy(
            bg = Color(0xFFE8DCC8), text = Color(0xFF33302A),
            muted = Color(0xFF625A4C), panel = Color(0xFFDCCDB2),
            line = Color(0xFFC4B294))
        id.zayi.reader.data.PageBackground.SLATE -> base.copy(
            bg = Color(0xFF2B3138), text = Color(0xFFE4E8EC),
            muted = Color(0xFF9AA6B2), panel = Color(0xFF343C45),
            line = Color(0xFF46525E))
        id.zayi.reader.data.PageBackground.BLACK -> base.copy(
            bg = Color.Black, text = Color(0xFFE8E8E8),
            muted = Color(0xFF9A9A9A), panel = Color(0xFF141414),
            line = Color(0xFF2A2A2A))
    }
}

val SerifFamily = FontFamily.Serif
val SansFamily = FontFamily.SansSerif
