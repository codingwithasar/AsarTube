package io.github.aedev.flow.ui.components.auth

import android.annotation.SuppressLint
import android.webkit.*
import android.content.Intent
import android.net.Uri
import androidx.browser.customtabs.CustomTabsIntent
import android.widget.Toast
import kotlinx.coroutines.delay
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.*
import androidx.compose.ui.unit.*
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.*
import coil3.compose.AsyncImage
import io.github.aedev.flow.data.auth.*
import io.github.aedev.flow.ui.components.settings.SettingsPage
import io.github.aedev.flow.ui.components.shared.*
import io.github.aedev.flow.ui.components.shared.quickactions.*
import kotlinx.coroutines.launch

@Composable
fun GoogleAccountAvatar(account: GoogleAccountState, size: Dp = 32.dp) {
    Surface(Modifier.size(size), CircleShape, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer) {
        Box(contentAlignment = Alignment.Center) {
            if (!account.avatarUrl.isNullOrBlank()) {
                AsyncImage(account.avatarUrl, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            } else if (account.isLoggedIn && account.name.isNotBlank()) {
                Text(account.name.trim().first().uppercase(), style = if (size >= 56.dp) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            } else {
                Icon(Icons.Outlined.AccountCircle, null, Modifier.size(size * 0.72f))
            }
        }
    }
}

@Composable
fun GoogleAccountTopBarAction(withSettings: Boolean, onOpenSettings: () -> Unit, onOpenAccountPage: () -> Unit) {
    val ctx = LocalContext.current; val scope = rememberCoroutineScope()
    val account by GoogleAccountManager.state.collectAsState()
    var sheetOpen by rememberSaveable { mutableStateOf(false) }
    var loginOpen by rememberSaveable { mutableStateOf(false) }
    IconButton(onClick = { sheetOpen = true }) { GoogleAccountAvatar(account, 32.dp) }
    if (sheetOpen) {
        QuickActionsSheet(onDismiss = { sheetOpen = false }) { sheet ->
            FlowSectionHeader("YouTube Account")
            if (account.isLoggedIn) {
                QuickActionsGroup(null, listOf(
                    QuickActionRow("account.manage") { s -> FlowNavRow("Manage YouTube Account", onClick = { sheet.close(); onOpenAccountPage() }, leadingIcon = Icons.Outlined.ManageAccounts, shape = s) },
                    QuickActionRow("account.refresh") { s -> FlowNavRow(if (account.isRefreshing) "Syncing..." else "Refresh Account", onClick = { scope.launch { Toast.makeText(ctx, GoogleAccountManager.refreshAccountInfo(ctx), Toast.LENGTH_LONG).show() } }, showChevron = false, leadingIcon = Icons.Outlined.Refresh, shape = s) },
                    QuickActionRow("account.signout") { s -> FlowNavRow("Sign out", onClick = { sheet.close(); GoogleAccountManager.signOut(ctx); Toast.makeText(ctx, "Signed out", Toast.LENGTH_SHORT).show() }, showChevron = false, leadingIcon = Icons.Outlined.Person, shape = s) },
                ))
            } else {
                QuickActionsGroup(null, listOf(QuickActionRow("account.signin") { s -> FlowNavRow("Sign in to YouTube", supportingText = "Sync real History & Subscriptions", onClick = { sheet.close(); loginOpen = true }, leadingIcon = Icons.Outlined.AccountCircle, shape = s) }))
            }
            if (withSettings) {
                Spacer(Modifier.height(12.dp))
                QuickActionsGroup(null, listOf(QuickActionRow("account.settings") { s -> FlowNavRow("Settings", onClick = { sheet.close(); onOpenSettings() }, leadingIcon = Icons.Outlined.Settings, shape = s) }))
            }
            Spacer(Modifier.height(16.dp))
        }
    }
    if (loginOpen) GoogleDeviceLoginDialog { loginOpen = false }
}

@Composable
fun GoogleAccountScreen(onBack: (() -> Unit)?) {
    val ctx = LocalContext.current; val scope = rememberCoroutineScope()
    val account by GoogleAccountManager.state.collectAsState()
    var loginOpen by rememberSaveable { mutableStateOf(false) }
    SettingsPage(title = "YouTube Account", onBack = onBack) {
        item("google_account.card") {
            Surface(Modifier.fillMaxWidth(), RoundedCornerShape(20.dp), MaterialTheme.colorScheme.surfaceContainerHigh) {
                Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    GoogleAccountAvatar(account, 72.dp)
                    if (account.isLoggedIn) {
                        Text(account.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                        val info = listOfNotNull(account.channelHandle, account.email).joinToString(" • ")
                        if (info.isNotEmpty()) Text(info, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        FilledTonalButton({ scope.launch { Toast.makeText(ctx, GoogleAccountManager.refreshAccountInfo(ctx), Toast.LENGTH_LONG).show() } }, Modifier.fillMaxWidth()) { Text(if (account.isRefreshing) "Syncing..." else "Refresh Account") }
                        OutlinedButton({ GoogleAccountManager.signOut(ctx); Toast.makeText(ctx, "Signed out", Toast.LENGTH_SHORT).show() }, Modifier.fillMaxWidth(), colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)) { Text("Sign out") }
                    } else {
                        Text("Sign in to Fusion", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                        Button({ loginOpen = true }, Modifier.fillMaxWidth()) { Text("Sign in to YouTube") }
                    }
                }
            }
        }
    }
    if (loginOpen) GoogleDeviceLoginDialog { loginOpen = false }
}

@Composable
fun GoogleDeviceLoginDialog(onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    var session by remember { mutableStateOf<DeviceCodeSession?>(null) }
    var err by remember { mutableStateOf<String?>(null) }
    var status by remember { mutableStateOf("Getting code from Google...") }

    LaunchedEffect(Unit) {
        TvOAuthClient.requestDeviceCode().onSuccess { s ->
            session = s; status = "Tap Continue to sign in via Chrome"
            while (true) {
                delay(s.intervalSec * 1000L)
                when (val r = TvOAuthClient.pollToken(s)) {
                    is PollResult.Success -> {
                        status = "Syncing YouTube data..."
                        GoogleAccountManager.onOAuthLoginSuccess(ctx, r.accessToken, r.refreshToken, r.expiresInSec, s.identity)
                        Toast.makeText(ctx, "YouTube Connected & Synced!", Toast.LENGTH_LONG).show()
                        onDismiss(); break
                    }
                    is PollResult.Expired -> { err = "Code expired. Try again."; break }
                    is PollResult.Error -> { err = r.message; break }
                    else -> Unit
                }
            }
        }.onFailure { err = it.message ?: "Failed to connect" }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Sign in to YouTube", fontWeight = FontWeight.Bold) },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                if (err != null) Text(err!!, color = MaterialTheme.colorScheme.error)
                else if (session == null) CircularProgressIndicator()
                else {
                    Text(session!!.userCode, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Text(status, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
                }
            }
        },
        confirmButton = {
            session?.let { s ->
                Button(onClick = {
                    val u = "${s.verificationUrl}?user_code=${Uri.encode(s.userCode)}"
                    CustomTabsIntent.Builder().setShowTitle(true).build().launchUrl(ctx, Uri.parse(u))
                }) { Text("Continue with Google") }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun GoogleSignInRequiredScreen(title: String, subtitle: String, onBack: (() -> Unit)? = null) {
    var loginOpen by rememberSaveable { mutableStateOf(false) }
    Box(Modifier.fillMaxSize().padding(24.dp), Alignment.Center) {
        Column(Modifier.fillMaxWidth().widthIn(max = 360.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Icon(Icons.Outlined.AccountCircle, null, Modifier.size(64.dp), tint = MaterialTheme.colorScheme.primary)
            Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            Button({ loginOpen = true }, Modifier.fillMaxWidth().height(48.dp), shape = RoundedCornerShape(12.dp)) { Text("Sign in to YouTube") }
            if (onBack != null) TextButton(onBack) { Text("Go back") }
        }
    }
    if (loginOpen) GoogleDeviceLoginDialog { loginOpen = false }
}
