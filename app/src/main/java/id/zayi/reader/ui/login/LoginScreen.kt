package id.zayi.reader.ui.login

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import id.zayi.reader.ZayiApp
import id.zayi.reader.data.advancedServerField
import id.zayi.reader.data.cleanServerInput
import id.zayi.reader.data.api.ApiException
import id.zayi.reader.data.sync.SyncScheduler
import id.zayi.reader.ui.CenteredContent
import id.zayi.reader.ui.LocalEink
import id.zayi.reader.ui.einkFlingBehavior
import id.zayi.reader.ui.common.PrimaryAction
import id.zayi.reader.ui.common.HouseTextButton
import java.io.IOException
import kotlinx.coroutines.launch

/**
 * Design read: sign-in screen for one reader. Main job: sign in fast
 * with an ID and password, then read. House tokens only (dark panel,
 * copper primary action, radius 12, plain labels, 56dp fields).
 * One primary action.
 *
 * The server address is not shown. The usual address is set inside
 * the app (ServerAddress.kt). A small Advanced link reveals the
 * address field and the token route for the rare case they are
 * needed. A saved different address is kept and used as is.
 * The password is held in memory for the request only. It is never
 * stored. The returned token is stored encrypted (SecretStore),
 * exactly like a token login.
 */
@Composable
fun LoginScreen(onLoggedIn: () -> Unit) {
    val context = LocalContext.current
    val app = context.applicationContext as ZayiApp
    var useToken by remember { mutableStateOf(false) }
    var showAdvanced by remember { mutableStateOf(false) }
    // Empty when the usual address is in use. Only a saved
    // different address shows under Advanced.
    var server by remember {
        mutableStateOf(advancedServerField(app.secrets.savedServerUrl))
    }
    var username by remember { mutableStateOf(app.secrets.username) }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var token by remember { mutableStateOf("") }
    var showToken by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val passwordFocus = remember { FocusRequester() }
    val tokenFocus = remember { FocusRequester() }
    val serverFocus = remember { FocusRequester() }

    // Empty under Advanced means the usual address.
    fun cleanServer(): String = cleanServerInput(server)

    fun finishLogin() {
        SyncScheduler.enqueueProgressSync(context)
        if (app.settings.state.value.dailyDigest) {
            SyncScheduler.scheduleDailyDigest(context)
        }
        onLoggedIn()
    }

    fun submitIdLogin() {
        if (busy) return
        val clean = cleanServer()
        when {
            username.isBlank() -> error = "Enter your ID."
            password.isEmpty() -> error = "Enter your password."
            clean.contains(' ') ->
                error = "That server address does not look right. " +
                    "Check it under Advanced."
            else -> {
                busy = true; error = null
                val id = username.trim()
                val secret = password
                scope.launch {
                    try {
                        app.secrets.serverUrl = clean
                        app.secrets.token = ""
                        val reply = app.api.login(id, secret, deviceName())
                        app.secrets.token = reply.token
                        app.secrets.username =
                            reply.username.ifBlank { id }
                        password = ""
                        // Prove the new token works before entry, the
                        // same check the token route has always done.
                        app.api.checkLogin()
                        finishLogin()
                    } catch (e: ApiException) {
                        app.secrets.clearLogin()
                        app.secrets.serverUrl = clean
                        server = advancedServerField(clean)
                        // Plain words only. A wrong ID or password
                        // keeps its own clear message.
                        error = if (e.message == "Wrong ID or password.") {
                            e.message
                        } else {
                            "Could not sign in. Try again later."
                        }
                    } catch (e: IOException) {
                        app.secrets.clearLogin()
                        app.secrets.serverUrl = clean
                        server = advancedServerField(clean)
                        error = "Could not sign in. Check your " +
                            "connection and try again."
                    } catch (e: Exception) {
                        app.secrets.clearLogin()
                        app.secrets.serverUrl = clean
                        server = advancedServerField(clean)
                        error = "Could not sign in. Try again."
                    } finally {
                        busy = false
                    }
                }
            }
        }
    }

    fun submitTokenLogin() {
        if (busy) return
        val clean = cleanServer()
        when {
            token.isBlank() -> error = "Enter the login token."
            clean.contains(' ') ->
                error = "That server address does not look right. " +
                    "Check it under Advanced."
            else -> {
                busy = true; error = null
                scope.launch {
                    try {
                        app.secrets.serverUrl = clean
                        app.secrets.token = token
                        app.secrets.username = ""
                        app.api.checkLogin()
                        token = ""
                        finishLogin()
                    } catch (e: ApiException) {
                        app.secrets.clearLogin()
                        app.secrets.serverUrl = clean
                        server = advancedServerField(clean)
                        error = if (e.isAuth) {
                            "That login token did not work. " +
                                "Check it and try again."
                        } else {
                            "Could not connect. Check the address " +
                                "and token, then try again."
                        }
                    } catch (e: Exception) {
                        app.secrets.clearLogin()
                        app.secrets.serverUrl = clean
                        server = advancedServerField(clean)
                        error = "Could not connect. Check your " +
                            "connection and try again."
                    } finally {
                        busy = false
                    }
                }
            }
        }
    }

    // Tablet: sign-in form caps at 520dp, centred.
    CenteredContent(maxWidth = 520.dp) {
    Column(
        Modifier.fillMaxSize().safeDrawingPadding()
            .verticalScroll(
                rememberScrollState(),
                flingBehavior = einkFlingBehavior(),
            ).padding(24.dp),
    ) {
        Spacer(Modifier.height(48.dp))
        // Brand mark: copper book medallion, serif name.
        val markShape = if (LocalEink.current) {
            RoundedCornerShape(0.dp)
        } else CircleShape
        Box(
            Modifier.size(64.dp)
                .shadow(
                    elevation = if (LocalEink.current) 0.dp else 4.dp,
                    shape = markShape)
                .clip(markShape)
                .background(MaterialTheme.colorScheme.primary, markShape)
                .border(
                    if (LocalEink.current) 2.dp else 1.dp,
                    MaterialTheme.colorScheme.primary, markShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.AutoMirrored.Filled.MenuBook,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(30.dp),
            )
        }
        Spacer(Modifier.height(20.dp))
        Text("Zayi Reader", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(8.dp))
        Text(
            if (useToken) {
                "Connect with the login token for this device."
            } else {
                "Sign in with your ID and password."
            },
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(32.dp))

        if (!useToken) {
            OutlinedTextField(
                value = username,
                onValueChange = { username = it; error = null },
                label = { Text("Your ID") },
                singleLine = true,
                enabled = !busy,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Text,
                    imeAction = ImeAction.Next,
                    autoCorrectEnabled = false,
                ),
                keyboardActions = KeyboardActions(
                    onNext = { passwordFocus.requestFocus() },
                ),
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
            )
            Spacer(Modifier.height(16.dp))
            OutlinedTextField(
                value = password,
                onValueChange = { password = it; error = null },
                label = { Text("Password") },
                singleLine = true,
                enabled = !busy,
                visualTransformation = if (showPassword) {
                    VisualTransformation.None
                } else {
                    PasswordVisualTransformation()
                },
                trailingIcon = {
                    IconButton(
                        onClick = { showPassword = !showPassword },
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            if (showPassword) Icons.Filled.VisibilityOff
                            else Icons.Filled.Visibility,
                            contentDescription = if (showPassword) {
                                "Hide password"
                            } else {
                                "Show password"
                            },
                        )
                    }
                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = if (showAdvanced) ImeAction.Next else ImeAction.Done,
                    autoCorrectEnabled = false,
                ),
                keyboardActions = KeyboardActions(
                    onNext = { serverFocus.requestFocus() },
                    onDone = { if (useToken) submitTokenLogin() else submitIdLogin() },
                ),
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
                    .focusRequester(passwordFocus)
            )
        } else {
            OutlinedTextField(
                value = token,
                onValueChange = { token = it; error = null },
                label = { Text("Login token") },
                singleLine = true,
                enabled = !busy,
                visualTransformation = if (showToken) {
                    VisualTransformation.None
                } else {
                    PasswordVisualTransformation()
                },
                trailingIcon = {
                    IconButton(
                        onClick = { showToken = !showToken },
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            if (showToken) Icons.Filled.VisibilityOff
                            else Icons.Filled.Visibility,
                            contentDescription = if (showToken) {
                                "Hide token"
                            } else {
                                "Show token"
                            },
                        )
                    }
                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = if (showAdvanced) ImeAction.Next else ImeAction.Done,
                    autoCorrectEnabled = false,
                ),
                keyboardActions = KeyboardActions(
                    onNext = { serverFocus.requestFocus() },
                    onDone = { if (useToken) submitTokenLogin() else submitIdLogin() },
                ),
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
                    .focusRequester(tokenFocus),
            )
        }

        Spacer(Modifier.height(8.dp))
        HouseTextButton(
            onClick = {
                showAdvanced = !showAdvanced
                if (!showAdvanced && useToken) {
                    // Token route lives under Advanced. Closing it
                    // returns to ID and password.
                    useToken = false
                    token = ""
                    showToken = false
                }
                error = null
            },
            enabled = !busy,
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
                value = server,
                onValueChange = { server = it; error = null },
                label = { Text("Server address") },
                supportingText = {
                    Text("Leave empty to use the usual address.")
                },
                singleLine = true,
                enabled = !busy,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Uri,
                    imeAction = ImeAction.Done,
                    autoCorrectEnabled = false,
                ),
                keyboardActions = KeyboardActions(
                    onDone = { if (useToken) submitTokenLogin() else submitIdLogin() },
                ),
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
                    .focusRequester(serverFocus),
            )
            Spacer(Modifier.height(8.dp))
            HouseTextButton(
                onClick = {
                    useToken = !useToken
                    error = null
                    password = ""
                    showPassword = false
                },
                enabled = !busy,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(
                    if (useToken) "Use your ID and password instead"
                    else "Use a login token instead",
                )
            }
        }

        if (error != null) {
            Spacer(Modifier.height(16.dp))
            Text(
                error!!,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.semantics {
                    liveRegion = LiveRegionMode.Assertive
                },
            )
        }

        Spacer(Modifier.height(24.dp))
        if (busy) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // E-ink: plain words only. No spinner.
                if (!LocalEink.current) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(Modifier.width(12.dp))
                }
                Text(
                    if (useToken) "Connecting" else "Signing in",
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
            Spacer(Modifier.height(16.dp))
        }
        PrimaryAction(
            when {
                busy && useToken -> "Connecting"
                busy -> "Signing in"
                useToken -> "Connect"
                else -> "Sign in"
            },
            enabled = !busy, loading = busy,
        ) {
            if (useToken) submitTokenLogin() else submitIdLogin()
        }


        Spacer(Modifier.height(16.dp))
        Text(
            if (useToken) {
                "The token stays on this device. It is stored encrypted."
            } else {
                "Your password is not stored on this device."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    }
}

/** Device name for the server token list, for example "realme RMX1971". */
private fun deviceName(): String {
    val maker = Build.MANUFACTURER?.trim().orEmpty()
    val model = Build.MODEL?.trim().orEmpty()
    val name = when {
        model.isEmpty() -> "Android device"
        maker.isEmpty() || model.startsWith(maker, ignoreCase = true) -> model
        else -> "$maker $model"
    }
    return name.take(64)
}
