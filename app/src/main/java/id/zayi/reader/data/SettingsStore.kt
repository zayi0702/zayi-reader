package id.zayi.reader.data

import android.content.Context
import id.zayi.reader.ui.AppTheme
import id.zayi.reader.ui.ReaderTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import android.os.Handler
import android.os.Looper

/** Paragraph alignment in the reader. */
enum class ReaderAlignment { LEFT, JUSTIFY, CENTER, RIGHT }

/** Which font the reader uses. CUSTOM needs an imported font file. */
enum class FontChoice { SERIF, SANS, CUSTOM }

/** Automatic day/night theme switching. */
enum class AutoTheme { OFF, SYSTEM, SCHEDULE }

/** Home row arrows: follow input, always show, or never show. */
enum class RowArrowsMode { AUTO, ALWAYS, NEVER }

/** What a tap zone does. Remappable in the reader Text settings. */
enum class TapAction { BACK, FORWARD, BARS, OFF }

/** Page background choices beyond the four themes. */
enum class PageBackground { THEME, PAPER, CREAM, SAND, SLATE, BLACK }

/** Columns: one page, or two pages side by side on a tablet. */
enum class PageColumns { AUTO, ONE, TWO }

/** Reader and app settings. Plain preferences; no secrets here. */
/** Where app updates come from. Machinery, not a user setting. */
const val UPDATE_REPO = "zayi0702/zayi-reader"

data class ReaderSettings(
    val theme: ReaderTheme = ReaderTheme.DARK,
    /** Font size as a Readium scale. 1.19 is about 19px on a 16px base. */
    val fontScale: Double = 1.19,
    val lineHeight: Double = 1.5,
    /** Page margin factor, 0.5 to 2.0. */
    val pageMargins: Double = 1.0,
    val serif: Boolean = true,
    val scroll: Boolean = false,
    /** Side taps turn pages in scroll mode. Off: swipe only (Zen, 2026-12-18). */
    val scrollSideTapTurn: Boolean = false,
    val volumeKeys: Boolean = true,
    // V1.x display depth (Moon+ adopt list, 2026-12-07).
    /** Vertical space between paragraphs, in em. 0 is tight. */
    val paragraphSpacing: Double = 0.6,
    /** First-line indent, in em. 0 is no indent. */
    val paragraphIndent: Double = 1.0,
    val alignment: ReaderAlignment = ReaderAlignment.LEFT,
    val fontChoice: FontChoice = FontChoice.SERIF,
    /** Display name of the imported font, empty when none. */
    val customFontName: String = "",
    /** File name inside the app-private fonts folder, empty when none. */
    val customFontFile: String = "",
    /** Reader brightness 0.05 to 1.0. -1 means follow the system. */
    val brightness: Float = -1f,
    /** Slide on the left edge for brightness, right edge for font size. */
    val edgeSlide: Boolean = true,
    /** Warm blue-light filter overlay. Never applied in e-ink mode. */
    val blueLight: Boolean = false,
    /** Filter strength, 0 to 1. */
    val blueLightOpacity: Float = 0.35f,
    /** Keep the last line of a page visible as context after a turn. */
    val keepOneLine: Boolean = true,
    /** Show remaining time in chapter and book in the reader chrome. */
    val showRemainingTime: Boolean = true,
    /** Tap zone actions: left, centre, right. */
    val tapLeft: TapAction = TapAction.BACK,
    val tapCentre: TapAction = TapAction.BARS,
    val tapRight: TapAction = TapAction.FORWARD,
    /** Centre bars need a double tap, so one accidental tap does nothing. */
    val doubleTapCentreBars: Boolean = true,
    /**
     * E-ink tap zones: left 25% back, middle shows or hides
     * the bars, right 45% forward. The middle must include
     * the centre of the page, or a centre double tap can
     * never reach reading mode (Zen, 2026-12-11).
     */
    val einkZones: Boolean = false,
    /**
     * Clear ghosting with a full black-white flash every N page
     * turns in e-ink colours. 0 is off. Default 6, the design
     * skill interval. The flash is expected; do not hide it.
     */
    val einkRefreshEvery: Int = 6,
    val background: PageBackground = PageBackground.THEME,
    val columns: PageColumns = PageColumns.AUTO,
    /** Reading ruler: a guide band you drag down the page. */
    val ruler: Boolean = false,
    /** Ruler position, 0 top to 1 bottom. */
    val rulerPos: Float = 0.4f,
    /** Auto page turn every N seconds. 0 is off. */
    val autoTurnSeconds: Int = 0,
    /** Warm filter on a schedule, evening to morning. */
    val warmSchedule: Boolean = false,
    val warmStartHour: Int = 20,
    val warmEndHour: Int = 6,
    /** Read-aloud speed and pitch, 0.5 to 2.0. */
    val ttsRate: Float = 1.0f,
    val ttsPitch: Float = 1.0f,
    /** Read-aloud sleep timer in minutes. 0 is off. */
    val ttsSleepMinutes: Int = 0,
    /** Saved personal preset. Font scale 0 means none saved yet. */
    val presetFontScale: Double = 0.0,
    val presetLineHeight: Double = 1.5,
    val presetMargins: Double = 1.0,
    val presetSpacing: Double = 0.6,
    val presetIndent: Double = 1.0,
    val presetAlignment: ReaderAlignment = ReaderAlignment.LEFT,
    val presetBackground: PageBackground = PageBackground.THEME,
)

data class AppSettings(
    val appTheme: AppTheme = AppTheme.DARK,
    val reader: ReaderSettings = ReaderSettings(),
    val wifiOnlyDownloads: Boolean = true,
    val dailyDigest: Boolean = true,
    /** Cover rating and New badges. On is the current look. */
    val showCoverBadges: Boolean = true,
    /** Row arrows follow the input unless changed in Settings. */
    val rowArrowsMode: RowArrowsMode = RowArrowsMode.AUTO,
    /** Browse loads the next page while scrolling. */
    val autoLoadMore: Boolean = true,
    /** Floating button that reopens the book read last. */
    val showContinueButton: Boolean = true,
    /** GitHub Releases repo for updates. Fixed in code, never shown. */
    val updatesRepo: String = UPDATE_REPO,
    val lastUpdateCheckMs: Long = 0L,
    /** Newer release found by a quiet check. Empty when none is known. */
    val availableUpdateVersion: String = "",
    val lastDigestCheckMs: Long = 0L,
    /** Auto day/night switch. E-ink mode always wins over this. */
    val autoTheme: AutoTheme = AutoTheme.OFF,
    /** Hour the day theme starts in schedule mode, 0 to 23. */
    val dayStartHour: Int = 7,
    /** Hour the night theme starts in schedule mode, 0 to 23. */
    val nightStartHour: Int = 19,
    /** Measured reading pace, words per minute. Starts at a plain guess
     *  and moves toward the real pace as reading sessions are measured. */
    val paceWpm: Double = 250.0,
    /** Show reading stats in Library. Toggle, never removed. */
    val showStats: Boolean = true,
    /** The one-time e-ink colours prompt was answered. Never ask again. */
    val einkPromptAnswered: Boolean = false,
)

class SettingsStore(context: Context) {
    private val writeHandler = Handler(Looper.getMainLooper())
    private var pendingWrite: Runnable? = null
    private val prefs = context.getSharedPreferences("zayi_settings", Context.MODE_PRIVATE)
    private val _state = MutableStateFlow(load())
    val state: StateFlow<AppSettings> = _state

    private fun load(): AppSettings {
        // First run on an e-ink reader starts in the e-ink theme:
        // white home, black text. A saved theme always wins, so an
        // existing user's choice is never touched. The choice is
        // written at once, so a later manual change is what stays.
        val themeSaved = prefs.contains("app_theme") || prefs.contains("eink")
        if (!themeSaved && isEinkDevice()) {
            prefs.edit()
                .putBoolean("eink", true)
                .putString("app_theme", AppTheme.EINK.name)
                .putString("reader_theme", ReaderTheme.EINK.name)
                .putBoolean("eink_zones", true)
                .putBoolean("eink_prompt_answered", true)
                .apply()
        }
        val eink = prefs.getBoolean("eink", false)
        val serif = prefs.getBoolean("serif", true)
        return AppSettings(
            appTheme = if (eink) AppTheme.EINK else enumOr("app_theme", AppTheme.DARK),
            reader = ReaderSettings(
                theme = if (eink) ReaderTheme.EINK else enumOr("reader_theme", ReaderTheme.DARK),
                fontScale = prefs.getFloat("font_scale", 1.19f).toDouble(),
                lineHeight = prefs.getFloat("line_height", 1.5f).toDouble(),
                pageMargins = prefs.getFloat("page_margins", 1.0f).toDouble(),
                serif = serif,
                scroll = prefs.getBoolean("scroll", false),
                scrollSideTapTurn = prefs.getBoolean("scroll_side_tap_turn", false),
                volumeKeys = prefs.getBoolean("volume_keys", true),
                paragraphSpacing = prefs.getFloat("paragraph_spacing", 0.6f).toDouble(),
                paragraphIndent = prefs.getFloat("paragraph_indent", 1.0f).toDouble(),
                alignment = enumOr("alignment", ReaderAlignment.LEFT),
                fontChoice = enumOr(
                    "font_choice",
                    if (serif) FontChoice.SERIF else FontChoice.SANS,
                ),
                customFontName = prefs.getString("custom_font_name", "") ?: "",
                customFontFile = prefs.getString("custom_font_file", "") ?: "",
                brightness = prefs.getFloat("brightness", -1f),
                edgeSlide = prefs.getBoolean("edge_slide", true),
                blueLight = prefs.getBoolean("blue_light", false),
                blueLightOpacity = prefs.getFloat("blue_light_opacity", 0.35f),
                keepOneLine = prefs.getBoolean("keep_one_line", true),
                showRemainingTime = prefs.getBoolean("show_remaining", true),
                tapLeft = enumOr("tap_left", TapAction.BACK),
                tapCentre = enumOr("tap_centre", TapAction.BARS),
                tapRight = enumOr("tap_right", TapAction.FORWARD),
                doubleTapCentreBars = prefs.getBoolean("double_tap_centre_bars", true),
                einkZones = prefs.getBoolean("eink_zones", false),
                einkRefreshEvery = prefs.getInt("eink_refresh_every", 6)
                    .coerceIn(0, 50),
                background = enumOr("page_background", PageBackground.THEME),
                columns = enumOr("page_columns", PageColumns.AUTO),
                ruler = prefs.getBoolean("ruler", false),
                rulerPos = prefs.getFloat("ruler_pos", 0.4f),
                autoTurnSeconds = prefs.getInt("auto_turn_seconds", 0),
                warmSchedule = prefs.getBoolean("warm_schedule", false),
                warmStartHour = prefs.getInt("warm_start_hour", 20).coerceIn(0, 23),
                warmEndHour = prefs.getInt("warm_end_hour", 6).coerceIn(0, 23),
                ttsRate = prefs.getFloat("tts_rate", 1.0f),
                ttsPitch = prefs.getFloat("tts_pitch", 1.0f),
                ttsSleepMinutes = prefs.getInt("tts_sleep_minutes", 0),
                presetFontScale = prefs.getFloat("preset_font_scale", 0f).toDouble(),
                presetLineHeight = prefs.getFloat("preset_line_height", 1.5f).toDouble(),
                presetMargins = prefs.getFloat("preset_margins", 1.0f).toDouble(),
                presetSpacing = prefs.getFloat("preset_spacing", 0.6f).toDouble(),
                presetIndent = prefs.getFloat("preset_indent", 1.0f).toDouble(),
                presetAlignment = enumOr("preset_alignment", ReaderAlignment.LEFT),
                presetBackground = enumOr("preset_background", PageBackground.THEME),
            ),
            wifiOnlyDownloads = prefs.getBoolean("wifi_only", true),
            dailyDigest = prefs.getBoolean("daily_digest", true),
            showCoverBadges = prefs.getBoolean("show_cover_badges", true),
            rowArrowsMode = enumOr("row_arrows_mode", RowArrowsMode.AUTO),
            autoLoadMore = prefs.getBoolean("auto_load_more", true),
            showContinueButton = prefs.getBoolean("show_continue_button", true),
            updatesRepo = UPDATE_REPO,
            lastUpdateCheckMs = prefs.getLong("last_update_check", 0L),
            availableUpdateVersion =
                prefs.getString("available_update_version", "") ?: "",
            lastDigestCheckMs = prefs.getLong("last_digest_check", 0L),
            autoTheme = enumOr("auto_theme", AutoTheme.OFF),
            dayStartHour = prefs.getInt("day_start_hour", 7).coerceIn(0, 23),
            nightStartHour = prefs.getInt("night_start_hour", 19).coerceIn(0, 23),
            paceWpm = prefs.getFloat("pace_wpm", 250f).toDouble().coerceIn(60.0, 1200.0),
            showStats = prefs.getBoolean("show_stats", true),
            einkPromptAnswered = prefs.getBoolean("eink_prompt_answered", false),
        )
    }

    private inline fun <reified T : Enum<T>> enumOr(key: String, fallback: T): T =
        try { enumValueOf<T>(prefs.getString(key, fallback.name) ?: fallback.name) }
        catch (e: Exception) { fallback }

    fun update(transform: (AppSettings) -> AppSettings) {
        val next = transform(_state.value)
        _state.value = next
        // Sliders fire many times a second. State moves at
        // once for live preview; the disk write coalesces.
        pendingWrite?.let { writeHandler.removeCallbacks(it) }
        val write = Runnable { writeNow(next) }
        pendingWrite = write
        writeHandler.postDelayed(write, SETTINGS_WRITE_DELAY_MS)
    }

    /** Write any coalesced change now (slider released, app pausing). */
    fun flush() {
        pendingWrite?.let { writeHandler.removeCallbacks(it) }
        pendingWrite = null
        writeNow(_state.value)
    }

    private fun writeNow(next: AppSettings) {
        prefs.edit()
            .putBoolean("eink", next.appTheme == AppTheme.EINK)
            .putString("app_theme", next.appTheme.name)
            .putString("reader_theme", next.reader.theme.name)
            .putFloat("font_scale", next.reader.fontScale.toFloat())
            .putFloat("line_height", next.reader.lineHeight.toFloat())
            .putFloat("page_margins", next.reader.pageMargins.toFloat())
            .putBoolean("serif", next.reader.serif)
            .putBoolean("scroll", next.reader.scroll)
            .putBoolean("scroll_side_tap_turn", next.reader.scrollSideTapTurn)
            .putBoolean("volume_keys", next.reader.volumeKeys)
            .putFloat("paragraph_spacing", next.reader.paragraphSpacing.toFloat())
            .putFloat("paragraph_indent", next.reader.paragraphIndent.toFloat())
            .putString("alignment", next.reader.alignment.name)
            .putString("font_choice", next.reader.fontChoice.name)
            .putString("custom_font_name", next.reader.customFontName)
            .putString("custom_font_file", next.reader.customFontFile)
            .putFloat("brightness", next.reader.brightness)
            .putBoolean("edge_slide", next.reader.edgeSlide)
            .putBoolean("blue_light", next.reader.blueLight)
            .putFloat("blue_light_opacity", next.reader.blueLightOpacity)
            .putBoolean("keep_one_line", next.reader.keepOneLine)
            .putBoolean("show_remaining", next.reader.showRemainingTime)
            .putString("tap_left", next.reader.tapLeft.name)
            .putString("tap_centre", next.reader.tapCentre.name)
            .putString("tap_right", next.reader.tapRight.name)
            .putBoolean("double_tap_centre_bars", next.reader.doubleTapCentreBars)
            .putBoolean("eink_zones", next.reader.einkZones)
            .putInt("eink_refresh_every", next.reader.einkRefreshEvery)
            .putString("page_background", next.reader.background.name)
            .putString("page_columns", next.reader.columns.name)
            .putBoolean("ruler", next.reader.ruler)
            .putFloat("ruler_pos", next.reader.rulerPos)
            .putInt("auto_turn_seconds", next.reader.autoTurnSeconds)
            .putBoolean("warm_schedule", next.reader.warmSchedule)
            .putInt("warm_start_hour", next.reader.warmStartHour)
            .putInt("warm_end_hour", next.reader.warmEndHour)
            .putFloat("tts_rate", next.reader.ttsRate)
            .putFloat("tts_pitch", next.reader.ttsPitch)
            .putInt("tts_sleep_minutes", next.reader.ttsSleepMinutes)
            .putFloat("preset_font_scale", next.reader.presetFontScale.toFloat())
            .putFloat("preset_line_height", next.reader.presetLineHeight.toFloat())
            .putFloat("preset_margins", next.reader.presetMargins.toFloat())
            .putFloat("preset_spacing", next.reader.presetSpacing.toFloat())
            .putFloat("preset_indent", next.reader.presetIndent.toFloat())
            .putString("preset_alignment", next.reader.presetAlignment.name)
            .putString("preset_background", next.reader.presetBackground.name)
            .putBoolean("wifi_only", next.wifiOnlyDownloads)
            .putBoolean("daily_digest", next.dailyDigest)
            .putBoolean("show_cover_badges", next.showCoverBadges)
            .putString("row_arrows_mode", next.rowArrowsMode.name)
            .putBoolean("auto_load_more", next.autoLoadMore)
            .putBoolean("show_continue_button", next.showContinueButton)
            .putString("updates_repo", next.updatesRepo)
            .putLong("last_update_check", next.lastUpdateCheckMs)
            .putString("available_update_version", next.availableUpdateVersion)
            .putLong("last_digest_check", next.lastDigestCheckMs)
            .putString("auto_theme", next.autoTheme.name)
            .putInt("day_start_hour", next.dayStartHour)
            .putInt("night_start_hour", next.nightStartHour)
            .putFloat("pace_wpm", next.paceWpm.toFloat())
            .putBoolean("show_stats", next.showStats)
            .putBoolean("eink_prompt_answered", next.einkPromptAnswered)
            .apply()
    }
}

/** Disk-write delay that coalesces slider drags. */
const val SETTINGS_WRITE_DELAY_MS = 400L

/**
 * The reader settings that actually apply. E-ink colours force
 * paged reading (never smooth scroll) and the large forward tap
 * zone, whatever was saved for colour themes. The saved choices
 * are kept, so leaving e-ink colours restores them.
 */
fun ReaderSettings.forEink(): ReaderSettings =
    if (theme == ReaderTheme.EINK) copy(
        scroll = false, einkZones = true,
        // Full page (Zen screenshot 2026-12-23): no strip
        // band, narrow margins, tight spacing. Saved colour
        // choices return when e-ink colours end.
        keepOneLine = false,
        columns = PageColumns.ONE,
        pageMargins = minOf(pageMargins, 0.5),
        paragraphSpacing = minOf(paragraphSpacing, 0.35),
        lineHeight = minOf(lineHeight, 1.4),
    ) else this

/** One page tap: what it does, and whether it hit the centre zone. */
data class TapZone(val action: TapAction, val centre: Boolean)

/**
 * Which tap zone [xFraction] (0 left edge, 1 right edge) falls
 * in. E-ink zones keep the centre of the page in the bars zone:
 * left 25% back, right 45% forward, everything between is the
 * centre. The old e-ink forward zone started at 40%, so the
 * middle of the page turned pages and a centre double tap
 * could never show or hide the bars (Zen, 2026-12-11).
 */
fun tapZone(xFraction: Float, settings: ReaderSettings): TapZone =
    if (settings.scroll && !settings.scrollSideTapTurn) when {
        // Scroll mode: side taps do nothing, swipe scrolls.
        // Centre still reaches the bars (Zen, 2026-12-18:
        // left/right taps kept turning pages while scrolling).
        xFraction < 0.25f -> TapZone(TapAction.OFF, centre = false)
        xFraction > 0.75f -> TapZone(TapAction.OFF, centre = false)
        else -> TapZone(settings.tapCentre, centre = true)
    } else if (settings.einkZones) when {
        xFraction < 0.25f -> TapZone(TapAction.BACK, centre = false)
        xFraction > 0.55f -> TapZone(TapAction.FORWARD, centre = false)
        else -> TapZone(TapAction.BARS, centre = true)
    } else when {
        xFraction < 0.25f -> TapZone(settings.tapLeft, centre = false)
        xFraction > 0.75f -> TapZone(settings.tapRight, centre = false)
        else -> TapZone(settings.tapCentre, centre = true)
    }

/**
 * How long the second centre tap may take and still count as a
 * double tap. E-ink panels report touches slowly, so the
 * colour window is too short there.
 */
fun doubleTapWindowMs(eink: Boolean): Long = if (eink) 900L else 400L

/**
 * Chapter to jump to when a page turn did not move the
 * locator at all (Zen, 2026-12-25: right tap stuck at
 * the end of Chapter 36, chapter list worked). Forward
 * at the chapter end goes to the next chapter; back at
 * the chapter start goes to the previous chapter. A
 * stuck turn in mid-chapter returns null: the visible
 * chapter buttons are the recovery there, never a
 * silent skip over unread pages.
 */
fun stuckTurnChapterJump(
    forward: Boolean,
    beforeChapter: Long,
    beforePosition: Double,
    afterChapter: Long,
    afterPosition: Double,
    chapterCount: Int,
): Long? {
    if (beforeChapter != afterChapter ||
        kotlin.math.abs(beforePosition - afterPosition) > 0.0001
    ) return null
    return if (forward) {
        if (beforePosition >= 0.80 &&
            beforeChapter + 1 < chapterCount
        ) beforeChapter + 1 else null
    } else {
        if (beforePosition <= 0.05 && beforeChapter > 0) {
            beforeChapter - 1
        } else null
    }
}

/** True when a centre tap at [nowMs] completes a double tap. */
fun isDoubleTap(lastTapMs: Long, nowMs: Long, eink: Boolean): Boolean =
    lastTapMs > 0L && nowMs - lastTapMs in 1..doubleTapWindowMs(eink)

/**
 * True when reader preferences must be sent to Readium again
 * because the chapter changed. The next chapter page is
 * preloaded with the layout from before, so a scroll-mode
 * toggle only changed the chapter on screen and the next
 * chapter came back as pages (Zen, 2026-12-18). Re-sending
 * on every chapter change keeps scroll mode until the
 * reader turns it off. Same chapter: no resend, scrolling
 * inside a chapter must not reflow under the reader.
 */
fun shouldReapplyReaderPreferences(
    lastChapter: Long?, chapter: Long,
): Boolean = lastChapter != null && lastChapter != chapter

/**
 * Layout-only key for Readium preferences (Zen page
 * shake, 2026-12-23). Brightness, warm filter, ruler
 * position, tap zones and timers are not page layout.
 * Sending preferences for those reflowed the WebView
 * under the reader, so the page shook on edge slides
 * and ruler drags. Only fields Readium lays out with
 * belong here.
 */
fun readerLayoutKey(settings: ReaderSettings): List<Any?> = listOf(
    settings.theme, settings.fontScale, settings.lineHeight,
    settings.pageMargins, settings.scroll,
    settings.paragraphSpacing, settings.paragraphIndent,
    settings.alignment, settings.fontChoice,
    settings.customFontFile, settings.background,
    settings.columns,
)

/** True when a ghosting full refresh is due after [turns] turns. */
fun fullRefreshDue(turns: Int, every: Int): Boolean =
    every > 0 && turns >= every

/**
 * True when the day theme applies. Schedule wraps past midnight when the
 * night start is earlier than the day start.
 */
fun isDaytime(hour: Int, dayStartHour: Int, nightStartHour: Int): Boolean =
    if (dayStartHour <= nightStartHour) hour in dayStartHour until nightStartHour
    else hour >= dayStartHour || hour < nightStartHour

/** Short remaining-time text. Fits one footer line. */
fun formatRemaining(chapterMinutes: Double?, bookMinutes: Double?): String {
    fun span(minutes: Double): String = when {
        minutes < 1.0 -> "under 1 min"
        minutes < 60.0 -> "${minutes.toInt().coerceAtLeast(1)} min"
        minutes >= 600.0 ->
            // Long books: whole hours only. "180 h 9 min" is false
            // precision for an estimate.
            "${kotlin.math.round(minutes / 60).toInt()} h"
        else -> {
            val h = (minutes / 60).toInt()
            val m = (minutes % 60).toInt()
            if (m == 0) "$h h" else "$h h $m min"
        }
    }
    val chapter = chapterMinutes?.let { "${span(it)} in chapter" }
    val book = bookMinutes?.let { "${span(it)} in book" }
    return listOfNotNull(chapter, book).joinToString(" · ")
}

/** True when the warm filter schedule is active at [hour]. Wraps midnight. */
fun warmActive(hour: Int, startHour: Int, endHour: Int): Boolean =
    if (startHour <= endHour) hour in startHour until endHour
    else hour >= startHour || hour < endHour

/**
 * Top/bottom edge taps toggle the bars in colour themes.
 * E-ink: never. A right tap near an edge must turn the
 * page, not open bars (Zen, 2026-12-23). Centre double
 * tap is the e-ink way to the bars.
 */
fun edgeTapTogglesBars(
    yFraction: Float, eink: Boolean,
    xFraction: Float = 0.5f,
): Boolean =
    !eink && xFraction in 0.25f..0.75f &&
        (yFraction < 1f / 8f || yFraction > 7f / 8f)

/** Battery label for accessibility. Word plus percent. */
fun batteryLabel(percent: Int, charging: Boolean = false): String =
    if (percent in 0..100)
        "Battery $percent%" + if (charging) ", charging" else ""
    else ""

/** Percent text drawn inside the battery icon. */
fun batteryIconText(percent: Int): String =
    if (percent in 0..100) "$percent%" else ""

/** Battery fill fraction, clamped. Bad readings hide. */
fun batteryFillFraction(percent: Int): Float =
    if (percent in 0..100) percent / 100f else 0f
