package id.zayi.reader.data

import java.text.Normalizer

/**
 * Search over books already saved on this device.
 *
 * This runs before the server answer and when the connection
 * is off. It only knows books the app has seen: Home, Browse,
 * search, a book page, or a download. A book never seen still
 * needs the server. That limit is plain, not hidden.
 *
 * A typo still finds the book. One wrong, missing, extra, or
 * swapped letter is allowed in a word of four letters or
 * more. Two are allowed in a word of seven letters or more.
 * Every word in the search must match. Gibberish finds
 * nothing here, so it cannot push real books off the screen.
 */

/** Most local results put on screen at once. */
const val LOCAL_SEARCH_LIMIT = 60

/**
 * One form for search text and book text. Case, accents,
 * punctuation, and extra spaces do not change the result.
 * "Tree  of Aeons!" and "tree of aeons" are the same search.
 */
fun normalizeSearchText(text: String): String {
    val plain = Normalizer.normalize(text, Normalizer.Form.NFD)
        .replace(Regex("\\p{Mn}+"), "")
        .lowercase()
        .replace("&", " and ")
        .replace("'", "")
        .replace("’", "")
    val out = StringBuilder(plain.length)
    var lastWasSpace = true
    for (ch in plain) {
        if (ch.isLetterOrDigit()) {
            out.append(ch)
            lastWasSpace = false
        } else if (!lastWasSpace) {
            out.append(' ')
            lastWasSpace = true
        }
    }
    return out.toString().trim()
}

private fun searchTokens(text: String): List<String> =
    normalizeSearchText(text).split(' ').filter { it.isNotEmpty() }

/**
 * Letter distance with one swap counted as one step, so
 * "aeosn" is one step from "aeons". Stops early past [max].
 */
private fun editDistance(a: String, b: String, max: Int): Int {
    if (kotlin.math.abs(a.length - b.length) > max) return max + 1
    var prevPrev = IntArray(b.length + 1)
    var prev = IntArray(b.length + 1) { it }
    var cur = IntArray(b.length + 1)
    for (i in 1..a.length) {
        cur[0] = i
        var rowMin = cur[0]
        for (j in 1..b.length) {
            val cost = if (a[i - 1] == b[j - 1]) 0 else 1
            var best = minOf(
                prev[j] + 1,
                cur[j - 1] + 1,
                prev[j - 1] + cost,
            )
            if (i > 1 && j > 1 &&
                a[i - 1] == b[j - 2] && a[i - 2] == b[j - 1]
            ) {
                best = minOf(best, prevPrev[j - 2] + 1)
            }
            cur[j] = best
            if (best < rowMin) rowMin = best
        }
        if (rowMin > max) return max + 1
        val swap = prevPrev
        prevPrev = prev
        prev = cur
        cur = swap
    }
    return prev[b.length]
}

/** Score for one search word against one book word. 0: no match. */
private fun tokenScore(query: String, word: String): Int = when {
    query == word -> 100
    query.length >= 3 && word.startsWith(query) -> 82
    query.length >= 3 && query.startsWith(word) &&
        word.length >= 3 -> 74
    query.length >= 4 && word.contains(query) -> 64
    query.length >= 7 && editDistance(query, word, 2) <= 2 -> 48
    query.length >= 4 && editDistance(query, word, 1) <= 1 -> 58
    else -> 0
}

/**
 * Best score for one search word in one field. The field
 * weight keeps a title match above an author match.
 */
private fun fieldScore(
    queryToken: String,
    fieldTokens: List<String>,
    weight: Double,
): Int {
    var best = 0
    for (word in fieldTokens) {
        val score = tokenScore(queryToken, word)
        if (score > best) best = score
        if (best == 100) break
    }
    return (best * weight).toInt()
}

/**
 * Saved books that match [query], best first. Exact title
 * first, then near title, then author. A book read lately
 * wins a tie. No match for one search word means no book.
 */
fun rankLocalSearch(
    books: List<BookCard>,
    query: String,
    limit: Int = LOCAL_SEARCH_LIMIT,
): List<BookCard> {
    val queryTokens = searchTokens(query)
    if (queryTokens.isEmpty() || books.isEmpty()) return emptyList()
    val phrase = queryTokens.joinToString(" ")
    val scored = ArrayList<Pair<BookCard, Int>>()
    for (book in books) {
        val title = normalizeSearchText(book.title)
        val titleTokens = title.split(' ').filter { it.isNotEmpty() }
        val authorTokens = searchTokens(book.author.orEmpty())
        val seriesTokens = searchTokens(book.seriesTitle.orEmpty())
        var total = 0
        var matched = true
        for (token in queryTokens) {
            val best = maxOf(
                fieldScore(token, titleTokens, 1.0),
                fieldScore(token, seriesTokens, 0.92),
                fieldScore(token, authorTokens, 0.85),
            )
            if (best == 0) {
                matched = false
                break
            }
            total += best
        }
        if (!matched) continue
        // The whole phrase in the title beats loose words.
        total += when {
            title == phrase -> 220
            title.startsWith(phrase) -> 130
            phrase.length >= 4 && title.contains(phrase) -> 90
            else -> 0
        }
        scored += book to total
    }
    return scored
        .sortedWith(
            compareByDescending<Pair<BookCard, Int>> { it.second }
                .thenByDescending { it.first.lastReadAtMs }
                .thenBy { it.first.title.lowercase() })
        .take(limit)
        .map { it.first }
}
