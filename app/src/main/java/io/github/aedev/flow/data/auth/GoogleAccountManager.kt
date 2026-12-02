package io.github.aedev.flow.data.auth

import android.content.Context
import android.webkit.CookieManager
import io.github.aedev.flow.innertube.YouTube
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class GoogleAccountState(
    val isLoggedIn: Boolean = false,
    val name: String = "",
    val email: String? = null,
    val channelHandle: String? = null,
    val avatarUrl: String? = null,
    val isRefreshing: Boolean = false,
)

object GoogleAccountManager {
    private const val PREFS = "asar_google_account"
    private const val K_ACCESS = "oauth_access"
    private const val K_REFRESH = "oauth_refresh"
    private const val K_EXPIRES = "oauth_expires"
    private const val K_CID = "oauth_cid"
    private const val K_CSEC = "oauth_csec"
    private const val K_COOKIE = "cookie"
    private const val K_SYNC = "data_sync_id"
    private const val K_NAME = "name"
    private const val K_EMAIL = "email"
    private const val K_HANDLE = "handle"
    private const val K_AVATAR = "avatar"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _state = MutableStateFlow(GoogleAccountState())
    val state: StateFlow<GoogleAccountState> = _state.asStateFlow()

    fun initialize(context: Context) {
        val app = context.applicationContext
        val p = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val access = p.getString(K_ACCESS, null)
        val cookie = p.getString(K_COOKIE, null)
        when {
            !access.isNullOrBlank() -> {
                YouTube.oauthAccessToken = access
                YouTube.useLoginForBrowse = true
                restoreState(p)
                scope.launch { refreshAccountInfo(app) }
            }
            !cookie.isNullOrBlank() && cookie.contains("SAPISID=") -> {
                YouTube.cookie = cookie
        YouTube.useLoginForBrowse = !cookie.isNullOrBlank()
                YouTube.dataSyncId = p.getString(K_SYNC, null)
                YouTube.useLoginForBrowse = true
                restoreState(p)
                scope.launch { refreshAccountInfo(app) }
            }
        }
    }

    suspend fun onOAuthLoginSuccess(
        context: Context,
        accessToken: String,
        refreshToken: String?,
        expiresInSec: Long,
        identity: TvClientIdentity,
    ) = withContext(Dispatchers.IO) {
        val app = context.applicationContext
        val expiresAt = System.currentTimeMillis() + (expiresInSec - 120L).coerceAtLeast(60L) * 1000L
        app.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(K_ACCESS, accessToken)
            .putString(K_REFRESH, refreshToken)
            .putLong(K_EXPIRES, expiresAt)
            .putString(K_CID, identity.clientId)
            .putString(K_CSEC, identity.clientSecret)
            .remove(K_COOKIE)
            .apply()
        YouTube.cookie = null
        YouTube.useLoginForBrowse = false
        YouTube.oauthAccessToken = accessToken
        YouTube.useLoginForBrowse = true
        _state.value = GoogleAccountState(isLoggedIn = true, name = "YouTube Account", isRefreshing = true)
        refreshAccountInfo(app)
    }

    suspend fun onLoginSuccess(context: Context, rawCookie: String, dataSyncId: String? = null): Boolean =
        withContext(Dispatchers.IO) {
            val map = LinkedHashMap<String, String>()
            rawCookie.split(";").forEach { part ->
                val i = part.indexOf('=')
                if (i > 0) {
                    val k = part.substring(0, i).trim(); val v = part.substring(i + 1).trim()
                    if (k.isNotEmpty() && v.isNotEmpty()) map[k] = v
                }
            }
            val sap = map["SAPISID"] ?: map["__Secure-3PAPISID"] ?: map["__Secure-1PAPISID"] ?: return@withContext false
            map.putIfAbsent("SAPISID", sap)
            val norm = map.entries.joinToString("; ") { "${it.key}=${it.value}" }
            val app = context.applicationContext
            app.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putString(K_COOKIE, norm).putString(K_SYNC, dataSyncId).remove(K_ACCESS).remove(K_REFRESH).apply()
            YouTube.oauthAccessToken = null
            YouTube.cookie = norm
            YouTube.dataSyncId = dataSyncId
            YouTube.useLoginForBrowse = true
            _state.value = GoogleAccountState(isLoggedIn = true, name = "YouTube Account", isRefreshing = true)
            refreshAccountInfo(app)
            true
        }

    suspend fun refreshAccountInfo(context: Context): String = withContext(Dispatchers.IO) {
        val app = context.applicationContext
        val p = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (!_state.value.isLoggedIn) return@withContext "Not signed in"
        _state.value = _state.value.copy(isRefreshing = true)

        var access = p.getString(K_ACCESS, null)
        val refresh = p.getString(K_REFRESH, null)
        val expires = p.getLong(K_EXPIRES, 0L)
        if (!access.isNullOrBlank() && !refresh.isNullOrBlank() && System.currentTimeMillis() >= expires) {
            val cid = p.getString(K_CID, null); val csec = p.getString(K_CSEC, null)
            if (!cid.isNullOrBlank() && !csec.isNullOrBlank()) {
                TvOAuthClient.refreshAccessToken(cid, csec, refresh)?.let { (newTok, exp) ->
                    access = newTok
                    val newExp = System.currentTimeMillis() + (exp - 120L).coerceAtLeast(60L) * 1000L
                    p.edit().putString(K_ACCESS, newTok).putLong(K_EXPIRES, newExp).apply()
                    YouTube.oauthAccessToken = newTok
                }
            }
        }

        val cookie = p.getString(K_COOKIE, null)
        var syncMsg = "Account synced"
        if (!access.isNullOrBlank()) {
            val (subs, hist) = TvAccountSync.syncAll(app, access!!)
            syncMsg = "Synced: $subs channels, $hist history"
        } else if (!cookie.isNullOrBlank()) {
            val (subs, hist) = TvAccountSync.syncAllWithCookie(app, cookie)
            syncMsg = "Synced: $subs channels, $hist history"
        }
        val profile = when {
            !access.isNullOrBlank() -> TvOAuthClient.fetchAccountProfile(access!!)
            !cookie.isNullOrBlank() -> TvAccountSync.fetchAccountProfileWithCookie(cookie)
            else -> YouTube.accountInfo().getOrNull()?.let { TvAccountProfile(it.name, it.email, it.channelHandle, it.thumbnailUrl) }
        }
        if (profile != null) {
            p.edit().putString(K_NAME, profile.name).putString(K_EMAIL, profile.email)
                .putString(K_HANDLE, profile.channelHandle).putString(K_AVATAR, profile.avatarUrl).apply()
            _state.value = GoogleAccountState(true, profile.name.ifBlank { "YouTube Account" }, profile.email, profile.channelHandle, profile.avatarUrl, false)
        } else {
            _state.value = _state.value.copy(name = p.getString(K_NAME, null).orEmpty().ifBlank { "YouTube Account" }, isRefreshing = false)
        }
        syncMsg
    }

    fun signOut(context: Context) {
        YouTube.oauthAccessToken = null
        YouTube.cookie = null
        YouTube.useLoginForBrowse = false
        YouTube.dataSyncId = null
        YouTube.useLoginForBrowse = false
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().clear().apply()
        runCatching { CookieManager.getInstance().removeAllCookies(null); CookieManager.getInstance().flush() }
        _state.value = GoogleAccountState(isLoggedIn = false)
    }

    private fun restoreState(p: android.content.SharedPreferences) {
        _state.value = GoogleAccountState(
            isLoggedIn = true,
            name = p.getString(K_NAME, null).orEmpty().ifBlank { "YouTube Account" },
            email = p.getString(K_EMAIL, null),
            channelHandle = p.getString(K_HANDLE, null),
            avatarUrl = p.getString(K_AVATAR, null),
        )
    }
}
