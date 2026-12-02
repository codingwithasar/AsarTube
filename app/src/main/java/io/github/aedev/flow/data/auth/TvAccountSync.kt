package io.github.aedev.flow.data.auth

import android.content.Context
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import io.github.aedev.flow.data.local.ChannelSubscription
import io.github.aedev.flow.data.local.SubscriptionRepository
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
}

object TvAccountSync {
    private const val TV_UA =
        "Mozilla/5.0 (PS4; Leanback Shell) Gecko/20100101 Firefox/65.0 LeanbackShell/01.00.01.75 Sony PS4/ (PS4, , no, CH)"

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
        val c = (URL("https://www.youtube.com/youtubei/v1/browse?prettyPrint=false").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 15_000
            readTimeout = 15_000
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("User-Agent", TV_UA)
            setRequestProperty("Authorization", "Bearer $accessToken")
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
