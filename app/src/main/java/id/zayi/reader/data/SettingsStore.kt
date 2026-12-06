package id.zayi.reader.data

import android.content.Context
import id.zayi.reader.ui.AppTheme
import id.zayi.reader.ui.ReaderTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Paragraph alignment in the reader. */
enum class ReaderAlignment { LEFT, JUSTIFY, CENTER, RIGHT }

/** Which font the reader uses. CUSTOM needs an imported font file. */
enum class FontChoice { SERIF, SANS, CUSTOM }

/** Automatic day/night theme switching. */
enum class AutoTheme { OFF, SYSTEM, SCHEDULE }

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
)

data class AppSettings(
    val appTheme: AppTheme = AppTheme.DARK,
    val reader: ReaderSettings = ReaderSettings(),
    val wifiOnlyDownloads: Boolean = true,
    val dailyDigest: Boolean = true,
    /** GitHub Releases repo for updates. Fixed in code, never shown. */
    val updatesRepo: String = UPDATE_REPO,
    val lastUpdateCheckMs: Long = 0L,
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
)

class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("zayi_settings", Context.MODE_PRIVATE)
    private val _state = MutableStateFlow(load())
    val state: StateFlow<AppSettings> = _state

    private fun load(): AppSettings {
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
            ),
            wifiOnlyDownloads = prefs.getBoolean("wifi_only", true),
            dailyDigest = prefs.getBoolean("daily_digest", true),
            updatesRepo = UPDATE_REPO,
            lastUpdateCheckMs = prefs.getLong("last_update_check", 0L),
            lastDigestCheckMs = prefs.getLong("last_digest_check", 0L),
            autoTheme = enumOr("auto_theme", AutoTheme.OFF),
            dayStartHour = prefs.getInt("day_start_hour", 7).coerceIn(0, 23),
            nightStartHour = prefs.getInt("night_start_hour", 19).coerceIn(0, 23),
            paceWpm = prefs.getFloat("pace_wpm", 250f).toDouble().coerceIn(60.0, 1200.0),
        )
    }

    private inline fun <reified T : Enum<T>> enumOr(key: String, fallback: T): T =
        try { enumValueOf<T>(prefs.getString(key, fallback.name) ?: fallback.name) }
        catch (e: Exception) { fallback }

    fun update(transform: (AppSettings) -> AppSettings) {
        val next = transform(_state.value)
        _state.value = next
        prefs.edit()
            .putBoolean("eink", next.appTheme == AppTheme.EINK)
            .putString("app_theme", next.appTheme.name)
            .putString("reader_theme", next.reader.theme.name)
            .putFloat("font_scale", next.reader.fontScale.toFloat())
            .putFloat("line_height", next.reader.lineHeight.toFloat())
            .putFloat("page_margins", next.reader.pageMargins.toFloat())
            .putBoolean("serif", next.reader.serif)
            .putBoolean("scroll", next.reader.scroll)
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
            .putBoolean("wifi_only", next.wifiOnlyDownloads)
            .putBoolean("daily_digest", next.dailyDigest)
            .putString("updates_repo", next.updatesRepo)
            .putLong("last_update_check", next.lastUpdateCheckMs)
            .putLong("last_digest_check", next.lastDigestCheckMs)
            .putString("auto_theme", next.autoTheme.name)
            .putInt("day_start_hour", next.dayStartHour)
            .putInt("night_start_hour", next.nightStartHour)
            .putFloat("pace_wpm", next.paceWpm.toFloat())
            .apply()
    }
}

/**
 * True when the day theme applies. Schedule wraps past midnight when the
 * night start is earlier than the day start.
 */
fun isDaytime(hour: Int, dayStartHour: Int, nightStartHour: Int): Boolean =
    if (dayStartHour <= nightStartHour) hour in dayStartHour until nightStartHour
    else hour >= dayStartHour || hour < nightStartHour

/** Plain remaining-time text. Always an estimate, and it says so. */
fun formatRemaining(chapterMinutes: Double?, bookMinutes: Double?): String {
    fun span(minutes: Double): String = when {
        minutes < 1.0 -> "under 1 min"
        minutes < 60.0 -> "${minutes.toInt().coerceAtLeast(1)} min"
        minutes >= 600.0 ->
            // Long books: whole hours only. "180 h 9 min" is false
            // precision for an estimate.
            "${kotlin.math.round(minutes / 60).toInt()} hours"
        else -> {
            val h = (minutes / 60).toInt()
            val m = (minutes % 60).toInt()
            if (m == 0) "$h h" else "$h h $m min"
        }
    }
    val chapter = chapterMinutes?.let { "about ${span(it)} left in chapter" }
    val book = bookMinutes?.let { "about ${span(it)} left in book" }
    return listOfNotNull(chapter, book).joinToString(" · ")
}
