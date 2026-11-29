package com.tw.browser.data

import android.graphics.Bitmap
import com.tw.browser.engine.TwUrlParser
import com.tw.browser.ui.theme.TwAccentTheme
import com.tw.browser.ui.theme.ThemeMode
import kotlinx.serialization.Serializable

data class BrowserTab(
    val id: String,
    val title: String = "New tab",
    val url: String = TwUrlParser.URL_NEWTAB,
    val isIncognito: Boolean = false,
    val isDesktopSite: Boolean = false,
    val progress: Int = 0,
    val isLoading: Boolean = false,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val favicon: Bitmap? = null,
    val thumbnail: Bitmap? = null,
    val groupId: String? = null,
    val openerTabId: String? = null,
    val isPopup: Boolean = false,
    val isPinned: Boolean = false,
    val isMuted: Boolean = false,
    val isPlayingAudio: Boolean = false,
    val isSecure: Boolean = true,
    val sslSummary: String = "",
    val lastAccessedAt: Long = System.currentTimeMillis(),
) {
    val isNewTab: Boolean
        get() = TwUrlParser.isNewTabUrl(url)
}

@Serializable
data class TabGroup(
    val id: String,
    val title: String,
    val colorArgb: Long = 0xFF1A73E8L,
)

@Serializable
data class BookmarkItem(
    val id: String,
    val title: String,
    val url: String,
    val folder: String = "Mobile bookmarks",
    val createdAt: Long = System.currentTimeMillis(),
)

@Serializable
data class HistoryItem(
    val id: String,
    val title: String,
    val url: String,
    val visitedAt: Long = System.currentTimeMillis(),
)

@Serializable
data class DownloadItem(
    val id: String,
    val fileName: String,
    val url: String,
    val mimeType: String = "application/octet-stream",
    val sizeBytes: Long = 0L,
    val downloadedAt: Long = System.currentTimeMillis(),
    val status: String = "Completed",
    val localPath: String = "",
)

data class PendingDownloadPrompt(
    val url: String,
    val suggestedFileName: String,
    val mimeType: String,
    val contentLength: Long,
)

@Serializable
data class QuickShortcut(
    val id: String,
    val title: String,
    val url: String,
    val colorArgb: Long = 0xFF1A73E8L,
)

data class DiscoverArticle(
    val id: String,
    val source: String,
    val title: String,
    val timeAgo: String,
    val url: String,
    val category: String,
    val accentArgb: Long,
)

enum class SuggestionType {
    DIRECT_URL,
    INTERNAL,
    SEARCH,
    HISTORY,
    BOOKMARK,
}

data class OmniboxSuggestion(
    val text: String,
    val subtitle: String = "",
    val targetUrl: String = "",
    val type: SuggestionType = SuggestionType.SEARCH,
)

data class ContextMenuTarget(
    val url: String,
    val title: String,
    val isImage: Boolean = false,
    val imageUrl: String? = null,
    val extension: String = "LINK",
    val isLink: Boolean = true,
)

data class ActiveDownloadBanner(
    val id: String,
    val fileName: String,
    val url: String,
    val mimeType: String,
    val extension: String,
    val sizeBytes: Long,
    val progress: Float = 0f,
    val isCompleted: Boolean = false,
)

enum class UserAgentPreset(val id: String, val label: String) {
    TW_MOBILE("TW_MOBILE", "TW Mobile (Default)"),
    DESKTOP_LINUX("DESKTOP_LINUX", "TW Desktop (Linux)"),
    DESKTOP_WINDOWS("DESKTOP_WINDOWS", "TW Desktop (Windows)"),
    SAFARI_IOS("SAFARI_IOS", "Safari Mobile (iOS)"),
    FIREFOX_ANDROID("FIREFOX_ANDROID", "Firefox Android"),
}

enum class ToolbarShortcutAction(val label: String) {
    NEW_TAB("New tab (+)"),
    SHARE("Share"),
    VOICE_SEARCH("Voice search"),
    BOOKMARK("Bookmark"),
    NONE("None"),
}

enum class SafeBrowsingLevel(val label: String, val description: String) {
    ENHANCED("Enhanced protection", "Faster, proactive protection against dangerous sites and downloads"),
    STANDARD("Standard protection", "Standard protection against websites and downloads known to be dangerous"),
    OFF("No protection (not recommended)", "Does not protect you against dangerous websites or downloads"),
}

@Serializable
enum class AppLinkOverride(val label: String) {
    ALWAYS("Always"),
    ASK("Ask"),
    NEVER("Never"),
}

@Serializable
data class SavedPasswordItem(
    val id: String,
    val site: String,
    val username: String,
    val password: String,
    val updatedAt: Long = System.currentTimeMillis(),
)

@Serializable
data class SavedAddressItem(
    val id: String,
    val fullName: String,
    val streetAddress: String,
    val city: String,
    val phone: String = "",
    val email: String = "",
)

@Serializable
data class BrowserSettings(
    val searchEngineName: String = TwUrlParser.SearchEngine.GOOGLE.name,
    val customSearchUrl: String = "",
    val searchSuggestionsEnabled: Boolean = true,
    val themeModeName: String = ThemeMode.SYSTEM.name,
    val accentThemeName: String = TwAccentTheme.DYNAMIC.name,
    val toolbarShortcutName: String = ToolbarShortcutAction.NEW_TAB.name,
    val addressBarAtBottom: Boolean = false,
    val autoHideToolbarOnScroll: Boolean = true,
    val enhancedLoadingBar: Boolean = true,
    val showHomeButton: Boolean = true,
    val homepageUrl: String = TwUrlParser.URL_NEWTAB,
    val showDiscoverFeed: Boolean = true,
    val openLinksInBackground: Boolean = true,
    val showTabGroupStrip: Boolean = true,
    val confirmCloseAllTabs: Boolean = true,
    val showDownloadBanner: Boolean = true,
    val askBeforeExternalApp: Boolean = false,
    val hasCompletedOnboarding: Boolean = false,
    val homeShowShortcuts: Boolean = true,
    val homeShowStats: Boolean = true,
    val homeShowRecent: Boolean = true,
    val homeShowBookmarks: Boolean = true,
    val notificationsEnabled: Boolean = true,
    val stayInBrowserForSameSite: Boolean = false,
    val appLinkOverrides: Map<String, AppLinkOverride> = emptyMap(),
    val javaScriptEnabled: Boolean = true,
    val loadImagesAutomatically: Boolean = true,
    val geolocationEnabled: Boolean = true,
    val cameraPermissionAllowed: Boolean = false,
    val micPermissionAllowed: Boolean = false,
    val siteNotificationsAllowed: Boolean = false,
    val siteSoundAllowed: Boolean = true,
    val clipboardAccessAllowed: Boolean = true,
    val mediaAutoplayAllowed: Boolean = true,
    val blockPopups: Boolean = true,
    val blockThirdPartyCookies: Boolean = false,
    val incognitoBlockThirdPartyCookies: Boolean = true,
    val safeBrowsingEnabled: Boolean = true,
    val safeBrowsingLevelName: String = SafeBrowsingLevel.STANDARD.name,
    val preloadPagesEnabled: Boolean = true,
    val httpsFirstEnabled: Boolean = true,
    val strictMixedContent: Boolean = false,
    val doNotTrack: Boolean = false,
    val clearCacheOnExit: Boolean = false,
    val desktopSiteByDefault: Boolean = false,
    val userAgentPresetId: String = UserAgentPreset.TW_MOBILE.id,
    val forceDarkWebPages: Boolean = false,
    val forceEnableZoom: Boolean = false,
    val textZoomPercent: Int = 100,
    val toolbarSwipeEnabled: Boolean = true,
    val preferredLanguageCode: String = "en-US",
    val offerTranslatePages: Boolean = true,
    val autofillFormsEnabled: Boolean = true,
    val savePasswordsEnabled: Boolean = true,
    val autoSignInEnabled: Boolean = true,
    val saveAddressesEnabled: Boolean = true,
    val savePaymentMethodsEnabled: Boolean = false,
    val askWhereToSaveDownloads: Boolean = false,
    val downloadNotificationsEnabled: Boolean = true,
    val downloadWifiOnlyReminder: Boolean = false,
    val autoCloseInactiveTabsDays: Int = 0, // 0 = Never, 7, 14, 21
    val simplifiedViewEnabled: Boolean = false,
    val adBlockEnabled: Boolean = true,
    val stripTrackingParams: Boolean = true,
    val fingerprintGuardEnabled: Boolean = true,
    val turboPerformanceMode: Boolean = true,
) {
    val searchEngine: TwUrlParser.SearchEngine
        get() = TwUrlParser.SearchEngine.fromName(searchEngineName)

    val themeMode: ThemeMode
        get() = ThemeMode.entries.firstOrNull { it.name == themeModeName } ?: ThemeMode.SYSTEM

    val accentTheme: TwAccentTheme
        get() = TwAccentTheme.entries.firstOrNull { it.name == accentThemeName } ?: TwAccentTheme.DYNAMIC

    val toolbarShortcut: ToolbarShortcutAction
        get() = ToolbarShortcutAction.entries.firstOrNull { it.name == toolbarShortcutName } ?: ToolbarShortcutAction.NEW_TAB

    val safeBrowsingLevel: SafeBrowsingLevel
        get() = SafeBrowsingLevel.entries.firstOrNull { it.name == safeBrowsingLevelName } ?: SafeBrowsingLevel.STANDARD

    val userAgentPreset: UserAgentPreset
        get() = UserAgentPreset.entries.firstOrNull { it.id == userAgentPresetId } ?: UserAgentPreset.TW_MOBILE
}

enum class BrowserOverlay {
    NONE,
    OMNIBOX,
    TAB_SWITCHER,
    HISTORY,
    BOOKMARKS,
    DOWNLOADS,
    SETTINGS,
    APP_LINKS,
    ABOUT,
    FLAGS,
    RECENT_TABS,
}

object DefaultBrowserContent {
    val defaultShortcuts = listOf(
        QuickShortcut("sc_google", "Google", "https://www.google.com", 0xFF4285F4L),
        QuickShortcut("sc_youtube", "YouTube", "https://m.youtube.com", 0xFFFF0000L),
        QuickShortcut("sc_wiki", "Wikipedia", "https://en.m.wikipedia.org", 0xFF3366CCL),
        QuickShortcut("sc_github", "GitHub", "https://github.com", 0xFF24292FL),
        QuickShortcut("sc_reddit", "Reddit", "https://www.reddit.com", 0xFFFF4500L),
        QuickShortcut("sc_mdn", "MDN Docs", "https://developer.mozilla.org", 0xFF1A73E8L),
        QuickShortcut("sc_dino", "Dino Game", "tw://dino", 0xFF34A853L),
        QuickShortcut("sc_version", "tw://version", "tw://version", 0xFF9334E6L),
    )

    val defaultBookmarks = listOf(
        BookmarkItem("bm_1", "Google", "https://www.google.com", "Mobile bookmarks"),
        BookmarkItem("bm_2", "MDN Web Docs", "https://developer.mozilla.org", "Mobile bookmarks"),
        BookmarkItem("bm_3", "Wikipedia", "https://en.m.wikipedia.org", "Mobile bookmarks"),
        BookmarkItem("bm_4", "TW BROWSER Version", "tw://version", "Mobile bookmarks"),
    )

    val discoverArticles = listOf(
        DiscoverArticle(
            id = "disc_1",
            source = "Web Platform Blog",
            title = "How Blink, V8, and Skia power modern mobile web rendering on Android",
            timeAgo = "2h",
            url = "https://web.dev/blog",
            category = "Web Platform",
            accentArgb = 0xFF1A73E8L,
        ),
        DiscoverArticle(
            id = "disc_2",
            source = "web.dev",
            title = "Baseline Web Features & Progressive Web Apps on Mobile Browsers",
            timeAgo = "4h",
            url = "https://web.dev",
            category = "Developers",
            accentArgb = 0xFF188038L,
        ),
        DiscoverArticle(
            id = "disc_3",
            source = "Wikipedia",
            title = "Explore today's featured encyclopedia articles and current events",
            timeAgo = "5h",
            url = "https://en.m.wikipedia.org/wiki/Main_Page",
            category = "Knowledge",
            accentArgb = 0xFF5F6368L,
        ),
        DiscoverArticle(
            id = "disc_4",
            source = "TW BROWSER",
            title = "Inspect your TW Engine runtime, build metadata, and Creator info on tw://version",
            timeAgo = "Pinned",
            url = "tw://version",
            category = "Browser Info",
            accentArgb = 0xFF9334E6L,
        ),
    )
}
