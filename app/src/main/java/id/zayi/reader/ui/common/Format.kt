package id.zayi.reader.ui.common

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

/** Plain facts, plain words. "1,240 chapters", "8.4 MB", "Updated 2 days ago". */

fun formatChapters(chapters: Long): String =
    if (chapters <= 0) "Chapters unknown" else "%,d chapters".format(chapters)

fun formatSize(bytes: Long): String = when {
    bytes <= 0 -> "Size unknown"
    bytes < 1024 -> "$bytes B"
    bytes < 1024 * 1024 -> "%.0f KB".format(bytes / 1024.0)
    bytes < 1024L * 1024 * 1024 -> "%.1f MB".format(bytes / (1024.0 * 1024))
    else -> "%.2f GB".format(bytes / (1024.0 * 1024 * 1024))
}

fun formatPercent(percent: Double?): String =
    if (percent == null) "" else "${(percent.coerceIn(0.0, 1.0) * 100).toInt()}% read"

fun statusLabel(status: String): String = when (status.lowercase()) {
    "ongoing" -> "Ongoing"
    "completed", "complete" -> "Completed"
    else -> "Status unknown"
}

/** Accepts ISO-8601, epoch seconds, or epoch milliseconds. */
fun parseDateMs(value: String?): Long? {
    if (value.isNullOrBlank()) return null
    value.toLongOrNull()?.let { return if (it < 10_000_000_000L) it * 1000 else it }
    val patterns = listOf(
        "yyyy-MM-dd'T'HH:mm:ss.SSSXXX", "yyyy-MM-dd'T'HH:mm:ssXXX",
        "yyyy-MM-dd'T'HH:mm:ss'Z'", "yyyy-MM-dd HH:mm:ss", "yyyy-MM-dd",
    )
    for (pattern in patterns) {
        try {
            return SimpleDateFormat(pattern, Locale.US).parse(value)?.time
        } catch (e: Exception) { /* try the next shape */ }
    }
    return null
}

fun formatUpdated(value: String?): String {
    val ms = parseDateMs(value) ?: return ""
    val diffDays = (System.currentTimeMillis() - ms) / 86_400_000L
    return when {
        diffDays < 0 -> "Updated " + SimpleDateFormat("d MMM yyyy", Locale.US).format(Date(ms))
        diffDays == 0L -> "Updated today"
        diffDays == 1L -> "Updated yesterday"
        diffDays < 30 -> "Updated $diffDays days ago"
        else -> "Updated " + SimpleDateFormat("d MMM yyyy", Locale.US).format(Date(ms))
    }
}

/** True when the book gained chapters in the last 7 days (New badge). */
fun isRecent(value: String?): Boolean {
    val ms = parseDateMs(value) ?: return false
    return abs(System.currentTimeMillis() - ms) < 7L * 86_400_000L &&
        ms <= System.currentTimeMillis()
}
