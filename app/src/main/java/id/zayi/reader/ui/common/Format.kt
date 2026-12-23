package id.zayi.reader.ui.common

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

/** Plain facts, plain words. "1,240 chapters", "8.4 MB", "Updated 2 days ago". */

fun formatChapters(chapters: Long): String =
    if (chapters <= 0) "Chapters unknown" else "%,d chapters".format(chapters)

/**
 * Short chapter fact for narrow cards. "657 ch" fits beside the size.
 * The long form clipped the number off the card edge (milestone 4).
 */
fun formatChaptersShort(chapters: Long): String =
    if (chapters <= 0) "Ch. unknown" else "%,d ch".format(chapters)

/**
 * Chapter indexes are zero-based everywhere in the app (TOC order).
 * The label a reader sees is index + 1. One function, so Home, Detail,
 * Library, and the reader footer can never disagree by one again.
 */
fun formatChapterLabel(chapterIndex: Long): String = "Chapter ${chapterIndex + 1}"

fun formatChapterShort(chapterIndex: Long): String = "Ch. ${chapterIndex + 1}"

fun formatSize(bytes: Long): String = when {
    bytes <= 0 -> "Size unknown"
    bytes < 1024 -> "$bytes B"
    bytes < 1024 * 1024 -> "%.0f KB".format(bytes / 1024.0)
    bytes < 1024L * 1024 * 1024 -> "%.1f MB".format(bytes / (1024.0 * 1024))
    else -> "%.2f GB".format(bytes / (1024.0 * 1024 * 1024))
}

/**
 * One percent rule for every screen: round to the nearest whole percent.
 * Truncation made the reader say 57% where Detail said 58% (milestone 4).
 */
fun formatPercent(percent: Double?): String = when {
    percent == null -> ""
    // Started but under one percent: "0% read · Ch. 28" reads as a bug.
    percent > 0.0 && percent < 0.005 -> "Under 1% read"
    else -> "${kotlin.math.round(percent.coerceIn(0.0, 1.0) * 100).toInt()}% read"
}

/**
 * Clock for the e-ink info row. The device 12/24-hour
 * choice decides the form. Bad values show nothing.
 */
fun clockLabel(hour: Int, minute: Int, use24Hour: Boolean): String {
    if (hour !in 0..23 || minute !in 0..59) return ""
    if (use24Hour) {
        return String.format(Locale.US, "%02d:%02d", hour, minute)
    }
    val suffix = if (hour < 12) "AM" else "PM"
    val hour12 = (hour + 11) % 12 + 1
    return String.format(Locale.US, "%d:%02d %s", hour12, minute, suffix)
}

/**
 * Progress for the e-ink info row: chapter and percent
 * read, from the live reader position. No position yet
 * shows nothing. It never invents a place.
 */
fun readerProgressLabel(chapterIndex: Long?, percent: Double?): String =
    listOfNotNull(
        chapterIndex?.let { formatChapterShort(it) },
        formatPercent(percent).ifEmpty { null },
    ).joinToString(" · ")

fun statusLabel(status: String): String = when (status.lowercase()) {
    "ongoing" -> "Ongoing"
    "completed", "complete" -> "Completed"
    // Unknown status is missing data, not a fact for the reader.
    else -> ""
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

/**
 * Short count for a cover badge. 930 stays "930", 12,400 is "12k",
 * 62,100,000 is "62M". One decimal only when it adds a fact, so
 * 1,500,000 is "1.5M" and 1,000,000 is "1M".
 */
fun formatCompactCount(count: Long): String {
    if (count < 1000) return count.toString()
    val units = listOf(1_000_000_000L to "B", 1_000_000L to "M", 1_000L to "k")
    for ((unit, suffix) in units) {
        if (count >= unit) {
            val value = count.toDouble() / unit
            val text = if (value >= 10 || value == kotlin.math.floor(value)) {
                "%.0f".format(Locale.US, value)
            } else {
                "%.1f".format(Locale.US, value).removeSuffix(".0")
            }
            return text + suffix
        }
    }
    return count.toString()
}

/**
 * Cover badge words, or null when no fact qualifies.
 * The star shows only with 10 or more votes (Zen, 2026-12-07):
 * a rating from a few votes is not a fact worth a badge.
 * "★4.6 · 62M reads" when reads are known, else votes:
 * "★4.6 · 930 votes". Reads alone, with no qualifying star,
 * is "62M reads". Neither qualifies, no badge.
 *
 * Compact form is for narrow covers in the 3-per-row Browse
 * grid (about 90-105dp wide). The full words would clip at a
 * legible 12sp, so the unit word drops beside a star:
 * "★4.6 · 62M". Reads alone keep the word, because a bare
 * number means nothing: "62M reads" still fits. The 10-vote
 * star gate is the same in both forms.
 */
fun formatCoverBadge(
    rating: Double?, ratingVotes: Long, readCount: Long?,
    compact: Boolean = false,
): String? {
    val star = rating?.takeIf { it > 0 && ratingVotes >= 10 }
        ?.let { "★%.1f".format(Locale.US, it) }
    val readsCount = readCount?.takeIf { it > 0 }
    val reads = readsCount?.let { "${formatCompactCount(it)} reads" }
    val votes = ratingVotes.takeIf { it > 0 }
        ?.let { "${formatCompactCount(it)} votes" }
    return when {
        star != null && readsCount != null && compact ->
            "$star · ${formatCompactCount(readsCount)}"
        star != null && reads != null -> "$star · $reads"
        star != null && ratingVotes > 0 && compact ->
            "$star · ${formatCompactCount(ratingVotes)}"
        star != null && votes != null -> "$star · $votes"
        star != null -> star
        reads != null -> reads
        else -> null
    }
}

/**
 * Translation quality kind from the server word, or null
 * when not checked. The server sends clean, mixed, or a
 * rough MTL word. Any word with "rough" or "mtl" in it is
 * rough. An unknown word is not known, never a guess.
 */
fun translationQualityKind(raw: String?): String? {
    val word = raw?.trim()?.lowercase().orEmpty()
    return when {
        word.isEmpty() -> null
        "rough" in word || word == "mtl" -> "rough"
        "clean" in word -> "clean"
        "mixed" in word -> "mixed"
        else -> null
    }
}

/** True only when every chapter is proofread, on server counts. */
fun isFullyProofread(chapters: Long?, total: Long?): Boolean =
    chapters != null && total != null && total > 0 && chapters >= total

/**
 * Percent to show for a started book. The server percent
 * wins. Without it, the counts give the percent, rounded
 * down. A book that is not full never shows 100.
 */
fun proofreadPercentShown(
    chapters: Long?, total: Long?, percent: Long?,
): Int? {
    if (chapters == null || chapters <= 0) return null
    val value = percent?.toInt()
        ?: if (total != null && total > 0) {
            (chapters * 100 / total).toInt()
        } else return null
    return if (isFullyProofread(chapters, total)) 100
        else value.coerceIn(0, 99)
}

/**
 * Cover badge for proofread and MTL, or null for no badge.
 * Full proofread wins. Then the percent. Then MTL for a
 * rough machine translation that is not fully proofread.
 * Missing facts give no badge. The app never guesses.
 */
fun proofreadBadge(
    chapters: Long?, total: Long?, percent: Long?,
    translationQuality: String?,
    compact: Boolean = false,
): String? = when {
    isFullyProofread(chapters, total) -> "✓ Proofread"
    chapters != null && chapters > 0 -> {
        val shown = proofreadPercentShown(chapters, total, percent)
        when {
            shown == null -> "Proofreading"
            shown <= 0 && compact -> "Proofread <1%"
            shown <= 0 -> "Proofread under 1%"
            else -> "Proofread $shown%"
        }
    }
    translationQualityKind(translationQuality) == "rough" -> "MTL"
    else -> null
}

/** Detail row for translation quality, in plain words. */
fun translationDetailLine(raw: String?): String =
    when (translationQualityKind(raw)) {
        "rough" -> "Translation: Rough machine translation (MTL)"
        "clean" -> "Translation: Clean translation"
        "mixed" -> "Translation: Mixed translation"
        else -> "Translation quality not checked yet"
    }

/**
 * Detail row for proofread progress, or null when the
 * server sent no proofread facts. No facts, no claim.
 */
fun proofreadDetailLine(
    chapters: Long?, total: Long?, percent: Long?,
): String? = when {
    chapters == null && total == null -> null
    isFullyProofread(chapters, total) -> "Fully proofread"
    chapters == null || chapters <= 0 -> "Not proofread yet"
    total != null && total > 0 -> {
        val shown = proofreadPercentShown(chapters, total, percent)
        val percentWords = when {
            shown == null -> ""
            shown <= 0 -> " (under 1%)"
            else -> " ($shown%)"
        }
        "Proofread: %,d of %,d chapters%s"
            .format(chapters, total, percentWords)
    }
    else -> "Proofread: %,d chapters".format(chapters)
}

/** Note for a started book. Improved chapters come on their own. */
fun proofreadArrivesNote(chapters: Long?, total: Long?): String? =
    if (chapters != null && chapters > 0 &&
        !isFullyProofread(chapters, total)
    ) {
        "Improved chapters arrive automatically."
    } else null

/**
 * Decode HTML entities in plain text: numeric decimal (&#39;),
 * numeric hex (&#x27; — shown raw in the recap on 2026-12-07),
 * and the named entities chapter XHTML actually carries.
 * Unknown entities are left as written, never dropped.
 * `&amp;` decodes last in effect: the single pass reads the
 * source left to right, so `&amp;#39;` stays the literal text
 * `&#39;` instead of double-decoding to a quote.
 */
fun decodeHtmlEntities(raw: String): String {
    if (!raw.contains('&')) return raw
    val named = mapOf(
        "amp" to "&", "lt" to "<", "gt" to ">", "quot" to "\"",
        "apos" to "'", "nbsp" to " ", "mdash" to "—",
        "ndash" to "–", "hellip" to "…", "lsquo" to "‘",
        "rsquo" to "’", "ldquo" to "“", "rdquo" to "”",
        "laquo" to "«", "raquo" to "»", "copy" to "©",
        "reg" to "®", "trade" to "™", "deg" to "°",
        "middot" to "·", "bull" to "•", "dagger" to "†",
        "permil" to "‰", "prime" to "′", "Prime" to "″",
        "minus" to "−", "times" to "×", "divide" to "÷",
        "plusmn" to "±", "frac12" to "½", "frac14" to "¼",
        "frac34" to "¾", "sup1" to "¹", "sup2" to "²",
        "sup3" to "³", "micro" to "µ", "para" to "¶",
        "sect" to "§", "euro" to "€", "pound" to "£",
        "yen" to "¥", "cent" to "¢", "curren" to "¤",
        "brvbar" to "¦", "uml" to "¨", "ordf" to "ª",
        "ordm" to "º", "iexcl" to "¡", "iquest" to "¿",
        "szlig" to "ß", "agrave" to "à", "aacute" to "á",
        "acirc" to "â", "atilde" to "ã", "auml" to "ä",
        "aring" to "å", "aelig" to "æ", "ccedil" to "ç",
        "egrave" to "è", "eacute" to "é", "ecirc" to "ê",
        "euml" to "ë", "igrave" to "ì", "iacute" to "í",
        "icirc" to "î", "iuml" to "ï", "ntilde" to "ñ",
        "ograve" to "ò", "oacute" to "ó", "ocirc" to "ô",
        "otilde" to "õ", "ouml" to "ö", "oslash" to "ø",
        "ugrave" to "ù", "uacute" to "ú", "ucirc" to "û",
        "uuml" to "ü", "yacute" to "ý", "yuml" to "ÿ",
        "Agrave" to "À", "Aacute" to "Á", "Acirc" to "Â",
        "Atilde" to "Ã", "Auml" to "Ä", "Aring" to "Å",
        "AElig" to "Æ", "Ccedil" to "Ç", "Egrave" to "È",
        "Eacute" to "É", "Ecirc" to "Ê", "Euml" to "Ë",
        "Igrave" to "Ì", "Iacute" to "Í", "Icirc" to "Î",
        "Iuml" to "Ï", "Ntilde" to "Ñ", "Ograve" to "Ò",
        "Oacute" to "Ó", "Ocirc" to "Ô", "Otilde" to "Õ",
        "Ouml" to "Ö", "Oslash" to "Ø", "Ugrave" to "Ù",
        "Uacute" to "Ú", "Ucirc" to "Û", "Uuml" to "Ü",
        "Yacute" to "Ý",
    )
    return Regex("""&(#x[0-9a-fA-F]+|#\d+|[a-zA-Z][a-zA-Z0-9]+);""")
        .replace(raw) { match ->
            val body = match.groupValues[1]
            when {
                body.startsWith("#x") || body.startsWith("#X") ->
                    body.drop(2).toIntOrNull(16)
                        ?.takeIf { it in 1..0x10FFFF }
                        ?.let { String(Character.toChars(it)) }
                        ?: match.value
                body.startsWith("#") ->
                    body.drop(1).toIntOrNull()
                        ?.takeIf { it in 1..0x10FFFF }
                        ?.let { String(Character.toChars(it)) }
                        ?: match.value
                else -> named[body] ?: match.value
            }
        }
}

/**
 * Clean long text into paragraphs for display. Server synopses
 * and chapter text carry literal entities (&#10;), hard line
 * breaks, and uneven spaces. Shown raw, the lines look messy
 * and the spacing changes from book to book.
 *
 * Rules: entities become real breaks, blank lines split
 * paragraphs, a hard break inside a sentence joins with one
 * space, and a break after a full stop starts a new paragraph.
 * The screen then spaces paragraphs evenly (12dp), so every
 * book reads with the same rhythm.
 */
fun cleanParagraphs(raw: String?): List<String> {
    if (raw.isNullOrBlank()) return emptyList()
    val text = decodeHtmlEntities(raw)
        .replace("\r\n", "\n")
        .replace('\r', '\n')
    val paragraphs = mutableListOf<String>()
    for (block in text.split(Regex("\n\\s*\n"))) {
        var current = ""
        for (line in block.split("\n")) {
            val part = line.replace(Regex("[ \\t]+"), " ").trim()
            if (part.isEmpty()) continue
            current = when {
                current.isEmpty() -> part
                // Hard break inside a sentence: the last line
                // has no full stop and this line carries on in
                // lower case. Join it, do not break the line.
                !current.endsWithSentence() &&
                    part.first().isLowerCase() -> "$current $part"
                else -> {
                    paragraphs.add(current)
                    part
                }
            }
        }
        if (current.isNotEmpty()) paragraphs.add(current)
    }
    return paragraphs
}

private fun String.endsWithSentence(): Boolean {
    val last = trimEnd().lastOrNull() ?: return true
    return last in ".!?…\"'”’)]}"
}

/** One clean paragraph of text, breaks joined with spaces. */
fun cleanParagraphText(raw: String?): String =
    cleanParagraphs(raw).joinToString(" ")
