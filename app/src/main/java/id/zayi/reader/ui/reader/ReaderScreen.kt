package id.zayi.reader.ui.reader

import android.graphics.Bitmap
import android.graphics.Rect
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import android.view.PixelCopy
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.navigationBarsIgnoringVisibility
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import androidx.fragment.app.FragmentContainerView
import id.zayi.reader.ZayiApp
import id.zayi.reader.data.FontChoice
import id.zayi.reader.data.FontStore
import id.zayi.reader.data.ReaderAlignment
import id.zayi.reader.data.PageBackground
import id.zayi.reader.data.PageColumns
import id.zayi.reader.data.BookSearchHit
import id.zayi.reader.data.ReaderSettings
import id.zayi.reader.data.TapAction
import id.zayi.reader.data.db.AnnotationEntity
import id.zayi.reader.data.arcGroups
import id.zayi.reader.data.bookmarksAtPlace
import id.zayi.reader.data.extractNames
import id.zayi.reader.data.recapChapterPlan
import id.zayi.reader.data.forEink
import id.zayi.reader.data.isDoubleTap
import id.zayi.reader.data.batteryFillFraction
import id.zayi.reader.data.batteryIconText
import id.zayi.reader.data.batteryLabel
import id.zayi.reader.data.edgeTapTogglesBars
import id.zayi.reader.data.tapZone
import id.zayi.reader.data.stuckTurnChapterJump
import id.zayi.reader.data.fullRefreshDue
import id.zayi.reader.data.shouldReapplyReaderPreferences
import id.zayi.reader.data.readerLayoutKey
import id.zayi.reader.data.warmActive
import id.zayi.reader.data.formatRemaining
import id.zayi.reader.data.findGlossaryInText
import id.zayi.reader.data.glossaryKindLabel
import id.zayi.reader.data.matchGlossary
import id.zayi.reader.data.api.AUTH_ENDED_MESSAGE
import id.zayi.reader.data.api.ApiException
import id.zayi.reader.data.api.isAuthError
import id.zayi.reader.data.api.plainErrorMessage
import id.zayi.reader.data.api.GlossaryEntryDto
import id.zayi.reader.data.api.QuoteToBookmarksRequestDto
import id.zayi.reader.data.api.quoteLocator
import id.zayi.reader.reader.OpenedBook
import id.zayi.reader.reader.TtsController
import id.zayi.reader.reader.ReaderPosition
import id.zayi.reader.reader.ReadiumGateway
import id.zayi.reader.ui.LocalEink
import id.zayi.reader.ui.chapterDrawerWidthDp
import id.zayi.reader.ui.pagePaddingDp
import id.zayi.reader.ui.readerPageMaxWidthDp
import id.zayi.reader.ui.readerSheetMaxWidthDp
import id.zayi.reader.ui.effectiveColumns
import id.zayi.reader.ui.ReaderColors
import id.zayi.reader.ui.ReaderTheme
import id.zayi.reader.ui.einkFlingBehavior
import id.zayi.reader.ui.common.HouseAlertDialog
import id.zayi.reader.ui.common.HouseMenu
import id.zayi.reader.ui.common.displayPercent
import id.zayi.reader.ui.common.ErrorState
import id.zayi.reader.ui.common.LoadingState
import id.zayi.reader.ui.common.SegmentedChoice
import id.zayi.reader.ui.common.ThinProgressBar
import id.zayi.reader.ui.common.houseButtonShape
import id.zayi.reader.ui.common.cleanParagraphText
import id.zayi.reader.ui.common.cleanParagraphs
import id.zayi.reader.ui.common.formatChapterLabel
import id.zayi.reader.ui.common.clockLabel
import id.zayi.reader.ui.common.formatPercent
import id.zayi.reader.ui.common.readerProgressLabel
import id.zayi.reader.ui.common.HouseTextButton
import id.zayi.reader.ui.readerColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Leftover height after fitting whole text lines into the page.
 * The page area is snapped to an integer number of lines for
 * the current font size and line spacing, and this remainder
 * is split between the top and bottom margins. Without it the
 * remainder piles up as blank space under the last line, on
 * top of the reserved chrome bands (Zen screenshot,
 * 2026-12-07: large free space at the bottom in read mode).
 * Returns 0 when there is nothing sensible to snap.
 */
internal fun pageGridRemainderDp(availableDp: Float, lineDp: Float): Float =
    if (availableDp <= 0f || lineDp <= 0f) 0f
    else availableDp % lineDp

// No Bars button (Zen, 2026-12-23): it sat in the right
// tap zone, so a next-page tap opened bars, and its 72dp
// band wasted page height. Centre double tap opens bars.
// Bottom reserve is a small breathing margin only.
internal fun pageBottomReserveDp(eink: Boolean): Float =
    if (eink) 4f else 8f

/**
 * No scrollbar, no overscroll bounce in the page
 * (Zen page shake, 2026-12-23). The WebView thumb
 * flickered at the right edge on touch, and the
 * overscroll glow moved the page on drags. Moon+
 * full mode shows neither. Guarded: only views that
 * still show them are touched, so repeat calls from
 * layout changes cannot loop.
 */
internal fun stabilisePageView(view: android.view.View) {
    if (view.isVerticalScrollBarEnabled) {
        view.isVerticalScrollBarEnabled = false
    }
    if (view.isHorizontalScrollBarEnabled) {
        view.isHorizontalScrollBarEnabled = false
    }
    if (view.overScrollMode != android.view.View.OVER_SCROLL_NEVER) {
        view.overScrollMode = android.view.View.OVER_SCROLL_NEVER
    }
    if (view is android.view.ViewGroup) {
        for (i in 0 until view.childCount) {
            stabilisePageView(view.getChildAt(i))
        }
    }
}

/**
 * Battery icon with the percent inside it (Zen,
 * 2026-12-23). Fill level shows charge. Percent text
 * is drawn twice: text colour on the empty part,
 * page colour clipped to the filled part, so it
 * stays readable at every level, every theme.
 * E-ink: square, black fill, white text on fill.
 * Bolt beside it while charging. Fixed size, so
 * the info row never shifts or overlaps.
 */
@Composable
private fun BatteryIcon(
    percent: Int,
    charging: Boolean,
    colors: ReaderColors,
    eink: Boolean,
) {
    if (percent !in 0..100) return
    val label = batteryIconText(percent)
    val fillColor = when {
        eink -> Color.Black
        percent <= 20 && !charging -> Color(0xFFD64541)
        else -> colors.accent
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.semantics {
            contentDescription = batteryLabel(percent, charging)
        },
    ) {
        if (charging) {
            Icon(
                Icons.Filled.Bolt,
                contentDescription = null,
                tint = if (eink) Color.Black else colors.accent,
                modifier = Modifier.size(14.dp),
            )
            Spacer(Modifier.width(2.dp))
        }
        Canvas(Modifier.size(width = 44.dp, height = 20.dp)) {
            val capW = 3.dp.toPx()
            val gap = 1.dp.toPx()
            val bodyW = size.width - capW - gap
            val bodyH = size.height
            val radius = if (eink) 0f else 5.dp.toPx()
            val inset = 2.dp.toPx()
            val fillW = (bodyW - inset * 2) *
                batteryFillFraction(percent)
            // Charge fill first, outline over it.
            if (fillW > 0f) {
                drawRoundRect(
                    color = fillColor,
                    topLeft = Offset(inset, inset),
                    size = Size(fillW, bodyH - inset * 2),
                    cornerRadius = CornerRadius(
                        maxOf(0f, radius - inset),
                        maxOf(0f, radius - inset)),
                )
            }
            drawRoundRect(
                color = colors.text,
                topLeft = Offset(0.75.dp.toPx(), 0.75.dp.toPx()),
                size = Size(
                    bodyW - 1.5.dp.toPx(),
                    bodyH - 1.5.dp.toPx()),
                cornerRadius = CornerRadius(radius, radius),
                style = Stroke(width = 1.5.dp.toPx()),
            )
            // Terminal cap.
            drawRoundRect(
                color = colors.text,
                topLeft = Offset(
                    bodyW + gap, bodyH / 2 - 4.dp.toPx()),
                size = Size(capW, 8.dp.toPx()),
                cornerRadius = CornerRadius(
                    if (eink) 0f else 1.5.dp.toPx(),
                    if (eink) 0f else 1.5.dp.toPx()),
            )
            // Percent inside, readable on fill and empty.
            val paint = android.graphics.Paint().apply {
                isAntiAlias = true
                textAlign = android.graphics.Paint.Align.CENTER
                textSize = 11.sp.toPx()
                typeface = android.graphics.Typeface.create(
                    android.graphics.Typeface.DEFAULT,
                    android.graphics.Typeface.BOLD)
            }
            val baseline = bodyH / 2 -
                (paint.descent() + paint.ascent()) / 2
            paint.color = colors.text.toArgb()
            drawContext.canvas.nativeCanvas.drawText(
                label, bodyW / 2, baseline, paint)
            if (fillW > 0f) {
                paint.color = colors.bg.toArgb()
                clipRect(
                    left = inset, top = inset,
                    right = inset + fillW,
                    bottom = bodyH - inset,
                ) {
                    drawContext.canvas.nativeCanvas.drawText(
                        label, bodyW / 2, baseline, paint)
                }
            }
        }
    }
}

/** Reader bands in dp. One source for chrome and page. */
internal data class ReaderBands(
    val topBand: Float,
    val bottomBand: Float,
    val pageTopReserve: Float,
    val pageBottomReserve: Float,
    val infoRowHeight: Float,
)

/**
 * Bars never cover text (Zen screenshot, 2026-12-23).
 * Bars open: page fits between the bars. Bars closed:
 * full page, one info row in the top safe area only.
 * Top safe area covers status bar and camera cutout,
 * even while system bars are hidden. Moon+ parity:
 * header carries its own cutout spacer; battery and
 * clock keep full width; chapter text yields first.
 */
internal fun readerBands(
    chrome: Boolean,
    eink: Boolean,
    showRemainingTime: Boolean,
    topSafeDp: Float,
    bottomSafeDp: Float,
): ReaderBands {
    val info = maxOf(24f, topSafeDp)
    val top = info + 49f
    // +52: visible Previous / Next chapter buttons.
    // A stuck tap must have a button recovery, not
    // only the chapter list (Zen, 2026-12-25).
    val bottom = (if (showRemainingTime) 62f else 44f) +
        52f + bottomSafeDp
    return if (chrome) ReaderBands(
        topBand = top, bottomBand = bottom,
        pageTopReserve = top, pageBottomReserve = bottom,
        infoRowHeight = info,
    ) else ReaderBands(
        topBand = top, bottomBand = bottom,
        pageTopReserve = info,
        pageBottomReserve = bottomSafeDp +
            pageBottomReserveDp(eink),
        infoRowHeight = info,
    )
}

/** How the chapter drawer closes. E-ink snaps; colour slides. */
internal enum class DrawerCloseMode { SNAP, SLIDE }

internal fun drawerCloseMode(eink: Boolean): DrawerCloseMode =
    if (eink) DrawerCloseMode.SNAP else DrawerCloseMode.SLIDE

/**
 * Reader. Readium EPUB navigator in a fragment, Compose chrome around it.
 *
 * Tap zones: left back, right forward, centre double tap
 * shows or hides chrome. E-ink right zone starts at 55%
 * and edge taps never open chrome. System bars hide in
 * the reader. One slim info row replaces them: chapter
 * and percent read, clock, battery. Volume keys turn
 * pages. Progress saves
 * locally on every page
 * turn, then queues for the server. A chapter jump from the drawer is an
 * explicit write, the only kind that may rewind.
 * No TTS button in V1. Read-aloud is V2 (see reader/ReadAloud.kt).
 *
 * V1.x display depth: edge slide (left brightness, right font size), warm
 * blue-light filter, paragraph spacing / indent / alignment, custom font,
 * keep-one-line context strip, remaining-time estimate. [autoReaderTheme]
 * is the day/night override from the auto theme switch; null means use
 * the reader theme setting. E-ink never gets the filter or animation.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ReaderScreen(
    bookId: Long,
    autoReaderTheme: ReaderTheme? = null,
    onBack: () -> Unit,
    onSignInAgain: () -> Unit = {},
) {
    val context = LocalContext.current
    val app = context.applicationContext as ZayiApp
    val activity = context as FragmentActivity
    val scope = rememberCoroutineScope()
    val settings by app.settings.state.collectAsState()
    val storedReader = settings.reader
    val config0 = androidx.compose.ui.platform
        .LocalConfiguration.current
    val readerSettings = (if (autoReaderTheme != null &&
        storedReader.theme != ReaderTheme.EINK
    ) storedReader.copy(theme = autoReaderTheme) else storedReader)
        // E-ink colours: paged reading and the large forward
        // tap zone always, whatever colour themes saved.
        .forEink()
        // Resolve columns in app code. Readium AUTO is
        // opaque; TWO on a phone or e-ink is unreadable.
        .let { base ->
            val cols = if (base.theme == ReaderTheme.EINK) 1
            else effectiveColumns(base.columns,
                config0.screenWidthDp, config0.screenHeightDp)
            base.copy(columns = if (cols == 2) {
                PageColumns.TWO
            } else PageColumns.ONE)
        }
    // Latest settings for callbacks that outlive one recompose,
    // like the chapter-change preference resend below.
    val latestReaderSettings =
        androidx.compose.runtime.rememberUpdatedState(readerSettings)
    val colors = readerColors(readerSettings.theme, readerSettings.background)
    val eink = readerSettings.theme == ReaderTheme.EINK
    val density = LocalDensity.current
    // Full experience (Zen, 2026-12-23): no notification
    // bar in the reader. Swipe from an edge shows the
    // system bars briefly. Leaving restores them.
    DisposableEffect(Unit) {
        val controller = androidx.core.view.WindowCompat
            .getInsetsController(activity.window, activity.window.decorView)
        controller.systemBarsBehavior =
            androidx.core.view.WindowInsetsControllerCompat
                .BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(androidx.core.view.WindowInsetsCompat.Type.systemBars())
        onDispose {
            controller.show(
                androidx.core.view.WindowInsetsCompat.Type.systemBars())
        }
    }

    var book by remember(bookId) { mutableStateOf<OpenedBook?>(null) }
    var fragment by remember(bookId) { mutableStateOf<Fragment?>(null) }
    var error by remember(bookId) { mutableStateOf<String?>(null) }
    var authError by remember(bookId) { mutableStateOf(false) }
    var status by remember { mutableStateOf("Preparing book") }
    var downloadProgress by remember { mutableFloatStateOf(0f) }
    var chrome by remember { mutableStateOf(true) }
    var lastCentreTapMs by remember { mutableStateOf(0L) }
    var showTextSheet by remember { mutableStateOf(false) }
    var showNotesSheet by remember { mutableStateOf(false) }
    var annotations by remember(bookId) {
        mutableStateOf<List<AnnotationEntity>>(emptyList())
    }
    var paragraphs by remember(bookId) { mutableStateOf<List<String>>(emptyList()) }
    var showListenSheet by remember { mutableStateOf(false) }
    var showSearchSheet by remember { mutableStateOf(false) }
    var bookSearchQuery by remember(bookId) { mutableStateOf("") }
    var bookSearchHits by remember(bookId) {
        mutableStateOf<List<BookSearchHit>>(emptyList())
    }
    var bookSearchBusy by remember { mutableStateOf(false) }
    var bookSearchNote by remember { mutableStateOf<String?>(null) }
    var ttsPlaying by remember { mutableStateOf(false) }
    var ttsParagraph by remember { mutableIntStateOf(0) }
    var ttsChapter by remember(bookId) { mutableLongStateOf(-1L) }
    var ttsAdvancePending by remember { mutableStateOf(false) }
    var showRecapSheet by remember { mutableStateOf(false) }
    var recapTail by remember(bookId) { mutableStateOf<List<String>>(emptyList()) }
    var recapNames by remember(bookId) {
        mutableStateOf<List<Pair<String, Int>>>(emptyList())
    }
    var recapLoading by remember { mutableStateOf(false) }
    var recapFailed by remember(bookId) { mutableStateOf(false) }
    var position by remember(bookId) { mutableStateOf<ReaderPosition?>(null) }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    var pageTurns by remember { mutableIntStateOf(0) }
    // Ghosting full refresh: null, then black, then white.
    var refreshFlash by remember { mutableStateOf<Color?>(null) }
    var hudText by remember { mutableStateOf<String?>(null) }
    var stuckTurn by remember { mutableStateOf<Boolean?>(null) }
    var turnToken by remember { mutableIntStateOf(0) }
    // Newer place on another device, found after open.
    // Moon+ prompts; never a silent jump or overwrite.
    var remotePrompt by remember(bookId) {
        mutableStateOf<id.zayi.reader.data.api.ProgressDto?>(null) }
    var remoteDismissedMs by remember(bookId) { mutableLongStateOf(0L) }
    var wordCounts by remember(bookId) { mutableStateOf<List<Long>?>(null) }
    // Keep-one-line context: bitmap of the line just left behind.
    var contextStrip by remember { mutableStateOf<Bitmap?>(null) }
    var contextAtTop by remember { mutableStateOf(true) }
    var containerView by remember { mutableStateOf<android.view.View?>(null) }
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val chapterListState = rememberLazyListState()
    var goToChapter by remember { mutableStateOf("") }
    var goToError by remember { mutableStateOf<String?>(null) }
    var showMoreMenu by remember { mutableStateOf(false) }
    val sessionStartMs = remember(bookId) { System.currentTimeMillis() }
    // Book glossary, fetched once per book at the chapter being read
    // and kept in memory. Reading past that chapter refetches, so
    // names from ahead never show. Any failure just means no card.
    var glossaryEntries by remember(bookId) {
        mutableStateOf<List<GlossaryEntryDto>>(emptyList())
    }
    var glossaryCap by remember(bookId) { mutableLongStateOf(-1L) }
    LaunchedEffect(showNotesSheet, position?.chapterIndex) {
        val chapter = position?.chapterIndex ?: return@LaunchedEffect
        if (!showNotesSheet || chapter <= glossaryCap) return@LaunchedEffect
        val fetched = runCatching { app.api.glossary(bookId, chapter) }
            .getOrNull() ?: return@LaunchedEffect
        glossaryEntries = fetched.entries
        glossaryCap = chapter
    }
    var sessionStartPercent by remember(bookId) { mutableStateOf<Double?>(null) }

    // Safe area (Zen, 2026-12-07): Android 15 draws edge to
    // edge and the reader sits outside the tab Scaffold, so
    // the top actions sat under the status bar. The chrome
    // bands include the system bar insets. The page bands
    // below use the same values, so pagination never shifts.
    // Cutout-safe insets (Zen, 2026-12-23): header sat
    // under the camera. Status inset ignoring visibility
    // stays stable while system bars hide; display
    // cutout covers punch-hole and landscape side holes.
    val statusPad = WindowInsets.statusBarsIgnoringVisibility
        .asPaddingValues()
    val cutoutPad = WindowInsets.displayCutout.asPaddingValues()
    // Ignoring visibility, like the status pad: the
    // visible nav inset changed as transient system
    // bars came and went, page height moved, and the
    // page shook (Zen video, 2026-12-23).
    val navPad = WindowInsets.navigationBarsIgnoringVisibility
        .asPaddingValues()
    val topInset = maxOf(
        statusPad.calculateTopPadding(),
        cutoutPad.calculateTopPadding())
    val bottomInset = maxOf(
        navPad.calculateBottomPadding(),
        cutoutPad.calculateBottomPadding())
    val leftInset = cutoutPad.calculateLeftPadding(
        androidx.compose.ui.unit.LayoutDirection.Ltr)
    val rightInset = cutoutPad.calculateRightPadding(
        androidx.compose.ui.unit.LayoutDirection.Ltr)
    // Bars reserve page height while open, so no line
    // hides under header or footer. Closed: full page
    // with one info row. See readerBands.
    val bands = readerBands(
        chrome = chrome, eink = eink,
        showRemainingTime = readerSettings.showRemainingTime,
        topSafeDp = topInset.value,
        bottomSafeDp = bottomInset.value)
    val topBand = bands.topBand.dp
    val bottomBand = bands.bottomBand.dp
    val pageTopReserve = bands.pageTopReserve.dp
    val pageBottomReserve = bands.pageBottomReserve.dp
    val config = androidx.compose.ui.platform
        .LocalConfiguration.current
    val sheetCapDp = readerSheetMaxWidthDp(config.screenWidthDp)
    // Keep-one-line strip gets its own reserved band at the
    // top of the page, sized from the current font and line
    // spacing, so pagination never shifts when it appears.
    val stripBand = if (readerSettings.keepOneLine &&
        !readerSettings.scroll &&
        readerSettings.columns != PageColumns.TWO) {
        (readerSettings.fontScale * 16 * readerSettings.lineHeight * 1.05).dp + 5.dp
    } else 0.dp

    LaunchedEffect(hudText) {
        if (hudText != null) {
            kotlinx.coroutines.delay(2000)
            hudText = null
        }
    }
    var nowHour by remember {
        mutableIntStateOf(java.util.Calendar.getInstance()
            .get(java.util.Calendar.HOUR_OF_DAY))
    }
    // The minute clock feeds the warm schedule only. In e-ink
    // colours the warm filter never runs, so no timer wakes
    // the panel every minute for nothing.
    LaunchedEffect(readerSettings.warmSchedule, eink) {
        while (readerSettings.warmSchedule && !eink) {
            nowHour = java.util.Calendar.getInstance()
                .get(java.util.Calendar.HOUR_OF_DAY)
            kotlinx.coroutines.delay(60_000)
        }
    }
    val warmOn = readerSettings.blueLight ||
        (readerSettings.warmSchedule && warmActive(
            nowHour, readerSettings.warmStartHour, readerSettings.warmEndHour))

    // The drawer opens at the current chapter, not Chapter 1 (defect 1).
    LaunchedEffect(drawerState.isOpen, position?.chapterIndex, book) {
        val chapters = book?.chapters ?: return@LaunchedEffect
        val current = position?.chapterIndex?.toInt() ?: return@LaunchedEffect
        if (drawerState.isOpen && chapters.isNotEmpty()) {
            chapterListState.scrollToItem(
                (current - 2).coerceIn(0, chapters.lastIndex))
        }
    }
    val containerId = remember(bookId) { android.view.View.generateViewId() }

    fun lineHeightPx(): Int = with(density) {
        (readerSettings.fontScale * 16 * readerSettings.lineHeight).dp
            .roundToPx().coerceAtLeast(24)
    }

    /**
     * Capture the last line of the current page (forward turn) or the
     * first line (back turn), then turn. Readium pages are columns, so
     * a scroll offset cannot repeat one line; a context strip in the
     * reserved top band keeps that line visible instead. The strip
     * clears on the next turn or when chrome opens.
     */
    /**
     * Count a page turn. In e-ink colours, every N turns the
     * page flashes black then white over the new page. That
     * full update clears ghosting. The interval is a setting
     * (Settings, Clear ghosting while reading). 0 is off.
     */
    fun notePageTurn() {
        pageTurns++
        if (eink && fullRefreshDue(
                pageTurns, readerSettings.einkRefreshEvery)) {
            pageTurns = 0
            scope.launch {
                refreshFlash = Color.Black
                kotlinx.coroutines.delay(160)
                refreshFlash = Color.White
                kotlinx.coroutines.delay(160)
                refreshFlash = null
            }
        }
    }

    fun jumpChapter(delta: Long) {
        val opened = book ?: return
        val frag = fragment ?: return
        val current = position?.chapterIndex ?: return
        val target = current + delta
        if (target !in 0 until opened.chapters.size.toLong()) {
            hudText = if (delta > 0) "End of book" else "Start of book"
            return
        }
        stuckTurn = null
        contextStrip = null
        ReadiumGateway.goToChapter(frag, opened, target)
        hudText = "Chapter ${target + 1}"
    }

    fun turn(forward: Boolean) {
        val frag = fragment ?: return
        val before = position
        val token = ++turnToken
        stuckTurn = null
        fun doTurn() {
            if (forward) ReadiumGateway.goForward(frag, animated = !eink)
            else ReadiumGateway.goBackward(frag, animated = !eink)
            notePageTurn()
            // Stuck-turn recovery (Zen, 2026-12-25): right
            // tap at the end of Chapter 36 did nothing,
            // chapter list worked. If the locator does not
            // move, jump the chapter boundary, or show the
            // visible chapter buttons as recovery.
            val opened = book
            if (before != null && opened != null) {
                scope.launch {
                    kotlinx.coroutines.delay(700)
                    if (token != turnToken) return@launch
                    val after = position ?: return@launch
                    val jump = stuckTurnChapterJump(
                        forward = forward,
                        beforeChapter = before.chapterIndex,
                        beforePosition = before.positionInChapter,
                        afterChapter = after.chapterIndex,
                        afterPosition = after.positionInChapter,
                        chapterCount = opened.chapters.size,
                    )
                    if (jump != null) {
                        contextStrip = null
                        ReadiumGateway.goToChapter(frag, opened, jump)
                        hudText = "Chapter ${jump + 1}"
                    } else if (before.chapterIndex ==
                        after.chapterIndex &&
                        kotlin.math.abs(before.positionInChapter -
                            after.positionInChapter) <= 0.0001
                    ) {
                        stuckTurn = forward
                    }
                }
            }
        }
        val view = containerView
        val capture = readerSettings.keepOneLine &&
            !readerSettings.scroll &&
            readerSettings.columns != PageColumns.TWO &&
            view != null && view.width > 0 && view.height > 0
        if (!capture) {
            contextStrip = null
            doTurn()
            return
        }
        val loc = IntArray(2)
        view!!.getLocationInWindow(loc)
        val linePx = (lineHeightPx() * 1.15f).toInt()
        val rect = if (forward) {
            val bottom = loc[1] + view.height
            Rect(loc[0], bottom - linePx, loc[0] + view.width, bottom)
        } else {
            Rect(loc[0], loc[1], loc[0] + view.width, loc[1] + linePx)
        }
        val bitmap = Bitmap.createBitmap(
            rect.width().coerceAtLeast(1), rect.height().coerceAtLeast(1),
            Bitmap.Config.ARGB_8888,
        )
        // A tap must never vanish inside PixelCopy: if the
        // callback does not arrive, turn anyway.
        var turned = false
        fun turnOnce() {
            if (!turned) {
                turned = true
                doTurn()
            }
        }
        Handler(Looper.getMainLooper()).postDelayed(
            { turnOnce() }, 350)
        PixelCopy.request(
            activity.window, rect, bitmap,
            { result ->
                if (result == PixelCopy.SUCCESS) {
                    contextStrip = bitmap
                    contextAtTop = forward
                } else {
                    contextStrip = null
                }
                turnOnce()
            },
            Handler(Looper.getMainLooper()),
        )
    }

    // Auto page turn. Pauses while bars, sheet, or drawer are open.
    LaunchedEffect(
        readerSettings.autoTurnSeconds, chrome, showTextSheet,
        drawerState.isOpen, fragment,
    ) {
        val seconds = readerSettings.autoTurnSeconds
        if (seconds > 0 && !chrome && !showTextSheet &&
            !drawerState.isOpen && fragment != null
        ) {
            while (true) {
                kotlinx.coroutines.delay(seconds * 1000L)
                turn(true)
            }
        }
    }


    // Read-aloud. Chapter end advances to the next chapter and
    // keeps speaking. Sleep timer stops it after the set minutes.
    val advanceChapter by androidx.compose.runtime.rememberUpdatedState(
        newValue = {
            val opened = book
            val next = (if (ttsChapter >= 0) ttsChapter
                else position?.chapterIndex ?: 0) + 1
            if (opened != null && next < opened.chapters.size) {
                ttsChapter = next
                fragment?.let { ReadiumGateway.goToChapter(it, opened, next) }
                scope.launch {
                    val list = withContext(Dispatchers.IO) {
                        ReadiumGateway.chapterParagraphs(opened, next)
                    }
                    paragraphs = list
                    ttsAdvancePending = true
                    ttsPlaying = true
                }
            } else {
                ttsPlaying = false
                hudText = "End of book"
            }
            Unit
        })
    var ttsController by remember { mutableStateOf<TtsController?>(null) }
    fun controller(): TtsController {
        var existing = ttsController
        if (existing == null) {
            existing = TtsController(
                context = context,
                onParagraph = { index ->
                    scope.launch { ttsParagraph = index }
                },
                onChapterDone = { scope.launch { advanceChapter() } },
                onError = { message ->
                    scope.launch {
                        ttsPlaying = false
                        hudText = message
                    }
                },
            )
            ttsController = existing
        }
        existing.setRate(readerSettings.ttsRate)
        existing.setPitch(readerSettings.ttsPitch)
        return existing
    }
    DisposableEffect(Unit) {
        onDispose { ttsController?.shutdown() }
    }
    // Speak the loaded chapter when chapter advance set it playing.
    LaunchedEffect(paragraphs, ttsChapter, ttsAdvancePending) {
        if (ttsAdvancePending && ttsPlaying && paragraphs.isNotEmpty()) {
            ttsAdvancePending = false
            controller().speakFrom(paragraphs, 0)
        }
    }
    LaunchedEffect(ttsPlaying, readerSettings.ttsSleepMinutes) {
        val minutes = readerSettings.ttsSleepMinutes
        if (ttsPlaying && minutes > 0) {
            kotlinx.coroutines.delay(minutes * 60_000L)
            ttsController?.stop()
            ttsPlaying = false
            hudText = "Listening stopped. Time is up."
        }
    }
    fun startListening() {
        val opened = book ?: return
        val chapter = position?.chapterIndex ?: 0
        scope.launch {
            val list = withContext(Dispatchers.IO) {
                ReadiumGateway.chapterParagraphs(opened, chapter)
            }
            if (list.isEmpty()) {
                hudText = "No chapter text to read aloud."
                return@launch
            }
            paragraphs = list
            ttsChapter = chapter
            // Start near the current place in the chapter.
            val from = ((position?.positionInChapter ?: 0.0) *
                list.size).toInt().coerceIn(0, list.lastIndex)
            ttsParagraph = from
            ttsPlaying = true
            controller().speakFrom(list, from)
        }
    }

    suspend fun openBook() {
        error = null
        authError = false
        // Instant open, measured. The local copy opens at
        // once at the saved place. No network wait: the
        // delta check and the server progress merge run in
        // the background after the book is on screen. They
        // used to hold the open for up to 19 seconds on a
        // slow connection. Timing goes to the log, tag
        // ZayiOpen, so the proof can read it.
        val openStarted = SystemClock.elapsedRealtime()
        try {
            status = "Preparing book"
            // Staged chapters merge before open, local files
            // only, no network. A fast reopen, or the app
            // killed during the close merge, must not show
            // old text (2026-12-12). This waits on the
            // book-file mutex, so a close merge still running
            // finishes first. Failure keeps the old copy.
            if (app.repository.hasPendingDelta(bookId)) {
                status = "Adding improved chapters"
                try {
                    // Bounded wait. A background stage or
                    // close merge holding the book-file mutex
                    // must not hold this open hostage; the
                    // staged work merges on close or
                    // pre-warm instead (Zen, 2026-12-23).
                    kotlinx.coroutines.withTimeoutOrNull(4000) {
                        app.repository.applyPendingDelta(
                            bookId, localOnly = true)
                    } ?: Log.w("ZayiOpen",
                        "pending merge book=$bookId deferred")
                } catch (e: kotlinx.coroutines
                        .CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.e("ZayiOpen",
                        "pending merge book=$bookId failed", e)
                }
                status = "Preparing book"
            }
            var file = app.repository.downloadedFile(bookId)
            val localFirst = file != null
            if (file == null) {
                status = "Downloading book"
                file = app.repository.download(bookId) { done, total ->
                    if (total > 0) downloadProgress = done.toFloat() / total.toFloat()
                }
            }
            val fileMs = SystemClock.elapsedRealtime() - openStarted
            status = "Syncing your place"
            // Merge before choosing the opening place. A tablet
            // process can outlive phone reading by days; merging
            // after open (old behaviour) opened the stale place.
            // But app start and Home just merged, so a fresh
            // merge is skipped, and a stale one gets a short
            // cap only: a busy server must not add seconds to
            // every open (Zen, 2026-12-23).
            val syncStarted = SystemClock.elapsedRealtime()
            val placeBeforeSync = app.repository.localProgress(bookId)
            runCatching {
                // Always check on open. The 45s fresh skip
                // opened a stale place when the phone had
                // just read (Zen, 2026-12-23). Cap keeps
                // a busy server from holding the open.
                kotlinx.coroutines.withTimeoutOrNull(1200) {
                    app.repository.mergeServerProgress()
                }
            }
            val syncMs =
                SystemClock.elapsedRealtime() - syncStarted
            status = "Opening book"
            val local = app.repository.localProgress(bookId)
            if (local != null && placeBeforeSync != null &&
                local.chapterIndex != placeBeforeSync.chapterIndex) {
                hudText = "Synced to chapter " +
                    "${local.chapterIndex + 1} from your other device"
            }
            val fontFile = FontStore.fontFile(context, storedReader.customFontFile)
            val opened = try {
                ReadiumGateway.open(context, file, fontFile) {
                    status = "Preparing book copy"
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                // The reader left. Never delete or download
                // behind their back.
                throw e
            } catch (e: Exception) {
                // A copy that will not open is downloaded once
                // more, so a bad file heals itself with no
                // manual clear (2026-12-07). The old copy stays
                // until the new one is safely on the device, so
                // a failed download offline cannot lose the book.
                status = "Downloading book again"
                val fresh = app.repository.redownload(bookId) { done, total ->
                    if (total > 0) downloadProgress = done.toFloat() / total.toFloat()
                }
                status = "Opening book"
                ReadiumGateway.open(context, fresh, fontFile)
            }
            book = opened
            val nav = ReadiumGateway.createNavigator(
                book = opened,
                settings = readerSettings,
                initialLocatorJson = local?.locatorJson,
                initialChapter = local?.chapterIndex ?: 0,
                initialPosition = local?.positionInChapter ?: 0.0,
            ) { x, y, viewW, viewH ->
                // Tap point is in page-view pixels. Use the
                // page box, not the full screen box.
                val w = if (viewW > 0) viewW.toFloat()
                    else containerSize.width.toFloat()
                val h = if (viewH > 0) viewH.toFloat()
                    else containerSize.height.toFloat()
                if (w <= 0f || h <= 0f) {
                    false
                } else if (edgeTapTogglesBars(y / h, eink, x / w)) {
                    chrome = !chrome
                    lastCentreTapMs = 0L
                    true
                } else {
                    // Remappable zones. E-ink zones keep the
                    // centre of the page in the bars zone, so a
                    // centre double tap reaches reading mode
                    // (Zen 2026-12-11: the old forward zone
                    // covered the middle and turned pages).
                    val zone = tapZone(x / w, readerSettings)
                    when (zone.action) {
                        TapAction.BACK -> {
                            lastCentreTapMs = 0L
                            turn(false)
                        }
                        TapAction.FORWARD -> {
                            lastCentreTapMs = 0L
                            turn(true)
                        }
                        TapAction.BARS -> {
                            // Centre bars need a double tap by
                            // default (Zen 2026-12-07): one
                            // accidental tap must not hide the
                            // last row. Sides are unchanged.
                            // E-ink gets a longer window: the
                            // panel reports touches slowly.
                            if (!zone.centre ||
                                !readerSettings.doubleTapCentreBars
                            ) {
                                chrome = !chrome
                                lastCentreTapMs = 0L
                            } else {
                                val now =
                                    SystemClock.elapsedRealtime()
                                if (isDoubleTap(
                                        lastCentreTapMs, now, eink)
                                ) {
                                    chrome = !chrome
                                    lastCentreTapMs = 0L
                                } else {
                                    lastCentreTapMs = now
                                }
                            }
                        }
                        TapAction.OFF -> lastCentreTapMs = 0L
                    }
                    true
                }
            }
            fragment = nav
            Log.i(
                "ZayiOpen",
                "open book=$bookId " +
                    "source=${if (localFirst) "local" else "download"} " +
                    "fileMs=$fileMs syncMs=$syncMs totalMs=" +
                    "${SystemClock.elapsedRealtime() - openStarted}",
            )
            // Background, off the open path, detached so
            // leaving the reader does not kill it: merge
            // server progress for next time, and stage new
            // chapters. The merge into the book file runs
            // when the reader closes or on pre-warm, never
            // under an open book.
            kotlinx.coroutines.CoroutineScope(
                kotlinx.coroutines.Dispatchers.IO).launch {
                // Open merge timed out or the phone read
                // after it: prompt, Moon+ style. Adopting
                // silently mid-read, or saving the stale
                // page over it, loses the place.
                runCatching {
                    val remote = app.repository.remoteProgress(bookId)
                    val mine = app.repository.localProgress(bookId)
                    if (remote != null && mine != null &&
                        remote.updatedAtMs > mine.updatedAtMs &&
                        remote.updatedAtMs > remoteDismissedMs &&
                        remote.chapterIndex != mine.chapterIndex &&
                        (remote.explicit ||
                            remote.chapterIndex >= mine.chapterIndex - 1)) {
                        withContext(kotlinx.coroutines.Dispatchers.Main) {
                            remotePrompt = remote
                        }
                    }
                }
                val notice = runCatching {
                    app.repository.stageDelta(bookId)
                }.getOrNull()
                if (notice != null) {
                    withContext(kotlinx.coroutines.Dispatchers.Main) {
                        hudText = if (notice.endsWith("ready.")) {
                            notice + " They show next time " +
                                "you open the book."
                        } else notice
                    }
                }
            }
            // The fragment transaction runs in the AndroidView factory below,
            // after the container view exists. Committing here can race the
            // first composition and fail with "No view found for id".
            if (readerSettings.showRemainingTime) {
                scope.launch(Dispatchers.IO) {
                    runCatching { ReadiumGateway.chapterWordCounts(opened) }
                        .onSuccess { wordCounts = it }
                }
            }
        } catch (e: Exception) {
            // Plain words only. A damaged file and the Wi-Fi-only
            // rule keep their own clear messages.
            authError = isAuthError(e)
            error = when {
                e.message?.startsWith("Wi-Fi only") == true -> e.message
                e.message?.startsWith("Could not read this EPUB") == true ->
                    "Could not open this book. The file may be damaged."
                e is ApiException ->
                    plainErrorMessage(e, bookContext = true)
                e is java.io.IOException ->
                    plainErrorMessage(e, bookContext = true)
                else -> "Could not open this book. Try again."
            }
        }
    }

    LaunchedEffect(bookId) {
        // Notes load beside the open, never before it.
        scope.launch {
            annotations = runCatching {
                app.repository.annotations(bookId)
            }.getOrDefault(emptyList())
        }
        openBook()
    }

    // Returning to a book left open on the tablet: the
    // phone may have read ahead. Prompt, never jump or
    // overwrite in silence (Moon+ behaviour).
    DisposableEffect(bookId) {
        val owner = context as? ComponentActivity
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && book != null) {
                scope.launch {
                    runCatching {
                        val remote =
                            app.repository.remoteProgress(bookId)
                        val mine =
                            app.repository.localProgress(bookId)
                        if (remote != null && mine != null &&
                            remote.updatedAtMs > mine.updatedAtMs &&
                            remote.updatedAtMs > remoteDismissedMs &&
                            remote.chapterIndex != mine.chapterIndex &&
                            (remote.explicit ||
                                remote.chapterIndex >=
                                    mine.chapterIndex - 1)) {
                            remotePrompt = remote
                        }
                    }
                }
            }
        }
        owner?.lifecycle?.addObserver(observer)
        onDispose { owner?.lifecycle?.removeObserver(observer) }
    }

    // Any reader setting change while reading goes to Readium,
    // not only the auto day/night theme flip. Scroll mode
    // toggled in the text sheet must reach the navigator even
    // when the theme did not change (Zen, 2026-12-18).
    // Layout fields only. Brightness, ruler and timer
    // changes must not reflow the page (page shake).
    val layoutKey = readerLayoutKey(readerSettings)
    LaunchedEffect(layoutKey, fragment) {
        fragment?.let { ReadiumGateway.submitPreferences(it, readerSettings) }
    }

    // Reader brightness: window attribute only, no permission. Restore
    // the system brightness when leaving the reader.
    LaunchedEffect(readerSettings.brightness) {
        val window = activity.window
        val attrs = window.attributes
        attrs.screenBrightness = readerSettings.brightness
        window.attributes = attrs
    }
    DisposableEffect(Unit) {
        onDispose {
            val window = activity.window
            val restore = window.attributes
            restore.screenBrightness = -1f
            window.attributes = restore
        }
    }

    // Word counts for the time estimate, also when switched on later.
    LaunchedEffect(readerSettings.showRemainingTime, book) {
        val opened = book ?: return@LaunchedEffect
        if (readerSettings.showRemainingTime && wordCounts == null) {
            withContext(Dispatchers.IO) {
                runCatching { ReadiumGateway.chapterWordCounts(opened) }
                    .onSuccess { wordCounts = it }
            }
        }
    }

    // Save progress on every locator change, throttled inside one chapter.
    LaunchedEffect(fragment, book) {
        val frag = fragment ?: return@LaunchedEffect
        val opened = book ?: return@LaunchedEffect
        val flow = ReadiumGateway.locatorFlow(frag) ?: return@LaunchedEffect
        var lastChapter: Long? = null
        flow.collect { locator ->
            val pos = ReadiumGateway.positionOf(opened, locator)
            position = pos
            // Next/previous chapter and chapter-list jumps land
            // on a page preloaded with the old layout. Send the
            // settings again so scroll mode stays scroll mode
            // across chapters until turned off (Zen, 2026-12-18).
            if (shouldReapplyReaderPreferences(
                    lastChapter, pos.chapterIndex)) {
                ReadiumGateway.submitPreferences(
                    frag, latestReaderSettings.value)
            }
            lastChapter = pos.chapterIndex
            if (sessionStartPercent == null) sessionStartPercent = pos.percent
            // Save every page turn. The old throttle (percent moved and
            // 2 s passed) lost the last pages when the app was killed
            // before exit, so resume fell back to the chapter start.
            // The queue holds one row per book, so this stays cheap.
            app.repository.saveProgress(
                bookId, pos.chapterIndex, pos.positionInChapter,
                pos.percent, pos.locatorJson, explicit = false,
            )
        }
    }

    DisposableEffect(readerSettings.volumeKeys, fragment) {
        VolumeKeyBus.handler = if (readerSettings.volumeKeys) {
            { forward -> turn(forward); true }
        } else null
        onDispose { VolumeKeyBus.handler = null }
    }

    DisposableEffect(Unit) {
        onDispose {
            // Staged new chapters merge now that the book is
            // closed, so the next open has them and this
            // open never waited. Detached: leaving must not
            // kill the merge half way.
            kotlinx.coroutines.CoroutineScope(
                kotlinx.coroutines.Dispatchers.IO).launch {
                runCatching {
                    app.repository.applyPendingDelta(bookId)
                }
            }
            val pos = position
            if (pos != null) {
                // Final save on exit. The queue flushes when online.
                kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                    app.repository.saveProgress(
                        bookId, pos.chapterIndex, pos.positionInChapter,
                        pos.percent, pos.locatorJson, explicit = false,
                    )
                }
            }
            // Measured pace: words moved this session over minutes read.
            // Only trust sessions over two minutes with real progress.
            val counts = wordCounts
            val startPercent = sessionStartPercent
            val minutes = (System.currentTimeMillis() - sessionStartMs) / 60000.0
            val wordsRead = if (counts != null && pos != null &&
                startPercent != null && pos.percent > startPercent
            ) {
                ((pos.percent - startPercent) * counts.sum()).toLong()
            } else 0L
            if (minutes > 2.0 && wordsRead > 0) {
                val measured = wordsRead / minutes
                if (measured in 60.0..1200.0) {
                    val old = app.settings.state.value.paceWpm
                    app.settings.update {
                        it.copy(paceWpm = old * 0.7 + measured * 0.3)
                    }
                }
            }
            // Session log for statistics and streaks. Genre comes
            // from the cached card; pace by genre builds from this.
            if (minutes >= 1.0) {
                kotlinx.coroutines.CoroutineScope(
                    kotlinx.coroutines.Dispatchers.IO).launch {
                    val genre = runCatching {
                        app.repository.cachedCard(bookId)?.genres?.firstOrNull()
                    }.getOrNull()
                    app.repository.recordSession(
                        bookId, genre, sessionStartMs, minutes, wordsRead)
                }
            }
            fragment?.let { frag ->
                runCatching {
                    activity.supportFragmentManager.beginTransaction()
                        .remove(frag).commitNowAllowingStateLoss()
                }
            }
            book?.close()
        }
    }

    fun remainingText(): String? {
        if (!readerSettings.showRemainingTime) return null
        val counts = wordCounts ?: return null
        val pos = position ?: return null
        val idx = pos.chapterIndex.toInt()
        if (idx !in counts.indices) return null
        val pace = settings.paceWpm.coerceAtLeast(1.0)
        val chapterLeft = counts[idx] * (1.0 - pos.positionInChapter) / pace
        val bookLeft = (counts.drop(idx + 1).sum() +
            counts[idx] * (1.0 - pos.positionInChapter)) / pace
        return formatRemaining(chapterLeft, bookLeft)
    }

    // E-ink: the drawer snaps, it does not slide.
    suspend fun openDrawer() {
        if (eink) drawerState.snapTo(DrawerValue.Open) else drawerState.open()
    }
    suspend fun closeDrawer() {
        when (drawerCloseMode(eink)) {
            DrawerCloseMode.SNAP -> drawerState.snapTo(DrawerValue.Closed)
            DrawerCloseMode.SLIDE -> drawerState.close()
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        // E-ink: no swipe drag. The Close button and chapter
        // taps close it in one frame.
        gesturesEnabled = drawerState.isOpen && !eink,
        // E-ink: no grey scrim wash over the page.
        scrimColor = if (eink) Color.Transparent
            else MaterialTheme.colorScheme.scrim.copy(alpha = 0.32f),
        drawerContent = {
            ModalDrawerSheet(
                modifier = Modifier.width(chapterDrawerWidthDp(
                    config.screenWidthDp).dp),
                drawerContainerColor = colors.panel,
                drawerContentColor = colors.text,
                drawerShape = RoundedCornerShape(if (eink) 0.dp else 12.dp),
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(
                        start = 16.dp, end = 8.dp, top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        book?.title ?: "Chapters",
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.text,
                        modifier = Modifier.weight(1f),
                        maxLines = 2, overflow = TextOverflow.Ellipsis,
                    )
                    if (eink) {
                        HouseTextButton(
                            onClick = { scope.launch { closeDrawer() } },
                        ) { Text("Close", color = colors.text) }
                    }
                }
                Spacer(Modifier.height(8.dp))
                // Long books need a direct jump, not a long scroll.
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = goToChapter,
                        onValueChange = {
                            goToChapter = it.filter(Char::isDigit)
                            goToError = null
                        },
                        label = { Text("Go to chapter") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).heightIn(min = 56.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val opened = book
                            val frag = fragment
                            val target = goToChapter.toLongOrNull()
                            if (target == null) {
                                goToError = "Type a chapter number first."
                            } else if (opened != null &&
                                opened.chapters.isNotEmpty() &&
                                target !in 1..opened.chapters.size.toLong()
                            ) {
                                // No silent clamp: a typo must not
                                // jump to the first or last chapter
                                // and overwrite the saved place.
                                goToError = "This book has %,d chapters. "
                                    .format(opened.chapters.size) +
                                    "Type a number from 1 to %,d."
                                        .format(opened.chapters.size)
                            } else if (opened != null && frag != null &&
                                opened.chapters.isNotEmpty()
                            ) {
                                val index = target - 1
                                contextStrip = null
                                ReadiumGateway.goToChapter(frag, opened, index)
                                scope.launch {
                                    app.repository.saveProgress(
                                        bookId, index, 0.0,
                                        index.toDouble() / opened.chapters.size,
                                        null, explicit = true,
                                    )
                                    closeDrawer()
                                }
                            }
                        },
                        shape = houseButtonShape(),
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) { Text("Go to chapter") }
                }
                goToError?.let { message ->
                    Text(
                        message, color = colors.accent,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(
                            horizontal = 16.dp, vertical = 4.dp),
                    )
                }
                Spacer(Modifier.height(8.dp))
                HouseTextButton(
                    onClick = {
                        val chapters = book?.chapters ?: return@HouseTextButton
                        val current = position?.chapterIndex?.toInt()
                            ?: return@HouseTextButton
                        scope.launch {
                            chapterListState.scrollToItem(
                                (current - 2).coerceIn(0, chapters.lastIndex))
                        }
                    },
                    modifier = Modifier.padding(horizontal = 8.dp)
                        .heightIn(min = 48.dp),
                ) { Text("Go to the chapter I am reading", color = colors.accent) }
                val chapterCount = book?.chapters?.size ?: 0
                if (chapterCount > 0) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "%,d chapters".format(chapterCount),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.muted,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
                Spacer(Modifier.height(8.dp))
                HouseTextButton(
                    onClick = {
                        // Recap opens on the page, not over the drawer.
                        showRecapSheet = true
                        recapLoading = true
                        recapFailed = false
                        recapTail = emptyList()
                        recapNames = emptyList()
                        scope.launch {
                            try {
                                closeDrawer()
                                val opened = book
                                if (opened != null) {
                                    val plan = recapChapterPlan(
                                        position?.chapterIndex ?: 0L,
                                        opened.chapters.size,
                                    )
                                    val (tail, names) =
                                        withContext(Dispatchers.IO) {
                                            val prev = plan.previousIndex
                                                ?.let { index ->
                                                    ReadiumGateway
                                                        .chapterParagraphs(
                                                            opened, index)
                                                } ?: emptyList()
                                            // Names from chapters before
                                            // the current one only, last
                                            // 30 at most. The current
                                            // chapter is not finished,
                                            // so its names could spoil it.
                                            val chapters = plan.nameIndexes
                                                .map { index ->
                                                    ReadiumGateway
                                                        .chapterParagraphs(
                                                            opened, index)
                                                }
                                            prev.takeLast(3) to
                                                extractNames(chapters)
                                        }
                                    recapTail = tail
                                    recapNames = names
                                }
                            } catch (e: Exception) {
                                // No recap data must never close
                                // the app. Show the empty state.
                                recapTail = emptyList()
                                recapNames = emptyList()
                                recapFailed = true
                            } finally {
                                recapLoading = false
                            }
                        }
                    },
                    modifier = Modifier.padding(horizontal = 8.dp)
                        .heightIn(min = 48.dp),
                ) {
                    Text("Where was I? Names and story parts",
                        color = colors.accent)
                }
                Spacer(Modifier.height(8.dp))
                LazyColumn(
                    Modifier.fillMaxHeight(), state = chapterListState,
                    flingBehavior = einkFlingBehavior(),
                    contentPadding = PaddingValues(bottom = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(book?.chapters ?: emptyList(), key = { it.index }) { chapter ->
                        val current = position?.chapterIndex == chapter.index.toLong()
                        Row(
                            Modifier.fillMaxWidth()
                                .padding(horizontal = 8.dp)
                                .background(
                                    when {
                                        current && eink -> Color.Black
                                        current -> colors.line
                                        else -> colors.panel
                                    },
                                    RoundedCornerShape(if (eink) 0.dp else 12.dp))
                                .border(
                                    1.dp,
                                    if (current) colors.accent else colors.line,
                                    RoundedCornerShape(if (eink) 0.dp else 12.dp))
                                .clickable(role = Role.Button) {
                                    val frag = fragment
                                    val opened = book
                                    if (frag != null && opened != null) {
                                        contextStrip = null
                                        ReadiumGateway.goToChapter(
                                            frag, opened, chapter.index.toLong())
                                        scope.launch {
                                            // Manual jump: explicit write, may rewind.
                                            app.repository.saveProgress(
                                                bookId, chapter.index.toLong(), 0.0,
                                                if (opened.chapters.isEmpty()) 0.0
                                                else chapter.index.toDouble() /
                                                    opened.chapters.size,
                                                null, explicit = true,
                                            )
                                            closeDrawer()
                                        }
                                    }
                                }
                                .heightIn(min = if (eink) 56.dp else 48.dp)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                chapter.title,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontWeight = if (current) FontWeight.Bold
                                        else FontWeight.Normal),
                                color = if (current && eink) Color.White
                                    else colors.text,
                                maxLines = 2, overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        },
    ) {
        Box(
            Modifier.fillMaxSize().background(colors.bg)
                .onSizeChanged { containerSize = it },
        ) {
            when {
                error != null -> ErrorState(
                    error!!, onRetry = { scope.launch { openBook() } },
                    onSignInAgain = if (authError) onSignInAgain else null,
                )
                book == null -> Column(
                    Modifier.fillMaxSize().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    LoadingState(status)
                    if (status.startsWith("Downloading book")) {
                        ThinProgressBar(
                            fraction = downloadProgress,
                            color = colors.accent,
                            trackColor = if (eink) Color(0xFF8C8C8C) else colors.line,
                        )
                        Spacer(Modifier.height(8.dp))
                        Text("${displayPercent(downloadProgress, eink)}%",
                            color = colors.muted,
                            style = MaterialTheme.typography.bodyMedium)
                    }
                }
                else -> BoxWithConstraints(Modifier.fillMaxSize()) {
                    // Fill the page height. The text area is the
                    // full height minus the system bars, the
                    // breathing margins, and the keep-one-line
                    // strip, snapped down to a whole number of
                    // lines for the current font size and line
                    // spacing. The leftover is split between the
                    // top and bottom margins, so no large blank
                    // sits under the last line. Only a chapter
                    // end may leave the page part empty. Scroll
                    // mode has no pages to snap.
                    val lineDp = (readerSettings.fontScale * 16 *
                        readerSettings.lineHeight).toFloat()
                    val availableDp = maxHeight.value -
                        pageTopReserve.value - stripBand.value -
                        pageBottomReserve.value
                    val remainderDp = if (readerSettings.scroll) 0f
                        else pageGridRemainderDp(availableDp, lineDp)
                    // Tablet one-column measure cap. Two
                    // columns use full width. Phone and
                    // Bigme are under the cap: no change.
                    val pageCapDp = readerPageMaxWidthDp(
                        readerSettings.columns,
                        maxWidth.value.toInt(),
                        maxHeight.value.toInt())
                    val pageWidth = if (pageCapDp > 0 &&
                        maxWidth.value > pageCapDp) {
                        pageCapDp.dp
                    } else maxWidth
                    AndroidView(
                        update = { view ->
                            // Only on change: setting the layer
                            // type on every recomposition
                            // invalidated the page and shook it.
                            val want = if (eink) {
                                android.view.View.LAYER_TYPE_HARDWARE
                            } else {
                                android.view.View.LAYER_TYPE_NONE
                            }
                            if (view.layerType != want) {
                                if (eink) {
                                    val paint = android.graphics.Paint()
                                    paint.colorFilter =
                                        android.graphics.ColorMatrixColorFilter(
                                            android.graphics.ColorMatrix()
                                                .apply { setSaturation(0f) })
                                    view.setLayerType(want, paint)
                                } else {
                                    view.setLayerType(want, null)
                                }
                            }
                            stabilisePageView(view)
                        },
                        factory = { ctx ->
                            FragmentContainerView(ctx).apply {
                                id = containerId
                                containerView = this
                                // Readium adds WebViews after
                                // attach; stabilise each new
                                // page view as it lays out.
                                addOnLayoutChangeListener { v, _, _, _, _, _, _, _, _ ->
                                    stabilisePageView(v)
                                }
                                post {
                                    val nav = fragment
                                    if (nav != null && !nav.isAdded) {
                                        activity.supportFragmentManager
                                            .beginTransaction()
                                            .replace(containerId, nav,
                                                "reader-$bookId")
                                            .commitNowAllowingStateLoss()
                                    }
                                }
                            }
                        },
                        modifier = Modifier.align(Alignment.Center)
                            .width(pageWidth).fillMaxHeight()
                            .padding(
                            start = leftInset, end = rightInset,
                            top = pageTopReserve + stripBand +
                                (remainderDp / 2).dp,
                            bottom = pageBottomReserve +
                                (remainderDp / 2).dp,
                        ),
                    )
                }
            }

            // Capped tablet page: side margins still turn
            // pages with the saved left and right actions.
            if (book != null) {
                val capDp = readerPageMaxWidthDp(
                    readerSettings.columns,
                    config.screenWidthDp, config.screenHeightDp)
                if (capDp > 0 && config.screenWidthDp > capDp + 48) {
                    val marginDp = (config.screenWidthDp - capDp) / 2
                    listOf(
                        Alignment.CenterStart to readerSettings.tapLeft,
                        Alignment.CenterEnd to readerSettings.tapRight,
                    ).forEach { (align, action) ->
                        Box(
                            Modifier.align(align)
                                .width(marginDp.dp).fillMaxHeight()
                                .clickable(
                                    interactionSource = remember {
                                        androidx.compose.foundation
                                            .interaction
                                            .MutableInteractionSource()
                                    },
                                    indication = null,
                                ) {
                                    when (action) {
                                        TapAction.BACK -> turn(false)
                                        TapAction.FORWARD -> turn(true)
                                        TapAction.BARS ->
                                            chrome = !chrome
                                        TapAction.OFF -> Unit
                                    }
                                },
                        )
                    }
                }
            }

            // Ghosting flash. Solid black, then solid white,
            // over the new page. See notePageTurn.
            refreshFlash?.let { flash ->
                Box(Modifier.fillMaxSize().background(flash))
            }

            // Loading and error states keep an on-screen way back.
            // The system back gesture is not the only door.
            if (error != null || book == null) {
                Row(
                    Modifier.align(Alignment.TopStart)
                        .padding(
                            start = 8.dp, end = 8.dp,
                            top = topInset + 4.dp, bottom = 4.dp)
                        .height(56.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back", tint = colors.text)
                    }
                    Text("Back", color = colors.text,
                        style = MaterialTheme.typography.titleMedium)
                }
            }

            // Keep-one-line context strip in its reserved band under
            // the top bar. Visible with chrome on or off. The band is
            // always reserved, so the page never shifts.
            val strip = contextStrip
            if (strip != null && book != null && stripBand > 0.dp) {
                Column(
                    Modifier.align(Alignment.TopCenter)
                        .padding(top = pageTopReserve)
                        .fillMaxWidth()
                        .background(colors.bg)
                        .padding(vertical = 4.dp),
                ) {
                    Image(
                        bitmap = strip.asImageBitmap(),
                        contentDescription = "Last line of the previous page",
                        modifier = Modifier.fillMaxWidth()
                            .height(with(density) {
                                (lineHeightPx() * 1.05f).toInt().toDp()
                            }),
                        contentScale = ContentScale.FillBounds,
                        alpha = if (eink) 1f else 0.75f,
                    )
                    Spacer(Modifier.height(4.dp))
                    Box(Modifier.fillMaxWidth().height(1.dp)
                        .background(colors.line))
                }
            }

            // Edge slide: left edge brightness, right edge font size.
            // Drag only; plain taps still reach the page tap zones.
            if (readerSettings.edgeSlide && !eink && book != null) {
                EdgeStrip(
                    modifier = Modifier.align(Alignment.CenterStart),
                    onDrag = { dyPx ->
                        val h = containerSize.height.toFloat()
                        if (h > 0) {
                            val current = if (storedReader.brightness < 0f) {
                                0.5f
                            } else storedReader.brightness
                            val next = (current - dyPx / h * 1.2f)
                                .coerceIn(0.05f, 1f)
                            app.settings.update {
                                it.copy(reader = it.reader.copy(brightness = next))
                            }
                            hudText = "Brightness ${(next * 100).toInt()}%"
                        }
                    },
                    onEnd = { hudText = null },
                )
                EdgeStrip(
                    modifier = Modifier.align(Alignment.CenterEnd),
                    onDrag = { dyPx ->
                        val h = containerSize.height.toFloat()
                        if (h > 0) {
                            val next = (storedReader.fontScale - dyPx / h * 1.2)
                                .coerceIn(0.8, 2.0)
                            val updated = storedReader.copy(fontScale = next)
                            app.settings.update { it.copy(reader = updated) }
                            fragment?.let {
                                ReadiumGateway.submitPreferences(
                                    it, readerSettings.copy(fontScale = next))
                            }
                            hudText = "Font size ${(next * 16).toInt()}"
                        }
                    },
                    onEnd = { hudText = null },
                )
            }

            remotePrompt?.let { remote ->
                HouseAlertDialog(
                    eink = eink,
                    onDismissRequest = {
                        remoteDismissedMs = remote.updatedAtMs
                        remotePrompt = null
                    },
                    title = { Text("Newer place on another device") },
                    text = {
                        Text("Chapter ${remote.chapterIndex + 1} is " +
                            "newer than this place. Go there?")
                    },
                    confirmButton = {
                        HouseTextButton(onClick = {
                            remotePrompt = null
                            val opened = book
                            val frag = fragment
                            if (opened != null && frag != null) {
                                ReadiumGateway.goToChapterPosition(
                                    frag, opened, remote.chapterIndex,
                                    remote.positionInChapter)
                            }
                            scope.launch {
                                app.repository.adoptRemotePlace(
                                    bookId, remote.chapterIndex,
                                    remote.positionInChapter,
                                    remote.normalizedPercent,
                                    remote.updatedAtMs)
                            }
                        }) { Text("Go there") }
                    },
                    dismissButton = {
                        HouseTextButton(onClick = {
                            remoteDismissedMs = remote.updatedAtMs
                            remotePrompt = null
                        }) { Text("Stay here") }
                    },
                )
            }

            // Edge-slide readout. Plain chip, house panel colour.
            hudText?.let { text ->
                Box(
                    Modifier.align(Alignment.Center)
                        .background(
                            colors.panel,
                            RoundedCornerShape(if (eink) 0.dp else 12.dp))
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                ) {
                    Text(text, color = colors.text,
                        style = MaterialTheme.typography.titleMedium)
                }
            }

            if (chrome && book != null) {
                // Top bar: back, title, chapters, reading settings,
                // and one labelled More menu. Six icons crowded the
                // title out at 360dp. Listen, Bookmark, and Quotes
                // live in the menu with words, not icons to learn.
                Column(
                    Modifier.align(Alignment.TopCenter).fillMaxWidth()
                        .height(topBand).background(colors.panel)
                        .clickable(
                            interactionSource = remember {
                                androidx.compose.foundation.interaction
                                    .MutableInteractionSource()
                            },
                            indication = null) {},
                ) {
                Spacer(Modifier.height(bands.infoRowHeight.dp))
                Row(
                    Modifier.fillMaxWidth().height(48.dp)
                        .padding(
                            start = 8.dp + leftInset,
                            end = 8.dp + rightInset),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to book details", tint = colors.text)
                    }
                    Text(
                        book?.title ?: "", color = colors.text,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 2, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = { scope.launch { openDrawer() } }) {
                        Icon(Icons.AutoMirrored.Filled.List,
                            contentDescription = "Chapter list", tint = colors.text)
                    }
                    IconButton(onClick = { showTextSheet = true }) {
                        Icon(Icons.Filled.TextFields,
                            contentDescription = "Reading settings", tint = colors.text)
                    }
                    val bookmarkedHere = bookmarksAtPlace(
                        annotations, position?.chapterIndex ?: 0,
                        position?.locatorJson,
                    ).isNotEmpty()
                    Box {
                        IconButton(onClick = { showMoreMenu = true }) {
                            Icon(Icons.Filled.MoreVert,
                                contentDescription = if (ttsPlaying) {
                                    "More. Listening now"
                                } else "More",
                                tint = if (ttsPlaying) colors.accent
                                    else colors.text)
                        }
                        HouseMenu(
                            expanded = showMoreMenu,
                            onDismissRequest = { showMoreMenu = false },
                            containerColor = colors.panel,
                            eink = eink,
                            alignEnd = true,
                        ) {
                            // Reading mode with a label, not only
                            // a double tap. On e-ink the double
                            // tap can miss; this button cannot
                            // (Zen, 2026-12-11).
                            DropdownMenuItem(
                                text = {
                                    Text("Reading mode (hide bars)",
                                        color = colors.text)
                                },
                                leadingIcon = {
                                    Icon(Icons.Filled.Fullscreen,
                                        contentDescription = null,
                                        tint = colors.text)
                                },
                                onClick = {
                                    showMoreMenu = false
                                    chrome = false
                                    lastCentreTapMs = 0L
                                },
                                modifier = Modifier
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                                    .heightIn(min = 48.dp),
                            )
                            DropdownMenuItem(
                                text = {
                                    Text("Search in this book",
                                        color = colors.text)
                                },
                                leadingIcon = {
                                    Icon(Icons.Filled.Search,
                                        contentDescription = null,
                                        tint = colors.text)
                                },
                                onClick = {
                                    showMoreMenu = false
                                    showSearchSheet = true
                                },
                                modifier = Modifier
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                                    .heightIn(min = 48.dp),
                            )
                            DropdownMenuItem(
                                text = {
                                    Text("Who is this?",
                                        color = colors.text)
                                },
                                leadingIcon = {
                                    Icon(Icons.Filled.Person,
                                        contentDescription = null,
                                        tint = colors.text)
                                },
                                onClick = {
                                    // Spoiler-safe name card lives
                                    // in Quotes and notes: first
                                    // chapter, other spellings,
                                    // first-mention sentence, all
                                    // capped at the chapter read.
                                    showMoreMenu = false
                                    showNotesSheet = true
                                    scope.launch {
                                        annotations =
                                            app.repository.annotations(bookId)
                                        val opened = book
                                        val chapter =
                                            position?.chapterIndex ?: 0
                                        if (opened != null) {
                                            paragraphs =
                                                withContext(Dispatchers.IO) {
                                                    ReadiumGateway
                                                        .chapterParagraphs(
                                                            opened, chapter)
                                                }
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                                    .heightIn(min = 48.dp),
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        if (ttsPlaying) {
                                            "Listen (playing)"
                                        } else "Listen",
                                        color = colors.text)
                                },
                                leadingIcon = {
                                    Icon(Icons.Filled.Headphones,
                                        contentDescription = null,
                                        tint = if (ttsPlaying) {
                                            colors.accent
                                        } else colors.text)
                                },
                                onClick = {
                                    showMoreMenu = false
                                    showListenSheet = true
                                },
                                // Menu rows are boxes too: inset
                                // 8dp, 4dp above and below.
                                modifier = Modifier
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                                    .heightIn(min = 48.dp),
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        if (bookmarkedHere) {
                                            "Remove bookmark from this place"
                                        } else "Bookmark this place",
                                        color = colors.text)
                                },
                                leadingIcon = {
                                    Icon(
                                        if (bookmarkedHere) {
                                            Icons.Filled.Bookmark
                                        } else Icons.Filled.BookmarkBorder,
                                        contentDescription = null,
                                        tint = if (bookmarkedHere) {
                                            colors.accent
                                        } else colors.text)
                                },
                                onClick = {
                                    showMoreMenu = false
                                    // Toggle: a second tap removes
                                    // it. No copies.
                                    val pos = position
                                    scope.launch {
                                        val here = bookmarksAtPlace(
                                            app.repository.annotations(bookId),
                                            pos?.chapterIndex ?: 0,
                                            pos?.locatorJson,
                                        )
                                        if (here.isNotEmpty()) {
                                            here.forEach {
                                                app.repository
                                                    .deleteAnnotation(it.id)
                                            }
                                            hudText = "Bookmark removed"
                                        } else {
                                            app.repository.addAnnotation(
                                                AnnotationEntity(
                                                    bookId = bookId,
                                                    chapterIndex =
                                                        pos?.chapterIndex ?: 0,
                                                    chapterTitle =
                                                        pos?.chapterTitle,
                                                    text = "Bookmark",
                                                    note = null,
                                                    colour = "copper",
                                                    locatorJson =
                                                        pos?.locatorJson,
                                                    createdAtMs =
                                                        System.currentTimeMillis(),
                                                ))
                                            hudText = "Bookmark saved"
                                        }
                                        annotations =
                                            app.repository.annotations(bookId)
                                    }
                                },
                                // Menu rows are boxes too: inset
                                // 8dp, 4dp above and below.
                                modifier = Modifier
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                                    .heightIn(min = 48.dp),
                            )
                            DropdownMenuItem(
                                text = {
                                    Text("Quotes and notes",
                                        color = colors.text)
                                },
                                leadingIcon = {
                                    Icon(Icons.Filled.FormatQuote,
                                        contentDescription = null,
                                        tint = colors.text)
                                },
                                onClick = {
                                    showMoreMenu = false
                                    showNotesSheet = true
                                    scope.launch {
                                        annotations =
                                            app.repository.annotations(bookId)
                                        val opened = book
                                        val chapter =
                                            position?.chapterIndex ?: 0
                                        if (opened != null) {
                                            paragraphs =
                                                withContext(Dispatchers.IO) {
                                                    ReadiumGateway
                                                        .chapterParagraphs(
                                                            opened, chapter)
                                                }
                                        }
                                    }
                                },
                                // Menu rows are boxes too: inset
                                // 8dp, 4dp above and below.
                                modifier = Modifier
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                                    .heightIn(min = 48.dp),
                            )
                        }
                    }
                }
                Box(Modifier.fillMaxWidth().height(1.dp)
                    .background(colors.line))
                }
                // Bottom chrome: thin progress bar, chapter position,
                // and the remaining-time estimate when it is on.
                Column(
                    Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                        .height(bottomBand)
                        .background(colors.panel)
                        .clickable(
                            interactionSource = remember {
                                androidx.compose.foundation.interaction
                                    .MutableInteractionSource()
                            },
                            indication = null) {},
                ) {
                    Box(Modifier.fillMaxWidth().height(1.dp)
                        .background(colors.line))
                    Column(Modifier.padding(start = 16.dp + leftInset, end = 16.dp + rightInset, top = 6.dp, bottom = 6.dp + bottomInset)) {
                    ThinProgressBar(
                        fraction = (position?.percent ?: 0.0).toFloat(),
                        color = colors.accent,
                        trackColor = if (eink) Color(0xFF8C8C8C) else colors.line,
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(Modifier.fillMaxWidth()) {
                        Text(
                            position?.chapterTitle
                                ?: position?.let { formatChapterLabel(it.chapterIndex) }
                                ?: "",
                            color = colors.muted,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            formatPercent(position?.percent),
                            color = colors.muted,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    remainingText()?.let { text ->
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text, color = colors.muted,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement =
                            androidx.compose.foundation.layout
                                .Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        HouseTextButton(
                            onClick = { jumpChapter(-1) },
                            enabled = (position?.chapterIndex ?: 0) > 0,
                        ) {
                            Text("‹ Previous chapter",
                                color = colors.text)
                        }
                        HouseTextButton(
                            onClick = { jumpChapter(1) },
                            enabled = book != null &&
                                (position?.chapterIndex ?: 0) + 1 <
                                (book?.chapters?.size ?: 0),
                        ) {
                            Text("Next chapter ›",
                                color = colors.text)
                        }
                    }
                    }
                }
            }
            // One info row replaces the notification bar
            // (Zen, 2026-12-23): progress, clock, battery
            // icon with percent inside. Every theme.
            // Read on entering the reader and on page
            // turns. No receiver, no timer, so e-ink
            // never wakes for the row alone. Progress
            // comes from the live position state.
            if (book != null && !chrome) {
                val batteryAndClock = remember(pageTurns) {
                    val manager = context.getSystemService(
                        android.content.Context.BATTERY_SERVICE)
                        as? android.os.BatteryManager
                    val percent = manager?.getIntProperty(
                        android.os.BatteryManager
                            .BATTERY_PROPERTY_CAPACITY) ?: -1
                    val charging = manager?.isCharging == true ||
                        manager?.getIntProperty(
                            android.os.BatteryManager
                                .BATTERY_PROPERTY_STATUS) ==
                            android.os.BatteryManager
                                .BATTERY_STATUS_CHARGING
                    val battery = percent to charging
                    val now = java.util.Calendar.getInstance()
                    val clock = clockLabel(
                        now.get(java.util.Calendar.HOUR_OF_DAY),
                        now.get(java.util.Calendar.MINUTE),
                        android.text.format.DateFormat
                            .is24HourFormat(context))
                    battery to clock
                }
                val (battery, clock) = batteryAndClock
                // One info row, every theme (Zen, 2026-12-23):
                // chapter and percent read, clock, battery
                // icon. Battery and clock never shrink;
                // chapter text yields first. Row sits in the
                // cutout-safe top reserve, over no text.
                val infoStyle = MaterialTheme.typography
                    .bodySmall.copy(
                        fontSize = 13.sp, lineHeight = 16.sp)
                Row(
                    Modifier.align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .height(bands.infoRowHeight.dp)
                        .padding(
                            start = 10.dp + leftInset,
                            end = 10.dp + rightInset),
                    verticalAlignment =
                        Alignment.CenterVertically,
                ) {
                    Text(
                        readerProgressLabel(
                            position?.chapterIndex,
                            position?.percent),
                        color = colors.muted,
                        style = infoStyle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        clock, color = colors.muted,
                        style = infoStyle, maxLines = 1,
                    )
                    Spacer(Modifier.width(12.dp))
                    BatteryIcon(
                        percent = battery.first,
                        charging = battery.second,
                        colors = colors,
                        eink = eink,
                    )
                }
            }
            // Stuck-turn recovery bar: visible button when
            // a tap did not move the page (Zen, 2026-12-25).
            stuckTurn?.let { forward ->
                Row(
                    Modifier.align(Alignment.BottomCenter)
                        .padding(
                            start = 16.dp, end = 16.dp,
                            bottom = if (chrome) bottomBand + 8.dp
                                else bottomInset + 16.dp)
                        .widthIn(max = 760.dp).fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .background(
                            colors.panel,
                            RoundedCornerShape(if (eink) 0.dp else 12.dp))
                        .border(
                            1.dp, colors.line,
                            RoundedCornerShape(if (eink) 0.dp else 12.dp))
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        if (forward) "End of this page?"
                        else "Start of this page?",
                        color = colors.text,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.weight(1f),
                    )
                    HouseTextButton(onClick = {
                        jumpChapter(if (forward) 1 else -1)
                    }) {
                        Text(
                            if (forward) "Next chapter ›"
                            else "‹ Previous chapter",
                            color = colors.accent)
                    }
                    HouseTextButton(onClick = { stuckTurn = null }) {
                        Text("Stay", color = colors.muted)
                    }
                }
            }
            // Listen mini bar: while the voice plays or is paused,
            // pause and stop are one tap away. No sheet needed.
            if (book != null && (ttsPlaying || ttsChapter >= 0)) {
                Row(
                    Modifier.align(Alignment.BottomCenter)
                        .padding(
                            start = 16.dp, end = 16.dp,
                            bottom = if (chrome) bottomBand + 8.dp
                                else bottomInset + 16.dp)
                        .widthIn(max = 760.dp).fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .background(
                            colors.panel,
                            RoundedCornerShape(if (eink) 0.dp else 12.dp))
                        .border(
                            1.dp, colors.line,
                            RoundedCornerShape(if (eink) 0.dp else 12.dp))
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        Icons.Filled.Headphones, contentDescription = null,
                        tint = if (ttsPlaying) colors.accent else colors.text,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (ttsPlaying) "Listening" else "Paused",
                        color = colors.text,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = {
                        if (ttsPlaying) {
                            ttsController?.pause()
                            ttsPlaying = false
                        } else if (paragraphs.isNotEmpty() && ttsChapter >= 0) {
                            ttsPlaying = true
                            controller().resume()
                        } else {
                            startListening()
                        }
                    }) {
                        Icon(
                            if (ttsPlaying) Icons.Filled.Pause
                                else Icons.Filled.PlayArrow,
                            contentDescription = if (ttsPlaying) {
                                "Pause listening"
                            } else "Keep listening",
                            tint = colors.text,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    HouseTextButton(
                        onClick = {
                            ttsController?.stop()
                            ttsPlaying = false
                            ttsChapter = -1
                        },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) { Text("Stop", color = colors.text) }
                }
            }
            // Reading ruler: a guide band. Drag it down the page.
            if (readerSettings.ruler && book != null) {
                val rulerHeight = with(density) {
                    (lineHeightPx() * 2).toDp()
                }
                Box(
                    Modifier.widthIn(max = 760.dp).fillMaxWidth()
                        .height(rulerHeight)
                        .align(Alignment.TopCenter)
                        .padding(
                            top = (pageTopReserve + stripBand) +
                                (with(density) {
                                    containerSize.height.toDp()
                                } * readerSettings.rulerPos) -
                                rulerHeight / 2,
                        )
                        .background(colors.accent.copy(alpha = 0.12f))
                        .border(2.dp, colors.accent)
                        .pointerInput(Unit) {
                            detectVerticalDragGestures { change, dragAmount ->
                                change.consume()
                                val h = containerSize.height.toFloat()
                                if (h > 0) {
                                    val next = (readerSettings.rulerPos +
                                        dragAmount / h).coerceIn(0f, 1f)
                                    app.settings.update {
                                        it.copy(reader = it.reader.copy(
                                            rulerPos = next))
                                    }
                                }
                            }
                        },
                )
            }

            // Warm blue-light filter over page and chrome. A plain
            // overlay; touches pass through because it has no pointer
            // input. Never in e-ink mode.
            if (warmOn && !eink && book != null) {
                Box(
                    Modifier.fillMaxSize().background(
                        Color(0xFFC47A3A).copy(
                            alpha = readerSettings.blueLightOpacity * 0.42f)),
                )
            }
        }
    }

    if (showTextSheet) {
        ModalBottomSheet(
            onDismissRequest = { showTextSheet = false },
            // Open fully. The half-open sheet hid the toggles below the
            // fold with no clear scroll cue (defect 7).
            modifier = if (sheetCapDp > 0) {
                Modifier.widthIn(max = sheetCapDp.dp)
            } else Modifier,
            sheetState = readerSheetState(eink),
            dragHandle = if (eink) null else {
                { androidx.compose.material3.BottomSheetDefaults
                    .DragHandle() }
            },
            containerColor = colors.panel, contentColor = colors.text,
            scrimColor = if (eink) Color.Transparent
                else MaterialTheme.colorScheme.scrim.copy(alpha = 0.32f),
            shape = RoundedCornerShape(
                topStart = if (eink) 0.dp else 12.dp,
                topEnd = if (eink) 0.dp else 12.dp),
        ) {
            TextSettingsSheet(
                settings = storedReader,
                eink = eink,
                bgColor = colors.bg,
                textColor = colors.text, mutedColor = colors.muted,
                accentColor = colors.accent, panelColor = colors.panel,
                trackColor = if (eink) Color(0xFF8C8C8C) else colors.line,
                onChange = { next ->
                    app.settings.update { it.copy(reader = next) }
                    fragment?.let {
                        // Submit resolved settings, so column
                        // choice follows width and e-ink rules.
                        val themed = if (autoReaderTheme != null &&
                            next.theme != ReaderTheme.EINK
                        ) next.copy(theme = autoReaderTheme) else next
                        val cols = if (
                            themed.theme == ReaderTheme.EINK) 1
                        else effectiveColumns(themed.columns,
                            config.screenWidthDp,
                            config.screenHeightDp)
                        ReadiumGateway.submitPreferences(
                            it, themed.forEink().copy(
                                columns = if (cols == 2) {
                                    PageColumns.TWO
                                } else PageColumns.ONE))
                    }
                },
            )
        }
    }

    if (showRecapSheet) {
        ModalBottomSheet(
            onDismissRequest = { showRecapSheet = false },
            modifier = if (sheetCapDp > 0) {
                Modifier.widthIn(max = sheetCapDp.dp)
            } else Modifier,
            sheetState = readerSheetState(eink),
            dragHandle = if (eink) null else {
                { androidx.compose.material3.BottomSheetDefaults
                    .DragHandle() }
            },
            containerColor = colors.panel, contentColor = colors.text,
            scrimColor = if (eink) Color.Transparent
                else MaterialTheme.colorScheme.scrim.copy(alpha = 0.32f),
            shape = RoundedCornerShape(
                topStart = if (eink) 0.dp else 12.dp,
                topEnd = if (eink) 0.dp else 12.dp),
        ) {
            Column(
                Modifier.fillMaxWidth().verticalScroll(
                    rememberScrollState(),
                    flingBehavior = einkFlingBehavior(),
                )
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Text("Where was I?", style = MaterialTheme.typography.titleLarge,
                    color = colors.text)
                Spacer(Modifier.height(8.dp))
                Text(
                    position?.chapterTitle
                        ?: position?.let { formatChapterLabel(it.chapterIndex) }
                        ?: "",
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.muted,
                )
                Spacer(Modifier.height(12.dp))
                if (recapLoading) {
                    Text("Reading the last chapter for you.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.muted)
                } else if (recapTail.isEmpty()) {
                    Text(
                        if (recapFailed) {
                            "Recap is not ready for this book yet. " +
                                "Keep reading and try again later."
                        } else {
                            "You are near the start. Nothing to recap yet."
                        },
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.muted,
                    )
                } else {
                    Text("End of the last chapter",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.text)
                    Spacer(Modifier.height(8.dp))
                    val recapParagraphs = recapTail
                        .flatMap { cleanParagraphs(it) }
                    recapParagraphs.forEachIndexed { index, paragraph ->
                        Text(paragraph,
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.text)
                        if (index < recapParagraphs.lastIndex) {
                            Spacer(Modifier.height(12.dp))
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
                Text("Names in this book",
                    style = MaterialTheme.typography.titleLarge, color = colors.text)
                Spacer(Modifier.height(8.dp))
                Text(
                    "Names seen often in chapters you already read. " +
                        "Nothing from ahead, so no spoilers.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.muted,
                )
                Spacer(Modifier.height(8.dp))
                if (!recapLoading && recapNames.isEmpty()) {
                    Text("No names found yet. Read a little more.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.muted)
                }
                recapNames.forEach { (name, count) ->
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(name, style = MaterialTheme.typography.bodyLarge,
                            color = colors.text, modifier = Modifier.weight(1f))
                        Text("seen $count times",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.muted)
                    }
                }
                Spacer(Modifier.height(16.dp))
                Text("Parts of the story", style = MaterialTheme.typography.titleLarge,
                    color = colors.text)
                Spacer(Modifier.height(8.dp))
                val arcs = arcGroups(book?.chapters?.map { it.title }
                    ?: emptyList())
                val currentIndex = position?.chapterIndex?.toInt() ?: 0
                if (arcs.isEmpty()) {
                    Text(
                        "No story parts yet.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.muted,
                    )
                }
                arcs.forEach { arc ->
                    val here = currentIndex in arc.fromChapter..arc.toChapter
                    Row(
                        Modifier.fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .background(
                                colors.panel,
                                RoundedCornerShape(if (eink) 0.dp else 12.dp))
                            .border(
                                1.dp, colors.line,
                                RoundedCornerShape(if (eink) 0.dp else 12.dp))
                            .clickable(role = Role.Button) {
                                val frag = fragment
                                val opened = book
                                if (frag != null && opened != null) {
                                    contextStrip = null
                                    ReadiumGateway.goToChapter(
                                        frag, opened, arc.fromChapter.toLong())
                                    showRecapSheet = false
                                    scope.launch {
                                        closeDrawer()
                                        app.repository.saveProgress(
                                            bookId, arc.fromChapter.toLong(),
                                            0.0,
                                            if (opened.chapters.isEmpty()) 0.0
                                            else arc.fromChapter.toDouble() /
                                                opened.chapters.size,
                                            null, explicit = true,
                                        )
                                    }
                                }
                            }
                            .heightIn(min = 56.dp)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                arc.label,
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (here) colors.accent else colors.text,
                            )
                            Text(
                                "Chapters ${arc.fromChapter + 1} to " +
                                    "${arc.toChapter + 1}",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.muted,
                            )
                        }
                        if (here) {
                            Text("You are here",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.accent)
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    if (showSearchSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSearchSheet = false },
            modifier = if (sheetCapDp > 0) {
                Modifier.widthIn(max = sheetCapDp.dp)
            } else Modifier,
            sheetState = readerSheetState(eink),
            dragHandle = if (eink) null else {
                { androidx.compose.material3.BottomSheetDefaults
                    .DragHandle() }
            },
            containerColor = colors.panel, contentColor = colors.text,
            scrimColor = if (eink) Color.Transparent
                else MaterialTheme.colorScheme.scrim.copy(alpha = 0.32f),
            shape = RoundedCornerShape(
                topStart = if (eink) 0.dp else 12.dp,
                topEnd = if (eink) 0.dp else 12.dp),
        ) {
            Column(
                Modifier.fillMaxWidth().verticalScroll(
                    rememberScrollState(),
                    flingBehavior = einkFlingBehavior(),
                )
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Text("Search in this book",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.text)
                Spacer(Modifier.height(8.dp))
                Text(
                    "Find a name, skill, or place in this book. " +
                        "Search runs on this device, so a " +
                        "downloaded book searches offline too.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.muted,
                )
                Spacer(Modifier.height(16.dp))
                OutlinedTextField(
                    value = bookSearchQuery,
                    onValueChange = { bookSearchQuery = it },
                    label = { Text("Name, skill, or place") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                        .heightIn(min = 56.dp),
                )
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = {
                        val opened = book
                        val query = bookSearchQuery.trim()
                        if (opened == null || query.isEmpty()) {
                            bookSearchNote =
                                "Type a name, skill, or place first."
                        } else if (!bookSearchBusy) {
                            bookSearchBusy = true
                            bookSearchHits = emptyList()
                            bookSearchNote = "Searching…"
                            scope.launch {
                                val hits = withContext(Dispatchers.IO) {
                                    ReadiumGateway.searchBook(
                                        opened, query,
                                    ) { checked, total ->
                                        scope.launch {
                                            bookSearchNote =
                                                "Searching… checked " +
                                                    "%,d of %,d chapters."
                                                        .format(checked, total)
                                        }
                                    }
                                }
                                bookSearchHits = hits
                                bookSearchBusy = false
                                bookSearchNote = if (hits.isEmpty()) {
                                    "No matches in this book."
                                } else if (hits.size >= 100) {
                                    "First 100 matches. " +
                                        "Tap one to jump there."
                                } else {
                                    "${hits.size} matches. " +
                                        "Tap one to jump there."
                                }
                            }
                        }
                    },
                    shape = houseButtonShape(),
                    modifier = Modifier.fillMaxWidth()
                        .heightIn(min = 56.dp),
                ) { Text(if (bookSearchBusy) "Searching…" else "Search") }
                bookSearchNote?.let { note ->
                    Spacer(Modifier.height(12.dp))
                    Text(note,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.muted)
                }
                Spacer(Modifier.height(8.dp))
                bookSearchHits.forEach { hit ->
                    Column(
                        Modifier.fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .background(
                                colors.panel,
                                RoundedCornerShape(
                                    if (eink) 0.dp else 12.dp))
                            .border(
                                1.dp, colors.line,
                                RoundedCornerShape(
                                    if (eink) 0.dp else 12.dp))
                            .clickable(role = Role.Button) {
                                val frag = fragment
                                val opened = book
                                if (frag != null && opened != null) {
                                    contextStrip = null
                                    ReadiumGateway.goToChapterPosition(
                                        frag, opened, hit.chapterIndex,
                                        hit.positionInChapter)
                                    showSearchSheet = false
                                }
                            }
                            .heightIn(min = 56.dp)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Text(
                            hit.chapterTitle?.takeIf { it.isNotBlank() }
                                ?: formatChapterLabel(hit.chapterIndex),
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(hit.snippet,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.text)
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showListenSheet) {
        ModalBottomSheet(
            onDismissRequest = { showListenSheet = false },
            modifier = if (sheetCapDp > 0) {
                Modifier.widthIn(max = sheetCapDp.dp)
            } else Modifier,
            sheetState = readerSheetState(eink),
            dragHandle = if (eink) null else {
                { androidx.compose.material3.BottomSheetDefaults
                    .DragHandle() }
            },
            containerColor = colors.panel, contentColor = colors.text,
            scrimColor = if (eink) Color.Transparent
                else MaterialTheme.colorScheme.scrim.copy(alpha = 0.32f),
            shape = RoundedCornerShape(
                topStart = if (eink) 0.dp else 12.dp,
                topEnd = if (eink) 0.dp else 12.dp),
        ) {
            Column(
                Modifier.fillMaxWidth().verticalScroll(
                    rememberScrollState(),
                    flingBehavior = einkFlingBehavior(),
                )
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Text("Listen", style = MaterialTheme.typography.titleLarge,
                    color = colors.text)
                Spacer(Modifier.height(8.dp))
                Text(
                    if (ttsPlaying) {
                        "Reading aloud. Paragraph ${ttsParagraph + 1}."
                    } else {
                        "Read this chapter aloud with the device voice. " +
                            "It moves to the next chapter on its own."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.muted,
                )
                Spacer(Modifier.height(16.dp))
                Row {
                    Button(
                        onClick = {
                            if (ttsPlaying) {
                                ttsController?.pause()
                                ttsPlaying = false
                            } else if (paragraphs.isNotEmpty() &&
                                ttsChapter >= 0
                            ) {
                                ttsPlaying = true
                                controller().resume()
                            } else {
                                startListening()
                            }
                        },
                        shape = houseButtonShape(),
                        modifier = Modifier.heightIn(min = 56.dp).weight(1f),
                    ) { Text(if (ttsPlaying) "Pause" else "Play") }
                    Spacer(Modifier.width(12.dp))
                    HouseTextButton(
                        onClick = {
                            ttsController?.stop()
                            ttsPlaying = false
                            ttsChapter = -1
                        },
                        modifier = Modifier.heightIn(min = 56.dp),
                    ) { Text("Stop", color = colors.text) }
                }
                Spacer(Modifier.height(16.dp))
                SettingSlider(
                    label = "Speed",
                    valueText = "%.1fx".format(readerSettings.ttsRate),
                    value = readerSettings.ttsRate, range = 0.5f..2.0f,
                    textColor = colors.text, mutedColor = colors.muted,
                    accentColor = colors.accent, trackColor = colors.line,
                ) { value ->
                    app.settings.update {
                        it.copy(reader = it.reader.copy(ttsRate = value))
                    }
                    ttsController?.setRate(value)
                }
                SettingSlider(
                    label = "Voice height",
                    valueText = "%.1fx".format(readerSettings.ttsPitch),
                    value = readerSettings.ttsPitch, range = 0.5f..2.0f,
                    textColor = colors.text, mutedColor = colors.muted,
                    accentColor = colors.accent, trackColor = colors.line,
                ) { value ->
                    app.settings.update {
                        it.copy(reader = it.reader.copy(ttsPitch = value))
                    }
                    ttsController?.setPitch(value)
                }
                Text("Stop after", style = MaterialTheme.typography.bodyLarge,
                    color = colors.text)
                Spacer(Modifier.height(8.dp))
                SegmentedChoice(
                    labels = listOf("Off", "15 min", "30 min", "60 min"),
                    selectedIndex = listOf(0, 15, 30, 60)
                        .indexOf(readerSettings.ttsSleepMinutes),
                    onSelect = { index ->
                        app.settings.update {
                            it.copy(reader = it.reader.copy(
                                ttsSleepMinutes =
                                    listOf(0, 15, 30, 60)[index]))
                        }
                    },
                    containerColor = colors.bg,
                    selectedColor = colors.accent,
                    selectedTextColor = colors.bg,
                    textColor = colors.muted,
                    borderColor = colors.line,
                )
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    if (showNotesSheet) {
        ModalBottomSheet(
            onDismissRequest = { showNotesSheet = false },
            modifier = if (sheetCapDp > 0) {
                Modifier.widthIn(max = sheetCapDp.dp)
            } else Modifier,
            sheetState = readerSheetState(eink),
            dragHandle = if (eink) null else {
                { androidx.compose.material3.BottomSheetDefaults
                    .DragHandle() }
            },
            containerColor = colors.panel, contentColor = colors.text,
            scrimColor = if (eink) Color.Transparent
                else MaterialTheme.colorScheme.scrim.copy(alpha = 0.32f),
            shape = RoundedCornerShape(
                topStart = if (eink) 0.dp else 12.dp,
                topEnd = if (eink) 0.dp else 12.dp),
        ) {
            NotesSheet(
                bookTitle = book?.title ?: "",
                chapterTitle = position?.chapterTitle
                    ?: position?.let { formatChapterLabel(it.chapterIndex) }
                    ?: "",
                chapterIndex = position?.chapterIndex ?: 0,
                annotations = annotations,
                paragraphs = paragraphs,
                glossary = glossaryEntries.filter {
                    it.firstChapter <= (position?.chapterIndex ?: Long.MAX_VALUE)
                },
                textColor = colors.text, mutedColor = colors.muted,
                accentColor = colors.accent, panelColor = colors.panel,
                eink = eink,
                onSaveQuote = { text, colour, note, locator ->
                    scope.launch {
                        app.repository.addAnnotation(
                            AnnotationEntity(
                                bookId = bookId,
                                chapterIndex = position?.chapterIndex ?: 0,
                                chapterTitle = position?.chapterTitle,
                                text = text, note = note, colour = colour,
                                // The paragraph place, so a later
                                // send to Bookmarks uses the same
                                // place and cannot make a copy.
                                locatorJson = locator,
                                createdAtMs = System.currentTimeMillis(),
                            ))
                        annotations = app.repository.annotations(bookId)
                        hudText = "Quote saved"
                    }
                },
                onSendToBookmarks = { quote, note, chapter, locator ->
                    // Plain words only. The server text never shows.
                    try {
                        val cached = runCatching {
                            app.repository.cachedCard(bookId)
                        }.getOrNull()
                        val detail = if (cached?.author.isNullOrBlank()) {
                            runCatching { app.api.bookDetail(bookId) }
                                .getOrNull()
                        } else null
                        val reply = app.api.sendQuoteToBookmarks(
                            QuoteToBookmarksRequestDto(
                                bookId = bookId,
                                bookTitle = book?.title
                                    ?: cached?.title
                                    ?: detail?.title ?: "",
                                author = cached?.author
                                    ?: detail?.author ?: "",
                                chapter = chapter,
                                locator = locator,
                                quote = quote,
                                note = note?.trim() ?: "",
                                tags = listOf("quote"),
                            ))
                        if (reply.duplicate) "Already in Bookmarks"
                        else "Saved to Bookmarks"
                    } catch (e: kotlinx.coroutines.CancellationException) {
                        throw e
                    } catch (e: ApiException) {
                        if (e.isAuth) {
                            AUTH_ENDED_MESSAGE
                        } else {
                            "Could not save. Check your connection " +
                                "and try again. Save the quote here " +
                                "first, then send it later."
                        }
                    } catch (e: Exception) {
                        "Could not save. Check your connection " +
                            "and try again. Save the quote here " +
                            "first, then send it later."
                    }
                },
                onDelete = { id ->
                    scope.launch {
                        app.repository.deleteAnnotation(id)
                        annotations = app.repository.annotations(bookId)
                    }
                },
                onJump = { chapter ->
                    val frag = fragment
                    val opened = book
                    if (frag != null && opened != null) {
                        contextStrip = null
                        ReadiumGateway.goToChapter(frag, opened, chapter)
                        showNotesSheet = false
                    }
                },
            )
        }
    }
}

/**
 * Quotes and notes for this book. Save a paragraph as a quote with
 * a colour and a note, look a word up, or jump back to a saved
 * place. Save to Bookmarks sends the quote to Bookmarks with the
 * sign-in already on this device. Share sends it to any app.
 * [onSendToBookmarks] returns the plain words to show.
 */
@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
private fun NotesSheet(
    bookTitle: String,
    chapterTitle: String,
    chapterIndex: Long,
    annotations: List<AnnotationEntity>,
    paragraphs: List<String>,
    glossary: List<GlossaryEntryDto> = emptyList(),
    textColor: Color, mutedColor: Color, accentColor: Color,
    panelColor: Color,
    eink: Boolean = false,
    onSaveQuote: (String, String, String?, String) -> Unit,
    onSendToBookmarks: suspend (String, String?, String, String) -> String,
    onDelete: (Long) -> Unit,
    onJump: (Long) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedIndex by remember { mutableStateOf<Int?>(null) }
    var colour by remember { mutableStateOf("copper") }
    var note by remember { mutableStateOf("") }
    var word by remember { mutableStateOf("") }
    var query by remember { mutableStateOf("") }
    // One send at a time. The key names the button that sent, so
    // the answer shows under that button and no other.
    var sendingKey by remember { mutableStateOf<String?>(null) }
    var sendMessage by remember { mutableStateOf<String?>(null) }
    var sendMessageKey by remember { mutableStateOf<String?>(null) }
    var pendingDelete by remember {
        mutableStateOf<AnnotationEntity?>(null)
    }
    // Shown beside the Save button. The reader-level note
    // sits behind this sheet and is never seen here.
    var savedMessage by remember { mutableStateOf<String?>(null) }
    var savedIndex by remember { mutableStateOf<Int?>(null) }
    var lookupMessage by remember { mutableStateOf<String?>(null) }

    fun sendToBookmarks(
        key: String, quote: String, noteText: String?,
        chapter: String, locator: String,
    ) {
        if (sendingKey != null || quote.isBlank()) return
        sendingKey = key
        sendMessage = null
        sendMessageKey = null
        scope.launch {
            val message = onSendToBookmarks(quote, noteText, chapter, locator)
            sendingKey = null
            sendMessage = message
            sendMessageKey = key
        }
    }

    fun share(text: String) {
        val send = android.content.Intent(
            android.content.Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(android.content.Intent.EXTRA_TEXT,
                "\u201C" + text + "\u201D\n— $bookTitle, $chapterTitle")
        }
        context.startActivity(
            android.content.Intent.createChooser(send, "Share quote"))
    }
    /** False when no browser can open the page. Never silent. */
    fun openUrl(url: String): Boolean = runCatching {
        context.startActivity(android.content.Intent(
            android.content.Intent.ACTION_VIEW,
            android.net.Uri.parse(url)))
        true
    }.getOrDefault(false)

    fun lookUp(url: String) {
        lookupMessage = if (openUrl(url)) null else
            "No browser was found on this device to open that page."
    }

    val shown = annotations.filter {
        query.isBlank() ||
            it.text.contains(query.trim(), ignoreCase = true) ||
            (it.note?.contains(query.trim(), ignoreCase = true) == true)
    }
    // Lazy: saved quotes and chapter paragraphs compose
    // only near the screen, however many there are.
    LazyColumn(
        Modifier.fillMaxWidth()
            .heightIn(max = 640.dp)
            .padding(horizontal = 16.dp),
        flingBehavior = einkFlingBehavior(),
        contentPadding = androidx.compose.foundation.layout
            .PaddingValues(vertical = 8.dp),
    ) {
      item(key = "quotes-head") {
        Column {
        Text("Quotes and notes", style = MaterialTheme.typography.titleLarge,
            color = textColor)
        Spacer(Modifier.height(8.dp))
        Text(
            "Tap a paragraph from this chapter to save it as a quote, " +
                "here or in Bookmarks. " +
                "Long press a paragraph to pick a word.",
            style = MaterialTheme.typography.bodyMedium, color = mutedColor,
        )
        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = query, onValueChange = { query = it },
            label = { Text("Search saved quotes") }, singleLine = true,
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
        )
        Spacer(Modifier.height(12.dp))

        if (shown.isEmpty()) {
            Text(
                if (annotations.isEmpty()) "No saved quotes or bookmarks yet."
                else "No saved quotes match that search.",
                style = MaterialTheme.typography.bodyLarge, color = mutedColor,
            )
        }
        }
      }
      items(shown, key = { it.id }) { item ->
        Column {
            Column(
                Modifier.fillMaxWidth()
                    .border(1.dp, accentColor,
                        RoundedCornerShape(12.dp))
                    .padding(12.dp),
            ) {
                Text(
                    if (item.text == "Bookmark") {
                        "Bookmark · " + (item.chapterTitle
                            ?: formatChapterLabel(item.chapterIndex))
                    } else cleanParagraphText(item.text),
                    style = MaterialTheme.typography.bodyLarge, color = textColor,
                )
                item.note?.takeIf { it.isNotBlank() }?.let {
                    Spacer(Modifier.height(4.dp))
                    Text(it, style = MaterialTheme.typography.bodyMedium,
                        color = mutedColor)
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    listOfNotNull(
                        item.chapterTitle
                            ?: formatChapterLabel(item.chapterIndex),
                        item.colour.replaceFirstChar { c -> c.uppercase() },
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall, color = mutedColor,
                )
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement =
                        androidx.compose.foundation.layout.Arrangement
                            .spacedBy(8.dp),
                    verticalArrangement =
                        androidx.compose.foundation.layout.Arrangement
                            .spacedBy(8.dp),
                ) {
                    HouseTextButton(onClick = { onJump(item.chapterIndex) },
                        modifier = Modifier.heightIn(min = 48.dp)) {
                        Text("Go to this place", color = accentColor)
                    }
                    if (item.text != "Bookmark") {
                        HouseTextButton(onClick = { share(item.text) },
                            modifier = Modifier.heightIn(min = 48.dp)) {
                            Text("Share", color = accentColor)
                        }
                        val key = "saved:${item.id}"
                        HouseTextButton(
                            onClick = {
                                // Quotes saved in this app keep
                                // their paragraph place. Older ones
                                // use this chapter when it matches,
                                // else a place tied to this quote,
                                // so a repeat send stays one copy.
                                val stored = item.locatorJson
                                    ?.takeIf { it.startsWith("chapter:") }
                                val found = if (
                                    item.chapterIndex == chapterIndex
                                ) paragraphs.indexOf(item.text) else -1
                                val locator = stored ?: if (found >= 0) {
                                    quoteLocator(item.chapterIndex, found)
                                } else {
                                    "chapter:${item.chapterIndex}" +
                                        ":saved:${item.id}"
                                }
                                sendToBookmarks(
                                    key, item.text, item.note,
                                    item.chapterTitle
                                        ?: formatChapterLabel(
                                            item.chapterIndex),
                                    locator)
                            },
                            enabled = sendingKey == null,
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            if (sendingKey == key) {
                                if (!eink) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        color = accentColor,
                                        strokeWidth = 2.dp,
                                    )
                                    Spacer(Modifier.width(8.dp))
                                }
                                Text("Saving...", color = accentColor)
                            } else {
                                Text("Send to Bookmarks",
                                    color = accentColor)
                            }
                        }
                    }
                    HouseTextButton(onClick = { pendingDelete = item },
                        modifier = Modifier.heightIn(min = 48.dp)) {
                        Text("Delete", color = accentColor)
                    }
                }
                if (sendMessageKey == "saved:${item.id}") {
                    sendMessage?.let {
                        Spacer(Modifier.height(8.dp))
                        Text(it,
                            style = MaterialTheme.typography.bodyMedium,
                            color = textColor)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
      }
      item(key = "lookup") {
        Column {
        Spacer(Modifier.height(16.dp))
        Text("Look up a word or name",
            style = MaterialTheme.typography.titleMedium,
            color = textColor)
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = word,
                onValueChange = { word = it; lookupMessage = null },
                label = { Text("Word or name") }, singleLine = true,
                modifier = Modifier.weight(1f).heightIn(min = 56.dp),
            )
            Spacer(Modifier.width(8.dp))
            HouseTextButton(
                onClick = {
                    val w = word.trim()
                    if (w.isEmpty()) {
                        lookupMessage = "Type a word first, " +
                            "then tap Dictionary."
                    } else {
                        lookUp("https://en.wiktionary.org/wiki/" +
                            android.net.Uri.encode(w.lowercase()))
                    }
                },
                modifier = Modifier.heightIn(min = 48.dp),
            ) { Text("Dictionary", color = accentColor) }
            Spacer(Modifier.width(8.dp))
            HouseTextButton(
                onClick = {
                    val w = word.trim()
                    if (w.isEmpty()) {
                        lookupMessage = "Type a word first, " +
                            "then tap Translate."
                    } else {
                        lookUp("https://translate.google.com/?sl=auto&tl=id&text=" +
                            android.net.Uri.encode(w))
                    }
                },
                modifier = Modifier.heightIn(min = 48.dp),
            ) { Text("Translate", color = accentColor) }
        }
        if (lookupMessage != null) {
            Spacer(Modifier.height(4.dp))
            Text(lookupMessage!!,
                style = MaterialTheme.typography.bodyLarge,
                color = accentColor)
        }
        val glossaryMatch = remember(word, glossary) {
            if (word.isBlank()) null else matchGlossary(glossary, word)
        }
        glossaryMatch?.let { match ->
            Spacer(Modifier.height(8.dp))
            Column(
                Modifier.fillMaxWidth()
                    .border(1.dp, accentColor,
                        RoundedCornerShape(12.dp))
                    .padding(12.dp),
            ) {
                Text(match.displayTerm,
                    style = MaterialTheme.typography.titleMedium,
                    color = textColor)
                Spacer(Modifier.height(4.dp))
                Text(
                    glossaryKindLabel(match.entry.kind) +
                        " \u00B7 First seen in " +
                        formatChapterLabel(match.entry.firstChapter),
                    style = MaterialTheme.typography.bodySmall,
                    color = mutedColor,
                )
                if (match.entry.mentions > 0) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Seen %,d times up to here."
                            .format(match.entry.mentions),
                        style = MaterialTheme.typography.bodyMedium,
                        color = mutedColor,
                    )
                }
                if (match.alsoWritten.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Also written " +
                            match.alsoWritten.joinToString(", ") + ".",
                        style = MaterialTheme.typography.bodyMedium,
                        color = mutedColor,
                    )
                }
                match.entry.description?.takeIf { it.isNotBlank() }?.let {
                    Spacer(Modifier.height(8.dp))
                    val description = cleanParagraphs(it)
                    description.forEachIndexed { index, paragraph ->
                        Text(paragraph,
                            style = MaterialTheme.typography.bodyLarge,
                            color = textColor)
                        if (index < description.lastIndex) {
                            Spacer(Modifier.height(12.dp))
                        }
                    }
                }
            }
        }
        if (word.isNotBlank() && glossaryMatch == null) {
            Spacer(Modifier.height(8.dp))
            Text(
                "No card for this name yet. It may appear " +
                    "later, or this book has no notes for it.",
                style = MaterialTheme.typography.bodyMedium,
                color = mutedColor,
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            if (glossary.isEmpty()) {
                "Dictionary and translate open in your browser."
            } else {
                "Names and words from this book show here first. " +
                    "Dictionary and translate open in your browser."
            },
            style = MaterialTheme.typography.bodySmall, color = mutedColor,
        )

        Spacer(Modifier.height(16.dp))
        Text("This chapter",
            style = MaterialTheme.typography.titleMedium,
            color = textColor)
        Spacer(Modifier.height(8.dp))
        if (paragraphs.isEmpty()) {
            Text("Chapter text is still loading.",
                style = MaterialTheme.typography.bodyMedium, color = mutedColor)
        }
        }
      }
      itemsIndexed(paragraphs, key = { index, _ -> "para-$index" }) {
          index, paragraph ->
        Column {
            val isSelected = selectedIndex == index
            Column(
                Modifier.fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .background(
                        panelColor,
                        RoundedCornerShape(if (eink) 0.dp else 12.dp))
                    .border(
                        if (isSelected) 2.dp else 1.dp,
                        if (isSelected) accentColor else mutedColor,
                        RoundedCornerShape(if (eink) 0.dp else 12.dp))
                    .combinedClickable(
                        onClick = {
                            selectedIndex = index
                            savedMessage = null
                            savedIndex = null
                        },
                        onLongClick = {
                            // A known name or phrase from this
                            // paragraph first; else the first long
                            // word. The field above stays editable.
                            word = findGlossaryInText(glossary, paragraph)
                                ?.matchedText
                                ?: paragraph.split(Regex("[^A-Za-z'-]+"))
                                    .firstOrNull { it.length > 3 } ?: ""
                        },
                    )
                    .padding(12.dp),
            ) {
                Text(cleanParagraphText(paragraph),
                    style = MaterialTheme.typography.bodyLarge,
                    color = textColor)
            }
            if (savedIndex == index && savedMessage != null) {
                Text(
                    savedMessage!!,
                    style = MaterialTheme.typography.bodyMedium,
                    color = accentColor,
                    modifier = Modifier.padding(vertical = 4.dp),
                )
            }
            if (isSelected) {
                Spacer(Modifier.height(8.dp))
                // Colour swatches with names. In e-ink the name
                // alone carries the meaning, so no swatch shows.
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement =
                        androidx.compose.foundation.layout.Arrangement
                            .spacedBy(8.dp),
                ) {
                    listOf(
                        "copper" to Color(0xFFD08A4E),
                        "green" to Color(0xFF6F7D5A),
                        "blue" to Color(0xFF5A6E7D),
                        "pink" to Color(0xFFA66A72),
                    ).forEach { (name, swatch) ->
                        val picked = colour == name
                        Column(
                            Modifier.weight(1f).heightIn(min = 56.dp)
                                .border(
                                    if (picked) 2.dp else 1.dp,
                                    if (picked) accentColor else mutedColor,
                                    RoundedCornerShape(
                                        if (eink) 0.dp
                                        else 12.dp))
                                .clickable(role = Role.RadioButton) { colour = name }
                                .padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            if (!eink) {
                                Box(
                                    Modifier.size(24.dp)
                                        .background(
                                            swatch,
                                            RoundedCornerShape(6.dp))
                                        .border(
                                            1.dp, mutedColor,
                                            RoundedCornerShape(6.dp)),
                                )
                                Spacer(Modifier.height(4.dp))
                            }
                            Text(
                                name.replaceFirstChar { it.uppercase() },
                                style = MaterialTheme.typography.labelMedium,
                                color = if (picked) accentColor
                                    else mutedColor,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = note, onValueChange = { note = it },
                    label = { Text("Note (optional)") },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                )
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement =
                        androidx.compose.foundation.layout.Arrangement
                            .spacedBy(8.dp),
                    verticalArrangement =
                        androidx.compose.foundation.layout.Arrangement
                            .spacedBy(8.dp),
                ) {
                    Button(
                        onClick = {
                            onSaveQuote(paragraph, colour,
                                note.takeIf { it.isNotBlank() },
                                quoteLocator(chapterIndex, index))
                            selectedIndex = null; note = ""
                            savedIndex = index
                            savedMessage = "Quote saved. It is in " +
                                "the list at the top of this sheet."
                        },
                        shape = houseButtonShape(),
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) { Text("Save quote") }
                    val key = "selected:$index"
                    Button(
                        onClick = {
                            sendToBookmarks(
                                key, paragraph,
                                note.takeIf { it.isNotBlank() },
                                chapterTitle.ifBlank {
                                    formatChapterLabel(chapterIndex)
                                },
                                quoteLocator(chapterIndex, index))
                        },
                        enabled = sendingKey == null,
                        shape = houseButtonShape(),
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        if (sendingKey == key) {
                            if (!eink) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                )
                                Spacer(Modifier.width(8.dp))
                            }
                            Text("Saving...")
                        } else {
                            Text("Save to Bookmarks")
                        }
                    }
                    HouseTextButton(
                        onClick = { share(paragraph) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) { Text("Share", color = accentColor) }
                }
                if (sendMessageKey == "selected:$index") {
                    sendMessage?.let {
                        Spacer(Modifier.height(8.dp))
                        Text(it,
                            style = MaterialTheme.typography.bodyMedium,
                            color = textColor)
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
        }
      }
      item(key = "quotes-bottom") { Spacer(Modifier.height(24.dp)) }
    }

    pendingDelete?.let { item ->
        val isBookmark = item.text == "Bookmark"
        HouseAlertDialog(
            eink = eink,
            onDismissRequest = { pendingDelete = null },
            title = {
                Text(if (isBookmark) "Delete this bookmark?"
                else "Delete this quote?")
            },
            text = { Text("This cannot be undone.") },
            confirmButton = {
                HouseTextButton(onClick = {
                    pendingDelete = null
                    onDelete(item.id)
                }) { Text("Delete") }
            },
            dismissButton = {
                HouseTextButton(onClick = { pendingDelete = null }) {
                    Text("Keep it")
                }
            },
        )
    }
}

/**
 * Sheet state. E-ink starts expanded, so the sheet does not slide
 * in. Closing removes it at once, so there is no slide out either.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun readerSheetState(eink: Boolean): SheetState {
    val density = LocalDensity.current
    return if (eink) {
        remember {
            SheetState(
                skipPartiallyExpanded = true,
                density = density,
                initialValue = SheetValue.Expanded,
            )
        }
    } else {
        rememberModalBottomSheetState(skipPartiallyExpanded = true)
    }
}

/** Invisible edge strip that reports vertical drags in pixels. */
@Composable
private fun EdgeStrip(
    modifier: Modifier = Modifier,
    onDrag: (Float) -> Unit,
    onEnd: () -> Unit,
) {
    // pointerInput(Unit) never restarts, so read the latest callbacks
    // through updated state or the drag uses stale settings.
    val currentOnDrag by androidx.compose.runtime.rememberUpdatedState(onDrag)
    val currentOnEnd by androidx.compose.runtime.rememberUpdatedState(onEnd)
    Box(
        modifier.width(28.dp).fillMaxHeight()
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragEnd = { currentOnEnd() },
                    onDragCancel = { currentOnEnd() },
                ) { change, dragAmount ->
                    change.consume()
                    currentOnDrag(dragAmount)
                }
            },
    )
}

@Composable
private fun TextSettingsSheet(
    settings: ReaderSettings,
    eink: Boolean,
    bgColor: Color,
    textColor: Color, mutedColor: Color, accentColor: Color,
    panelColor: Color, trackColor: Color,
    onChange: (ReaderSettings) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var fontNotice by remember { mutableStateOf<String?>(null) }
    val fontPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            scope.launch(Dispatchers.IO) {
                try {
                    val imported = FontStore.importFont(context, uri)
                    withContext(Dispatchers.Main) {
                        onChange(
                            settings.copy(
                                fontChoice = FontChoice.CUSTOM,
                                customFontName = imported.displayName,
                                customFontFile = imported.fileName,
                                serif = false,
                            ))
                        fontNotice = "Font saved: ${imported.displayName}. " +
                            "Close and reopen the book to use it."
                    }
                } catch (e: Exception) {
                    withContext(Dispatchers.Main) {
                        fontNotice = if (e is IllegalArgumentException) {
                            e.message
                        } else {
                            "Could not add that font. Try again."
                        }
                    }
                }
            }
        }
    }

    Column(
        Modifier.fillMaxWidth().verticalScroll(
            rememberScrollState(),
            flingBehavior = einkFlingBehavior(),
        )
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Text("Reading settings", style = MaterialTheme.typography.titleLarge, color = textColor)
        Spacer(Modifier.height(12.dp))

        // Live preview. Sliders are no longer blind: this sample
        // follows size, spacing, margins, indent, alignment, font,
        // and theme as they change.
        val previewShape = RoundedCornerShape(if (eink) 0.dp else 12.dp)
        Column(
            Modifier.fillMaxWidth()
                .border(1.dp, trackColor, previewShape)
                .background(bgColor, previewShape)
                .padding(horizontal = (16 * settings.pageMargins).dp, vertical = 12.dp),
        ) {
            val previewAlign = when (settings.alignment) {
                ReaderAlignment.LEFT -> TextAlign.Left
                ReaderAlignment.JUSTIFY -> TextAlign.Justify
                ReaderAlignment.CENTER -> TextAlign.Center
                ReaderAlignment.RIGHT -> TextAlign.Right
            }
            val previewFont = if (settings.fontChoice == FontChoice.SANS) {
                FontFamily.SansSerif
            } else FontFamily.Serif
            val indent = " ".repeat((settings.paragraphIndent * 4).toInt())
            listOf(
                "The road wound through the pine forest, and the " +
                    "morning mist had not yet lifted from the river below.",
                "She counted the chapters left and smiled. Tonight, " +
                    "the story would finally turn.",
            ).forEachIndexed { i, paragraph ->
                if (i > 0) {
                    Spacer(Modifier.height(
                        (settings.paragraphSpacing * settings.fontScale * 16).dp))
                }
                Text(
                    indent + paragraph,
                    color = textColor,
                    fontFamily = previewFont,
                    fontSize = (settings.fontScale * 16).sp,
                    lineHeight = (settings.fontScale * 16 * settings.lineHeight).sp,
                    textAlign = previewAlign,
                )
            }
        }
        Spacer(Modifier.height(16.dp))

        SheetGroup("Most used", textColor)
        SettingSlider(
            label = "Brightness",
            valueText = if (settings.brightness < 0f) "System"
            else "${(settings.brightness * 100).toInt()}%",
            value = if (settings.brightness < 0f) 0.5f else settings.brightness,
            range = 0.05f..1f,
            textColor = textColor, mutedColor = mutedColor,
            accentColor = accentColor, trackColor = trackColor,
        ) { onChange(settings.copy(brightness = it)) }
        Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                if (eink) {
                    "Brightness is the front light on this reader."
                } else {
                    "Slide on the left edge for brightness. " +
                        "Slide on the right edge for font size."
                },
                style = MaterialTheme.typography.bodyMedium, color = mutedColor,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            HouseTextButton(
                onClick = { onChange(settings.copy(brightness = -1f)) },
                modifier = Modifier.heightIn(min = 48.dp),
            ) { Text("Use system", color = accentColor) }
        }

        if (!eink) {
            SwitchLine(
                "Warm filter (less blue light)", settings.blueLight,
                textColor, accentColor, panelColor, mutedColor, eink,
            ) { onChange(settings.copy(blueLight = it)) }
            if (settings.blueLight) {
                SettingSlider(
                    label = "Warm strength",
                    valueText = "${(settings.blueLightOpacity * 100).toInt()}%",
                    value = settings.blueLightOpacity, range = 0f..1f,
                    textColor = textColor, mutedColor = mutedColor,
                    accentColor = accentColor, trackColor = trackColor,
                ) { onChange(settings.copy(blueLightOpacity = it)) }
            }
        }

        SettingSlider(
            label = "Font size", valueText = "${(settings.fontScale * 16).toInt()}",
            value = settings.fontScale.toFloat(), range = 0.8f..2.0f,
            textColor = textColor, mutedColor = mutedColor,
            accentColor = accentColor, trackColor = trackColor,
        ) { onChange(settings.copy(fontScale = it.toDouble())) }

        SettingSlider(
            label = "Line spacing", valueText = "%.1f".format(settings.lineHeight),
            value = settings.lineHeight.toFloat(), range = 1.2f..1.8f,
            textColor = textColor, mutedColor = mutedColor,
            accentColor = accentColor, trackColor = trackColor,
        ) { onChange(settings.copy(lineHeight = it.toDouble())) }

        // Page margin: one-tap presets plus an exact slider.
        // The preview at the top follows both. It used to be
        // called "Side space" and was easy to miss.
        Text("Page margin", style = MaterialTheme.typography.bodyLarge, color = textColor)
        Spacer(Modifier.height(8.dp))
        SegmentedChoice(
            labels = listOf("Narrow", "Normal", "Wide"),
            selectedIndex = listOf(0.6, 1.0, 1.5).indexOfFirst {
                kotlin.math.abs(settings.pageMargins - it) < 0.05
            },
            onSelect = { index ->
                onChange(settings.copy(
                    pageMargins = listOf(0.6, 1.0, 1.5)[index]))
            },
            containerColor = bgColor, selectedColor = accentColor,
            selectedTextColor = bgColor, textColor = mutedColor,
            borderColor = trackColor,
        )
        SettingSlider(
            label = "Exact margin",
            valueText = when {
                settings.pageMargins < 0.8 -> "Narrow"
                settings.pageMargins > 1.25 -> "Wide"
                else -> "Normal"
            },
            value = settings.pageMargins.toFloat(), range = 0.5f..2.0f,
            textColor = textColor, mutedColor = mutedColor,
            accentColor = accentColor, trackColor = trackColor,
        ) { onChange(settings.copy(pageMargins = it.toDouble())) }

        SettingSlider(
            label = "Paragraph spacing",
            valueText = "%.1f".format(settings.paragraphSpacing),
            value = settings.paragraphSpacing.toFloat(), range = 0f..2f,
            textColor = textColor, mutedColor = mutedColor,
            accentColor = accentColor, trackColor = trackColor,
        ) { onChange(settings.copy(paragraphSpacing = it.toDouble())) }

        Text("Book colours", style = MaterialTheme.typography.bodyLarge, color = textColor)
        Spacer(Modifier.height(8.dp))
        SegmentedChoice(
            labels = listOf("Light", "Sepia", "Dark", "E-ink"),
            selectedIndex = listOf(
                ReaderTheme.LIGHT, ReaderTheme.SEPIA,
                ReaderTheme.DARK, ReaderTheme.EINK,
            ).indexOf(settings.theme),
            onSelect = { index ->
                onChange(settings.copy(theme = listOf(
                    ReaderTheme.LIGHT, ReaderTheme.SEPIA,
                    ReaderTheme.DARK, ReaderTheme.EINK)[index]))
            },
            containerColor = bgColor, selectedColor = accentColor,
            selectedTextColor = bgColor, textColor = mutedColor,
            borderColor = trackColor,
        )
        Spacer(Modifier.height(8.dp))

        Text("Alignment", style = MaterialTheme.typography.bodyLarge, color = textColor)
        Spacer(Modifier.height(8.dp))
        SegmentedChoice(
            labels = listOf(
                "Left", "Spread to both edges", "Centre", "Right"),
            selectedIndex = listOf(
                ReaderAlignment.LEFT, ReaderAlignment.JUSTIFY,
                ReaderAlignment.CENTER, ReaderAlignment.RIGHT,
            ).indexOf(settings.alignment),
            onSelect = { index ->
                onChange(settings.copy(alignment = listOf(
                    ReaderAlignment.LEFT, ReaderAlignment.JUSTIFY,
                    ReaderAlignment.CENTER, ReaderAlignment.RIGHT)[index]))
            },
            containerColor = bgColor, selectedColor = accentColor,
            selectedTextColor = bgColor, textColor = mutedColor,
            borderColor = trackColor,
        )
        Spacer(Modifier.height(8.dp))

        SettingSlider(
            label = "First line pushed in",
            valueText = "%.1f".format(settings.paragraphIndent),
            value = settings.paragraphIndent.toFloat(), range = 0f..3f,
            textColor = textColor, mutedColor = mutedColor,
            accentColor = accentColor, trackColor = trackColor,
        ) { onChange(settings.copy(paragraphIndent = it.toDouble())) }

        SheetGroup("Controls", textColor)
        SwitchLine(
            "Show last line of previous page", settings.keepOneLine,
            textColor, accentColor, panelColor, mutedColor, eink,
        ) { onChange(settings.copy(keepOneLine = it)) }
        SwitchLine(
            "Double-tap centre for reading mode", settings.doubleTapCentreBars,
            textColor, accentColor, panelColor, mutedColor, eink,
        ) { onChange(settings.copy(doubleTapCentreBars = it)) }
        if (!eink) {
            SwitchLine(
                "Slide on the page edge", settings.edgeSlide,
                textColor, accentColor, panelColor, mutedColor, eink,
            ) { onChange(settings.copy(edgeSlide = it)) }
        }
        SwitchLine(
            "Show time left in chapter and book", settings.showRemainingTime,
            textColor, accentColor, panelColor, mutedColor, eink,
        ) { onChange(settings.copy(showRemainingTime = it)) }
        if (!eink) {
            // E-ink always reads in pages. Smooth scroll ghosts.
            SwitchLine(
                "Scroll instead of pages", settings.scroll,
                textColor, accentColor, panelColor, mutedColor, eink,
            ) { onChange(settings.copy(scroll = it)) }
            SwitchLine(
                "Tap sides to turn page in scroll mode",
                settings.scrollSideTapTurn,
                textColor, accentColor, panelColor, mutedColor, eink,
            ) { onChange(settings.copy(scrollSideTapTurn = it)) }
        }
        SwitchLine(
            "Volume keys turn pages", settings.volumeKeys,
            textColor, accentColor, panelColor, mutedColor, eink,
        ) { onChange(settings.copy(volumeKeys = it)) }

        SheetGroup("Styles and font", textColor)
        // One-tap presets. Custom values stay available below.
        SheetGroup("Text", textColor)
        Text("Ready-made styles", style = MaterialTheme.typography.bodyLarge, color = textColor)
        Spacer(Modifier.height(8.dp))
        SegmentedChoice(
            labels = listOf("Novel", "Compact", "Comfort"),
            selectedIndex = listOf(1.19 to 1.5, 1.0 to 1.35, 1.35 to 1.7)
                .indexOfFirst { (scale, line) ->
                    kotlin.math.abs(settings.fontScale - scale) < 0.01 &&
                        kotlin.math.abs(settings.lineHeight - line) < 0.01
                },
            onSelect = { index ->
                onChange(
                    when (index) {
                        1 -> settings.copy(
                            fontScale = 1.0, lineHeight = 1.35,
                            pageMargins = 0.6, paragraphSpacing = 0.3,
                            paragraphIndent = 0.0,
                            alignment = ReaderAlignment.JUSTIFY)
                        2 -> settings.copy(
                            fontScale = 1.35, lineHeight = 1.7,
                            pageMargins = 1.4, paragraphSpacing = 0.9,
                            paragraphIndent = 1.2,
                            alignment = ReaderAlignment.LEFT)
                        else -> settings.copy(
                            fontScale = 1.19, lineHeight = 1.5,
                            pageMargins = 1.0, paragraphSpacing = 0.6,
                            paragraphIndent = 1.0,
                            alignment = ReaderAlignment.LEFT)
                    })
            },
            containerColor = bgColor, selectedColor = accentColor,
            selectedTextColor = bgColor, textColor = mutedColor,
            borderColor = trackColor,
        )
        Spacer(Modifier.height(8.dp))
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (settings.presetFontScale > 0) {
                HouseTextButton(
                    onClick = {
                        onChange(settings.copy(
                            fontScale = settings.presetFontScale,
                            lineHeight = settings.presetLineHeight,
                            pageMargins = settings.presetMargins,
                            paragraphSpacing = settings.presetSpacing,
                            paragraphIndent = settings.presetIndent,
                            alignment = settings.presetAlignment,
                            background = settings.presetBackground,
                        ))
                    },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) { Text("My style", color = accentColor) }
            } else {
                // Plain text, not a dead button.
                Text(
                    "No saved style yet",
                    style = MaterialTheme.typography.bodyMedium,
                    color = mutedColor,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f).padding(vertical = 12.dp),
                )
            }
            Spacer(Modifier.width(8.dp))
            HouseTextButton(
                onClick = {
                    onChange(settings.copy(
                        presetFontScale = settings.fontScale,
                        presetLineHeight = settings.lineHeight,
                        presetMargins = settings.pageMargins,
                        presetSpacing = settings.paragraphSpacing,
                        presetIndent = settings.paragraphIndent,
                        presetAlignment = settings.alignment,
                        presetBackground = settings.background,
                    ))
                },
                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
            ) { Text("Save my style", color = accentColor) }
        }
        Spacer(Modifier.height(8.dp))

        Text("Book font", style = MaterialTheme.typography.bodyLarge, color = textColor)
        Spacer(Modifier.height(8.dp))
        SegmentedChoice(
            labels = listOf("Serif", "Sans", "My font"),
            selectedIndex = listOf(
                FontChoice.SERIF, FontChoice.SANS, FontChoice.CUSTOM,
            ).indexOf(settings.fontChoice),
            onSelect = { index ->
                val choice = listOf(
                    FontChoice.SERIF, FontChoice.SANS,
                    FontChoice.CUSTOM)[index]
                if (choice == FontChoice.CUSTOM &&
                    settings.customFontFile.isBlank()
                ) {
                    fontNotice = "Add your font first."
                } else {
                    onChange(
                        settings.copy(
                            fontChoice = choice,
                            serif = choice == FontChoice.SERIF,
                        ))
                }
            },
            containerColor = bgColor, selectedColor = accentColor,
            selectedTextColor = bgColor, textColor = mutedColor,
            borderColor = trackColor,
        )
        Spacer(Modifier.height(8.dp))
        Row(
            Modifier.fillMaxWidth().heightIn(min = 56.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                if (settings.customFontName.isBlank()) "No font of yours yet"
                else "My font: ${settings.customFontName}",
                style = MaterialTheme.typography.bodyMedium, color = mutedColor,
                modifier = Modifier.weight(1f),
                maxLines = 2, overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.width(8.dp))
            HouseTextButton(
                onClick = {
                    fontPicker.launch(
                        arrayOf(
                            "font/*", "application/x-font-ttf",
                            "application/x-font-otf", "application/font-woff",
                            "application/font-woff2", "*/*",
                        ))
                },
                modifier = Modifier.heightIn(min = 48.dp),
            ) { Text("Add my font", color = accentColor) }
        }
        fontNotice?.let {
            Text(it, style = MaterialTheme.typography.bodyMedium, color = accentColor)
            Spacer(Modifier.height(8.dp))
        }

        Spacer(Modifier.height(16.dp))
        Text("Page tap areas", style = MaterialTheme.typography.bodyLarge, color = textColor)
        Text(
            if (eink) {
                "The right side turns to the next page. " +
                    "The left edge goes back. Double-tap the " +
                    "middle to show or hide the bars. No " +
                    "button sits on the page."
            } else {
                "Tap a row to change what that part of the page does."
            },
            style = MaterialTheme.typography.bodyMedium, color = mutedColor,
        )
        Spacer(Modifier.height(8.dp))
        // Visual preview: three zones, labels match settings.
        Row(Modifier.fillMaxWidth().height(64.dp)) {
            listOf(
                "Left" to if (eink) "Previous" else settings.tapLeft.name,
                "Centre" to if (eink) "Bars" else settings.tapCentre.name,
                "Right" to if (eink) "Next" else settings.tapRight.name,
            ).forEachIndexed { index, (zone, action) ->
                Column(
                    Modifier.weight(
                        if (eink) listOf(0.25f, 0.3f, 0.45f)[index]
                        else 1f).fillMaxHeight()
                        .border(1.dp, trackColor)
                        .background(panelColor)
                        .padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(zone, style = MaterialTheme.typography.labelLarge, color = textColor)
                    Text(action.lowercase().replaceFirstChar { it.uppercase() },
                        style = MaterialTheme.typography.bodySmall, color = mutedColor)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        fun nextAction(a: TapAction): TapAction = when (a) {
            TapAction.BACK -> TapAction.FORWARD
            TapAction.FORWARD -> TapAction.BARS
            TapAction.BARS -> TapAction.OFF
            TapAction.OFF -> TapAction.BACK
        }
        fun actionLabel(a: TapAction): String = when (a) {
            TapAction.BACK -> "Previous page"
            TapAction.FORWARD -> "Next page"
            TapAction.BARS -> "Show or hide bars"
            TapAction.OFF -> "Nothing"
        }
        if (!eink) listOf(
            Triple("Left tap", settings.tapLeft) { a: TapAction ->
                onChange(settings.copy(tapLeft = a)) },
            Triple("Centre tap", settings.tapCentre) { a: TapAction ->
                onChange(settings.copy(tapCentre = a)) },
            Triple("Right tap", settings.tapRight) { a: TapAction ->
                onChange(settings.copy(tapRight = a)) },
        ).forEach { (label, action, apply) ->
            Row(
                Modifier.fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .background(
                        panelColor,
                        RoundedCornerShape(if (eink) 0.dp else 12.dp))
                    .border(
                        1.dp, trackColor,
                        RoundedCornerShape(if (eink) 0.dp else 12.dp))
                    .heightIn(min = 56.dp)
                    .clickable(role = Role.Button) { apply(nextAction(action)) }
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(label, style = MaterialTheme.typography.bodyLarge,
                    color = textColor, modifier = Modifier.weight(1f))
                Text(actionLabel(action),
                    style = MaterialTheme.typography.bodyLarge, color = accentColor)
            }
        }
        if (!eink) {
            SwitchLine(
                "Large next-page zone (for e-ink)", settings.einkZones,
                textColor, accentColor, panelColor, mutedColor, eink,
            ) { onChange(settings.copy(einkZones = it)) }
        }

        Spacer(Modifier.height(16.dp))
        SheetGroup("Page", textColor)
        if (!eink) {
        Text("Page background", style = MaterialTheme.typography.bodyLarge, color = textColor)
        Spacer(Modifier.height(8.dp))
        SegmentedChoice(
            labels = listOf("Theme", "Paper", "Cream"),
            selectedIndex = listOf(PageBackground.THEME, PageBackground.PAPER, PageBackground.CREAM).indexOf(settings.background),
            onSelect = { index ->
                onChange(settings.copy(background = listOf(PageBackground.THEME, PageBackground.PAPER, PageBackground.CREAM)[index]))
            },
            containerColor = bgColor, selectedColor = accentColor,
            selectedTextColor = bgColor, textColor = mutedColor,
            borderColor = trackColor,
        )
        Spacer(Modifier.height(8.dp))
        SegmentedChoice(
            labels = listOf("Sand", "Slate", "Black"),
            selectedIndex = listOf(PageBackground.SAND, PageBackground.SLATE, PageBackground.BLACK).indexOf(settings.background),
            onSelect = { index ->
                onChange(settings.copy(background = listOf(PageBackground.SAND, PageBackground.SLATE, PageBackground.BLACK)[index]))
            },
            containerColor = bgColor, selectedColor = accentColor,
            selectedTextColor = bgColor, textColor = mutedColor,
            borderColor = trackColor,
        )
        }
        Spacer(Modifier.height(8.dp))
        Text("Pages side by side", style = MaterialTheme.typography.bodyLarge, color = textColor)
        Spacer(Modifier.height(8.dp))
        SegmentedChoice(
            labels = listOf("Auto", "One page", "Two pages"),
            selectedIndex = listOf(
                PageColumns.AUTO, PageColumns.ONE, PageColumns.TWO,
            ).indexOf(settings.columns),
            onSelect = { index ->
                onChange(settings.copy(columns = listOf(
                    PageColumns.AUTO, PageColumns.ONE,
                    PageColumns.TWO)[index]))
            },
            containerColor = bgColor, selectedColor = accentColor,
            selectedTextColor = bgColor, textColor = mutedColor,
            borderColor = trackColor,
        )
        Text(
            "Two pages works best on a tablet in landscape.",
            style = MaterialTheme.typography.bodyMedium, color = mutedColor,
        )

        SwitchLine(
            "Reading ruler", settings.ruler,
            textColor, accentColor, panelColor, mutedColor, eink,
        ) { onChange(settings.copy(ruler = it)) }
        if (settings.ruler) {
            Text(
                "Drag the band down the page to follow the line.",
                style = MaterialTheme.typography.bodyMedium, color = mutedColor,
            )
        }

        SettingSlider(
            label = "Turn pages for me",
            valueText = if (settings.autoTurnSeconds == 0) "Off"
                else "every ${settings.autoTurnSeconds} seconds",
            value = settings.autoTurnSeconds.toFloat(), range = 0f..60f,
            textColor = textColor, mutedColor = mutedColor,
            accentColor = accentColor, trackColor = trackColor,
        ) {
            val seconds = it.toInt()
            onChange(settings.copy(
                autoTurnSeconds = if (seconds < 5) 0 else seconds))
        }
        Text(
            if (eink) {
                "It pauses while the bars are open."
            } else {
                "It pauses while the bars are open. " +
                    "In scroll mode it scrolls for you."
            },
            style = MaterialTheme.typography.bodyMedium, color = mutedColor,
        )

        if (!eink) {
            SwitchLine(
                "Warm filter on a schedule", settings.warmSchedule,
                textColor, accentColor, panelColor, mutedColor, eink,
            ) { onChange(settings.copy(warmSchedule = it)) }
            if (settings.warmSchedule) {
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 56.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Warm from", style = MaterialTheme.typography.bodyLarge,
                        color = textColor, modifier = Modifier.weight(1f))
                    Spacer(Modifier.width(8.dp))
                    HouseTextButton(
                        onClick = { onChange(settings.copy(
                            warmStartHour = (settings.warmStartHour + 23) % 24)) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) { Text("− 1 h", color = accentColor) }
                    Text("%02d:00".format(settings.warmStartHour), color = textColor,
                        modifier = Modifier.padding(horizontal = 8.dp))
                    HouseTextButton(
                        onClick = { onChange(settings.copy(
                            warmStartHour = (settings.warmStartHour + 1) % 24)) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) { Text("+ 1 h", color = accentColor) }
                }
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 56.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Warm until", style = MaterialTheme.typography.bodyLarge,
                        color = textColor, modifier = Modifier.weight(1f))
                    Spacer(Modifier.width(8.dp))
                    HouseTextButton(
                        onClick = { onChange(settings.copy(
                            warmEndHour = (settings.warmEndHour + 23) % 24)) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) { Text("− 1 h", color = accentColor) }
                    Text("%02d:00".format(settings.warmEndHour), color = textColor,
                        modifier = Modifier.padding(horizontal = 8.dp))
                    HouseTextButton(
                        onClick = { onChange(settings.copy(
                            warmEndHour = (settings.warmEndHour + 1) % 24)) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) { Text("+ 1 h", color = accentColor) }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun SheetGroup(title: String, textColor: Color) {
    Spacer(Modifier.height(24.dp))
    Text(title, style = MaterialTheme.typography.titleMedium, color = textColor)
    Spacer(Modifier.height(8.dp))
}

@Composable
private fun SettingSlider(
    label: String, valueText: String, value: Float, range: ClosedFloatingPointRange<Float>,
    textColor: Color, mutedColor: Color, accentColor: Color, trackColor: Color,
    onValue: (Float) -> Unit,
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = textColor,
            modifier = Modifier.weight(1f))
        Text(valueText, style = MaterialTheme.typography.bodyMedium, color = mutedColor)
    }
    // Explicit colours. Default slider tracks were lavender in e-ink.
    val sliderContext = LocalContext.current
    Slider(
        value = value, onValueChange = onValue, valueRange = range,
        // E-ink: fixed steps, so a drag redraws a few times,
        // not on every pixel.
        steps = if (LocalEink.current) 19 else 0,
        onValueChangeFinished = {
            // Drag ended: write the coalesced setting now.
            (sliderContext.applicationContext as? ZayiApp)
                ?.settings?.flush()
        },
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        colors = SliderDefaults.colors(
            // One copper part: the active track. Thumb is text colour.
            thumbColor = textColor,
            activeTrackColor = accentColor,
            inactiveTrackColor = trackColor,
            activeTickColor = Color.Transparent,
            inactiveTickColor = Color.Transparent,
        ),
    )
}

@Composable
private fun SwitchLine(
    label: String, checked: Boolean, textColor: Color, accentColor: Color,
    panelColor: Color, mutedColor: Color, eink: Boolean = false,
    onChange: (Boolean) -> Unit,
) {
    // The whole row toggles, not just the switch.
    Row(
        // E-ink rows are taller: the On/Off box is 52dp, so
        // a 56dp row left only 4dp between stacked boxes.
        Modifier.fillMaxWidth()
            .heightIn(min = if (eink) 64.dp else 56.dp)
            .toggleable(value = checked, role = Role.Switch) { onChange(it) },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = textColor,
            modifier = Modifier.weight(1f))
        Spacer(Modifier.width(8.dp))
        if (eink) {
            // No switch animation on e-ink: a plain On / Off button.
            Box(
                Modifier.heightIn(min = 52.dp)
                    .border(2.dp, textColor, RoundedCornerShape(0.dp))
                    .background(
                        if (checked) textColor else panelColor,
                        RoundedCornerShape(0.dp))
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    if (checked) "On" else "Off",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (checked) panelColor else textColor,
                )
            }
        } else {
            Switch(
                // The row handles the tap; the switch shows state.
                checked = checked, onCheckedChange = null,
                colors = SwitchDefaults.colors(
                    // One copper part: the thumb. Track stays neutral.
                    checkedThumbColor = accentColor,
                    checkedTrackColor = mutedColor.copy(alpha = 0.35f),
                    checkedBorderColor = mutedColor,
                    uncheckedThumbColor = mutedColor,
                    uncheckedTrackColor = panelColor,
                    uncheckedBorderColor = mutedColor,
                ),
            )
        }
    }
}
