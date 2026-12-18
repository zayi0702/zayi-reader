package id.zayi.reader

import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import kotlinx.coroutines.launch
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.zIndex
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import id.zayi.reader.data.AutoTheme
import id.zayi.reader.data.FontStore
import id.zayi.reader.data.isEinkDevice
import id.zayi.reader.data.isDaytime
import id.zayi.reader.data.sync.UPDATE_CHECK_INTERVAL_MS
import id.zayi.reader.data.sync.updateBadgeVersion
import id.zayi.reader.data.sync.updateCheckDue
import id.zayi.reader.ui.AppTheme
import id.zayi.reader.ui.LocalEink
import id.zayi.reader.ui.ReaderTheme
import id.zayi.reader.ui.ZayiTheme
import id.zayi.reader.ui.browse.BrowseScreen
import id.zayi.reader.ui.browse.BrowseState
import id.zayi.reader.ui.detail.DetailScreen
import id.zayi.reader.ui.home.HomeScreen
import id.zayi.reader.ui.home.HomeState
import id.zayi.reader.ui.library.LibraryScreen
import id.zayi.reader.ui.library.LibraryState
import id.zayi.reader.ui.login.LoginScreen
import id.zayi.reader.reader.ReadiumGateway
import id.zayi.reader.ui.reader.ReaderScreen
import id.zayi.reader.ui.reader.VolumeKeyBus
import id.zayi.reader.ui.settings.SettingsScreen
import id.zayi.reader.ui.settings.SettingsState
import id.zayi.reader.ui.common.ContinueFloatingButton
import id.zayi.reader.ui.common.HouseAlertDialog
import id.zayi.reader.ui.common.HouseTextButton
import id.zayi.reader.ui.common.continueButtonVisible

/**
 * One activity. Manual navigation state: four tabs, plus detail and reader
 * pushed on top. Bottom bar on phones, navigation rail at 600dp and up
 * (tablet), same screens. Reader needs FragmentActivity for Readium.
 */
class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // First frame on an e-ink reader is white, never a black flash.
        if (isEinkDevice()) {
            window.setBackgroundDrawable(
                android.graphics.drawable.ColorDrawable(
                    android.graphics.Color.WHITE))
        }
        setContent { ZayiRoot() }
    }

    override fun onPause() {
        super.onPause()
        // Coalesced settings writes land before the app sleeps.
        (application as? ZayiApp)?.settings?.flush()
    }

    // Volume keys turn pages. The override itself is the
    // documented Activity hook; lint flags the super call.
    @android.annotation.SuppressLint("RestrictedApi")
    override fun dispatchKeyEvent(event: KeyEvent): Boolean =
        VolumeKeyBus.onKey(event) || super.dispatchKeyEvent(event)
}

private enum class Tab(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Filled.Home),
    BROWSE("Browse", Icons.Filled.Search),
    LIBRARY("Library", Icons.AutoMirrored.Filled.MenuBook),
    SETTINGS("Settings", Icons.Filled.Settings),
}

/** Tab icon. Settings gets a plain red dot when an update waits. */
@Composable
private fun TabIcon(
    entry: Tab, showUpdateDot: Boolean,
    tint: Color = Color.Unspecified,
    badgeColor: Color = MaterialTheme.colorScheme.error,
) {
    BadgedBox(
        badge = {
            if (showUpdateDot) {
                Badge(containerColor = badgeColor)
            }
        },
    ) {
        Icon(
            entry.icon,
            contentDescription = if (showUpdateDot) {
                "${entry.label}, update available"
            } else entry.label,
            tint = tint,
        )
    }
}

/**
 * E-ink tab bar. Material's bar animates its indicator pill
 * between tabs. This bar changes in one frame: the picked tab
 * is solid black with white words, the rest plain. Rows are
 * 64dp, targets are the whole tab.
 */
@Composable
private fun EinkTabBar(
    tab: Tab, showUpdateDot: Boolean, onTabClick: (Tab) -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().height(64.dp)
            .background(MaterialTheme.colorScheme.surface)
            .border(2.dp, MaterialTheme.colorScheme.outline),
    ) {
        Tab.entries.forEach { entry ->
            val selected = tab == entry
            Column(
                Modifier.weight(1f).height(64.dp)
                    .background(
                        if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else MaterialTheme.colorScheme.surface)
                    .selectable(selected = selected, role = Role.Tab) {
                        onTabClick(entry)
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement =
                    androidx.compose.foundation.layout.Arrangement.Center,
            ) {
                TabIcon(
                    entry,
                    showUpdateDot = entry == Tab.SETTINGS && showUpdateDot,
                    tint = if (selected) {
                        MaterialTheme.colorScheme.onPrimary
                    } else MaterialTheme.colorScheme.onSurface,
                    badgeColor = if (selected) {
                        MaterialTheme.colorScheme.onPrimary
                    } else MaterialTheme.colorScheme.error,
                )
                Text(
                    entry.label,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (selected) FontWeight.Bold
                            else FontWeight.Medium),
                    color = if (selected) {
                        MaterialTheme.colorScheme.onPrimary
                    } else MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

/** E-ink navigation rail for wide screens. Same rules as the bar. */
@Composable
private fun EinkTabRail(
    tab: Tab, showUpdateDot: Boolean, onTabClick: (Tab) -> Unit,
) {
    Column(
        Modifier.width(88.dp)
            .background(MaterialTheme.colorScheme.surface)
            .border(2.dp, MaterialTheme.colorScheme.outline),
    ) {
        Tab.entries.forEach { entry ->
            val selected = tab == entry
            Column(
                Modifier.width(88.dp).height(72.dp)
                    .background(
                        if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else MaterialTheme.colorScheme.surface)
                    .selectable(selected = selected, role = Role.Tab) {
                        onTabClick(entry)
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement =
                    androidx.compose.foundation.layout.Arrangement.Center,
            ) {
                TabIcon(
                    entry,
                    showUpdateDot = entry == Tab.SETTINGS && showUpdateDot,
                    tint = if (selected) {
                        MaterialTheme.colorScheme.onPrimary
                    } else MaterialTheme.colorScheme.onSurface,
                    badgeColor = if (selected) {
                        MaterialTheme.colorScheme.onPrimary
                    } else MaterialTheme.colorScheme.error,
                )
                Text(
                    entry.label,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (selected) FontWeight.Bold
                            else FontWeight.Medium),
                    color = if (selected) {
                        MaterialTheme.colorScheme.onPrimary
                    } else MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

sealed interface Destination {
    data object Tabs : Destination
    data class Detail(val bookId: Long) : Destination
    /** [fromDetail] true: Back returns to details. False: Back to the tabs. */
    data class Reader(val bookId: Long, val fromDetail: Boolean = true) : Destination
}

/** Plain saved form of a destination, for rememberSaveable. */
fun encodeDestination(destination: Destination): String = when (destination) {
    Destination.Tabs -> "tabs"
    is Destination.Detail -> "detail:${destination.bookId}"
    is Destination.Reader ->
        "reader:${destination.bookId}:${if (destination.fromDetail) 1 else 0}"
}

fun decodeDestination(text: String): Destination {
    val parts = text.split(":")
    val id = parts.getOrNull(1)?.toLongOrNull()
    return when {
        parts.firstOrNull() == "detail" && id != null ->
            Destination.Detail(id)
        parts.firstOrNull() == "reader" && id != null ->
            Destination.Reader(id, parts.getOrNull(2) == "1")
        else -> Destination.Tabs
    }
}

private val TabSaver = Saver<Tab, String>(
    save = { it.name },
    restore = { name ->
        runCatching { Tab.valueOf(name) }.getOrDefault(Tab.HOME)
    },
)

private val DestinationSaver = Saver<Destination, String>(
    save = { encodeDestination(it) },
    restore = { decodeDestination(it) },
)

private val DetailStackSaver = listSaver<List<Long>, Long>(
    save = { it },
    restore = { it },
)

@Composable
private fun ZayiRoot() {
    val context = LocalContext.current
    val app = context.applicationContext as ZayiApp
    val settings by app.settings.state.collectAsState()
    var loggedIn by remember { mutableStateOf(app.secrets.isLoggedIn) }
    var tab by rememberSaveable(stateSaver = TabSaver) {
        mutableStateOf(Tab.HOME)
    }
    // Held here so Detail -> Back keeps the search (defect 8).
    val browseState = remember { BrowseState() }
    val homeState = remember { HomeState() }
    val libraryState = remember { LibraryState() }
    val settingsState = remember { SettingsState() }
    // Navigation survives rotation and process death: the
    // destination is saved as one plain string.
    var destination by rememberSaveable(stateSaver = DestinationSaver) {
        mutableStateOf<Destination>(Destination.Tabs)
    }
    // The book read last, for the floating continue button.
    // Progress writes move this at once, on every page turn.
    val latestRead by app.repository.latestReadFlow
        .collectAsState(initial = null)
    // Detail page stack: a volume tap pushes, Back returns to the
    // first book page instead of losing it to the tabs.
    var detailStack by rememberSaveable(stateSaver = DetailStackSaver) {
        mutableStateOf<List<Long>>(emptyList())
    }
    // A saved newer version lights the Settings dot at once.
    // Once this app is that version, the dot is gone.
    val availableUpdateVersion = updateBadgeVersion(
        settings.availableUpdateVersion, BuildConfig.VERSION_NAME)

    // Server progress merges once on sign-in, so the
    // floating button names the book read last on any
    // device, not only this one. A slow network never
    // holds the screen: the saved place on this device
    // shows first and this folds in when it lands.
    LaunchedEffect(loggedIn) {
        if (!loggedIn) return@LaunchedEffect
        runCatching {
            kotlinx.coroutines.withTimeoutOrNull(4000) {
                app.repository.mergeServerProgress()
            }
        }
    }

    // Warm Browse cache behind Home, so first Browse tap
    // shows saved books at once, not a loading screen.
    LaunchedEffect(loggedIn) {
        if (!loggedIn) return@LaunchedEffect
        runCatching { app.repository.prefetchBrowse() }
    }

    // Pre-warm the book read last, in the background: merge
    // staged chapters, download it once when it is not on
    // the device, stage new chapters, and build the patched
    // copy the reader opens. The floating button tap then
    // opens the local copy at once, with no network wait.
    // Never while that book is open in the reader.
    val inReader = destination is Destination.Reader
    LaunchedEffect(loggedIn, latestRead?.bookId, inReader) {
        val latest = latestRead ?: return@LaunchedEffect
        if (!loggedIn || inReader) return@LaunchedEffect
        app.repository.prewarmBook(latest.bookId)
        val file = app.repository.downloadedFile(latest.bookId)
        if (file != null) {
            val fontFile = FontStore.fontFile(
                context, settings.reader.customFontFile)
            kotlinx.coroutines.withContext(
                kotlinx.coroutines.Dispatchers.IO) {
                runCatching {
                    ReadiumGateway.ensureReadable(file, fontFile)
                }
            }
        }
    }

    // Quiet update check on launch when due, then every six
    // hours while the app stays open. No dialog and no nag:
    // a found update only lights the red dot on Settings.
    // The manual check and install stay in Settings.
    LaunchedEffect(loggedIn) {
        if (!loggedIn) return@LaunchedEffect
        // Drop a stale saved version after an update, even
        // before the next network check is due.
        val saved = app.settings.state.value.availableUpdateVersion
        if (saved.isNotBlank() &&
            updateBadgeVersion(saved, BuildConfig.VERSION_NAME) == null
        ) {
            app.settings.update { it.copy(availableUpdateVersion = "") }
        }
        var nextCheckAtMs = app.settings.state.value.lastUpdateCheckMs
            .takeIf { it > 0L }
            ?.plus(UPDATE_CHECK_INTERVAL_MS)
            ?: 0L
        while (true) {
            val waitMs = nextCheckAtMs - System.currentTimeMillis()
            if (waitMs > 0L) kotlinx.coroutines.delay(waitMs)
            val current = app.settings.state.value
            if (!updateCheckDue(
                    current.lastUpdateCheckMs,
                    System.currentTimeMillis(),
                ) && nextCheckAtMs > System.currentTimeMillis()
            ) {
                continue
            }
            try {
                val found = app.updateChecker.check(current.updatesRepo, app.secrets.serverUrl)
                val checkedAtMs = System.currentTimeMillis()
                app.settings.update {
                    it.copy(
                        lastUpdateCheckMs = checkedAtMs,
                        availableUpdateVersion = found?.version ?: "",
                    )
                }
                nextCheckAtMs = checkedAtMs + UPDATE_CHECK_INTERVAL_MS
            } catch (e: Exception) {
                // Keep any dot already shown. Try again in
                // half an hour, still without a message.
                nextCheckAtMs = System.currentTimeMillis() +
                    30L * 60L * 1000L
            }
        }
    }

    // Auto day/night theme. Schedule mode re-checks every minute.
    // E-ink always wins; auto never turns e-ink off.
    val systemDark = isSystemInDarkTheme()
    var nowHour by remember {
        mutableStateOf(java.util.Calendar.getInstance()
            .get(java.util.Calendar.HOUR_OF_DAY))
    }
    LaunchedEffect(settings.autoTheme, settings.appTheme) {
        // E-ink always wins over auto, so the minute clock
        // would only wake the panel for nothing there.
        while (settings.autoTheme == AutoTheme.SCHEDULE &&
            settings.appTheme != AppTheme.EINK) {
            nowHour = java.util.Calendar.getInstance()
                .get(java.util.Calendar.HOUR_OF_DAY)
            kotlinx.coroutines.delay(60_000)
        }
    }
    val autoDay: Boolean? = when {
        settings.appTheme == AppTheme.EINK -> null
        settings.autoTheme == AutoTheme.OFF -> null
        settings.autoTheme == AutoTheme.SYSTEM -> !systemDark
        else -> isDaytime(nowHour, settings.dayStartHour, settings.nightStartHour)
    }
    val effectiveAppTheme = when (autoDay) {
        null -> settings.appTheme
        true -> AppTheme.LIGHT
        false -> AppTheme.DARK
    }
    val autoReaderTheme = when (autoDay) {
        null -> null
        true -> ReaderTheme.LIGHT
        false -> ReaderTheme.DARK
    }

    val view = LocalView.current
    SideEffect {
        val window = (view.context as? android.app.Activity)?.window
        if (window != null) {
            val controller = WindowCompat.getInsetsController(window, view)
            val lightBars = effectiveAppTheme != AppTheme.DARK
            controller.isAppearanceLightStatusBars = lightBars
            controller.isAppearanceLightNavigationBars = lightBars
        }
    }

    val showContinueButton = continueButtonVisible(
        enabled = settings.showContinueButton,
        loggedIn = loggedIn,
        inReader = destination is Destination.Reader,
        hasLatestBook = latestRead != null,
    )

    ZayiTheme(effectiveAppTheme) {
      BoxWithConstraints(Modifier.fillMaxSize()) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            if (!loggedIn) {
                LoginScreen(onLoggedIn = { loggedIn = true })
                return@Surface
            }

            // Back from a tab goes Home first, never straight out.
            BackHandler(
                enabled = destination == Destination.Tabs &&
                    tab != Tab.HOME,
            ) { tab = Tab.HOME }
            BackHandler(enabled = destination != Destination.Tabs) {
                destination = when (val current = destination) {
                    is Destination.Reader ->
                        if (current.fromDetail) Destination.Detail(current.bookId)
                        else Destination.Tabs
                    is Destination.Detail -> {
                        val previous = detailStack.lastOrNull()
                        if (previous != null) {
                            detailStack = detailStack.dropLast(1)
                            Destination.Detail(previous)
                        } else Destination.Tabs
                    }
                    else -> Destination.Tabs
                }
            }

            // Sign in again, from an ended sign-in. The token clears
            // only on this tap. The saved address stays.
            val signInAgain: () -> Unit = {
                app.secrets.token = ""
                loggedIn = false
                destination = Destination.Tabs
                detailStack = emptyList()
                tab = Tab.HOME
            }

            val navScope = rememberCoroutineScope()
            val einkNav = LocalEink.current
            fun onTabClick(entry: Tab) {
                if (tab == entry) {
                    // Re-tap: back to the top of that tab.
                    // E-ink jumps in one frame; no smooth scroll.
                    navScope.launch {
                        if (einkNav) {
                            when (entry) {
                                Tab.HOME -> homeState.listState
                                    .scrollToItem(0)
                                Tab.BROWSE -> browseState.gridState
                                    .scrollToItem(0)
                                Tab.LIBRARY -> libraryState.listState
                                    .scrollToItem(0)
                                Tab.SETTINGS -> settingsState.scrollState
                                    .scrollTo(0)
                            }
                        } else {
                            when (entry) {
                                Tab.HOME -> homeState.listState
                                    .animateScrollToItem(0)
                                Tab.BROWSE -> browseState.gridState
                                    .animateScrollToItem(0)
                                Tab.LIBRARY -> libraryState.listState
                                    .animateScrollToItem(0)
                                Tab.SETTINGS -> settingsState.scrollState
                                    .animateScrollTo(0)
                            }
                        }
                    }
                } else {
                    tab = entry
                }
            }

            when (val current = destination) {
                is Destination.Reader -> ReaderScreen(
                    bookId = current.bookId,
                    autoReaderTheme = autoReaderTheme,
                    onBack = {
                        destination =
                            if (current.fromDetail) Destination.Detail(current.bookId)
                            else Destination.Tabs
                    },
                    onSignInAgain = signInAgain,
                )
                is Destination.Detail -> DetailScreen(
                    bookId = current.bookId,
                    onBack = {
                        val previous = detailStack.lastOrNull()
                        if (previous != null) {
                            detailStack = detailStack.dropLast(1)
                            destination = Destination.Detail(previous)
                        } else destination = Destination.Tabs
                    },
                    onRead = { destination = Destination.Reader(it) },
                    onOpenBook = {
                        detailStack = detailStack + current.bookId
                        destination = Destination.Detail(it)
                    },
                    onSignInAgain = signInAgain,
                    onSearchAuthor = { author ->
                        browseState.query = author
                        browseState.searchRequest++
                        detailStack = emptyList()
                        tab = Tab.BROWSE
                        destination = Destination.Tabs
                    },
                )
                Destination.Tabs -> {
                    BoxWithConstraints(Modifier.fillMaxSize()) {
                        val useRail = maxWidth >= 600.dp
                        Scaffold(
                            bottomBar = {
                                if (!useRail && LocalEink.current) {
                                    EinkTabBar(
                                        tab = tab,
                                        showUpdateDot =
                                            availableUpdateVersion != null,
                                        onTabClick = { onTabClick(it) },
                                    )
                                } else if (!useRail) {
                                    NavigationBar(
                                        containerColor = MaterialTheme.colorScheme.surface,
                                        contentColor = MaterialTheme.colorScheme.onSurface,
                                    ) {
                                        Tab.entries.forEach { entry ->
                                            NavigationBarItem(
                                                selected = tab == entry,
                                                onClick = { onTabClick(entry) },
                                                // Quiet raised indicator,
                                                // copper icon. Never lavender,
                                                // never a solid copper blob.
                                                colors = NavigationBarItemDefaults.colors(
                                                    selectedIconColor =
                                                        MaterialTheme.colorScheme.primary,
                                                    selectedTextColor =
                                                        MaterialTheme.colorScheme.onSurface,
                                                    indicatorColor =
                                                        MaterialTheme.colorScheme.surfaceVariant,
                                                    unselectedIconColor =
                                                        MaterialTheme.colorScheme.onSurfaceVariant,
                                                    unselectedTextColor =
                                                        MaterialTheme.colorScheme.onSurfaceVariant,
                                                ),
                                                icon = {
                                                    TabIcon(
                                                        entry,
                                                        showUpdateDot =
                                                            entry == Tab.SETTINGS &&
                                                                availableUpdateVersion != null,
                                                    )
                                                },
                                                label = {
                                                    Text(
                                                        entry.label,
                                                        style = MaterialTheme
                                                            .typography.labelMedium,
                                                        fontWeight = if (tab == entry) {
                                                            androidx.compose.ui.text
                                                                .font.FontWeight.SemiBold
                                                        } else {
                                                            androidx.compose.ui.text
                                                                .font.FontWeight.Medium
                                                        },
                                                    )
                                                },
                                            )
                                        }
                                    }
                                }
                            },
                        ) { padding ->
                            Row(Modifier.fillMaxSize().padding(padding)) {
                                if (useRail && LocalEink.current) {
                                    EinkTabRail(
                                        tab = tab,
                                        showUpdateDot =
                                            availableUpdateVersion != null,
                                        onTabClick = { onTabClick(it) },
                                    )
                                } else if (useRail) {
                                    NavigationRail(
                                        containerColor = MaterialTheme.colorScheme.surface,
                                        contentColor = MaterialTheme.colorScheme.onSurface,
                                    ) {
                                        Tab.entries.forEach { entry ->
                                            NavigationRailItem(
                                                selected = tab == entry,
                                                onClick = { onTabClick(entry) },
                                                colors = NavigationRailItemDefaults.colors(
                                                    selectedIconColor =
                                                        MaterialTheme.colorScheme.primary,
                                                    selectedTextColor =
                                                        MaterialTheme.colorScheme.onSurface,
                                                    indicatorColor =
                                                        MaterialTheme.colorScheme.surfaceVariant,
                                                    unselectedIconColor =
                                                        MaterialTheme.colorScheme.onSurfaceVariant,
                                                    unselectedTextColor =
                                                        MaterialTheme.colorScheme.onSurfaceVariant,
                                                ),
                                                icon = {
                                                    TabIcon(
                                                        entry,
                                                        showUpdateDot =
                                                            entry == Tab.SETTINGS &&
                                                                availableUpdateVersion != null,
                                                    )
                                                },
                                                label = {
                                                    Text(
                                                        entry.label,
                                                        style = MaterialTheme
                                                            .typography.labelMedium,
                                                        fontWeight = if (tab == entry) {
                                                            androidx.compose.ui.text
                                                                .font.FontWeight.SemiBold
                                                        } else {
                                                            androidx.compose.ui.text
                                                                .font.FontWeight.Medium
                                                        },
                                                    )
                                                },
                                            )
                                        }
                                    }
                                }
                                Box(Modifier.weight(1f)) {
                                    Column(Modifier.fillMaxSize()) {
                                        Box(Modifier.weight(1f)) {
                                        when (tab) {
                                            Tab.HOME -> HomeScreen(
                                                onOpenBook = {
                                                    detailStack = emptyList()
                                                    destination = Destination.Detail(it)
                                                },
                                                onResumeBook = {
                                                    destination = Destination.Reader(
                                                        it, fromDetail = false)
                                                },
                                                onOpenSearch = {
                                                    tab = Tab.BROWSE
                                                    browseState.focusRequest++
                                                },
                                                onSignInAgain = signInAgain,
                                                onBrowse = { tab = Tab.BROWSE },
                                                state = homeState)
                                            Tab.BROWSE -> BrowseScreen(
                                                state = browseState,
                                                onOpenBook = {
                                                    detailStack = emptyList()
                                                    destination = Destination.Detail(it)
                                                },
                                                onSignInAgain = signInAgain)
                                            Tab.LIBRARY -> LibraryScreen(
                                                onOpenBook = {
                                                    detailStack = emptyList()
                                                    destination = Destination.Detail(it)
                                                },
                                                onRead = {
                                                    destination = Destination.Reader(
                                                        it, fromDetail = false)
                                                },
                                                onBrowse = { tab = Tab.BROWSE },
                                                state = libraryState)
                                            Tab.SETTINGS -> SettingsScreen(
                                                onLoggedOut = {
                                                    loggedIn = false
                                                    destination = Destination.Tabs
                                                    detailStack = emptyList()
                                                    tab = Tab.HOME
                                                },
                                                state = settingsState)
                                        }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Floating continue button. It sits over every
        // screen and menu in the app, bottom right, and
        // hides in the reader and on the sign-in screen.
        // Above the bottom bar on a phone. Above the system
        // bars and cutout on every screen. One tap reopens
        // the book read last; the reader restores the exact
        // saved place, locator first.
        if (showContinueButton) {
            val aboveBottomBar =
                destination == Destination.Tabs && maxWidth < 600.dp
            ContinueFloatingButton(
                bookTitle = latestRead?.title,
                onClick = {
                    latestRead?.let { latest ->
                        detailStack = emptyList()
                        destination = Destination.Reader(
                            latest.bookId, fromDetail = false)
                    }
                },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .zIndex(10f)
                    .windowInsetsPadding(
                        WindowInsets.safeDrawing.only(
                            WindowInsetsSides.End +
                                WindowInsetsSides.Bottom))
                    .padding(
                        end = 16.dp,
                        // 80dp is the bottom bar height. The
                        // button floats 16dp above it. Detail
                        // and tablet screens have no bottom
                        // bar, so 16dp above the safe area.
                        bottom = if (aboveBottomBar) 96.dp else 16.dp,
                    ),
            )
        }
      }

        // One-time prompt: an e-ink reader with saved dark colours
        // stays dark after the update, and large black areas ghost.
        // Ask once, in plain words. The answer is remembered.
        if (isEinkDevice() && settings.appTheme != AppTheme.EINK &&
            !settings.einkPromptAnswered
        ) {
            HouseAlertDialog(
                // This prompt shows before e-ink colours are on,
                // on an e-ink reader. No animation either way.
                eink = true,
                onDismissRequest = {
                    app.settings.update { it.copy(einkPromptAnswered = true) }
                },
                title = { Text("Use e-ink colours?") },
                text = {
                    Text(
                        "This looks like an e-ink reader. White pages " +
                            "are easier to read here and leave less " +
                            "ghosting. You can change this later in " +
                            "Settings.",
                    )
                },
                confirmButton = {
                    HouseTextButton(onClick = {
                        app.settings.update {
                            it.copy(
                                appTheme = AppTheme.EINK,
                                einkPromptAnswered = true,
                                reader = it.reader.copy(
                                    theme = ReaderTheme.EINK,
                                    scroll = false,
                                ),
                            )
                        }
                    }) { Text("Use e-ink colours") }
                },
                dismissButton = {
                    HouseTextButton(onClick = {
                        app.settings.update {
                            it.copy(einkPromptAnswered = true)
                        }
                    }) {
                        Text("Keep as is",
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                },
            )
        }

    }
}
