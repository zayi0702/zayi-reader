package id.zayi.reader.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.SystemClock
import android.util.Log
import id.zayi.reader.data.api.ApiClient
import id.zayi.reader.data.api.BookCardDto
import id.zayi.reader.data.api.BookDetailDto
import id.zayi.reader.data.api.HomeDto
import id.zayi.reader.data.api.ProgressConflictException
import id.zayi.reader.data.api.ProgressWriteDto
import id.zayi.reader.data.db.BookEntity
import id.zayi.reader.data.db.DownloadEntity
import id.zayi.reader.data.db.HomeRowEntity
import id.zayi.reader.data.db.ProgressEntity
import id.zayi.reader.data.db.AnnotationEntity
import id.zayi.reader.data.db.ProgressQueueEntity
import id.zayi.reader.data.db.SessionEntity
import id.zayi.reader.data.db.LatestRead
import id.zayi.reader.data.db.ZayiDatabase
import id.zayi.reader.data.sync.SyncScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

/** Domain card the UI renders. Built from DTOs or from the Room cache. */
data class BookCard(
    val id: Long, val title: String, val author: String?, val status: String,
    val chapters: Long, val sizeBytes: Long, val coverUrl: String?,
    val genres: List<String>, val updatedAt: String?, val isNew: Boolean,
    val newChapters: Long, val progressPercent: Double?, val lastChapter: Long?,
    val finished: Boolean, val following: Boolean, val seriesTitle: String?,
    val seriesCount: Long = 0, val volumeLabel: String? = null,
    /** When this book was last read, epoch ms. 0 when unknown. */
    val lastReadAtMs: Long = 0,
    /** Cover badge facts. Null or 0 means the server sent none. */
    val rating: Double? = null,
    val ratingVotes: Long = 0,
    val readCount: Long? = null,
    /** Ranking row only: 1-based rank and its plain fact line. */
    val rank: Int = 0,
    val rankLabel: String? = null,
    /**
     * Proofread and translation facts. Null means the server
     * did not say. The UI shows no badge then, never a guess.
     */
    val proofreadChapters: Long? = null,
    val proofreadTotal: Long? = null,
    val proofreadPercent: Long? = null,
    val translationQuality: String? = null,
)

/**
 * Continue row order: most recently read first. The server row order is
 * not most-recent first (UX audit 2026-12-07), so the app sorts by the
 * progress time it already has. Ties keep the server order.
 */
fun sortContinueReading(cards: List<BookCard>): List<BookCard> =
    cards.sortedByDescending { it.lastReadAtMs }

/**
 * Continue row with local reading folded in. A book read on
 * this device moves to the front at once. It does not wait
 * for the server write to land. A just-read book that the
 * server row does not hold yet is put in the row. Local
 * progress wins for the place and the read time. The row
 * keeps at most the server row size, and never fewer
 * than 20 places when local books fill it.
 */
fun mergeContinueReading(
    current: List<BookCard>,
    localCards: List<BookCard>,
): List<BookCard> {
    val byId = LinkedHashMap<Long, BookCard>()
    for (card in current) byId[card.id] = card
    for (card in localCards) {
        val existing = byId[card.id]
        byId[card.id] = if (existing == null) card else existing.copy(
            progressPercent = card.progressPercent
                ?: existing.progressPercent,
            lastChapter = card.lastChapter ?: existing.lastChapter,
            lastReadAtMs = maxOf(
                existing.lastReadAtMs, card.lastReadAtMs),
        )
    }
    val cap = maxOf(current.size, 20)
    return sortContinueReading(byId.values.toList()).take(cap)
}

/**
 * Bookmarks saved at one place: same chapter and same locator.
 * The reader bookmark button toggles on this, so a second tap
 * removes the bookmark instead of making a copy.
 */
fun bookmarksAtPlace(
    annotations: List<AnnotationEntity>, chapterIndex: Long,
    locatorJson: String?,
): List<AnnotationEntity> = annotations.filter {
    it.text == "Bookmark" && it.chapterIndex == chapterIndex &&
        it.locatorJson == locatorJson
}

/**
 * A downloaded book is only valid when it is a real EPUB file:
 * non-empty, starts with the zip magic every EPUB carries, and
 * matches the expected size when one is known. A short or empty
 * body from a broken server response must never stay cached as a
 * good download (Catastrophic Necromancer, 2026-12-07).
 */
fun isValidEpubFile(file: File, expectedBytes: Long = 0): Boolean {
    if (!file.exists() || file.length() <= 0) return false
    if (expectedBytes > 0 && file.length() != expectedBytes) return false
    return try {
        file.inputStream().use { input ->
            val magic = ByteArray(4)
            input.read(magic) == 4 &&
                magic[0] == 'P'.code.toByte() && magic[1] == 'K'.code.toByte()
        }
    } catch (e: Exception) {
        false
    }
}

/** True when no progress merge ran inside [maxAgeMs]. */
fun progressMergeStale(
    lastMergeMs: Long, nowMs: Long, maxAgeMs: Long,
): Boolean = lastMergeMs <= 0L || nowMs - lastMergeMs >= maxAgeMs

/**
 * Same place as stored. Opening a book emits its saved
 * place; saving that again with a fresh time made a stale
 * tablet place look newest and blocked the phone place
 * (Zen, 2026-12-23). Unchanged saves do nothing.
 */
fun progressSaveUnchanged(
    currentChapter: Long, currentPosition: Double,
    chapter: Long, position: Double,
): Boolean = currentChapter == chapter &&
    kotlin.math.abs(currentPosition - position) < 0.0001

/**
 * Adopt a server place over the local place. Latest time
 * wins. An explicit manual jump on another device is
 * truth, even when it rewinds. A non-explicit big rewind
 * never adopts: it is a stale device claiming newest.
 * Same chapter keeps the local exact locator.
 */
fun progressMergeAdopts(
    localChapter: Long, localUpdatedMs: Long,
    serverChapter: Long, serverUpdatedMs: Long,
    serverExplicit: Boolean,
): Boolean {
    if (serverUpdatedMs <= localUpdatedMs) return false
    if (serverChapter == localChapter) return false
    if (serverExplicit) return true
    return serverChapter >= localChapter - 1
}

/** Browse page facts for the result count line. */
data class BrowseMeta(val totalPages: Long, val total: Long, val genres: List<String>)

/** The four ranking selector kinds, plain labels first.
 *  The same words in the app, on the web, and from the server. */
val RANKING_KINDS: List<Pair<String, String>> = listOf(
    "views_all" to "Views · All time",
    "views_month" to "Views · This month",
    "rating_all" to "Rating · All time",
    "rating_month" to "Rating · This month",
)

fun rankingKindLabel(kind: String): String =
    RANKING_KINDS.firstOrNull { it.first == kind }?.second
        ?: "Views · All time"

/**
 * One ranking answer. The note comes from the server and is
 * honest about the monthly window: partial, or not enough
 * history yet. Empty books with a note is a normal answer.
 */
data class RankingRow(
    val kind: String = "views_all",
    val label: String = "Views · All time",
    val note: String = "",
    val books: List<BookCard> = emptyList(),
)

/** Home rows in Zen's order, 2026-12-07: Continue,
 *  Recommended, Ranking, Recently Updated, Random Picks. */
data class HomeRows(
    val continueReading: List<BookCard> = emptyList(),
    val recommended: List<BookCard> = emptyList(),
    val ranking: RankingRow = RankingRow(),
    val recentlyUpdated: List<BookCard> = emptyList(),
    val random: List<BookCard> = emptyList(),
) { val isEmpty get() = continueReading.isEmpty() && recommended.isEmpty() &&
        ranking.books.isEmpty() && recentlyUpdated.isEmpty() &&
        random.isEmpty() }

class BookRepository(
    private val context: Context,
    private val api: ApiClient,
    private val db: ZayiDatabase,
    private val secrets: SecretStore,
    private val settings: SettingsStore,
) {
    private fun BookCardDto.toCard() = BookCard(
        id, title, author, status, chapters, sizeBytes, api.coverUrl(id, coverUrl),
        genres, updatedAt, isNew, newChapters, progressPercent, lastChapter,
        finished, following, seriesTitle, seriesCount, volumeLabel,
        lastReadAtMs = progress?.updatedAtMs ?: 0,
        rating = choice?.rating, ratingVotes = choice?.ratingVotes ?: 0,
        readCount = choice?.readCount,
        rank = rank.toInt(), rankLabel = rankLabel,
        proofreadChapters = proofreadChapters,
        proofreadTotal = proofreadTotal,
        proofreadPercent = proofreadPercent,
        translationQuality = effectiveTranslationQuality,
    )

    private fun BookCardDto.toEntity(now: Long) = BookEntity(
        id, title, author, status, chapters, sizeBytes, coverUrl,
        genres.joinToString(","), updatedAt, isNew, newChapters, progressPercent,
        lastChapter, finished, following, seriesTitle, now,
        rating = choice?.rating, ratingVotes = choice?.ratingVotes ?: 0,
        readCount = choice?.readCount,
        proofreadChapters = proofreadChapters,
        proofreadTotal = proofreadTotal,
        proofreadPercent = proofreadPercent,
        translationQuality = effectiveTranslationQuality,
    )

    private fun BookEntity.toCard() = BookCard(
        id, title, author, status, chapters, sizeBytes, api.coverUrl(id, coverUrl),
        if (genresCsv.isBlank()) emptyList() else genresCsv.split(","),
        updatedAt, isNew, newChapters, progressPercent, lastChapter,
        finished, following, seriesTitle,
        rating = rating, ratingVotes = ratingVotes, readCount = readCount,
        proofreadChapters = proofreadChapters,
        proofreadTotal = proofreadTotal,
        proofreadPercent = proofreadPercent,
        translationQuality = translationQuality,
    )

    /**
     * Local progress is the canonical display source. Server cards carry
     * Moon+ spine indexes and percents that disagree with the reader
     * (58% / Chapter 377 vs 57% / Chapter 374, milestone 4). After the
     * merge step, local state already holds the newest position, so
     * every card the UI sees is overlaid with it.
     */
    private suspend fun List<BookCard>.withLocalProgress(): List<BookCard> {
        if (isEmpty()) return this
        val local = db.progress().allProgress().associateBy { it.bookId }
        if (local.isEmpty()) return this
        return map { card ->
            local[card.id]?.let {
                card.copy(
                    progressPercent = it.percent, lastChapter = it.chapterIndex,
                    lastReadAtMs = maxOf(card.lastReadAtMs, it.updatedAtMs),
                )
            } ?: card
        }
    }

    private suspend fun BookCard.withLocalProgress(): BookCard =
        listOf(this).withLocalProgress().first()

    /**
     * Home rows with local reading folded in. The Continue
     * row is rebuilt from local progress, so the book read
     * last is first. This runs on every return to Home. It
     * needs no network. It does not wait for the server
     * write. A finished book that is not in the row stays
     * out. A book with no read time stays out.
     */
    suspend fun homeWithLocalProgress(rows: HomeRows): HomeRows {
        val progress = db.progress().allProgress()
        if (progress.isEmpty()) {
            return rows.copy(
                continueReading = sortContinueReading(
                    rows.continueReading))
        }
        val currentIds = rows.continueReading.map { it.id }.toSet()
        // A book outside the row joins only when it was
        // read after every book in the row. That is the
        // just-read book. Old seeded places do not flood
        // the row or undo the server row choice.
        val newestInRow = rows.continueReading
            .maxOfOrNull { it.lastReadAtMs } ?: 0L
        val eligible = progress.filter {
            it.bookId in currentIds ||
                (it.percent > 0 && it.updatedAtMs > newestInRow)
        }
        val cardsById = db.books()
            .books(eligible.map { it.bookId }.distinct())
            .associateBy { it.id }
        val localCards = eligible.mapNotNull { place ->
            val entity = cardsById[place.bookId]
                ?: return@mapNotNull null
            if (place.bookId !in currentIds && entity.finished) {
                return@mapNotNull null
            }
            entity.toCard().copy(
                progressPercent = place.percent,
                lastChapter = place.chapterIndex,
                lastReadAtMs = place.updatedAtMs,
            )
        }
        return rows.copy(
            continueReading = mergeContinueReading(
                rows.continueReading, localCards),
            recommended = rows.recommended.withLocalProgress(),
            ranking = rows.ranking.copy(
                books = rows.ranking.books.withLocalProgress()),
            recentlyUpdated =
                rows.recentlyUpdated.withLocalProgress(),
            random = rows.random.withLocalProgress(),
        )
    }

    /** Cache-first: Home shows at once, then refresh() replaces it. */
    suspend fun cachedHome(): HomeRows {
        val rows = db.books().homeRows()
        if (rows.isEmpty()) return homeWithLocalProgress(HomeRows())
        val byId = db.books().books(rows.map { it.bookId }.distinct()).associateBy { it.id }
        fun row(key: String) = rows.filter { it.rowKey == key }.sortedBy { it.position }
            .mapNotNull { byId[it.bookId]?.toCard() }
        return homeWithLocalProgress(HomeRows(
            row("continue"),
            row("recommended"),
            RankingRow(books = row("ranking")),
            row("updated"), row("random"),
        ))
    }

    suspend fun refreshHome(): HomeRows {
        val home: HomeDto = api.home()
        val now = System.currentTimeMillis()
        val all = (home.continueReading + home.recommended +
            home.rankingBooks + home.recentlyUpdated +
            home.random).distinctBy { it.id }
        db.books().upsertBooks(all.map { it.toEntity(now) })
        db.books().clearHomeRows()
        fun rows(key: String, list: List<BookCardDto>) =
            list.mapIndexed { i, b -> HomeRowEntity(key, b.id, i) }
        db.books().insertHomeRows(
            rows("continue", home.continueReading) +
                rows("recommended", home.recommended) +
                rows("ranking", home.rankingBooks) +
                rows("updated", home.recentlyUpdated) +
                rows("random", home.random)
        )
        // Seed local progress from card progress first. Continue-row
        // positions can come from Moon+ and may not exist in the server
        // progress table, so /api/progress alone cannot seed resume.
        for (card in all) {
            card.progress?.let {
                mergeProgress(card.id, it.chapterIndex, it.positionInChapter,
                    it.normalizedPercent, it.updatedAtMs, it.locatorJson, it.explicit)
            }
        }
        // Merge server progress into local state with the anti-rewind guard.
        runCatching { mergeServerProgress() }
        // Local reading folds in last. A book read on this
        // device stays first. It does not wait for its
        // server write to land in the server row.
        return homeWithLocalProgress(HomeRows(
            home.continueReading.map { it.toCard() },
            home.recommended.map { it.toCard() },
            RankingRow(
                kind = home.ranking.kind,
                label = home.ranking.label,
                note = home.ranking.note,
                books = home.rankingBooks.map { it.toCard() },
            ),
            home.recentlyUpdated.map { it.toCard() },
            home.random.map { it.toCard() },
        ))
    }

    /** Ranking row for one selector kind, fresh from the server. */
    suspend fun ranking(kind: String): RankingRow {
        val dto = api.ranking(kind)
        val now = System.currentTimeMillis()
        db.books().upsertBooks(dto.items.map { it.toEntity(now) })
        return RankingRow(
            kind = dto.kind,
            label = dto.label,
            note = dto.note,
            books = dto.items.map { it.toCard() }.withLocalProgress(),
        )
    }

    suspend fun browse(
        genres: List<String>, status: String?, minCh: Long?, maxCh: Long?,
        sort: String, page: Int, proofread: String? = null,
    ): Pair<List<BookCard>, BrowseMeta> {
        val result = api.browse(
            genres, status, minCh, maxCh, sort, page, proofread)
        val now = System.currentTimeMillis()
        db.books().upsertBooks(result.books.map { it.toEntity(now) })
        return result.books.map { it.toCard() }.withLocalProgress() to
            BrowseMeta(result.totalPages, result.total, result.genres)
    }

    suspend fun search(query: String): List<BookCard> {
        val result = api.search(query)
        val now = System.currentTimeMillis()
        db.books().upsertBooks(result.books.map { it.toEntity(now) })
        return result.books.map { it.toCard() }.withLocalProgress()
    }

    /**
     * Typo-tolerant search over books saved on this device.
     * No network. Browse shows this at once while the server
     * answer loads, and keeps it when the connection is off.
     * Saved Browse results join the card store, so a book
     * seen in Browse is findable even if its card row is old.
     */
    suspend fun localSearch(query: String): List<BookCard> {
        if (query.isBlank()) return emptyList()
        val byId = LinkedHashMap<Long, BookCard>()
        for (entity in db.books().allBooks()) {
            byId[entity.id] = entity.toCard()
        }
        val snapshots = withContext(Dispatchers.IO) {
            browseCache.load()
        }
        for (snapshot in snapshots) {
            for (cached in snapshot.books) {
                byId.putIfAbsent(cached.id, cached.toCard())
            }
        }
        return rankLocalSearch(
            byId.values.toList().withLocalProgress(), query)
    }

    suspend fun detail(id: Long): BookDetailDto {
        val detail = api.bookDetail(id)
        db.books().upsertBook(detail.toCard().toEntity(System.currentTimeMillis()))
        val seed = detail.progress
        if (seed != null) {
            mergeProgress(seed.bookId.takeIf { b -> b != 0L } ?: id,
                seed.chapterIndex, seed.positionInChapter, seed.normalizedPercent,
                seed.updatedAtMs, seed.locatorJson, seed.explicit)
        } else {
            // No canonical row: fall back to the cached card position
            // (Moon+ continue data) so resume still works.
            cachedCard(id)?.let { card ->
                if (card.lastChapter != null && (card.progressPercent ?: 0.0) > 0) {
                    mergeProgress(id, card.lastChapter, 0.0,
                        card.progressPercent ?: 0.0, 0L, null)
                }
            }
        }
        return detail
    }

    suspend fun cachedCard(id: Long): BookCard? =
        db.books().book(id)?.toCard()?.withLocalProgress()

    /**
     * Cards for many books in two queries, not two per book.
     * Library opens with this. The old per-book path loaded
     * every progress row again for each download.
     */
    suspend fun cachedCards(ids: List<Long>): Map<Long, BookCard> {
        if (ids.isEmpty()) return emptyMap()
        val cards = db.books().books(ids.distinct())
            .map { it.toCard() }.withLocalProgress()
        return cards.associateBy { it.id }
    }

    suspend fun setFinished(id: Long, value: Boolean) {
        api.putFinished(id, value); db.books().setFinished(id, value)
    }

    suspend fun setFollowing(id: Long, value: Boolean) {
        api.putFollow(id, value); db.books().setFollowing(id, value)
    }

    // ---- Downloads -------------------------------------------------------

    fun bookFile(bookId: Long): File =
        File(File(context.filesDir, "books"), "$bookId.epub")

    suspend fun downloadedFile(bookId: Long): File? {
        val row = db.downloads().download(bookId) ?: return null
        val file = File(row.filePath)
        if (isValidEpubFile(file)) {
            // Size drift is not damage. Merges replace the
            // file before the row learns the new size, and
            // evicting on mismatch deleted good books and
            // forced a full re-download (Zen, 2026-12-23).
            // Downloads land complete (.part, checked, then
            // renamed), so a real EPUB here is kept and the
            // row heals to the file on disk.
            if (row.sizeBytes != file.length()) {
                db.downloads().upsert(
                    row.copy(sizeBytes = file.length()))
            }
            return file
        }
        // Bad cached copy: evict it so the next open re-downloads
        // clean. No manual clear needed on the phone.
        file.delete()
        bookFile(bookId).delete()
        db.downloads().delete(bookId)
        return null
    }

    /** The book read last. The floating button follows this. */
    val latestReadFlow: Flow<LatestRead?> = db.progress().latestReadFlow()

    private val browseCache = BrowseCacheStore(context)

    /**
     * Saved Browse result for one search or filter pick, with
     * local reading folded in. Null when nothing is saved.
     * This reads a small file only. No network.
     */
    suspend fun cachedBrowse(key: String): BrowseSnapshot? =
        withContext(Dispatchers.IO) {
            browseCache.load().firstOrNull { it.key == key }
        }?.withLocalProgress()

    /** The newest saved Browse result, whatever pick made it. */
    suspend fun latestCachedBrowse(): BrowseSnapshot? =
        withContext(Dispatchers.IO) {
            browseCache.load().firstOrNull()
        }?.withLocalProgress()

    /** Keep a Browse result for the next slow connection. */
    suspend fun saveBrowseCache(snapshot: BrowseSnapshot) {
        withContext(Dispatchers.IO) { browseCache.save(snapshot) }
    }

    private suspend fun BrowseSnapshot.withLocalProgress(): BrowseSnapshot =
        copy(books = books.map { it.toCard() }
            .withLocalProgress().map { it.toCached() })

    /**
     * Warm Browse while Home shows. Default page one only,
     * saved to the local cache, so first Browse tap paints
     * books at once. Skips when saved result is fresh.
     */
    suspend fun prefetchBrowse() {
        val defaultKey = browseCacheKey(
            "", emptySet(), null, "", "", "updated", null)
        val snapshots = withContext(Dispatchers.IO) {
            browseCache.load()
        }
        val savedDefault = snapshots.firstOrNull {
            it.key == defaultKey
        }
        // Freshness is about the default result itself. A
        // fresh search result must not skip this warm-up:
        // clearing that search needs default books at once.
        val freshMs = 10 * 60 * 1000L
        if (savedDefault != null &&
            System.currentTimeMillis() - savedDefault.savedAtMs <
                freshMs
        ) return
        val (books, meta) = browse(
            genres = emptyList(), status = null,
            minCh = null, maxCh = null,
            sort = "updated", page = 1,
        )
        saveBrowseCache(BrowseSnapshot(
            key = defaultKey,
            query = "", selectedGenres = emptyList(),
            status = null, proofread = null,
            minCh = "", maxCh = "", sort = "updated",
            books = books.map { it.toCached() },
            page = 1, totalPages = meta.totalPages,
            total = meta.total,
            genres = savedDefault?.genres?.takeIf {
                it.isNotEmpty()
            } ?: snapshots.firstOrNull {
                it.genres.isNotEmpty()
            }?.genres ?: emptyList(),
            savedAtMs = System.currentTimeMillis(),
        ))
    }

    /** Genre names for the Browse filter. Background only. */
    suspend fun genres(): List<String> = api.genres()

    /**
     * One book-file change at a time. Pre-warm, a background
     * delta, and a tap to open can all reach the same book.
     * They queue here instead of writing over each other.
     */
    private val bookFileMutex = Mutex()

    /**
     * One-time 1.15.5 heal, called at app start before any
     * book opens. The v7 migration clears held proofread
     * manifests. Staged proofread files fetched against a
     * poisoned manifest must also go, or merging one stores
     * the poison again. Downloads and progress stay.
     */
    fun deleteStagedProofreadOnce() {
        val prefs = context.getSharedPreferences(
            "zayi_heal", Context.MODE_PRIVATE)
        if (prefs.getBoolean("proofread_manifest_v7", false)) return
        val booksDir = File(context.filesDir, "books")
        booksDir.listFiles()?.forEach { file ->
            if (isStagedProofreadFile(file.name)) file.delete()
        }
        prefs.edit().putBoolean("proofread_manifest_v7", true).apply()
    }

    /** Staged work waiting beside the book. Local check only. */
    fun hasPendingDelta(bookId: Long): Boolean =
        pendingDeltaFile(bookId).exists() ||
            pendingProofreadFile(bookId).exists()

    val downloadsFlow: Flow<List<DownloadEntity>> = db.downloads().allFlow()
    val downloadBytesFlow: Flow<Long> = db.downloads().totalBytesFlow()

    fun onWifi(): Boolean {
        val cm = context.getSystemService(ConnectivityManager::class.java) ?: return false
        val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
    }

    /** Throws with a plain message when Wi-Fi-only blocks the download. */
    suspend fun download(
        bookId: Long, onProgress: (Long, Long) -> Unit = { _, _ -> },
    ): File = bookFileMutex.withLock { downloadLocked(bookId, onProgress) }

    private suspend fun downloadLocked(
        bookId: Long, onProgress: (Long, Long) -> Unit = { _, _ -> },
    ): File {
        downloadedFile(bookId)?.let { return it }
        if (settings.state.value.wifiOnlyDownloads && !onWifi()) {
            throw IllegalStateException(
                "Wi-Fi only is on and this device is not on Wi-Fi. " +
                    "Join Wi-Fi, or turn the setting off in Settings.")
        }
        val target = bookFile(bookId)
        val bytes = api.downloadBook(bookId, target, onProgress)
        db.downloads().upsert(
            DownloadEntity(bookId, target.absolutePath, bytes,
                System.currentTimeMillis(), countEpubChapters(target)))
        // Proofread chapters merge before the first open, so
        // the copy on the device is already the improved text.
        refreshProofreadLocked(bookId)
        return target
    }

    /**
     * Download a fresh copy over an existing download. The new
     * file lands beside the old one first and only replaces it
     * once it is complete and checked, so a failed download
     * (offline, Wi-Fi only, cut connection) never loses the
     * copy already on the device.
     */
    suspend fun redownload(
        bookId: Long, onProgress: (Long, Long) -> Unit = { _, _ -> },
    ): File = bookFileMutex.withLock {
        redownloadLocked(bookId, onProgress)
    }

    private suspend fun redownloadLocked(
        bookId: Long, onProgress: (Long, Long) -> Unit = { _, _ -> },
    ): File {
        if (settings.state.value.wifiOnlyDownloads && !onWifi()) {
            throw IllegalStateException(
                "Wi-Fi only is on and this device is not on Wi-Fi. " +
                    "Join Wi-Fi, or turn the setting off in Settings.")
        }
        val target = bookFile(bookId)
        val fresh = File(target.parentFile, "$bookId.fresh.epub")
        try {
            val bytes = api.downloadBook(bookId, fresh, onProgress)
            check(fresh.renameTo(target) ||
                (target.delete() && fresh.renameTo(target))) {
                "The book download did not finish. Try again."
            }
            db.downloads().upsert(
                DownloadEntity(bookId, target.absolutePath, bytes,
                    System.currentTimeMillis(), countEpubChapters(target)))
            refreshProofreadLocked(bookId)
            return target
        } finally {
            fresh.delete()
        }
    }

    /** Chapters held in the downloaded copy. 0 when not downloaded. */
    suspend fun downloadedChapters(bookId: Long): Long {
        val row = db.downloads().download(bookId) ?: return 0
        if (row.chapters > 0) return row.chapters
        val file = downloadedFile(bookId) ?: return 0
        val counted = countEpubChapters(file)
        if (counted > 0) db.downloads().upsert(row.copy(chapters = counted))
        return counted
    }

    /**
     * Bring a downloaded ongoing book up to date. Only the new
     * chapter files download; they merge into the local EPUB.
     * Progress and bookmarks are database rows and stay put.
     * Manual check from the book page. Returns a plain
     * notice ("12 new chapters added."). "Already up to
     * date." means the server was reached and sent nothing.
     * Any failure throws, so the page shows a real error,
     * never a false up-to-date (2026-12-12). A local copy
     * that no longer matches the server's unchanged
     * chapters re-downloads in full instead of merging
     * into a mixed book.
     */
    suspend fun updateDownloadedBook(bookId: Long): String =
        bookFileMutex.withLock {
            try {
                updateDownloadedBookLocked(bookId)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("ZayiUpdate",
                    "manual check book=$bookId failed", e)
                throw e
            }
        }

    private suspend fun updateDownloadedBookLocked(
        bookId: Long,
    ): String {
        val file = downloadedFile(bookId)
            ?: throw IllegalStateException(
                "This book is not downloaded on this device.")
        val localChapters = downloadedChapters(bookId)
        if (localChapters <= 0) throw IllegalStateException(
            "The downloaded copy could not be read. " +
                "Delete the download and download it again.")
        val detail = api.bookDetail(bookId)
        if (detail.chapters <= localChapters) {
            // No new chapters. Proofread edits may still be
            // waiting for this copy.
            return refreshProofreadLocked(bookId, manual = true)
                ?: "Already up to date."
        }
        val label = newChaptersLabel(detail.chapters - localChapters)
        if (settings.state.value.wifiOnlyDownloads && !onWifi()) {
            return "$label waiting for Wi-Fi."
        }
        val deltaFile = File(file.parentFile, "$bookId.delta.zip")
        val mergedFile = File(file.parentFile, "$bookId.merged.epub")
        try {
            val got = api.downloadDelta(bookId, localChapters, deltaFile)
            if (!got) throw IllegalStateException(
                "The check did not finish. Try again.")
            val meta = readDeltaMeta(deltaFile)
            val merged = meta != null && meta.bookId == bookId &&
                mergeEpubDelta(file, deltaFile, mergedFile)
            if (!merged) {
                // Old chapters changed on the server. A clean full
                // copy is the only safe answer. The old copy
                // stays until the fresh one lands.
                redownloadLocked(bookId)
                pendingDeltaFile(bookId).delete()
                val improved = refreshProofreadLocked(
                    bookId, manual = true)
                return if (improved == null) "$label added."
                else "$label added. $improved"
            }
            check(mergedFile.renameTo(file) ||
                (file.delete() && mergedFile.renameTo(file))) {
                "The new chapters could not be saved. Try again."
            }
            // Keep the held manifest. The delta manifest is
            // the server list, not text on this device.
            // Storing it poisoned the proofread check.
            val heldManifest = db.downloads().download(bookId)
                ?.proofreadManifest.orEmpty()
            db.downloads().upsert(
                DownloadEntity(bookId, file.absolutePath, file.length(),
                    System.currentTimeMillis(), meta.toChapters,
                    heldManifestAfterChapterMerge(heldManifest)))
            pendingDeltaFile(bookId).delete()
            val improved = refreshProofreadLocked(
                bookId, manual = true)
            return if (improved == null) "$label added."
            else "$label added. $improved"
        } finally {
            deltaFile.delete()
            mergedFile.delete()
        }
    }

    suspend fun deleteDownload(bookId: Long) {
        bookFileMutex.withLock {
            db.downloads().download(bookId)
                ?.let { File(it.filePath).delete() }
            bookFile(bookId).delete()
            pendingDeltaFile(bookId).delete()
            pendingProofreadFile(bookId).delete()
            db.downloads().delete(bookId)
        }
    }

    /** Staged new chapters, downloaded but not merged yet. */
    fun pendingDeltaFile(bookId: Long): File =
        File(File(context.filesDir, "books"),
            "$bookId.pending.delta.zip")

    /**
     * Background delta check. Downloads only the new
     * chapters and stages them beside the book. The book
     * file does not change, so reading never waits and a
     * book open on screen is never swapped under the reader.
     * The merge runs later, off the open path: on pre-warm
     * or when the reader closes. Returns a plain notice
     * when new chapters were staged, else null.
     */
    suspend fun stageDelta(bookId: Long): String? =
        bookFileMutex.withLock { stageDeltaLocked(bookId) }

    /**
     * Stage new chapters and proofread edits. Neither touches
     * the book file, so a book open on screen keeps its exact
     * text and place. Merges run on close or pre-warm only.
     */
    private suspend fun stageDeltaLocked(bookId: Long): String? {
        val notices = listOfNotNull(
            stageChapterDeltaLocked(bookId),
            stageProofreadLocked(bookId),
        )
        return notices.joinToString(" ").ifEmpty { null }
    }

    /** Staged proofread chapters, downloaded but not merged yet. */
    fun pendingProofreadFile(bookId: Long): File =
        File(File(context.filesDir, "books"),
            "$bookId.pending.proofread.zip")

    /**
     * Stage and merge proofread edits now. Book must be
     * closed. Manual checks throw on failure. Background
     * checks wait quietly, but log the failure.
     */
    private suspend fun refreshProofreadLocked(
        bookId: Long, manual: Boolean = false,
    ): String? {
        stageProofreadLocked(bookId, manual)
        return applyPendingProofreadLocked(bookId, manual)
    }

    /**
     * Check for proofread edits to chapters already on the
     * device. The held hashes go to the server; only changed
     * chapters come back, staged beside the book. Offline or
     * Wi-Fi-only simply waits. Never merges here.
     */
    private suspend fun stageProofreadLocked(
        bookId: Long, manual: Boolean = false,
    ): String? {
        val file = downloadedFile(bookId) ?: run {
            if (manual) throw IllegalStateException(
                "This book is not downloaded on this device.")
            return null
        }
        if (settings.state.value.wifiOnlyDownloads && !onWifi()) {
            if (manual) throw IllegalStateException(
                "Wi-Fi only is on and this device is not on Wi-Fi. " +
                    "Join Wi-Fi, or turn the setting off in Settings.")
            return null
        }
        val row = db.downloads().download(bookId) ?: run {
            if (manual) throw IllegalStateException(
                "This book is not downloaded on this device.")
            return null
        }
        val known = parseProofreadManifest(row.proofreadManifest)
        val pending = pendingProofreadFile(bookId)
        val stagedVersion = if (pending.exists()) {
            readDeltaMeta(pending)?.takeIf {
                it.bookId == bookId && it.kind == "proofread"
            }?.proofreadVersion
        } else null
        if (pending.exists() && stagedVersion == null) pending.delete()
        val tmp = File(file.parentFile, "$bookId.proofread.tmp.zip")
        try {
            val got = api.downloadProofreadDelta(
                bookId, proofreadManifestJson(known), tmp)
            if (!got) {
                pending.delete()
                return null
            }
            val meta = readDeltaMeta(tmp)
            if (meta == null || meta.bookId != bookId ||
                meta.kind != "proofread"
            ) {
                if (manual) throw IllegalStateException(
                    "The check did not finish. Try again.")
                Log.w("ZayiUpdate",
                    "proofread stage book=$bookId bad delta")
                return null
            }
            // Same edits already staged. No repeat notice.
            if (meta.proofreadVersion.isNotEmpty() &&
                meta.proofreadVersion == stagedVersion
            ) {
                return null
            }
            check(tmp.renameTo(pending) ||
                (pending.delete() && tmp.renameTo(pending))) {
                "The improved chapters could not be saved."
            }
            val count = (meta.changedChapters.size +
                meta.removedChapters.size).toLong()
            return "${improvedChaptersLabel(count)} ready."
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("ZayiUpdate",
                "proofread stage book=$bookId failed", e)
            if (manual) throw e
            return null
        } finally {
            tmp.delete()
        }
    }

    /**
     * Merge staged proofread chapters. Runs on reader close
     * and pre-warm, never while the book is open, so text
     * never swaps under the reader and the saved place
     * (chapter, locator, percent) is untouched.
     */
    private suspend fun applyPendingProofreadLocked(
        bookId: Long, manual: Boolean = false,
    ): String? {
        val pending = pendingProofreadFile(bookId)
        if (!pending.exists()) return null
        val file = downloadedFile(bookId)
        if (file == null) {
            pending.delete()
            return null
        }
        val mergedFile = File(
            file.parentFile, "$bookId.merged.epub")
        try {
            val result = withContext(Dispatchers.IO) {
                mergeProofreadDelta(file, pending, mergedFile)
            }
            if (result == null) {
                // Bad staged copy. Keep the book as it is;
                // the next check downloads the edits again.
                pending.delete()
                Log.w("ZayiUpdate",
                    "proofread merge book=$bookId refused")
                if (manual) throw IllegalStateException(
                    "The improved chapters could not be added. " +
                        "Tap check again.")
                return null
            }
            check(mergedFile.renameTo(file) ||
                (file.delete() && mergedFile.renameTo(file))) {
                "The improved chapters could not be saved."
            }
            val row = db.downloads().download(bookId)
            db.downloads().upsert(
                DownloadEntity(
                    bookId, file.absolutePath, file.length(),
                    System.currentTimeMillis(),
                    row?.chapters ?: countEpubChapters(file),
                    proofreadManifestJson(result.manifest)))
            pending.delete()
            return if (result.applied > 0) {
                "${improvedChaptersLabel(
                    result.applied.toLong())} added."
            } else null
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("ZayiUpdate",
                "proofread merge book=$bookId failed", e)
            if (manual) throw e
            return null
        } finally {
            mergedFile.delete()
        }
    }

    private suspend fun stageChapterDeltaLocked(bookId: Long): String? {
        val file = downloadedFile(bookId) ?: return null
        val localChapters = downloadedChapters(bookId)
        if (localChapters <= 0) return null
        val pending = pendingDeltaFile(bookId)
        val staged = if (pending.exists()) {
            readDeltaMeta(pending)?.takeIf {
                it.bookId == bookId &&
                    it.fromChapters == localChapters
            }
        } else null
        if (pending.exists() && staged == null) pending.delete()
        val detail = runCatching { api.bookDetail(bookId) }
            .getOrNull() ?: return null
        if (detail.chapters <= localChapters) {
            pending.delete()
            return null
        }
        // Already staged up to the newest chapter. No repeat
        // notice on every open.
        if (staged != null && detail.chapters <= staged.toChapters) {
            return null
        }
        val label = newChaptersLabel(detail.chapters - localChapters)
        if (settings.state.value.wifiOnlyDownloads && !onWifi()) {
            return "$label waiting for Wi-Fi."
        }
        val tmp = File(file.parentFile, "$bookId.delta.tmp.zip")
        try {
            val got = api.downloadDelta(bookId, localChapters, tmp)
            if (!got) return null
            val meta = readDeltaMeta(tmp)
            if (meta == null || meta.bookId != bookId ||
                meta.fromChapters != localChapters
            ) {
                return null
            }
            check(tmp.renameTo(pending) ||
                (pending.delete() && tmp.renameTo(pending))) {
                "The new chapters could not be saved."
            }
            return "$label ready."
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("ZayiUpdate",
                "chapter stage book=$bookId failed", e)
            return null
        } finally {
            tmp.delete()
        }
    }

    /**
     * Merge staged work into the local book. Runs on
     * pre-warm and reader close, never under an open book.
     * With [localOnly] it also runs before open: staged
     * files only, no network, so a fast reopen or a killed
     * close-merge cannot show old text. It waits on the
     * book-file mutex, so a merge still running from the
     * last close finishes first.
     */
    suspend fun applyPendingDelta(
        bookId: Long, localOnly: Boolean = false,
    ): String? = bookFileMutex.withLock {
        applyPendingDeltaLocked(bookId, localOnly)
    }

    /**
     * Merge everything staged: new chapters first, then
     * proofread edits. Never under an open book.
     */
    private suspend fun applyPendingDeltaLocked(
        bookId: Long, localOnly: Boolean = false,
    ): String? {
        val notices = listOfNotNull(
            applyPendingChapterDeltaLocked(bookId, localOnly),
            applyPendingProofreadLocked(bookId),
        )
        return notices.joinToString(" ").ifEmpty { null }
    }

    private suspend fun applyPendingChapterDeltaLocked(
        bookId: Long, localOnly: Boolean = false,
    ): String? {
        val pending = pendingDeltaFile(bookId)
        if (!pending.exists()) return null
        val file = downloadedFile(bookId)
        if (file == null) {
            pending.delete()
            return null
        }
        val meta = readDeltaMeta(pending)
        val localChapters = downloadedChapters(bookId)
        if (meta == null || meta.bookId != bookId ||
            meta.fromChapters != localChapters
        ) {
            pending.delete()
            return null
        }
        val label = newChaptersLabel(
            (meta.toChapters - localChapters).coerceAtLeast(0))
        val mergedFile = File(
            file.parentFile, "$bookId.merged.epub")
        try {
            val merged = withContext(Dispatchers.IO) {
                mergeEpubDelta(file, pending, mergedFile)
            }
            if (!merged) {
                if (localOnly) {
                    // Before open: no network. Keep the staged
                    // file. Close or pre-warm does the clean
                    // full download. The old copy opens as is.
                    Log.w("ZayiUpdate",
                        "chapter merge book=$bookId needs " +
                            "full copy, kept for close")
                    return null
                }
                // Old chapters changed on the server. A clean
                // full copy is the only safe answer.
                pending.delete()
                return try {
                    redownloadLocked(bookId)
                    val improved = refreshProofreadLocked(bookId)
                    if (improved == null) "$label added."
                    else "$label added. $improved"
                } catch (e: kotlinx.coroutines.CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.e("ZayiUpdate",
                        "chapter merge book=$bookId " +
                            "full copy failed", e)
                    null
                }
            }
            check(mergedFile.renameTo(file) ||
                (file.delete() && mergedFile.renameTo(file))) {
                "The new chapters could not be saved."
            }
            // Keep the held manifest. The delta manifest is
            // the server list, not text on this device.
            val heldManifest = db.downloads().download(bookId)
                ?.proofreadManifest.orEmpty()
            db.downloads().upsert(
                DownloadEntity(bookId, file.absolutePath,
                    file.length(), System.currentTimeMillis(),
                    meta.toChapters,
                    heldManifestAfterChapterMerge(heldManifest)))
            pending.delete()
            // Proofread text for old chapters is not in the
            // chapters delta. Fetch and merge it now, unless
            // this is the local-only merge before open. Then
            // the staged proofread merge runs next, and the
            // background stage on open fetches the rest.
            val improved = if (localOnly) null
                else refreshProofreadLocked(bookId)
            return if (improved == null) "$label added."
            else "$label added. $improved"
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("ZayiUpdate",
                "chapter merge book=$bookId failed", e)
            return null
        } finally {
            mergedFile.delete()
        }
    }

    /**
     * Make one book open instantly later: merge staged
     * chapters, download the book when it is not on the
     * device, else stage new chapters in the background.
     * The Wi-Fi-only setting still rules downloads. Every
     * failure is quiet. The tap path never waits on this.
     * Timing goes to the log, tag ZayiOpen.
     */
    suspend fun prewarmBook(bookId: Long) {
        val started = SystemClock.elapsedRealtime()
        var outcome = "ready"
        try {
            applyPendingDelta(bookId)
            if (downloadedFile(bookId) == null) {
                // Download once. If the reader later deletes
                // the book, pre-warm must not bring it back.
                val marker = File(
                    context.filesDir, "prewarm-downloaded.txt")
                val already = runCatching {
                    marker.readText().trim().toLongOrNull()
                }.getOrNull()
                if (already == bookId) {
                    outcome = "not downloaded"
                } else {
                    download(bookId)
                    runCatching {
                        marker.writeText(bookId.toString())
                    }
                    outcome = "downloaded"
                }
            } else {
                stageDelta(bookId)?.let { outcome = it }
            }
        } catch (e: Exception) {
            outcome = "skipped"
        }
        Log.i(
            "ZayiOpen",
            "prewarm book=$bookId ms=" +
                "${SystemClock.elapsedRealtime() - started} $outcome",
        )
    }

    // ---- Progress ----------------------------------------------------------

    /**
     * Save a reading position. Local first, always. Then queue the server
     * write and let WorkManager flush it. [explicit] is true only for a
     * manual chapter jump; automatic saves never rewind (design section 5).
     */
    suspend fun saveProgress(
        bookId: Long, chapterIndex: Long, positionInChapter: Double,
        percent: Double, locatorJson: String?, explicit: Boolean = false,
    ) {
        val now = System.currentTimeMillis()
        val current = db.progress().progress(bookId)
        if (!explicit && current != null && progressSaveUnchanged(
                current.chapterIndex, current.positionInChapter,
                chapterIndex, positionInChapter)) {
            // Opening emits the saved place. No fresh time,
            // no queue push: a stale place must not claim
            // to be newest (Zen, 2026-12-23).
            return
        }
        if (!explicit && current != null && chapterIndex < current.chapterIndex - 1 &&
            percent < current.percent - 0.02) {
            // Anti-rewind guard: the place does not move
            // back, and its time does not move either.
            // Bumping the time blocked the newer place
            // from the other device.
            return
        }
        db.progress().upsertProgress(
            ProgressEntity(bookId, chapterIndex, positionInChapter, percent, now, locatorJson))
        val pendingExplicit = db.progress().queue()
            .firstOrNull { it.bookId == bookId }?.explicit == true
        db.progress().enqueue(
            ProgressQueueEntity(bookId, chapterIndex, positionInChapter, percent, now,
                explicit || pendingExplicit, locatorJson))
        SyncScheduler.enqueueProgressSync(context)
    }

    suspend fun localProgress(bookId: Long): ProgressEntity? =
        db.progress().progress(bookId)

    suspend fun pendingProgressCount(): Int = db.progress().queueCount()

    // ---- Sessions and annotations ---------------------------------------

    suspend fun recordSession(
        bookId: Long, genre: String?, startedAtMs: Long,
        minutes: Double, words: Long,
    ) {
        if (minutes < 1.0) return
        db.sessions().insert(
            SessionEntity(bookId = bookId, genre = genre,
                startedAtMs = startedAtMs, minutes = minutes, words = words))
    }

    suspend fun sessions(): List<SessionEntity> = db.sessions().all()

    suspend fun addAnnotation(annotation: AnnotationEntity): Long =
        db.annotations().insert(annotation)

    suspend fun annotations(bookId: Long): List<AnnotationEntity> =
        db.annotations().forBook(bookId)

    suspend fun allAnnotations(): List<AnnotationEntity> = db.annotations().all()

    suspend fun deleteAnnotation(id: Long) = db.annotations().delete(id)

    /** Latest time wins; explicit jumps adopt; stale rewinds never do. */
    private suspend fun mergeProgress(
        bookId: Long, chapterIndex: Long, position: Double, percent: Double,
        updatedAtMs: Long, locatorJson: String?, explicit: Boolean = false,
    ) {
        val local = db.progress().progress(bookId)
        if (local == null) {
            db.progress().upsertProgress(
                ProgressEntity(bookId, chapterIndex, position, percent, updatedAtMs, locatorJson))
            return
        }
        if (progressMergeAdopts(
                local.chapterIndex, local.updatedAtMs,
                chapterIndex, updatedAtMs, explicit)) {
            db.progress().upsertProgress(
                ProgressEntity(bookId, chapterIndex, position, percent, updatedAtMs, locatorJson))
        }
    }

    /** Newest server place for one book, not adopted. For the prompt. */
    suspend fun remoteProgress(bookId: Long) =
        api.allProgress().filter { it.bookId == bookId }
            .maxByOrNull { it.updatedAtMs }

    /** Adopt a remote place the reader chose. No queue push back. */
    suspend fun adoptRemotePlace(
        bookId: Long, chapterIndex: Long, position: Double,
        percent: Double, updatedAtMs: Long,
    ) {
        db.progress().upsertProgress(ProgressEntity(
            bookId, chapterIndex, position, percent, updatedAtMs, null))
    }

    @Volatile private var lastProgressMergeMs = 0L

    suspend fun mergeServerProgress() {
        api.allProgress().forEach {
            mergeProgress(it.bookId, it.chapterIndex, it.positionInChapter,
                it.normalizedPercent, it.updatedAtMs, it.locatorJson,
                it.explicit)
        }
        lastProgressMergeMs = System.currentTimeMillis()
    }

    /**
     * Merge only when the last merge is old. App start and
     * Home already merge; opening a book right after must
     * not wait on the network again (Zen, 2026-12-23:
     * opening took a long time). True when it merged.
     */
    suspend fun mergeServerProgressIfStale(
        maxAgeMs: Long = 45_000L,
    ): Boolean {
        if (!progressMergeStale(
                lastProgressMergeMs, System.currentTimeMillis(),
                maxAgeMs)) return false
        mergeServerProgress()
        return true
    }

    /** Flush the offline queue. Returns true when the queue is empty. */
    suspend fun flushProgressQueue(): Boolean {
        var allSent = true
        for (item in db.progress().queue()) {
            try {
                api.putProgress(item.bookId, ProgressWriteDto(
                    deviceId = secrets.deviceId,
                    chapterIndex = item.chapterIndex,
                    positionInChapter = item.positionInChapter,
                    percent = item.percent,
                    updatedAt = item.updatedAtMs / 1000,
                    explicit = item.explicit,
                    locator = "epub:${item.chapterIndex}:" +
                        "%.4f".format(item.positionInChapter),
                ))
                db.progress().dequeue(item.bookId, item.updatedAtMs)
            } catch (e: ProgressConflictException) {
                // Adopt the server row only when it is newer than this
                // write. A newer local write can still be rejected by the
                // server anti-rewind rule when chapter counting differs
                // (TOC vs spine); adopting then would resurrect the stale
                // chapter number on every screen. Drop the queue item
                // either way; retrying it would conflict forever.
                val c = e.canonical
                if (c.updatedAtMs >= item.updatedAtMs) {
                    db.progress().upsertProgress(ProgressEntity(
                        item.bookId, c.chapterIndex, c.positionInChapter,
                        c.normalizedPercent, c.updatedAtMs, c.locatorJson))
                }
                db.progress().dequeue(item.bookId, item.updatedAtMs)
            } catch (e: Exception) {
                db.progress().bumpAttempts(item.bookId)
                allSent = false
            }
        }
        return allSent
    }
}
