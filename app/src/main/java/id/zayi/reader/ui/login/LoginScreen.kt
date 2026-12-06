package id.zayi.reader.ui.login

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import id.zayi.reader.ZayiApp
import id.zayi.reader.data.sync.SyncScheduler
import id.zayi.reader.ui.House
import id.zayi.reader.ui.common.PrimaryAction
import kotlinx.coroutines.launch

/**
 * First run: server address and login token. Nothing is prefilled and
 * nothing is hardcoded. The token is stored encrypted (SecretStore).
 */
@Composable
fun LoginScreen(onLoggedIn: () -> Unit) {
    val context = LocalContext.current
    val app = context.applicationContext as ZayiApp
    var server by remember { mutableStateOf(app.secrets.serverUrl) }
    var token by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
    ) {
        Spacer(Modifier.height(48.dp))
        Text("Zayi Reader", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(8.dp))
        Text(
            "Connect to your books server. Enter the server address and the " +
                "login token for this device.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(32.dp))
        OutlinedTextField(
            value = server, onValueChange = { server = it; error = null },
            label = { Text("Server address") },
            placeholder = { Text("https://books.example.com") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
        )
        Spacer(Modifier.height(16.dp))
        OutlinedTextField(
            value = token, onValueChange = { token = it; error = null },
            label = { Text("Login token") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
        )
        if (error != null) {
            Spacer(Modifier.height(16.dp))
            Text(error!!, color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyLarge)
        }
        Spacer(Modifier.height(24.dp))
        PrimaryAction(if (busy) "Connecting" else "Connect", enabled = !busy) {
            val cleanServer = server.trim().trimEnd('/')
            when {
                !cleanServer.startsWith("https://") && !cleanServer.startsWith("http://") ->
                    error = "The address must start with https://"
                token.isBlank() -> error = "Enter the login token."
                else -> {
                    busy = true; error = null
                    app.secrets.serverUrl = cleanServer
                    app.secrets.token = token
                    scope.launch {
                        try {
                            app.api.checkLogin()
                            SyncScheduler.enqueueProgressSync(context)
                            if (app.settings.state.value.dailyDigest) {
                                SyncScheduler.scheduleDailyDigest(context)
                            }
                            onLoggedIn()
                        } catch (e: Exception) {
                            app.secrets.clearLogin()
                            error = "Could not connect. " +
                                (e.message ?: "Check the address and token, then try again.")
                        } finally {
                            busy = false
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        Text(
            "The token stays on this device. It is stored encrypted.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
