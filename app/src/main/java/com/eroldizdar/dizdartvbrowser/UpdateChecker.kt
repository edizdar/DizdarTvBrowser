package com.eroldizdar.dizdartvbrowser

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class ReleaseUpdateInfo(
    val versionName: String,
    val releaseUrl: String,
    val apkDownloadUrl: String?,
    val apkFileName: String?,
    val releaseNotes: String
)

sealed class UpdateCheckResult {
    data class UpdateAvailable(val info: ReleaseUpdateInfo) : UpdateCheckResult()
    data class UpToDate(val currentVersion: String) : UpdateCheckResult()
    data class Unavailable(val reason: String) : UpdateCheckResult()
}

object UpdateChecker {
    const val REPO_OWNER = "edizdar"
    const val REPO_NAME = "DizdarTvBrowser"
    private const val LATEST_RELEASE_API =
        "https://api.github.com/repos/$REPO_OWNER/$REPO_NAME/releases/latest"
    const val RELEASES_PAGE_URL =
        "https://github.com/$REPO_OWNER/$REPO_NAME/releases/latest"

    suspend fun checkForUpdate(
        currentVersion: String = BuildConfig.VERSION_NAME
    ): UpdateCheckResult = withContext(Dispatchers.IO) {
        var conn: HttpURLConnection? = null
        try {
            conn = (URL(LATEST_RELEASE_API).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8_000
                readTimeout = 8_000
                instanceFollowRedirects = true
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "DizdarTvBrowser/$currentVersion")
            }

            if (conn.responseCode != HttpURLConnection.HTTP_OK) {
                return@withContext UpdateCheckResult.Unavailable("HTTP ${conn.responseCode}")
            }

            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)
            val tagName = json.optString("tag_name", "").trim()
            val cleanRemote = tagName.removePrefix("v").removePrefix("V")
            if (cleanRemote.isBlank()) {
                return@withContext UpdateCheckResult.Unavailable("Empty tag")
            }

            if (!isNewerVersion(remote = cleanRemote, current = currentVersion)) {
                return@withContext UpdateCheckResult.UpToDate(currentVersion)
            }

            val releaseUrl = json.optString("html_url", RELEASES_PAGE_URL).ifBlank { RELEASES_PAGE_URL }
            val notes = json.optString("body", "").trim()
            var apkUrl: String? = null
            var apkName: String? = null

            val assets = json.optJSONArray("assets")
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val name = asset.optString("name", "")
                    val dlUrl = asset.optString("browser_download_url", "")
                    if (name.endsWith(".apk", ignoreCase = true) && dlUrl.isNotBlank()) {
                        apkName = name
                        apkUrl = dlUrl
                        break
                    }
                }
            }

            UpdateCheckResult.UpdateAvailable(
                ReleaseUpdateInfo(
                    versionName = cleanRemote,
                    releaseUrl = releaseUrl,
                    apkDownloadUrl = apkUrl,
                    apkFileName = apkName,
                    releaseNotes = notes
                )
            )
        } catch (e: Exception) {
            UpdateCheckResult.Unavailable(e.localizedMessage ?: "Network error")
        } finally {
            conn?.disconnect()
        }
    }

    internal fun isNewerVersion(remote: String, current: String): Boolean {
        val rParts = parseVersionParts(remote)
        val cParts = parseVersionParts(current)
        val maxLen = maxOf(rParts.size, cParts.size)
        for (i in 0 until maxLen) {
            val r = rParts.getOrElse(i) { 0 }
            val c = cParts.getOrElse(i) { 0 }
            if (r != c) return r > c
        }
        return false
    }

    private fun parseVersionParts(version: String): List<Int> {
        return version
            .trim()
            .removePrefix("v")
            .removePrefix("V")
            .substringBefore('-')
            .split('.')
            .map { it.toIntOrNull() ?: 0 }
    }
}
