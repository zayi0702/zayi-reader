package id.zayi.reader.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.LocalOverscrollConfiguration
import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.foundation.gestures.ScrollableDefaults
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.gestures.ScrollScope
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
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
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
    // Shape scale (premium pass 2026-12-18): one radius for
    // everything read generic. Chips stay tight, buttons and
    // rows open up, sheets get the largest curve. E-ink square.
    val RadiusButton = 14.dp
    val RadiusCard = 16.dp
    val RadiusSheet = 24.dp
    // Boxed rows and buttons never touch (Zen screenshot,
    // 2026-12-07: drawer button boxes stuck to each other).
    // The gap between two boxes is 8-12dp, everywhere: drawer,
    // settings, detail, sheets, menus, cards. One segmented
    // control is one box, so its inner segments keep 4dp.
    val BoxGap = 8.dp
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
//
// One type rhythm for every text screen (Zen, 2026-12-07):
// line height is a fixed ratio of size (body 1.5, titles about
// 1.4), font padding is off, and the first and last line are
// trimmed. A spacer between two texts is then the real gap on
// screen, the same on Detail, recap, glossary, and Settings.
// Before this, each Text carried its own extra top and bottom
// padding, so stacked lines looked uneven from screen to
// screen even with the same spacer values.
private fun houseStyle(
    family: FontFamily, size: Int, lineHeight: Int,
    weight: FontWeight = FontWeight.Normal,
    letterSpacing: Double = 0.0,
) = TextStyle(
    fontFamily = family, fontSize = size.sp,
    lineHeight = lineHeight.sp, fontWeight = weight,
    letterSpacing = letterSpacing.sp,
    platformStyle = PlatformTextStyle(includeFontPadding = false),
    lineHeightStyle = LineHeightStyle(
        alignment = LineHeightStyle.Alignment.Center,
        trim = LineHeightStyle.Trim.Both,
    ),
)

private val houseTypography = Typography(
    displayLarge = houseStyle(FontFamily.Serif, 57, 64),
    displayMedium = houseStyle(FontFamily.Serif, 45, 52),
    displaySmall = houseStyle(FontFamily.Serif, 36, 44),
    headlineLarge = houseStyle(FontFamily.Serif, 32, 40, FontWeight.SemiBold),
    headlineMedium = houseStyle(FontFamily.Serif, 28, 34, FontWeight.SemiBold, -0.3),
    headlineSmall = houseStyle(FontFamily.Serif, 24, 32, FontWeight.SemiBold),
    titleLarge = houseStyle(FontFamily.Serif, 22, 28, FontWeight.SemiBold, -0.2),
    titleMedium = houseStyle(FontFamily.Serif, 16, 24, FontWeight.SemiBold),
    titleSmall = houseStyle(FontFamily.Serif, 14, 20, FontWeight.SemiBold),
    bodyLarge = houseStyle(FontFamily.SansSerif, 16, 24),
    bodyMedium = houseStyle(FontFamily.SansSerif, 14, 20),
    bodySmall = houseStyle(FontFamily.SansSerif, 12, 16),
    labelLarge = houseStyle(FontFamily.SansSerif, 15, 20, FontWeight.SemiBold, 0.1),
    labelMedium = houseStyle(FontFamily.SansSerif, 12, 16, FontWeight.Medium),
    labelSmall = houseStyle(FontFamily.SansSerif, 11, 16, FontWeight.Medium),
)

/**
 * Fling with no momentum. On e-ink a flick must not keep the
 * list moving on its own: the drag moves the list, then it
 * stops where the finger leaves it. Smooth scrolling ghosts.
 */
object NoMomentumFling : FlingBehavior {
    override suspend fun ScrollScope.performFling(
        initialVelocity: Float,
    ): Float = 0f
}

/** No-momentum fling in e-ink mode, the system fling otherwise. */
@Composable
fun einkFlingBehavior(): FlingBehavior =
    if (LocalEink.current) NoMomentumFling
    else ScrollableDefaults.flingBehavior()

/** Press indication that draws nothing. E-ink has no ripple. */
private object NoIndication : IndicationNodeFactory {
    override fun create(
        interactionSource: InteractionSource,
    ): androidx.compose.ui.node.DelegatableNode =
        object : androidx.compose.ui.Modifier.Node(),
            androidx.compose.ui.node.DrawModifierNode {
            override fun androidx.compose.ui.graphics.drawscope
                .ContentDrawScope.draw() {
                drawContent()
            }
        }

    override fun equals(other: Any?): Boolean = other === this
    override fun hashCode(): Int = System.identityHashCode(this)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ZayiTheme(theme: AppTheme, content: @Composable () -> Unit) {
    val eink = theme == AppTheme.EINK
    CompositionLocalProvider(
        LocalEink provides eink,
        // E-ink: no ripple wash and no overscroll glow anywhere.
        // Both are animation, and both ghost. Press feedback is
        // the state change itself, in one frame.
        LocalIndication provides
            if (eink) NoIndication else LocalIndication.current,
        LocalOverscrollConfiguration provides
            if (eink) null else LocalOverscrollConfiguration.current,
    ) {
        MaterialTheme(
            colorScheme = schemeFor(theme),
            // E-ink captions never go under 12sp (design skill).
            typography = if (eink) houseTypography.copy(
                labelSmall = houseStyle(
                    FontFamily.SansSerif, 12, 16, FontWeight.Medium),
            ) else houseTypography,
            // E-ink: square corners and solid borders, no soft shapes.
            // All five shapes: dialogs and sheets use extraLarge,
            // chips and buttons use small. Radius 12, square in e-ink.
            shapes = Shapes(
                extraSmall = RoundedCornerShape(if (eink) 0.dp else 6.dp),
                small = RoundedCornerShape(if (eink) 0.dp else 10.dp),
                medium = RoundedCornerShape(if (eink) 0.dp else House.RadiusButton),
                large = RoundedCornerShape(if (eink) 0.dp else House.RadiusCard),
                extraLarge = RoundedCornerShape(if (eink) 0.dp else House.RadiusSheet),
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
