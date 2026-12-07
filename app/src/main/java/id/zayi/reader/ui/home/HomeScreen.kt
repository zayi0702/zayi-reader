package id.zayi.reader.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import id.zayi.reader.ZayiApp
import id.zayi.reader.data.BookCard
import id.zayi.reader.data.HomeRows
import id.zayi.reader.data.api.AUTH_ENDED_MESSAGE
import id.zayi.reader.data.api.isAuthError
import id.zayi.reader.data.api.plainErrorMessage
import id.zayi.reader.ui.House
import id.zayi.reader.ui.LocalEink
import id.zayi.reader.ui.common.BookRowCard
import id.zayi.reader.ui.common.EmptyState
import id.zayi.reader.ui.common.ErrorState
import id.zayi.reader.ui.common.SectionTitle
import id.zayi.reader.ui.common.SkeletonRow
import kotlinx.coroutines.launch

/**
 * Home state lives in the root, above tab navigation. A tab
 * switch or a book visit must not lose the rows or the scroll
 * place, and must not refetch and make the rows jump.
 */
class HomeState {
    var rows by mutableStateOf(HomeRows())
    var loading by mutableStateOf(true)
    var error by mutableStateOf<String?>(null)
    var authError by mutableStateOf(false)
    var loadedOnce by mutableStateOf(false)
    val scrollState = ScrollState(0)
    private val rowStates = mutableMapOf<String, LazyListState>()
    fun rowState(title: String): LazyListState =
        rowStates.getOrPut(title) { LazyListState() }
}

/**
 * Home rows in design order: Continue, Recently Updated, Recommended,
 * Random. Cache shows first, then the server answer replaces it.
 * Rows work like Netflix for mouse and stylus hover: big arrows at
 * both ends, one press scrolls one page, an arrow hides when the
 * row cannot move that way. On touch there are no arrows. They
 * cover the books and block taps, and swipe already works
 * (Zen, 2026-12-07).
 * A Continue card resumes reading in one tap ([onResumeBook]); details
 * are the info button or a long press. Search entry at the top opens
 * Browse search ([onOpenSearch]).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onOpenBook: (Long) -> Unit,
    onResumeBook: (Long) -> Unit,
    onOpenSearch: () -> Unit,
    onSignInAgain: () -> Unit = {},
    onBrowse: () -> Unit = onOpenSearch,
    state: HomeState = remember { HomeState() },
) {
    val context = LocalContext.current
    val app = context.applicationContext as ZayiApp
    var rows by state::rows
    var loading by state::loading
    var refreshing by remember { mutableStateOf(false) }
    var error by state::error
    var authError by state::authError
    val scope = rememberCoroutineScope()
    // Rail arrows follow the input in use. They start hidden.
    // A mouse or stylus hover shows them. A touch hides them.
    val showArrows = remember { mutableStateOf(false) }

    suspend fun refresh() {
        try {
            rows = app.repository.refreshHome()
            error = null
            authError = false
        } catch (e: Exception) {
            // Plain words only. A dead sign-in shows even over
            // saved rows, with its button. Other trouble shows
            // only when there is nothing saved to read.
            authError = isAuthError(e)
            if (authError) error = AUTH_ENDED_MESSAGE
            else if (rows.isEmpty) error = plainErrorMessage(e)
        }
    }

    LaunchedEffect(Unit) {
        if (!state.loadedOnce) {
            state.loadedOnce = true
            rows = runCatching { app.repository.cachedHome() }
                .getOrDefault(HomeRows())
            loading = rows.isEmpty
            refresh()
            loading = false
        }
    }

    PullToRefreshBox(
        isRefreshing = refreshing && !LocalEink.current,
        onRefresh = {
            scope.launch { refreshing = true; refresh(); refreshing = false }
        },
        modifier = Modifier.fillMaxSize().pointerInput(Unit) {
            // Watch only, never consume. Initial pass sees the
            // pointer type before any child handles the event.
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val type = event.changes.firstOrNull()?.type
                        ?: continue
                    val show = railArrowsForPointer(
                        type, exited = event.type == PointerEventType.Exit)
                    if (show != showArrows.value) showArrows.value = show
                }
            }
        },
    ) {
        Column(Modifier.fillMaxSize().verticalScroll(state.scrollState)) {
            SearchEntry(onOpenSearch)
            when {
                loading -> {
                    SectionTitle("Continue reading"); SkeletonRow()
                    SectionTitle("Recently updated"); SkeletonRow()
                }
                error != null && rows.isEmpty -> ErrorState(
                    error!!,
                    onRetry = {
                        scope.launch { loading = true; refresh(); loading = false }
                    },
                    onSignInAgain = if (authError) onSignInAgain else null,
                )
                rows.isEmpty -> EmptyState(
                    "No books yet",
                    "No books were found. Pull down to try again.",
                    actionLabel = "Browse books",
                    onAction = onBrowse,
                )
                else -> {
                    if (authError) {
                        Row(
                            Modifier.fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                AUTH_ENDED_MESSAGE,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(
                                onClick = onSignInAgain,
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) { Text("Sign in again") }
                        }
                    }
                    if (rows.continueReading.isNotEmpty()) {
                        SectionTitle("Continue reading")
                        Text(
                            "Tap a book to keep reading. " +
                                "Use the info button for details.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                        Spacer(Modifier.height(8.dp))
                        BookRow(
                            rows.continueReading, showProgress = true,
                            listState = state.rowState("continue"),
                            showArrows = showArrows.value,
                            onTap = onResumeBook, onInfo = onOpenBook,
                        )
                    }
                    if (rows.recentlyUpdated.isNotEmpty()) {
                        SectionTitle("Recently updated")
                        BookRow(rows.recentlyUpdated, showProgress = false, onTap = onOpenBook,
                            listState = state.rowState("recent"),
                            showArrows = showArrows.value)
                    }
                    if (rows.recommended.isNotEmpty()) {
                        SectionTitle("Recommended by genre")
                        BookRow(rows.recommended, showProgress = false, onTap = onOpenBook,
                            listState = state.rowState("recommended"),
                            showArrows = showArrows.value)
                    }
                    if (rows.random.isNotEmpty()) {
                        SectionTitle("Random picks")
                        BookRow(rows.random, showProgress = false, onTap = onOpenBook,
                            listState = state.rowState("random"),
                            showArrows = showArrows.value)
                    }
                }
            }
            Box(Modifier.height(32.dp))
        }
    }
}

/** Search entry at the top of Home. One tap opens Browse search. */
@Composable
private fun SearchEntry(onOpenSearch: () -> Unit) {
    val shape = RoundedCornerShape(if (LocalEink.current) 0.dp else House.Radius)
    Row(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 16.dp)
            .heightIn(min = 56.dp)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline, shape)
            .clickable(onClick = onOpenSearch)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            Icons.Filled.Search, contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.width(12.dp))
        Text(
            "Search title or author",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun BookRow(
    books: List<BookCard>,
    showProgress: Boolean,
    onTap: (Long) -> Unit,
    onInfo: ((Long) -> Unit)? = null,
    listState: LazyListState = LazyListState(),
    showArrows: Boolean = false,
) {
    val state = listState
    val scope = rememberCoroutineScope()
    val eink = LocalEink.current
    Box(Modifier.fillMaxWidth()) {
        LazyRow(
            state = state,
            contentPadding = PaddingValues(horizontal = 12.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            items(books, key = { it.id }) { book ->
                BookRowCard(
                    book, showProgress,
                    onInfoClick = onInfo?.let { info -> { info(book.id) } },
                ) { onTap(book.id) }
            }
        }
        // Big arrows for mouse/stylus hover only, vertically
        // centred. One press scrolls about one page. Touch
        // gets no arrows and swipes instead.
        if (showArrows && state.canScrollBackward) {
            RowArrow(Modifier.align(Alignment.CenterStart), forward = false) {
                scope.launch {
                    val target = (state.firstVisibleItemIndex - 4).coerceAtLeast(0)
                    if (eink) state.scrollToItem(target) else state.animateScrollToItem(target)
                }
            }
        }
        if (showArrows && state.canScrollForward) {
            RowArrow(Modifier.align(Alignment.CenterEnd), forward = true) {
                scope.launch {
                    val target = (state.firstVisibleItemIndex + 4)
                        .coerceAtMost((books.size - 1).coerceAtLeast(0))
                    if (eink) state.scrollToItem(target) else state.animateScrollToItem(target)
                }
            }
        }
    }
}

@Composable
private fun RowArrow(modifier: Modifier, forward: Boolean, onClick: () -> Unit) {
    val size = if (LocalEink.current) 56.dp else 52.dp
    Box(
        modifier = modifier.padding(horizontal = 4.dp).size(size)
            .clip(CircleShape)
            .background(
                MaterialTheme.colorScheme.surface.copy(alpha = 0.92f))
            .border(
                if (LocalEink.current) 2.dp else 1.dp,
                if (LocalEink.current) {
                    MaterialTheme.colorScheme.onSurface
                } else MaterialTheme.colorScheme.outline,
                CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            if (forward) Icons.AutoMirrored.Filled.KeyboardArrowRight
            else Icons.AutoMirrored.Filled.KeyboardArrowLeft,
            contentDescription = if (forward) "Scroll row forward" else "Scroll row back",
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(28.dp),
        )
    }
}

/**
 * Rail arrows show only for hover input: a mouse or a stylus
 * over the screen. Touch, eraser, and unknown pointers hide
 * them, and so does the pointer leaving the window.
 */
fun railArrowsForPointer(type: PointerType, exited: Boolean = false): Boolean =
    !exited && (type == PointerType.Mouse || type == PointerType.Stylus)
