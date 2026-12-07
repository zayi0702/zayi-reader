package id.zayi.reader.ui.browse

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import id.zayi.reader.ZayiApp
import id.zayi.reader.data.BookCard
import id.zayi.reader.data.api.isAuthError
import id.zayi.reader.data.api.plainErrorMessage
import id.zayi.reader.ui.House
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
            // Filters apply to search too. They stay on screen and
            // they narrow the results, the same as in Browse.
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
            label = { Text("Search title or author") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = ""; reload() }) {
                        Icon(Icons.Filled.Clear, contentDescription = "Clear search")
                    }
                }
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(16.dp)
                .heightIn(min = 56.dp).focusRequester(searchFocus),
        )

        // Filters stay visible while searching, and they apply.
        run {
            if (genres.isNotEmpty()) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    item {
                        Text(
                            "Genre", style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    items(genres) { genre ->
                        FilterChip(
                            colors = chipColors(),
                            selected = genre in selectedGenres,
                            onClick = {
                                selectedGenres = if (genre in selectedGenres)
                                    selectedGenres - genre else selectedGenres + genre
                                reload()
                            },
                            label = { Text(genre) },
                            modifier = Modifier.heightIn(min = House.MinTarget),
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                item {
                    Text(
                        "Status", style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                item {
                    FilterChip(status == null, { status = null; reload() },
                        { Text("Any") }, Modifier.heightIn(min = House.MinTarget),
                        colors = chipColors())
                }
                items(listOf("ongoing" to "Ongoing", "completed" to "Completed",
                    "unknown" to "Not known")) { (value, label) ->
                    FilterChip(status == value, { status = value; reload() },
                        { Text(label) }, Modifier.heightIn(min = House.MinTarget),
                        colors = chipColors())
                }
            }
            Spacer(Modifier.height(8.dp))
            // Sort gets its own labelled row. It used to sit after the
            // status chips in one scroll row, where nobody found it.
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                item {
                    Text(
                        "Sort by", style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                items(listOf(
                    "updated" to "Recently updated",
                    "chapters" to "Most chapters",
                    "title" to "Title A to Z",
                )) { (value, label) ->
                    FilterChip(sort == value, { sort = value; reload() },
                        { Text(label) }, Modifier.heightIn(min = House.MinTarget),
                        colors = chipColors())
                }
            }
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = minCh,
                    onValueChange = {
                        minCh = it.filter(Char::isDigit)
                        // Same rule as the chips: it applies at
                        // once, after a short pause in typing.
                        searchJob?.cancel()
                        searchJob = scope.launch {
                            delay(600); reload()
                        }
                    },
                    label = { Text("At least (chapters)") }, singleLine = true,
                    modifier = Modifier.weight(1f).heightIn(min = 56.dp),
                )
                Spacer(Modifier.width(12.dp))
                OutlinedTextField(
                    value = maxCh,
                    onValueChange = {
                        maxCh = it.filter(Char::isDigit)
                        searchJob?.cancel()
                        searchJob = scope.launch {
                            delay(600); reload()
                        }
                    },
                    label = { Text("At most (chapters)") }, singleLine = true,
                    modifier = Modifier.weight(1f).heightIn(min = 56.dp),
                )
            }
        }

        if (!loading && error == null) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    when {
                        // Fuzzy search can return unrelated books for
                        // gibberish. Say so plainly.
                        query.isNotBlank() && books.isNotEmpty() &&
                            books.none { book ->
                                query.trim().split(Regex("\\s+"))
                                    .filter { it.length > 2 }
                                    .any { word ->
                                        book.title.contains(
                                            word, ignoreCase = true) ||
                                            (book.author?.contains(
                                                word, ignoreCase = true)
                                                == true)
                                    }
                            } ->
                            "No exact matches. Closest books below."
                        total <= 0L -> "No books"
                        books.size.toLong() < total ->
                            "Showing %,d of %,d books".format(books.size, total)
                        total == 1L -> "1 book"
                        else -> "%,d books".format(total)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                if (filtersActive) {
                    TextButton(
                        onClick = { clearAll() },
                        modifier = Modifier.heightIn(min = House.MinTarget),
                    ) { Text("Clear all") }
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
                    if (query.isBlank()) "Change the filters, or clear them."
                    else "Try fewer words. Spelling does not need to be exact.",
                    actionLabel = if (filtersActive) "Clear all" else null,
                    onAction = if (filtersActive) ({ clearAll() }) else null,
                )
                else -> LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 132.dp),
                    contentPadding = PaddingValues(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    state = state.gridState,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(books, key = { it.id }) { book ->
                        BookGridCard(book) { onOpenBook(book.id) }
                    }
                    if (query.isBlank() && page < totalPages) {
                        item {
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
                            ) { Text(if (loadingMore) "Loading" else "Load more") }
                            }
                        }
                    }
                }
            }
        }
    }
}


/** Selected chip is solid accent (black in e-ink). No lavender default. */
@OptIn(ExperimentalMaterial3Api::class)
@androidx.compose.runtime.Composable
private fun chipColors() = FilterChipDefaults.filterChipColors(
    containerColor = MaterialTheme.colorScheme.surface,
    labelColor = MaterialTheme.colorScheme.onSurface,
    iconColor = MaterialTheme.colorScheme.onSurface,
    selectedContainerColor = MaterialTheme.colorScheme.primary,
    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary,
)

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
