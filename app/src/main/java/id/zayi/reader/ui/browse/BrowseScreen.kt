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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import id.zayi.reader.ZayiApp
import id.zayi.reader.data.BookCard
import id.zayi.reader.ui.House
import id.zayi.reader.ui.common.BookGridCard
import id.zayi.reader.ui.common.EmptyState
import id.zayi.reader.ui.common.ErrorState
import id.zayi.reader.ui.common.LoadingState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Browse with genre (multi-select), status, chapter range, and sort.
 * Search uses the server fuzzy search, so a typo still finds the book.
 * Series arrive collapsed from the server; a series card opens its volumes
 * on the detail screen.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrowseScreen(onOpenBook: (Long) -> Unit) {
    val context = LocalContext.current
    val app = context.applicationContext as ZayiApp
    val scope = rememberCoroutineScope()

    var query by remember { mutableStateOf("") }
    var genres by remember { mutableStateOf<List<String>>(emptyList()) }
    var selectedGenres by remember { mutableStateOf<Set<String>>(emptySet()) }
    var status by remember { mutableStateOf<String?>(null) }
    var minCh by remember { mutableStateOf("") }
    var maxCh by remember { mutableStateOf("") }
    var sort by remember { mutableStateOf("updated") }
    var books by remember { mutableStateOf<List<BookCard>>(emptyList()) }
    var page by remember { mutableIntStateOf(1) }
    var totalPages by remember { mutableLongStateOf(1) }
    var loading by remember { mutableStateOf(true) }
    var loadingMore by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var searchJob by remember { mutableStateOf<Job?>(null) }

    suspend fun loadPage(targetPage: Int, append: Boolean) {
        try {
            val (result, meta) = app.repository.browse(
                genres = selectedGenres.toList(), status = status,
                minCh = minCh.toLongOrNull(), maxCh = maxCh.toLongOrNull(),
                sort = sort, page = targetPage,
            )
            books = if (append) (books + result).distinctBy { it.id } else result
            totalPages = meta.first
            if (meta.second.isNotEmpty()) genres = meta.second
            page = targetPage
            error = null
        } catch (e: Exception) {
            if (!append) error = e.message ?: "Could not load books."
        }
    }

    suspend fun runSearch(text: String) {
        try {
            books = app.repository.search(text)
            totalPages = 1; page = 1; error = null
        } catch (e: Exception) {
            error = e.message ?: "Search failed."
        }
    }

    fun reload() {
        scope.launch {
            loading = true
            if (query.isBlank()) loadPage(1, append = false) else runSearch(query.trim())
            loading = false
        }
    }

    LaunchedEffect(Unit) { reload() }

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
            modifier = Modifier.fillMaxWidth().padding(16.dp).heightIn(min = 56.dp),
        )

        if (query.isBlank()) {
            if (genres.isNotEmpty()) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(genres) { genre ->
                        FilterChip(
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
            ) {
                item {
                    FilterChip(status == null, { status = null; reload() },
                        { Text("Any status") }, Modifier.heightIn(min = House.MinTarget))
                }
                items(listOf("ongoing" to "Ongoing", "completed" to "Completed",
                    "unknown" to "Unknown")) { (value, label) ->
                    FilterChip(status == value, { status = value; reload() },
                        { Text(label) }, Modifier.heightIn(min = House.MinTarget))
                }
                item { Spacer(Modifier.width(16.dp)) }
                items(listOf("updated" to "Sort: updated", "chapters" to "Sort: chapters",
                    "title" to "Sort: title")) { (value, label) ->
                    FilterChip(sort == value, { sort = value; reload() },
                        { Text(label) }, Modifier.heightIn(min = House.MinTarget))
                }
            }
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = minCh, onValueChange = { minCh = it.filter(Char::isDigit) },
                    label = { Text("Min chapters") }, singleLine = true,
                    modifier = Modifier.weight(1f).heightIn(min = 56.dp),
                )
                Spacer(Modifier.width(12.dp))
                OutlinedTextField(
                    value = maxCh, onValueChange = { maxCh = it.filter(Char::isDigit) },
                    label = { Text("Max chapters") }, singleLine = true,
                    modifier = Modifier.weight(1f).heightIn(min = 56.dp),
                )
                Spacer(Modifier.width(12.dp))
                Button(onClick = { reload() }, modifier = Modifier.heightIn(min = House.MinTarget)) {
                    Text("Apply")
                }
            }
        }

        Box(Modifier.weight(1f)) {
            when {
                loading -> LoadingState("Loading books")
                error != null -> ErrorState(error!!) { reload() }
                books.isEmpty() -> EmptyState(
                    if (query.isBlank()) "No books match" else "No matches",
                    if (query.isBlank()) "Change the filters, or clear them."
                    else "Try fewer words. Spelling does not need to be exact.",
                )
                else -> LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 132.dp),
                    contentPadding = PaddingValues(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(books, key = { it.id }) { book ->
                        BookGridCard(book) { onOpenBook(book.id) }
                    }
                    if (query.isBlank() && page < totalPages) {
                        item {
                            Button(
                                onClick = {
                                    scope.launch {
                                        loadingMore = true
                                        loadPage(page + 1, append = true)
                                        loadingMore = false
                                    }
                                },
                                enabled = !loadingMore,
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
