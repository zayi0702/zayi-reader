package id.zayi.reader.ui.settings

import android.Manifest
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import id.zayi.reader.BuildConfig
import id.zayi.reader.ZayiApp
import id.zayi.reader.data.AutoTheme
import id.zayi.reader.data.FontChoice
import id.zayi.reader.data.FontStore
import id.zayi.reader.data.advancedServerField
import id.zayi.reader.data.cleanServerInput
import id.zayi.reader.data.sync.SyncScheduler
import id.zayi.reader.data.sync.UPDATE_DOWNLOAD_FAILED_MESSAGE
import id.zayi.reader.data.sync.UPDATE_INSTALL_FAILED_MESSAGE
import id.zayi.reader.data.sync.UpdateInfo
import id.zayi.reader.ui.AppTheme
import id.zayi.reader.ui.ReaderTheme
import id.zayi.reader.ui.common.PrimaryAction
import id.zayi.reader.ui.common.ThinProgressBar
import id.zayi.reader.ui.common.SecondaryAction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Settings: account, app theme and e-ink mode, reader defaults,
 * Wi-Fi-only downloads, daily digest, and update check. The server
 * address and token fields sit under Advanced in Account. They are
 * not shown by default.
 */
@Composable
fun SettingsScreen(onLoggedOut: () -> Unit) {
    val context = LocalContext.current
    val app = context.applicationContext as ZayiApp
    val scope = rememberCoroutineScope()
    val settings by app.settings.state.collectAsState()

    // Empty when the usual address is in use. Only a saved
    // different address shows under Advanced.
    var server by remember {
        mutableStateOf(advancedServerField(app.secrets.savedServerUrl))
    }
    var showAdvanced by remember { mutableStateOf(false) }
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
                            "Could not import that font. Try again."
                        }
                    }
                } finally {
                    withContext(Dispatchers.Main) { fontBusy = false }
                }
            }
        }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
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
        TextButton(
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
                Text(accountNotice!!, style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.primary)
            }
            Spacer(Modifier.height(12.dp))
        }
        SecondaryAction("Sign out on this device") {
            confirmSignOut = true
        }

        Section("Display")
        ChoiceRow("App theme", listOf(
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
                "E-ink mode is on. Black on white, no animation, larger rows."
            else "Theme saved."
        }
        if (themeNotice != null) {
            Text(themeNotice!!, style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(8.dp))
        }
        Text(
            "E-ink mode is for e-ink readers: black on white, no " +
                "animation, larger rows.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        ChoiceRow("Auto day and night", listOf(
            AutoTheme.OFF to "Off", AutoTheme.SYSTEM to "System",
            AutoTheme.SCHEDULE to "Schedule",
        ), settings.autoTheme) { chosen ->
            app.settings.update { it.copy(autoTheme = chosen) }
            autoNotice = when (chosen) {
                AutoTheme.OFF -> "Auto theme is off."
                AutoTheme.SYSTEM ->
                    "Theme now follows the system day and night setting."
                AutoTheme.SCHEDULE -> "Theme now follows the schedule below."
            }
        }
        if (autoNotice != null) {
            Text(autoNotice!!, style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(8.dp))
        }
        if (settings.autoTheme == AutoTheme.SCHEDULE) {
            HourRow("Day theme starts", settings.dayStartHour) { hour ->
                app.settings.update { it.copy(dayStartHour = hour) }
            }
            HourRow("Night theme starts", settings.nightStartHour) { hour ->
                app.settings.update { it.copy(nightStartHour = hour) }
            }
        }
        if (settings.autoTheme != AutoTheme.OFF) {
            Text(
                "Day uses the light theme. Night uses the dark theme. " +
                    "E-ink mode stays until you turn it off above.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Section("Reading")
        ChoiceRow("Reader theme", listOf(
            ReaderTheme.DARK to "Dark", ReaderTheme.LIGHT to "Light",
            ReaderTheme.SEPIA to "Sepia", ReaderTheme.EINK to "E-ink",
        ), settings.reader.theme) { chosen ->
            app.settings.update { it.copy(reader = it.reader.copy(theme = chosen)) }
        }
        SwitchRow("Serif font", settings.reader.serif) { value ->
            app.settings.update {
                it.copy(reader = it.reader.copy(
                    serif = value,
                    fontChoice = if (value) FontChoice.SERIF else FontChoice.SANS,
                ))
            }
        }
        ChoiceRow("Reader font", listOf(
            FontChoice.SERIF to "Serif", FontChoice.SANS to "Sans",
            FontChoice.CUSTOM to "Custom",
        ), settings.reader.fontChoice) { chosen ->
            if (chosen == FontChoice.CUSTOM &&
                settings.reader.customFontFile.isBlank()
            ) {
                readingNotice = "Import a font file first."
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
                    "No custom font imported"
                } else "Custom font: ${settings.reader.customFontName}",
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f),
            )
            TextButton(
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
            ) { Text(if (fontBusy) "Importing" else "Import font") }
        }
        if (readingNotice != null) {
            Text(readingNotice!!, style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(8.dp))
        }
        SwitchRow("Edge slide controls", settings.reader.edgeSlide) { value ->
            app.settings.update { it.copy(reader = it.reader.copy(edgeSlide = value)) }
        }
        Text(
            "In the reader, slide on the left edge for brightness and " +
                "on the right edge for font size.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (settings.appTheme != AppTheme.EINK) {
            SwitchRow("Warm filter (less blue light)", settings.reader.blueLight) { value ->
                app.settings.update { it.copy(reader = it.reader.copy(blueLight = value)) }
            }
            Text(
                "Filter strength is in the reader Text settings.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        SwitchRow("Keep last line after page turn", settings.reader.keepOneLine) { value ->
            app.settings.update { it.copy(reader = it.reader.copy(keepOneLine = value)) }
        }
        SwitchRow(
            "Show time left in chapter and book",
            settings.reader.showRemainingTime,
        ) { value ->
            app.settings.update {
                it.copy(reader = it.reader.copy(showRemainingTime = value))
            }
        }
        SwitchRow("Scroll instead of pages", settings.reader.scroll) { value ->
            app.settings.update { it.copy(reader = it.reader.copy(scroll = value)) }
        }
        SwitchRow("Volume keys turn pages", settings.reader.volumeKeys) { value ->
            app.settings.update { it.copy(reader = it.reader.copy(volumeKeys = value)) }
        }
        Text(
            "Font size, line spacing, paragraph spacing, indent, alignment, " +
                "brightness, and filter strength are in the reader. " +
                "Tap the centre of a page, then tap the text icon at the top.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Section("Downloads and alerts")
        SwitchRow("Download on Wi-Fi only", settings.wifiOnlyDownloads) { value ->
            app.settings.update { it.copy(wifiOnlyDownloads = value) }
        }
        SwitchRow("One daily note for followed books", settings.dailyDigest) { value ->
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

        Section("App updates")
        Text("Version ${BuildConfig.VERSION_NAME}",
            style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.height(12.dp))
        if (updateProgress != null) {
            ThinProgressBar(updateProgress ?: 0f)
            Spacer(Modifier.height(8.dp))
            Text("Downloading update. ${((updateProgress ?: 0f) * 100).toInt()}%",
                style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(12.dp))
        }
        PrimaryAction(
            when {
                updateDownloadBusy -> "Downloading update"
                updateCheckBusy -> "Checking"
                else -> "Check for updates"
            },
            enabled = !updateCheckBusy && !updateDownloadBusy,
        ) {
            scope.launch {
                updateCheckBusy = true; updateNotice = null
                try {
                    val found = app.updateChecker.check(settings.updatesRepo)
                    app.settings.update {
                        it.copy(lastUpdateCheckMs = System.currentTimeMillis())
                    }
                    if (found == null) updateNotice = "This is the latest version."
                    else update = found
                } catch (e: Exception) {
                    updateNotice = "Could not check for updates. " +
                        "Check your connection and try again."
                } finally { updateCheckBusy = false }
            }
        }
        if (updateNotice != null) {
            Spacer(Modifier.height(12.dp))
            Text(updateNotice!!, style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.primary)
        }
        Spacer(Modifier.height(32.dp))
    }

    if (confirmSignOut) {
        AlertDialog(
            onDismissRequest = { confirmSignOut = false },
            title = { Text("Sign out on this device?") },
            text = {
                Text("Your downloads and progress stay. " +
                    "You will need your ID and password to sign in again.")
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmSignOut = false
                    // Downloads, progress, and the saved server
                    // address stay. Only the sign-in goes.
                    app.secrets.clearLogin()
                    SyncScheduler.cancelDailyDigest(context)
                    onLoggedOut()
                }) { Text("Sign out") }
            },
            dismissButton = {
                TextButton(onClick = { confirmSignOut = false }) {
                    Text("Stay signed in")
                }
            },
        )
    }

    update?.let { info ->
        AlertDialog(
            onDismissRequest = { update = null },
            title = { Text("Update to ${info.version}?") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    Text(
                        info.changelog.ifBlank { "No notes for this update." },
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    if (info.sha256 == null) {
                        Spacer(Modifier.height(8.dp))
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
                                        "then tap Check for updates again."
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
                TextButton(onClick = { update = null }) { Text("Later") }
            },
        )
    }
}

@Composable
private fun Section(title: String) {
    Spacer(Modifier.height(28.dp))
    Text(title, style = MaterialTheme.typography.titleLarge)
    Spacer(Modifier.height(12.dp))
}

@Composable
private fun <T> ChoiceRow(
    label: String, options: List<Pair<T, String>>, selected: T, onChoose: (T) -> Unit,
) {
    Text(label, style = MaterialTheme.typography.bodyLarge)
    Spacer(Modifier.height(8.dp))
    Row(Modifier.fillMaxWidth()) {
        options.forEach { (value, text) ->
            val isSelected = value == selected
            TextButton(
                onClick = { onChoose(value) },
                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
            ) {
                Text(
                    if (isSelected) "● $text" else text,
                    color = if (isSelected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
    Spacer(Modifier.height(8.dp))
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Switch(
            checked = checked, onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = MaterialTheme.colorScheme.primary,
                checkedBorderColor = MaterialTheme.colorScheme.primary,
                uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                uncheckedTrackColor = MaterialTheme.colorScheme.surface,
                uncheckedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
        )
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
        TextButton(
            onClick = { onChange((hour + 23) % 24) },
            modifier = Modifier.heightIn(min = 48.dp),
        ) { Text("− 1 h") }
        Text(
            "%02d:00".format(hour),
            style = MaterialTheme.typography.bodyLarge,
        )
        TextButton(
            onClick = { onChange((hour + 1) % 24) },
            modifier = Modifier.heightIn(min = 48.dp),
        ) { Text("+ 1 h") }
    }
}
