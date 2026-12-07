package id.zayi.reader.data

import id.zayi.reader.data.api.GlossaryEntryDto

/**
 * Book glossary matching (server contract 2026-12-07). Pure logic so
 * unit tests can cover it. Matching is case-insensitive, possessive
 * "'s" is stripped, and the longest phrase wins, up to four words.
 * A tap on another spelling shows the locked entry.
 */
data class GlossaryMatch(
    val entry: GlossaryEntryDto,
    /** The words that matched, as typed or as found in the paragraph. */
    val matchedText: String,
    /** True when the match came through another spelling. */
    val viaVariant: Boolean,
) {
    /** The name to show: the locked spelling when the server sent one. */
    val displayTerm: String
        get() = entry.locked.ifBlank { entry.term }.ifBlank { matchedText }

    /** Other spellings, most frequent first, without the shown name. */
    val alsoWritten: List<String>
        get() = entry.variants
            .filter { normalizeGlossaryText(it) != normalizeGlossaryText(displayTerm) }
            .distinctBy { normalizeGlossaryText(it) }
}

/** Plain words for the server kind. No technical terms reach the reader. */
fun glossaryKindLabel(kind: String): String = when (kind.lowercase()) {
    "name" -> "A name in this book"
    "skill" -> "A skill in this book"
    "term" -> "A word used in this book"
    else -> "From this book"
}

/**
 * Lowercase, punctuation to spaces, hyphens to spaces, possessive
 * "'s" and trailing "'" stripped from each word.
 */
fun normalizeGlossaryText(text: String): String =
    text.lowercase()
        .replace('\u2019', '\'')
        .replace(Regex("[^\\p{L}\\p{N}']+"), " ")
        .split(' ')
        .map { word ->
            word.trim('\'')
                .removeSuffix("'s")
                .trim('\'')
        }
        .filter { it.isNotEmpty() }
        .joinToString(" ")

private class GlossaryIndex(entries: List<GlossaryEntryDto>) {
    // Normalised form -> entries that answer to it, and whether the
    // form is only another spelling of that entry.
    val forms: Map<String, List<Pair<GlossaryEntryDto, Boolean>>> = buildMap {
        for (entry in entries) {
            val main = listOf(entry.term, entry.locked)
                .map { normalizeGlossaryText(it) }
                .filter { it.isNotEmpty() }
                .distinct()
            for (form in main) {
                put(form, (get(form) ?: emptyList()) + (entry to false))
            }
            for (variant in entry.variants) {
                val form = normalizeGlossaryText(variant)
                if (form.isEmpty() || form in main) continue
                put(form, (get(form) ?: emptyList()) + (entry to true))
            }
        }
    }

    /** Best entry for one exact normalised phrase, or null. */
    fun lookup(phrase: String): Pair<GlossaryEntryDto, Boolean>? =
        forms[phrase]?.minWithOrNull(
            compareBy<Pair<GlossaryEntryDto, Boolean>> { it.second }
                .thenByDescending { it.first.mentions },
        )
}

/**
 * Match what the reader typed. Longest phrase first (up to four
 * words), then shorter parts, so "Illyna's sword" still finds
 * Illyna. Empty glossary or no match returns null: no popup, no error.
 */
fun matchGlossary(entries: List<GlossaryEntryDto>, query: String): GlossaryMatch? {
    if (entries.isEmpty()) return null
    val words = normalizeGlossaryText(query).split(' ').filter { it.isNotEmpty() }
    if (words.isEmpty()) return null
    val index = GlossaryIndex(entries)
    for (length in minOf(4, words.size) downTo 1) {
        var best: GlossaryMatch? = null
        for (start in 0..words.size - length) {
            val phrase = words.subList(start, start + length).joinToString(" ")
            val hit = index.lookup(phrase) ?: continue
            val candidate = GlossaryMatch(hit.first, phrase, hit.second)
            val current = best
            if (current == null ||
                (current.viaVariant && !candidate.viaVariant) ||
                (current.viaVariant == candidate.viaVariant &&
                    candidate.entry.mentions > current.entry.mentions)
            ) {
                best = candidate
            }
        }
        if (best != null) return best
    }
    return null
}

/**
 * Find a known name or phrase inside a paragraph, longest first.
 * Used when the reader long-presses a paragraph in the notes sheet.
 */
fun findGlossaryInText(entries: List<GlossaryEntryDto>, text: String): GlossaryMatch? {
    if (entries.isEmpty()) return null
    val tokens = Regex("[\\p{L}\\p{N}][\\p{L}\\p{N}'\u2019-]*")
        .findAll(text).map { it.value }.toList()
    if (tokens.isEmpty()) return null
    val index = GlossaryIndex(entries)
    for (length in minOf(4, tokens.size) downTo 1) {
        for (start in 0..tokens.size - length) {
            val window = tokens.subList(start, start + length)
            val phrase = normalizeGlossaryText(window.joinToString(" "))
            if (phrase.split(' ').size != length) continue
            val hit = index.lookup(phrase) ?: continue
            return GlossaryMatch(hit.first, window.joinToString(" "), hit.second)
        }
    }
    return null
}
