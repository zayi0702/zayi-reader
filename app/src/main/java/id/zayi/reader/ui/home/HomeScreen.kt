package id.zayi.reader.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.DisposableEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.activity.ComponentActivity
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import id.zayi.reader.ZayiApp
import id.zayi.reader.data.BookCard
import id.zayi.reader.data.HomeRows
import id.zayi.reader.data.RANKING_KINDS
import id.zayi.reader.data.RankingRow
import id.zayi.reader.data.RowArrowsMode
import id.zayi.reader.data.rankingKindLabel
import id.zayi.reader.data.api.AUTH_ENDED_MESSAGE
import id.zayi.reader.data.api.isAuthError
import id.zayi.reader.data.api.plainErrorMessage
import id.zayi.reader.ui.House
import id.zayi.reader.ui.LocalEink
import id.zayi.reader.ui.einkFlingBehavior
import id.zayi.reader.ui.pagePaddingDp
import id.zayi.reader.ui.common.HouseMenu
import id.zayi.reader.ui.common.BookRowCard
import id.zayi.reader.ui.common.EmptyState
import id.zayi.reader.ui.common.ErrorState
import id.zayi.reader.ui.common.SectionTitle
import id.zayi.reader.ui.common.SkeletonRow
import id.zayi.reader.ui.common.HouseTextButton
import kotlinx.coroutines.launch

/**
 * Home state lives in the root, above tab navigation. A tab
 * switch or a book visit must not lose the rows or the scroll
 * place, and must not refetch and make the rows jump.
 */
class HomeState {
    var rows by mutableStateOf(HomeRows())
    /** Ranking selector pick and the answers seen so far,
     *  by kind. Kept here so a tab switch keeps the pick. */
    var rankingKind by mutableStateOf("views_all")
    var rankingByKind by mutableStateOf<Map<String, RankingRow>>(emptyMap())
    var loading by mutableStateOf(true)
    var error by mutableStateOf<String?>(null)
    var authError by mutableStateOf(false)
    var loadedOnce by mutableStateOf(false)
    var lastRefreshMs by mutableStateOf(0L)
    var syncNote by mutableStateOf<String?>(null)
    val listState = LazyListState()
    private val rowStates = mutableMapOf<String, LazyListState>()
    fun rowState(title: String): LazyListState =
        rowStates.getOrPut(title) { LazyListState() }
}

/**
 * Home rows in Zen's order (2026-12-07): Continue, Recommended,
 * Ranking, Recently Updated, Random Picks. The Ranking row has a
 * selector: Views or Rating, All time or This month. Monthly
 * answers come from signal deltas on the server; when history
 * is too short the row shows the server's plain note instead
 * of books. Cache shows first, then the server answer
 * replaces it.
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
    val appSettings by app.settings.state.collectAsState()
    // Rail arrows follow the input in use by default. They
    // start hidden. A mouse or stylus hover shows them. A
    // touch hides them. Settings can force them on or off.
    val pointerShowsArrows = remember { mutableStateOf(false) }
    val showArrows = rowArrowsVisible(
        appSettings.rowArrowsMode, pointerShowsArrows.value)

    suspend fun refresh() {
        state.lastRefreshMs = System.currentTimeMillis()
        // Send offline places first, then read other devices.
        runCatching { app.repository.flushProgressQueue() }
        val pending = runCatching {
            app.repository.pendingProgressCount()
        }.getOrDefault(0)
        try {
            rows = app.repository.refreshHome()
            state.syncNote = syncStatusText(pending)
            state.rankingByKind = state.rankingByKind +
                (rows.ranking.kind to rows.ranking)
            error = null
            authError = false
        } catch (e: Exception) {
            // Plain words only. A dead sign-in shows even over
            // saved rows, with its button. Other trouble shows
            // only when there is nothing saved to read.
            state.syncNote = if (pending > 0) syncStatusText(pending)
                else "Reading place will sync when online"
            authError = isAuthError(e)
            if (authError) error = AUTH_ENDED_MESSAGE
            else if (rows.isEmpty) error = plainErrorMessage(e)
        }
    }

    fun pickRanking(kind: String) {
        state.rankingKind = kind
        // A row with books is kept. An empty row (a failed
        // check, or a monthly note) retries on the next pick,
        // so one bad moment does not stick for the session.
        if (state.rankingByKind[kind]?.books?.isNotEmpty() == true) return
        scope.launch {
            runCatching { app.repository.ranking(kind) }
                .onSuccess { row ->
                    state.rankingByKind = state.rankingByKind + (kind to row)
                }
                .onFailure { e ->
                    // Plain words in the row, selector stays usable.
                    state.rankingByKind = state.rankingByKind + (kind to RankingRow(
                        kind = kind,
                        label = rankingKindLabel(kind),
                        note = plainErrorMessage(e),
                    ))
                }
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
        } else {
            // Back on Home from the reader, a book page, or
            // a tab. Fold local reading in at once, so the
            // book read last is first in Continue. No
            // network wait. The other rows do not jump.
            rows = runCatching {
                app.repository.homeWithLocalProgress(rows)
            }.getOrDefault(rows)
        }
    }

    // App process can stay alive for days on a tablet. Returning
    // to foreground must fetch Continue again, or phone progress
    // never appears. Cached rows stay visible; refresh is async.
    val lifecycleOwner = context as ComponentActivity
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && state.loadedOnce &&
                shouldRefreshOnResume(state.lastRefreshMs, System.currentTimeMillis())) {
                scope.launch { refresh() }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val pullState = androidx.compose.material3.pulltorefresh
        .rememberPullToRefreshState()
    PullToRefreshBox(
        isRefreshing = refreshing && !LocalEink.current,
        onRefresh = {
            scope.launch { refreshing = true; refresh(); refreshing = false }
        },
        // E-ink: no pull indicator at all. It follows the finger
        // and spins, which ghosts. The Refresh button at the top
        // of the list is the e-ink way, with plain words.
        state = pullState,
        indicator = {
            if (!LocalEink.current) {
                androidx.compose.material3.pulltorefresh
                    .PullToRefreshDefaults.Indicator(
                        state = pullState,
                        isRefreshing = refreshing,
                        modifier = Modifier.align(Alignment.TopCenter),
                    )
            }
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
                    if (show != pointerShowsArrows.value) pointerShowsArrows.value = show
                }
            }
        },
    ) {
        // LazyColumn: only rows near the screen compose, so
        // ~120 covers no longer load up front on Home.
        val einkHome = LocalEink.current
        LazyColumn(
            Modifier.fillMaxSize(), state = state.listState,
            flingBehavior = einkFlingBehavior(),
        ) {
            if (einkHome) {
                item(key = "eink-refresh") {
                    Row(
                        Modifier.fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, top = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        HouseTextButton(
                            onClick = {
                                scope.launch {
                                    refreshing = true
                                    refresh()
                                    refreshing = false
                                }
                            },
                            enabled = !refreshing,
                        ) {
                            Text(
                                if (refreshing) "Updating books"
                                else "Refresh")
                        }
                    }
                }
            }
            state.syncNote?.let { note ->
                item(key = "sync-note") {
                    Text(
                        note,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(
                            start = 16.dp, end = 16.dp, top = 12.dp),
                    )
                }
            }
            item(key = "search") { SearchEntry(onOpenSearch) }
            when {
                loading -> item(key = "loading") {
                    Column {
                        SectionTitle("Continue reading")
                        SkeletonRow(showProgress = true)
                        SectionTitle("Recommended by genre"); SkeletonRow()
                    }
                }
                error != null && rows.isEmpty -> item(key = "error") {
                    ErrorState(
                        error!!,
                        onRetry = {
                            scope.launch {
                                loading = true; refresh(); loading = false
                            }
                        },
                        onSignInAgain =
                            if (authError) onSignInAgain else null,
                    )
                }
                rows.isEmpty -> item(key = "empty") {
                    EmptyState(
                        "No books yet",
                        if (LocalEink.current) {
                            "No books were found. Tap Refresh to try again."
                        } else {
                            "No books were found. Pull down to try again."
                        },
                        actionLabel = "Browse books",
                        onAction = onBrowse,
                    )
                }
                else -> {
                    if (authError) item(key = "auth") {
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
                            Spacer(Modifier.width(8.dp))
                            HouseTextButton(
                                onClick = onSignInAgain,
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) { Text("Sign in again") }
                        }
                    }
                    if (rows.continueReading.isNotEmpty()) {
                        item(key = "continue") {
                            Column {
                                SectionTitle("Continue reading")
                                Text(
                                    "Tap a book to keep reading. " +
                                        "Use the info button for details.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme
                                        .onSurfaceVariant,
                                    modifier = Modifier
                                        .padding(horizontal = 16.dp),
                                )
                                Spacer(Modifier.height(8.dp))
                                BookRow(
                                    rows.continueReading,
                                    showProgress = true,
                                    listState = state.rowState("continue"),
                                    showArrows = showArrows,
                                    onTap = onResumeBook,
                                    onInfo = onOpenBook,
                                )
                            }
                        }
                    }
                    if (rows.recommended.isNotEmpty()) {
                        item(key = "recommended") {
                            Column {
                                SectionTitle("Recommended by genre")
                                BookRow(
                                    rows.recommended,
                                    showProgress = false,
                                    onTap = onOpenBook,
                                    listState = state.rowState("recommended"),
                                    showArrows = showArrows)
                            }
                        }
                    }
                    item(key = "ranking") {
                        RankingSection(
                            kind = state.rankingKind,
                            row = state.rankingByKind[state.rankingKind]
                                ?: rows.ranking.takeIf {
                                    it.kind == state.rankingKind
                                },
                            listState = state.rowState(
                                "ranking-" + state.rankingKind),
                            showArrows = showArrows,
                            onPick = { pickRanking(it) },
                            onOpenBook = onOpenBook,
                        )
                    }
                    if (rows.recentlyUpdated.isNotEmpty()) {
                        item(key = "recent") {
                            Column {
                                SectionTitle("Recently updated")
                                BookRow(
                                    rows.recentlyUpdated,
                                    showProgress = false,
                                    onTap = onOpenBook,
                                    listState = state.rowState("recent"),
                                    showArrows = showArrows)
                            }
                        }
                    }
                    if (rows.random.isNotEmpty()) {
                        item(key = "random") {
                            Column {
                                SectionTitle("Random picks")
                                BookRow(
                                    rows.random,
                                    showProgress = false,
                                    onTap = onOpenBook,
                                    listState = state.rowState("random"),
                                    showArrows = showArrows)
                            }
                        }
                    }
                }
            }
            item(key = "bottom-clear") {
                // Clear of the floating continue button.
                Box(Modifier.height(96.dp))
            }
        }
    }
}

/**
 * Ranking row: title and selector on one row, the server
 * note under it, then the books. The selector is a dropdown
 * with the four plain labels. An empty answer (monthly
 * history too short) keeps the row and selector on screen
 * and shows the note as the message, so the pick can switch
 * back. Every target is at least 48dp tall.
 */
@Composable
private fun RankingSection(
    kind: String,
    row: RankingRow?,
    listState: LazyListState,
    showArrows: Boolean,
    onPick: (String) -> Unit,
    onOpenBook: (Long) -> Unit,
) {
    Row(
        Modifier.fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            "Ranking",
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.weight(1f),
        )
        RankingSelector(kind = kind, onPick = onPick)
    }
    val note = row?.note.orEmpty()
    if (note.isNotEmpty()) {
        Text(
            note,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        Spacer(Modifier.height(8.dp))
    }
    when {
        row == null -> SkeletonRow()
        row.books.isEmpty() && note.isEmpty() -> Text(
            "No ranking yet.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
        row.books.isNotEmpty() -> BookRow(
            row.books, showProgress = false, onTap = onOpenBook,
            listState = listState, showArrows = showArrows,
        )
        // Empty with a note: the note above is the message.
        else -> Spacer(Modifier.height(0.dp))
    }
}

@Composable
private fun RankingSelector(kind: String, onPick: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(
        if (LocalEink.current) 0.dp else House.Radius)
    Box {
        Row(
            Modifier.height(48.dp).width(196.dp).clip(shape)
                .background(
                    if (expanded)
                        MaterialTheme.colorScheme.surfaceVariant
                    else MaterialTheme.colorScheme.surface)
                .border(
                    1.dp, MaterialTheme.colorScheme.outline, shape)
                .clickable(role = Role.Button) { expanded = !expanded }
                .semantics(mergeDescendants = true) {
                    contentDescription = "Ranking by " +
                        rankingKindLabel(kind) + ", tap to change"
                }
                .padding(start = 12.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                rankingKindLabel(kind),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1, softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Icon(
                Icons.Filled.KeyboardArrowDown,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }
        HouseMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
        ) {
            RANKING_KINDS.forEach { (value, label) ->
                DropdownMenuItem(
                    text = {
                        Text(
                            label,
                            style = MaterialTheme.typography.bodyLarge,
                            maxLines = 1, softWrap = false,
                        )
                    },
                    onClick = { expanded = false; onPick(value) },
                    leadingIcon = {
                        if (value == kind) {
                            Icon(
                                Icons.Filled.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp),
                            )
                        } else {
                            Spacer(Modifier.size(20.dp))
                        }
                    },
                    // Menu rows are boxes too: inset 8dp, with
                    // 4dp above and below, so rows never touch.
                    modifier = Modifier
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .heightIn(min = 48.dp)
                        .semantics {
                            role = Role.RadioButton
                            selected = value == kind
                        },
                )
            }
        }
    }
}

/** Search entry at the top of Home. One tap opens Browse search. */
@Composable
private fun SearchEntry(onOpenSearch: () -> Unit) {
    val shape = RoundedCornerShape(
        if (LocalEink.current) 0.dp else House.RadiusCard)
    val sidePad = pagePaddingDp(
        LocalConfiguration.current.screenWidthDp).dp
    Box(Modifier.fillMaxWidth().padding(
        start = sidePad, end = sidePad, top = 16.dp),
        contentAlignment = Alignment.Center) {
    Row(
        Modifier.widthIn(max = 840.dp).fillMaxWidth()
            .heightIn(min = 56.dp)
            .shadow(
                elevation = if (LocalEink.current) 0.dp else 2.dp,
                shape = shape)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(
                if (LocalEink.current) 2.dp else 1.dp,
                if (LocalEink.current) {
                    MaterialTheme.colorScheme.outline
                } else {
                    MaterialTheme.colorScheme.outlineVariant
                },
                shape)
            .clickable(role = Role.Button, onClick = onOpenSearch)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            Icons.Filled.Search, contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.width(12.dp))
        Text(
            "Search title or author",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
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
            flingBehavior = einkFlingBehavior(),
            contentPadding = PaddingValues(horizontal =
                (pagePaddingDp(LocalConfiguration.current
                    .screenWidthDp) - 4).dp),
            // Cards are boxes. They must not stick to each
            // other (Zen, 2026-12-07). Same 12dp as skeletons.
            horizontalArrangement = Arrangement.spacedBy(12.dp),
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
                    val jump = state.layoutInfo.visibleItemsInfo.size.coerceAtLeast(1)
                    val target = (state.firstVisibleItemIndex - jump).coerceAtLeast(0)
                    if (eink) state.scrollToItem(target) else state.animateScrollToItem(target)
                }
            }
        }
        if (showArrows && state.canScrollForward) {
            RowArrow(Modifier.align(Alignment.CenterEnd), forward = true) {
                scope.launch {
                    val jump = state.layoutInfo.visibleItemsInfo.size.coerceAtLeast(1)
                    val target = (state.firstVisibleItemIndex + jump)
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
    val arrowShape = if (LocalEink.current) {
        RoundedCornerShape(0.dp)
    } else CircleShape
    Box(
        modifier = modifier.padding(horizontal = 4.dp).size(size)
            .clip(arrowShape)
            .background(
                if (LocalEink.current) {
                    MaterialTheme.colorScheme.surface
                } else {
                    MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
                })
            .border(
                if (LocalEink.current) 2.dp else 1.dp,
                if (LocalEink.current) {
                    MaterialTheme.colorScheme.onSurface
                } else MaterialTheme.colorScheme.outline,
                arrowShape)
            .clickable(role = Role.Button, onClick = onClick),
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

/** Settings choice for row arrows. Auto keeps the touch rule. */
fun rowArrowsVisible(mode: RowArrowsMode, pointerShowsArrows: Boolean): Boolean =
    when (mode) {
        RowArrowsMode.AUTO -> pointerShowsArrows
        RowArrowsMode.ALWAYS -> true
        RowArrowsMode.NEVER -> false
    }

/** Foreground refresh throttle: instant return, no request storm. */
fun shouldRefreshOnResume(lastMs: Long, nowMs: Long): Boolean =
    lastMs == 0L || nowMs - lastMs >= 15_000L


/** Plain sync status. No technical words. */
fun syncStatusText(pending: Int): String = when {
    pending <= 0 -> "Reading place synced"
    pending == 1 -> "1 reading place waiting to sync"
    else -> "$pending reading places waiting to sync"
}
