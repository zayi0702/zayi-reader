package id.zayi.reader.ui.reader

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import androidx.fragment.app.FragmentContainerView
import id.zayi.reader.ZayiApp
import id.zayi.reader.data.ReaderSettings
import id.zayi.reader.reader.OpenedBook
import id.zayi.reader.reader.ReaderPosition
import id.zayi.reader.reader.ReadiumGateway
import id.zayi.reader.ui.ReaderTheme
import id.zayi.reader.ui.common.ErrorState
import id.zayi.reader.ui.common.LoadingState
import id.zayi.reader.ui.common.ThinProgressBar
import id.zayi.reader.ui.common.formatChapterLabel
import id.zayi.reader.ui.common.formatPercent
import id.zayi.reader.ui.readerColors
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Reader. Readium EPUB navigator in a fragment, Compose chrome around it.
 *
 * Tap zones: left 1/4 back, right 3/4 forward, top and bottom 1/8 show or
 * hide chrome. Volume keys turn pages. Progress saves locally on every page
 * turn, then queues for the server. A chapter jump from the drawer is an
 * explicit write, the only kind that may rewind.
 * No TTS button in V1. Read-aloud is V2 (see reader/ReadAloud.kt).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderScreen(bookId: Long, onBack: () -> Unit) {
    val context = LocalContext.current
    val app = context.applicationContext as ZayiApp
    val activity = context as FragmentActivity
    val scope = rememberCoroutineScope()
    val settings by app.settings.state.collectAsState()
    val readerSettings = settings.reader
    val colors = readerColors(readerSettings.theme)
    val eink = readerSettings.theme == ReaderTheme.EINK

    var book by remember(bookId) { mutableStateOf<OpenedBook?>(null) }
    var fragment by remember(bookId) { mutableStateOf<Fragment?>(null) }
    var error by remember(bookId) { mutableStateOf<String?>(null) }
    var status by remember { mutableStateOf("Preparing book") }
    var downloadProgress by remember { mutableFloatStateOf(0f) }
    var chrome by remember { mutableStateOf(true) }
    var showTextSheet by remember { mutableStateOf(false) }
    var position by remember(bookId) { mutableStateOf<ReaderPosition?>(null) }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    var pageTurns by remember { mutableIntStateOf(0) }
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val chapterListState = rememberLazyListState()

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

    fun turn(forward: Boolean) {
        val frag = fragment ?: return
        if (forward) ReadiumGateway.goForward(frag, animated = !eink)
        else ReadiumGateway.goBackward(frag, animated = !eink)
        pageTurns++
        // E-ink full refresh every 5-6 turns is a device setting on B6;
        // the flash is expected. Nothing to force from the app in V1-basic.
    }

    suspend fun openBook() {
        error = null
        try {
            status = "Preparing book"
            var file = app.repository.downloadedFile(bookId)
            if (file == null) {
                status = "Downloading book"
                file = app.repository.download(bookId) { done, total ->
                    if (total > 0) downloadProgress = done.toFloat() / total.toFloat()
                }
            }
            status = "Opening book"
            // Server progress merges first, so a second device resumes here.
            runCatching { app.repository.mergeServerProgress() }
            val local = app.repository.localProgress(bookId)
            val opened = ReadiumGateway.open(context, file)
            book = opened
            val nav = ReadiumGateway.createNavigator(
                book = opened,
                settings = readerSettings,
                initialLocatorJson = local?.locatorJson,
                initialChapter = local?.chapterIndex ?: 0,
                initialPosition = local?.positionInChapter ?: 0.0,
            ) { x, y, _, _ ->
                val w = containerSize.width.toFloat()
                val h = containerSize.height.toFloat()
                when {
                    w <= 0f || h <= 0f -> false
                    y < h / 8f || y > h * 7f / 8f -> { chrome = !chrome; true }
                    x < w / 4f -> { turn(false); true }
                    else -> { turn(true); true }
                }
            }
            fragment = nav
            // The fragment transaction runs in the AndroidView factory below,
            // after the container view exists. Committing here can race the
            // first composition and fail with "No view found for id".
        } catch (e: Exception) {
            error = e.message ?: "Could not open this book."
        }
    }

    LaunchedEffect(bookId) { openBook() }

    // Save progress on every locator change, throttled inside one chapter.
    LaunchedEffect(fragment, book) {
        val frag = fragment ?: return@LaunchedEffect
        val opened = book ?: return@LaunchedEffect
        val flow = ReadiumGateway.locatorFlow(frag) ?: return@LaunchedEffect
        var lastSavedChapter = -1L
        var lastSavedPercent = -1.0
        var lastSavedAt = 0L
        flow.collect { locator ->
            val pos = ReadiumGateway.positionOf(opened, locator)
            position = pos
            val now = System.currentTimeMillis()
            val chapterChanged = pos.chapterIndex != lastSavedChapter
            val moved = abs(pos.percent - lastSavedPercent) > 0.0005
            if (chapterChanged || (moved && now - lastSavedAt > 2000)) {
                lastSavedChapter = pos.chapterIndex
                lastSavedPercent = pos.percent
                lastSavedAt = now
                app.repository.saveProgress(
                    bookId, pos.chapterIndex, pos.positionInChapter,
                    pos.percent, pos.locatorJson, explicit = false,
                )
            }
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
            fragment?.let { frag ->
                runCatching {
                    activity.supportFragmentManager.beginTransaction()
                        .remove(frag).commitNowAllowingStateLoss()
                }
            }
            book?.close()
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = drawerState.isOpen,
        // E-ink: no grey scrim wash over the page.
        scrimColor = if (eink) Color.Transparent
            else MaterialTheme.colorScheme.scrim.copy(alpha = 0.32f),
        drawerContent = {
            ModalDrawerSheet(
                modifier = Modifier.width(320.dp),
                drawerContainerColor = colors.panel,
                drawerContentColor = colors.text,
                drawerShape = androidx.compose.foundation.shape.RoundedCornerShape(
                    if (eink) 0.dp else 12.dp),
            ) {
                Text(
                    book?.title ?: "Chapters",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.text,
                    modifier = Modifier.padding(16.dp),
                    maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
                LazyColumn(Modifier.fillMaxHeight(), state = chapterListState) {
                    items(book?.chapters ?: emptyList(), key = { it.index }) { chapter ->
                        val current = position?.chapterIndex == chapter.index.toLong()
                        Row(
                            Modifier.fillMaxWidth()
                                .background(
                                    when {
                                        current && eink -> Color.Black
                                        current -> colors.line
                                        else -> Color.Transparent
                                    })
                                .clickable {
                                    val frag = fragment
                                    val opened = book
                                    if (frag != null && opened != null) {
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
                                            drawerState.close()
                                        }
                                    }
                                }
                                .heightIn(min = if (eink) 56.dp else 48.dp)
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (current) {
                                Box(
                                    Modifier.width(4.dp).heightIn(min = 32.dp)
                                        .background(
                                            if (eink) Color.White else colors.accent))
                                Spacer(Modifier.width(12.dp))
                            }
                            Text(
                                chapter.title,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontWeight = if (current) FontWeight.Bold
                                        else FontWeight.Normal),
                                color = when {
                                    current && eink -> Color.White
                                    current -> colors.accent
                                    else -> colors.text
                                },
                                maxLines = 2, overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            if (current) {
                                Text(
                                    "Reading",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (eink) Color.White else colors.accent,
                                )
                            }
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
                error != null -> ErrorState(error!!) { scope.launch { openBook() } }
                book == null -> Column(
                    Modifier.fillMaxSize().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    LoadingState(status)
                    if (status == "Downloading book") {
                        ThinProgressBar(
                            fraction = downloadProgress,
                            color = colors.accent,
                            trackColor = if (eink) Color(0xFFE8E8E8) else colors.line,
                        )
                        Spacer(Modifier.height(8.dp))
                        Text("${(downloadProgress * 100).toInt()}%",
                            color = colors.muted,
                            style = MaterialTheme.typography.bodyMedium)
                    }
                }
                else -> AndroidView(
                    factory = { ctx ->
                        FragmentContainerView(ctx).apply {
                            id = containerId
                            post {
                                val nav = fragment
                                if (nav != null && !nav.isAdded) {
                                    activity.supportFragmentManager.beginTransaction()
                                        .replace(containerId, nav, "reader-$bookId")
                                        .commitNowAllowingStateLoss()
                                }
                            }
                        }
                    },
                    // Top and bottom bands are always reserved, chrome or
                    // not. Pagination stays stable and the last line can
                    // never hide under the footer bar (defect 3).
                    modifier = Modifier.fillMaxSize()
                        .padding(top = 56.dp, bottom = 56.dp),
                )
            }

            if (chrome && book != null) {
                // Top chrome: back, title, chapters, text settings.
                Row(
                    Modifier.align(Alignment.TopCenter).fillMaxWidth().height(56.dp)
                        .background(colors.panel).padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to book details", tint = colors.text)
                    }
                    Text(
                        book?.title ?: "", color = colors.text,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = { scope.launch { drawerState.open() } }) {
                        Icon(Icons.AutoMirrored.Filled.List,
                            contentDescription = "Chapter list", tint = colors.text)
                    }
                    IconButton(onClick = { showTextSheet = true }) {
                        Icon(Icons.Filled.TextFields,
                            contentDescription = "Text settings", tint = colors.text)
                    }
                }
                // Bottom chrome: thin progress bar plus chapter position.
                Column(
                    Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(56.dp)
                        .background(colors.panel).padding(horizontal = 16.dp, vertical = 8.dp),
                ) {
                    ThinProgressBar(
                        fraction = (position?.percent ?: 0.0).toFloat(),
                        color = colors.accent,
                        trackColor = if (eink) Color(0xFFE8E8E8) else colors.line,
                    )
                    Spacer(Modifier.height(6.dp))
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
                }
            }
        }
    }

    if (showTextSheet) {
        ModalBottomSheet(
            onDismissRequest = { showTextSheet = false },
            // Open fully. The half-open sheet hid the toggles below the
            // fold with no clear scroll cue (defect 7).
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = colors.panel, contentColor = colors.text,
            scrimColor = if (eink) Color.Transparent
                else MaterialTheme.colorScheme.scrim.copy(alpha = 0.32f),
            shape = androidx.compose.foundation.shape.RoundedCornerShape(
                topStart = if (eink) 0.dp else 12.dp,
                topEnd = if (eink) 0.dp else 12.dp),
        ) {
            TextSettingsSheet(
                settings = readerSettings,
                textColor = colors.text, mutedColor = colors.muted,
                accentColor = colors.accent, panelColor = colors.panel,
                trackColor = if (eink) Color(0xFFE8E8E8) else colors.line,
                onChange = { next ->
                    app.settings.update { it.copy(reader = next) }
                    fragment?.let { ReadiumGateway.submitPreferences(it, next) }
                },
            )
        }
    }
}

@Composable
private fun TextSettingsSheet(
    settings: ReaderSettings,
    textColor: Color, mutedColor: Color, accentColor: Color,
    panelColor: Color, trackColor: Color,
    onChange: (ReaderSettings) -> Unit,
) {
    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 8.dp),
    ) {
        Text("Text settings", style = MaterialTheme.typography.titleLarge, color = textColor)
        Spacer(Modifier.height(16.dp))

        Text("Theme", style = MaterialTheme.typography.bodyLarge, color = textColor)
        Row(Modifier.fillMaxWidth()) {
            listOf(
                ReaderTheme.LIGHT to "Light", ReaderTheme.SEPIA to "Sepia",
                ReaderTheme.DARK to "Dark", ReaderTheme.EINK to "E-ink",
            ).forEach { (theme, label) ->
                TextButton(
                    onClick = { onChange(settings.copy(theme = theme)) },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) {
                    Text(
                        if (settings.theme == theme) "● $label" else label,
                        color = if (settings.theme == theme) accentColor else mutedColor,
                    )
                }
            }
        }

        SettingSlider(
            label = "Font size", valueText = "${(settings.fontScale * 16).toInt()} px",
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

        SettingSlider(
            label = "Margins", valueText = "%.1f".format(settings.pageMargins),
            value = settings.pageMargins.toFloat(), range = 0.5f..2.0f,
            textColor = textColor, mutedColor = mutedColor,
            accentColor = accentColor, trackColor = trackColor,
        ) { onChange(settings.copy(pageMargins = it.toDouble())) }

        SwitchLine("Serif font", settings.serif, textColor, accentColor, panelColor, mutedColor) {
            onChange(settings.copy(serif = it))
        }
        SwitchLine("Scroll instead of pages", settings.scroll, textColor, accentColor, panelColor, mutedColor) {
            onChange(settings.copy(scroll = it))
        }
        SwitchLine("Volume keys turn pages", settings.volumeKeys, textColor, accentColor, panelColor, mutedColor) {
            onChange(settings.copy(volumeKeys = it))
        }
        Spacer(Modifier.height(24.dp))
    }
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
    Slider(
        value = value, onValueChange = onValue, valueRange = range,
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        colors = SliderDefaults.colors(
            thumbColor = accentColor,
            activeTrackColor = accentColor,
            inactiveTrackColor = trackColor,
            activeTickColor = accentColor,
            inactiveTickColor = mutedColor,
        ),
    )
}

@Composable
private fun SwitchLine(
    label: String, checked: Boolean, textColor: Color, accentColor: Color,
    panelColor: Color, mutedColor: Color, onChange: (Boolean) -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = textColor,
            modifier = Modifier.weight(1f))
        Switch(
            checked = checked, onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = panelColor,
                checkedTrackColor = accentColor,
                checkedBorderColor = accentColor,
                uncheckedThumbColor = mutedColor,
                uncheckedTrackColor = panelColor,
                uncheckedBorderColor = mutedColor,
            ),
        )
    }
}
