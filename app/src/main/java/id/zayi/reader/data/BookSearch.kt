package id.zayi.reader.data

/** One hit from searching inside the open book. */
data class BookSearchHit(
    val chapterIndex: Long,
    val chapterTitle: String?,
    val snippet: String,
    /** Rough place inside the chapter, 0 to 1, for the jump. */
    val positionInChapter: Double,
)

/**
 * Snippets for [query] inside one chapter's plain text.
 * Case-insensitive, whole query as typed. At most [maxHits]
 * snippets, each with a little text either side so the
 * reader can tell hits apart. Pure logic, unit tested.
 */
fun searchSnippets(
    text: String,
    query: String,
    maxHits: Int = 3,
): List<Pair<String, Double>> {
    val needle = query.trim()
    if (needle.isEmpty() || text.isEmpty() || maxHits <= 0) {
        return emptyList()
    }
    val haystack = text.lowercase()
    val target = needle.lowercase()
    val out = mutableListOf<Pair<String, Double>>()
    var from = 0
    while (out.size < maxHits) {
        val at = haystack.indexOf(target, from)
        if (at < 0) break
        val start = (at - 60).coerceAtLeast(0)
        val end = (at + needle.length + 80)
            .coerceAtMost(text.length)
        val snippet = text.substring(start, end)
            .replace(Regex("\\s+"), " ").trim()
        val prefix = if (start > 0) "…" else ""
        val suffix = if (end < text.length) "…" else ""
        out += (prefix + snippet + suffix) to
            (at.toDouble() / text.length.coerceAtLeast(1))
        from = at + needle.length
    }
    return out
}
