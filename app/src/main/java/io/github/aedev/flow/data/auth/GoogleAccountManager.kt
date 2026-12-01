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
    private const val PREFS_NAME = "asar_google_account"
    private const val KEY_COOKIE = "cookie"
    private const val KEY_DATA_SYNC_ID = "data_sync_id"
    private const val KEY_NAME = "name"
    private const val KEY_EMAIL = "email"
    private const val KEY_HANDLE = "handle"
    private const val KEY_AVATAR = "avatar"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _state = MutableStateFlow(GoogleAccountState())
    val state: StateFlow<GoogleAccountState> = _state.asStateFlow()

    fun initialize(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val cookie = prefs.getString(KEY_COOKIE, null)
        val dataSyncId = prefs.getString(KEY_DATA_SYNC_ID, null)
        if (!cookie.isNullOrBlank() && cookie.contains("SAPISID=")) {
            applyToInnerTube(cookie, dataSyncId)
            _state.value = GoogleAccountState(
                isLoggedIn = true,
                name = prefs.getString(KEY_NAME, null).orEmpty().ifBlank { "YouTube Account" },
                email = prefs.getString(KEY_EMAIL, null),
                channelHandle = prefs.getString(KEY_HANDLE, null),
                avatarUrl = prefs.getString(KEY_AVATAR, null),
            )
            scope.launch { refreshAccountInfo(context.applicationContext) }
        }
    }

    suspend fun onLoginSuccess(context: Context, rawCookie: String, dataSyncId: String? = null): Boolean =
        withContext(Dispatchers.IO) {
            val normalized = normalizeCookie(rawCookie) ?: return@withContext false
            val cleanSyncId = dataSyncId?.takeIf { it.isNotBlank() }
            applyToInnerTube(normalized, cleanSyncId)
            val appCtx = context.applicationContext
            appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
                .putString(KEY_COOKIE, normalized)
                .putString(KEY_DATA_SYNC_ID, cleanSyncId)
                .apply()
            _state.value = _state.value.copy(
                isLoggedIn = true,
                name = _state.value.name.ifBlank { "YouTube Account" },
                isRefreshing = true,
            )
            refreshAccountInfo(appCtx)
            true
        }

    suspend fun refreshAccountInfo(context: Context) = withContext(Dispatchers.IO) {
        if (!_state.value.isLoggedIn) return@withContext
        _state.value = _state.value.copy(isRefreshing = true)
        val info = YouTube.accountInfo().getOrNull()
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (info != null) {
            prefs.edit()
                .putString(KEY_NAME, info.name)
                .putString(KEY_EMAIL, info.email)
                .putString(KEY_HANDLE, info.channelHandle)
                .putString(KEY_AVATAR, info.thumbnailUrl)
                .apply()
            _state.value = GoogleAccountState(
                isLoggedIn = true,
                name = info.name.ifBlank { "YouTube Account" },
                email = info.email,
                channelHandle = info.channelHandle,
                avatarUrl = info.thumbnailUrl,
                isRefreshing = false,
            )
        } else {
            _state.value = _state.value.copy(
                name = prefs.getString(KEY_NAME, null).orEmpty().ifBlank { "YouTube Account" },
                isRefreshing = false,
            )
        }
    }

    fun signOut(context: Context) {
        YouTube.cookie = null
        YouTube.dataSyncId = null
        YouTube.useLoginForBrowse = false
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().clear().apply()
        runCatching {
            CookieManager.getInstance().removeAllCookies(null)
            CookieManager.getInstance().flush()
        }
        _state.value = GoogleAccountState(isLoggedIn = false)
    }

    private fun applyToInnerTube(cookie: String, dataSyncId: String?) {
        YouTube.cookie = cookie
        YouTube.dataSyncId = dataSyncId
        YouTube.useLoginForBrowse = true
    }

    private fun normalizeCookie(raw: String): String? {
        val map = LinkedHashMap<String, String>()
        raw.split(";").forEach { part ->
            val idx = part.indexOf('=')
            if (idx > 0) {
                val k = part.substring(0, idx).trim()
                val v = part.substring(idx + 1).trim()
                if (k.isNotEmpty() && v.isNotEmpty()) map[k] = v
            }
        }
        val sapisid = map["SAPISID"] ?: map["__Secure-3PAPISID"] ?: map["__Secure-1PAPISID"] ?: return null
        map.putIfAbsent("SAPISID", sapisid)
        return map.entries.joinToString("; ") { "${it.key}=${it.value}" }
    }
}
