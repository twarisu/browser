package com.tw.browser.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.view.View
import android.webkit.WebChromeClient
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.tw.browser.data.ActiveDownloadBanner
import com.tw.browser.data.AppLinkOverride
import com.tw.browser.data.BookmarkItem
import com.tw.browser.data.BrowserOverlay
import com.tw.browser.data.BrowserPreferencesRepository
import com.tw.browser.data.BrowserSettings
import com.tw.browser.data.BrowserTab
import com.tw.browser.data.ContextMenuTarget
import com.tw.browser.data.DefaultBrowserContent
import com.tw.browser.data.DownloadItem
import com.tw.browser.data.HistoryItem
import com.tw.browser.data.OmniboxSuggestion
import com.tw.browser.data.PendingDownloadPrompt
import com.tw.browser.data.QuickShortcut
import com.tw.browser.data.SavedAddressItem
import com.tw.browser.data.SavedPasswordItem
import com.tw.browser.data.SearchSuggestionsService
import com.tw.browser.data.TabGroup
import com.tw.browser.engine.TwEngineBridge
import com.tw.browser.engine.TwExternalNavigationHandler
import com.tw.browser.engine.TwNativeCore
import com.tw.browser.util.TwHaptics
import com.tw.browser.util.TwNotifications
import com.tw.browser.engine.TwUrlParser
import com.tw.browser.ui.theme.TabGroupColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

data class FullscreenVideoState(
    val view: View,
    val callback: WebChromeClient.CustomViewCallback,
)

data class ExternalAppPromptState(
    val tabId: String,
    val result: TwExternalNavigationHandler.NavigationResult,
)

data class BrowserUiState(
    val tabs: List<BrowserTab> = emptyList(),
    val activeTabId: String = "",
    val tabGroups: List<TabGroup> = emptyList(),
    val overlay: BrowserOverlay = BrowserOverlay.NONE,
    val settings: BrowserSettings = BrowserSettings(),
    val bookmarks: List<BookmarkItem> = DefaultBrowserContent.defaultBookmarks,
    val history: List<HistoryItem> = emptyList(),
    val downloads: List<DownloadItem> = emptyList(),
    val shortcuts: List<QuickShortcut> = DefaultBrowserContent.defaultShortcuts,
    val recentClosedTabs: List<HistoryItem> = emptyList(),
    val omniboxQuery: String = "",
    val omniboxSuggestions: List<OmniboxSuggestion> = emptyList(),
    val isFindInPageOpen: Boolean = false,
    val findQuery: String = "",
    val findActiveMatch: Int = 0,
    val findTotalMatches: Int = 0,
    val isPageInfoOpen: Boolean = false,
    val isDeleteDataDialogOpen: Boolean = false,
    val contextMenuTarget: ContextMenuTarget? = null,
    val snackbarMessage: String? = null,
    val undoStack: List<BrowserTab> = emptyList(),
    val settingsLoaded: Boolean = false,
    val fullscreenVideo: FullscreenVideoState? = null,
    val tabSwitcherPage: Int = 0, // 0 = Standard, 1 = Incognito, 2 = Groups
    val isDarkResolved: Boolean = false,
    val isToolbarHidden: Boolean = false,
    val runtimeInfo: TwEngineBridge.EngineRuntimeInfo? = null,
    val activeDownloadBanner: ActiveDownloadBanner? = null,
    val cacheSizeBytes: Long = 0L,
    val savedPasswords: List<SavedPasswordItem> = emptyList(),
    val savedAddresses: List<SavedAddressItem> = emptyList(),
    val nativeLoaded: Boolean = false,
    val nativeTelemetry: String = "",
    val nativePropertiesDump: String = "",
    val blockedTrackersCount: Long = 0L,
    val strippedParamsCount: Long = 0L,
    val totalBlockRulesCount: Int = 0,
    val benchmarkResult: String = "",
    val jsDialogRequest: JsDialogRequest? = null,
    val pendingDownloadPrompt: PendingDownloadPrompt? = null,
    val pendingExternalAppPrompt: ExternalAppPromptState? = null,
) {
    val activeTab: BrowserTab?
        get() = tabs.firstOrNull { it.id == activeTabId } ?: tabs.firstOrNull()

    val standardTabs: List<BrowserTab>
        get() = tabs.filter { !it.isIncognito }

    val incognitoTabs: List<BrowserTab>
        get() = tabs.filter { it.isIncognito }

    val isCurrentTabBookmarked: Boolean
        get() {
            val url = activeTab?.url ?: return false
            return !TwUrlParser.isNewTabUrl(url) && bookmarks.any { it.url == url }
        }
}

class BrowserViewModel(application: Application) : AndroidViewModel(application), WebViewCallbacks {

    private val repo = BrowserPreferencesRepository(application.applicationContext)
    val webViewManager = WebViewManager(application.applicationContext, this)

    private val _uiState = MutableStateFlow(BrowserUiState())
    val uiState: StateFlow<BrowserUiState> = _uiState.asStateFlow()

    private var suggestionsJob: Job? = null
    private var downloadBannerJob: Job? = null

    init {
        val initialTab = BrowserTab(id = newId("tab"))
        val runtime = TwEngineBridge.inspectRuntime(application.applicationContext)
        val cacheBytes = TwEngineBridge.getCacheSizeBytes(application.applicationContext)
        _uiState.update {
            it.copy(
                tabs = listOf(initialTab),
                activeTabId = initialTab.id,
                runtimeInfo = runtime,
                cacheSizeBytes = cacheBytes,
                nativeLoaded = TwNativeCore.isNativeLoaded(),
                nativeTelemetry = TwNativeCore.getTelemetrySummary(),
                nativePropertiesDump = TwNativeCore.getAllPropertiesFormatted(),
                blockedTrackersCount = TwNativeCore.getBlockedCount(),
                strippedParamsCount = TwNativeCore.getStrippedParamCount(),
                totalBlockRulesCount = TwNativeCore.getTotalBlockRulesCount(),
            )
        }

        viewModelScope.launch {
            repo.settingsFlow.collect { s ->
                _uiState.update { it.copy(settings = s, settingsLoaded = true) }
            }
        }
        viewModelScope.launch {
            repo.bookmarksFlow.collect { list ->
                _uiState.update { it.copy(bookmarks = list) }
            }
        }
        viewModelScope.launch {
            repo.historyFlow.collect { list ->
                _uiState.update { it.copy(history = list) }
            }
        }
        viewModelScope.launch {
            repo.downloadsFlow.collect { list ->
                _uiState.update { it.copy(downloads = list) }
            }
        }
        viewModelScope.launch {
            repo.shortcutsFlow.collect { list ->
                _uiState.update { it.copy(shortcuts = list) }
            }
        }
        viewModelScope.launch {
            repo.recentClosedFlow.collect { list ->
                _uiState.update { it.copy(recentClosedTabs = list) }
            }
        }
        viewModelScope.launch {
            repo.passwordsFlow.collect { list ->
                val decrypted = withContext(Dispatchers.Default) {
                    list.map { item ->
                        item.copy(password = TwNativeCore.decryptVaultValue(item.password, item.site))
                    }
                }
                _uiState.update { it.copy(savedPasswords = decrypted) }
            }
        }
        viewModelScope.launch {
            repo.addressesFlow.collect { list ->
                _uiState.update { it.copy(savedAddresses = list) }
            }
        }
    }

    fun updateResolvedDarkMode(isDark: Boolean) {
        if (_uiState.value.isDarkResolved != isDark) {
            _uiState.update { it.copy(isDarkResolved = isDark) }
        }
    }

    // --- Navigation & Omnibox ---

    fun openOmnibox(initialText: String? = null) {
        val active = _uiState.value.activeTab
        val seed = initialText ?: if (active == null || active.isNewTab) "" else active.url
        _uiState.update {
            it.copy(
                overlay = BrowserOverlay.OMNIBOX,
                omniboxQuery = seed,
                isFindInPageOpen = false,
            )
        }
        updateOmniboxQuery(seed)
    }

    fun closeOverlay() {
        _uiState.update { it.copy(overlay = BrowserOverlay.NONE) }
    }

    fun openOverlay(overlay: BrowserOverlay) {
        if (overlay == BrowserOverlay.TAB_SWITCHER) {
            captureActiveTabThumbnail()
            webViewManager.probeAllTabsAudio()
            pruneInactiveTabsIfNeeded()
            val tab = _uiState.value.activeTab
            val page = if (tab?.isIncognito == true) 1 else 0
            _uiState.update {
                it.copy(
                    overlay = overlay,
                    tabSwitcherPage = page,
                    isFindInPageOpen = false,
                )
            }
        } else {
            _uiState.update { it.copy(overlay = overlay, isFindInPageOpen = false) }
        }
    }

    private fun pruneInactiveTabsIfNeeded() {
        val days = _uiState.value.settings.autoCloseInactiveTabsDays
        if (days <= 0) return
        val cutoff = System.currentTimeMillis() - (days * 24L * 60L * 60L * 1000L)
        val st = _uiState.value
        val expired = st.tabs.filter { !it.isPinned && it.id != st.activeTabId && it.lastAccessedAt < cutoff }
        if (expired.isEmpty()) return
        expired.forEach { webViewManager.destroyTab(it.id, it.isIncognito) }
        _uiState.update { s -> s.copy(tabs = s.tabs.filterNot { t -> expired.any { it.id == t.id } }) }
    }

    fun setTabSwitcherPage(page: Int) {
        _uiState.update { it.copy(tabSwitcherPage = page.coerceIn(0, 2)) }
    }

    fun updateOmniboxQuery(query: String) {
        _uiState.update { it.copy(omniboxQuery = query) }
        suggestionsJob?.cancel()
        suggestionsJob = viewModelScope.launch {
            if (query.isNotBlank()) delay(110)
            val st = _uiState.value
            val suggestions = SearchSuggestionsService.getSuggestions(
                query = query,
                engine = st.settings.searchEngine,
                history = st.history,
                bookmarks = st.bookmarks,
                isIncognito = st.activeTab?.isIncognito == true,
                remoteSuggestionsEnabled = st.settings.searchSuggestionsEnabled,
                customSearchUrl = st.settings.customSearchUrl,
            )
            _uiState.update { it.copy(omniboxSuggestions = suggestions) }
        }
    }

    fun submitOmnibox(rawInput: String) {
        val st = _uiState.value
        val resolved = TwUrlParser.resolveOmniboxInput(
            rawInput,
            st.settings.searchEngine,
            st.settings.httpsFirstEnabled,
            st.settings.customSearchUrl.ifBlank { null },
        )
        _uiState.update { it.copy(overlay = BrowserOverlay.NONE, isToolbarHidden = false) }
        navigateActiveTab(resolved)
    }

    fun navigateActiveTab(rawUrl: String) {
        val normalized = TwUrlParser.normalizeInternalUrl(rawUrl)
        when (normalized) {
            TwUrlParser.URL_BOOKMARKS -> {
                openOverlay(BrowserOverlay.BOOKMARKS)
                return
            }
            TwUrlParser.URL_HISTORY -> {
                openOverlay(BrowserOverlay.HISTORY)
                return
            }
            TwUrlParser.URL_DOWNLOADS -> {
                openOverlay(BrowserOverlay.DOWNLOADS)
                return
            }
            TwUrlParser.URL_SETTINGS -> {
                openOverlay(BrowserOverlay.SETTINGS)
                return
            }
            TwUrlParser.URL_FLAGS -> {
                openOverlay(BrowserOverlay.FLAGS)
                return
            }
        }

        val st = _uiState.value
        val active = st.activeTab ?: return

        if (TwUrlParser.isNewTabUrl(normalized)) {
            updateTab(active.id) {
                it.copy(
                    url = TwUrlParser.URL_NEWTAB,
                    title = if (it.isIncognito) "New Incognito tab" else "New tab",
                    isLoading = false,
                    progress = 0,
                    isSecure = true,
                    favicon = null,
                )
            }
            return
        }

        updateTab(active.id) {
            it.copy(
                url = normalized,
                title = TwUrlParser.extractHost(normalized),
                isLoading = true,
                progress = 15,
                isSecure = TwUrlParser.isSecureUrl(normalized),
            )
        }

        webViewManager.loadUrl(
            tabId = active.id,
            url = normalized,
            isIncognito = active.isIncognito,
            isDesktopSite = active.isDesktopSite,
            settings = st.settings,
            darkMode = st.isDarkResolved,
        )
    }

    fun navigateHome() {
        val home = _uiState.value.settings.homepageUrl.ifBlank { TwUrlParser.URL_NEWTAB }
        navigateActiveTab(home)
    }

    fun handleIncomingExternalUrl(url: String) {
        if (url.isBlank()) return
        openNewTab(url = url, incognito = false)
    }

    // --- Tab Management ---

    fun openNewTab(
        url: String = TwUrlParser.URL_NEWTAB,
        incognito: Boolean = false,
        groupId: String? = null,
        switchToTab: Boolean = true,
    ) {
        captureActiveTabThumbnail()
        val st = _uiState.value
        val newTab = BrowserTab(
            id = newId("tab"),
            title = if (incognito) "New Incognito tab" else "New tab",
            url = TwUrlParser.URL_NEWTAB,
            isIncognito = incognito,
            isDesktopSite = st.settings.desktopSiteByDefault,
            groupId = groupId,
        )
        _uiState.update {
            it.copy(
                tabs = it.tabs + newTab,
                activeTabId = if (switchToTab) newTab.id else it.activeTabId,
                overlay = if (switchToTab) BrowserOverlay.NONE else it.overlay,
                isFindInPageOpen = false,
                isToolbarHidden = false,
            )
        }
        if (!TwUrlParser.isNewTabUrl(url)) {
            if (switchToTab) {
                navigateActiveTab(url)
            } else {
                val normalized = TwUrlParser.normalizeInternalUrl(url)
                updateTab(newTab.id) {
                    it.copy(
                        url = normalized,
                        title = TwUrlParser.extractHost(normalized),
                        isLoading = true,
                        progress = 15,
                        isSecure = TwUrlParser.isSecureUrl(normalized),
                    )
                }
                webViewManager.loadUrl(
                    tabId = newTab.id,
                    url = normalized,
                    isIncognito = incognito,
                    isDesktopSite = newTab.isDesktopSite,
                    settings = st.settings,
                    darkMode = st.isDarkResolved,
                )
            }
        }
    }

    fun selectTab(tabId: String) {
        if (_uiState.value.activeTabId != tabId) {
            captureActiveTabThumbnail()
        }
        _uiState.update { st ->
            st.copy(
                activeTabId = tabId,
                overlay = BrowserOverlay.NONE,
                isFindInPageOpen = false,
                isToolbarHidden = false,
                tabs = st.tabs.map { if (it.id == tabId) it.copy(lastAccessedAt = System.currentTimeMillis()) else it },
            )
        }
    }

    fun switchAdjacentTab(step: Int) {
        val st = _uiState.value
        if (!st.settings.toolbarSwipeEnabled) return
        val active = st.activeTab ?: return
        val pool = st.tabs.filter { it.isIncognito == active.isIncognito }
        if (pool.size <= 1) return
        val idx = pool.indexOfFirst { it.id == active.id }
        if (idx < 0) return
        val nextIdx = (idx + step).coerceIn(0, pool.lastIndex)
        if (nextIdx != idx) {
            selectTab(pool[nextIdx].id)
        }
    }

    fun closeTab(tabId: String) {
        val st = _uiState.value
        val target = st.tabs.firstOrNull { it.id == tabId } ?: return
        TwHaptics.confirm(getApplication())
        webViewManager.destroyTab(tabId, target.isIncognito)

        if (!target.isIncognito && !target.isNewTab) {
            val closedEntry = HistoryItem(newId("rc"), target.title, target.url, System.currentTimeMillis())
            val updatedClosed = (listOf(closedEntry) + st.recentClosedTabs).take(30)
            viewModelScope.launch { repo.saveRecentClosed(updatedClosed) }
        }

        val nextTabs = st.tabs.filterNot { it.id == tabId }
        val nextActiveId = if (st.activeTabId == tabId) {
            // If closing a child/popup tab, restore its intact parent opener tab first (exact Chrome behavior!)
            val parentStillOpen = target.openerTabId?.let { pid -> nextTabs.firstOrNull { it.id == pid } }
            val sameMode = nextTabs.lastOrNull { it.isIncognito == target.isIncognito }
            (parentStillOpen ?: sameMode ?: nextTabs.lastOrNull())?.id ?: ""
        } else {
            st.activeTabId
        }
        val activeGroupIds = nextTabs.mapNotNull { it.groupId }.toSet()

        _uiState.update {
            it.copy(
                tabs = nextTabs,
                tabGroups = it.tabGroups.filter { g -> g.id in activeGroupIds },
                activeTabId = nextActiveId,
                undoStack = if (!target.isIncognito) (it.undoStack + target).takeLast(10) else it.undoStack,
                snackbarMessage = "Closed ${target.title.take(28)}",
            )
        }
    }

    fun undoCloseTab() {
        val stack = _uiState.value.undoStack
        val tab = stack.lastOrNull() ?: return
        _uiState.update { it.copy(undoStack = stack.dropLast(1), snackbarMessage = null) }
        val groupStillExists = tab.groupId != null && _uiState.value.tabGroups.any { it.id == tab.groupId }
        openNewTab(url = tab.url, incognito = tab.isIncognito, groupId = if (groupStillExists) tab.groupId else null, switchToTab = true)
    }

    fun closeAllTabs(incognitoOnly: Boolean) {
        val st = _uiState.value
        val toClose = st.tabs.filter { it.isIncognito == incognitoOnly }
        toClose.forEach { webViewManager.destroyTab(it.id, it.isIncognito) }
        val remaining = st.tabs.filterNot { it.isIncognito == incognitoOnly }
        val nextTabs = remaining
        val activeGroupIds = nextTabs.mapNotNull { it.groupId }.toSet()
        _uiState.update {
            it.copy(
                tabs = nextTabs,
                tabGroups = it.tabGroups.filter { g -> g.id in activeGroupIds },
                activeTabId = nextTabs.lastOrNull()?.id ?: "",
                snackbarMessage = if (incognitoOnly) "Closed all Incognito tabs" else "Closed all tabs",
            )
        }
    }

    // --- Tab Groups (Complete System) ---

    fun createTabGroup(title: String, tabIds: List<String>, colorArgb: Long = TabGroupColors.first()) {
        if (tabIds.isEmpty()) return
        val group = TabGroup(
            id = newId("grp"),
            title = title.trim().ifBlank { "${tabIds.size} tabs" },
            colorArgb = colorArgb,
        )
        _uiState.update { st ->
            val updatedTabs = st.tabs.map { if (it.id in tabIds) it.copy(groupId = group.id) else it }
            val activeGroupIds = updatedTabs.mapNotNull { it.groupId }.toSet()
            st.copy(
                tabGroups = (st.tabGroups + group).filter { it.id in activeGroupIds },
                tabs = updatedTabs,
                snackbarMessage = "Created group \"${group.title}\"",
            )
        }
    }

    fun assignTabToGroup(tabId: String, groupId: String?) {
        _uiState.update { st ->
            val updatedTabs = st.tabs.map { if (it.id == tabId) it.copy(groupId = groupId) else it }
            val activeGroupIds = updatedTabs.mapNotNull { it.groupId }.toSet()
            val groupName = groupId?.let { gid -> st.tabGroups.firstOrNull { it.id == gid }?.title }
            st.copy(
                tabs = updatedTabs,
                tabGroups = st.tabGroups.filter { it.id in activeGroupIds },
                snackbarMessage = if (groupName != null) "Added tab to \"$groupName\"" else "Removed tab from group",
            )
        }
    }

    fun removeTabFromGroup(tabId: String) {
        assignTabToGroup(tabId, null)
    }

    fun renameAndRecolorGroup(groupId: String, newTitle: String, newColorArgb: Long) {
        _uiState.update { st ->
            val tabCount = st.tabs.count { it.groupId == groupId }
            val safeTitle = newTitle.trim().ifBlank { "$tabCount tabs" }
            st.copy(
                tabGroups = st.tabGroups.map { g ->
                    if (g.id == groupId) g.copy(title = safeTitle, colorArgb = newColorArgb) else g
                },
                snackbarMessage = "Updated group \"$safeTitle\"",
            )
        }
    }

    fun ungroupTabs(groupId: String) {
        val groupTitle = _uiState.value.tabGroups.firstOrNull { it.id == groupId }?.title ?: "group"
        _uiState.update { st ->
            st.copy(
                tabGroups = st.tabGroups.filterNot { it.id == groupId },
                tabs = st.tabs.map { if (it.groupId == groupId) it.copy(groupId = null) else it },
                snackbarMessage = "Ungrouped \"$groupTitle\"",
            )
        }
    }

    fun closeTabGroup(groupId: String) {
        val st = _uiState.value
        val groupTitle = st.tabGroups.firstOrNull { it.id == groupId }?.title ?: "group"
        val groupTabs = st.tabs.filter { it.groupId == groupId }
        groupTabs.forEach { tab ->
            webViewManager.destroyTab(tab.id, tab.isIncognito)
            if (!tab.isIncognito && !tab.isNewTab) {
                val closedEntry = HistoryItem(newId("rc"), tab.title, tab.url, System.currentTimeMillis())
                val updatedClosed = (listOf(closedEntry) + st.recentClosedTabs).take(30)
                viewModelScope.launch { repo.saveRecentClosed(updatedClosed) }
            }
        }
        val remaining = st.tabs.filterNot { it.groupId == groupId }
        val nextTabs = if (remaining.isEmpty()) listOf(BrowserTab(id = newId("tab"))) else remaining
        val nextActiveId = if (groupTabs.any { it.id == st.activeTabId }) nextTabs.last().id else st.activeTabId
        val activeGroupIds = nextTabs.mapNotNull { it.groupId }.toSet()
        _uiState.update {
            it.copy(
                tabs = nextTabs,
                tabGroups = it.tabGroups.filter { g -> g.id in activeGroupIds },
                activeTabId = nextActiveId,
                snackbarMessage = "Closed group \"$groupTitle\" (${groupTabs.size} tabs)",
            )
        }
    }

    fun deleteTabGroup(groupId: String) {
        ungroupTabs(groupId)
    }

    fun captureActiveTabThumbnail() {
        val active = _uiState.value.activeTab ?: return
        if (active.isNewTab) return
        val bmp = webViewManager.captureThumbnail(active.id) ?: return
        updateTab(active.id) { it.copy(thumbnail = bmp) }
    }

    // --- Page Actions ---

    fun goBack(): Boolean {
        val st = _uiState.value
        if (st.fullscreenVideo != null) {
            st.fullscreenVideo.callback.onCustomViewHidden()
            _uiState.update { it.copy(fullscreenVideo = null) }
            return true
        }
        if (st.isFindInPageOpen) {
            closeFindInPage()
            return true
        }
        if (st.overlay != BrowserOverlay.NONE) {
            closeOverlay()
            return true
        }
        val active = st.activeTab ?: return false
        if (!active.isNewTab && webViewManager.goBack(active.id)) {
            return true
        }
        // When at the root of a popup or target="_blank" child tab, pressing Back closes it and restores the intact parent page!
        if (active.openerTabId != null && st.tabs.any { it.id == active.openerTabId }) {
            closeTab(active.id)
            return true
        }
        if (!active.isNewTab) {
            navigateActiveTab(TwUrlParser.URL_NEWTAB)
            return true
        }
        return false
    }

    fun goForward() {
        val active = _uiState.value.activeTab ?: return
        webViewManager.goForward(active.id)
    }

    fun reloadOrStop() {
        val active = _uiState.value.activeTab ?: return
        if (active.isNewTab) return
        if (active.isLoading) {
            webViewManager.stopLoading(active.id)
            updateTab(active.id) { it.copy(isLoading = false, progress = 0) }
        } else {
            webViewManager.reload(active.id)
        }
    }

    fun toggleDesktopSite() {
        val st = _uiState.value
        val active = st.activeTab ?: return
        val newDesktop = !active.isDesktopSite
        val targetUrl = if (!active.isNewTab && !active.url.startsWith("tw://")) {
            TwEngineBridge.rewriteUrlForDesktopMode(active.url, newDesktop)
        } else {
            active.url
        }
        updateTab(active.id) { it.copy(isDesktopSite = newDesktop, url = targetUrl) }
        webViewManager.getExisting(active.id)?.let { wv ->
            webViewManager.applySettingsIfChanged(active.id, wv, active.isIncognito, newDesktop, st.settings, st.isDarkResolved)
            if (!active.isNewTab && !active.url.startsWith("tw://")) {
                if (targetUrl != active.url) {
                    webViewManager.loadUrl(active.id, targetUrl, active.isIncognito, newDesktop, st.settings, st.isDarkResolved)
                } else {
                    wv.reload()
                }
            }
        }
        showMessage(if (newDesktop) "Desktop site enabled" else "Mobile site enabled")
    }

    fun togglePinTab(tabId: String) {
        val tab = _uiState.value.tabs.firstOrNull { it.id == tabId } ?: return
        val nextPinned = !tab.isPinned
        updateTab(tabId) { it.copy(isPinned = nextPinned) }
        showMessage(if (nextPinned) "Pinned \"${tab.title.take(20)}\"" else "Unpinned tab")
    }

    fun toggleMuteTab(tabId: String) {
        val tab = _uiState.value.tabs.firstOrNull { it.id == tabId } ?: return
        val nextMuted = !tab.isMuted
        updateTab(tabId) { it.copy(isMuted = nextMuted) }
        webViewManager.applyTabMute(tabId, nextMuted)
        showMessage(if (nextMuted) "Site muted" else "Site unmuted")
    }

    fun bookmarkTab(tabId: String) {
        val tab = _uiState.value.tabs.firstOrNull { it.id == tabId } ?: return
        if (tab.isNewTab) {
            showMessage("Open a webpage to bookmark")
            return
        }
        if (_uiState.value.bookmarks.any { it.url == tab.url }) {
            showMessage("Already bookmarked")
            return
        }
        addBookmark(tab.title.ifBlank { tab.url }, tab.url)
    }

    fun duplicateActiveTab() {
        val active = _uiState.value.activeTab ?: return
        openNewTab(url = active.url, incognito = active.isIncognito, groupId = active.groupId, switchToTab = true)
        showMessage("Tab duplicated")
    }

    fun translateCurrentPage(targetLangCode: String? = null) {
        val st = _uiState.value
        val active = st.activeTab ?: return
        if (active.isNewTab || active.url.startsWith("tw://") || active.url.startsWith("file://")) {
            showMessage("Open a webpage to translate")
            return
        }
        val rawLang = targetLangCode ?: st.settings.preferredLanguageCode.substringBefore('-').ifBlank { "en" }
        val lang = rawLang.lowercase()
        val translatedUrl = buildTranslateProxyUrl(active.url, lang)
        navigateActiveTab(translatedUrl)
        showMessage("Translating page to ${lang.uppercase()}...")
    }

    private fun buildTranslateProxyUrl(rawUrl: String, targetLang: String): String {
        return runCatching {
            val uri = android.net.Uri.parse(rawUrl)
            val host = uri.host ?: return rawUrl
            // If already translated, swap target language cleanly
            if (host.endsWith(".translate.goog")) {
                val builder = uri.buildUpon().clearQuery()
                uri.queryParameterNames.forEach { key ->
                    if (key != "_x_tr_tl" && key != "_x_tr_hl") {
                        uri.getQueryParameter(key)?.let { builder.appendQueryParameter(key, it) }
                    }
                }
                builder.appendQueryParameter("_x_tr_tl", targetLang)
                builder.appendQueryParameter("_x_tr_hl", targetLang)
                return builder.build().toString()
            }
            // Google Translate proxy format: replace '-' with '--' and '.' with '-'
            val proxyHost = host.replace("-", "--").replace(".", "-") + ".translate.goog"
            val builder = uri.buildUpon().scheme("https").authority(proxyHost)
            builder.appendQueryParameter("_x_tr_sl", "auto")
            builder.appendQueryParameter("_x_tr_tl", targetLang)
            builder.appendQueryParameter("_x_tr_hl", targetLang)
            builder.appendQueryParameter("_x_tr_pto", "wapp")
            builder.build().toString()
        }.getOrElse {
            "https://translate.google.com/website?sl=auto&tl=$targetLang&u=${android.net.Uri.encode(rawUrl)}"
        }
    }

    fun refreshCacheSize() {
        val bytes = TwEngineBridge.getCacheSizeBytes(getApplication<Application>().applicationContext)
        _uiState.update {
            it.copy(
                cacheSizeBytes = bytes,
                nativeLoaded = TwNativeCore.isNativeLoaded(),
                nativeTelemetry = TwNativeCore.getTelemetrySummary(),
                nativePropertiesDump = TwNativeCore.getAllPropertiesFormatted(),
                blockedTrackersCount = TwNativeCore.getBlockedCount(),
                strippedParamsCount = TwNativeCore.getStrippedParamCount(),
                totalBlockRulesCount = TwNativeCore.getTotalBlockRulesCount(),
            )
        }
    }

    fun runNativePowerBenchmark() {
        val res = TwNativeCore.runPowerBenchmark()
        _uiState.update { it.copy(benchmarkResult = res) }
        refreshCacheSize()
        showMessage("C++20 benchmark completed")
    }

    fun addCustomBlockDomain(domain: String) {
        if (domain.isBlank()) return
        TwNativeCore.addCustomBlockRule(domain.trim())
        refreshCacheSize()
        showMessage("Added C++ block rule: ${domain.trim()}")
    }

    fun resolveJsDialog(confirmed: Boolean, promptValue: String = "") {
        val req = _uiState.value.jsDialogRequest ?: return
        _uiState.update { it.copy(jsDialogRequest = null) }
        runCatching {
            when (req.kind) {
                JsDialogKind.ALERT -> req.jsResult?.confirm()
                JsDialogKind.CONFIRM -> if (confirmed) req.jsResult?.confirm() else req.jsResult?.cancel()
                JsDialogKind.PROMPT -> if (confirmed) req.jsPromptResult?.confirm(promptValue) else req.jsPromptResult?.cancel()
            }
        }
    }

    override fun onJsDialogRequested(request: JsDialogRequest) {
        // Safely dismiss any previous pending JS dialog so WebView never blocks
        _uiState.value.jsDialogRequest?.let { prev ->
            runCatching {
                prev.jsResult?.cancel()
                prev.jsPromptResult?.cancel()
            }
        }
        _uiState.update { it.copy(jsDialogRequest = request) }
    }

    fun setCustomNativeProperty(key: String, value: String) {
        if (key.isBlank()) return
        TwNativeCore.setProperty(key.trim(), value.trim())
        refreshCacheSize()
        showMessage("C++ Property updated: ${key.trim()}")
    }

    fun resetNativeShieldCounters() {
        TwNativeCore.resetCounters()
        refreshCacheSize()
        showMessage("Native Shield counters reset")
    }

    fun buildProfileBackupText(): String {
        val st = _uiState.value
        return buildString {
            appendLine("=== TW BROWSER V3.0 PROFILE & PROPERTY BACKUP ===")
            appendLine("Creator: TW MRMK (arisu) | Package: com.tw.browser")
            appendLine("Bookmarks: ${st.bookmarks.size} | Shortcuts: ${st.shortcuts.size} | Saved Passwords: ${st.savedPasswords.size} | Addresses: ${st.savedAddresses.size}")
            appendLine("--- Native C++20 Properties ---")
            appendLine(TwNativeCore.getAllPropertiesFormatted())
            appendLine("--- Bookmarks ---")
            st.bookmarks.forEach { appendLine("${it.title} -> ${it.url}") }
        }
    }

    fun resetAllSettings() {
        val defaults = BrowserSettings()
        updateSettings { defaults }
        showMessage("All settings reset to defaults")
    }

    fun clearAllDownloads() {
        viewModelScope.launch { repo.saveDownloads(emptyList()) }
        showMessage("Cleared download history")
    }

    fun addSavedPassword(site: String, username: String, password: String) {
        val cleanSite = site.trim()
        val encrypted = TwNativeCore.encryptVaultValue(password, cleanSite)
        val entry = SavedPasswordItem(newId("pwd"), cleanSite, username.trim(), encrypted)
        val persistedList = listOf(entry) + _uiState.value.savedPasswords.map {
            it.copy(password = TwNativeCore.encryptVaultValue(it.password, it.site))
        }
        viewModelScope.launch { repo.savePasswords(persistedList) }
        showMessage("Password encrypted (C++20) & saved for $cleanSite")
    }

    fun deleteSavedPassword(id: String) {
        val updated = _uiState.value.savedPasswords.filterNot { it.id == id }.map {
            it.copy(password = TwNativeCore.encryptVaultValue(it.password, it.site))
        }
        viewModelScope.launch { repo.savePasswords(updated) }
    }

    fun addSavedAddress(fullName: String, street: String, city: String, phone: String, email: String) {
        val entry = SavedAddressItem(newId("addr"), fullName.trim(), street.trim(), city.trim(), phone.trim(), email.trim())
        viewModelScope.launch { repo.saveAddresses(listOf(entry) + _uiState.value.savedAddresses) }
        showMessage("Address saved locally")
    }

    fun deleteSavedAddress(id: String) {
        val updated = _uiState.value.savedAddresses.filterNot { it.id == id }
        viewModelScope.launch { repo.saveAddresses(updated) }
    }

    fun dismissDownloadBanner() {
        downloadBannerJob?.cancel()
        _uiState.update { it.copy(activeDownloadBanner = null) }
    }

    // --- Find in Page ---

    fun openFindInPage() {
        _uiState.update {
            it.copy(
                isFindInPageOpen = true,
                findQuery = "",
                findActiveMatch = 0,
                findTotalMatches = 0,
            )
        }
    }

    fun updateFindQuery(query: String) {
        _uiState.update { it.copy(findQuery = query) }
        val active = _uiState.value.activeTab ?: return
        webViewManager.findInPage(active.id, query)
    }

    fun findNext(forward: Boolean) {
        val active = _uiState.value.activeTab ?: return
        webViewManager.findNext(active.id, forward)
    }

    fun closeFindInPage() {
        val active = _uiState.value.activeTab
        if (active != null) {
            webViewManager.clearFind(active.id)
        }
        _uiState.update {
            it.copy(
                isFindInPageOpen = false,
                findQuery = "",
                findActiveMatch = 0,
                findTotalMatches = 0,
            )
        }
    }

    // --- Bookmarks, History, Downloads, Shortcuts ---

    fun toggleCurrentBookmark() {
        val st = _uiState.value
        val active = st.activeTab ?: return
        if (active.isNewTab) return
        val existing = st.bookmarks.firstOrNull { it.url == active.url }
        val updated = if (existing != null) {
            showMessage("Removed bookmark")
            st.bookmarks.filterNot { it.id == existing.id }
        } else {
            showMessage("Bookmarked \"${active.title.take(24)}\"")
            listOf(BookmarkItem(newId("bm"), active.title.ifBlank { active.url }, active.url)) + st.bookmarks
        }
        viewModelScope.launch { repo.saveBookmarks(updated) }
    }

    fun addBookmark(title: String, url: String, folder: String = "Mobile bookmarks") {
        val updated = listOf(BookmarkItem(newId("bm"), title.ifBlank { url }, url, folder)) + _uiState.value.bookmarks
        viewModelScope.launch { repo.saveBookmarks(updated) }
        showMessage("Bookmark added")
    }

    fun deleteBookmark(id: String) {
        val updated = _uiState.value.bookmarks.filterNot { it.id == id }
        viewModelScope.launch { repo.saveBookmarks(updated) }
    }

    fun deleteHistoryByUrl(url: String) {
        val item = _uiState.value.history.firstOrNull { it.url == url } ?: return
        deleteHistoryItem(item.id)
        _uiState.update { st -> st.copy(history = st.history.filterNot { it.id == item.id }) }
    }

    /** Pressing edit on the current page should bring back the search terms, not the URL. */
    fun queryForEdit(url: String): String {
        return try {
            val uri = android.net.Uri.parse(url)
            val query = uri.getQueryParameter("q")
                ?: uri.getQueryParameter("query")
                ?: uri.getQueryParameter("p")
                ?: uri.getQueryParameter("text")
            if (!query.isNullOrBlank()) query else url
        } catch (t: Throwable) {
            url
        }
    }

    fun setHomeSection(key: String, enabled: Boolean) {
        updateSettings {
            when (key) {
                "shortcuts" -> it.copy(homeShowShortcuts = enabled)
                "stats" -> it.copy(homeShowStats = enabled)
                "recent" -> it.copy(homeShowRecent = enabled)
                "bookmarks" -> it.copy(homeShowBookmarks = enabled)
                else -> it
            }
        }
    }

    fun completeOnboarding(engineName: String) {
        updateSettings {
            it.copy(
                hasCompletedOnboarding = true,
                searchEngineName = engineName,
            )
        }
    }

    fun deleteHistoryItem(id: String) {
        val updated = _uiState.value.history.filterNot { it.id == id }
        viewModelScope.launch { repo.saveHistory(updated) }
    }

    fun deleteDownloadItem(id: String) {
        val updated = _uiState.value.downloads.filterNot { it.id == id }
        viewModelScope.launch { repo.saveDownloads(updated) }
    }

    fun saveCurrentPageOffline() {
        val active = _uiState.value.activeTab ?: return
        if (active.isNewTab) {
            showMessage("Open a webpage to save it")
            return
        }
        val downloadsDir = File(getApplication<Application>().filesDir, "tw_downloads").apply { mkdirs() }
        val cleanName = active.title.replace(Regex("[^a-zA-Z0-9._-]"), "_").take(32).ifBlank { "page" } + "_${System.currentTimeMillis() % 10000}.mht"
        val destFile = File(downloadsDir, cleanName)

        webViewManager.saveWebArchiveOffline(active.id, destFile) { ok ->
            val size = if (ok && destFile.exists()) destFile.length() else 0L
            val item = DownloadItem(
                id = newId("dl"),
                fileName = cleanName,
                url = active.url,
                mimeType = "multipart/related",
                sizeBytes = size,
                status = if (ok) "Saved offline" else "Saved link",
                localPath = if (ok) destFile.absolutePath else "",
            )
            viewModelScope.launch {
                repo.saveDownloads(listOf(item) + _uiState.value.downloads)
            }
            launchCompletedDownloadBanner(item)
        }
    }

    fun confirmPendingDownload(finalFileName: String) {
        val prompt = _uiState.value.pendingDownloadPrompt ?: return
        _uiState.update { it.copy(pendingDownloadPrompt = null) }
        val safeName = finalFileName.trim().ifBlank { prompt.suggestedFileName }
        executeLocalAndSystemDownload(prompt.url, safeName, prompt.mimeType, prompt.contentLength)
    }

    fun dismissPendingDownload() {
        _uiState.update { it.copy(pendingDownloadPrompt = null) }
    }

    fun triggerDirectDownload(url: String, isImage: Boolean) {
        val rawName = url.substringAfterLast('/').substringBefore('?').substringBefore('#')
        val ext = TwUrlParser.extractFileExtension(url, rawName, if (isImage) "image/jpeg" else null)
        val fileName = when {
            rawName.contains('.') && rawName.length <= 64 -> rawName
            isImage -> "image_${System.currentTimeMillis() % 100000}.${ext.lowercase()}"
            else -> "download_${System.currentTimeMillis() % 100000}.${if (ext == "FILE") "bin" else ext.lowercase()}"
        }
        val mime = when {
            isImage -> "image/${ext.lowercase().replace("jpg", "jpeg")}"
            ext == "PDF" -> "application/pdf"
            ext == "APK" -> "application/vnd.android.package-archive"
            ext == "ZIP" -> "application/zip"
            ext == "MP4" -> "video/mp4"
            ext == "MP3" -> "audio/mpeg"
            else -> "application/octet-stream"
        }
        onDownloadStarted(url, fileName, mime, 0L)
    }

    private fun executeLocalAndSystemDownload(url: String, fileName: String, mimeType: String, contentLength: Long) {
        // Also register with Android DownloadManager so user can find it in phone's /Download folder
        webViewManager.enqueueSystemDownload(url, null, mimeType, fileName)

        val dlId = newId("dl")
        val ext = TwUrlParser.extractFileExtension(url, fileName, mimeType)
        val downloadsDir = File(getApplication<Application>().filesDir, "tw_downloads").apply { mkdirs() }
        val uniqueFile = File(downloadsDir, "${System.currentTimeMillis() % 100000}_$fileName")

        downloadBannerJob?.cancel()
        downloadBannerJob = viewModelScope.launch {
            if (_uiState.value.settings.showDownloadBanner) {
                _uiState.update {
                    it.copy(
                        activeDownloadBanner = ActiveDownloadBanner(
                            id = dlId,
                            fileName = fileName,
                            url = url,
                            mimeType = mimeType,
                            extension = ext,
                            sizeBytes = contentLength,
                            progress = 0.08f,
                            isCompleted = false,
                        ),
                    )
                }
            }

            // Stream file to local app storage so downloaded images/videos/songs open 100% OFFLINE!
            val savedSize = withContext(Dispatchers.IO) {
                runCatching {
                    val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 12_000
                        readTimeout = 25_000
                        instanceFollowRedirects = true
                        setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 15) TWBrowser/3.0 Mobile")
                    }
                    val total = conn.contentLengthLong.takeIf { it > 0L } ?: contentLength
                    var copied = 0L
                    conn.inputStream.use { input ->
                        FileOutputStream(uniqueFile).use { output ->
                            val buf = ByteArray(16 * 1024)
                            var lastEmit = 0L
                            while (true) {
                                val n = input.read(buf)
                                if (n <= 0) break
                                output.write(buf, 0, n)
                                copied += n
                                val now = System.currentTimeMillis()
                                if (now - lastEmit > 160L && _uiState.value.settings.showDownloadBanner) {
                                    lastEmit = now
                                    val p = if (total > 0L) (copied.toFloat() / total.toFloat()).coerceIn(0.1f, 0.96f) else 0.55f
                                    _uiState.update { st ->
                                        st.copy(activeDownloadBanner = st.activeDownloadBanner?.copy(progress = p))
                                    }
                                }
                            }
                        }
                    }
                    conn.disconnect()
                    copied
                }.getOrDefault(-1L)
            }

            val finalLocalPath = if (savedSize > 0L && uniqueFile.exists()) uniqueFile.absolutePath else ""
            val item = DownloadItem(
                id = dlId,
                fileName = fileName,
                url = url,
                mimeType = mimeType,
                sizeBytes = if (savedSize > 0L) savedSize else contentLength,
                status = if (finalLocalPath.isNotEmpty()) "Downloaded offline" else "Completed",
                localPath = finalLocalPath,
            )
            repo.saveDownloads(listOf(item) + _uiState.value.downloads)

            if (_uiState.value.settings.showDownloadBanner) {
                _uiState.update {
                    it.copy(
                        activeDownloadBanner = ActiveDownloadBanner(
                            id = item.id,
                            fileName = item.fileName,
                            url = item.url,
                            mimeType = item.mimeType,
                            extension = ext,
                            sizeBytes = item.sizeBytes,
                            progress = 1f,
                            isCompleted = true,
                        ),
                    )
                }
                delay(4200L)
                _uiState.update { it.copy(activeDownloadBanner = null) }
            }
        }
    }

    private fun launchCompletedDownloadBanner(item: DownloadItem) {
        if (!_uiState.value.settings.showDownloadBanner) {
            showMessage("Saved ${item.fileName}")
            return
        }
        downloadBannerJob?.cancel()
        val ext = TwUrlParser.extractFileExtension(item.url, item.fileName, item.mimeType)
        downloadBannerJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    activeDownloadBanner = ActiveDownloadBanner(
                        id = item.id,
                        fileName = item.fileName,
                        url = item.url,
                        mimeType = item.mimeType,
                        extension = ext,
                        sizeBytes = item.sizeBytes,
                        progress = 1f,
                        isCompleted = true,
                    ),
                )
            }
            delay(4200L)
            _uiState.update { it.copy(activeDownloadBanner = null) }
        }
    }

    fun addShortcut(title: String, url: String) {
        val normalized = TwUrlParser.resolveOmniboxInput(url, _uiState.value.settings.searchEngine, true)
        val color = TabGroupColors[_uiState.value.shortcuts.size % TabGroupColors.size]
        val updated = _uiState.value.shortcuts + QuickShortcut(newId("sc"), title.ifBlank { TwUrlParser.extractHost(normalized) }, normalized, color)
        viewModelScope.launch { repo.saveShortcuts(updated) }
    }

    fun removeShortcut(id: String) {
        val updated = _uiState.value.shortcuts.filterNot { it.id == id }
        viewModelScope.launch { repo.saveShortcuts(updated) }
    }

    fun openPageInfo(open: Boolean) {
        _uiState.update { it.copy(isPageInfoOpen = open) }
    }

    fun openDeleteDataDialog(open: Boolean) {
        _uiState.update { it.copy(isDeleteDataDialogOpen = open) }
    }

    fun dismissContextMenu() {
        _uiState.update { it.copy(contextMenuTarget = null) }
    }

    fun clearBrowsingData(
        clearHistory: Boolean,
        clearCookies: Boolean,
        clearCache: Boolean,
        sinceMillis: Long,
    ) {
        viewModelScope.launch {
            if (clearHistory) {
                val kept = if (sinceMillis <= 0L) emptyList() else _uiState.value.history.filter { it.visitedAt < sinceMillis }
                repo.saveHistory(kept)
            }
            if (clearCookies) {
                webViewManager.clearAllCookies()
            }
            if (clearCache) {
                webViewManager.clearAllCaches()
                refreshCacheSize()
            }
            _uiState.update { it.copy(isDeleteDataDialogOpen = false) }
            showMessage("Cleared selected browsing data")
        }
    }

    // --- Settings ---

    fun updateSettings(transform: (BrowserSettings) -> BrowserSettings) {
        val updated = transform(_uiState.value.settings)
        _uiState.update { it.copy(settings = updated) }
        viewModelScope.launch { repo.saveSettings(updated) }
        // Re-apply settings to all open WebViews immediately
        val dark = _uiState.value.isDarkResolved
        _uiState.value.tabs.forEach { tab ->
            webViewManager.getExisting(tab.id)?.let { wv ->
                webViewManager.applySettingsIfChanged(tab.id, wv, tab.isIncognito, tab.isDesktopSite, updated, dark)
            }
        }
    }

    fun showMessage(message: String) {
        _uiState.update { it.copy(snackbarMessage = message) }
    }

    fun consumeSnackbar() {
        // Keep undoStack: a later undo must not erase the earlier ones.
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    // --- WebViewCallbacks ---

    override fun onPageStarted(tabId: String, url: String) {
        updateTab(tabId) {
            it.copy(
                url = url,
                isLoading = true,
                progress = 15,
                isSecure = TwUrlParser.isSecureUrl(url),
            )
        }
    }

    override fun onPageFinished(
        tabId: String,
        url: String,
        title: String,
        canGoBack: Boolean,
        canGoForward: Boolean,
        sslSummary: String,
    ) {
        val tab = _uiState.value.tabs.firstOrNull { it.id == tabId }
        updateTab(tabId) {
            it.copy(
                url = url,
                title = title,
                isLoading = false,
                progress = 100,
                canGoBack = canGoBack,
                canGoForward = canGoForward,
                isSecure = TwUrlParser.isSecureUrl(url),
                sslSummary = sslSummary,
            )
        }
        if (tab != null && !tab.isIncognito && !TwUrlParser.isNewTabUrl(url) && !url.startsWith("data:")) {
            recordHistory(title, url)
        }
    }

    override fun onProgressChanged(tabId: String, progress: Int) {
        // WebView fires this dozens of times per page load. Each update recomposes the whole
        // browser shell, so ignore small steps in the middle of the bar.
        val current = _uiState.value.tabs.firstOrNull { it.id == tabId } ?: return
        if (progress in 11..99 && kotlin.math.abs(progress - current.progress) < 10) return
        updateTab(tabId) {
            it.copy(
                progress = progress,
                isLoading = progress in 1..99,
            )
        }
    }

    override fun onTitleReceived(tabId: String, title: String) {
        updateTab(tabId) { it.copy(title = title) }
    }

    override fun onFaviconReceived(tabId: String, icon: Bitmap?) {
        updateTab(tabId) { it.copy(favicon = icon) }
    }

    override fun onInternalRouteRequested(tabId: String, normalizedUrl: String) {
        navigateActiveTab(normalizedUrl)
    }

    override fun onDownloadStarted(url: String, fileName: String, mimeType: String, contentLength: Long) {
        if (_uiState.value.settings.notificationsEnabled) {
            TwNotifications.notifyDownloadStarted(getApplication(), fileName)
        }
        if (_uiState.value.settings.askWhereToSaveDownloads) {
            _uiState.update {
                it.copy(
                    pendingDownloadPrompt = PendingDownloadPrompt(
                        url = url,
                        suggestedFileName = fileName,
                        mimeType = mimeType,
                        contentLength = contentLength,
                    ),
                )
            }
        } else {
            executeLocalAndSystemDownload(url, fileName, mimeType, contentLength)
        }
    }

    override fun onPopupRedirectBlocked(blockedUrl: String) {
        showMessage("Blocked popup redirect to ${TwUrlParser.extractHost(blockedUrl)}")
    }

    override fun onAudioStateProbed(tabId: String, isPlayingAudio: Boolean) {
        updateTab(tabId) {
            if (it.isPlayingAudio != isPlayingAudio) it.copy(isPlayingAudio = isPlayingAudio) else it
        }
    }

    override fun onExternalAppPromptRequested(tabId: String, result: TwExternalNavigationHandler.NavigationResult) {
        _uiState.update { it.copy(pendingExternalAppPrompt = ExternalAppPromptState(tabId, result)) }
    }

    override fun onExternalAppMissing(url: String) {
        showMessage("No installed app can open this link")
    }

    override fun onDebugNote(message: String) {
        showMessage(message)
    }

    override fun onCreateChildWindow(parentTabId: String, isDialog: Boolean, isIncognito: Boolean): android.webkit.WebView? {
        val st = _uiState.value
        val parent = st.tabs.firstOrNull { it.id == parentTabId }
        val childId = newId("tab")
        val childTab = BrowserTab(
            id = childId,
            title = if (isDialog) "Popup" else "Loading...",
            url = "about:blank",
            isIncognito = isIncognito,
            isDesktopSite = parent?.isDesktopSite ?: st.settings.desktopSiteByDefault,
            groupId = parent?.groupId,
            openerTabId = parentTabId,
            isPopup = isDialog,
            isLoading = true,
            progress = 15,
        )
        captureActiveTabThumbnail()
        webViewManager.markChildWindow(childId)
        val childWebView = webViewManager.getOrCreateWebView(
            tabId = childId,
            isIncognito = isIncognito,
            isDesktopSite = childTab.isDesktopSite,
            settings = st.settings,
            darkMode = st.isDarkResolved,
        )
        webViewManager.markChildWindowUserGesture(childId)
        _uiState.update {
            it.copy(
                tabs = it.tabs + childTab,
                activeTabId = childId,
                overlay = BrowserOverlay.NONE,
                isFindInPageOpen = false,
                isToolbarHidden = false,
            )
        }
        return childWebView
    }

    override fun onCloseChildWindow(tabId: String) {
        val exists = _uiState.value.tabs.any { it.id == tabId }
        if (exists) {
            closeTab(tabId)
        }
    }

    override fun onPopupWindowBlocked(parentTabId: String) {
        showMessage("Popup blocked")
    }

    fun setAppLinkOverride(packageName: String, host: String, override: AppLinkOverride) {
        val key = TwExternalNavigationHandler.overrideKey(packageName, host)
        updateSettings { st ->
            st.copy(appLinkOverrides = st.appLinkOverrides + (key to override))
        }
    }

    fun confirmOpenExternalApp(
        chosenCandidate: TwExternalNavigationHandler.AppCandidate? = null,
        rememberOverride: AppLinkOverride? = null,
    ) {
        val pending = _uiState.value.pendingExternalAppPrompt ?: return
        _uiState.update { it.copy(pendingExternalAppPrompt = null) }

        val targetPkg = chosenCandidate?.packageName ?: pending.result.targetPackage
        val intent = chosenCandidate?.launchIntent ?: pending.result.launchIntent
        val origUrl = pending.result.originalUrl
        if (rememberOverride != null && targetPkg.isNotBlank() && origUrl.startsWith("https://", ignoreCase = true)) {
            val host = TwUrlParser.extractRawHost(origUrl)
            if (host.isNotBlank()) {
                setAppLinkOverride(targetPkg, host, rememberOverride)
            }
        }

        val launched = if (intent != null) {
            TwExternalNavigationHandler.safeLaunch(getApplication<Application>().applicationContext, intent)
        } else {
            false
        }
        if (!launched) {
            val fallback = pending.result.fallbackUrl ?: pending.result.originalUrl
            if (fallback.startsWith("http://") || fallback.startsWith("https://")) {
                webViewManager.loadUrlInBrowserForced(pending.tabId, fallback)
            } else {
                showMessage("Unable to open external app")
            }
        }
    }

    fun cancelOpenExternalApp(rememberNever: Boolean = false) {
        val pending = _uiState.value.pendingExternalAppPrompt ?: return
        _uiState.update { it.copy(pendingExternalAppPrompt = null) }

        val origUrl = pending.result.originalUrl
        TwExternalNavigationHandler.markNoHandoffForSession(pending.tabId, origUrl)
        if (rememberNever && origUrl.startsWith("https://", ignoreCase = true)) {
            val host = TwUrlParser.extractRawHost(origUrl)
            if (host.isNotBlank()) {
                val pkgs = pending.result.candidates.map { it.packageName }.ifEmpty {
                    listOfNotNull(pending.result.targetPackage.takeIf { it.isNotBlank() })
                }
                pkgs.forEach { pkg -> setAppLinkOverride(pkg, host, AppLinkOverride.NEVER) }
            }
        }

        val stayUrl = pending.result.fallbackUrl ?: origUrl
        if (stayUrl.startsWith("http://") || stayUrl.startsWith("https://")) {
            webViewManager.loadUrlInBrowserForced(pending.tabId, stayUrl)
        }
    }

    override fun onLongPressTarget(target: ContextMenuTarget) {
        _uiState.update { it.copy(contextMenuTarget = target) }
    }

    override fun onFindMatchesUpdated(activeIndex: Int, totalCount: Int) {
        _uiState.update {
            it.copy(findActiveMatch = activeIndex, findTotalMatches = totalCount)
        }
    }

    override fun onShowCustomFullscreenView(view: View, callback: WebChromeClient.CustomViewCallback) {
        _uiState.update { it.copy(fullscreenVideo = FullscreenVideoState(view, callback)) }
    }

    override fun onHideCustomFullscreenView() {
        _uiState.update { it.copy(fullscreenVideo = null) }
    }

    override fun onScrollChanged(tabId: String, scrollY: Int, oldScrollY: Int) {
        if (tabId != _uiState.value.activeTabId) return
        if (!_uiState.value.settings.autoHideToolbarOnScroll) {
            if (_uiState.value.isToolbarHidden) {
                _uiState.update { it.copy(isToolbarHidden = false) }
            }
            return
        }
        val delta = scrollY - oldScrollY
        if (scrollY < 40 || delta < -18) {
            if (_uiState.value.isToolbarHidden) {
                _uiState.update { it.copy(isToolbarHidden = false) }
            }
        } else if (delta > 36 && scrollY > 180) {
            if (!_uiState.value.isToolbarHidden && !_uiState.value.isFindInPageOpen) {
                _uiState.update { it.copy(isToolbarHidden = true) }
            }
        }
    }

    override fun onCleared() {
        if (_uiState.value.settings.clearCacheOnExit) {
            webViewManager.clearAllCaches()
        }
        super.onCleared()
        webViewManager.destroyAll()
    }

    private fun recordHistory(title: String, url: String) {
        val current = _uiState.value.history
        val first = current.firstOrNull()
        if (first != null && first.url == url && (System.currentTimeMillis() - first.visitedAt) < 10_000L) {
            return
        }
        val entry = HistoryItem(newId("his"), title.ifBlank { url }, url, System.currentTimeMillis())
        val updated = (listOf(entry) + current).take(500)
        viewModelScope.launch { repo.saveHistory(updated) }
    }

    private fun updateTab(tabId: String, transform: (BrowserTab) -> BrowserTab) {
        _uiState.update { st ->
            st.copy(tabs = st.tabs.map { if (it.id == tabId) transform(it) else it })
        }
    }

    private fun newId(prefix: String): String = "${prefix}_${UUID.randomUUID().toString().take(8)}"
}
