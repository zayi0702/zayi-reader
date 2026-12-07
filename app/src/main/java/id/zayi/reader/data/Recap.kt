package id.zayi.reader.data

/**
 * Local recap helpers. Everything here runs on chapters already
 * read, on this device. Spoiler-safe by construction: text after
 * the current chapter is never read.
 */

/** Chapters a recap may read: the last one, plus names before it. */
data class RecapChapterPlan(
    val previousIndex: Long?,
    val nameIndexes: List<Long>,
)

/**
 * Safe recap chapter picks for any saved place. Chapter 1 has
 * no last chapter and no names yet. A stale place past the end
 * is held inside the book. Nothing at or after the current
 * chapter is read for names, so the recap cannot spoil it.
 */
fun recapChapterPlan(currentIndex: Long, chapterCount: Int): RecapChapterPlan {
    if (chapterCount <= 0) return RecapChapterPlan(null, emptyList())
    val current = currentIndex.coerceIn(0L, chapterCount.toLong())
    val previous = if (current > 0L) {
        minOf(current - 1L, chapterCount - 1L)
    } else null
    val nameEnd = minOf(current, chapterCount.toLong())
    val nameStart = maxOf(0L, nameEnd - 30L)
    return RecapChapterPlan(
        previousIndex = previous,
        nameIndexes = (nameStart until nameEnd).toList(),
    )
}

private val COMMON_WORDS = setOf(
    "The", "And", "But", "For", "With", "From", "That", "This",
    "Then", "When", "What", "Where", "Which", "While", "After",
    "Before", "Chapter", "Part", "Volume", "Book", "Arc", "He",
    "She", "His", "Her", "They", "Them", "Their", "You", "Your",
    "One", "Two", "Three", "First", "Second", "Third", "Suddenly",
    "However", "Meanwhile", "Finally", "Indeed", "Perhaps",
)

/**
 * Likely character and place names from chapter paragraphs:
 * capitalised words seen mid-sentence at least once and at least
 * three times in total. A plain frequency list, not a claim.
 */
fun extractNames(chapters: List<List<String>>, limit: Int = 30): List<Pair<String, Int>> {
    val total = mutableMapOf<String, Int>()
    val midSentence = mutableSetOf<String>()
    val namePattern = Regex("""[A-Z][a-z]{2,}(?: [A-Z][a-z]{2,})?""")
    for (paragraphs in chapters) {
        for (paragraph in paragraphs) {
            for (match in namePattern.findAll(paragraph)) {
                val name = match.value
                val firstWord = name.substringBefore(' ')
                if (firstWord in COMMON_WORDS) continue
                total[name] = (total[name] ?: 0) + 1
                // Mid-sentence: a lowercase letter or comma before it.
                val before = paragraph.substring(0, match.range.first)
                    .trimEnd()
                if (before.isNotEmpty() &&
                    (before.last().isLowerCase() || before.last() == ',')
                ) {
                    midSentence += name
                }
            }
        }
    }
    return total.entries
        .filter { it.value >= 3 && it.key in midSentence }
        .sortedByDescending { it.value }
        .take(limit)
        .map { it.key to it.value }
}

data class ArcGroup(val label: String, val fromChapter: Int, val toChapter: Int)

/**
 * Story arcs from chapter titles. Titles that name an arc, volume,
 * book, or part start a group. With no such titles, chapters group
 * in hundreds so a long book still has a map.
 */
fun arcGroups(titles: List<String>): List<ArcGroup> {
    if (titles.isEmpty()) return emptyList()
    val marker = Regex(
        """(?i)\b(arc|volume|vol\.?|book|part)\s+([0-9]+|[ivx]+)\b[:\-]?\s*(.*)""")
    val starts = mutableListOf<Pair<Int, String>>()
    titles.forEachIndexed { index, title ->
        marker.find(title)?.let { match ->
            val kind = match.groupValues[1]
                .replaceFirstChar { it.uppercase() }
            val number = match.groupValues[2]
            val rest = match.groupValues[3].trim()
            val label = if (rest.isNotBlank() && rest.length <= 60) {
                "$kind $number: $rest"
            } else {
                "$kind $number"
            }
            if (starts.lastOrNull()?.second != label) {
                starts += index to label
            }
        }
    }
    if (starts.size < 2) {
        return titles.indices.chunked(100).map { range ->
            ArcGroup(
                "Chapters ${range.first() + 1} to ${range.last() + 1}",
                range.first(), range.last(),
            )
        }
    }
    val groups = mutableListOf<ArcGroup>()
    if (starts.first().first > 0) {
        groups += ArcGroup(
            "Opening", 0, starts.first().first - 1)
    }
    starts.forEachIndexed { i, (from, label) ->
        val to = if (i + 1 < starts.size) starts[i + 1].first - 1
            else titles.lastIndex
        groups += ArcGroup(label, from, to)
    }
    return groups
}
