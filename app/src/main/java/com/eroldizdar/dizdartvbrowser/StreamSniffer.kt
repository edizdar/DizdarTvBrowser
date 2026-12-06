package com.eroldizdar.dizdartvbrowser

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

data class DetectedStream(
    val url: String,
    val type: String,
    val referer: String? = null,
    val title: String = ""
)

data class IptvChannel(
    val name: String,
    val group: String,
    val url: String
)

object StreamSniffer {

    private const val MAX_REDIRECTS = 5

    private val adKeywords = listOf(
        "doubleclick.net", "googlesyndication.com", "googleadservices.com",
        "adservice.google", "popads.net", "popcash.net", "propellerads",
        "exoclick", "adsterra", "taboola.com", "outbrain.com", "mgid.com",
        "juicyads", "trafficjunky", "bet365", "1xbet", "adnxs.com"
    )

    fun isBlockedAdUrl(url: String): Boolean {
        val lower = url.lowercase()
        return adKeywords.any { lower.contains(it) }
    }

    fun classifyStreamUrl(url: String): String? {
        val lower = url.lowercase()
        // Ignore obvious non-media tracking/image/script resources
        if (lower.endsWith(".js") || lower.endsWith(".css") || lower.endsWith(".png") ||
            lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".webp") ||
            lower.endsWith(".svg") || lower.endsWith(".woff2") || lower.endsWith(".ico")
        ) {
            return null
        }

        val cleanPath = lower.substringBefore('?').substringBefore('#')
        return when {
            cleanPath.endsWith(".m3u8") || lower.contains(".m3u8?") || lower.contains("master.m3u8") || lower.contains("playlist.m3u8") -> "HLS (M3U8)"
            cleanPath.endsWith(".m3u") || lower.contains(".m3u?") || lower.contains("type=m3u") -> "IPTV (M3U)"
            cleanPath.endsWith(".mpd") || lower.contains(".mpd?") -> "DASH (MPD)"
            cleanPath.endsWith(".mp4") || lower.contains(".mp4?") -> "MP4 Video"
            cleanPath.endsWith(".mkv") || cleanPath.endsWith(".webm") -> "Video"
            cleanPath.endsWith(".ts") && !lower.contains("analytics") && !lower.contains("bundle") && lower.contains("stream") -> "TS Stream"
            else -> null
        }
    }

    fun normalizeInputToUrl(input: String): String {
        val trimmed = input.trim()
        if (trimmed.isBlank()) return "https://www.google.com"
        if (trimmed.startsWith("http://", ignoreCase = true) || trimmed.startsWith("https://", ignoreCase = true)) {
            return trimmed
        }
        val looksLikeDomain = !trimmed.contains(" ") && trimmed.contains(".") && trimmed.length >= 4
        return if (looksLikeDomain) {
            "https://$trimmed"
        } else {
            val encoded = java.net.URLEncoder.encode(trimmed, "UTF-8")
            "https://www.google.com/search?q=$encoded"
        }
    }

    suspend fun fetchAndParseM3u(
        urlStr: String,
        noChannelsMessage: String = "No channels found in M3U playlist."
    ): Result<List<IptvChannel>> = withContext(Dispatchers.IO) {
        var conn: HttpURLConnection? = null
        try {
            var currentUrl = urlStr
            var redirects = 0
            while (true) {
                conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 10_000
                    readTimeout = 15_000
                    instanceFollowRedirects = false
                    setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android TV) DizdarTvBrowser/${BuildConfig.VERSION_NAME}")
                }
                val code = conn.responseCode
                if (code in listOf(301, 302, 303, 307, 308)) {
                    val location = conn.getHeaderField("Location")
                    conn.disconnect()
                    if (location.isNullOrBlank() || redirects >= MAX_REDIRECTS) {
                        return@withContext Result.failure(IllegalStateException("HTTP $code"))
                    }
                    currentUrl = URL(URL(currentUrl), location).toString()
                    redirects++
                } else {
                    break
                }
            }

            if (conn.responseCode != HttpURLConnection.HTTP_OK) {
                return@withContext Result.failure(IllegalStateException("HTTP ${conn.responseCode}"))
            }
            val text = conn.inputStream.bufferedReader().use { it.readText() }
            val channels = parseM3uContent(text)
            if (channels.isEmpty()) {
                // If it's a direct HLS media playlist (.m3u8), expose it as a single playable stream
                if (text.contains("#EXT-X-STREAM-INF") || text.contains("#EXTINF")) {
                    Result.success(listOf(IptvChannel("Live Stream", "HLS", currentUrl)))
                } else {
                    Result.failure(IllegalStateException(noChannelsMessage))
                }
            } else {
                Result.success(channels)
            }
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            conn?.disconnect()
        }
    }

    fun parseM3uContent(content: String): List<IptvChannel> {
        val channels = mutableListOf<IptvChannel>()
        val lines = content.lines()
        var currentName = ""
        var currentGroup = "General"

        for (rawLine in lines) {
            val line = rawLine.trim()
            if (line.isBlank()) continue
            if (line.startsWith("#EXTINF", ignoreCase = true)) {
                val groupMatch = Regex("""group-title="([^"]*)"""").find(line)
                currentGroup = groupMatch?.groupValues?.getOrNull(1)?.ifBlank { "General" } ?: "General"
                currentName = line.substringAfterLast(',', "").trim().ifBlank { "Channel ${channels.size + 1}" }
            } else if (!line.startsWith("#") && (line.startsWith("http://") || line.startsWith("https://") || line.startsWith("rtmp://") || line.startsWith("rtsp://"))) {
                // Skip HLS segment chunks (.ts) inside media playlists
                if (currentName.isNotBlank() || !line.endsWith(".ts", ignoreCase = true)) {
                    channels.add(
                        IptvChannel(
                            name = currentName.ifBlank { "Stream ${channels.size + 1}" },
                            group = currentGroup,
                            url = line
                        )
                    )
                }
                currentName = ""
                currentGroup = "General"
            }
        }
        return channels
    }
}
