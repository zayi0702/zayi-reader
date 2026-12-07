package id.zayi.reader.ui.browse

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
    /** Filter panel open or closed. Closed is the default, so
     *  Browse opens with search plus one filter bar row. The
     *  choice is kept here, so Back from a book returns to the
     *  panel as it was left. */
    var filtersExpanded by mutableStateOf(false)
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
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrowseScreen(
    state: BrowseState, onOpenBook: (Long) -> Unit,
    onSignInAgain: () -> Unit = {},
) {
    val context = LocalContext.current
    val app = context.applicationContext as ZayiApp
    val scope = rememberCoroutineScope()

    // All durable state is in [state]; only the debounce job is local.
    var query by state::query
    var genres by state::genres
    var selectedGenres by state::selectedGenres
    var status by state::status
    var minCh by state::minCh
    var maxCh by state::maxCh
    var sort by state::sort
    var filtersExpanded by state::filtersExpanded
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

    suspend fun loadPage(targetPage: Int, append: Boolean) {
        try {
            val (result, meta) = app.repository.browse(
                genres = selectedGenres.toList(), status = status,
                minCh = minCh.toLongOrNull(), maxCh = maxCh.toLongOrNull(),
                sort = sort, page = targetPage,
            )
            books = if (append) (books + result).distinctBy { it.id } else result
            totalPages = meta.totalPages
            total = meta.total
            if (meta.genres.isNotEmpty()) genres = meta.genres
            page = targetPage
            error = null
            authError = false
            loadMoreError = null
        } catch (e: Exception) {
            // Plain words only, and a failed Load more says so
            // instead of failing in silence.
            authError = isAuthError(e)
            if (append) loadMoreError = plainErrorMessage(e)
            else error = plainErrorMessage(e)
        }
    }

    suspend fun runSearch(text: String) {
        try {
            // Filters apply to search too, panel open or closed.
            // They narrow the results, the same as in Browse.
            books = filterSearchResults(
                app.repository.search(text),
                selectedGenres, status,
                minCh.toLongOrNull(), maxCh.toLongOrNull(), sort,
            )
            totalPages = 1; page = 1; total = books.size.toLong()
            error = null; authError = false; loadMoreError = null
        } catch (e: Exception) {
            authError = isAuthError(e)
            error = plainErrorMessage(e)
        }
    }

    fun reload() {
        scope.launch {
            loading = true
            loadMoreError = null
            if (query.isBlank()) loadPage(1, append = false) else runSearch(query.trim())
            loading = false
        }
    }

    val filtersActive = query.isNotBlank() || selectedGenres.isNotEmpty() ||
        status != null || minCh.isNotBlank() || maxCh.isNotBlank() || sort != "updated"
    val activeCount = activeFilterCount(
        selectedGenres, status, minCh, maxCh, sort)

    /** Clear the panel only. The search text stays, and the
     *  search runs again with no filters on it. */
    fun clearFilters() {
        searchJob?.cancel()
        selectedGenres = emptySet(); status = null
        minCh = ""; maxCh = ""; sort = "updated"
        reload()
    }

    fun clearAll() {
        searchJob?.cancel()
        query = ""; selectedGenres = emptySet(); status = null
        minCh = ""; maxCh = ""; sort = "updated"
        reload()
    }

    // First visit loads. A return from Detail keeps query, results,
    // filters, and scroll exactly as they were (defect 8).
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
    val searchFocus = remember { FocusRequester() }
    LaunchedEffect(state.focusRequest) {
        if (state.focusRequest > 0) {
            runCatching { searchFocus.requestFocus() }
        }
    }

    Column(Modifier.fillMaxSize()) {
        // Collapsible filters (Zen, 2026-12-07): closed, the
        // header is two rows. Search is row one. The filter bar
        // is row two, with the active filter count on it. Tap
        // the bar to open genre, status, sort, chapter range,
        // and Clear filters. Filters apply during search,
        // open or closed. This replaces the compact persistent
        // menu. Chip rows are 44dp tall, so every chip keeps a
        // 44dp tap target. Search is 52dp. Chapter fields 48dp.
        OutlinedTextField(
            value = query,
            onValueChange = { text ->
                query = text
                searchJob?.cancel()
                searchJob = scope.launch {
                    delay(350) // Wait for typing to stop. Server does fuzzy match.
                    loading = true
                    if (text.isBlank()) loadPage(1, append = false) else runSearch(text.trim())
                    loading = false
                }
            },
            placeholder = { Text("Search title or author") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = ""; reload() }) {
                        Icon(Icons.Filled.Clear, contentDescription = "Clear search")
                    }
                }
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            modifier = Modifier.fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp)
                .height(52.dp).focusRequester(searchFocus)
                .semantics { contentDescription = "Search title or author" },
        )

        // Row two when closed: the filter bar. The book count
        // sits on the same row, so the header stays two rows.
        Row(
            Modifier.fillMaxWidth()
                .padding(horizontal = 16.dp)
                .heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FilterBarToggle(
                expanded = filtersExpanded,
                activeCount = activeCount,
            ) { filtersExpanded = !filtersExpanded }
            Spacer(Modifier.width(12.dp))
            if (!loading && error == null) {
                Text(
                    resultSummary(query, books, total),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            } else {
                Spacer(Modifier.weight(1f))
            }
        }

        // The panel. E-ink opens at once, with no animation.
        // The panel scrolls on a short screen, so the grid
        // keeps some height in landscape.
        AnimatedVisibility(
            visible = filtersExpanded,
            enter = if (LocalEink.current) EnterTransition.None
                else expandVertically() + fadeIn(),
            exit = if (LocalEink.current) ExitTransition.None
                else shrinkVertically() + fadeOut(),
        ) {
            Column(
                Modifier.fillMaxWidth()
                    .heightIn(max = 320.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                if (genres.isNotEmpty()) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.height(44.dp),
                    ) {
                        item { FilterHeading("Genre") }
                        items(genres) { genre ->
                            CompactFilterChip(
                                label = genre,
                                selected = genre in selectedGenres,
                                role = Role.Checkbox,
                            ) {
                                selectedGenres = if (genre in selectedGenres)
                                    selectedGenres - genre
                                    else selectedGenres + genre
                                reload()
                            }
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                }
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.height(44.dp),
                ) {
                    item { FilterHeading("Status") }
                    item {
                        CompactFilterChip("Any", status == null,
                            Role.RadioButton) {
                            status = null; reload()
                        }
                    }
                    items(listOf("ongoing" to "Ongoing",
                        "completed" to "Completed",
                        "unknown" to "Not known")) { (value, label) ->
                        CompactFilterChip(label, status == value,
                            Role.RadioButton) {
                            status = value; reload()
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.height(44.dp),
                ) {
                    item { FilterHeading("Sort") }
                    items(listOf(
                        "updated" to "Updated",
                        "chapters" to "Most chapters",
                        "title" to "Title A to Z",
                    )) { (value, label) ->
                        CompactFilterChip(label, sort == value,
                            Role.RadioButton) {
                            sort = value; reload()
                        }
                    }
                }
                Row(
                    Modifier.fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FilterHeading("Chapters", widthDp = 68)
                    OutlinedTextField(
                        value = minCh,
                        onValueChange = {
                            minCh = it.filter(Char::isDigit)
                            // Same rule as the chips: it applies
                            // at once, after a short pause.
                            searchJob?.cancel()
                            searchJob = scope.launch {
                                delay(600); reload()
                            }
                        },
                        placeholder = { Text("Min") }, singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Next),
                        modifier = Modifier.weight(1f).height(48.dp)
                            .semantics {
                                contentDescription = "At least chapters"
                            },
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "to", style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                        placeholder = { Text("Max") }, singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Done),
                        modifier = Modifier.weight(1f).height(48.dp)
                            .semantics {
                                contentDescription = "At most chapters"
                            },
                    )
                }
                Row(
                    Modifier.fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = { clearFilters() },
                        enabled = activeCount > 0,
                        modifier = Modifier.heightIn(min = 44.dp),
                    ) { Text("Clear filters") }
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
                        "Tap Filters to change them, or clear them."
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
                        if (query.isBlank() && page < totalPages) {
                            // Load more spans the full row. In one
                            // 3-per-row cell it would be a stub.
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                Column {
                                    if (loadMoreError != null) {
                                        Text(
                                            loadMoreError!!,
                                            style = MaterialTheme.typography
                                                .bodyLarge,
                                            color = MaterialTheme.colorScheme
                                                .error,
                                        )
                                        if (authError) {
                                            TextButton(
                                                onClick = onSignInAgain,
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp),
                                            ) { Text("Sign in again") }
                                        }
                                        Spacer(Modifier.height(8.dp))
                                    }
                                    Button(
                                        onClick = {
                                            scope.launch {
                                                loadingMore = true
                                                loadPage(page + 1, append = true)
                                                loadingMore = false
                                            }
                                        },
                                        enabled = !loadingMore,
                                        shape = houseButtonShape(),
                                        modifier = Modifier.fillMaxWidth()
                                            .heightIn(min = House.MinTarget),
                                    ) {
                                        Text(
                                            if (loadingMore) "Loading"
                                            else "Load more")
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
 * The filter bar toggle: one 44dp target. It says Filters,
 * shows the active count in a badge when filters are on, and
 * points down when closed and up when open. The border turns
 * accent while filters are on, so the state reads at a glance
 * even before the badge number. A screen reader hears the
 * count and whether the panel is open.
 */
@Composable
private fun FilterBarToggle(
    expanded: Boolean, activeCount: Int, onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(
        if (LocalEink.current) 0.dp else House.Radius)
    Row(
        Modifier.height(44.dp).clip(shape)
            .background(
                if (expanded) MaterialTheme.colorScheme.surfaceVariant
                else MaterialTheme.colorScheme.surface)
            .border(
                1.dp,
                if (activeCount > 0) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.outline,
                shape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) {
                contentDescription = filterBarLabel(activeCount, expanded)
            }
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            Icons.Filled.Tune, contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.height(20.dp).width(20.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            "Filters", style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1, softWrap = false,
        )
        if (activeCount > 0) {
            Spacer(Modifier.width(8.dp))
            Box(
                Modifier.clip(
                    RoundedCornerShape(
                        if (LocalEink.current) 0.dp else 6.dp))
                    .background(MaterialTheme.colorScheme.primary)
                    .padding(horizontal = 6.dp, vertical = 1.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    activeCount.toString(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimary,
                    maxLines = 1, softWrap = false,
                )
            }
        }
        Spacer(Modifier.width(4.dp))
        Icon(
            if (expanded) Icons.Filled.KeyboardArrowUp
            else Icons.Filled.KeyboardArrowDown,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.height(20.dp).width(20.dp),
        )
    }
}

/** Row heading in the filter panel. One width, so the
 *  chips in every row start at the same place. */
@Composable
private fun FilterHeading(text: String, widthDp: Int = 56) {
    Text(
        text, style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1, softWrap = false,
        modifier = Modifier.width(widthDp.dp),
    )
}

/**
 * Compact filter chip: 44dp tall, so the tap target stays 44dp
 * while the row takes less height than the old 48dp chip plus
 * spacer. Selected is solid accent (black in e-ink). No
 * lavender default. Genre chips are checkboxes. Status and
 * sort chips are radio buttons. A screen reader hears the
 * selected state and the role.
 */
@Composable
private fun CompactFilterChip(
    label: String, selected: Boolean, role: Role, onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(
        if (LocalEink.current) 0.dp else House.Radius)
    Box(
        Modifier.height(44.dp).clip(shape)
            .background(
                if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.surface)
            .border(
                1.dp,
                if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.outline,
                shape)
            .selectable(selected = selected, role = role, onClick = onClick)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label, style = MaterialTheme.typography.labelLarge,
            color = if (selected) MaterialTheme.colorScheme.onPrimary
                else MaterialTheme.colorScheme.onSurface,
            maxLines = 1, softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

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
 * Active filter count for the closed filter bar. Each picked
 * genre counts. Status counts unless it is Any. Sort counts
 * unless it is Updated, the default. Each chapter limit
 * counts. The search text does not count. It stays visible
 * in its own row, so the badge never hides it.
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

/** What a screen reader hears for the filter bar toggle. */
fun filterBarLabel(activeCount: Int, expanded: Boolean): String {
    val count = when (activeCount) {
        0 -> ""
        1 -> ", 1 active"
        else -> ", $activeCount active"
    }
    return "Filters$count, " + if (expanded) "expanded" else "collapsed"
}

/**
 * The book count line. It sits on the filter bar row, so the
 * closed header stays two rows. Fuzzy search can return
 * unrelated books for gibberish. Say so plainly.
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
