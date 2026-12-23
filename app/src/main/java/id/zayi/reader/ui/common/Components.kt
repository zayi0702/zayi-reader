package id.zayi.reader.ui.common

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import id.zayi.reader.ui.einkFlingBehavior
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import id.zayi.reader.ZayiApp
import id.zayi.reader.data.BookCard
import id.zayi.reader.ui.House
import id.zayi.reader.ui.LocalEink
import id.zayi.reader.ui.homeCardWidthDp
import id.zayi.reader.ui.pagePaddingDp

/**
 * Cover with an honest placeholder below the image layer. The placeholder
 * shows only when there is no cover or the load fails. It never paints over
 * a loaded cover (films-site stacking bug, 6 Dec 2026).
 */
@Composable
fun BookCover(
    book: BookCard, modifier: Modifier = Modifier,
    // Space kept clear at the top right for an overlay button,
    // so a chip never slides under it and clips ("Proofrea").
    topEndReserve: Dp = 0.dp,
) {
    val context = LocalContext.current
    val app = context.applicationContext as? ZayiApp
    val appSettings = app?.settings?.state?.collectAsState()?.value
    val showBadges = appSettings?.showCoverBadges ?: true
    BoxWithConstraints(modifier = modifier) {
        // Radius scales with cover size. 12dp on a 48dp cover is a
        // squircle, not a book. E-ink stays square. The 3-per-row
        // Browse grid gives covers about 90-105dp, so that band
        // gets 8dp and tighter placeholder padding below.
        val coverWidth = maxWidth
        val narrowCover = coverWidth < 112.dp
        val coverShape = RoundedCornerShape(
            when {
                LocalEink.current -> 0.dp
                coverWidth < 80.dp -> 6.dp
                narrowCover -> 8.dp
                else -> House.Radius
            })
        Box(
            Modifier.fillMaxSize().clip(coverShape)
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .border(1.dp, MaterialTheme.colorScheme.outline, coverShape),
        ) {
        // Placeholder like a plain book cover: serif title at the
        // top left, author below, a thin rule under it. It sits
        // below the image layer and never paints over a cover.
        Column(
            modifier = Modifier.align(Alignment.TopStart)
                .fillMaxWidth()
                .padding(if (narrowCover) 8.dp else 12.dp),
        ) {
            Text(
                book.title,
                style = if (narrowCover) {
                    MaterialTheme.typography.titleSmall
                } else MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 4, overflow = TextOverflow.Ellipsis,
            )
            book.author?.takeIf { it.isNotBlank() }?.let { author ->
                Spacer(Modifier.height(4.dp))
                Text(
                    author, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(8.dp))
            Box(
                Modifier.width(32.dp).height(2.dp)
                    .background(MaterialTheme.colorScheme.primary),
            )
        }
        Icon(
            Icons.AutoMirrored.Filled.MenuBook, contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.align(Alignment.BottomStart)
                .padding(if (narrowCover) 8.dp else 12.dp).size(20.dp),
        )
        if (!book.coverUrl.isNullOrBlank()) {
            // One request per cover address. A new request on
            // every recomposition made Coil restart loads and
            // covers flicker while scrolling.
            val eink = LocalEink.current
            val auth = app?.api?.authHeader()
            // Lazy covers: the grid only builds cards near the
            // screen, and each cover decodes at card size, not
            // full size. On a slow connection the title
            // placeholder below shows first and the art folds
            // in when it lands. Nothing waits on the cover.
            val density = LocalDensity.current.density
            val coverPx = ((coverWidth.value * density)
                .toInt().coerceIn(150, 660)) to
                ((coverWidth.value * 1.5f * density)
                    .toInt().coerceIn(225, 990))
            val request = remember(
                book.coverUrl, eink, auth, coverPx,
            ) {
                ImageRequest.Builder(context)
                    .data(book.coverUrl)
                    .crossfade(!eink)
                    .apply {
                        auth?.let { (k, v) -> addHeader(k, v) }
                        if (coverPx.first > 0 && coverPx.second > 0) {
                            size(coverPx.first, coverPx.second)
                            precision(Precision.INEXACT)
                        }
                    }
                    .build()
            }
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
        // Spine edge: a dark hinge line and a light fold line
        // at the left, so the cover reads as a bound book, not
        // a flat tile. E-ink keeps a plain hard border only.
        if (!LocalEink.current) {
            Box(
                Modifier.align(Alignment.CenterStart)
                    .fillMaxHeight().width(3.dp)
                    .background(Color.Black.copy(alpha = 0.22f)),
            )
            Box(
                Modifier.align(Alignment.CenterStart)
                    .padding(start = 3.dp)
                    .fillMaxHeight().width(1.dp)
                    .background(Color.White.copy(alpha = 0.10f)),
            )
        }
        // Top-left chips stack: New first, proofread or MTL
        // under it. The rating bar owns the bottom. The info
        // button owns the top right on Continue cards. This
        // corner is free, so no badge covers another badge.
        // "N new" and proofread keep copper: the news and the
        // improvement. Plain "New" and "MTL" stay neutral.
        // Small covers skip the chips; the words would wrap
        // and crowd the art.
        // Badge backs are see-through (Zen, 2026-12-07): a light
        // dark scrim for plain chips, copper at 72% for copper
        // chips. White or dark text plus a small shadow keeps
        // the words legible on light and dark cover art. E-ink
        // stays solid black and white. A see-through grey would
        // ghost and the words would fade there.
        val badgeTextShadow = if (LocalEink.current) null else Shadow(
            color = Color.Black.copy(alpha = 0.85f),
            offset = Offset(0f, 1f), blurRadius = 2f)
        val showNewChip = book.isNew || book.newChapters > 0 ||
            isRecent(book.updatedAt)
        val proofBadge = proofreadBadge(
            book.proofreadChapters, book.proofreadTotal,
            book.proofreadPercent, book.translationQuality,
            compact = narrowCover)
        if (showBadges && coverWidth >= 80.dp &&
            (showNewChip || proofBadge != null)) {
            Column(
                Modifier.align(Alignment.TopStart)
                    .padding(
                        start = if (narrowCover) 6.dp else 8.dp,
                        // With an info button at the top right,
                        // chips sit below it at full width. Beside
                        // it, "Proofread" ellipsised to "Proofr...".
                        top = if (topEndReserve > 0.dp) {
                            54.dp
                        } else if (narrowCover) 6.dp else 8.dp,
                        end = 8.dp,
                    ),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (showNewChip) {
                    val hasCount = book.newChapters > 0
                    CoverChip(
                        text = if (hasCount) {
                            "${book.newChapters} new"
                        } else "New",
                        copper = hasCount,
                        narrowCover = narrowCover,
                        badgeTextShadow = badgeTextShadow,
                    )
                }
                if (proofBadge != null) {
                    // Copper for proofread words. MTL is the
                    // one neutral word in this chip.
                    CoverChip(
                        text = proofBadge,
                        copper = proofBadge != "MTL",
                        narrowCover = narrowCover,
                        badgeTextShadow = badgeTextShadow,
                    )
                }
            }
        }
        // Rating badge on a see-through bottom bar (Zen,
        // 2026-12-07): black at 45%, down from 78%, so more of
        // the cover shows. White text with a small shadow stays
        // legible on light art. No gradient: e-ink bans
        // gradients, and e-ink keeps a solid black bar.
        // Small covers (Library rows, 48dp) skip it. The words
        // would crowd the cover and no one could read them there.
        // Browse at 3 per row gives about 90-105dp covers, so the
        // bar shows from 80dp with the compact badge words. The
        // text stays 12sp. Smaller text would not be legible.
        val badge = formatCoverBadge(
            book.rating, book.ratingVotes, book.readCount,
            compact = narrowCover)
        if (showBadges && badge != null && coverWidth >= 80.dp) {
            Box(
                Modifier.align(Alignment.BottomStart).fillMaxWidth()
                    .background(
                        if (LocalEink.current) Color.Black
                        else Color.Black.copy(alpha = 0.45f))
                    .padding(horizontal = 6.dp, vertical = 3.dp),
            ) {
                Text(
                    badge,
                    style = MaterialTheme.typography.labelMedium.copy(
                        shadow = badgeTextShadow),
                    color = Color.White,
                    maxLines = 1, softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        }
    }
}

/**
 * One cover chip. Copper chips carry dark text on copper at
 * 72%. Neutral chips carry white text on a dark scrim at
 * 45%. E-ink is solid: copper becomes the primary colour,
 * neutral becomes the surface colour with a hard border.
 * Words stay 12sp and one line, so a narrow Browse cover
 * (about 95dp at 360dp wide) still fits "Proofread 3%".
 */
@Composable
private fun CoverChip(
    text: String,
    copper: Boolean,
    narrowCover: Boolean,
    badgeTextShadow: Shadow?,
) {
    val shape = RoundedCornerShape(
        if (LocalEink.current) 0.dp else 6.dp)
    Box(
        Modifier.clip(shape)
            .background(
                when {
                    LocalEink.current && copper ->
                        MaterialTheme.colorScheme.primary
                    LocalEink.current ->
                        MaterialTheme.colorScheme.surface
                    copper -> MaterialTheme.colorScheme.primary
                        .copy(alpha = 0.72f)
                    else -> Color.Black.copy(alpha = 0.45f)
                })
            .border(
                1.dp,
                when {
                    LocalEink.current ->
                        MaterialTheme.colorScheme.outline
                    copper -> MaterialTheme.colorScheme.primary
                        .copy(alpha = 0.72f)
                    else -> Color.White.copy(alpha = 0.35f)
                },
                shape)
            .padding(
                horizontal = if (narrowCover) 5.dp else 8.dp,
                vertical = 4.dp),
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelMedium.copy(
                shadow = if (copper && !LocalEink.current) {
                    // Dark text on copper: a light shadow
                    // lifts it if the art darkens the copper.
                    Shadow(
                        color = Color.White.copy(alpha = 0.45f),
                        offset = Offset(0f, 1f), blurRadius = 2f)
                } else badgeTextShadow),
            color = when {
                copper -> MaterialTheme.colorScheme.onPrimary
                LocalEink.current ->
                    MaterialTheme.colorScheme.onSurface
                else -> Color.White
            },
            maxLines = 1, softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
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
    // E-ink track must read in black and white: #8c8c8c, not pale grey.
    trackColor: Color = if (LocalEink.current) Color(0xFF8C8C8C)
        else MaterialTheme.colorScheme.surfaceVariant,
) {
    // E-ink: move in 5% steps. A bar that creeps every chunk
    // repaints the panel for nothing.
    val shown = if (LocalEink.current) {
        (fraction.coerceIn(0f, 1f) * 20).toInt() / 20f
    } else fraction.coerceIn(0f, 1f)
    val barShape = RoundedCornerShape(
        if (LocalEink.current) 0.dp else 2.dp)
    Box(
        modifier.fillMaxWidth().height(4.dp)
            .clip(barShape).background(trackColor),
    ) {
        Box(
            Modifier.fillMaxHeight()
                .fillMaxWidth(shown)
                .clip(barShape)
                .background(color),
        )
    }
}

/**
 * Fixed text area height for card titles and fact lines.
 * The height follows the font size setting. A one-line
 * title and a two-line title take the same space. Cards
 * in a row or a grid stay the same height (Zen,
 * 2026-12-07).
 */
@Composable
private fun textAreaHeight(style: TextStyle, lines: Int): Dp {
    val density = LocalDensity.current
    if (style.lineHeight == TextUnit.Unspecified) {
        return (lines * 16).dp
    }
    return with(density) { (style.lineHeight * lines).toDp() }
}

/**
 * One fact line on a narrow card. Never wraps. A blank
 * fact still takes its line. Cards stay the same height
 * when a status or a place is missing.
 */
@Composable
private fun CardFact(text: String) {
    val style = MaterialTheme.typography.bodySmall
    val lineHeight = textAreaHeight(style, 1)
    if (text.isBlank()) {
        Spacer(Modifier.height(lineHeight))
        return
    }
    Text(
        text, style = style,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis,
        modifier = Modifier.height(lineHeight),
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
    val eink = LocalEink.current
    val cardShape = RoundedCornerShape(if (eink) 0.dp else House.Radius)
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val cardScale by animateFloatAsState(
        targetValue = if (pressed && !eink && !rememberReducedMotion()) 0.98f else 1f,
        animationSpec = tween(120), label = "cardScale",
    )
    Column(
        Modifier.width(homeCardWidthDp(
            LocalConfiguration.current.screenWidthDp, eink).dp)
            .scale(cardScale)
            .clip(cardShape)
            .combinedClickable(
                interactionSource = interaction,
                indication = if (eink) null else ripple(),
                onClick = onClick,
                onLongClick = onInfoClick,
                role = Role.Button,
            ),
    ) {
        Box(Modifier.fillMaxWidth()) {
            BookCover(
                book,
                Modifier.fillMaxWidth().aspectRatio(2f / 3f)
                    .shadow(
                        elevation = if (eink) 0.dp else 6.dp,
                        shape = cardShape,
                    ),
                topEndReserve = if (onInfoClick != null) 46.dp else 0.dp,
            )
            if (onInfoClick != null) {
                // 48dp target, 32dp visual circle with a boundary
                // line, so it covers less of the cover art.
                IconButton(
                    onClick = onInfoClick,
                    modifier = Modifier.align(Alignment.TopEnd)
                        .padding(2.dp).size(
                            if (eink) 52.dp else House.MinTarget),
                ) {
                    val infoShape = if (eink) {
                        RoundedCornerShape(0.dp)
                    } else CircleShape
                    Box(
                        Modifier.size(32.dp).clip(infoShape)
                            .background(
                                if (eink) {
                                    MaterialTheme.colorScheme.surface
                                } else {
                                    MaterialTheme.colorScheme.surface
                                        .copy(alpha = 0.92f)
                                })
                            .border(
                                if (eink) 2.dp else 1.dp,
                                MaterialTheme.colorScheme.outline,
                                infoShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Filled.Info,
                            contentDescription = "Details for ${book.title}",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        // Fixed two-line title area. A short title does
        // not make a short card.
        Text(
            book.title, style = MaterialTheme.typography.titleMedium,
            maxLines = 2, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 2.dp).height(
                textAreaHeight(
                    MaterialTheme.typography.titleMedium, 2)),
        )
        // Short facts only. The long forms clipped the chapter number
        // off the card edge (milestone 4, defect 6).
        // Ranking cards carry their rank fact instead of status.
        // Each fact line is fixed. A missing fact keeps
        // its line, so the meta area never changes size.
        if (book.rankLabel != null) {
            CardFact("#${book.rank} · ${book.rankLabel}")
        } else {
            CardFact(statusLabel(book.status))
        }
        CardFact("${formatChaptersShort(book.chapters)} · ${formatSize(book.sizeBytes)}")
        if (showProgress) {
            // Fixed progress area. A card with no place
            // yet keeps the same height as the rest of
            // the Continue row.
            Spacer(Modifier.height(4.dp))
            ThinProgressBar(
                (book.progressPercent ?: 0.0).toFloat())
            CardFact(
                listOfNotNull(
                    formatPercent(book.progressPercent)
                        .takeIf { it.isNotBlank() },
                    book.lastChapter?.takeIf { it >= 0 }
                        ?.let { formatChapterShort(it) },
                ).joinToString(" · "),
            )
        }
    }
}

/**
 * Grid card for Browse and Search. Series collapse shows a volume
 * count. Browse is 3 per row on a phone, so the card is narrow:
 * side padding is 2dp so the cover keeps its width, the title is
 * titleSmall with two lines reserved, and long titles end with
 * an ellipsis instead of pushing the facts down.
 */
@Composable
fun BookGridCard(book: BookCard, onClick: () -> Unit) {
    val eink = LocalEink.current
    val cardShape = RoundedCornerShape(if (eink) 0.dp else House.Radius)
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val cardScale by animateFloatAsState(
        targetValue = if (pressed && !eink && !rememberReducedMotion()) 0.98f else 1f,
        animationSpec = tween(120), label = "gridCardScale",
    )
    Column(
        Modifier.scale(cardScale)
            .clip(cardShape)
            .clickable(
                interactionSource = interaction,
                indication = if (eink) null else ripple(),
                role = Role.Button, onClick = onClick,
            ),
    ) {
        BookCover(
            book,
            Modifier.fillMaxWidth().aspectRatio(2f / 3f)
                .shadow(
                    elevation = if (eink) 0.dp else 6.dp,
                    shape = cardShape,
                ),
        )
        Spacer(Modifier.height(House.BoxGap))
        // Fixed two-line title area, fixed fact lines
        // below. Grid cards in a row stay the same
        // height.
        Text(
            book.seriesTitle ?: book.title,
            style = MaterialTheme.typography.titleSmall,
            maxLines = 2, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 2.dp).height(
                textAreaHeight(
                    MaterialTheme.typography.titleSmall, 2)),
        )
        Box(Modifier.padding(horizontal = 2.dp)) {
            Column {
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
    }
}

@Composable
fun SectionTitle(text: String) {
    Row(
        Modifier.padding(
            start = pagePaddingDp(
                LocalConfiguration.current.screenWidthDp).dp,
            end = pagePaddingDp(
                LocalConfiguration.current.screenWidthDp).dp,
            top = 28.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Copper spine tick: the identity mark on every shelf.
        Box(
            Modifier.width(if (LocalEink.current) 4.dp else 3.dp)
                .height(22.dp)
                .clip(RoundedCornerShape(
                    if (LocalEink.current) 0.dp else 2.dp))
                .background(MaterialTheme.colorScheme.primary),
        )
        Spacer(Modifier.width(10.dp))
        Text(text, style = MaterialTheme.typography.titleLarge)
    }
}

/**
 * Reduced motion: the system animator scale is 0. Buttons and
 * cards then change state in one frame, like e-ink.
 */
@Composable
fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        android.provider.Settings.Global.getFloat(
            context.contentResolver,
            android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        ) == 0f
    }
}

/**
 * One premium button surface for the whole app. Every state is
 * designed, not a Material default: pressed darkens, drops the
 * shadow and scales to 0.98; hover lifts with a light wash;
 * keyboard focus gets a 2dp accent border; disabled fades and
 * does not click; loading shows a spinner beside the label and
 * does not click. E-ink and reduced motion: no scale, no
 * ripple, state change in one frame. Targets are 48dp or more,
 * 52-56dp on e-ink.
 */
@Composable
fun HouseButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    primary: Boolean = false,
    quiet: Boolean = false,
    content: @Composable RowScope.() -> Unit,
) {
    val eink = LocalEink.current
    val reduced = rememberReducedMotion()
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val focused by interaction.collectIsFocusedAsState()
    val hovered by interaction.collectIsHoveredAsState()
    val shape = RoundedCornerShape(
        if (eink) 0.dp else House.RadiusButton)
    val container = when {
        primary -> MaterialTheme.colorScheme.primary
        quiet -> MaterialTheme.colorScheme.surfaceVariant
        else -> MaterialTheme.colorScheme.surface
    }
    val contentColor = when {
        primary -> MaterialTheme.colorScheme.onPrimary
        else -> MaterialTheme.colorScheme.onSurface
    }
    val borderColor = when {
        focused && enabled -> MaterialTheme.colorScheme.primary
        primary -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.outline
    }
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled && !loading && !eink && !reduced) {
            0.98f
        } else 1f,
        animationSpec = tween(120), label = "buttonScale",
    )
    Box(
        modifier
            .scale(scale)
            .alpha(if (enabled) 1f else 0.55f)
            .shadow(
                elevation = when {
                    eink || !enabled || pressed -> 0.dp
                    primary -> 3.dp
                    quiet -> 0.dp
                    else -> 1.dp
                },
                shape = shape,
            )
            .clip(shape)
            .background(container, shape)
            .border(
                width = when {
                    eink -> 2.dp
                    focused && enabled -> 2.dp
                    else -> 1.dp
                },
                color = borderColor, shape = shape,
            )
            .clickable(
                interactionSource = interaction,
                indication = if (eink) null
                    else ripple(color = contentColor),
                enabled = enabled && !loading,
                role = Role.Button,
                onClick = onClick,
            )
            .heightIn(
                min = when {
                    eink && !quiet -> House.EinkRow
                    eink -> House.EinkTarget
                    quiet -> House.MinTarget
                    else -> 52.dp
                })
            .padding(horizontal = 20.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        // State wash over the container, under the label.
        if (enabled && (pressed || hovered) && !eink) {
            Box(
                Modifier.matchParentSize()
                    .background(
                        if (pressed) {
                            Color.Black.copy(alpha = 0.14f)
                        } else {
                            Color.White.copy(alpha = 0.07f)
                        },
                        shape,
                    ),
            )
        }
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement =
                    Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            ) {
                if (loading && !eink) {
                    CircularProgressIndicator(
                        color = contentColor,
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                    )
                }
                content()
            }
        }
    }
}

@Composable
fun EmptyState(
    title: String, body: String, actionLabel: String? = null,
    onAction: (() -> Unit)? = null, secondLabel: String? = null,
    onSecond: (() -> Unit)? = null,
) {
    Column(
        Modifier.fillMaxWidth().heightIn(min = 300.dp).padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        // Book medallion: a quiet ring with the book mark.
        val medallionShape = if (LocalEink.current) {
            RoundedCornerShape(0.dp)
        } else CircleShape
        Box(
            Modifier.size(72.dp).clip(medallionShape)
                .background(MaterialTheme.colorScheme.surface)
                .border(
                    if (LocalEink.current) 2.dp else 1.dp,
                    MaterialTheme.colorScheme.outline, medallionShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.AutoMirrored.Filled.MenuBook,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp),
            )
        }
        Spacer(Modifier.height(20.dp))
        Text(title, style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text(
            body, style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 420.dp),
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(24.dp))
            HouseButton(
                onClick = onAction, primary = true,
                modifier = Modifier.widthIn(min = 220.dp),
            ) {
                Text(actionLabel,
                    style = MaterialTheme.typography.labelLarge)
            }
        }
        if (secondLabel != null && onSecond != null) {
            Spacer(Modifier.height(12.dp))
            HouseButton(
                onClick = onSecond,
                modifier = Modifier.widthIn(min = 220.dp),
            ) {
                Text(secondLabel,
                    style = MaterialTheme.typography.labelLarge)
            }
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
        Modifier.fillMaxWidth().heightIn(min = 220.dp).padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        if (LocalEink.current) {
            Text(label, style = MaterialTheme.typography.bodyLarge)
        } else {
            Box(
                Modifier.size(72.dp).clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant,
                        CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(36.dp),
                    strokeWidth = 4.dp,
                )
            }
            Spacer(Modifier.height(16.dp))
            Text(label, style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/**
 * Skeleton row that matches the final card layout. Same
 * width, same fixed title and fact areas, so the row
 * does not jump when the books land. No spinner-only
 * screen. [showProgress] matches the Continue row.
 */
@Composable
fun SkeletonRow(showProgress: Boolean = false) {
    val titleHeight = textAreaHeight(
        MaterialTheme.typography.titleMedium, 2)
    val factHeight = textAreaHeight(
        MaterialTheme.typography.bodySmall, 1)
    val barShape = RoundedCornerShape(
        if (LocalEink.current) 0.dp else 6.dp)
    Row(
        Modifier.padding(horizontal = pagePaddingDp(
            LocalConfiguration.current.screenWidthDp).dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        repeat(6) {
            Column(Modifier.width(homeCardWidthDp(
                LocalConfiguration.current.screenWidthDp,
                LocalEink.current).dp)) {
                Box(
                    Modifier.fillMaxWidth().aspectRatio(2f / 3f)
                        .clip(RoundedCornerShape(if (LocalEink.current) 0.dp else House.Radius))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                )
                Spacer(Modifier.height(8.dp))
                Box(Modifier.fillMaxWidth().height(titleHeight)
                    .clip(barShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant))
                Spacer(Modifier.height(4.dp))
                Box(Modifier.width(80.dp).height(factHeight)
                    .clip(barShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant))
                Box(Modifier.width(96.dp).height(factHeight)
                    .clip(barShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant))
                if (showProgress) {
                    Spacer(Modifier.height(4.dp))
                    Box(Modifier.fillMaxWidth().height(4.dp)
                        .background(
                            MaterialTheme.colorScheme.surfaceVariant))
                    Box(Modifier.width(80.dp).height(factHeight)
                        .clip(barShape)
                        .background(
                            MaterialTheme.colorScheme.surfaceVariant))
                }
            }
        }
    }
}

@Composable
fun PrimaryAction(
    text: String,
    enabled: Boolean = true,
    modifier: Modifier = Modifier.fillMaxWidth(),
    loading: Boolean = false,
    icon: ImageVector? = null,
    onClick: () -> Unit,
) {
    HouseButton(
        onClick = onClick, enabled = enabled, loading = loading,
        primary = true, modifier = modifier,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null,
                modifier = Modifier.size(20.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun SecondaryAction(
    text: String,
    enabled: Boolean = true,
    modifier: Modifier = Modifier.fillMaxWidth(),
    loading: Boolean = false,
    icon: ImageVector? = null,
    onClick: () -> Unit,
) {
    // Secondary text is the text colour, not copper. Copper is
    // for the primary action and the selected state only.
    HouseButton(
        onClick = onClick, enabled = enabled, loading = loading,
        modifier = modifier,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null,
                modifier = Modifier.size(20.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}

/**
 * Small action that still looks like a button. Zen's rule:
 * anything tappable has a back and a border, never pure
 * text. Target is at least 48dp tall.
 */
@Composable
fun HouseTextButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    content: @Composable RowScope.() -> Unit,
) {
    HouseButton(
        onClick = onClick, enabled = enabled, loading = loading,
        quiet = true, modifier = modifier, content = content,
    )
}

/** House button shape: radius 14, square in e-ink. Never a pill. */
@Composable
fun houseButtonShape() =
    RoundedCornerShape(if (LocalEink.current) 0.dp else House.RadiusButton)

/**
 * One choice control for the whole app. Equal segments in a panel,
 * the picked segment solid, with a real selected state for a
 * screen reader. Replaces the old dot-plus-colour text rows.
 * Colours default to the app theme; the reader passes its own.
 */
@Composable
fun SegmentedChoice(
    labels: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceVariant,
    selectedColor: Color = MaterialTheme.colorScheme.primary,
    selectedTextColor: Color = MaterialTheme.colorScheme.onPrimary,
    textColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    borderColor: Color = MaterialTheme.colorScheme.outline,
) {
    val shape = RoundedCornerShape(
        if (LocalEink.current) 0.dp else House.Radius)
    Row(
        modifier.fillMaxWidth().clip(shape).background(containerColor)
            .border(1.dp, borderColor, shape).padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        labels.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            val segInteraction = remember { MutableInteractionSource() }
            val segPressed by segInteraction.collectIsPressedAsState()
            Box(
                Modifier.weight(1f)
                    .heightIn(min = if (LocalEink.current) 52.dp else 48.dp)
                    .shadow(
                        elevation = if (selected && !LocalEink.current && !segPressed) 2.dp else 0.dp,
                        shape = shape,
                    )
                    .clip(shape)
                    .background(if (selected) selectedColor else Color.Transparent)
                    .selectable(
                        interactionSource = segInteraction,
                        indication = if (LocalEink.current) null else ripple(),
                        selected = selected, role = Role.RadioButton,
                    ) { onSelect(index) }
                    .padding(horizontal = 4.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (selected) FontWeight.Bold
                            else FontWeight.Medium),
                    color = if (selected) selectedTextColor else textColor,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

val Transparent: Color = Color.Transparent

/**
 * Percent words for progress. E-ink moves in 5% steps, so the
 * number does not repaint the panel on every chunk. 100 always
 * shows as 100.
 */
fun displayPercent(fraction: Float, eink: Boolean): Int {
    val percent = (fraction.coerceIn(0f, 1f) * 100).toInt()
    return if (eink && percent < 100) percent / 5 * 5 else percent
}

/**
 * Menu with no animation in e-ink mode. Material's dropdown
 * fades and scales in; on e-ink that is ghosting for nothing.
 * E-ink gets a plain popup panel in one frame, square, with a
 * hard border. Colour themes keep the Material menu.
 */
@Composable
fun HouseMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceVariant,
    eink: Boolean = LocalEink.current,
    alignEnd: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    if (!eink) {
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = onDismissRequest,
            modifier = modifier,
            shape = RoundedCornerShape(House.Radius),
            containerColor = containerColor,
            content = content,
        )
        return
    }
    if (!expanded) return
    val density = LocalDensity.current
    Popup(
        alignment = if (alignEnd) Alignment.TopEnd else Alignment.TopStart,
        offset = IntOffset(0, with(density) { 56.dp.roundToPx() }),
        onDismissRequest = onDismissRequest,
        properties = PopupProperties(focusable = true),
    ) {
        Column(
            Modifier.widthIn(min = 220.dp, max = 320.dp)
                .heightIn(max = 520.dp)
                .background(containerColor)
                .border(2.dp, MaterialTheme.colorScheme.outline)
                .verticalScroll(
                    rememberScrollState(),
                    flingBehavior = einkFlingBehavior(),
                )
                .padding(vertical = 4.dp),
            content = content,
        )
    }
}

/**
 * Confirm dialog with no animation in e-ink mode. Material's
 * dialog fades and scales in. E-ink gets the whole page in
 * white with a bordered panel, in one frame. Colour themes
 * keep the Material dialog.
 */
@Composable
fun HouseAlertDialog(
    onDismissRequest: () -> Unit,
    title: @Composable () -> Unit,
    text: @Composable () -> Unit,
    confirmButton: @Composable () -> Unit,
    dismissButton: (@Composable () -> Unit)? = null,
    eink: Boolean = LocalEink.current,
) {
    if (!eink) {
        AlertDialog(
            onDismissRequest = onDismissRequest,
            title = title,
            text = text,
            confirmButton = confirmButton,
            dismissButton = dismissButton,
        )
        return
    }
    Popup(
        alignment = Alignment.Center,
        onDismissRequest = onDismissRequest,
        properties = PopupProperties(focusable = true),
    ) {
        Box(
            Modifier.fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .clickable(
                    interactionSource = remember {
                        androidx.compose.foundation.interaction
                            .MutableInteractionSource()
                    },
                    indication = null,
                ) { onDismissRequest() }
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                Modifier.widthIn(max = 560.dp).fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .border(2.dp, MaterialTheme.colorScheme.outline)
                    .clickable(
                        interactionSource = remember {
                            androidx.compose.foundation.interaction
                                .MutableInteractionSource()
                        },
                        indication = null,
                    ) {}
                    .padding(20.dp),
            ) {
                title()
                Spacer(Modifier.height(12.dp))
                text()
                Spacer(Modifier.height(20.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    dismissButton?.invoke()
                    if (dismissButton != null) {
                        Spacer(Modifier.width(12.dp))
                    }
                    confirmButton()
                }
            }
        }
    }
}
