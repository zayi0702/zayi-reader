package id.zayi.reader.ui.settings

import android.Manifest
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import id.zayi.reader.BuildConfig
import id.zayi.reader.ZayiApp
import id.zayi.reader.data.AutoTheme
import id.zayi.reader.data.FontChoice
import id.zayi.reader.data.FontStore
import id.zayi.reader.data.ReleaseNotes
import id.zayi.reader.data.RowArrowsMode
import id.zayi.reader.data.parseChangelog
import id.zayi.reader.data.advancedServerField
import id.zayi.reader.data.cleanServerInput
import id.zayi.reader.data.sync.SyncScheduler
import id.zayi.reader.data.sync.UPDATE_DOWNLOAD_FAILED_MESSAGE
import id.zayi.reader.data.sync.UPDATE_INSTALL_FAILED_MESSAGE
import id.zayi.reader.data.sync.UpdateCheckException
import id.zayi.reader.data.sync.UpdateInfo
import id.zayi.reader.data.sync.updateBadgeVersion
import id.zayi.reader.data.sync.updateButtonLabel
import id.zayi.reader.ui.AppTheme
import id.zayi.reader.ui.ReaderTheme
import id.zayi.reader.ui.CenteredContent
import id.zayi.reader.ui.LocalEink
import id.zayi.reader.ui.pagePaddingDp
import id.zayi.reader.ui.einkFlingBehavior
import id.zayi.reader.ui.common.HouseAlertDialog
import id.zayi.reader.ui.common.displayPercent
import id.zayi.reader.ui.common.PrimaryAction
import id.zayi.reader.ui.common.cleanParagraphs
import id.zayi.reader.ui.common.SegmentedChoice
import id.zayi.reader.ui.common.ThinProgressBar
import id.zayi.reader.ui.common.SecondaryAction
import id.zayi.reader.ui.common.HouseTextButton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Settings state in the root: scroll and Advanced survive tabs. */
class SettingsState {
    val scrollState = ScrollState(0)
    var showAdvanced by mutableStateOf(false)
}

/**
 * Settings: account, app theme and e-ink mode, reader defaults,
 * Wi-Fi-only downloads, daily digest, and update check. The server
 * address and token fields sit under Advanced in Account. They are
 * not shown by default.
 */
@Composable
fun SettingsScreen(
    onLoggedOut: () -> Unit,
    state: SettingsState = remember { SettingsState() },
) {
    val context = LocalContext.current
    val app = context.applicationContext as ZayiApp
    val scope = rememberCoroutineScope()
    val settings by app.settings.state.collectAsState()
    val availableUpdateVersion = updateBadgeVersion(
        settings.availableUpdateVersion, BuildConfig.VERSION_NAME)

    // Empty when the usual address is in use. Only a saved
    // different address shows under Advanced.
    var server by remember {
        mutableStateOf(advancedServerField(app.secrets.savedServerUrl))
    }
    var showAdvanced by state::showAdvanced
    var token by remember { mutableStateOf("") }
    var confirmSignOut by remember { mutableStateOf(false) }
    // Feedback shows beside the control that was tapped. A notice
    // at the top is off screen when the reader is lower down.
    var accountNotice by remember { mutableStateOf<String?>(null) }
    var themeNotice by remember { mutableStateOf<String?>(null) }
    var autoNotice by remember { mutableStateOf<String?>(null) }
    var readingNotice by remember { mutableStateOf<String?>(null) }
    var alertsNotice by remember { mutableStateOf<String?>(null) }
    var updateNotice by remember { mutableStateOf<String?>(null) }
    // One busy state per job, so buttons never borrow each
    // other's label.
    var accountBusy by remember { mutableStateOf(false) }
    var fontBusy by remember { mutableStateOf(false) }
    var updateCheckBusy by remember { mutableStateOf(false) }
    var updateDownloadBusy by remember { mutableStateOf(false) }
    var update by remember { mutableStateOf<UpdateInfo?>(null) }
    var updateProgress by remember { mutableStateOf<Float?>(null) }
    var showChangelog by remember { mutableStateOf(false) }
    // Verified update file already on the device, if any.
    var downloadedUpdate by remember {
        mutableStateOf<id.zayi.reader.data.sync.UpdateChecker.DownloadedUpdate?>(null)
    }
    LaunchedEffect(availableUpdateVersion) {
        downloadedUpdate =
            app.updateChecker.downloadedUpdate(availableUpdateVersion)
    }

    val notificationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        // Refused is not silent. The daily note cannot arrive.
        alertsNotice = if (granted) null else
            "Notifications are off for Zayi Reader. " +
                "Turn them on in Android Settings to get the daily note."
    }

    val fontPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            fontBusy = true
            scope.launch(Dispatchers.IO) {
                try {
                    val imported = FontStore.importFont(context, uri)
                    withContext(Dispatchers.Main) {
                        app.settings.update {
                            it.copy(
                                reader = it.reader.copy(
                                    fontChoice = FontChoice.CUSTOM,
                                    customFontName = imported.displayName,
                                    customFontFile = imported.fileName,
                                    serif = false,
                                ))
                        }
                        readingNotice =
                            "Font saved: ${imported.displayName}. " +
                                "Open a book to read with it."
                    }
                } catch (e: Exception) {
                    withContext(Dispatchers.Main) {
                        readingNotice = if (e is IllegalArgumentException) {
                            e.message
                        } else {
                            "Could not add that font. Try again."
                        }
                    }
                } finally {
                    withContext(Dispatchers.Main) { fontBusy = false }
                }
            }
        }
    }

    // Tablet: settings measure caps at 760dp, centred.
    // Rows stop stretching across the whole screen.
    CenteredContent(maxWidth = 760.dp) {
    Column(
        Modifier.fillMaxSize()
            .verticalScroll(
                state.scrollState,
                flingBehavior = einkFlingBehavior(),
            )
            .padding(pagePaddingDp(
                LocalConfiguration.current.screenWidthDp).dp),
    ) {
        Text("Settings", style = MaterialTheme.typography.headlineMedium)

        Section("Account")
        // ID login shows the ID. Token login has no ID and says so.
        Text(
            if (app.secrets.username.isNotBlank()) {
                "Signed in as ${app.secrets.username}"
            } else {
                "Signed in with a token"
            },
            style = MaterialTheme.typography.bodyLarge,
        )
        Spacer(Modifier.height(8.dp))
        HouseTextButton(
            onClick = { showAdvanced = !showAdvanced },
            modifier = Modifier.heightIn(min = 48.dp),
        ) {
            Text(
                if (showAdvanced) "Hide advanced" else "Advanced",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (showAdvanced) {
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = server, onValueChange = { server = it },
                label = { Text("Server address") }, singleLine = true,
                supportingText = {
                    Text("Leave empty to use the usual address.")
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = token, onValueChange = { token = it },
                label = { Text("New login token") },
                placeholder = { Text("Leave empty to keep the current token") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
            )
            Spacer(Modifier.height(12.dp))
            PrimaryAction(
                if (accountBusy) "Checking" else "Save and test connection",
                enabled = !accountBusy,
            ) {
                scope.launch {
                    accountBusy = true; accountNotice = null
                    val oldServer = app.secrets.serverUrl
                    val oldToken = app.secrets.token
                    val oldUsername = app.secrets.username
                    val tokenChanged = token.isNotBlank()
                    val clean = cleanServerInput(server)
                    app.secrets.serverUrl = clean
                    if (tokenChanged) app.secrets.token = token
                    try {
                        app.api.checkLogin()
                        // A hand-entered token has no known ID behind it.
                        if (tokenChanged) app.secrets.username = ""
                        token = ""
                        server = advancedServerField(
                            app.secrets.savedServerUrl)
                        accountNotice = "Connected. Settings saved."
                    } catch (e: Exception) {
                        app.secrets.serverUrl = oldServer
                        app.secrets.token = oldToken
                        app.secrets.username = oldUsername
                        server = advancedServerField(oldServer)
                        // Plain words only. No code, no host name.
                        accountNotice =
                            "Could not connect. Old settings kept. " +
                                "Check the address and token, then try again."
                    } finally { accountBusy = false }
                }
            }
            if (accountNotice != null) {
                Spacer(Modifier.height(12.dp))
                NoticeText(accountNotice!!)
            }
        }
        // Clear gap in both states: Advanced open or closed,
        // Sign out never sticks to the box above it.
        Spacer(Modifier.height(12.dp))
        SecondaryAction("Sign out on this device") {
            confirmSignOut = true
        }

        Section("Display")
        ChoiceRow("App colours", listOf(
            AppTheme.DARK to "Dark", AppTheme.LIGHT to "Light",
            AppTheme.SEPIA to "Sepia", AppTheme.EINK to "E-ink",
        ), settings.appTheme) { chosen ->
            app.settings.update {
                it.copy(
                    appTheme = chosen,
                    reader = it.reader.copy(
                        theme = when (chosen) {
                            AppTheme.DARK -> ReaderTheme.DARK
                            AppTheme.LIGHT -> ReaderTheme.LIGHT
                            AppTheme.SEPIA -> ReaderTheme.SEPIA
                            AppTheme.EINK -> ReaderTheme.EINK
                        },
                        scroll = if (chosen == AppTheme.EINK) false else it.reader.scroll,
                    ),
                )
            }
            themeNotice = if (chosen == AppTheme.EINK)
                "E-ink colours are on. Black on white, no animation, larger rows."
            else "App colours saved. Book colours now match."
        }
        if (themeNotice != null) {
            NoticeText(themeNotice!!)
            Spacer(Modifier.height(8.dp))
        }
        Text(
            "App colours are for Home, Browse, Library, and Settings. " +
                "Picking one also sets Book colours to match. " +
                "E-ink colours are for e-ink readers: black on white, " +
                "no animation, larger rows.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (settings.appTheme == AppTheme.EINK ||
            settings.reader.theme == ReaderTheme.EINK) {
            Spacer(Modifier.height(12.dp))
            ChoiceRow("Clear ghosting while reading", listOf(
                0 to "Off", 3 to "Every 3 pages",
                6 to "Every 6 pages", 10 to "Every 10 pages",
            ), settings.reader.einkRefreshEvery) { chosen ->
                app.settings.update {
                    it.copy(reader = it.reader.copy(
                        einkRefreshEvery = chosen))
                }
            }
            Text(
                "Every few page turns the page flashes black, " +
                    "then white. That clears the faint old words " +
                    "e-ink leaves behind. Off never flashes.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
        }
        ChoiceRow("Auto day and night", listOf(
            AutoTheme.OFF to "Off", AutoTheme.SYSTEM to "Follow the device",
            AutoTheme.SCHEDULE to "Follow the clock",
        ), settings.autoTheme) { chosen ->
            app.settings.update { it.copy(autoTheme = chosen) }
            autoNotice = when (chosen) {
                AutoTheme.OFF -> "Auto theme is off."
                AutoTheme.SYSTEM ->
                    "Colours now follow the device day and night setting."
                AutoTheme.SCHEDULE -> "Colours now follow the clock below."
            }
        }
        if (autoNotice != null) {
            NoticeText(autoNotice!!)
            Spacer(Modifier.height(8.dp))
        }
        if (settings.autoTheme == AutoTheme.SCHEDULE) {
            HourRow("Day colours start", settings.dayStartHour) { hour ->
                app.settings.update { it.copy(dayStartHour = hour) }
            }
            HourRow("Night colours start", settings.nightStartHour) { hour ->
                app.settings.update { it.copy(nightStartHour = hour) }
            }
        }
        if (settings.autoTheme != AutoTheme.OFF) {
            Text(
                "Day uses light colours. Night uses dark colours. " +
                    "E-ink colours stay until you change them above.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Section("Look")
        SwitchRow(
            "Show rating, New, proofread and MTL badges on covers",
            settings.showCoverBadges,
        ) { value ->
            app.settings.update { it.copy(showCoverBadges = value) }
        }
        ChoiceRow("Row arrows", listOf(
            RowArrowsMode.AUTO to "Auto",
            RowArrowsMode.ALWAYS to "Always",
            RowArrowsMode.NEVER to "Never",
        ), settings.rowArrowsMode) { chosen ->
            app.settings.update { it.copy(rowArrowsMode = chosen) }
        }
        Text(
            "Auto shows row arrows for a mouse or stylus. " +
                "Touch hides them, so they do not cover books.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        SwitchRow(
            "Show floating continue button",
            settings.showContinueButton,
        ) { value ->
            app.settings.update { it.copy(showContinueButton = value) }
        }
        Text(
            "The Continue button stays at the bottom right. " +
                "One tap opens the book you read last, at the " +
                "place you left it. It hides while you read. " +
                "It shows after you read a book.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        SwitchRow(
            "Show reading stats in Library",
            settings.showStats,
        ) { value ->
            app.settings.update { it.copy(showStats = value) }
        }
        SwitchRow(
            "Load more books as I scroll",
            settings.autoLoadMore,
        ) { value ->
            app.settings.update { it.copy(autoLoadMore = value) }
        }
        Text(
            "Off keeps the Load more button in Browse. " +
                "Nothing loads until you tap it.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Section("Reading")
        ChoiceRow("Book colours", listOf(
            ReaderTheme.DARK to "Dark", ReaderTheme.LIGHT to "Light",
            ReaderTheme.SEPIA to "Sepia", ReaderTheme.EINK to "E-ink",
        ), settings.reader.theme) { chosen ->
            app.settings.update { it.copy(reader = it.reader.copy(theme = chosen)) }
        }
        ChoiceRow("Book font", listOf(
            FontChoice.SERIF to "Serif", FontChoice.SANS to "Sans",
            FontChoice.CUSTOM to "My font",
        ), settings.reader.fontChoice) { chosen ->
            if (chosen == FontChoice.CUSTOM &&
                settings.reader.customFontFile.isBlank()
            ) {
                readingNotice = "Add your font first."
            } else {
                app.settings.update {
                    it.copy(reader = it.reader.copy(
                        fontChoice = chosen,
                        serif = chosen == FontChoice.SERIF,
                    ))
                }
            }
        }
        Row(
            Modifier.fillMaxWidth().heightIn(min = 56.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                if (settings.reader.customFontName.isBlank()) {
                    "No font of yours yet"
                } else "My font: ${settings.reader.customFontName}",
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            HouseTextButton(
                enabled = !fontBusy,
                onClick = {
                    fontPicker.launch(
                        arrayOf(
                            "font/*", "application/x-font-ttf",
                            "application/x-font-otf", "application/font-woff",
                            "application/font-woff2", "*/*",
                        ))
                },
                modifier = Modifier.heightIn(min = 48.dp),
            ) { Text(if (fontBusy) "Adding" else "Add my font") }
        }
        if (readingNotice != null) {
            NoticeText(readingNotice!!)
            Spacer(Modifier.height(8.dp))
        }
        if (settings.appTheme != AppTheme.EINK &&
            settings.reader.theme != ReaderTheme.EINK) {
            SwitchRow("Slide on the page edge", settings.reader.edgeSlide) { value ->
                app.settings.update { it.copy(reader = it.reader.copy(edgeSlide = value)) }
            }
            Text(
                "In the reader, slide on the left edge for brightness and " +
                    "on the right edge for font size.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (settings.appTheme != AppTheme.EINK &&
            settings.reader.theme != ReaderTheme.EINK) {
            SwitchRow("Warm filter (less blue light)", settings.reader.blueLight) { value ->
                app.settings.update { it.copy(reader = it.reader.copy(blueLight = value)) }
            }
            Text(
                "Warm strength is in Reading settings in the reader.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        SwitchRow("Show last line of previous page", settings.reader.keepOneLine) { value ->
            app.settings.update { it.copy(reader = it.reader.copy(keepOneLine = value)) }
        }
        SwitchRow(
            "Double-tap centre for reading mode",
            settings.reader.doubleTapCentreBars,
        ) { value ->
            app.settings.update {
                it.copy(reader = it.reader.copy(doubleTapCentreBars = value))
            }
        }
        SwitchRow(
            "Show time left in chapter and book",
            settings.reader.showRemainingTime,
        ) { value ->
            app.settings.update {
                it.copy(reader = it.reader.copy(showRemainingTime = value))
            }
        }
        // E-ink always reads in pages. Smooth scroll ghosts,
        // so the switch is not offered there. The saved choice
        // returns with colour themes.
        if (settings.appTheme != AppTheme.EINK &&
            settings.reader.theme != ReaderTheme.EINK) {
            SwitchRow("Scroll instead of pages", settings.reader.scroll) { value ->
                app.settings.update { it.copy(reader = it.reader.copy(scroll = value)) }
            }
            SwitchRow(
                "Tap sides to turn page in scroll mode",
                settings.reader.scrollSideTapTurn,
            ) { value ->
                app.settings.update {
                    it.copy(reader = it.reader.copy(scrollSideTapTurn = value))
                }
            }
        }
        SwitchRow("Volume keys turn pages", settings.reader.volumeKeys) { value ->
            app.settings.update { it.copy(reader = it.reader.copy(volumeKeys = value)) }
        }
        Text(
            "Book colours are for the book page only. Change them here, " +
                "or in Reading settings in the reader. Font size, spacing, " +
                "brightness, and warm strength are there too: tap the " +
                "centre of a page, then Reading settings at the top.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Section("Downloads and alerts")
        SwitchRow("Download on Wi-Fi only", settings.wifiOnlyDownloads) { value ->
            app.settings.update { it.copy(wifiOnlyDownloads = value) }
        }
        SwitchRow("Daily note: new chapters in followed books", settings.dailyDigest) { value ->
            app.settings.update { it.copy(dailyDigest = value) }
            alertsNotice = null
            if (value) {
                if (Build.VERSION.SDK_INT >= 33) {
                    notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
                SyncScheduler.scheduleDailyDigest(context)
            } else {
                SyncScheduler.cancelDailyDigest(context)
            }
        }
        if (alertsNotice != null) {
            Text(alertsNotice!!, style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.error)
            Spacer(Modifier.height(8.dp))
        }

        // One tap from known update to installer. The check
        // dialog stays for a fresh manual check.
        fun installDownloaded(apk: java.io.File) {
            if (app.updateChecker.canInstall()) {
                if (!app.updateChecker.install(apk)) {
                    updateNotice = UPDATE_INSTALL_FAILED_MESSAGE
                }
            } else {
                updateNotice =
                    "Allow installs from Zayi Reader once, " +
                        "then tap Install update again. " +
                        "The download is kept."
                context.startActivity(
                    app.updateChecker.installPermissionIntent()
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
        }
        fun downloadAndInstall(info: UpdateInfo) {
            scope.launch {
                updateDownloadBusy = true; updateProgress = 0f
                updateNotice = null
                try {
                    val apk = app.updateChecker.download(info) { done, total ->
                        if (total > 0) updateProgress =
                            done.toFloat() / total.toFloat()
                    }
                    // Kept verified on device: if install does
                    // not proceed, the button becomes Install
                    // update and nothing downloads again.
                    downloadedUpdate =
                        id.zayi.reader.data.sync.UpdateChecker
                            .DownloadedUpdate(info.version, apk)
                    installDownloaded(apk)
                } catch (e: Exception) {
                    updateNotice = UPDATE_DOWNLOAD_FAILED_MESSAGE
                } finally {
                    updateProgress = null; updateDownloadBusy = false
                }
            }
        }
        fun checkUpdates(downloadIfFound: Boolean) {
            scope.launch {
                updateCheckBusy = true; updateNotice = null
                try {
                    val found = app.updateChecker.check(
                        settings.updatesRepo, app.secrets.serverUrl)
                    app.settings.update {
                        it.copy(
                            lastUpdateCheckMs = System.currentTimeMillis(),
                            availableUpdateVersion = found?.version ?: "",
                        )
                    }
                    when {
                        found == null ->
                            updateNotice = "This is the latest version."
                        downloadIfFound -> downloadAndInstall(found)
                        else -> update = found
                    }
                } catch (e: Exception) {
                    // Plain reason from the checker: rate limit,
                    // no connection, timeout, or GitHub problem.
                    updateNotice = (e as? UpdateCheckException)?.message
                        ?: ("Could not check for updates. " +
                            "Check your connection and try again.")
                } finally { updateCheckBusy = false }
            }
        }

        Section(
            "App updates",
            showUpdateDot = availableUpdateVersion != null,
        )
        Text("Version ${BuildConfig.VERSION_NAME}",
            style = MaterialTheme.typography.bodyLarge)
        if (availableUpdateVersion != null) {
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                UpdateDot()
                Spacer(Modifier.width(8.dp))
                Text(
                    if (downloadedUpdate?.version == availableUpdateVersion)
                        "Update $availableUpdateVersion is downloaded."
                    else "Update $availableUpdateVersion is available.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        if (updateProgress != null) {
            ThinProgressBar(updateProgress ?: 0f)
            Spacer(Modifier.height(8.dp))
            Text("Downloading update. ${displayPercent(
                updateProgress ?: 0f, LocalEink.current)}%",
                style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(12.dp))
        }
        // Known update: main button downloads and installs
        // in one tap. No known update: it checks first.
        PrimaryAction(
            updateButtonLabel(
                availableUpdateVersion,
                checking = updateCheckBusy,
                downloading = updateDownloadBusy,
                downloadedVersion = downloadedUpdate?.version,
            ),
            enabled = !updateCheckBusy && !updateDownloadBusy,
        ) {
            val cached = downloadedUpdate
            val known = update
            if (cached != null &&
                (availableUpdateVersion == null ||
                    cached.version == availableUpdateVersion)) {
                installDownloaded(cached.file)
            } else if (availableUpdateVersion != null && known != null &&
                known.version == availableUpdateVersion) {
                downloadAndInstall(known)
            } else {
                checkUpdates(downloadIfFound = availableUpdateVersion != null)
            }
        }
        // Small buttons under the main action, not equal-size
        // buttons beside it. Clear gap so they never stick
        // to or overlap the button above.
        Spacer(Modifier.height(10.dp))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement =
                androidx.compose.foundation.layout.Arrangement.End,
        ) {
            if (availableUpdateVersion != null) {
                HouseTextButton(
                    onClick = { checkUpdates(downloadIfFound = false) },
                    enabled = !updateCheckBusy && !updateDownloadBusy,
                ) {
                    Text("Check again",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.width(8.dp))
            }
            HouseTextButton(onClick = { showChangelog = true }) {
                Text("Changelog",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (updateNotice != null) {
            Spacer(Modifier.height(12.dp))
            NoticeText(updateNotice!!)
        }
        // Clear of the floating continue button at the end.
        Spacer(Modifier.height(96.dp))
    }
    }

    if (confirmSignOut) {
        HouseAlertDialog(
            onDismissRequest = { confirmSignOut = false },
            title = { Text("Sign out on this device?") },
            text = {
                Text("Your downloads and progress stay. " +
                    "You will need your ID and password to sign in again.")
            },
            confirmButton = {
                HouseTextButton(onClick = {
                    confirmSignOut = false
                    // Downloads, progress, and the saved server
                    // address stay. Only the sign-in goes.
                    app.secrets.clearLogin()
                    SyncScheduler.cancelDailyDigest(context)
                    onLoggedOut()
                }) { Text("Sign out") }
            },
            dismissButton = {
                HouseTextButton(onClick = { confirmSignOut = false }) {
                    Text("Stay signed in")
                }
            },
        )
    }

    update?.let { info ->
        HouseAlertDialog(
            onDismissRequest = { update = null },
            title = { Text("Update to ${info.version}?") },
            text = {
                Column(
                    Modifier.verticalScroll(ScrollState(0)),
                    verticalArrangement =
                        androidx.compose.foundation.layout.Arrangement
                            .spacedBy(8.dp),
                ) {
                    cleanParagraphs(
                        info.changelog.ifBlank { "No notes for this update." },
                    ).forEach { paragraph ->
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
                HouseTextButton(onClick = {
                    val toInstall = info
                    update = null
                    scope.launch {
                        updateDownloadBusy = true; updateProgress = 0f
                        updateNotice = null
                        try {
                            val apk = app.updateChecker.download(toInstall) { done, total ->
                                if (total > 0) updateProgress =
                                    done.toFloat() / total.toFloat()
                            }
                            if (app.updateChecker.canInstall()) {
                                if (!app.updateChecker.install(apk)) {
                                    updateNotice = UPDATE_INSTALL_FAILED_MESSAGE
                                }
                            } else {
                                updateNotice =
                                    "Allow installs from Zayi Reader once, " +
                                        "then tap Install update again. " +
                                        "The download is kept."
                                context.startActivity(
                                    app.updateChecker.installPermissionIntent()
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                            }
                        } catch (e: Exception) {
                            updateNotice = UPDATE_DOWNLOAD_FAILED_MESSAGE
                        } finally {
                            updateProgress = null; updateDownloadBusy = false
                        }
                    }
                }) { Text("Update now") }
            },
            dismissButton = {
                HouseTextButton(onClick = { update = null }) {
                    Text("Later",
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
        )
    }

    if (showChangelog) {
        // Bundled at build time from CHANGELOG.md, so this
        // popup always matches the release notes.
        val releases = remember {
            runCatching {
                context.assets.open("CHANGELOG.md").bufferedReader()
                    .use { parseChangelog(it.readText()) }
            }.getOrDefault(emptyList())
        }
        HouseAlertDialog(
            onDismissRequest = { showChangelog = false },
            title = { Text("What changed") },
            text = {
                Column(
                    Modifier.heightIn(max = 520.dp)
                        .verticalScroll(ScrollState(0)),
                    verticalArrangement =
                        androidx.compose.foundation.layout.Arrangement
                            .spacedBy(8.dp),
                ) {
                    if (releases.isEmpty()) {
                        Text("No notes in this version.",
                            style = MaterialTheme.typography.bodyMedium)
                    }
                    releases.forEach { release ->
                        ChangelogRelease(release)
                    }
                }
            },
            confirmButton = {
                HouseTextButton(onClick = { showChangelog = false }) {
                    Text("Close")
                }
            },
        )
    }
}

@Composable
private fun ChangelogRelease(release: ReleaseNotes) {
    val current = release.version == BuildConfig.VERSION_NAME
    Text(
        buildString {
            append("Version ${release.version}")
            if (release.date.isNotEmpty()) append(" · ${release.date}")
            if (current) append(" · You are on this version")
        },
        style = MaterialTheme.typography.titleMedium,
        color = if (current) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurface,
    )
    release.blocks.forEach { block ->
        Text(block, style = MaterialTheme.typography.bodyMedium)
    }
    Spacer(Modifier.height(8.dp))
}

/** Plain update dot. Red in colour themes, black on e-ink. */
@Composable
private fun UpdateDot() {
    Box(
        Modifier.size(10.dp)
            .background(MaterialTheme.colorScheme.error, CircleShape)
            .semantics { contentDescription = "Update available" },
    )
}

@Composable
/**
 * Section rhythm, same on every text screen: 24dp before the
 * heading, 8dp after it, divider, 12dp to the first control.
 * With trimmed line heights these gaps are exact on screen.
 */
private fun Section(title: String, showUpdateDot: Boolean = false) {
    Spacer(Modifier.height(28.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.width(if (LocalEink.current) 4.dp else 3.dp)
                .height(22.dp)
                .clip(RoundedCornerShape(
                    if (LocalEink.current) 0.dp else 2.dp))
                .background(MaterialTheme.colorScheme.primary),
        )
        Spacer(Modifier.width(10.dp))
        Text(title, style = MaterialTheme.typography.titleLarge)
        if (showUpdateDot) {
            Spacer(Modifier.width(8.dp))
            UpdateDot()
        }
    }
    Spacer(Modifier.height(8.dp))
    Box(
        Modifier.fillMaxWidth().height(1.dp)
            .background(MaterialTheme.colorScheme.outlineVariant),
    )
    Spacer(Modifier.height(12.dp))
}

@Composable
private fun <T> ChoiceRow(
    label: String, options: List<Pair<T, String>>, selected: T, onChoose: (T) -> Unit,
) {
    Text(label, style = MaterialTheme.typography.bodyLarge)
    Spacer(Modifier.height(8.dp))
    SegmentedChoice(
        labels = options.map { it.second },
        selectedIndex = options.indexOfFirst { it.first == selected },
        onSelect = { index -> onChoose(options[index].first) },
    )
    Spacer(Modifier.height(8.dp))
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    // The whole row toggles, not just the switch. The label
    // is the biggest target on the row.
    Row(
        // E-ink rows are taller: the On/Off box is 52dp, so
        // a 56dp row left only 4dp between stacked boxes.
        Modifier.fillMaxWidth()
            .heightIn(min = if (LocalEink.current) 64.dp else 56.dp)
            .toggleable(value = checked, role = Role.Switch) { onChange(it) },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(8.dp))
        if (LocalEink.current) {
            // No switch animation on e-ink: a plain On / Off button.
            val shape = RoundedCornerShape(0.dp)
            Box(
                Modifier.heightIn(min = 52.dp)
                    .border(2.dp, MaterialTheme.colorScheme.onSurface, shape)
                    .background(
                        if (checked) MaterialTheme.colorScheme.onSurface
                        else MaterialTheme.colorScheme.surface, shape)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    if (checked) "On" else "Off",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (checked) {
                        MaterialTheme.colorScheme.surface
                    } else MaterialTheme.colorScheme.onSurface,
                )
            }
        } else {
            Switch(
                // The row handles the tap; the switch shows state.
                checked = checked, onCheckedChange = null,
                colors = SwitchDefaults.colors(
                    // One copper part: the thumb. Track stays neutral.
                    checkedThumbColor = MaterialTheme.colorScheme.primary,
                    checkedTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                    checkedBorderColor = MaterialTheme.colorScheme.outline,
                    uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    uncheckedTrackColor = MaterialTheme.colorScheme.surface,
                    uncheckedBorderColor = MaterialTheme.colorScheme.outline,
                ),
            )
        }
    }
}

/** Hour stepper with 48dp targets. Wraps at midnight. */
@Composable
private fun HourRow(label: String, hour: Int, onChange: (Int) -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f))
        Spacer(Modifier.width(8.dp))
        HouseTextButton(
            onClick = { onChange((hour + 23) % 24) },
            modifier = Modifier.heightIn(min = 48.dp),
        ) { Text("− 1 h") }
        Text(
            "%02d:00".format(hour),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(horizontal = 8.dp),
        )
        HouseTextButton(
            onClick = { onChange((hour + 1) % 24) },
            modifier = Modifier.heightIn(min = 48.dp),
        ) { Text("+ 1 h") }
    }
}

/**
 * A settings notice in the right colour: plain good news in
 * the house accent, trouble in the error colour. Colour is
 * never the only signal; the words say what happened.
 */
@Composable
private fun NoticeText(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodyLarge,
        color = if (noticeIsError(text)) {
            MaterialTheme.colorScheme.error
        } else {
            MaterialTheme.colorScheme.primary
        },
    )
}

/** True when a notice reports trouble, not good news. */
fun noticeIsError(text: String): Boolean {
    val lower = text.lowercase()
    return listOf(
        "could not", "failed", "try again", "add your",
        "wrong", "notifications are off", "not saved",
        "check your connection",
    ).any { lower.contains(it) }
}
