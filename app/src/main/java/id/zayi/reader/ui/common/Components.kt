package id.zayi.reader.ui.common

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import id.zayi.reader.ZayiApp
import id.zayi.reader.data.BookCard
import id.zayi.reader.ui.House
import id.zayi.reader.ui.LocalEink

/**
 * Cover with an honest placeholder below the image layer. The placeholder
 * shows only when there is no cover or the load fails. It never paints over
 * a loaded cover (films-site stacking bug, 6 Dec 2026).
 */
@Composable
fun BookCover(book: BookCard, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val app = context.applicationContext as? ZayiApp
    val coverShape = RoundedCornerShape(if (LocalEink.current) 0.dp else House.Radius)
    BoxWithConstraints(
        modifier = modifier
            .clip(coverShape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(1.dp, MaterialTheme.colorScheme.outline, coverShape),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(8.dp),
        ) {
            Icon(
                Icons.AutoMirrored.Filled.MenuBook, contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(32.dp),
            )
            Spacer(Modifier.height(8.dp))
            Text(
                book.title, style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3, overflow = TextOverflow.Ellipsis,
            )
        }
        if (!book.coverUrl.isNullOrBlank()) {
            val request = ImageRequest.Builder(context)
                .data(book.coverUrl)
                .crossfade(!LocalEink.current)
                .apply { app?.api?.authHeader()?.let { (k, v) -> addHeader(k, v) } }
                .build()
            AsyncImage(
                model = request,
                contentDescription = "Cover of ${book.title}",
                contentScale = ContentScale.Crop,
                // E-ink is pure black and white. Covers go grey, no colour.
                colorFilter = if (LocalEink.current) {
                    ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
                } else null,
                modifier = Modifier.fillMaxSize(),
            )
        }
        if (book.isNew || book.newChapters > 0 || isRecent(book.updatedAt)) {
            Box(
                Modifier.align(Alignment.TopStart).padding(6.dp)
                    .clip(RoundedCornerShape(if (LocalEink.current) 0.dp else 6.dp))
                    .background(MaterialTheme.colorScheme.primary)
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            ) {
                Text(
                    if (book.newChapters > 0) "${book.newChapters} new" else "New",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
            }
        }
        // Rating badge on a solid bottom bar. No gradient: e-ink
        // bans gradients, and a solid bar reads on any cover art.
        // Small covers (Library rows, 48dp) skip it. The words
        // would crowd the cover and no one could read them there.
        val badge = formatCoverBadge(book.rating, book.ratingVotes, book.readCount)
        if (badge != null && maxWidth >= 96.dp) {
            Box(
                Modifier.align(Alignment.BottomStart).fillMaxWidth()
                    .background(
                        if (LocalEink.current) Color.Black
                        else Color.Black.copy(alpha = 0.78f))
                    .padding(horizontal = 6.dp, vertical = 3.dp),
            ) {
                Text(
                    badge,
                    style = MaterialTheme.typography.labelMedium
                        .copy(fontSize = 11.sp, lineHeight = 14.sp),
                    color = Color.White,
                    maxLines = 1, softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * Thin progress bar: one 3dp track, one fill. Material's indicator drew
 * two thick bars with a gap and a stop dot (milestone 4, defect 10).
 */
@Composable
fun ThinProgressBar(
    fraction: Float,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.surfaceVariant,
) {
    Box(modifier.fillMaxWidth().height(3.dp).background(trackColor)) {
        Box(
            Modifier.fillMaxHeight()
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .background(color),
        )
    }
}

/** One fact line on a narrow card. Never wraps, never clips a number. */
@Composable
private fun CardFact(text: String) {
    if (text.isBlank()) return
    Text(
        text, style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis,
    )
}

/**
 * Card for home rows: cover, title, status, chapters, size, progress.
 * When [onInfoClick] is set (Continue row), a tap resumes reading at
 * once, and book details stay one step away: the info button on the
 * cover, or a long press on the card.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BookRowCard(
    book: BookCard,
    showProgress: Boolean,
    onInfoClick: (() -> Unit)? = null,
    onClick: () -> Unit,
) {
    Column(
        Modifier.width(132.dp)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onInfoClick,
            )
            .padding(4.dp),
    ) {
        Box(Modifier.fillMaxWidth()) {
            BookCover(book, Modifier.fillMaxWidth().aspectRatio(2f / 3f))
            if (onInfoClick != null) {
                IconButton(
                    onClick = onInfoClick,
                    modifier = Modifier.align(Alignment.TopEnd)
                        .padding(2.dp).size(House.MinTarget)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)),
                ) {
                    Icon(
                        Icons.Filled.Info,
                        contentDescription = "Details for ${book.title}",
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            book.title, style = MaterialTheme.typography.titleMedium,
            maxLines = 2, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.heightIn(min = 40.dp),
        )
        // Short facts only. The long forms clipped the chapter number
        // off the card edge (milestone 4, defect 6).
        CardFact(statusLabel(book.status))
        CardFact("${formatChaptersShort(book.chapters)} · ${formatSize(book.sizeBytes)}")
        if (showProgress && book.progressPercent != null) {
            Spacer(Modifier.height(4.dp))
            ThinProgressBar(book.progressPercent.toFloat())
            CardFact(
                listOfNotNull(
                    formatPercent(book.progressPercent),
                    book.lastChapter?.takeIf { it >= 0 }?.let { formatChapterShort(it) },
                ).joinToString(" · "),
            )
        }
    }
}

/** Grid card for Browse and Search. Series collapse shows a volume count. */
@Composable
fun BookGridCard(book: BookCard, onClick: () -> Unit) {
    Column(Modifier.clickable(onClick = onClick).padding(4.dp)) {
        BookCover(book, Modifier.fillMaxWidth().aspectRatio(2f / 3f))
        Spacer(Modifier.height(8.dp))
        Text(
            book.seriesTitle ?: book.title, style = MaterialTheme.typography.titleMedium,
            maxLines = 2, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.heightIn(min = 40.dp),
        )
        CardFact(
            when {
                book.seriesCount > 1 -> "${book.seriesCount} volumes"
                book.volumeLabel != null -> book.volumeLabel
                else -> statusLabel(book.status)
            },
        )
        CardFact("${formatChaptersShort(book.chapters)} · ${formatSize(book.sizeBytes)}")
    }
}

@Composable
fun SectionTitle(text: String) {
    Text(
        text, style = MaterialTheme.typography.titleLarge,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 8.dp),
    )
}

@Composable
fun EmptyState(
    title: String, body: String, actionLabel: String? = null,
    onAction: (() -> Unit)? = null, secondLabel: String? = null,
    onSecond: (() -> Unit)? = null,
) {
    Column(
        Modifier.fillMaxWidth().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(title, style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        Text(
            body, style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(16.dp))
            Button(onClick = onAction, modifier = Modifier.heightIn(min = House.MinTarget)) {
                Text(actionLabel)
            }
        }
        if (secondLabel != null && onSecond != null) {
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = onSecond,
                modifier = Modifier.heightIn(min = House.MinTarget),
            ) { Text(secondLabel) }
        }
    }
}

@Composable
fun ErrorState(
    message: String, onRetry: () -> Unit,
    onSignInAgain: (() -> Unit)? = null,
) {
    EmptyState(
        "Something went wrong", message, "Try again", onRetry,
        secondLabel = if (onSignInAgain != null) "Sign in again" else null,
        onSecond = onSignInAgain,
    )
}

@Composable
fun LoadingState(label: String = "Loading") {
    Column(
        Modifier.fillMaxWidth().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (LocalEink.current) {
            Text(label, style = MaterialTheme.typography.bodyLarge)
        } else {
            CircularProgressIndicator(
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(56.dp),
                strokeWidth = 5.dp,
            )
            Spacer(Modifier.height(12.dp))
            Text(label, style = MaterialTheme.typography.bodyLarge)
        }
    }
}

/** Skeleton row that matches the final card layout. No spinner-only screen. */
@Composable
fun SkeletonRow() {
    Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        repeat(4) {
            Column(Modifier.width(132.dp)) {
                Box(
                    Modifier.fillMaxWidth().aspectRatio(2f / 3f)
                        .clip(RoundedCornerShape(if (LocalEink.current) 0.dp else House.Radius))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                )
                Spacer(Modifier.height(8.dp))
                Box(Modifier.fillMaxWidth().height(16.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant))
                Spacer(Modifier.height(4.dp))
                Box(Modifier.width(80.dp).height(12.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant))
            }
        }
    }
}

@Composable
fun PrimaryAction(text: String, enabled: Boolean = true, onClick: () -> Unit) {
    Button(
        onClick = onClick, enabled = enabled,
        modifier = Modifier.fillMaxWidth().heightIn(min = House.MinTarget),
        shape = RoundedCornerShape(if (LocalEink.current) 0.dp else House.Radius),
    ) { Text(text, style = MaterialTheme.typography.labelLarge) }
}

@Composable
fun SecondaryAction(text: String, enabled: Boolean = true, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick, enabled = enabled,
        modifier = Modifier.fillMaxWidth().heightIn(min = House.MinTarget),
        shape = RoundedCornerShape(if (LocalEink.current) 0.dp else House.Radius),
    ) { Text(text, style = MaterialTheme.typography.labelLarge) }
}

val Transparent: Color = Color.Transparent
