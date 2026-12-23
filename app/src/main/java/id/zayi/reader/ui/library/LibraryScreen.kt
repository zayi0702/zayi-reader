package id.zayi.reader.ui.library

import android.os.SystemClock
import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.draw.clip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import id.zayi.reader.ZayiApp
import id.zayi.reader.data.BookCard
import id.zayi.reader.data.db.DownloadEntity
import id.zayi.reader.data.ReadingStats
import id.zayi.reader.data.formatMinutes
import id.zayi.reader.data.summarizeSessions
import id.zayi.reader.ui.LocalEink
import id.zayi.reader.ui.einkFlingBehavior
import id.zayi.reader.ui.libraryColumnCount
import id.zayi.reader.ui.pagePaddingDp
import id.zayi.reader.ui.common.HouseAlertDialog
import id.zayi.reader.ui.common.SegmentedChoice
import id.zayi.reader.ui.common.BookCover
import id.zayi.reader.ui.common.EmptyState
import id.zayi.reader.ui.common.LoadingState
import id.zayi.reader.ui.common.formatChapterLabel
import id.zayi.reader.ui.common.formatChapters
import id.zayi.reader.ui.common.formatCoverBadge
import id.zayi.reader.ui.common.formatPercent
import id.zayi.reader.ui.common.formatSize
import id.zayi.reader.ui.common.HouseTextButton
import kotlinx.coroutines.launch

/**
 * Library state lives in the root. Search, sort, and scroll
 * survive a tab switch or a book visit.
 */
class LibraryState {
    var query by mutableStateOf("")
    var sort by mutableStateOf("recent")
    val listState = LazyGridState()
    // Last shown downloads, cards, and stats. A return to
    // Library shows these at once and refreshes behind
    // them, instead of a loading screen and blank rows.
    var downloads by mutableStateOf<List<DownloadEntity>?>(null)
    var totalBytes by mutableStateOf<Long?>(null)
    var cards by mutableStateOf<Map<Long, BookCard>>(emptyMap())
    var stats by mutableStateOf<ReadingStats?>(null)
    var pace by mutableStateOf(0.0)
}

/**
 * Downloaded books. Works fully offline: this screen reads Room only.
 * Shows each size, the storage total, and a delete action per book.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    onOpenBook: (Long) -> Unit, onRead: (Long) -> Unit,
    onBrowse: () -> Unit = {},
    state: LibraryState = remember { LibraryState() },
) {
    val context = LocalContext.current
    val app = context.applicationContext as ZayiApp
    val scope = rememberCoroutineScope()
    // Null until Room answers, so the first frame never flashes
    // "No downloads yet" over a library that has books.
    // Cached first: the last downloads show in the first
    // frame. Room answers behind them and folds in.
    val downloads by app.repository.downloadsFlow
        .collectAsState(initial = state.downloads)
    val totalBytes by app.repository.downloadBytesFlow
        .collectAsState(initial = state.totalBytes)
    val downloadList = downloads
    var cards by state::cards
    var confirmDelete by remember { mutableStateOf<Long?>(null) }
    var stats by state::stats
    var pace by state::pace
    val appSettings by app.settings.state.collectAsState()
    var query by state::query
    var sort by state::sort

    LaunchedEffect(Unit) {
        stats = runCatching {
            summarizeSessions(
                app.repository.sessions(), java.time.LocalDate.now())
        }.getOrNull()
        pace = app.settings.state.value.paceWpm
    }

    LaunchedEffect(downloadList) {
        if (downloadList != null) state.downloads = downloadList
        // One batch for every card. The old path ran two
        // queries per book and loaded all progress each
        // time, so a big library opened slowly. Timing
        // goes to the log, tag ZayiOpen.
        val started = SystemClock.elapsedRealtime()
        val ids = downloadList.orEmpty().map { it.bookId }
        if (ids.isNotEmpty()) {
            cards = app.repository.cachedCards(ids)
            Log.i(
                "ZayiOpen",
                "library cards=${ids.size} ms=" +
                    "${SystemClock.elapsedRealtime() - started}",
            )
        }
    }
    LaunchedEffect(totalBytes) {
        if (totalBytes != null) state.totalBytes = totalBytes
    }

    val widthDp = LocalConfiguration.current.screenWidthDp
    val sidePad = pagePaddingDp(widthDp).dp
    Column(Modifier.fillMaxSize()) {
        Text("Library", style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(
                start = sidePad, end = sidePad,
                top = 16.dp, bottom = 16.dp))
        Text(
            if (downloadList.isNullOrEmpty()) {
                "Downloaded books stay on this device."
            } else if (totalBytes == null) {
                "${downloadList?.size ?: 0} downloaded"
            } else {
                "${downloadList?.size ?: 0} downloaded · " +
                    "${formatSize(totalBytes ?: 0L)} on this device"
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = sidePad),
        )
        Spacer(Modifier.height(8.dp))
        stats?.let { st ->
            if (appSettings.showStats && st.totalMinutes >= 1.0) {
                Column(
                    Modifier.fillMaxWidth()
                        .padding(horizontal = sidePad, vertical = 8.dp)
                        .clip(RoundedCornerShape(
                            if (LocalEink.current) 0.dp else 16.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .border(
                            if (LocalEink.current) 2.dp else 1.dp,
                            if (LocalEink.current) {
                                MaterialTheme.colorScheme.outline
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            },
                            RoundedCornerShape(
                                if (LocalEink.current) 0.dp else 16.dp))
                        .padding(16.dp),
                ) {
                    Text("Your reading", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Today ${formatMinutes(st.todayMinutes)} · " +
                            "Last 7 days ${formatMinutes(st.weekMinutes)} · " +
                            "All time ${formatMinutes(st.totalMinutes)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        when {
                            st.streakDays >= 2 && st.readToday ->
                                "${st.streakDays} days in a row. Keep it gentle."
                            st.streakDays >= 2 ->
                                "${st.streakDays} days in a row. " +
                                    "A few pages today keeps it going."
                            st.readToday -> "You read today. That counts."
                            else -> "No streak yet. A few pages today counts."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (st.weekMinutes > 0 && pace > 0) {
                        // Rough chapters a day: week minutes at
                        // measured pace, about 1,500 words a
                        // chapter. Plain estimate, labelled so.
                        val chaptersDay =
                            st.weekMinutes / 7.0 * pace / 1500.0
                        if (chaptersDay >= 0.5) {
                            Text(
                                "About %.0f chapters a day at " +
                                    "your pace.".format(chaptersDay),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme
                                    .onSurfaceVariant,
                            )
                        }
                    }
                    if (pace > 0) {
                        Text(
                            "Your pace is about ${pace.toInt()} words a minute.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    st.genrePace.forEach { (genre, genrePace) ->
                        Text(
                            "$genre: about ${genrePace.toInt()} words a minute.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        // Keep the search box while a search is on. Hiding it at
        // three downloads left a filtered-out list with no way
        // to clear the search.
        if ((downloadList?.size ?: 0) > 3 || query.isNotBlank() ||
            sort != "recent") {
            OutlinedTextField(
                value = query, onValueChange = { query = it },
                label = { Text("Search downloads") }, singleLine = true,
                modifier = Modifier.fillMaxWidth()
                    .padding(horizontal = sidePad, vertical = 8.dp)
                    .heightIn(min = 56.dp),
            )
            // Segmented choice, not chips: chips animate their
            // check mark, which ghosts on e-ink.
            Box(Modifier.padding(horizontal = sidePad)) {
                SegmentedChoice(
                    labels = listOf("Recent", "Title", "Progress"),
                    selectedIndex = listOf("recent", "title", "progress")
                        .indexOf(sort).coerceAtLeast(0),
                    onSelect = { index ->
                        sort = listOf("recent", "title", "progress")[index]
                    },
                )
            }
            Spacer(Modifier.height(8.dp))
        }
        if (downloadList == null) {
            LoadingState("Loading downloads")
        } else if (downloadList.isEmpty()) {
            EmptyState(
                "No downloads yet",
                "Open a book and tap Download for offline. " +
                    "Downloaded books open with no network.",
                actionLabel = "Browse books",
                onAction = onBrowse,
            )
        } else {
            val visible = downloadList
                .filter { download ->
                    query.isBlank() ||
                        cards[download.bookId]?.title
                            ?.contains(query.trim(), ignoreCase = true) == true
                }
                .let { list ->
                    when (sort) {
                        "title" -> list.sortedBy {
                            cards[it.bookId]?.title?.lowercase() ?: ""
                        }
                        "progress" -> list.sortedByDescending {
                            cards[it.bookId]?.progressPercent ?: 0.0
                        }
                        else -> list
                    }
                }
            if (visible.isEmpty()) {
                EmptyState(
                    "No downloads match", "Try a different search.",
                    actionLabel = "Clear search",
                    onAction = { query = "" },
                )
            }
            // Rows carry 4dp above and below (8dp between
            // boxes). The list padding makes the first and
            // last row keep the same gap from the edges.
            // Tablet: two download columns. Phone and
            // narrow e-ink keep one column.
            LazyVerticalGrid(
                columns = GridCells.Fixed(
                    libraryColumnCount(widthDp)),
                Modifier.fillMaxSize(), state = state.listState,
                flingBehavior = einkFlingBehavior(),
                contentPadding = PaddingValues(
                    start = sidePad - 4.dp,
                    end = sidePad - 4.dp,
                    top = 4.dp, bottom = 96.dp),
            ) {
                items(visible, key = { it.bookId }) { download ->
                    val card = cards[download.bookId]
                    Row(
                        Modifier.fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 4.dp)
                            .clip(RoundedCornerShape(
                                if (LocalEink.current) 0.dp else 16.dp))
                            .background(
                                MaterialTheme.colorScheme.surface)
                            .border(
                                if (LocalEink.current) 2.dp else 1.dp,
                                if (LocalEink.current) {
                                    MaterialTheme.colorScheme.outline
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                },
                                RoundedCornerShape(
                                    if (LocalEink.current) 0.dp else 16.dp))
                            .clickable(role = Role.Button) { onRead(download.bookId) }
                            .heightIn(min = if (LocalEink.current) 56.dp else 48.dp)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (card != null) {
                            BookCover(card, Modifier.width(48.dp).aspectRatio(2f / 3f))
                            Spacer(Modifier.width(12.dp))
                        }
                        Column(Modifier.weight(1f)) {
                            Text(
                                card?.title ?: "Book ${download.bookId}",
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 2, overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                listOfNotNull(
                                    // The 48dp cover is too small for a
                                    // badge bar, so the facts sit here.
                                    card?.let {
                                        formatCoverBadge(
                                            it.rating, it.ratingVotes,
                                            it.readCount)
                                    },
                                    card?.let { formatChapters(it.chapters) },
                                    formatSize(download.sizeBytes),
                                    card?.progressPercent?.let { formatPercent(it) }
                                        ?.takeIf { it.isNotEmpty() },
                                    card?.lastChapter?.takeIf { it >= 0 }
                                        ?.let { formatChapterLabel(it) },
                                ).joinToString(" · "),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        HouseTextButton(
                            onClick = { onOpenBook(download.bookId) },
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Text("Details")
                        }
                        Spacer(Modifier.width(8.dp))
                        IconButton(onClick = { confirmDelete = download.bookId }) {
                            Icon(Icons.Filled.Delete,
                                contentDescription = "Delete download")
                        }
                    }
                }
            }
        }
    }

    confirmDelete?.let { bookId ->
        HouseAlertDialog(
            onDismissRequest = { confirmDelete = null },
            title = { Text("Delete this download?") },
            text = {
                Text("The book file leaves this device. " +
                    "Your progress stays on the server. You can download it again.")
            },
            confirmButton = {
                HouseTextButton(onClick = {
                    scope.launch { app.repository.deleteDownload(bookId) }
                    confirmDelete = null
                }) { Text("Delete download") }
            },
            dismissButton = {
                HouseTextButton(onClick = { confirmDelete = null }) { Text("Keep it") }
            },
        )
    }
}
