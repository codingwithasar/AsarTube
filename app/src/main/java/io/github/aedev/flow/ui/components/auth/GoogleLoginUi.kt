package io.github.aedev.flow.ui.components.auth

import android.annotation.SuppressLint
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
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
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import io.github.aedev.flow.data.auth.GoogleAccountManager
import io.github.aedev.flow.data.auth.GoogleAccountState
import io.github.aedev.flow.ui.components.settings.SettingsPage
import io.github.aedev.flow.ui.components.shared.FlowNavRow
import io.github.aedev.flow.ui.components.shared.FlowSectionHeader
import io.github.aedev.flow.ui.components.shared.quickactions.QuickActionRow
import io.github.aedev.flow.ui.components.shared.quickactions.QuickActionsGroup
import io.github.aedev.flow.ui.components.shared.quickactions.QuickActionsSheet
import kotlinx.coroutines.launch

private const val GOOGLE_LOGIN_URL =
    "https://accounts.google.com/ServiceLogin?service=youtube&uilel=3&passive=true&continue=https%3A%2F%2Fwww.youtube.com%2Fsignin%3Faction_handle_signin%3Dtrue%26app%3Dm%26hl%3Den%26next%3Dhttps%253A%252F%252Fm.youtube.com%252F&hl=en"

@Composable
fun GoogleAccountAvatar(account: GoogleAccountState, size: Dp = 32.dp) {
    Surface(
        modifier = Modifier.size(size),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
    ) {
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
                    QuickActionRow("account.manage") { shape -> FlowNavRow(title = "Manage Google Account", onClick = { sheet.close(); onOpenAccountPage() }, leadingIcon = Icons.Outlined.ManageAccounts, shape = shape) },
                    QuickActionRow("account.refresh") { shape -> FlowNavRow(title = if (account.isRefreshing) "Syncing..." else "Refresh Account", onClick = { scope.launch { GoogleAccountManager.refreshAccountInfo(context); Toast.makeText(context, "Account synced", Toast.LENGTH_SHORT).show() } }, showChevron = false, leadingIcon = Icons.Outlined.Refresh, shape = shape) },
                    QuickActionRow("account.signout") { shape -> FlowNavRow(title = "Sign out", onClick = { sheet.close(); GoogleAccountManager.signOut(context); Toast.makeText(context, "Signed out", Toast.LENGTH_SHORT).show() }, showChevron = false, leadingIcon = Icons.Outlined.Person, shape = shape) },
                ))
            } else {
                QuickActionsGroup(title = null, rows = listOf(
                    QuickActionRow("account.signin") { shape -> FlowNavRow(title = "Sign in with Google", supportingText = "Sync subscriptions, history & recommendations", onClick = { sheet.close(); loginOpen = true }, leadingIcon = Icons.Outlined.AccountCircle, shape = shape) },
                ))
            }
            if (withSettings) {
                Spacer(Modifier.height(12.dp))
                QuickActionsGroup(title = null, rows = listOf(
                    QuickActionRow("account.settings") { shape -> FlowNavRow(title = "Settings", onClick = { sheet.close(); onOpenSettings() }, leadingIcon = Icons.Outlined.Settings, shape = shape) },
                ))
            }
            Spacer(Modifier.height(16.dp))
        }
    }
    if (loginOpen) GoogleWebViewLoginDialog(onDismiss = { loginOpen = false })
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
                        Text("Sign in with your Google Account to sync your YouTube subscriptions, watch history, liked videos, and personalized feed.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Button(onClick = { loginOpen = true }, modifier = Modifier.fillMaxWidth()) { Text("Sign in with Google") }
                    }
                }
            }
        }
    }
    if (loginOpen) GoogleWebViewLoginDialog(onDismiss = { loginOpen = false })
}

@OptIn(ExperimentalMaterial3Api::class)
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun GoogleWebViewLoginDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var progress by remember { mutableIntStateOf(0) }
    var captured by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnBackPress = true, dismissOnClickOutside = false)) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(modifier = Modifier.fillMaxSize()) {
                TopAppBar(
                    title = { Text("Sign in with Google", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    navigationIcon = { IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, contentDescription = "Close") } },
                )
                if (progress in 1..99) LinearProgressIndicator(progress = { progress / 100f }, modifier = Modifier.fillMaxWidth())
                AndroidView(modifier = Modifier.fillMaxSize(), factory = { ctx ->
                    WebView(ctx).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.databaseEnabled = true
                        settings.useWideViewPort = true
                        settings.loadWithOverviewMode = true
                        settings.userAgentString = settings.userAgentString.replace("; wv", "").replace("Version/4.0 ", "")
                        val cm = CookieManager.getInstance()
                        cm.setAcceptCookie(true)
                        cm.setAcceptThirdPartyCookies(this, true)
                        webChromeClient = object : WebChromeClient() {
                            override fun onProgressChanged(view: WebView?, newProgress: Int) { progress = newProgress }
                        }
                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean = false
                            override fun onPageFinished(view: WebView?, url: String?) {
                                super.onPageFinished(view, url)
                                val u = url.orEmpty()
                                if (captured) return
                                cm.flush()
                                val combined = listOf(cm.getCookie("https://www.youtube.com").orEmpty(), cm.getCookie("https://m.youtube.com").orEmpty()).filter { it.isNotBlank() }.joinToString("; ")
                                val onYouTube = u.contains("youtube.com") && !u.contains("accounts.google.com")
                                if (onYouTube && (combined.contains("SAPISID=") || combined.contains("__Secure-3PAPISID="))) {
                                    captured = true
                                    view?.evaluateJavascript("(function(){try{return (window.ytcfg && window.ytcfg.get('DATASYNC_ID')) || '';}catch(e){return '';}})()") { rawSyncId ->
                                        val syncId = rawSyncId?.trim('"')?.takeIf { it.isNotBlank() && it != "null" }
                                        scope.launch {
                                            if (GoogleAccountManager.onLoginSuccess(context, combined, syncId)) {
                                                Toast.makeText(context, "Signed in to Asar Tube!", Toast.LENGTH_SHORT).show()
                                                onDismiss()
                                            } else captured = false
                                        }
                                    }
                                }
                            }
                        }
                        loadUrl(GOOGLE_LOGIN_URL)
                    }
                })
            }
        }
    }
}
