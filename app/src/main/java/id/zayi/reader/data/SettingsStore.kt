package id.zayi.reader.data

import android.content.Context
import id.zayi.reader.ui.AppTheme
import id.zayi.reader.ui.ReaderTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Reader and app settings. Plain preferences; no secrets here. */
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
)

data class AppSettings(
    val appTheme: AppTheme = AppTheme.DARK,
    val reader: ReaderSettings = ReaderSettings(),
    val wifiOnlyDownloads: Boolean = true,
    val dailyDigest: Boolean = true,
    /** "owner/repo" for GitHub Releases updates. Empty means not set yet. */
    val updatesRepo: String = "",
    val lastUpdateCheckMs: Long = 0L,
    val lastDigestCheckMs: Long = 0L,
)

class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("zayi_settings", Context.MODE_PRIVATE)
    private val _state = MutableStateFlow(load())
    val state: StateFlow<AppSettings> = _state

    private fun load(): AppSettings {
        val eink = prefs.getBoolean("eink", false)
        return AppSettings(
            appTheme = if (eink) AppTheme.EINK else enumOr("app_theme", AppTheme.DARK),
            reader = ReaderSettings(
                theme = if (eink) ReaderTheme.EINK else enumOr("reader_theme", ReaderTheme.DARK),
                fontScale = prefs.getFloat("font_scale", 1.19f).toDouble(),
                lineHeight = prefs.getFloat("line_height", 1.5f).toDouble(),
                pageMargins = prefs.getFloat("page_margins", 1.0f).toDouble(),
                serif = prefs.getBoolean("serif", true),
                scroll = prefs.getBoolean("scroll", false),
                volumeKeys = prefs.getBoolean("volume_keys", true),
            ),
            wifiOnlyDownloads = prefs.getBoolean("wifi_only", true),
            dailyDigest = prefs.getBoolean("daily_digest", true),
            updatesRepo = prefs.getString("updates_repo", "") ?: "",
            lastUpdateCheckMs = prefs.getLong("last_update_check", 0L),
            lastDigestCheckMs = prefs.getLong("last_digest_check", 0L),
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
            .putBoolean("wifi_only", next.wifiOnlyDownloads)
            .putBoolean("daily_digest", next.dailyDigest)
            .putString("updates_repo", next.updatesRepo)
            .putLong("last_update_check", next.lastUpdateCheckMs)
            .putLong("last_digest_check", next.lastDigestCheckMs)
            .apply()
    }
}
