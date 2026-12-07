package id.zayi.reader

import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import id.zayi.reader.data.AutoTheme
import id.zayi.reader.data.isEinkDevice
import id.zayi.reader.data.isDaytime
import id.zayi.reader.data.sync.UpdateInfo
import id.zayi.reader.data.sync.UPDATE_DOWNLOAD_FAILED_MESSAGE
import id.zayi.reader.data.sync.UPDATE_INSTALL_FAILED_MESSAGE
import id.zayi.reader.ui.AppTheme
import id.zayi.reader.ui.ReaderTheme
import id.zayi.reader.ui.ZayiTheme
import id.zayi.reader.ui.common.cleanParagraphs
import id.zayi.reader.ui.browse.BrowseScreen
import id.zayi.reader.ui.browse.BrowseState
import id.zayi.reader.ui.detail.DetailScreen
import id.zayi.reader.ui.home.HomeScreen
import id.zayi.reader.ui.home.HomeState
import id.zayi.reader.ui.library.LibraryScreen
import id.zayi.reader.ui.library.LibraryState
import id.zayi.reader.ui.login.LoginScreen
import id.zayi.reader.ui.reader.ReaderScreen
import id.zayi.reader.ui.reader.VolumeKeyBus
import id.zayi.reader.ui.settings.SettingsScreen
import id.zayi.reader.ui.settings.SettingsState
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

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

    override fun dispatchKeyEvent(event: KeyEvent): Boolean =
        VolumeKeyBus.onKey(event) || super.dispatchKeyEvent(event)
}

private enum class Tab(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Filled.Home),
    BROWSE("Browse", Icons.Filled.Search),
    LIBRARY("Library", Icons.AutoMirrored.Filled.MenuBook),
    SETTINGS("Settings", Icons.Filled.Settings),
}

private sealed interface Destination {
    data object Tabs : Destination
    data class Detail(val bookId: Long) : Destination
    /** [fromDetail] true: Back returns to details. False: Back to the tabs. */
    data class Reader(val bookId: Long, val fromDetail: Boolean = true) : Destination
}

@Composable
private fun ZayiRoot() {
    val context = LocalContext.current
    val app = context.applicationContext as ZayiApp
    val settings by app.settings.state.collectAsState()
    var loggedIn by remember { mutableStateOf(app.secrets.isLoggedIn) }
    var tab by remember { mutableStateOf(Tab.HOME) }
    // Held here so Detail -> Back keeps the search (defect 8).
    val browseState = remember { BrowseState() }
    val homeState = remember { HomeState() }
    val libraryState = remember { LibraryState() }
    val settingsState = remember { SettingsState() }
    var destination by remember { mutableStateOf<Destination>(Destination.Tabs) }
    // Detail page stack: a volume tap pushes, Back returns to the
    // first book page instead of losing it to the tabs.
    var detailStack by remember { mutableStateOf<List<Long>>(emptyList()) }
    var update by remember { mutableStateOf<UpdateInfo?>(null) }
    var updateNotice by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    // Update check on launch, at most once a day. Manual check is in Settings.
    LaunchedEffect(loggedIn) {
        if (!loggedIn) return@LaunchedEffect
        val repo = settings.updatesRepo
        val due = System.currentTimeMillis() - settings.lastUpdateCheckMs >
            TimeUnit.DAYS.toMillis(1)
        if (repo.isNotBlank() && due) {
            runCatching { app.updateChecker.check(repo) }.onSuccess { found ->
                app.settings.update {
                    it.copy(lastUpdateCheckMs = System.currentTimeMillis())
                }
                if (found != null) update = found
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
    LaunchedEffect(settings.autoTheme) {
        while (settings.autoTheme == AutoTheme.SCHEDULE) {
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

    ZayiTheme(effectiveAppTheme) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            if (!loggedIn) {
                LoginScreen(onLoggedIn = { loggedIn = true })
                return@Surface
            }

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
                                if (!useRail) {
                                    NavigationBar(
                                        containerColor = MaterialTheme.colorScheme.surface,
                                        contentColor = MaterialTheme.colorScheme.onSurface,
                                    ) {
                                        Tab.entries.forEach { entry ->
                                            NavigationBarItem(
                                                selected = tab == entry,
                                                onClick = { tab = entry },
                                                // Solid accent pill (black in
                                                // e-ink), never lavender.
                                                colors = NavigationBarItemDefaults.colors(
                                                    selectedIconColor =
                                                        MaterialTheme.colorScheme.onPrimary,
                                                    selectedTextColor =
                                                        MaterialTheme.colorScheme.onSurface,
                                                    indicatorColor =
                                                        MaterialTheme.colorScheme.primary,
                                                    unselectedIconColor =
                                                        MaterialTheme.colorScheme.onSurfaceVariant,
                                                    unselectedTextColor =
                                                        MaterialTheme.colorScheme.onSurfaceVariant,
                                                ),
                                                icon = {
                                                    Icon(entry.icon,
                                                        contentDescription = entry.label)
                                                },
                                                label = { Text(entry.label) },
                                            )
                                        }
                                    }
                                }
                            },
                        ) { padding ->
                            Row(Modifier.fillMaxSize().padding(padding)) {
                                if (useRail) {
                                    NavigationRail(
                                        containerColor = MaterialTheme.colorScheme.surface,
                                        contentColor = MaterialTheme.colorScheme.onSurface,
                                    ) {
                                        Tab.entries.forEach { entry ->
                                            NavigationRailItem(
                                                selected = tab == entry,
                                                onClick = { tab = entry },
                                                colors = NavigationRailItemDefaults.colors(
                                                    selectedIconColor =
                                                        MaterialTheme.colorScheme.onPrimary,
                                                    selectedTextColor =
                                                        MaterialTheme.colorScheme.onSurface,
                                                    indicatorColor =
                                                        MaterialTheme.colorScheme.primary,
                                                    unselectedIconColor =
                                                        MaterialTheme.colorScheme.onSurfaceVariant,
                                                    unselectedTextColor =
                                                        MaterialTheme.colorScheme.onSurfaceVariant,
                                                ),
                                                icon = {
                                                    Icon(entry.icon,
                                                        contentDescription = entry.label)
                                                },
                                                label = { Text(entry.label) },
                                            )
                                        }
                                    }
                                }
                                Box(Modifier.weight(1f)) {
                                    Column(Modifier.fillMaxSize()) {
                                        if (updateNotice != null) {
                                            Row(
                                                Modifier.fillMaxWidth()
                                                    .background(
                                                        MaterialTheme.colorScheme
                                                            .surface)
                                                    .padding(
                                                        start = 16.dp, end = 8.dp),
                                                verticalAlignment =
                                                    androidx.compose.ui.Alignment
                                                        .CenterVertically,
                                            ) {
                                                Text(
                                                    updateNotice!!,
                                                    style = MaterialTheme
                                                        .typography.bodyMedium,
                                                    color = MaterialTheme
                                                        .colorScheme.onSurface,
                                                    modifier = Modifier.weight(1f)
                                                        .padding(vertical = 12.dp),
                                                )
                                                IconButton(
                                                    onClick = {
                                                        updateNotice = null
                                                    },
                                                ) {
                                                    Icon(
                                                        Icons.Filled.Close,
                                                        contentDescription =
                                                            "Close this note",
                                                    )
                                                }
                                            }
                                        }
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

        // One-time prompt: an e-ink reader with saved dark colours
        // stays dark after the update, and large black areas ghost.
        // Ask once, in plain words. The answer is remembered.
        if (isEinkDevice() && settings.appTheme != AppTheme.EINK &&
            !settings.einkPromptAnswered
        ) {
            AlertDialog(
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
                    TextButton(onClick = {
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
                    TextButton(onClick = {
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

        update?.let { info ->
            AlertDialog(
                onDismissRequest = { update = null },
                title = { Text("Update to ${info.version}?") },
                text = {
                    Column(
                        Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement =
                            androidx.compose.foundation.layout.Arrangement
                                .spacedBy(8.dp),
                    ) {
                        cleanParagraphs(
                            info.changelog.ifBlank {
                                "No notes for this update."
                            }).forEach { paragraph ->
                            Text(paragraph,
                                style = MaterialTheme.typography.bodyMedium)
                        }
                        if (info.sha256 == null) {
                            Text(
                                "This update cannot be fully checked " +
                                    "before install.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        val toInstall = info
                        update = null
                        scope.launch {
                            try {
                                updateNotice = "Downloading update ${toInstall.version}."
                                val apk = app.updateChecker.download(toInstall) { done, total ->
                                    if (total > 0) {
                                        updateNotice = "Downloading update " +
                                            "${toInstall.version}. " +
                                            "${(done * 100 / total)}%"
                                    }
                                }
                                if (app.updateChecker.canInstall()) {
                                    updateNotice =
                                        if (app.updateChecker.install(apk)) null
                                        else UPDATE_INSTALL_FAILED_MESSAGE
                                } else {
                                    updateNotice =
                                        "Allow installs from Zayi Reader once, " +
                                            "then check again in Settings."
                                    context.startActivity(
                                        app.updateChecker.installPermissionIntent())
                                }
                            } catch (e: Exception) {
                                updateNotice = UPDATE_DOWNLOAD_FAILED_MESSAGE
                            }
                        }
                    }) { Text("Update now") }
                },
                dismissButton = {
                    TextButton(onClick = { update = null }) {
                        Text("Later",
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                },
            )
        }
    }
}
