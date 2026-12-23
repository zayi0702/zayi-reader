package id.zayi.reader.ui.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.unit.dp
import id.zayi.reader.ZayiApp
import id.zayi.reader.data.BookCard
import id.zayi.reader.data.newChaptersLabel
import id.zayi.reader.data.chaptersPerDay
import id.zayi.reader.data.offlineStatusText
import id.zayi.reader.data.api.AUTH_ENDED_MESSAGE
import id.zayi.reader.data.api.BookDetailDto
import id.zayi.reader.data.api.isAuthError
import id.zayi.reader.data.api.plainErrorMessage
import id.zayi.reader.ui.CenteredContent
import id.zayi.reader.ui.LocalEink
import id.zayi.reader.ui.detailCoverWidthDp
import id.zayi.reader.ui.pagePaddingDp
import id.zayi.reader.ui.einkFlingBehavior
import id.zayi.reader.ui.common.HouseAlertDialog
import id.zayi.reader.ui.common.displayPercent
import id.zayi.reader.ui.common.BookCover
import id.zayi.reader.ui.common.ErrorState
import id.zayi.reader.ui.common.LoadingState
import id.zayi.reader.ui.common.PrimaryAction
import id.zayi.reader.ui.common.SegmentedChoice
import id.zayi.reader.ui.common.ThinProgressBar
import id.zayi.reader.ui.common.formatChapterLabel
import id.zayi.reader.ui.common.SecondaryAction
import id.zayi.reader.ui.common.cleanParagraphs
import id.zayi.reader.ui.common.formatChapters
import id.zayi.reader.ui.common.formatCoverBadge
import id.zayi.reader.ui.common.formatPercent
import id.zayi.reader.ui.common.formatSize
import id.zayi.reader.ui.common.formatUpdated
import id.zayi.reader.ui.common.proofreadArrivesNote
import id.zayi.reader.ui.common.proofreadDetailLine
import id.zayi.reader.ui.common.statusLabel
import id.zayi.reader.ui.common.translationDetailLine
import id.zayi.reader.ui.common.HouseTextButton
import kotlinx.coroutines.launch

/**
 * Book detail. One primary action: Read. Then download, finished, follow.
 * Series volumes list below when the book is part of a series.
 */
@Composable
fun DetailScreen(
    bookId: Long,
    onBack: () -> Unit,
    onRead: (Long) -> Unit,
    onOpenBook: (Long) -> Unit,
    onSearchAuthor: (String) -> Unit = {},
    onSignInAgain: () -> Unit = {},
) {
    val context = LocalContext.current
    val app = context.applicationContext as ZayiApp
    val scope = rememberCoroutineScope()
    var detail by remember(bookId) { mutableStateOf<BookDetailDto?>(null) }
    var cached by remember(bookId) { mutableStateOf<BookCard?>(null) }
    var localPercent by remember(bookId) { mutableStateOf<Double?>(null) }
    var localChapter by remember(bookId) { mutableStateOf<Long?>(null) }
    var localUpdatedMs by remember(bookId) { mutableStateOf(0L) }
    var planDays by remember(bookId) { mutableStateOf(30) }
    var downloaded by remember(bookId) { mutableStateOf(false) }
    var pendingChapters by remember(bookId) { mutableStateOf(0L) }
    var heldChapters by remember(bookId) { mutableStateOf(0L) }
    var downloadProgress by remember(bookId) { mutableStateOf<Float?>(null) }
    var error by remember(bookId) { mutableStateOf<String?>(null) }
    var notice by remember(bookId) { mutableStateOf<String?>(null) }
    var busy by remember(bookId) { mutableStateOf(false) }
    var authError by remember(bookId) { mutableStateOf(false) }
    var confirmDeleteDownload by remember(bookId) { mutableStateOf(false) }

    suspend fun load() {
        // Clear the old banner first. A stale status must not sit over
        // fresh data, and each action replaces it (defect 5).
        notice = null
        error = null
        authError = false
        cached = runCatching { app.repository.cachedCard(bookId) }.getOrNull()
        downloaded = app.repository.downloadedFile(bookId) != null
        try {
            detail = app.repository.detail(bookId)
            // New chapters since this copy was downloaded. The
            // button below fetches only those, never the whole book.
            val held = app.repository.downloadedChapters(bookId)
            heldChapters = held
            pendingChapters = if (downloaded && held > 0) {
                (detail!!.chapters - held).coerceAtLeast(0)
            } else 0
            error = null
            notice = null
            authError = false
        } catch (e: Exception) {
            // Plain words only. A missing book is named here;
            // other trouble is a plain load failure.
            authError = isAuthError(e)
            if (cached == null) {
                error = plainErrorMessage(e, bookContext = true)
            } else if (authError) {
                notice = AUTH_ENDED_MESSAGE
            } else {
                notice = "Showing saved details. " +
                    "Check your connection and try again."
            }
        }
        // Canonical progress: the local merged position, the same source
        // the reader footer shows (defect 4).
        app.repository.localProgress(bookId)?.let {
            localPercent = it.percent
            localChapter = it.chapterIndex
            localUpdatedMs = it.updatedAtMs
        }
    }

    LaunchedEffect(bookId) { load() }

    val d = detail
    val title = d?.title ?: cached?.title
    // Tablet: detail measure caps at 960dp, centred.
    // Synopsis lines stay readable. Phone is unchanged.
    CenteredContent(maxWidth = 960.dp) {
    Column(
        Modifier.fillMaxSize().safeDrawingPadding()
            .verticalScroll(
                rememberScrollState(),
                flingBehavior = einkFlingBehavior(),
            ),
    ) {
        Row(
            Modifier.fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack, modifier = Modifier.heightIn(min = 48.dp)) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Text("Book details", style = MaterialTheme.typography.titleLarge)
        }
        when {
            title == null && error != null -> ErrorState(
                error!!, onRetry = { scope.launch { load() } },
                onSignInAgain = if (authError) onSignInAgain else null,
            )
            title == null -> LoadingState("Loading book")
            else -> {
                val card = (cached?.let { base ->
                    val sig = d?.mergedSignals
                    base.copy(
                        rating = sig?.rating ?: base.rating,
                        ratingVotes = if ((sig?.ratingVotes ?: 0) > 0) {
                            sig!!.ratingVotes
                        } else base.ratingVotes,
                        readCount = sig?.readCount ?: base.readCount,
                        proofreadChapters = d?.proofreadChapters
                            ?: base.proofreadChapters,
                        proofreadTotal = d?.proofreadTotal
                            ?: base.proofreadTotal,
                        proofreadPercent = d?.proofreadPercent
                            ?: base.proofreadPercent,
                        translationQuality =
                            d?.effectiveTranslationQuality
                                ?: base.translationQuality,
                    )
                }) ?: BookCard(
                    id = bookId, title = title, author = d?.author,
                    status = d?.status ?: "unknown", chapters = d?.chapters ?: 0,
                    sizeBytes = d?.sizeBytes ?: 0,
                    coverUrl = app.api.coverUrl(bookId, d?.coverUrl),
                    genres = d?.genres ?: emptyList(), updatedAt = d?.updatedAt,
                    isNew = false, newChapters = 0,
                    progressPercent = d?.progress?.normalizedPercent,
                    lastChapter = d?.progress?.chapterIndex,
                    finished = d?.finished ?: false, following = d?.following ?: false,
                    seriesTitle = d?.seriesTitle,
                    rating = d?.mergedSignals?.rating,
                    ratingVotes = d?.mergedSignals?.ratingVotes ?: 0,
                    readCount = d?.mergedSignals?.readCount,
                    proofreadChapters = d?.proofreadChapters,
                    proofreadTotal = d?.proofreadTotal,
                    proofreadPercent = d?.proofreadPercent,
                    translationQuality =
                        d?.effectiveTranslationQuality,
                )
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                    BookCover(
                        card,
                        Modifier.width(detailCoverWidthDp(
                            LocalConfiguration.current
                                .screenWidthDp).dp)
                            .aspectRatio(2f / 3f)
                            .shadow(
                                elevation = if (LocalEink.current) {
                                    0.dp
                                } else 8.dp,
                                shape = RoundedCornerShape(
                                    if (LocalEink.current) 0.dp else 12.dp),
                            ),
                    )
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) {
                        Text(title, style = MaterialTheme.typography.headlineMedium)
                        (d?.author ?: card.author)?.takeIf { it.isNotBlank() }?.let { author ->
                            Spacer(Modifier.height(8.dp))
                            Text(
                                author, style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(
                                        if (LocalEink.current) 0.dp else 12.dp))
                                    .background(
                                        MaterialTheme.colorScheme.surfaceVariant)
                                    .border(
                                        1.dp,
                                        MaterialTheme.colorScheme.outline,
                                        RoundedCornerShape(
                                            if (LocalEink.current) 0.dp else 12.dp))
                                    .clickable(role = Role.Button) { onSearchAuthor(author) }
                                    .heightIn(min = 48.dp)
                                    .padding(horizontal = 12.dp, vertical = 12.dp),
                            )
                            Spacer(Modifier.height(8.dp))
                        }
                        Text(
                            listOf(
                                statusLabel(d?.status ?: card.status),
                                formatChapters(d?.chapters ?: card.chapters),
                                formatSize(d?.sizeBytes ?: card.sizeBytes),
                            ).filter { it.isNotBlank() }.joinToString(" · "),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        formatUpdated(d?.updatedAt ?: card.updatedAt).takeIf { it.isNotEmpty() }?.let {
                            Spacer(Modifier.height(4.dp))
                            Text(it, style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        val genres = d?.genres ?: card.genres
                        if (genres.isNotEmpty()) {
                            Spacer(Modifier.height(4.dp))
                            Text(genres.joinToString(", "),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        val percent = localPercent ?: d?.progress?.normalizedPercent ?: card.progressPercent
                        if (percent != null && percent > 0) {
                            Spacer(Modifier.height(8.dp))
                            ThinProgressBar(percent.toFloat())
                            Spacer(Modifier.height(4.dp))
                            Text(
                                listOfNotNull(
                                    formatPercent(percent),
                                    (localChapter ?: d?.progress?.chapterIndex
                                        ?: card.lastChapter)
                                        ?.takeIf { it >= 0 }
                                        ?.let { formatChapterLabel(it) },
                                ).joinToString(" · "),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                if (notice != null) {
                    Row(
                        Modifier.fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(notice!!, Modifier.weight(1f),
                            color = if (authError) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            style = MaterialTheme.typography.bodyMedium)
                        if (authError) {
                            Spacer(Modifier.width(8.dp))
                            HouseTextButton(
                                onClick = onSignInAgain,
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) { Text("Sign in again") }
                        }
                    }
                }
                // Reserve the rating space before it loads, so the
                // buttons below do not shift down when it arrives.
                Box(Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                    Column(
                        Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement =
                            androidx.compose.foundation.layout.Arrangement
                                .spacedBy(4.dp),
                    ) {
                        d?.signalLines?.forEach { signal ->
                            Text(signal,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        // Translation and proofread facts, in
                        // plain words. Rows show when the detail
                        // has loaded or the card already carries
                        // the facts. Before that, no claim. An
                        // old server sends no facts: translation
                        // reads not checked, and no proofread row
                        // appears. The app never guesses.
                        val factsKnown = d != null ||
                            card.translationQuality != null ||
                            card.proofreadChapters != null ||
                            card.proofreadTotal != null
                        if (factsKnown) {
                            Text(
                                translationDetailLine(
                                    card.translationQuality),
                                style = MaterialTheme
                                    .typography.bodyMedium,
                                color = MaterialTheme.colorScheme
                                    .onSurfaceVariant)
                            proofreadDetailLine(
                                card.proofreadChapters,
                                card.proofreadTotal,
                                card.proofreadPercent,
                            )?.let { line ->
                                Text(line,
                                    style = MaterialTheme
                                        .typography.bodyMedium,
                                    color = MaterialTheme
                                        .colorScheme.onSurfaceVariant)
                            }
                            proofreadArrivesNote(
                                card.proofreadChapters,
                                card.proofreadTotal,
                            )?.let { note ->
                                Text(note,
                                    style = MaterialTheme
                                        .typography.bodyMedium,
                                    color = MaterialTheme
                                        .colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }

                Column(
                    Modifier.padding(
                        start = 16.dp, end = 16.dp,
                        top = 8.dp, bottom = 16.dp),
                ) {
                    PrimaryAction(
                        if ((localPercent ?: d?.progress?.normalizedPercent
                                ?: card.progressPercent ?: 0.0) > 0)
                            "Continue reading" else "Read",
                        icon = Icons.AutoMirrored.Filled.MenuBook,
                    ) { onRead(bookId) }
                    Spacer(Modifier.height(12.dp))
                    if (downloadProgress != null) {
                        ThinProgressBar(downloadProgress ?: 0f)
                        Spacer(Modifier.height(8.dp))
                        Text("Downloading. ${displayPercent(
                            downloadProgress ?: 0f,
                            LocalEink.current)}%",
                            style = MaterialTheme.typography.bodyMedium)
                    } else if (downloaded) {
                        if (pendingChapters > 0) {
                            SecondaryAction(
                                "Get ${newChaptersLabel(pendingChapters)}",
                                enabled = !busy, loading = busy,
                                icon = Icons.Filled.Download,
                            ) {
                                scope.launch {
                                    busy = true; notice = null
                                    try {
                                        notice = app.repository
                                            .updateDownloadedBook(bookId)
                                        pendingChapters = 0
                                    } catch (e: Exception) {
                                        android.util.Log.e(
                                            "ZayiUpdate",
                                            "manual check " +
                                                "book=$bookId failed", e)
                                        authError = isAuthError(e)
                                        // Plain local errors keep
                                        // their words. Server and
                                        // network errors map plain.
                                        notice = if (e is
                                                IllegalStateException &&
                                            !e.message.isNullOrBlank()
                                        ) e.message else
                                            plainErrorMessage(
                                                e, bookContext = true)
                                    } finally {
                                        busy = false
                                    }
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                        }
                        // Plain offline status: chapters held,
                        // chapters waiting, improved text state.
                        // No hashes or technical fields.
                        Text(
                            offlineStatusText(
                                heldChapters,
                                detail?.chapters ?: card.chapters,
                                pendingChapters,
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(4.dp))
                        // Plain text, not a dead button.
                        Text(
                            "On this device. You can read offline.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.heightIn(min = 48.dp)
                                .padding(vertical = 12.dp),
                        )
                        if (pendingChapters <= 0) {
                            SecondaryAction(
                                "Check for improved chapters",
                                enabled = !busy, loading = busy,
                                icon = Icons.Filled.Refresh,
                            ) {
                                scope.launch {
                                    busy = true; notice = null
                                    try {
                                        notice = app.repository
                                            .updateDownloadedBook(bookId)
                                    } catch (e: Exception) {
                                        android.util.Log.e(
                                            "ZayiUpdate",
                                            "manual check " +
                                                "book=$bookId failed", e)
                                        authError = isAuthError(e)
                                        // Plain local errors keep
                                        // their words. Server and
                                        // network errors map plain.
                                        notice = if (e is
                                                IllegalStateException &&
                                            !e.message.isNullOrBlank()
                                        ) e.message else
                                            plainErrorMessage(
                                                e, bookContext = true)
                                    } finally {
                                        busy = false
                                    }
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                        }
                        SecondaryAction("Delete download", enabled = !busy) {
                            confirmDeleteDownload = true
                        }
                    } else {
                        SecondaryAction(
                            "Download for offline", enabled = !busy,
                            loading = busy, icon = Icons.Filled.Download,
                        ) {
                            scope.launch {
                                busy = true; notice = null; downloadProgress = 0f
                                try {
                                    app.repository.download(bookId) { done, total ->
                                        if (total > 0) downloadProgress =
                                            done.toFloat() / total.toFloat()
                                    }
                                    downloaded = true
                                    notice = "Downloaded. You can read this book offline."
                                } catch (e: Exception) {
                                    authError = isAuthError(e)
                                    notice = if (
                                        e.message?.startsWith("Wi-Fi only") == true
                                    ) {
                                        e.message
                                    } else {
                                        plainErrorMessage(e, bookContext = true)
                                    }
                                } finally {
                                    downloadProgress = null; busy = false
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    // Finished and Follow are quieter than Read and
                    // Download: two text buttons in one row.
                    val finished = d?.finished ?: card.finished
                    val following = d?.following ?: card.following
                    Row(
                        Modifier.fillMaxWidth()
                            .height(IntrinsicSize.Min),
                    ) {
                        HouseTextButton(
                            onClick = {
                                scope.launch {
                                    busy = true; notice = null
                                    try {
                                        app.repository.setFinished(bookId, !finished)
                                        detail = detail?.copy(finished = !finished)
                                        cached = cached?.copy(finished = !finished)
                                        notice = if (!finished) "Marked finished."
                                            else "Finished mark removed."
                                    } catch (e: Exception) {
                                        authError = isAuthError(e)
                                        notice = plainErrorMessage(e)
                                    } finally { busy = false }
                                }
                            },
                            enabled = !busy,
                            modifier = Modifier.weight(1f).fillMaxHeight()
                                .heightIn(min = 48.dp),
                        ) {
                            Text(
                                if (finished) "Finished. Tap to undo"
                                    else "Mark finished",
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        HouseTextButton(
                            onClick = {
                                scope.launch {
                                    busy = true; notice = null
                                    try {
                                        app.repository.setFollowing(bookId, !following)
                                        detail = detail?.copy(following = !following)
                                        cached = cached?.copy(following = !following)
                                        notice = if (!following)
                                            "Following. Daily note: new chapters " +
                                                "in followed books."
                                        else "No longer following this book."
                                    } catch (e: Exception) {
                                        authError = isAuthError(e)
                                        notice = plainErrorMessage(e)
                                    } finally { busy = false }
                                }
                            },
                            enabled = !busy,
                            modifier = Modifier.weight(1f).fillMaxHeight()
                                .heightIn(min = 48.dp),
                        ) {
                            Text(
                                if (following) "Following. Tap to stop"
                                    else "Follow for new chapters",
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }

                // Where you left off, catch-up, and finish planner.
                val totalChapters = d?.chapters ?: card.chapters
                val currentChapter = localChapter ?: d?.progress?.chapterIndex
                    ?: card.lastChapter
                if (totalChapters > 0 && currentChapter != null &&
                    currentChapter >= 0
                ) {
                    val chaptersLeft = (totalChapters - currentChapter - 1)
                        .coerceAtLeast(0)
                    Column(Modifier.padding(horizontal = 16.dp)) {
                        Text(
                            "Where you left off",
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            buildString {
                                append(formatChapterLabel(currentChapter))
                                val pct = localPercent
                                    ?: d?.progress?.normalizedPercent
                                    ?: card.progressPercent
                                if (pct != null && pct > 0) {
                                    append(" · " + formatPercent(pct))
                                }
                                if (localUpdatedMs > 0) {
                                    val days = (System.currentTimeMillis() -
                                        localUpdatedMs) / 86_400_000
                                    append(when {
                                        days <= 0L -> " · read today"
                                        days == 1L -> " · read yesterday"
                                        days < 30 -> " · read $days days ago"
                                        else -> " · read over a month ago"
                                    })
                                }
                            },
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (chaptersLeft > 0) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "Catch up: %,d chapters to the latest."
                                    .format(chaptersLeft),
                                style = MaterialTheme.typography.bodyLarge,
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "Finish in:",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.height(8.dp))
                            SegmentedChoice(
                                labels = listOf(
                                    "7 days", "14 days", "30 days", "60 days"),
                                selectedIndex = listOf(7, 14, 30, 60)
                                    .indexOf(planDays),
                                onSelect = { index ->
                                    planDays = listOf(7, 14, 30, 60)[index]
                                },
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "About %,d chapters a day for %d days."
                                    .format(
                                        chaptersPerDay(chaptersLeft, planDays),
                                        planDays),
                                style = MaterialTheme.typography.bodyLarge,
                            )
                        } else {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "You are at the latest chapter.",
                                style = MaterialTheme.typography.bodyLarge,
                            )
                        }
                        Spacer(Modifier.height(24.dp))
                    }
                }

                d?.synopsis?.takeIf { it.isNotBlank() }?.let { synopsis ->
                    Text("About this book", style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.padding(horizontal = 16.dp))
                    Spacer(Modifier.height(8.dp))
                    // Server synopses carry literal entities and
                    // hard breaks. Clean them into paragraphs and
                    // space every paragraph the same (12dp), so
                    // the text rhythm matches every other screen.
                    val paragraphs = cleanParagraphs(synopsis)
                    paragraphs.forEachIndexed { index, paragraph ->
                        Text(paragraph,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.padding(horizontal = 16.dp))
                        if (index < paragraphs.lastIndex) {
                            Spacer(Modifier.height(12.dp))
                        }
                    }
                    Spacer(Modifier.height(24.dp))
                }

                val volumes = d?.volumes ?: emptyList()
                if (volumes.isNotEmpty()) {
                    Text(
                        "Books in this series",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                    Spacer(Modifier.height(8.dp))
                    volumes.forEachIndexed { index, volume ->
                        Row(
                            Modifier.fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp)
                                .clip(RoundedCornerShape(
                                    if (LocalEink.current) 0.dp else 12.dp))
                                .background(
                                    MaterialTheme.colorScheme.surfaceVariant)
                                .border(
                                    1.dp, MaterialTheme.colorScheme.outline,
                                    RoundedCornerShape(
                                        if (LocalEink.current) 0.dp else 12.dp))
                                .clickable(enabled = volume.id != bookId, role = Role.Button) { onOpenBook(volume.id) }
                                .heightIn(min = if (LocalEink.current) 56.dp else 48.dp)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    "${index + 1}. " +
                                        (volume.volumeLabel ?: volume.title),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = if (volume.id == bookId)
                                        MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurface,
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    listOfNotNull(
                                        formatCoverBadge(
                                            volume.choice?.rating,
                                            volume.choice?.ratingVotes ?: 0,
                                            volume.choice?.readCount),
                                        formatChapters(volume.chapters),
                                        formatSize(volume.sizeBytes),
                                        volume.progressPercent
                                            ?.takeIf { it > 0 }
                                            ?.let { formatPercent(it) },
                                        if (volume.finished) "Finished" else null,
                                    ).joinToString(" · "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (volume.id == bookId) {
                                Text("You are here",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
                // Clear of the floating continue button.
                Spacer(Modifier.height(96.dp))
            }
        }
    }
    }

    if (confirmDeleteDownload) {
        HouseAlertDialog(
            onDismissRequest = { confirmDeleteDownload = false },
            title = { Text("Delete this download?") },
            text = {
                Text("The book file leaves this device. " +
                    "Your progress stays on the server. " +
                    "You can download it again.")
            },
            confirmButton = {
                HouseTextButton(onClick = {
                    confirmDeleteDownload = false
                    scope.launch {
                        busy = true; notice = null
                        app.repository.deleteDownload(bookId)
                        downloaded = false; busy = false
                        notice = "Download deleted. " +
                            "Progress stays on the server."
                    }
                }) { Text("Delete download") }
            },
            dismissButton = {
                HouseTextButton(onClick = { confirmDeleteDownload = false }) {
                    Text("Keep it")
                }
            },
        )
    }
}
