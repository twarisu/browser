package com.tw.browser.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.browserDataStore: DataStore<Preferences> by preferencesDataStore(name = "tw_browser_prefs")

class BrowserPreferencesRepository(private val context: Context) {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private object Keys {
        val SETTINGS = stringPreferencesKey("settings_json")
        val BOOKMARKS = stringPreferencesKey("bookmarks_json")
        val HISTORY = stringPreferencesKey("history_json")
        val DOWNLOADS = stringPreferencesKey("downloads_json")
        val SHORTCUTS = stringPreferencesKey("shortcuts_json")
        val RECENT_CLOSED = stringPreferencesKey("recent_closed_json")
        val PASSWORDS = stringPreferencesKey("saved_passwords_json")
        val ADDRESSES = stringPreferencesKey("saved_addresses_json")
    }

    val settingsFlow: Flow<BrowserSettings> = context.browserDataStore.data.map { prefs ->
        prefs[Keys.SETTINGS]?.let { raw ->
            runCatching { json.decodeFromString<BrowserSettings>(raw) }.getOrNull()
        } ?: BrowserSettings()
    }
        .distinctUntilChanged()
        .flowOn(Dispatchers.Default)

    val bookmarksFlow: Flow<List<BookmarkItem>> = context.browserDataStore.data.map { prefs ->
        prefs[Keys.BOOKMARKS]?.let { raw ->
            runCatching { json.decodeFromString<List<BookmarkItem>>(raw) }.getOrNull()
        } ?: DefaultBrowserContent.defaultBookmarks
    }
        .distinctUntilChanged()
        .flowOn(Dispatchers.Default)

    val historyFlow: Flow<List<HistoryItem>> = context.browserDataStore.data.map { prefs ->
        prefs[Keys.HISTORY]?.let { raw ->
            runCatching { json.decodeFromString<List<HistoryItem>>(raw) }.getOrNull()
        } ?: emptyList()
    }
        .distinctUntilChanged()
        .flowOn(Dispatchers.Default)

    val downloadsFlow: Flow<List<DownloadItem>> = context.browserDataStore.data.map { prefs ->
        prefs[Keys.DOWNLOADS]?.let { raw ->
            runCatching { json.decodeFromString<List<DownloadItem>>(raw) }.getOrNull()
        } ?: emptyList()
    }
        .distinctUntilChanged()
        .flowOn(Dispatchers.Default)

    val shortcutsFlow: Flow<List<QuickShortcut>> = context.browserDataStore.data.map { prefs ->
        prefs[Keys.SHORTCUTS]?.let { raw ->
            runCatching { json.decodeFromString<List<QuickShortcut>>(raw) }.getOrNull()
        } ?: DefaultBrowserContent.defaultShortcuts
    }
        .distinctUntilChanged()
        .flowOn(Dispatchers.Default)

    val recentClosedFlow: Flow<List<HistoryItem>> = context.browserDataStore.data.map { prefs ->
        prefs[Keys.RECENT_CLOSED]?.let { raw ->
            runCatching { json.decodeFromString<List<HistoryItem>>(raw) }.getOrNull()
        } ?: emptyList()
    }
        .distinctUntilChanged()
        .flowOn(Dispatchers.Default)

    val passwordsFlow: Flow<List<SavedPasswordItem>> = context.browserDataStore.data.map { prefs ->
        prefs[Keys.PASSWORDS]?.let { raw ->
            runCatching { json.decodeFromString<List<SavedPasswordItem>>(raw) }.getOrNull()
        } ?: emptyList()
    }
        .distinctUntilChanged()
        .flowOn(Dispatchers.Default)

    val addressesFlow: Flow<List<SavedAddressItem>> = context.browserDataStore.data.map { prefs ->
        prefs[Keys.ADDRESSES]?.let { raw ->
            runCatching { json.decodeFromString<List<SavedAddressItem>>(raw) }.getOrNull()
        } ?: emptyList()
    }
        .distinctUntilChanged()
        .flowOn(Dispatchers.Default)

    suspend fun saveSettings(settings: BrowserSettings) {
        context.browserDataStore.edit { it[Keys.SETTINGS] = json.encodeToString(settings) }
    }

    suspend fun saveBookmarks(items: List<BookmarkItem>) {
        context.browserDataStore.edit { it[Keys.BOOKMARKS] = json.encodeToString(items) }
    }

    suspend fun saveHistory(items: List<HistoryItem>) {
        context.browserDataStore.edit { it[Keys.HISTORY] = json.encodeToString(items.take(500)) }
    }

    suspend fun saveDownloads(items: List<DownloadItem>) {
        context.browserDataStore.edit { it[Keys.DOWNLOADS] = json.encodeToString(items.take(200)) }
    }

    suspend fun saveShortcuts(items: List<QuickShortcut>) {
        context.browserDataStore.edit { it[Keys.SHORTCUTS] = json.encodeToString(items.take(12)) }
    }

    suspend fun saveRecentClosed(items: List<HistoryItem>) {
        context.browserDataStore.edit { it[Keys.RECENT_CLOSED] = json.encodeToString(items.take(30)) }
    }

    suspend fun savePasswords(items: List<SavedPasswordItem>) {
        context.browserDataStore.edit { it[Keys.PASSWORDS] = json.encodeToString(items.take(100)) }
    }

    suspend fun saveAddresses(items: List<SavedAddressItem>) {
        context.browserDataStore.edit { it[Keys.ADDRESSES] = json.encodeToString(items.take(50)) }
    }
}
