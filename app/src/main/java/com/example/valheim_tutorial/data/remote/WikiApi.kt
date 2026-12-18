package com.example.valheim_tutorial.data.remote

import com.example.valheim_tutorial.data.model.WikiChange
import com.google.gson.JsonParser
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Client for the MediaWiki API of the Russian Valheim wiki (ru.valheim.weirdgloop.org).
 * Used to show what was recently edited on the wiki.
 */
class WikiApi(private val baseUrl: String = BASE_URL) {

    /** Latest edits of articles (main namespace). Throws IOException when offline. */
    fun recentChanges(limit: Int = 30): List<WikiChange> {
        val params = mapOf(
            "action" to "query",
            "list" to "recentchanges",
            "rcnamespace" to "0",
            "rctype" to "edit|new",
            "rcprop" to "title|ids|timestamp|user|comment",
            "rclimit" to limit.toString(),
            "format" to "json",
            "formatversion" to "2"
        )
        val query = params.entries.joinToString("&") { "${it.key}=${URLEncoder.encode(it.value, "UTF-8")}" }
        return parseRecentChanges(get("$baseUrl?$query"))
    }

    private fun get(url: String): String {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.connectTimeout = 10_000
        conn.readTimeout = 15_000
        conn.setRequestProperty("User-Agent", "ValheimGuideApp/1.0 (student project)")
        try {
            if (conn.responseCode != HttpURLConnection.HTTP_OK) {
                throw java.io.IOException("HTTP ${conn.responseCode}")
            }
            return conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    companion object {
        const val BASE_URL = "https://ru.valheim.weirdgloop.org/api.php"
        const val PAGE_URL = "https://ru.valheim.weirdgloop.org/w/"

        /** Parses the API JSON; one change per page (the newest edit wins). */
        fun parseRecentChanges(json: String): List<WikiChange> {
            val items = JsonParser.parseString(json).asJsonObject
                .getAsJsonObject("query").getAsJsonArray("recentchanges")
            val seen = mutableSetOf<String>()
            return items.mapNotNull { el ->
                val o = el.asJsonObject
                val title = o.get("title").asString
                if (!seen.add(title)) return@mapNotNull null
                WikiChange(
                    revId = o.get("revid").asLong,
                    title = title,
                    timestamp = o.get("timestamp").asString,
                    author = o.get("user")?.asString.orEmpty(),
                    comment = o.get("comment")?.asString.orEmpty()
                )
            }
        }
    }
}
