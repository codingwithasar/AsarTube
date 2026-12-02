package io.github.aedev.flow.data.auth

import android.content.Context
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import io.github.aedev.flow.data.local.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

@EntryPoint
@InstallIn(SingletonComponent::class)
interface AccountSyncEntryPoint {
    fun subscriptionRepository(): SubscriptionRepository
    fun viewHistory(): ViewHistory
}

object TvAccountSync {
    private const val WEB_UA = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 Chrome/126.0.0.0 Safari/537.36"
    private const val ORIGIN = "https://www.youtube.com"

    suspend fun syncAllWithCookie(context: Context, cookie: String): Pair<Int, Int> = withContext(Dispatchers.IO) {
        val subs = syncSubscriptionsWithCookie(context, cookie)
        val hist = syncWatchHistoryWithCookie(context, cookie)
        subs to hist
    }

    suspend fun syncSubscriptionsWithCookie(context: Context, cookie: String): Int = withContext(Dispatchers.IO) {
        runCatching {
            val found = LinkedHashMap<String, ChannelSubscription>()
            for (id in listOf("FEchannels", "FEsubscriptions")) {
                browseWebWithCookie(cookie, id)?.let { collectChannels(it, found) }
                if (found.isNotEmpty()) break
            }
            if (found.isNotEmpty()) {
                EntryPointAccessors.fromApplication(context.applicationContext, AccountSyncEntryPoint::class.java)
                    .subscriptionRepository().subscribeAll(found.values)
            }
            found.size
        }.getOrDefault(0)
    }

    suspend fun syncWatchHistoryWithCookie(context: Context, cookie: String): Int = withContext(Dispatchers.IO) {
        runCatching {
            val json = browseWebWithCookie(cookie, "FEhistory") ?: return@runCatching 0
            val found = LinkedHashMap<String, VideoHistoryEntry>()
            collectHistory(json, found, System.currentTimeMillis())
            if (found.isNotEmpty()) {
                EntryPointAccessors.fromApplication(context.applicationContext, AccountSyncEntryPoint::class.java)
                    .viewHistory().bulkSaveHistoryEntries(found.values.toList())
            }
            found.size
        }.getOrDefault(0)
    }

    suspend fun fetchAccountProfileWithCookie(cookie: String): TvAccountProfile? = withContext(Dispatchers.IO) {
        runCatching {
            val raw = postYt(cookie, "https://www.youtube.com/youtubei/v1/account/account_menu?prettyPrint=false", "{}") ?: return@runCatching null
            findHeader(JSONObject(raw))?.let { h ->
                TvAccountProfile(
                    name = readText(h.optJSONObject("accountName")).ifBlank { "YouTube Account" },
                    email = readText(h.optJSONObject("email")).takeIf { it.isNotBlank() },
                    channelHandle = readText(h.optJSONObject("channelHandle")).takeIf { it.isNotBlank() },
                    avatarUrl = readThumb(h.optJSONObject("accountPhoto")).takeIf { it.isNotBlank() },
                )
            }
        }.getOrNull()
    }

    suspend fun syncAll(context: Context, accessToken: String): Pair<Int, Int> = withContext(Dispatchers.IO) {
        val subs = syncSubscriptions(context, accessToken)
        val hist = syncWatchHistory(context, accessToken)
        subs to hist
    }

    suspend fun syncSubscriptions(context: Context, accessToken: String): Int = withContext(Dispatchers.IO) {
        runCatching {
            val found = LinkedHashMap<String, ChannelSubscription>()
            for (id in listOf("FEchannels", "FEsubscriptions")) {
                browseTv(accessToken, id)?.let { collectChannels(it, found) }
                if (found.isNotEmpty()) break
            }
            if (found.isNotEmpty()) {
                EntryPointAccessors.fromApplication(context.applicationContext, AccountSyncEntryPoint::class.java)
                    .subscriptionRepository().subscribeAll(found.values)
            }
            found.size
        }.getOrDefault(0)
    }

    suspend fun syncWatchHistory(context: Context, accessToken: String): Int = withContext(Dispatchers.IO) {
        runCatching {
            val json = browseTv(accessToken, "FEhistory") ?: return@runCatching 0
            val found = LinkedHashMap<String, VideoHistoryEntry>()
            collectHistory(json, found, System.currentTimeMillis())
            if (found.isNotEmpty()) {
                EntryPointAccessors.fromApplication(context.applicationContext, AccountSyncEntryPoint::class.java)
                    .viewHistory().bulkSaveHistoryEntries(found.values.toList())
            }
            found.size
        }.getOrDefault(0)
    }

    private fun browseTv(accessToken: String, browseId: String): JSONObject? {
        val ctx = JSONObject().put("client", JSONObject().put("clientName", "TVHTML5").put("clientVersion", "7.20260213.00.00").put("hl", "en").put("gl", "IN"))
        val body = JSONObject().put("context", ctx).put("browseId", browseId).toString()
        val c = (URL("https://youtubei.googleapis.com/youtubei/v1/browse?prettyPrint=false").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"; doOutput = true; connectTimeout = 15000; readTimeout = 15000
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("User-Agent", "Mozilla/5.0 (PS4; Leanback Shell) Gecko/20100101 Firefox/65.0 LeanbackShell/01.00.01.75 Sony PS4/ (PS4, , no, CH)")
            setRequestProperty("Authorization", "Bearer $accessToken")
            setRequestProperty("X-YouTube-Client-Name", "7")
            setRequestProperty("X-YouTube-Client-Version", "7.20260213.00.00")
        }
        return try {
            c.outputStream.use { it.write(body.toByteArray()) }
            if (c.responseCode in 200..299) JSONObject(c.inputStream.bufferedReader().use { it.readText() }) else null
        } finally { c.disconnect() }
    }

    private fun sapisidHash(cookie: String): String? {
        val sap = Regex("(?:__Secure-3PAPISID|SAPISID)=([^;]+)").find(cookie)?.groupValues?.get(1) ?: return null
        val ts = System.currentTimeMillis() / 1000L
        val sha = MessageDigest.getInstance("SHA-1").digest("$ts $sap $ORIGIN".toByteArray())
            .joinToString("") { "%02x".format(it) }
        return "SAPISIDHASH ${ts}_$sha"
    }

    private fun browseWebWithCookie(cookie: String, browseId: String): JSONObject? {
        val body = JSONObject().put("browseId", browseId).toString()
        val raw = postYt(cookie, "https://www.youtube.com/youtubei/v1/browse?prettyPrint=false", body) ?: return null
        return JSONObject(raw)
    }

    private fun postYt(cookie: String, endpoint: String, extraJson: String): String? {
        val auth = sapisidHash(cookie) ?: return null
        val ctx = JSONObject().put("client", JSONObject().put("clientName", "WEB").put("clientVersion", "2.20260213.00.00").put("hl", "en").put("gl", "IN"))
        val payload = JSONObject(extraJson).put("context", ctx).toString()
        val c = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"; doOutput = true; connectTimeout = 15000; readTimeout = 15000
            setRequestProperty("Content-Type", "application/json"); setRequestProperty("User-Agent", WEB_UA)
            setRequestProperty("Cookie", cookie); setRequestProperty("Authorization", auth)
            setRequestProperty("Origin", ORIGIN); setRequestProperty("X-Origin", ORIGIN); setRequestProperty("X-Goog-AuthUser", "0")
        }
        return try {
            c.outputStream.use { it.write(payload.toByteArray()) }
            if (c.responseCode in 200..299) c.inputStream.bufferedReader().use { it.readText() } else null
        } finally { c.disconnect() }
    }

    private fun findHeader(node: Any?): JSONObject? = when (node) {
        is JSONObject -> node.optJSONObject("activeAccountHeaderRenderer") ?: node.keys().asSequence().firstNotNullOfOrNull { findHeader(node.opt(it)) }
        is JSONArray -> (0 until node.length()).firstNotNullOfOrNull { findHeader(node.opt(it)) }
        else -> null
    }

    private fun collectChannels(node: Any?, out: MutableMap<String, ChannelSubscription>) {
        when (node) {
            is JSONObject -> {
                val id = node.optJSONObject("navigationEndpoint")?.optJSONObject("browseEndpoint")?.optString("browseId")
                    ?.takeIf { it.startsWith("UC") && it.length >= 20 } ?: node.optString("channelId").takeIf { it.startsWith("UC") && it.length >= 20 }
                if (id != null && id !in out) {
                    val name = readText(node.optJSONObject("title")).ifBlank { readText(node.optJSONObject("displayName")) }.ifBlank { readText(node.optJSONObject("shortBylineText")) }
                    val thumb = readThumb(node.optJSONObject("thumbnail")).ifBlank { readThumb(node.optJSONObject("avatar")) }
                    if (name.isNotBlank()) out[id] = ChannelSubscription(channelId = id, channelName = name, channelThumbnail = thumb)
                }
                node.keys().forEach { collectChannels(node.opt(it), out) }
            }
            is JSONArray -> for (i in 0 until node.length()) collectChannels(node.opt(i), out)
        }
    }

    private fun collectHistory(node: Any?, out: MutableMap<String, VideoHistoryEntry>, baseTime: Long) {
        if (out.size >= 60) return
        when (node) {
            is JSONObject -> {
                val vid = node.optString("videoId").takeIf { it.length == 11 }
                    ?: node.optJSONObject("onSelectCommand")?.optJSONObject("watchEndpoint")?.optString("videoId")?.takeIf { it.length == 11 }
                    ?: node.optJSONObject("navigationEndpoint")?.optJSONObject("watchEndpoint")?.optString("videoId")?.takeIf { it.length == 11 }
                    ?: node.optJSONObject("contentId")?.optString("videoId")?.takeIf { it.length == 11 }
                if (vid != null && vid !in out) {
                    val meta = node.optJSONObject("metadata")?.optJSONObject("tileMetadataRenderer")
                    val title = readText(node.optJSONObject("title")).ifBlank { readText(meta?.optJSONObject("title")) }.ifBlank { readText(node.optJSONObject("headline")) }
                    if (title.isNotBlank()) {
                        val channel = readText(node.optJSONObject("shortBylineText")).ifBlank { readText(node.optJSONObject("longBylineText")) }
                        val thumb = readThumb(node.optJSONObject("thumbnail")).ifBlank { "https://i.ytimg.com/vi/$vid/hqdefault.jpg" }
                        val dur = parseDur(readText(node.optJSONObject("lengthText")))
                        out[vid] = VideoHistoryEntry(videoId = vid, position = if (dur > 0) dur / 2 else 0L, duration = dur, timestamp = baseTime - (out.size * 60000L), title = title, thumbnailUrl = thumb, channelName = channel, isShort = node.has("reelWatchEndpoint") || dur in 1L..61000L)
                    }
                }
                node.keys().forEach { collectHistory(node.opt(it), out, baseTime) }
            }
            is JSONArray -> for (i in 0 until node.length()) collectHistory(node.opt(i), out, baseTime)
        }
    }

    private fun parseDur(s: String): Long {
        val p = s.trim().split(":").mapNotNull { it.toLongOrNull() }
        return when (p.size) { 2 -> (p[0] * 60 + p[1]) * 1000L; 3 -> (p[0] * 3600 + p[1] * 60 + p[2]) * 1000L; else -> 0L }
    }

    private fun readText(o: JSONObject?): String {
        if (o == null) return ""
        val s = o.optString("simpleText")
        if (s.isNotBlank()) return s
        val r = o.optJSONArray("runs") ?: return ""
        return buildString { for (i in 0 until r.length()) append(r.optJSONObject(i)?.optString("text").orEmpty()) }
    }

    private fun readThumb(o: JSONObject?): String {
        val a = o?.optJSONArray("thumbnails") ?: return ""
        val u = a.optJSONObject(a.length() - 1)?.optString("url").orEmpty()
        return if (u.startsWith("//")) "https:$u" else u
    }

    suspend fun fetchHomeFeed(accessToken: String): List<io.github.aedev.flow.data.model.Video> = withContext(Dispatchers.IO) {
        runCatching {
            val json = browseTv(accessToken, "FEwhat_to_watch") ?: return@runCatching emptyList()
            val out = LinkedHashMap<String, io.github.aedev.flow.data.model.Video>()
            collectHomeVideos(json, out)
            out.values.toList()
        }.getOrDefault(emptyList())
    }

    private fun collectHomeVideos(node: Any?, out: MutableMap<String, io.github.aedev.flow.data.model.Video>) {
        if (out.size >= 45) return
        when (node) {
            is JSONObject -> {
                val vid = node.optString("videoId").takeIf { it.length == 11 }
                    ?: node.optJSONObject("onSelectCommand")?.optJSONObject("watchEndpoint")?.optString("videoId")?.takeIf { it.length == 11 }
                    ?: node.optJSONObject("navigationEndpoint")?.optJSONObject("watchEndpoint")?.optString("videoId")?.takeIf { it.length == 11 }
                if (vid != null && vid !in out) {
                    val meta = node.optJSONObject("metadata")?.optJSONObject("tileMetadataRenderer")
                    val title = readText(node.optJSONObject("title")).ifBlank { readText(meta?.optJSONObject("title")) }
                    if (title.isNotBlank()) {
                        val lines = meta?.optJSONArray("lines")
                        val line0 = lines?.optJSONObject(0)?.optJSONObject("lineRenderer")?.optJSONArray("items")
                        val line1 = lines?.optJSONObject(1)?.optJSONObject("lineRenderer")?.optJSONArray("items")
                        val lineCh = line0?.optJSONObject(0)?.optJSONObject("lineItemRenderer")?.let { readText(it.optJSONObject("text")) }.orEmpty()
                        val lineDate = (line1 ?: line0)?.let { arr ->
                            (0 until arr.length()).mapNotNull { i ->
                                arr.optJSONObject(i)?.optJSONObject("lineItemRenderer")?.let { readText(it.optJSONObject("text")) }?.takeIf { it.contains("ago", true) || it.contains("stream", true) }
                            }.firstOrNull()
                        }.orEmpty()
                        val ch = readText(node.optJSONObject("shortBylineText")).ifBlank { readText(node.optJSONObject("longBylineText")) }.ifBlank { lineCh }.ifBlank { "YouTube" }
                        val pub = readText(node.optJSONObject("publishedTimeText")).ifBlank { lineDate }
                        val thumb = readThumb(node.optJSONObject("thumbnail")).ifBlank { readThumb(node.optJSONObject("header")?.optJSONObject("tileHeaderRenderer")?.optJSONObject("thumbnail")) }.ifBlank { "https://i.ytimg.com/vi/$vid/hq720.jpg" }
                        val durSec = (parseDur(readText(node.optJSONObject("lengthText"))) / 1000L).toInt()
                        out[vid] = io.github.aedev.flow.data.model.Video(
                            id = vid, title = title, channelName = ch, channelId = "",
                            thumbnailUrl = thumb, duration = durSec, viewCount = 0L, uploadDate = pub
                        )
                    }
                }
                node.keys().forEach { collectHomeVideos(node.opt(it), out) }
            }
            is JSONArray -> for (i in 0 until node.length()) collectHomeVideos(node.opt(i), out)
        }
    }

}
