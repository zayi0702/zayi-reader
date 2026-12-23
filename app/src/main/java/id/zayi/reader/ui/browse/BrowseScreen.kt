package id.zayi.reader.ui.browse

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import id.zayi.reader.ZayiApp
import id.zayi.reader.data.BookCard
import id.zayi.reader.data.BrowseSnapshot
import id.zayi.reader.data.browseCacheKey
import id.zayi.reader.data.toCached
import id.zayi.reader.data.toCard
import id.zayi.reader.data.api.ApiException
import id.zayi.reader.data.api.BROWSE_PAGE_SIZE
import id.zayi.reader.data.api.isAuthError
import id.zayi.reader.data.api.plainErrorMessage
import id.zayi.reader.ui.House
import id.zayi.reader.ui.LocalEink
import id.zayi.reader.ui.einkFlingBehavior
import id.zayi.reader.ui.pagePaddingDp
import id.zayi.reader.ui.common.HouseMenu
import id.zayi.reader.ui.common.BookGridCard
import id.zayi.reader.ui.common.EmptyState
import id.zayi.reader.ui.common.ErrorState
import id.zayi.reader.ui.common.LoadingState
import id.zayi.reader.ui.common.houseButtonShape
import id.zayi.reader.ui.common.HouseTextButton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Browse state lives in the root, above tab/detail navigation. Opening a
 * book and pressing Back must return to the same query and results, not
 * a blank browse screen (milestone 4, defect 8).
 */
class BrowseState {
    var query by mutableStateOf("")
    var genres by mutableStateOf<List<String>>(emptyList())
    var selectedGenres by mutableStateOf<Set<String>>(emptySet())
    var status by mutableStateOf<String?>(null)
    /** Proofread pick: started, full, none, or null for all. */
    var proofread by mutableStateOf<String?>(null)
    var minCh by mutableStateOf("")
    var maxCh by mutableStateOf("")
    var sort by mutableStateOf("updated")
    var books by mutableStateOf<List<BookCard>>(emptyList())
    var page by mutableIntStateOf(1)
    var totalPages by mutableLongStateOf(1)
    var total by mutableLongStateOf(0)
    var loading by mutableStateOf(true)
    /** Saved books are on screen and fresh ones load behind them. */
    var refreshing by mutableStateOf(false)
    var loadingMore by mutableStateOf(false)
    /** Plain note over saved books when an update fails. */
    var offlineNote by mutableStateOf<String?>(null)
    /** The books on screen came from the saved results. */
    var showingSaved by mutableStateOf(false)
    /** Server found nothing. Saved books are the answer. */
    var searchLocalFallback by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)
    var authError by mutableStateOf(false)
    var loadMoreError by mutableStateOf<String?>(null)
    var loadedOnce by mutableStateOf(false)
    /** Live load job. Held here, not in composition: leaving
     *  Browse cancels it, and return must know it died. */
    var loadJob: Job? = null
    var loadMoreJob: Job? = null
    var prefetchJob: Job? = null
    /** Next page fetched ahead, so scroll never waits. */
    var prefetchedBooks: List<BookCard> = emptyList()
    var prefetchedForPage: Int = -1
    var prefetchedKey: String = ""
    var prefetchedTotalPages: Long = 1
    var prefetchedTotal: Long = 0
    /** Latest load wins. A slow earlier answer must never
     *  overwrite a newer filter or search pick. */
    var loadSeq by mutableIntStateOf(0)
    var searchRequest by mutableIntStateOf(0)
    /** Home search tap: focus the field and open the keyboard. */
    var focusRequest by mutableIntStateOf(0)
    val gridState = LazyGridState()
}

/**
 * Browse with genre (multi-select), status, chapter range, and sort.
 * Search shows saved books first, typo and all, then the server
 * fuzzy search replaces them. Off line, the saved books stay.
 * Series arrive collapsed from the server; a series card opens its volumes
 * on the detail screen.
 *
 * Header (Zen correction, 2026-12-07): search is row one. Row two is
 * three dropdowns side by side, always on screen: Genre, Status, and
 * Sort. There is no Filters panel to open first. The chapter range
 * lives inside the Sort dropdown. Each dropdown shows its category
 * and the picked value, so the state reads without opening it.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrowseScreen(
    state: BrowseState, onOpenBook: (Long) -> Unit,
    onSignInAgain: () -> Unit = {},
) {
    val context = LocalContext.current
    val app = context.applicationContext as ZayiApp
    val appSettings by app.settings.state.collectAsState()
    val scope = rememberCoroutineScope()

    // All durable state is in [state]. The open dropdown and the
    // debounce job are local. A dropdown closes on its own when
    // the screen leaves, so Back from a book shows them closed.
    var query by state::query
    var genres by state::genres
    var selectedGenres by state::selectedGenres
    var status by state::status
    var proofread by state::proofread
    var minCh by state::minCh
    var maxCh by state::maxCh
    var sort by state::sort
    var books by state::books
    var page by state::page
    var totalPages by state::totalPages
    var total by state::total
    var loading by state::loading
    var refreshing by state::refreshing
    var loadingMore by state::loadingMore
    var offlineNote by state::offlineNote
    var showingSaved by state::showingSaved
    var searchLocalFallback by state::searchLocalFallback
    var error by state::error
    var authError by state::authError
    var loadMoreError by state::loadMoreError
    var searchJob by remember { mutableStateOf<Job?>(null) }
    var loadJob by state::loadJob
    var openMenu by remember { mutableStateOf<String?>(null) }

    fun currentKey(): String = browseCacheKey(
        query, selectedGenres, status, minCh, maxCh, sort,
        proofread)

    /** Put saved books on screen. Picks restore only on a cold start. */
    fun applySnapshot(snapshot: BrowseSnapshot, restorePicks: Boolean) {
        if (restorePicks) {
            query = snapshot.query
            selectedGenres = snapshot.selectedGenres.toSet()
            status = snapshot.status
            proofread = snapshot.proofread
            minCh = snapshot.minCh
            maxCh = snapshot.maxCh
            sort = snapshot.sort
        }
        books = snapshot.books.map { it.toCard() }
        page = snapshot.page
        totalPages = snapshot.totalPages
        total = snapshot.total
        if (snapshot.genres.isNotEmpty()) genres = snapshot.genres
        showingSaved = true
    }

    /** Keep what is on screen for the next slow connection. */
    suspend fun saveCurrentCache() {
        app.repository.saveBrowseCache(
            BrowseSnapshot(
                key = currentKey(),
                query = query,
                selectedGenres = selectedGenres.toList(),
                status = status,
                proofread = proofread,
                minCh = minCh,
                maxCh = maxCh,
                sort = sort,
                books = books.map { it.toCached() },
                page = page,
                totalPages = totalPages,
                total = total,
                genres = genres,
                savedAtMs = System.currentTimeMillis(),
            ))
    }

    /**
     * Saved books that match the search, typo and all, with
     * the dropdown picks on them. No network. Empty when the
     * device has not seen a match.
     */
    suspend fun localMatches(): List<BookCard> {
        if (query.isBlank()) return emptyList()
        return filterSearchResults(
            runCatching {
                app.repository.localSearch(query.trim())
            }.getOrDefault(emptyList()),
            selectedGenres, status,
            minCh.toLongOrNull(), maxCh.toLongOrNull(), sort,
            proofread,
        )
    }

    /**
     * One network try. Books change only when this load is
     * still the newest pick. Returns true when fresh books
     * landed on screen.
     */
    suspend fun loadOnce(
        targetPage: Int, append: Boolean, seq: Int,
    ): Boolean {
        if (query.isBlank()) {
            val (result, meta) = app.repository.browse(
                genres = selectedGenres.toList(), status = status,
                minCh = minCh.toLongOrNull(),
                maxCh = maxCh.toLongOrNull(),
                sort = sort, page = targetPage,
                proofread = proofread,
            )
            if (seq != state.loadSeq) return false
            searchLocalFallback = false
            books = if (append) {
                (books + result).distinctBy { it.id }
            } else result
            totalPages = meta.totalPages
            total = meta.total
            page = targetPage
        } else {
            // The dropdown picks apply to search too. They
            // narrow the results, the same as in Browse.
            val found = filterSearchResults(
                app.repository.search(query.trim()),
                selectedGenres, status,
                minCh.toLongOrNull(), maxCh.toLongOrNull(), sort,
                proofread,
            )
            if (seq != state.loadSeq) return false
            // The server found nothing, but a saved book
            // matches the typo. Show the saved book and say
            // so. An empty screen helps no one.
            searchLocalFallback = found.isEmpty()
            books = if (found.isEmpty()) localMatches() else found
            if (seq != state.loadSeq) return false
            if (books.isEmpty()) searchLocalFallback = false
            totalPages = 1; page = 1; total = books.size.toLong()
        }
        return true
    }

    /**
     * A failed update never blanks the screen when books are
     * already on it, saved or not. The books stay and a plain
     * note says why. Only a first load with nothing saved
     * shows the full error.
     */
    fun handleLoadFailure(e: Exception, append: Boolean) {
        authError = isAuthError(e)
        when {
            append -> loadMoreError = plainErrorMessage(e)
            books.isNotEmpty() || showingSaved -> {
                offlineNote = if (authError) {
                    "Your sign-in has ended. " +
                        "Showing the last books loaded."
                } else if (query.isNotBlank()) {
                    "Connection is slow or off. " +
                        "Showing books saved on this device."
                } else {
                    "Connection is slow or off. " +
                        "Showing the last books loaded."
                }
                error = null
            }
            else -> error = plainErrorMessage(e)
        }
    }

    /**
     * Load with retry and backoff. A slow connection gets
     * three tries: at once, after 1 second, after 3 more
     * seconds. A refused sign-in does not retry. Saved books
     * stay on screen the whole time.
     */
    suspend fun loadWithRetry(
        targetPage: Int, append: Boolean, seq: Int,
    ): Boolean {
        var attempt = 0
        while (true) {
            try {
                return loadOnce(targetPage, append, seq)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (seq != state.loadSeq) return false
                val maxRetries = if (append) 1
                    else BROWSE_RETRY_DELAYS_MS.size
                if (!shouldRetryBrowse(e) ||
                    attempt >= maxRetries
                ) {
                    handleLoadFailure(e, append)
                    return false
                }
                delay(browseRetryDelayMs(attempt))
                attempt++
                if (seq != state.loadSeq) return false
            }
        }
    }

    fun onLoadSuccess() {
        error = null
        authError = false
        loadMoreError = null
        offlineNote = if (searchLocalFallback) {
            "No match on the server. " +
                "Showing books saved on this device."
        } else null
        showingSaved = searchLocalFallback
    }

    /** Fetch the next page ahead of the scroll. Silent. */
    fun prefetchNext() {
        if (query.isNotBlank() || page >= totalPages) return
        val forPage = page
        val key = currentKey()
        if (state.prefetchedForPage == forPage &&
            state.prefetchedKey == key &&
            state.prefetchedBooks.isNotEmpty()) return
        state.prefetchJob?.cancel()
        state.prefetchJob = scope.launch {
            val got = runCatching {
                withTimeoutOrNull(LOAD_MORE_TIMEOUT_MS) {
                    app.repository.browse(
                        genres = selectedGenres.toList(),
                        status = status,
                        minCh = minCh.toLongOrNull(),
                        maxCh = maxCh.toLongOrNull(),
                        sort = sort, page = forPage + 1,
                        proofread = proofread)
                }
            }.getOrNull() ?: return@launch
            if (currentKey() == key && page == forPage) {
                state.prefetchedBooks = got.first
                state.prefetchedForPage = forPage
                state.prefetchedKey = key
                state.prefetchedTotalPages = got.second.totalPages
                state.prefetchedTotal = got.second.total
            }
        }
    }


    /**
     * Saved results first, at once. Fresh books load behind
     * them and fold in when they land. With nothing saved
     * for this pick, the books already on screen stay up
     * while the new pick loads, so a filter tap on a slow
     * connection never blanks the grid.
     */
    fun reload(scrollToTop: Boolean = true) {
        state.loadMoreJob?.cancel()
        state.prefetchJob?.cancel()
        state.prefetchedBooks = emptyList()
        state.prefetchedForPage = -1
        loadJob?.cancel()
        loadJob = scope.launch {
            val seq = ++state.loadSeq
            loadingMore = false
            loadMoreError = null
            val cached = runCatching {
                app.repository.cachedBrowse(currentKey())
            }.getOrNull()
            if (seq != state.loadSeq) return@launch
            // No saved result for this exact search. Saved
            // books that match, typo and all, show at once.
            // The server answer replaces them when it lands.
            // Off line, they stay, with a plain note.
            val local = if (cached == null &&
                query.isNotBlank()) localMatches()
                else emptyList()
            if (seq != state.loadSeq) return@launch
            when {
                cached != null -> {
                    applySnapshot(cached, restorePicks = false)
                    error = null
                    authError = false
                    offlineNote = null
                    loading = false
                    refreshing = true
                }
                local.isNotEmpty() -> {
                    books = local
                    page = 1; totalPages = 1
                    total = local.size.toLong()
                    showingSaved = true
                    searchLocalFallback = false
                    error = null
                    authError = false
                    offlineNote = null
                    loading = false
                    refreshing = true
                }
                books.isNotEmpty() || showingSaved -> {
                    loading = false
                    refreshing = true
                }
                else -> {
                    loading = true
                    refreshing = false
                }
            }
            if (scrollToTop) {
                // A filter or search change starts again at
                // the top with page one. The old scroll place
                // belongs to the old list.
                runCatching { state.gridState.scrollToItem(0) }
            }
            val landed = loadWithRetry(1, append = false, seq)
            if (seq == state.loadSeq) {
                if (landed) {
                    onLoadSuccess()
                    saveCurrentCache()
                    prefetchNext()
                }
                loading = false
                refreshing = false
            }
        }
    }

    /** Stop a stuck next-page load at once. Books stay. */
    fun cancelLoadMore() {
        state.loadSeq++
        state.loadMoreJob?.cancel()
        state.loadMoreJob = null
        loadingMore = false
        loadMoreError = null
    }

    /** Next page, once at a time. Auto-scroll calls this
     *  near the bottom; the footer button is the fallback.
     *  Bounded: prefetched page lands at once; network page
     *  times out and shows Try again, never spins forever. */
    fun loadMore() {
        if (loading || refreshing || loadingMore ||
            query.isNotBlank() || page >= totalPages) return
        // Cached next page: instant, no spinner.
        if (state.prefetchedForPage == page &&
            state.prefetchedKey == currentKey() &&
            state.prefetchedBooks.isNotEmpty()) {
            books = (books + state.prefetchedBooks)
                .distinctBy { it.id }
            page += 1
            totalPages = state.prefetchedTotalPages
            total = state.prefetchedTotal
            state.prefetchedBooks = emptyList()
            state.prefetchedForPage = -1
            onLoadSuccess()
            scope.launch { saveCurrentCache() }
            prefetchNext()
            return
        }
        // Saved snapshot may hold more pages than on screen
        // (return after leaving mid-load). Use it first.
        loadingMore = true
        loadMoreError = null
        val target = page + 1
        lateinit var job: Job
        job = scope.launch {
            val seq = ++state.loadSeq
            try {
                val cached = runCatching {
                    app.repository.cachedBrowse(currentKey())
                }.getOrNull()
                if (seq != state.loadSeq) return@launch
                if (cached != null && cached.page >= target &&
                    cached.books.size > books.size) {
                    applySnapshot(cached, restorePicks = false)
                    onLoadSuccess()
                    prefetchNext()
                    return@launch
                }
                val landed = withTimeoutOrNull(
                    LOAD_MORE_TIMEOUT_MS) {
                    loadWithRetry(target, append = true, seq)
                }
                if (seq != state.loadSeq) return@launch
                when (landed) {
                    true -> {
                        onLoadSuccess()
                        saveCurrentCache()
                        prefetchNext()
                    }
                    null -> loadMoreError =
                        "Connection is slow. Try again."
                    else -> Unit // error already shown
                }
            } catch (e: CancellationException) {
                // Leaving Browse cancels us. Flag cleared in
                // finally; return resumes loadMore, page kept.
                throw e
            } finally {
                if (state.loadMoreJob === job) {
                    state.loadMoreJob = null
                    loadingMore = false
                }
            }
        }
        state.loadMoreJob = job
        loadJob = job
    }

    val filtersActive = query.isNotBlank() || selectedGenres.isNotEmpty() ||
        status != null || proofread != null ||
        minCh.isNotBlank() || maxCh.isNotBlank() || sort != "updated"
    val activeCount = activeFilterCount(
        selectedGenres, status, minCh, maxCh, sort, proofread)

    /** Clear the dropdown picks only. The search text stays,
     *  and the search runs again with no filters on it. */
    fun clearFilters() {
        searchJob?.cancel()
        selectedGenres = emptySet(); status = null; proofread = null
        minCh = ""; maxCh = ""; sort = "updated"
        openMenu = null
        reload()
    }

    fun clearAll() {
        searchJob?.cancel()
        query = ""; selectedGenres = emptySet(); status = null
        proofread = null
        minCh = ""; maxCh = ""; sort = "updated"
        openMenu = null
        reload()
    }

    // First visit: the last saved Browse result shows at
    // once, picks and all, and fresh books load behind it.
    // A return from Detail keeps query, results, picks, and
    // scroll exactly as they were (defect 8). An author
    // search set from a book page wins over the saved picks.
    LaunchedEffect(Unit) {
        // Return after leaving mid-load: composition scope
        // cancelled the job, but loading stayed true and
        // loadedOnce blocked a retry. That left Browse on
        // "Loading books" until app restart. Restart here.
        if (state.loadedOnce && loadingMore &&
            state.loadMoreJob?.isActive != true &&
            books.isNotEmpty()) {
            // Died mid next-page: resume that page. Books,
            // scroll, and loaded pages stay as they were.
            loadingMore = false
            loadMore()
        } else if (state.loadedOnce &&
            state.loadJob?.isActive != true &&
            (books.isEmpty() && error == null || refreshing)
        ) {
            reload(scrollToTop = false)
        }
        if (!state.loadedOnce) {
            state.loadedOnce = true
            val untouched = state.searchRequest == 0 &&
                query.isBlank() && selectedGenres.isEmpty() &&
                status == null && proofread == null && minCh.isBlank() &&
                maxCh.isBlank() && sort == "updated"
            if (untouched) {
                val latest = runCatching {
                    app.repository.latestCachedBrowse()
                }.getOrNull()
                if (latest != null) {
                    applySnapshot(latest, restorePicks = true)
                    loading = false
                }
            }
            reload(scrollToTop = false)
        }
        // Genre names load in the background. They never
        // delay the books. A failure only leaves the menu
        // empty until the next visit.
        if (genres.isEmpty()) {
            val keyAtStart = currentKey()
            val found = runCatching { app.repository.genres() }
                .getOrNull()
            if (!found.isNullOrEmpty()) {
                genres = found
                if ((books.isNotEmpty() || showingSaved) &&
                    currentKey() == keyAtStart
                ) {
                    saveCurrentCache()
                }
            }
        }
    }
    // Author shelf: another screen set the query and asked for a run.
    LaunchedEffect(state.searchRequest) {
        if (state.searchRequest > 0) {
            state.loadedOnce = true
            reload()
        }
    }
    // Smooth infinite scroll (Zen, 2026-12-07): the next
    // page loads on its own when the last rows come into
    // view, three rows ahead, so scrolling never waits at
    // a button. The footer keeps a button as a fallback
    // and shows the loading state in a fixed-height row,
    // so the grid does not jump when a page lands.
    val einkBrowse = LocalEink.current
    val browseWidthDp = LocalConfiguration.current.screenWidthDp
    val shouldLoadMore by remember(appSettings.autoLoadMore, einkBrowse) {
        derivedStateOf {
            shouldLoadMore(
                // E-ink pages by button. Nothing loads on its own
                // while paging; the Load more button stays.
                autoLoad = appSettings.autoLoadMore && !einkBrowse,
                lastVisibleIndex = state.gridState.layoutInfo
                    .visibleItemsInfo.lastOrNull()?.index ?: -1,
                columns = browseColumnCount(browseWidthDp),
                itemCount = books.size,
                page = page,
                totalPages = totalPages,
                loading = loading || refreshing,
                loadingMore = loadingMore,
                searching = query.isNotBlank(),
                hasError = loadMoreError != null,
            )
        }
    }
    LaunchedEffect(shouldLoadMore) {
        if (shouldLoadMore) loadMore()
    }
    val searchFocus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(state.focusRequest) {
        if (state.focusRequest > 0) {
            runCatching { searchFocus.requestFocus() }
        }
    }

    val sidePad = (pagePaddingDp(
        LocalConfiguration.current.screenWidthDp) - 4).dp
    Column(Modifier.fillMaxSize()) {
        // Row one: search. Then two rows of two dropdowns:
        // Genre and Status, Proofread and Sort. Four in one
        // row at 360dp would cut every value short. Two per
        // row gives each about 164dp, so full words fit.
        // Each dropdown is 52dp tall, so the tap target is
        // big. The side padding is 12dp, the same as the grid.
        OutlinedTextField(
            value = query,
            onValueChange = { text ->
                query = text
                searchJob?.cancel()
                searchJob = scope.launch {
                    delay(250) // Wait for typing to stop. Saved matches show first.
                    reload()
                }
            },
            placeholder = { Text("Search title or author") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = {
                        // Cancel the waiting search first, or it
                        // fires after the clear and puts the old
                        // results back under an empty search box.
                        searchJob?.cancel()
                        query = ""; reload()
                    }) {
                        Icon(Icons.Filled.Clear, contentDescription = "Clear search")
                    }
                }
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = {
                searchJob?.cancel()
                keyboard?.hide()
                reload()
            }),
            modifier = Modifier.fillMaxWidth()
                .padding(start = sidePad, end = sidePad, top = 12.dp, bottom = 8.dp)
                .height(52.dp).focusRequester(searchFocus)
                .semantics { contentDescription = "Search title or author" },
        )

        Row(
            Modifier.fillMaxWidth()
                .padding(horizontal = sidePad)
                .semantics {
                    // The count has no row of its own now. A
                    // screen reader still hears it here.
                    if (!loading && error == null) {
                        contentDescription = resultSummary(query, books, total)
                    }
                },
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Genre: pick many. The menu stays open while
            // picking. Done, a tap outside, or Back closes it.
            FilterDropdown(
                category = "Genre",
                value = genreDropdownLabel(selectedGenres),
                active = selectedGenres.isNotEmpty(),
                expanded = openMenu == "genre",
                onExpandedChange = {
                    // Closing any way applies the picks once.
                    if (!it && openMenu == "genre") reload()
                    openMenu = if (it) "genre" else null
                },
                semanticsLabel = "Genre, " +
                    genreWords(selectedGenres) + ", tap to change",
                modifier = Modifier.weight(1f),
            ) {
                if (genres.isEmpty()) {
                    DropdownMenuItem(
                        text = { Text("No genres yet") },
                        onClick = {},
                        enabled = false,
                        modifier = Modifier
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                            .heightIn(min = 48.dp),
                    )
                } else {
                    MenuChoice(
                        label = "All genres",
                        picked = selectedGenres.isEmpty(),
                        role = Role.RadioButton,
                    ) {
                        // Picks wait for Done: one load for
                        // the whole selection, not one a tap.
                        selectedGenres = emptySet()
                    }
                    HorizontalDivider(
                        modifier = Modifier.padding(
                            horizontal = 8.dp, vertical = 4.dp),
                        color = MaterialTheme.colorScheme.outline)
                    genres.forEach { genre ->
                        MenuChoice(
                            label = genre,
                            picked = genre in selectedGenres,
                            role = Role.Checkbox,
                        ) {
                            selectedGenres = if (genre in selectedGenres)
                                selectedGenres - genre
                                else selectedGenres + genre
                        }
                    }
                    HorizontalDivider(
                        modifier = Modifier.padding(
                            horizontal = 8.dp, vertical = 4.dp),
                        color = MaterialTheme.colorScheme.outline)
                    DropdownMenuItem(
                        text = {
                            Text(
                                "Done",
                                color = MaterialTheme.colorScheme.primary)
                        },
                        onClick = { openMenu = null; reload() },
                        modifier = Modifier
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                            .heightIn(min = 48.dp),
                    )
                }
                if (activeCount > 0) {
                    ClearFiltersItem { clearFilters() }
                }
            }

            // Status: pick one. Picking closes the menu.
            FilterDropdown(
                category = "Status",
                value = statusDropdownLabel(status),
                active = status != null,
                expanded = openMenu == "status",
                onExpandedChange = { openMenu = if (it) "status" else null },
                semanticsLabel = "Status, " +
                    statusDropdownLabel(status) + ", tap to change",
                modifier = Modifier.weight(1f),
            ) {
                MenuChoice("Any", status == null, Role.RadioButton) {
                    status = null; openMenu = null; reload()
                }
                listOf(
                    "ongoing" to "Ongoing",
                    "completed" to "Completed",
                    "unknown" to "Not known",
                ).forEach { (value, label) ->
                    MenuChoice(label, status == value, Role.RadioButton) {
                        status = value; openMenu = null; reload()
                    }
                }
                if (activeCount > 0) {
                    HorizontalDivider(
                        modifier = Modifier.padding(
                            horizontal = 8.dp, vertical = 4.dp),
                        color = MaterialTheme.colorScheme.outline)
                    ClearFiltersItem { clearFilters() }
                }
            }

        }

        Row(
            Modifier.fillMaxWidth()
                .padding(start = sidePad, end = sidePad, top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Proofread: pick one. Picking closes the menu and
            // loads page one again, so scroll starts at the top.
            FilterDropdown(
                category = "Proofread",
                value = proofreadDropdownLabel(proofread),
                active = proofread != null,
                expanded = openMenu == "proofread",
                onExpandedChange = {
                    openMenu = if (it) "proofread" else null
                },
                semanticsLabel = "Proofread, " +
                    proofreadDropdownLabel(proofread) +
                    ", tap to change",
                modifier = Modifier.weight(1f),
            ) {
                MenuChoice("All", proofread == null, Role.RadioButton) {
                    proofread = null; openMenu = null; reload()
                }
                listOf(
                    "started" to "Proofread started",
                    "full" to "Fully proofread",
                    "none" to "Not proofread yet",
                ).forEach { (value, label) ->
                    MenuChoice(
                        label, proofread == value, Role.RadioButton,
                    ) {
                        proofread = value; openMenu = null; reload()
                    }
                }
                if (activeCount > 0) {
                    HorizontalDivider(
                        modifier = Modifier.padding(
                            horizontal = 8.dp, vertical = 4.dp),
                        color = MaterialTheme.colorScheme.outline)
                    ClearFiltersItem { clearFilters() }
                }
            }

            // Sort: pick one, and the chapter range is in
            // this menu too.
            FilterDropdown(
                category = sortCategoryLabel(minCh, maxCh),
                value = sortDropdownLabel(sort),
                active = sort != "updated" ||
                    minCh.isNotBlank() || maxCh.isNotBlank(),
                expanded = openMenu == "sort",
                onExpandedChange = { openMenu = if (it) "sort" else null },
                semanticsLabel = "Sort, " + sortWords(sort) +
                    ", chapters " + chapterRangeWords(minCh, maxCh) +
                    ", tap to change",
                modifier = Modifier.weight(1f),
            ) {
                listOf(
                    "updated" to "Updated",
                    "chapters" to "Most chapters",
                    "title" to "Title A to Z",
                ).forEach { (value, label) ->
                    MenuChoice(label, sort == value, Role.RadioButton) {
                        sort = value; openMenu = null; reload()
                    }
                }
                HorizontalDivider(
                    modifier = Modifier.padding(
                        horizontal = 8.dp, vertical = 4.dp),
                    color = MaterialTheme.colorScheme.outline)
                Column(
                    Modifier.width(248.dp)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                ) {
                    Text(
                        "Chapters",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme
                            .onSurfaceVariant,
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = minCh,
                            onValueChange = {
                                minCh = it.filter(Char::isDigit)
                                searchJob?.cancel()
                                searchJob = scope.launch {
                                    delay(600); reload()
                                }
                            },
                            placeholder = { Text("Min") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Number,
                                imeAction = ImeAction.Next),
                            modifier = Modifier.weight(1f).height(48.dp)
                                .semantics {
                                    contentDescription =
                                        "At least chapters"
                                },
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "to",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme
                                .onSurfaceVariant,
                        )
                        Spacer(Modifier.width(8.dp))
                        OutlinedTextField(
                            value = maxCh,
                            onValueChange = {
                                maxCh = it.filter(Char::isDigit)
                                searchJob?.cancel()
                                searchJob = scope.launch {
                                    delay(600); reload()
                                }
                            },
                            placeholder = { Text("Max") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Number,
                                imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = {
                                searchJob?.cancel()
                                keyboard?.hide()
                                openMenu = null
                                reload()
                            }),
                            modifier = Modifier.weight(1f).height(48.dp)
                                .semantics {
                                    contentDescription =
                                        "At most chapters"
                                },
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Leave blank for no limit.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme
                            .onSurfaceVariant,
                    )
                }
                if (activeCount > 0) {
                    HorizontalDivider(
                        modifier = Modifier.padding(
                            horizontal = 8.dp, vertical = 4.dp),
                        color = MaterialTheme.colorScheme.outline)
                    ClearFiltersItem { clearFilters() }
                }
            }
        }

        // Plain offline note. Saved books stay under it.
        // The full error screen only shows when nothing is
        // saved and nothing is on screen.
        if (offlineNote != null) {
            val noteShape = RoundedCornerShape(
                if (LocalEink.current) 0.dp else House.Radius)
            Row(
                Modifier.fillMaxWidth()
                    .padding(start = sidePad, end = sidePad, top = 8.dp)
                    .clip(noteShape)
                    .background(
                        MaterialTheme.colorScheme.surfaceVariant)
                    .border(
                        1.dp, MaterialTheme.colorScheme.outline,
                        noteShape)
                    .padding(start = 12.dp, end = 4.dp,
                        top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    offlineNote!!,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                HouseTextButton(
                    onClick = { reload(scrollToTop = false) },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text("Try again") }
                if (authError) {
                    HouseTextButton(
                        onClick = onSignInAgain,
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) { Text("Sign in again") }
                }
            }
        }

        Box(Modifier.weight(1f)) {
            when {
                // Books on screen win over loading and error.
                // A slow update never blanks the grid.
                books.isNotEmpty() -> BoxWithConstraints(
                    Modifier.fillMaxSize()) {
                    // 3 books per row on a phone (Zen, 2026-12-07).
                    // Wider screens get more columns at the same
                    // cover width. See browseColumnCount.
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(
                            browseColumnCount(maxWidth.value.toInt())),
                        // E-ink: no drag scroll and no momentum.
                        // The Previous/Next page buttons below
                        // replace the whole page in one update.
                        userScrollEnabled = !LocalEink.current,
                        flingBehavior = einkFlingBehavior(),
                        contentPadding = PaddingValues(
                            start = sidePad, end = sidePad,
                            // Bottom space clears the floating
                            // continue button.
                            top = 8.dp, bottom = 96.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        state = state.gridState,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(books, key = { it.id }) { book ->
                            BookGridCard(book) { onOpenBook(book.id) }
                        }
                        if (query.isBlank() && books.isNotEmpty()) {
                            // Footer spans the full row. Fixed
                            // height, so a landing page does
                            // not make the grid jump.
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                Box(
                                    Modifier.fillMaxWidth()
                                        .heightIn(min = 64.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    when {
                                        loadingMore -> Row(
                                            verticalAlignment =
                                                Alignment.CenterVertically,
                                        ) {
                                            if (!LocalEink.current) {
                                                CircularProgressIndicator(
                                                    modifier =
                                                        Modifier.size(24.dp),
                                                    color = MaterialTheme
                                                        .colorScheme.primary,
                                                )
                                                Spacer(Modifier.width(12.dp))
                                            }
                                            Text(
                                                "Loading more books",
                                                style = MaterialTheme
                                                    .typography.bodyLarge,
                                                color = MaterialTheme
                                                    .colorScheme
                                                    .onSurfaceVariant,
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            HouseTextButton(
                                                onClick = {
                                                    cancelLoadMore()
                                                },
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp),
                                            ) { Text("Cancel") }
                                        }
                                        loadMoreError != null -> Column(
                                            horizontalAlignment =
                                                Alignment.CenterHorizontally,
                                        ) {
                                            Text(
                                                loadMoreError!!,
                                                style = MaterialTheme
                                                    .typography.bodyLarge,
                                                color = MaterialTheme
                                                    .colorScheme.error,
                                            )
                                            Row {
                                                HouseTextButton(
                                                    onClick = { loadMore() },
                                                    modifier = Modifier
                                                        .heightIn(min = 48.dp),
                                                ) { Text("Try again") }
                                                if (authError) {
                                                    Spacer(Modifier.width(8.dp))
                                                    HouseTextButton(
                                                        onClick =
                                                            onSignInAgain,
                                                        modifier = Modifier
                                                            .heightIn(
                                                                min = 48.dp),
                                                    ) {
                                                        Text("Sign in again")
                                                    }
                                                }
                                            }
                                        }
                                        page < totalPages ->
                                            id.zayi.reader.ui.common
                                                .PrimaryAction("Load more") {
                                                    loadMore()
                                                }
                                        total > books.size -> Text(
                                            "Showing %,d of %,d books"
                                                .format(books.size, total),
                                            style = MaterialTheme
                                                .typography.bodyMedium,
                                            color = MaterialTheme
                                                .colorScheme
                                                .onSurfaceVariant,
                                        )
                                        total > BROWSE_PAGE_SIZE -> Text(
                                            "All %,d books shown"
                                                .format(total),
                                            style = MaterialTheme
                                                .typography.bodyMedium,
                                            color = MaterialTheme
                                                .colorScheme
                                                .onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                loading && !showingSaved ->
                    LoadingState("Loading books")
                error != null && !showingSaved -> ErrorState(
                    error!!, onRetry = { reload() },
                    onSignInAgain = if (authError) onSignInAgain else null,
                )
                else -> EmptyState(
                    if (query.isBlank()) "No books match" else "No matches",
                    if (query.isBlank())
                        "Change Genre, Status, Proofread, or Sort above, or clear them."
                    else "Try fewer words. Spelling does not need to be exact.",
                    actionLabel = if (filtersActive) "Clear all" else null,
                    onAction = if (filtersActive) ({ clearAll() }) else null,
                )
            }
            // Saved books are up and fresh ones load behind
            // them. A small pill says so. It floats over the
            // grid, so the books never jump. No spinner on
            // e-ink, only words.
            if (refreshing && (books.isNotEmpty() || showingSaved)) {
                val pillShape = RoundedCornerShape(
                    if (LocalEink.current) 0.dp else House.Radius)
                Row(
                    Modifier.align(Alignment.TopEnd)
                        .padding(12.dp)
                        .clip(pillShape)
                        .background(MaterialTheme.colorScheme.surface)
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.outline,
                            pillShape)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (!LocalEink.current) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(
                        "Updating books",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme
                            .colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        if (LocalEink.current && books.isNotEmpty()) {
            val gridState = state.gridState
            val canBack by remember {
                derivedStateOf { gridState.canScrollBackward }
            }
            val canForward by remember {
                derivedStateOf { gridState.canScrollForward }
            }
            Row(
                Modifier.fillMaxWidth()
                    // End space clears the floating continue button.
                    .padding(start = 12.dp, end = 92.dp, top = 8.dp,
                        bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                HouseTextButton(
                    onClick = {
                        scope.launch {
                            gridState.scrollToItem(
                                browsePageTarget(
                                    firstVisible =
                                        gridState.firstVisibleItemIndex,
                                    visibleCount = gridState.layoutInfo
                                        .visibleItemsInfo.size,
                                    itemCount = books.size,
                                    forward = false,
                                ))
                        }
                    },
                    enabled = canBack,
                    modifier = Modifier.weight(1f),
                ) { Text("Previous page") }
                HouseTextButton(
                    onClick = {
                        scope.launch {
                            gridState.scrollToItem(
                                browsePageTarget(
                                    firstVisible =
                                        gridState.firstVisibleItemIndex,
                                    visibleCount = gridState.layoutInfo
                                        .visibleItemsInfo.size,
                                    itemCount = books.size,
                                    forward = true,
                                ))
                        }
                    },
                    enabled = canForward,
                    modifier = Modifier.weight(1f),
                ) { Text("Next page") }
            }
        }
    }
}

/**
 * One category dropdown in the row. The top line is the
 * category. The line under it is the picked value. A down
 * arrow says it opens. When a pick is on, the border and the
 * value turn accent, so the state reads at a glance. The
 * whole control is 52dp tall. A screen reader hears the
 * category, the full value, and that a tap changes it.
 */
@Composable
private fun FilterDropdown(
    category: String,
    value: String,
    active: Boolean,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    semanticsLabel: String,
    modifier: Modifier = Modifier,
    menu: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(
        if (LocalEink.current) 0.dp else House.Radius)
    Box(modifier) {
        Row(
            Modifier.fillMaxWidth().height(52.dp).clip(shape)
                .background(
                    if (expanded)
                        MaterialTheme.colorScheme.surfaceVariant
                    else MaterialTheme.colorScheme.surface)
                .border(
                    1.dp,
                    if (active) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.outline,
                    shape)
                .clickable(role = Role.Button) {
                    onExpandedChange(!expanded)
                }
                .semantics(mergeDescendants = true) {
                    contentDescription = semanticsLabel
                }
                .padding(start = 10.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    category,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1, softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    value,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (active)
                        MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1, softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                Icons.Filled.KeyboardArrowDown,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }
        HouseMenu(
            expanded = expanded,
            onDismissRequest = { onExpandedChange(false) },
            // Cap the height so a long genre list opens under
            // its dropdown and scrolls, instead of covering
            // the search row (seen on the Realme, 1.13.5).
            modifier = Modifier.heightIn(max = 520.dp),
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            content = menu,
        )
    }
}

/**
 * One pick in a dropdown menu. A tick marks the picked
 * value. The empty space keeps every word in line. Each
 * pick is at least 48dp tall. A screen reader hears the
 * picked state and the role: tick box for genre, one-of
 * for status and sort.
 */
@Composable
private fun MenuChoice(
    label: String, picked: Boolean, role: Role, onClick: () -> Unit,
) {
    DropdownMenuItem(
        text = {
            Text(
                label,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1, softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        },
        onClick = onClick,
        leadingIcon = {
            if (picked) {
                Icon(
                    Icons.Filled.Check, contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
            } else {
                Spacer(Modifier.size(20.dp))
            }
        },
        colors = MenuDefaults.itemColors(
            textColor = MaterialTheme.colorScheme.onSurface,
        ),
        // Menu rows are boxes too: inset 8dp, with 4dp
        // above and below, so rows never touch.
        modifier = Modifier
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .heightIn(min = if (LocalEink.current) 56.dp else 48.dp)
            .semantics {
                this.role = role
                selected = picked
            },
    )
}

/** Clear every dropdown pick. It sits in each menu, so the
 *  row itself never changes width when filters turn on. */
@Composable
private fun ClearFiltersItem(onClick: () -> Unit) {
    DropdownMenuItem(
        text = { Text("Clear filters") },
        onClick = onClick,
        colors = MenuDefaults.itemColors(
            textColor = MaterialTheme.colorScheme.onSurface,
        ),
        modifier = Modifier
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .heightIn(min = if (LocalEink.current) 56.dp else 48.dp),
    )
}

/**
 * Where an e-ink Browse page jump lands. One jump moves by the
 * number of books on screen, so no book is skipped and none is
 * shown twice, and it never lands past either end.
 */
fun browsePageTarget(
    firstVisible: Int, visibleCount: Int, itemCount: Int,
    forward: Boolean,
): Int {
    if (itemCount <= 0) return 0
    val step = visibleCount.coerceAtLeast(1)
    return if (forward) {
        (firstVisible + step).coerceAtMost(itemCount - 1)
    } else {
        (firstVisible - step).coerceAtLeast(0)
    }
}

/** Hard bound for one next-page load, retries inside.
 *  Past this the footer shows Try again, not a spinner. */
const val LOAD_MORE_TIMEOUT_MS: Long = 18_000L

/** Waits between Browse retries. Three tries in all. */
val BROWSE_RETRY_DELAYS_MS: List<Long> = listOf(1000L, 3000L)

/** Wait before the next try. The last wait repeats. */
fun browseRetryDelayMs(attempt: Int): Long =
    BROWSE_RETRY_DELAYS_MS.getOrElse(attempt) {
        BROWSE_RETRY_DELAYS_MS.last()
    }

/**
 * Retry only what time can fix: a slow or dropped
 * connection and a server error. A refused sign-in and
 * other client errors fail at once, in plain words.
 */
fun shouldRetryBrowse(e: Throwable): Boolean = when (e) {
    is ApiException -> e.code == 0 || e.code >= 500
    is java.io.IOException -> true
    else -> false
}

/**
 * Auto-load the next Browse page when the visible rows get
 * within three rows (9 books at 3 per row) of the end.
 * Never while loading, never past the last page, and never
 * during search: search answers in one page. A failed page
 * does not retry on its own; the footer button retries.
 */
fun shouldLoadMore(
    autoLoad: Boolean = true,
    lastVisibleIndex: Int,
    itemCount: Int,
    page: Int,
    totalPages: Long,
    loading: Boolean,
    loadingMore: Boolean,
    searching: Boolean,
    hasError: Boolean = false,
    columns: Int = 3,
): Boolean =
    autoLoad && !searching && !loading && !loadingMore && !hasError &&
        itemCount > 0 && page < totalPages &&
        // Three rows from the end, at any column count.
        lastVisibleIndex >= itemCount - maxOf(9, columns * 3)

/**
 * Browse columns for the width on offer. A phone gets 3 books
 * per row (Zen, 2026-12-07), even a narrow one. Wider screens
 * add columns so a cover stays near the phone width instead
 * of growing: about 5 at 600dp, 7 at 840dp, 9 at 1024dp.
 */
fun browseColumnCount(widthDp: Int): Int =
    maxOf(3, (widthDp - 16) / 112)

/**
 * Search results narrowed by the Browse filters, so a filter set
 * before searching still means the same thing during search.
 * Genre: the book must carry every picked genre. Status and the
 * chapter range match the Browse rules. Sort matches Browse.
 */
fun filterSearchResults(
    books: List<BookCard>,
    genres: Set<String>,
    status: String?,
    minCh: Long?,
    maxCh: Long?,
    sort: String,
    proofread: String? = null,
): List<BookCard> {
    val filtered = books.filter { book ->
        (genres.isEmpty() || book.genres.containsAll(genres)) &&
            (status == null || book.status.equals(status, ignoreCase = true)) &&
            (minCh == null || book.chapters >= minCh) &&
            (maxCh == null || book.chapters <= maxCh) &&
            proofreadMatches(book, proofread)
    }
    return when (sort) {
        "chapters" -> filtered.sortedByDescending { it.chapters }
        "title" -> filtered.sortedBy { it.title.lowercase() }
        else -> filtered
    }
}

/**
 * How many dropdown picks are on. Each picked genre counts.
 * Status counts unless it is Any. Sort counts unless it is
 * Updated, the default. Each chapter limit counts. The
 * search text does not count. It stays visible in its own
 * row. The count only decides if Clear filters shows.
 */
fun activeFilterCount(
    selectedGenres: Set<String>,
    status: String?,
    minCh: String,
    maxCh: String,
    sort: String,
    proofread: String? = null,
): Int =
    selectedGenres.size +
        (if (status != null) 1 else 0) +
        (if (proofread != null) 1 else 0) +
        (if (sort != "updated") 1 else 0) +
        (if (minCh.isNotBlank()) 1 else 0) +
        (if (maxCh.isNotBlank()) 1 else 0)

/** Genre dropdown value: All, one name, or first name plus
 *  how many more. The first name is in letter order, so
 *  the label does not jump as genres are picked. */
fun genreDropdownLabel(selectedGenres: Set<String>): String =
    when (selectedGenres.size) {
        0 -> "All"
        1 -> selectedGenres.first()
        else -> selectedGenres.sorted().first() +
            " +" + (selectedGenres.size - 1)
    }

/** Genre value in full words, for a screen reader. */
fun genreWords(selectedGenres: Set<String>): String =
    if (selectedGenres.isEmpty()) "all genres"
    else selectedGenres.sorted().joinToString(" and ")

/** Status dropdown value. The menu uses the same words. */
fun statusDropdownLabel(status: String?): String = when (status) {
    "ongoing" -> "Ongoing"
    "completed" -> "Completed"
    "unknown" -> "Not known"
    else -> "Any"
}

/**
 * Sort dropdown value, short so it fits one third of a
 * phone row. The menu spells the same picks out in full:
 * Updated, Most chapters, Title A to Z.
 */
fun sortDropdownLabel(sort: String): String = when (sort) {
    "chapters" -> "Chapters"
    "title" -> "Title A–Z"
    else -> "Updated"
}

/** Sort value in full words, for a screen reader. */
fun sortWords(sort: String): String = when (sort) {
    "chapters" -> "most chapters first"
    "title" -> "title A to Z"
    else -> "recently updated first"
}

/**
 * Sort category line. Plain Sort with no chapter limit.
 * With a limit, the range rides on the category line, so
 * it stays visible while the menu is closed.
 */
fun sortCategoryLabel(minCh: String, maxCh: String): String {
    val range = chapterRangeShort(minCh, maxCh)
    return if (range.isEmpty()) "Sort" else "Sort · $range"
}

/** Chapter range, short: 100–500 ch., 100+ ch., up to 500 ch. */
fun chapterRangeShort(minCh: String, maxCh: String): String =
    when {
        minCh.isNotBlank() && maxCh.isNotBlank() ->
            "$minCh–$maxCh ch."
        minCh.isNotBlank() -> "$minCh+ ch."
        maxCh.isNotBlank() -> "up to $maxCh ch."
        else -> ""
    }

/** Chapter range in full words, for a screen reader. */
fun chapterRangeWords(minCh: String, maxCh: String): String =
    when {
        minCh.isNotBlank() && maxCh.isNotBlank() ->
            "$minCh to $maxCh"
        minCh.isNotBlank() -> "at least $minCh"
        maxCh.isNotBlank() -> "at most $maxCh"
        else -> "any number"
    }

/**
 * The book count in words. It has no row of its own in the
 * two-row header, so a screen reader hears it on the
 * dropdown row. Fuzzy search can return unrelated books
 * for gibberish. Say so plainly.
 */
fun resultSummary(query: String, books: List<BookCard>, total: Long): String =
    when {
        query.isNotBlank() && books.isNotEmpty() &&
            books.none { book ->
                query.trim().split(Regex("\\s+"))
                    .filter { it.length > 2 }
                    .any { word ->
                        book.title.contains(word, ignoreCase = true) ||
                            (book.author?.contains(word, ignoreCase = true)
                                == true)
                    }
            } -> "No exact matches. Closest books below."
        total <= 0L -> "No books"
        books.size.toLong() < total ->
            "Showing %,d of %,d books".format(books.size, total)
        total == 1L -> "1 book"
        else -> "%,d books".format(total)
    }

/**
 * Proofread dropdown value. The menu uses the same words.
 * All means no proofread filter.
 */
fun proofreadDropdownLabel(proofread: String?): String =
    when (proofread) {
        "started" -> "Proofread started"
        "full" -> "Fully proofread"
        "none" -> "Not proofread yet"
        else -> "All"
    }

/**
 * Does a book fit the proofread pick? Search results narrow
 * on the device with the same rules the server uses for
 * Browse: started is some but not all chapters, full is
 * every chapter, none is zero. A book with no proofread
 * facts fits no pick. The app never guesses.
 */
fun proofreadMatches(book: BookCard, proofread: String?): Boolean {
    val done = book.proofreadChapters
    val total = book.proofreadTotal
    return when (proofread) {
        null -> true
        "started" -> done != null && done > 0 &&
            !(total != null && total > 0 && done >= total)
        "full" -> done != null && total != null &&
            total > 0 && done >= total
        "none" -> done != null && done <= 0
        else -> true
    }
}
