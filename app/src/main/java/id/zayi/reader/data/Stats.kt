package id.zayi.reader.data

import id.zayi.reader.data.db.SessionEntity
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.ceil

/**
 * Reading statistics from local sessions. Gentle by design: a streak
 * is shown kindly, a missed day is never punished (design section 11).
 */
data class ReadingStats(
    val todayMinutes: Double,
    val weekMinutes: Double,
    val totalMinutes: Double,
    val streakDays: Int,
    val readToday: Boolean,
    /** Genre to measured words per minute, only with enough data. */
    val genrePace: List<Pair<String, Double>>,
)

fun summarizeSessions(
    sessions: List<SessionEntity>,
    today: LocalDate,
    zone: ZoneId = ZoneId.systemDefault(),
): ReadingStats {
    fun dayOf(ms: Long): LocalDate =
        Instant.ofEpochMilli(ms).atZone(zone).toLocalDate()
    val byDay = sessions.groupBy { dayOf(it.startedAtMs) }
    val weekStart = today.minusDays(6)
    val genrePace = sessions
        .filter { !it.genre.isNullOrBlank() && it.words >= 5000 && it.minutes > 0 }
        .groupBy { it.genre!! }
        .map { (genre, rows) ->
            genre to rows.sumOf { it.words }.toDouble() /
                rows.sumOf { it.minutes }.coerceAtLeast(1.0)
        }
        .filter { it.second in 60.0..1200.0 }
        .sortedByDescending { it.second }
        .take(3)
    return ReadingStats(
        todayMinutes = byDay[today]?.sumOf { it.minutes } ?: 0.0,
        weekMinutes = sessions
            .filter { dayOf(it.startedAtMs) in weekStart..today }
            .sumOf { it.minutes },
        totalMinutes = sessions.sumOf { it.minutes },
        streakDays = streakDays(byDay.keys, today),
        readToday = today in byDay,
        genrePace = genrePace,
    )
}

/**
 * Consecutive reading days ending today, or ending yesterday when
 * today has no reading yet. The streak does not break until a full
 * day is missed, and the copy never scolds.
 */
fun streakDays(days: Set<LocalDate>, today: LocalDate): Int {
    var cursor = when {
        today in days -> today
        today.minusDays(1) in days -> today.minusDays(1)
        else -> return 0
    }
    var count = 0
    while (cursor in days) {
        count++
        cursor = cursor.minusDays(1)
    }
    return count
}

/** Chapters per day to finish [chaptersLeft] in [days] days. */
fun chaptersPerDay(chaptersLeft: Long, days: Int): Long =
    if (chaptersLeft <= 0 || days <= 0) 0
    else ceil(chaptersLeft.toDouble() / days).toLong().coerceAtLeast(1)

/** Plain minutes text: "25 min", "1 h 5 min", "12 hours". */
fun formatMinutes(minutes: Double): String = when {
    minutes < 1.0 -> "under 1 min"
    minutes < 60.0 -> "${minutes.toInt()} min"
    minutes < 600.0 -> {
        val h = (minutes / 60).toInt()
        val m = (minutes % 60).toInt()
        if (m == 0) "$h h" else "$h h $m min"
    }
    else -> "${kotlin.math.round(minutes / 60).toInt()} hours"
}
