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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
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
import androidx.compose.ui.platform.LocalContext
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
import id.zayi.reader.data.api.isAuthError
import id.zayi.reader.data.api.plainErrorMessage
import id.zayi.reader.ui.House
import id.zayi.reader.ui.LocalEink
import id.zayi.reader.ui.common.BookGridCard
import id.zayi.reader.ui.common.EmptyState
import id.zayi.reader.ui.common.ErrorState
import id.zayi.reader.ui.common.LoadingState
import id.zayi.reader.ui.common.houseButtonShape
import id.zayi.reader.ui.common.HouseTextButton
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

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
    var minCh by mutableStateOf("")
    var maxCh by mutableStateOf("")
    var sort by mutableStateOf("updated")
    var books by mutableStateOf<List<BookCard>>(emptyList())
    var page by mutableIntStateOf(1)
    var totalPages by mutableLongStateOf(1)
    var total by mutableLongStateOf(0)
    var loading by mutableStateOf(true)
    var loadingMore by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)
    var authError by mutableStateOf(false)
    var loadMoreError by mutableStateOf<String?>(null)
    var loadedOnce by mutableStateOf(false)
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
 * Search uses the server fuzzy search, so a typo still finds the book.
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
    var minCh by state::minCh
    var maxCh by state::maxCh
    var sort by state::sort
    var books by state::books
    var page by state::page
    var totalPages by state::totalPages
    var total by state::total
    var loading by state::loading
    var loadingMore by state::loadingMore
    var error by state::error
    var authError by state::authError
    var loadMoreError by state::loadMoreError
    var searchJob by remember { mutableStateOf<Job?>(null) }
    var openMenu by remember { mutableStateOf<String?>(null) }

    suspend fun loadPage(targetPage: Int, append: Boolean, seq: Int) {
        try {
            val (result, meta) = app.repository.browse(
                genres = selectedGenres.toList(), status = status,
                minCh = minCh.toLongOrNull(), maxCh = maxCh.toLongOrNull(),
                sort = sort, page = targetPage,
            )
            if (seq != state.loadSeq) return
            books = if (append) (books + result).distinctBy { it.id } else result
            totalPages = meta.totalPages
            total = meta.total
            if (meta.genres.isNotEmpty()) genres = meta.genres
            page = targetPage
            error = null
            authError = false
            loadMoreError = null
        } catch (e: Exception) {
            if (seq != state.loadSeq) return
            // Plain words only, and a failed Load more says so
            // instead of failing in silence.
            authError = isAuthError(e)
            if (append) loadMoreError = plainErrorMessage(e)
            else error = plainErrorMessage(e)
        }
    }

    suspend fun runSearch(text: String, seq: Int) {
        try {
            // The dropdown picks apply to search too. They
            // narrow the results, the same as in Browse.
            val found = filterSearchResults(
                app.repository.search(text),
                selectedGenres, status,
                minCh.toLongOrNull(), maxCh.toLongOrNull(), sort,
            )
            if (seq != state.loadSeq) return
            books = found
            totalPages = 1; page = 1; total = books.size.toLong()
            error = null; authError = false; loadMoreError = null
        } catch (e: Exception) {
            if (seq != state.loadSeq) return
            authError = isAuthError(e)
            error = plainErrorMessage(e)
        }
    }

    fun reload() {
        scope.launch {
            val seq = ++state.loadSeq
            loading = true
            loadingMore = false
            loadMoreError = null
            // A filter or search change starts again at the
            // top with page one. The old scroll place belongs
            // to the old list.
            runCatching { state.gridState.scrollToItem(0) }
            if (query.isBlank()) {
                loadPage(1, append = false, seq)
            } else {
                runSearch(query.trim(), seq)
            }
            if (seq == state.loadSeq) loading = false
        }
    }

    /** Next page, once at a time. Auto-scroll calls this
     *  near the bottom; the footer button is the fallback. */
    fun loadMore() {
        if (loading || loadingMore || query.isNotBlank() ||
            page >= totalPages) return
        loadingMore = true
        loadMoreError = null
        scope.launch {
            val seq = ++state.loadSeq
            loadPage(page + 1, append = true, seq)
            if (seq == state.loadSeq) loadingMore = false
        }
    }

    val filtersActive = query.isNotBlank() || selectedGenres.isNotEmpty() ||
        status != null || minCh.isNotBlank() || maxCh.isNotBlank() || sort != "updated"
    val activeCount = activeFilterCount(
        selectedGenres, status, minCh, maxCh, sort)

    /** Clear the dropdown picks only. The search text stays,
     *  and the search runs again with no filters on it. */
    fun clearFilters() {
        searchJob?.cancel()
        selectedGenres = emptySet(); status = null
        minCh = ""; maxCh = ""; sort = "updated"
        openMenu = null
        reload()
    }

    fun clearAll() {
        searchJob?.cancel()
        query = ""; selectedGenres = emptySet(); status = null
        minCh = ""; maxCh = ""; sort = "updated"
        openMenu = null
        reload()
    }

    // First visit loads. A return from Detail keeps query, results,
    // picks, and scroll exactly as they were (defect 8).
    LaunchedEffect(Unit) {
        if (!state.loadedOnce) {
            state.loadedOnce = true
            reload()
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
    val shouldLoadMore by remember(appSettings.autoLoadMore) {
        derivedStateOf {
            shouldLoadMore(
                autoLoad = appSettings.autoLoadMore,
                lastVisibleIndex = state.gridState.layoutInfo
                    .visibleItemsInfo.lastOrNull()?.index ?: -1,
                itemCount = books.size,
                page = page,
                totalPages = totalPages,
                loading = loading,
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
    LaunchedEffect(state.focusRequest) {
        if (state.focusRequest > 0) {
            runCatching { searchFocus.requestFocus() }
        }
    }

    Column(Modifier.fillMaxSize()) {
        // Row one: search. Row two: Genre, Status, Sort
        // dropdowns in one row, always visible. Two rows in
        // total, then the books. Search is 52dp tall. Each
        // dropdown is 52dp tall, so the tap target is big.
        // The side padding is 12dp, the same as the grid, so
        // the three dropdowns keep as much width as they can.
        OutlinedTextField(
            value = query,
            onValueChange = { text ->
                query = text
                searchJob?.cancel()
                searchJob = scope.launch {
                    delay(350) // Wait for typing to stop. Server does fuzzy match.
                    val seq = ++state.loadSeq
                    loading = true
                    runCatching { state.gridState.scrollToItem(0) }
                    if (text.isBlank()) {
                        loadPage(1, append = false, seq)
                    } else {
                        runSearch(text.trim(), seq)
                    }
                    if (seq == state.loadSeq) loading = false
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
            modifier = Modifier.fillMaxWidth()
                .padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 8.dp)
                .height(52.dp).focusRequester(searchFocus)
                .semantics { contentDescription = "Search title or author" },
        )

        Row(
            Modifier.fillMaxWidth()
                .padding(horizontal = 12.dp)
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
                onExpandedChange = { openMenu = if (it) "genre" else null },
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
                        selectedGenres = emptySet(); reload()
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
                            reload()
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
                        onClick = { openMenu = null },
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

            // Sort: pick one, and the chapter range is in
            // this menu too. A fourth control would make
            // all four too narrow to read on a phone.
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

        Box(Modifier.weight(1f)) {
            when {
                loading -> LoadingState("Loading books")
                error != null -> ErrorState(
                    error!!, onRetry = { reload() },
                    onSignInAgain = if (authError) onSignInAgain else null,
                )
                books.isEmpty() -> EmptyState(
                    if (query.isBlank()) "No books match" else "No matches",
                    if (query.isBlank())
                        "Change Genre, Status, or Sort above, or clear them."
                    else "Try fewer words. Spelling does not need to be exact.",
                    actionLabel = if (filtersActive) "Clear all" else null,
                    onAction = if (filtersActive) ({ clearAll() }) else null,
                )
                else -> BoxWithConstraints(Modifier.fillMaxSize()) {
                    // 3 books per row on a phone (Zen, 2026-12-07).
                    // Wider screens get more columns at the same
                    // cover width. See browseColumnCount.
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(
                            browseColumnCount(maxWidth.value.toInt())),
                        contentPadding = PaddingValues(
                            start = 12.dp, end = 12.dp,
                            top = 8.dp, bottom = 12.dp),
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
                                        page < totalPages -> Button(
                                            onClick = { loadMore() },
                                            shape = houseButtonShape(),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(
                                                    min = House.MinTarget),
                                        ) { Text("Load more") }
                                        total > books.size -> Text(
                                            "Showing %,d of %,d books"
                                                .format(books.size, total),
                                            style = MaterialTheme
                                                .typography.bodyMedium,
                                            color = MaterialTheme
                                                .colorScheme
                                                .onSurfaceVariant,
                                        )
                                        total > 60 -> Text(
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
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { onExpandedChange(false) },
            // Cap the height so a long genre list opens under
            // its dropdown and scrolls, instead of covering
            // the search row (seen on the Realme, 1.13.5).
            modifier = Modifier.heightIn(max = 520.dp),
            shape = shape,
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
            .heightIn(min = 48.dp)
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
            .heightIn(min = 48.dp),
    )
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
): Boolean =
    autoLoad && !searching && !loading && !loadingMore && !hasError &&
        itemCount > 0 && page < totalPages &&
        lastVisibleIndex >= itemCount - 9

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
): List<BookCard> {
    val filtered = books.filter { book ->
        (genres.isEmpty() || book.genres.containsAll(genres)) &&
            (status == null || book.status.equals(status, ignoreCase = true)) &&
            (minCh == null || book.chapters >= minCh) &&
            (maxCh == null || book.chapters <= maxCh)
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
): Int =
    selectedGenres.size +
        (if (status != null) 1 else 0) +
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
