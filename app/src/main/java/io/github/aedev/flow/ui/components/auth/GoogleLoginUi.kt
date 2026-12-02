package io.github.aedev.flow.ui.components.auth

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.ManageAccounts
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import io.github.aedev.flow.data.auth.*
import io.github.aedev.flow.ui.components.settings.SettingsPage
import io.github.aedev.flow.ui.components.shared.FlowNavRow
import io.github.aedev.flow.ui.components.shared.FlowSectionHeader
import io.github.aedev.flow.ui.components.shared.quickactions.QuickActionRow
import io.github.aedev.flow.ui.components.shared.quickactions.QuickActionsGroup
import io.github.aedev.flow.ui.components.shared.quickactions.QuickActionsSheet
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@Composable
fun GoogleAccountAvatar(account: GoogleAccountState, size: Dp = 32.dp) {
    Surface(modifier = Modifier.size(size), shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer, contentColor = MaterialTheme.colorScheme.onPrimaryContainer) {
        Box(contentAlignment = Alignment.Center) {
            if (!account.avatarUrl.isNullOrBlank()) {
                AsyncImage(model = account.avatarUrl, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            } else if (account.isLoggedIn && account.name.isNotBlank()) {
                Text(account.name.trim().first().uppercase(), style = if (size >= 56.dp) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            } else {
                Icon(Icons.Outlined.AccountCircle, contentDescription = null, modifier = Modifier.size(size * 0.72f))
            }
        }
    }
}

@Composable
fun GoogleAccountTopBarAction(withSettings: Boolean, onOpenSettings: () -> Unit, onOpenAccountPage: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val account by GoogleAccountManager.state.collectAsState()
    var sheetOpen by rememberSaveable { mutableStateOf(false) }
    var loginOpen by rememberSaveable { mutableStateOf(false) }

    IconButton(onClick = { sheetOpen = true }) { GoogleAccountAvatar(account = account, size = 32.dp) }

    if (sheetOpen) {
        QuickActionsSheet(onDismiss = { sheetOpen = false }) { sheet ->
            FlowSectionHeader(text = "Google Account")
            if (account.isLoggedIn) {
                Surface(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp), shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                    Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        GoogleAccountAvatar(account = account, size = 48.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(account.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(account.channelHandle ?: account.email ?: "Signed in to YouTube", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                QuickActionsGroup(title = null, rows = listOf(
                    QuickActionRow("account.manage") { s -> FlowNavRow(title = "Manage Google Account", onClick = { sheet.close(); onOpenAccountPage() }, leadingIcon = Icons.Outlined.ManageAccounts, shape = s) },
                    QuickActionRow("account.refresh") { s -> FlowNavRow(title = if (account.isRefreshing) "Syncing..." else "Refresh Account", onClick = { scope.launch { GoogleAccountManager.refreshAccountInfo(context); Toast.makeText(context, "Account synced", Toast.LENGTH_SHORT).show() } }, showChevron = false, leadingIcon = Icons.Outlined.Refresh, shape = s) },
                    QuickActionRow("account.signout") { s -> FlowNavRow(title = "Sign out", onClick = { sheet.close(); GoogleAccountManager.signOut(context); Toast.makeText(context, "Signed out", Toast.LENGTH_SHORT).show() }, showChevron = false, leadingIcon = Icons.Outlined.Person, shape = s) },
                ))
            } else {
                QuickActionsGroup(title = null, rows = listOf(
                    QuickActionRow("account.signin") { s -> FlowNavRow(title = "Sign in with Google", supportingText = "Quick 1-tap device sign-in (no password needed)", onClick = { sheet.close(); loginOpen = true }, leadingIcon = Icons.Outlined.AccountCircle, shape = s) },
                ))
            }
            if (withSettings) {
                Spacer(Modifier.height(12.dp))
                QuickActionsGroup(title = null, rows = listOf(
                    QuickActionRow("account.settings") { s -> FlowNavRow(title = "Settings", onClick = { sheet.close(); onOpenSettings() }, leadingIcon = Icons.Outlined.Settings, shape = s) },
                ))
            }
            Spacer(Modifier.height(16.dp))
        }
    }
    if (loginOpen) GoogleDeviceLoginDialog(onDismiss = { loginOpen = false })
}

@Composable
fun GoogleAccountScreen(onBack: (() -> Unit)?) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val account by GoogleAccountManager.state.collectAsState()
    var loginOpen by rememberSaveable { mutableStateOf(false) }

    SettingsPage(title = "Google Account", onBack = onBack) {
        item("google_account.card") {
            Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    GoogleAccountAvatar(account = account, size = 72.dp)
                    if (account.isLoggedIn) {
                        Text(account.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                        val detail = listOfNotNull(account.channelHandle, account.email).joinToString(" • ")
                        if (detail.isNotEmpty()) Text(detail, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        FilledTonalButton(onClick = { scope.launch { GoogleAccountManager.refreshAccountInfo(context); Toast.makeText(context, "Account refreshed", Toast.LENGTH_SHORT).show() } }, modifier = Modifier.fillMaxWidth()) {
                            Text(if (account.isRefreshing) "Refreshing..." else "Refresh Account")
                        }
                        OutlinedButton(onClick = { GoogleAccountManager.signOut(context); Toast.makeText(context, "Signed out", Toast.LENGTH_SHORT).show() }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)) {
                            Text("Sign out")
                        }
                    } else {
                        Text("Sign in to Asar Tube", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                        Text("Link your Google Account in 3 easy steps — no password typing required.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                        Button(onClick = { loginOpen = true }, modifier = Modifier.fillMaxWidth()) { Text("Sign in with Google") }
                    }
                }
            }
        }
    }
    if (loginOpen) GoogleDeviceLoginDialog(onDismiss = { loginOpen = false })
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoogleDeviceLoginDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val account by GoogleAccountManager.state.collectAsState()
    var session by remember { mutableStateOf<DeviceCodeSession?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var signedIn by remember { mutableStateOf(false) }
    var retryKey by remember { mutableIntStateOf(0) }

    LaunchedEffect(retryKey) {
        session = null; errorMsg = null; signedIn = false
        val res = TvOAuthClient.requestDeviceCode()
        val s = res.getOrElse { errorMsg = it.message ?: "Failed to connect to Google"; return@LaunchedEffect }
        session = s
        var waitMs = s.intervalSec * 1000L
        while (isActive) {
            delay(waitMs)
            when (val r = TvOAuthClient.pollToken(s)) {
                PollResult.Pending -> Unit
                PollResult.SlowDown -> waitMs += 5000L
                PollResult.Expired -> { errorMsg = "Code expired. Tap retry for a new code."; break }
                is PollResult.Error -> { errorMsg = r.message; break }
                is PollResult.Success -> {
                    GoogleAccountManager.onOAuthLoginSuccess(context, r.accessToken, r.refreshToken, r.expiresInSec, s.identity)
                    signedIn = true
                    delay(1600L)
                    onDismiss()
                    break
                }
            }
        }
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(modifier = Modifier.fillMaxSize()) {
                TopAppBar(
                    title = { Text("Sign in with Google") },
                    navigationIcon = { IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, contentDescription = "Close") } },
                )
                Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    when {
                        signedIn -> Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Color(0xFF4CAF50), modifier = Modifier.size(72.dp))
                            Text("You're signed in!", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                            if (account.name.isNotBlank()) Text(account.name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        errorMsg != null -> Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            Text(errorMsg!!, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.error)
                            Button(onClick = { retryKey++ }) { Text("Try Again") }
                        }
                        session == null -> Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            CircularProgressIndicator()
                            Text("Preparing Google sign-in...", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        else -> {
                            val s = session!!
                            val prettyCode = s.userCode.replace("-", " ")
                            Column(modifier = Modifier.fillMaxWidth().widthIn(max = 420.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(18.dp)) {
                                Text("Connect Asar Tube to Google", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                                Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                                    Column(modifier = Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text("YOUR DEVICE CODE", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Text(prettyCode, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, fontFamily = FontFamily.Monospace, letterSpacing = 3.sp)
                                            IconButton(onClick = { copyCode(context, s.userCode) }) {
                                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy")
                                            }
                                        }
                                    }
                                }
                                Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("1. Tap Continue with Google below", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("2. Confirm the pre-filled code & pick your Gmail", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("3. Tap Connect and return to Asar Tube", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Button(
                                    onClick = {
                                        copyCode(context, s.userCode)
                                        val sep = if (s.verificationUrl.contains("?")) "&" else "?"
                                        openCustomTab(context, "${s.verificationUrl}${sep}user_code=${Uri.encode(s.userCode)}")
                                    },
                                    modifier = Modifier.fillMaxWidth().height(52.dp),
                                    shape = RoundedCornerShape(14.dp),
                                ) {
                                    Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Continue with Google", fontWeight = FontWeight.SemiBold)
                                }
                                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainer) {
                                    Row(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                        Text("Waiting for Google...", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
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

private fun copyCode(context: Context, code: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    cm?.setPrimaryClip(ClipData.newPlainText("Google Code", code))
    Toast.makeText(context, "Code copied: $code", Toast.LENGTH_SHORT).show()
}

private fun openCustomTab(context: Context, url: String) {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        putExtras(Bundle().apply { putBinder("android.support.customtabs.extra.SESSION", null) })
    }
    runCatching { context.startActivity(intent) }.onFailure {
        Toast.makeText(context, "Open $url in browser", Toast.LENGTH_LONG).show()
    }
}

@Composable
fun GoogleSignInRequiredScreen(title: String, subtitle: String, onBack: (() -> Unit)? = null) {
    var loginOpen by rememberSaveable { mutableStateOf(false) }
    Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier.fillMaxWidth().widthIn(max = 360.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Icon(Icons.Outlined.AccountCircle, contentDescription = null, modifier = Modifier.size(64.dp), tint = MaterialTheme.colorScheme.primary)
            Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            Spacer(Modifier.height(4.dp))
            Button(onClick = { loginOpen = true }, modifier = Modifier.fillMaxWidth().height(48.dp), shape = RoundedCornerShape(12.dp)) {
                Text("Sign in with Google", fontWeight = FontWeight.SemiBold)
            }
            if (onBack != null) {
                TextButton(onClick = onBack) { Text("Go back") }
            }
        }
    }
    if (loginOpen) GoogleDeviceLoginDialog(onDismiss = { loginOpen = false })
}
