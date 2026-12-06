package id.zayi.reader.ui.library

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import id.zayi.reader.ZayiApp
import id.zayi.reader.data.BookCard
import id.zayi.reader.ui.LocalEink
import id.zayi.reader.ui.common.BookCover
import id.zayi.reader.ui.common.EmptyState
import id.zayi.reader.ui.common.formatChapterLabel
import id.zayi.reader.ui.common.formatChapters
import id.zayi.reader.ui.common.formatPercent
import id.zayi.reader.ui.common.formatSize
import kotlinx.coroutines.launch

/**
 * Downloaded books. Works fully offline: this screen reads Room only.
 * Shows each size, the storage total, and a delete action per book.
 */
@Composable
fun LibraryScreen(onOpenBook: (Long) -> Unit, onRead: (Long) -> Unit) {
    val context = LocalContext.current
    val app = context.applicationContext as ZayiApp
    val scope = rememberCoroutineScope()
    val downloads by app.repository.downloadsFlow.collectAsState(initial = emptyList())
    val totalBytes by app.repository.downloadBytesFlow.collectAsState(initial = 0L)
    var cards by remember { mutableStateOf<Map<Long, BookCard>>(emptyMap()) }
    var confirmDelete by remember { mutableStateOf<Long?>(null) }

    LaunchedEffect(downloads) {
        cards = downloads.mapNotNull { download ->
            app.repository.cachedCard(download.bookId)?.let { download.bookId to it }
        }.toMap()
    }

    Column(Modifier.fillMaxSize()) {
        Text("Library", style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(16.dp))
        Text(
            if (downloads.isEmpty()) "Downloaded books stay on this device."
            else "${downloads.size} downloaded · ${formatSize(totalBytes)} on this device",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        Spacer(Modifier.height(8.dp))
        if (downloads.isEmpty()) {
            EmptyState(
                "No downloads yet",
                "Open a book and tap Download for offline. " +
                    "Downloaded books open with no network.",
            )
        } else {
            LazyColumn(Modifier.fillMaxSize()) {
                items(downloads, key = { it.bookId }) { download ->
                    val card = cards[download.bookId]
                    Row(
                        Modifier.fillMaxWidth()
                            .clickable { onRead(download.bookId) }
                            .heightIn(min = if (LocalEink.current) 56.dp else 48.dp)
                            .padding(horizontal = 16.dp, vertical = 8.dp),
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
                        TextButton(onClick = { onOpenBook(download.bookId) }) {
                            Text("Details")
                        }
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
        AlertDialog(
            onDismissRequest = { confirmDelete = null },
            title = { Text("Delete this download?") },
            text = {
                Text("The book file leaves this device. " +
                    "Your progress stays on the server. You can download it again.")
            },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch { app.repository.deleteDownload(bookId) }
                    confirmDelete = null
                }) { Text("Delete download") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = null }) { Text("Keep it") }
            },
        )
    }
}
