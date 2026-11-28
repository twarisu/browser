package com.tw.browser.data

import com.tw.browser.engine.TwUrlParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

object SearchSuggestionsService {

    private val internalPages = listOf(
        OmniboxSuggestion("tw://version", "TW BROWSER version, Creator & TW Engine engine info", "tw://version", SuggestionType.INTERNAL),
        OmniboxSuggestion("tw://about", "List of all internal TW BROWSER URLs", "tw://about", SuggestionType.INTERNAL),
        OmniboxSuggestion("tw://dino", "Play the offline T-Rex Dino Runner game", "tw://dino", SuggestionType.INTERNAL),
        OmniboxSuggestion("tw://flags", "TW BROWSER experimental UI & engine flags", "tw://flags", SuggestionType.INTERNAL),
        OmniboxSuggestion("tw://compatibility", "TW Browser feature parity report", "tw://compatibility", SuggestionType.INTERNAL),
        OmniboxSuggestion("tw://bookmarks", "Open Bookmarks manager", "tw://bookmarks", SuggestionType.INTERNAL),
        OmniboxSuggestion("tw://history", "Open Browsing History", "tw://history", SuggestionType.INTERNAL),
        OmniboxSuggestion("tw://downloads", "Open Downloads manager", "tw://downloads", SuggestionType.INTERNAL),
        OmniboxSuggestion("tw://settings", "Open Settings", "tw://settings", SuggestionType.INTERNAL),
    )

    suspend fun getSuggestions(
        query: String,
        engine: TwUrlParser.SearchEngine,
        history: List<HistoryItem>,
        bookmarks: List<BookmarkItem>,
        isIncognito: Boolean,
        remoteSuggestionsEnabled: Boolean = true,
        customSearchUrl: String = "",
    ): List<OmniboxSuggestion> = withContext(Dispatchers.Default) {
        val trimmed = query.replace("\n", " ").replace("\r", " ").trim()
        val resolvedInput = TwUrlParser.resolveOmniboxInput(
            trimmed, engine, true, customSearchUrl.ifBlank { null },
        )

        // Empty field: only the user's own recent history. No internal-page clutter.
        if (trimmed.isEmpty()) {
            if (isIncognito) return@withContext emptyList()
            return@withContext history
                .filter { it.url.isNotBlank() }
                .distinctBy { it.url }
                .take(8)
                .map { item ->
                    OmniboxSuggestion(
                        text = item.title.ifBlank { item.url },
                        subtitle = item.url,
                        targetUrl = item.url,
                        type = SuggestionType.HISTORY,
                    )
                }
        }

        val lower = trimmed.lowercase()
        val results = mutableListOf<OmniboxSuggestion>()

        // A typed-in URL goes straight there.
        if (TwUrlParser.isLikelyUrl(trimmed) && !lower.startsWith("tw://")) {
            results += OmniboxSuggestion(
                text = trimmed,
                subtitle = resolvedInput,
                targetUrl = resolvedInput,
                type = SuggestionType.DIRECT_URL,
            )
        }

        // Internal pages only while the user is literally typing tw:
        if (lower.startsWith("tw:")) {
            results += internalPages.filter {
                it.text.contains(lower, ignoreCase = true) ||
                    it.subtitle.contains(lower, ignoreCase = true)
            }
            return@withContext results.distinctBy { it.targetUrl }
        }

        // The user's own history, matched. Nothing else is offered.
        if (!isIncognito) {
            history.filter {
                it.title.contains(trimmed, ignoreCase = true) ||
                    it.url.contains(trimmed, ignoreCase = true)
            }.distinctBy { it.url }.take(6).forEach { item ->
                results += OmniboxSuggestion(
                    text = item.title.ifBlank { item.url },
                    subtitle = item.url,
                    targetUrl = item.url,
                    type = SuggestionType.HISTORY,
                )
            }
        }

        // Always end with the plain search action.
        results += OmniboxSuggestion(
            text = trimmed,
            subtitle = "Search with ${engine.displayName}",
            targetUrl = resolvedInput,
            type = SuggestionType.SEARCH,
        )

        results.distinctBy { "${it.type}_${it.text.lowercase()}" }.take(9)
    }

    private fun fetchRemoteSuggestions(query: String, engine: TwUrlParser.SearchEngine): List<String> {
        return runCatching {
            val encoded = URLEncoder.encode(query, StandardCharsets.UTF_8.name())
            val endpoint = String.format(engine.suggestUrlTemplate, encoded)
            val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                connectTimeout = 2500
                readTimeout = 2500
                requestMethod = "GET"
                setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 15) TWBrowser/3.0 Mobile")
            }
            if (conn.responseCode != 200) return emptyList()
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()
            val root = JSONArray(body)
            if (root.length() >= 2) {
                val arr = root.getJSONArray(1)
                List(arr.length()) { idx -> arr.getString(idx) }
            } else {
                emptyList()
            }
        }.getOrDefault(emptyList())
    }
}
