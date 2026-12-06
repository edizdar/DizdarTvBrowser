package com.eroldizdar.dizdartvbrowser

import android.content.Context
import androidx.core.content.edit
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

data class BookmarkItem(
    val title: String,
    val url: String
)

data class IptvPlaylistItem(
    val name: String,
    val url: String
)

object BrowserPrefs {
    private const val PREFS_NAME = "dizdar_browser_prefs"
    private const val KEY_BOOKMARKS = "bookmarks_json"
    private const val KEY_IPTV_LISTS = "iptv_lists_json"
    private const val KEY_LANGUAGE = "app_language"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getLanguage(context: Context): AppLang {
        val saved = prefs(context).getString(KEY_LANGUAGE, null)
        if (!saved.isNullOrBlank()) {
            return AppLang.fromCode(saved)
        }
        val sysLang = Locale.getDefault().language
        return if (sysLang.equals("tr", ignoreCase = true)) AppLang.TR else AppLang.EN
    }

    fun saveLanguage(context: Context, lang: AppLang) {
        prefs(context).edit {
            putString(KEY_LANGUAGE, lang.code)
        }
    }

    fun getBookmarks(context: Context): List<BookmarkItem> {
        val raw = prefs(context).getString(KEY_BOOKMARKS, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            val list = mutableListOf<BookmarkItem>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                list.add(BookmarkItem(obj.optString("title", "Site"), obj.optString("url", "")))
            }
            list.filter { it.url.isNotBlank() }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveBookmarks(context: Context, items: List<BookmarkItem>) {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(JSONObject().apply {
                put("title", item.title)
                put("url", item.url)
            })
        }
        prefs(context).edit {
            putString(KEY_BOOKMARKS, arr.toString())
        }
    }

    fun getIptvPlaylists(context: Context): List<IptvPlaylistItem> {
        val raw = prefs(context).getString(KEY_IPTV_LISTS, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            val list = mutableListOf<IptvPlaylistItem>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                list.add(IptvPlaylistItem(obj.optString("name", "IPTV"), obj.optString("url", "")))
            }
            list.filter { it.url.isNotBlank() }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveIptvPlaylists(context: Context, items: List<IptvPlaylistItem>) {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(JSONObject().apply {
                put("name", item.name)
                put("url", item.url)
            })
        }
        prefs(context).edit {
            putString(KEY_IPTV_LISTS, arr.toString())
        }
    }
}
