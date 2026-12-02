package io.github.aedev.flow.data.auth

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

data class TvClientIdentity(val clientId: String, val clientSecret: String)

data class DeviceCodeSession(
    val identity: TvClientIdentity,
    val deviceCode: String,
    val userCode: String,
    val verificationUrl: String,
    val expiresInSec: Int,
    val intervalSec: Int,
)

sealed interface PollResult {
    data object Pending : PollResult
    data object SlowDown : PollResult
    data object Expired : PollResult
    data class Error(val message: String) : PollResult
    data class Success(val accessToken: String, val refreshToken: String?, val expiresInSec: Long) : PollResult
}

data class TvAccountProfile(val name: String, val email: String?, val channelHandle: String?, val avatarUrl: String?)

object TvOAuthClient {
    private const val TV_UA = "Mozilla/5.0 (PS4; Leanback Shell) Gecko/20100101 Firefox/65.0 LeanbackShell/01.00.01.75 Sony PS4/ (PS4, , no, CH)"
    private const val SCOPE = "http://gdata.youtube.com https://www.googleapis.com/auth/youtube-paid-content"

    suspend fun requestDeviceCode(): Result<DeviceCodeSession> = withContext(Dispatchers.IO) {
        runCatching {
            val id = fetchTvClientIdentity()
            val body = JSONObject()
                .put("client_id", id.clientId)
                .put("scope", SCOPE)
                .put("device_id", UUID.randomUUID().toString())
                .put("device_model", "ytlr::")
                .toString()
            val (_, text) = postJson("https://www.youtube.com/o/oauth2/device/code", body)
            val json = JSONObject(text)
            val deviceCode = json.optString("device_code")
            val userCode = json.optString("user_code")
            require(deviceCode.isNotBlank() && userCode.isNotBlank()) {
                json.optString("error_description").ifBlank { "Could not get login code from Google" }
            }
            DeviceCodeSession(
                identity = id,
                deviceCode = deviceCode,
                userCode = userCode,
                verificationUrl = json.optString("verification_url").ifBlank { "https://www.google.com/device" },
                expiresInSec = json.optInt("expires_in", 1800),
                intervalSec = json.optInt("interval", 5).coerceAtLeast(3),
            )
        }
    }

    suspend fun pollToken(session: DeviceCodeSession): PollResult = withContext(Dispatchers.IO) {
        runCatching {
            val body = JSONObject()
                .put("client_id", session.identity.clientId)
                .put("client_secret", session.identity.clientSecret)
                .put("code", session.deviceCode)
                .put("grant_type", "http://oauth.net/grant_type/device/1.0")
                .toString()
            val (_, text) = postJson("https://www.youtube.com/o/oauth2/token", body)
            val json = JSONObject(text)
            val access = json.optString("access_token")
            if (access.isNotBlank()) {
                return@withContext PollResult.Success(
                    accessToken = access,
                    refreshToken = json.optString("refresh_token").takeIf { it.isNotBlank() },
                    expiresInSec = json.optLong("expires_in", 3600L),
                )
            }
            when (json.optString("error")) {
                "authorization_pending" -> PollResult.Pending
                "slow_down" -> PollResult.SlowDown
                "expired_token" -> PollResult.Expired
                "access_denied" -> PollResult.Error("Sign-in cancelled on Google")
                else -> PollResult.Error(json.optString("error_description").ifBlank { json.optString("error", "Auth error") })
            }
        }.getOrElse { PollResult.Pending }
    }

    suspend fun refreshAccessToken(clientId: String, clientSecret: String, refreshToken: String): Pair<String, Long>? =
        withContext(Dispatchers.IO) {
            runCatching {
                val body = JSONObject()
                    .put("client_id", clientId)
                    .put("client_secret", clientSecret)
                    .put("refresh_token", refreshToken)
                    .put("grant_type", "refresh_token")
                    .toString()
                val (_, text) = postJson("https://www.youtube.com/o/oauth2/token", body)
                val json = JSONObject(text)
                val token = json.optString("access_token").takeIf { it.isNotBlank() } ?: return@runCatching null
                token to json.optLong("expires_in", 3600L)
            }.getOrNull()
        }

    suspend fun fetchAccountProfile(accessToken: String): TvAccountProfile? = withContext(Dispatchers.IO) {
        runCatching {
            val ctx = JSONObject().put("client", JSONObject().put("clientName", "TVHTML5").put("clientVersion", "7.20260213.00.00").put("hl", "en").put("gl", "IN"))
            val body = JSONObject().put("context", ctx).toString()
            val (_, text) = postJson(
                "https://youtubei.googleapis.com/youtubei/v1/account/account_menu?prettyPrint=false",
                body,
                mapOf("Authorization" to "Bearer $accessToken", "X-YouTube-Client-Name" to "7", "X-YouTube-Client-Version" to "7.20260213.00.00"),
            )
            findHeader(JSONObject(text))?.let { h ->
                val name = runsText(h.optJSONObject("accountName")).ifBlank { "YouTube Account" }
                val email = runsText(h.optJSONObject("email")).takeIf { it.isNotBlank() }
                val handle = runsText(h.optJSONObject("channelHandle")).takeIf { it.isNotBlank() }
                val thumbs = h.optJSONObject("accountPhoto")?.optJSONArray("thumbnails")
                val avatar = thumbs?.optJSONObject(thumbs.length() - 1)?.optString("url")?.takeIf { it.isNotBlank() }
                return@runCatching TvAccountProfile(name, email, handle, avatar)
            }
            null
        }.getOrNull()
    }

    private fun fetchTvClientIdentity(): TvClientIdentity {
        val html = getText("https://www.youtube.com/tv")
        extractIdentity(html)?.let { return it }
        val cleanHtml = html.replace("\\/", "/")
        val scripts = Regex("""["']((?:https://www\.youtube\.com)?/s/[^"'\s]+\.js[^"'\s]*)["']""")
            .findAll(cleanHtml).map { it.groupValues[1] }.distinct().toList()
        for (src in scripts.take(5)) {
            val url = if (src.startsWith("http")) src else "https://www.youtube.com$src"
            val js = runCatching { getText(url) }.getOrNull() ?: continue
            extractIdentity(js)?.let { return it }
        }
        return TvClientIdentity("861556708454-d6dlm3lh05idd8npek18k6be8ba3oc68.apps.googleusercontent.com", "SboVhoG9s0rNafixCSGGKXAT")
    }

    private fun extractIdentity(js: String): TvClientIdentity? {
        Regex("""clientId\s*:\s*["']([^"']+\.apps\.googleusercontent\.com)["']\s*,\s*[a-zA-Z0-9_$]+\s*:\s*["']([a-zA-Z0-9_-]{16,})["']""")
            .find(js)?.let { return TvClientIdentity(it.groupValues[1], it.groupValues[2]) }
        Regex("""clientId\s*:\s*["']([^"']+\.apps\.googleusercontent\.com)["'][\s\S]{0,220}?clientSecret\s*:\s*["']([^"']+)["']""")
            .find(js)?.let { return TvClientIdentity(it.groupValues[1], it.groupValues[2]) }
        Regex("""clientSecret\s*:\s*["']([^"']+)["'][\s\S]{0,220}?clientId\s*:\s*["']([^"']+\.apps\.googleusercontent\.com)["']""")
            .find(js)?.let { return TvClientIdentity(it.groupValues[2], it.groupValues[1]) }
        Regex("""["']([0-9]{10,}-[a-zA-Z0-9_-]+\.apps\.googleusercontent\.com)["']""").findAll(js).forEach { m ->
            val start = (m.range.first - 260).coerceAtLeast(0)
            val end = (m.range.last + 260).coerceAtMost(js.length)
            val slice = js.substring(start, end)
            val sec = Regex("""["'](GOCSPX-[a-zA-Z0-9_-]+)["']""").find(slice)?.groupValues?.get(1)
                ?: Regex("""(?:clientSecret|client_secret|secret)["']?\s*[:=]\s*["']([a-zA-Z0-9_-]{16,})["']""", RegexOption.IGNORE_CASE).find(slice)?.groupValues?.get(1)
            if (!sec.isNullOrBlank()) return TvClientIdentity(m.groupValues[1], sec)
        }
        return null
    }

    private fun findHeader(node: Any?): JSONObject? = when (node) {
        is JSONObject -> node.optJSONObject("activeAccountHeaderRenderer") ?: node.keys().asSequence().firstNotNullOfOrNull { findHeader(node.opt(it)) }
        is JSONArray -> (0 until node.length()).firstNotNullOfOrNull { findHeader(node.opt(it)) }
        else -> null
    }

    private fun runsText(obj: JSONObject?): String {
        if (obj == null) return ""
        val runs = obj.optJSONArray("runs") ?: return obj.optString("simpleText")
        return buildString { for (i in 0 until runs.length()) append(runs.optJSONObject(i)?.optString("text").orEmpty()) }
    }

    private fun getText(url: String): String {
        val c = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000; readTimeout = 15_000
            setRequestProperty("User-Agent", TV_UA)
        }
        return try { c.inputStream.bufferedReader().use { it.readText() } } finally { c.disconnect() }
    }

    private fun postJson(url: String, body: String, extra: Map<String, String> = emptyMap()): Pair<Int, String> {
        val c = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"; doOutput = true; connectTimeout = 15_000; readTimeout = 15_000
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("User-Agent", TV_UA)
            extra.forEach { (k, v) -> setRequestProperty(k, v) }
        }
        return try {
            c.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            val code = c.responseCode
            val stream = if (code in 200..299) c.inputStream else (c.errorStream ?: c.inputStream)
            code to stream.bufferedReader().use { it.readText() }
        } finally { c.disconnect() }
    }
}
