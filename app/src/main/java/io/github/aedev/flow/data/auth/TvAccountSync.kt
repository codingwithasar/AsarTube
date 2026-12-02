package io.github.aedev.flow.data.auth

import android.content.Context
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import io.github.aedev.flow.data.local.ChannelSubscription
import io.github.aedev.flow.data.local.SubscriptionRepository
import io.github.aedev.flow.data.local.VideoHistoryEntry
import io.github.aedev.flow.data.local.ViewHistory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

@EntryPoint
@InstallIn(SingletonComponent::class)
interface AccountSyncEntryPoint {
    fun subscriptionRepository(): SubscriptionRepository
    fun viewHistory(): ViewHistory
}

object TvAccountSync {
    private const val TV_UA =
        "Mozilla/5.0 (PS4; Leanback Shell) Gecko/20100101 Firefox/65.0 LeanbackShell/01.00.01.75 Sony PS4/ (PS4, , no, CH)"

    suspend fun syncAll(context: Context, accessToken: String): Pair<Int, Int> = withContext(Dispatchers.IO) {
        val subs = syncSubscriptions(context, accessToken)
        val hist = syncWatchHistory(context, accessToken)
        subs to hist
    }

    suspend fun syncSubscriptions(context: Context, accessToken: String): Int = withContext(Dispatchers.IO) {
        runCatching {
            val found = LinkedHashMap<String, ChannelSubscription>()
            for (browseId in listOf("FEchannels", "FEsubscriptions")) {
                val json = browseTv(accessToken, browseId) ?: continue
                collectChannels(json, found)
                if (found.isNotEmpty()) break
            }
            if (found.isNotEmpty()) {
                val repo = EntryPointAccessors.fromApplication(
                    context.applicationContext,
                    AccountSyncEntryPoint::class.java,
                ).subscriptionRepository()
                repo.subscribeAll(found.values)
            }
            found.size
        }.getOrDefault(0)
    }

    suspend fun syncWatchHistory(context: Context, accessToken: String): Int = withContext(Dispatchers.IO) {
        runCatching {
            val json = browseTv(accessToken, "FEhistory") ?: return@runCatching 0
            val found = LinkedHashMap<String, VideoHistoryEntry>()
            val baseTime = System.currentTimeMillis()
            collectHistoryVideos(json, found, baseTime)
            if (found.isNotEmpty()) {
                val vh = EntryPointAccessors.fromApplication(
                    context.applicationContext,
                    AccountSyncEntryPoint::class.java,
                ).viewHistory()
                vh.bulkSaveHistoryEntries(found.values.toList())
            }
            found.size
        }.getOrDefault(0)
    }

    private fun browseTv(accessToken: String, browseId: String): JSONObject? {
        val ctx = JSONObject().put(
            "client",
            JSONObject()
                .put("clientName", "TVHTML5")
                .put("clientVersion", "7.20260213.00.00")
                .put("hl", "en")
                .put("gl", "IN"),
        )
        val body = JSONObject().put("context", ctx).put("browseId", browseId).toString()
        val c = (URL("https://youtubei.googleapis.com/youtubei/v1/browse?prettyPrint=false").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 15_000
            readTimeout = 15_000
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("User-Agent", TV_UA)
            setRequestProperty("Authorization", "Bearer $accessToken")
            setRequestProperty("X-Goog-Api-Format-Version", "1")
            setRequestProperty("X-YouTube-Client-Name", "7")
            setRequestProperty("X-YouTube-Client-Version", "7.20260213.00.00")
        }
        return try {
            c.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            if (c.responseCode in 200..299) JSONObject(c.inputStream.bufferedReader().use { it.readText() }) else null
        } finally {
            c.disconnect()
        }
    }

    private fun collectChannels(node: Any?, out: MutableMap<String, ChannelSubscription>) {
        when (node) {
            is JSONObject -> {
                val browseId = node.optJSONObject("navigationEndpoint")
                    ?.optJSONObject("browseEndpoint")
                    ?.optString("browseId")
                    ?.takeIf { it.startsWith("UC") && it.length >= 20 }
                    ?: node.optString("channelId").takeIf { it.startsWith("UC") && it.length >= 20 }

                if (browseId != null && browseId !in out) {
                    val name = readText(node.optJSONObject("title"))
                        .ifBlank { readText(node.optJSONObject("displayName")) }
                        .ifBlank { readText(node.optJSONObject("shortBylineText")) }
                    val thumb = readThumb(node.optJSONObject("thumbnail"))
                        .ifBlank { readThumb(node.optJSONObject("avatar")) }
                    if (name.isNotBlank()) {
                        out[browseId] = ChannelSubscription(
                            channelId = browseId,
                            channelName = name,
                            channelThumbnail = thumb,
                        )
                    }
                }
                node.keys().forEach { k -> collectChannels(node.opt(k), out) }
            }
            is JSONArray -> {
                for (i in 0 until node.length()) collectChannels(node.opt(i), out)
            }
        }
    }

    private fun collectHistoryVideos(node: Any?, out: MutableMap<String, VideoHistoryEntry>, baseTime: Long) {
        if (out.size >= 60) return
        when (node) {
            is JSONObject -> {
                val vid = node.optString("videoId").takeIf { it.length == 11 }
                    ?: node.optJSONObject("contentId")?.optString("videoId")?.takeIf { it.length == 11 }
                if (vid != null && vid !in out) {
                    val title = readText(node.optJSONObject("title"))
                        .ifBlank { readText(node.optJSONObject("headline")) }
                    if (title.isNotBlank()) {
                        val channel = readText(node.optJSONObject("shortBylineText"))
                            .ifBlank { readText(node.optJSONObject("longBylineText")) }
                        val thumb = readThumb(node.optJSONObject("thumbnail"))
                            .ifBlank { "https://i.ytimg.com/vi/$vid/hqdefault.jpg" }
                        val durMs = parseDurationMs(readText(node.optJSONObject("lengthText")))
                        val isShort = node.has("reelWatchEndpoint") || (durMs in 1L..61_000L)
                        out[vid] = VideoHistoryEntry(
                            videoId = vid,
                            position = if (durMs > 0) durMs / 2 else 0L,
                            duration = durMs,
                            timestamp = baseTime - (out.size * 60_000L),
                            title = title,
                            thumbnailUrl = thumb,
                            channelName = channel,
                            isShort = isShort,
                        )
                    }
                }
                node.keys().forEach { k -> collectHistoryVideos(node.opt(k), out, baseTime) }
            }
            is JSONArray -> {
                for (i in 0 until node.length()) collectHistoryVideos(node.opt(i), out, baseTime)
            }
        }
    }

    private fun parseDurationMs(text: String): Long {
        val parts = text.trim().split(":").mapNotNull { it.toLongOrNull() }
        return when (parts.size) {
            2 -> (parts[0] * 60 + parts[1]) * 1000L
            3 -> (parts[0] * 3600 + parts[1] * 60 + parts[2]) * 1000L
            else -> 0L
        }
    }

    private fun readText(obj: JSONObject?): String {
        if (obj == null) return ""
        val simple = obj.optString("simpleText")
        if (simple.isNotBlank()) return simple
        val runs = obj.optJSONArray("runs") ?: return ""
        return buildString { for (i in 0 until runs.length()) append(runs.optJSONObject(i)?.optString("text").orEmpty()) }
    }

    private fun readThumb(obj: JSONObject?): String {
        val arr = obj?.optJSONArray("thumbnails") ?: return ""
        val raw = arr.optJSONObject(arr.length() - 1)?.optString("url").orEmpty()
        return if (raw.startsWith("//")) "https:$raw" else raw
    }
}
