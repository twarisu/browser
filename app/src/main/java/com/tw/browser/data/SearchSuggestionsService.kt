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
    ): List<OmniboxSuggestion> = withContext(Dispatchers.IO) {
        val trimmed = query.replace("\n", "").replace("\r", "").trim()
        if (trimmed.isEmpty()) {
            // Show deduplicated recent history + internal pages when Omnibox is empty (prevents LazyColumn duplicate-key crash!)
            val recent = if (isIncognito) {
                emptyList()
            } else {
                history
                    .distinctBy { it.url }
                    .take(5)
                    .map {
                        OmniboxSuggestion(it.title.ifBlank { it.url }, it.url, it.url, SuggestionType.HISTORY)
                    }
            }
            return@withContext (recent + internalPages.take(3))
                .distinctBy { "${it.type}_${it.text.lowercase()}_${it.targetUrl}" }
        }

        val results = mutableListOf<OmniboxSuggestion>()
        val lower = trimmed.lowercase()

        // 1. Matching internal tw:// pages
        if (lower.startsWith("tw:") || lower == "tw" || lower == "version" || lower == "dino" || lower == "flags") {
            results += internalPages.filter {
                it.text.contains(lower, ignoreCase = true) ||
                    it.subtitle.contains(lower, ignoreCase = true)
            }
        }

        // 2. Prioritize direct URL navigation when input looks like a domain/URL (prevents accidental search redirect)
        val looksLikeUrl = TwUrlParser.isLikelyUrl(trimmed)
        if (looksLikeUrl && !lower.startsWith("tw://")) {
            val resolved = TwUrlParser.resolveOmniboxInput(trimmed, engine, true, customSearchUrl.ifBlank { null })
            results += OmniboxSuggestion(
                text = trimmed,
                subtitle = "Open $resolved",
                targetUrl = resolved,
                type = SuggestionType.DIRECT_URL,
            )
        }

        // 3. Local Bookmark matches
        bookmarks.filter {
            it.title.contains(trimmed, ignoreCase = true) || it.url.contains(trimmed, ignoreCase = true)
        }.take(3).forEach { bm ->
            results += OmniboxSuggestion(bm.title, bm.url, bm.url, SuggestionType.BOOKMARK)
        }

        // 4. Local History matches (suppressed in Incognito for privacy)
        if (!isIncognito) {
            history.filter {
                it.title.contains(trimmed, ignoreCase = true) || it.url.contains(trimmed, ignoreCase = true)
            }.distinctBy { it.url }.take(3).forEach { h ->
                results += OmniboxSuggestion(h.title.ifBlank { h.url }, h.url, h.url, SuggestionType.HISTORY)
            }
        }

        // 5. Live Search Engine Autocomplete (skipped when input is already a direct URL or disabled)
        if (!looksLikeUrl && !lower.startsWith("tw://") && !isIncognito && remoteSuggestionsEnabled) {
            val remote = fetchRemoteSuggestions(trimmed, engine)
            remote.take(6).forEach { suggestion ->
                if (results.none { it.text.equals(suggestion, ignoreCase = true) }) {
                    results += OmniboxSuggestion(
                        text = suggestion,
                        subtitle = "${engine.displayName} Search",
                        targetUrl = TwUrlParser.resolveOmniboxInput(suggestion, engine, true, customSearchUrl.ifBlank { null }),
                        type = SuggestionType.SEARCH,
                    )
                }
            }
        } else if (!looksLikeUrl && !lower.startsWith("tw://")) {
            results += OmniboxSuggestion(
                text = trimmed,
                subtitle = "Search with ${engine.displayName}" + if (isIncognito) " (Incognito)" else "",
                targetUrl = TwUrlParser.resolveOmniboxInput(trimmed, engine, true, customSearchUrl.ifBlank { null }),
                type = SuggestionType.SEARCH,
            )
        }

        results.distinctBy { "${it.type}_${it.text.lowercase()}" }.take(10)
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
