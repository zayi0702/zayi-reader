package id.zayi.reader.data

import android.content.Context
import id.zayi.reader.data.api.BROWSE_PAGE_SIZE
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File

/**
 * Saved Browse results, so Browse opens at once on a slow
 * connection and never shows a blank error when saved books
 * exist. One snapshot per search or filter pick. The newest
 * few stay. The file is plain app-private storage. It holds
 * book cards only, no sign-in and no reading place.
 */

/** How many saved searches or filter picks stay on the device. */
const val BROWSE_CACHE_SNAPSHOTS = 8

/** Books kept per saved result. More pages load on scroll. */
const val BROWSE_CACHE_BOOKS = 120

@Serializable
data class CachedBookCard(
    val id: Long,
    val title: String,
    val author: String? = null,
    val status: String = "unknown",
    val chapters: Long = 0,
    val sizeBytes: Long = 0,
    val coverUrl: String? = null,
    val genres: List<String> = emptyList(),
    val updatedAt: String? = null,
    val isNew: Boolean = false,
    val newChapters: Long = 0,
    val progressPercent: Double? = null,
    val lastChapter: Long? = null,
    val finished: Boolean = false,
    val following: Boolean = false,
    val seriesTitle: String? = null,
    val seriesCount: Long = 0,
    val volumeLabel: String? = null,
    val lastReadAtMs: Long = 0,
    val rating: Double? = null,
    val ratingVotes: Long = 0,
    val readCount: Long? = null,
    /** Proofread and translation facts. Old saved files lack
     *  them. The defaults read as not known, no badge. */
    val proofreadChapters: Long? = null,
    val proofreadTotal: Long? = null,
    val proofreadPercent: Long? = null,
    val translationQuality: String? = null,
)

fun BookCard.toCached(): CachedBookCard = CachedBookCard(
    id, title, author, status, chapters, sizeBytes, coverUrl,
    genres, updatedAt, isNew, newChapters, progressPercent,
    lastChapter, finished, following, seriesTitle, seriesCount,
    volumeLabel, lastReadAtMs, rating, ratingVotes, readCount,
    proofreadChapters, proofreadTotal, proofreadPercent,
    translationQuality,
)

fun CachedBookCard.toCard(): BookCard = BookCard(
    id, title, author, status, chapters, sizeBytes, coverUrl,
    genres, updatedAt, isNew, newChapters, progressPercent,
    lastChapter, finished, following, seriesTitle, seriesCount,
    volumeLabel, lastReadAtMs, rating, ratingVotes, readCount,
    proofreadChapters = proofreadChapters,
    proofreadTotal = proofreadTotal,
    proofreadPercent = proofreadPercent,
    translationQuality = translationQuality,
)

/**
 * One saved Browse result with the picks that made it, so the
 * screen can restore the search box and dropdowns to match
 * the books under them.
 */
@Serializable
data class BrowseSnapshot(
    val key: String,
    val query: String = "",
    val selectedGenres: List<String> = emptyList(),
    val status: String? = null,
    /** Proofread pick: started, full, none, or null for all. */
    val proofread: String? = null,
    val minCh: String = "",
    val maxCh: String = "",
    val sort: String = "updated",
    val books: List<CachedBookCard> = emptyList(),
    val page: Int = 1,
    val totalPages: Long = 1,
    val total: Long = 0,
    val genres: List<String> = emptyList(),
    val savedAtMs: Long = 0,
)

@Serializable
private data class BrowseCacheFile(
    val snapshots: List<BrowseSnapshot> = emptyList(),
)

/**
 * One key for one search or filter pick. Case, accents,
 * punctuation, and extra spaces in the search do not make a
 * new result. Genre order does not either. A chapter limit
 * with leading zeros is the same limit.
 */
fun browseCacheKey(
    query: String,
    selectedGenres: Set<String>,
    status: String?,
    minCh: String,
    maxCh: String,
    sort: String,
    proofread: String? = null,
): String = listOf(
    normalizeSearchText(query),
    selectedGenres.sorted().joinToString(","),
    status.orEmpty(),
    proofread.orEmpty(),
    minCh.trim().trimStart('0').ifEmpty {
        if (minCh.isBlank()) "" else "0"
    },
    maxCh.trim().trimStart('0').ifEmpty {
        if (maxCh.isBlank()) "" else "0"
    },
    sort,
).joinToString("|")

/**
 * Newest snapshot first, one per key, capped. A fresh save
 * of the same pick replaces the old one and moves to front.
 */
fun trimBrowseSnapshots(
    snapshots: List<BrowseSnapshot>,
): List<BrowseSnapshot> =
    snapshots
        .map {
            // Page follows the capped books, so Load more
            // after a restore never skips a page.
            val capped = it.books.take(BROWSE_CACHE_BOOKS)
            it.copy(
                books = capped,
                page = if (it.books.size > BROWSE_CACHE_BOOKS) {
                    BROWSE_CACHE_BOOKS / BROWSE_PAGE_SIZE
                } else it.page,
            )
        }
        .distinctBy { it.key }
        .take(BROWSE_CACHE_SNAPSHOTS)

class BrowseCacheStore(context: Context) {
    private val file = File(context.filesDir, "browse-cache.json")
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    // File reads and writes are small. One lock keeps a save
    // and a load from crossing. Callers run this off the
    // main thread.
    //
    // The parsed file also stays in memory. Browse asks for
    // it on every filter tap and every search, and parsing
    // up to 960 cards each time is work for nothing. The
    // file stamp is checked, so a changed file still wins.
    private var memory: List<BrowseSnapshot>? = null
    private var memoryStamp: Pair<Long, Long>? = null

    private fun stamp(): Pair<Long, Long>? =
        if (file.exists()) file.lastModified() to file.length()
        else null

    @Synchronized
    fun load(): List<BrowseSnapshot> {
        val now = stamp()
        val held = memory
        if (held != null && now == memoryStamp) return held
        val loaded = try {
            if (now == null) emptyList()
            else trimBrowseSnapshots(
                json.decodeFromString<BrowseCacheFile>(file.readText())
                    .snapshots)
        } catch (e: Exception) {
            // A broken cache file is no cache. Fresh books load
            // from the server and the next save replaces it.
            emptyList()
        }
        memory = loaded
        memoryStamp = now
        return loaded
    }

    @Synchronized
    fun save(snapshot: BrowseSnapshot) {
        val next = trimBrowseSnapshots(
            listOf(snapshot) + load().filter { it.key != snapshot.key })
        // Memory updates first. This session stays instant
        // even if the file write fails.
        memory = next
        try {
            val tmp = File(file.parentFile, "browse-cache.json.tmp")
            tmp.writeText(
                json.encodeToString(
                    BrowseCacheFile.serializer(),
                    BrowseCacheFile(next),
                ))
            if (!tmp.renameTo(file)) {
                file.writeText(tmp.readText())
                tmp.delete()
            }
            memoryStamp = stamp()
        } catch (e: Exception) {
            // Saving is best effort. A failed save must never
            // fail the Browse load that just worked. Keep the
            // old stamp, so the next load reads the file and
            // does not trust memory over it after a restart
            // of this store. In this session memory is newer.
            memoryStamp = stamp()
        }
    }
}
