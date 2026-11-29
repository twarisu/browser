package com.tw.browser

import android.Manifest
import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.print.PrintAttributes
import android.print.PrintManager
import android.speech.RecognizerIntent
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.core.content.ContextCompat
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.ui.unit.dp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tw.browser.data.BrowserOverlay
import com.tw.browser.engine.TwUrlParser
import com.tw.browser.ui.components.TwDownloadProgressBanner
import com.tw.browser.ui.components.TwExternalAppPromptSheet
import com.tw.browser.ui.components.TwFindInPageBar
import com.tw.browser.ui.components.TwLinkContextSheet
import com.tw.browser.ui.components.TwOmniboxOverlay
import com.tw.browser.ui.components.TwOverflowMenuOverlay
import com.tw.browser.ui.components.TwPageInfoSheet
import com.tw.browser.ui.components.TwTabGroupStrip
import com.tw.browser.ui.components.TwToolbar
import com.tw.browser.ui.components.DeleteBrowsingDataDialog
import com.tw.browser.ui.screens.AboutBrowserScreen
import com.tw.browser.ui.screens.AppLinksScreen
import com.tw.browser.ui.screens.BookmarksScreen
import com.tw.browser.ui.screens.TwTabSwitcherScreen
import com.tw.browser.ui.screens.DownloadsScreen
import com.tw.browser.ui.screens.FlagsScreen
import com.tw.browser.ui.screens.HistoryScreen
import com.tw.browser.ui.screens.IncognitoNewTabPage
import com.tw.browser.ui.screens.RecentTabsScreen
import com.tw.browser.ui.screens.SettingsScreen
import com.tw.browser.ui.screens.TwOnboardingScreen
import kotlinx.coroutines.withTimeoutOrNull
import com.tw.browser.util.TwHaptics
import com.tw.browser.ui.screens.StandardNewTabPage
import com.tw.browser.ui.theme.ThemeMode
import com.tw.browser.ui.theme.TwBrowserTheme
import com.tw.browser.viewmodel.BrowserViewModel
import com.tw.browser.viewmodel.JsDialogKind

class MainActivity : ComponentActivity() {

    private val browserViewModel: BrowserViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        handleIntent(intent)

        setContent {
            TwBrowserApp(viewModel = browserViewModel)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_VIEW) {
            val incomingUrl = intent.dataString
            if (!incomingUrl.isNullOrBlank()) {
                browserViewModel.handleIncomingExternalUrl(incomingUrl)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TwBrowserApp(viewModel: BrowserViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    // Nothing is drawn until DataStore has answered, otherwise the welcome screen
    // flashes for a frame before the saved settings arrive.
    if (!state.settingsLoaded) {
        TwBrowserTheme(themeMode = ThemeMode.SYSTEM) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
            )
        }
        return
    }

    // First run: welcome + search engine choice, before the browser shell is built.
    if (!state.settings.hasCompletedOnboarding) {
        TwBrowserTheme(
            themeMode = state.settings.themeMode,
            accentTheme = state.settings.accentTheme,
        ) {
            TwOnboardingScreen(onFinish = { engine -> viewModel.completeOnboarding(engine) })
        }
        return
    }
    val context = LocalContext.current
    val view = LocalView.current
    val snackbarHostState = remember { SnackbarHostState() }

    // Chrome-style notifications: ask once, then post download/site alerts.
    val notificationPermission = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                runCatching { notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS) }
            }
        }
    }

    val activeTab = state.activeTab
    val isIncognito = activeTab?.isIncognito == true
    val systemDark = isSystemInDarkTheme()
    val resolvedDark = when {
        isIncognito -> true
        state.settings.themeMode == ThemeMode.DARK -> true
        state.settings.themeMode == ThemeMode.LIGHT -> false
        else -> systemDark
    }

    LaunchedEffect(resolvedDark) {
        viewModel.updateResolvedDarkMode(resolvedDark)
    }

    SideEffect {
        val window = (view.context as? Activity)?.window
        if (window != null) {
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !resolvedDark
                isAppearanceLightNavigationBars = !resolvedDark
            }
        }
    }

    // Voice Search Launcher
    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val spoken = matches?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                viewModel.submitOmnibox(spoken)
            }
        }
    }

    val launchVoiceSearch: () -> Unit = {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to search with TW BROWSER")
        }
        runCatching {
            voiceLauncher.launch(intent)
        }.onFailure {
            viewModel.showMessage("Voice recognition is unavailable on this device")
        }
    }

    val shareText: (String, String) -> Unit = { title, url ->
        runCatching {
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, title)
                putExtra(Intent.EXTRA_TEXT, url)
            }
            context.startActivity(Intent.createChooser(sendIntent, "Share via TW BROWSER"))
        }
    }

    val copyToClipboard: (String) -> Unit = { text ->
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText("URL", text))
        viewModel.showMessage("Link copied")
    }

    val addToHomeScreen: (String, String) -> Unit = { title, url ->
        val pinned = runCatching {
            if (ShortcutManagerCompat.isRequestPinShortcutSupported(context)) {
                val launchIntent = Intent(context, MainActivity::class.java).apply {
                    action = Intent.ACTION_VIEW
                    data = Uri.parse(url)
                }
                val shortcut = ShortcutInfoCompat.Builder(context, "tw_sc_${url.hashCode()}")
                    .setShortLabel(title.ifBlank { TwUrlParser.extractHost(url) }.take(20))
                    .setIcon(IconCompat.createWithResource(context, R.mipmap.ic_launcher))
                    .setIntent(launchIntent)
                    .build()
                ShortcutManagerCompat.requestPinShortcut(context, shortcut, null)
                true
            } else {
                false
            }
        }.getOrDefault(false)
        if (pinned) {
            viewModel.showMessage("Added \"$title\" to Home screen")
        } else {
            viewModel.addShortcut(title, url)
            viewModel.showMessage("Added shortcut to New Tab page")
        }
    }

    val printCurrentPage: () -> Unit = {
        val tab = activeTab
        val wv = tab?.let { viewModel.webViewManager.getExisting(it.id) }
        if (tab != null && wv != null && !tab.isNewTab) {
            runCatching {
                val pm = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
                val jobName = "TW BROWSER - ${tab.title.take(32)}"
                val adapter = wv.createPrintDocumentAdapter(jobName)
                pm?.print(jobName, adapter, PrintAttributes.Builder().build())
            }.onFailure {
                viewModel.showMessage("Printing is unavailable on this device")
            }
        }
    }

    var manualRefreshing by remember { mutableStateOf(false) }
    var overflowMenuOpen by remember { mutableStateOf(false) }
    var showTranslateDialog by remember { mutableStateOf(false) }
    var pendingExpandedGroupId by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(activeTab?.isLoading) {
        if (activeTab?.isLoading == false) {
            manualRefreshing = false
        }
    }

    // TW-style Snackbar with UNDO for closed tabs
    LaunchedEffect(state.snackbarMessage, state.undoStack.size) {
        val msg = state.snackbarMessage ?: return@LaunchedEffect
        val canUndo = state.undoStack.isNotEmpty()
        val actionLabel = if (canUndo) "UNDO" else null
        val res = withTimeoutOrNull(5000) {
            snackbarHostState.showSnackbar(
                message = msg,
                actionLabel = actionLabel,
                duration = SnackbarDuration.Indefinite,
            )
        }
        if (res == SnackbarResult.ActionPerformed && canUndo) {
            viewModel.undoCloseTab()
        } else {
            viewModel.consumeSnackbar()
        }
    }

    // Hardware Back Button Support
    val shouldInterceptBack = overflowMenuOpen ||
        state.fullscreenVideo != null ||
        state.isFindInPageOpen ||
        state.overlay != BrowserOverlay.NONE ||
        (activeTab != null && (!activeTab.isNewTab || activeTab.openerTabId != null))

    BackHandler(enabled = shouldInterceptBack) {
        if (overflowMenuOpen) {
            overflowMenuOpen = false
        } else {
            viewModel.goBack()
        }
    }

    TwBrowserTheme(
        themeMode = state.settings.themeMode,
        accentTheme = state.settings.accentTheme,
        isIncognito = isIncognito && state.overlay != BrowserOverlay.SETTINGS && state.overlay != BrowserOverlay.ABOUT,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Main Browser Viewport + Top/Bottom TW Toolbar
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = MaterialTheme.colorScheme.background,
                snackbarHost = {
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier.navigationBarsPadding(),
                    )
                },
            ) { _ ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding(),
                ) {
                    val toolbarContent: @Composable () -> Unit = {
                        if (state.isFindInPageOpen) {
                            TwFindInPageBar(
                                query = state.findQuery,
                                activeMatch = state.findActiveMatch,
                                totalMatches = state.findTotalMatches,
                                onQueryChange = viewModel::updateFindQuery,
                                onPrevious = { viewModel.findNext(false) },
                                onNext = { viewModel.findNext(true) },
                                onClose = viewModel::closeFindInPage,
                            )
                        } else {
                            AnimatedVisibility(
                                visible = !state.isToolbarHidden || activeTab?.isNewTab == true,
                                enter = expandVertically(tween(180)) + fadeIn(tween(150)),
                                exit = shrinkVertically(tween(180)) + fadeOut(tween(150)),
                            ) {
                                TwToolbar(
                                    activeTab = activeTab,
                                    tabCount = if (isIncognito) state.incognitoTabs.size else state.standardTabs.size,
                                    showHomeButton = state.settings.showHomeButton,
                                    isBookmarked = state.isCurrentTabBookmarked,
                                    isAtBottom = state.settings.addressBarAtBottom,
                                    enhancedLoadingBar = state.settings.enhancedLoadingBar,
                                    toolbarShortcut = state.settings.toolbarShortcut,
                                    onHomeClick = viewModel::navigateHome,
                                    onOmniboxClick = { viewModel.openOmnibox() },
                                    onPageInfoClick = { viewModel.openPageInfo(true) },
                                    onVoiceSearchClick = launchVoiceSearch,
                                    onTabSwitcherClick = { viewModel.openOverlay(BrowserOverlay.TAB_SWITCHER) },
                                    onToolbarSwipe = viewModel::switchAdjacentTab,
                                    onBookmarkToggle = viewModel::toggleCurrentBookmark,
                                    onReloadOrStopClick = viewModel::reloadOrStop,
                                    onNewTabClick = { viewModel.openNewTab(incognito = false) },
                                    onNewIncognitoTabClick = { viewModel.openNewTab(incognito = true) },
                                    onCloseCurrentTabClick = {
                                        activeTab?.let { viewModel.closeTab(it.id) }
                                    },
                                    onAddCurrentTabToGroupClick = {
                                        activeTab?.let { tab ->
                                            val existingGroup = state.tabGroups.firstOrNull()
                                            if (existingGroup != null) {
                                                viewModel.assignTabToGroup(tab.id, existingGroup.id)
                                                viewModel.showMessage("Added to group \"${existingGroup.title}\"")
                                            } else {
                                                viewModel.createTabGroup(
                                                    title = tab.title.take(16).ifBlank { "Group 1" },
                                                    tabIds = listOf(tab.id),
                                                )
                                            }
                                        }
                                    },
                                    onShareClick = {
                                        activeTab?.let { shareText(it.title, it.url) }
                                    },
                                    onOpenOverflowMenu = { overflowMenuOpen = true },
                                )
                            }
                        }
                    }

                    if (!state.settings.addressBarAtBottom) {
                        toolbarContent()
                    }

                    // Active Tab Content (New Tab Page OR Live TW Web Engine)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                    ) {
                        if (activeTab == null || activeTab.isNewTab) {
                            if (isIncognito) {
                                IncognitoNewTabPage(
                                    blockThirdPartyCookies = state.settings.incognitoBlockThirdPartyCookies,
                                    onToggleThirdPartyCookies = { enabled ->
                                        viewModel.updateSettings { it.copy(incognitoBlockThirdPartyCookies = enabled) }
                                    },
                                )
                            } else {
                                StandardNewTabPage(
                                    searchEngineName = state.settings.searchEngine.displayName,
                                    shortcuts = state.shortcuts,
                                    showDiscoverFeed = state.settings.showDiscoverFeed,
                                    onSearchBarClick = { viewModel.openOmnibox("") },
                                    onVoiceSearchClick = launchVoiceSearch,
                                    onOpenUrl = viewModel::navigateActiveTab,
                                    onAddShortcut = viewModel::addShortcut,
                                    onRemoveShortcut = viewModel::removeShortcut,
                                    onToggleDiscover = { enabled ->
                                        viewModel.updateSettings { it.copy(showDiscoverFeed = enabled) }
                                    },
                                    recentHistory = state.history,
                                    bookmarks = state.bookmarks,
                                    openTabCount = state.tabs.size,
                                    showShortcuts = state.settings.homeShowShortcuts,
                                    showRecent = state.settings.homeShowRecent,
                                    showBookmarks = state.settings.homeShowBookmarks,
                                    showStats = state.settings.homeShowStats,
                                    onToggleSection = viewModel::setHomeSection,
                                    onOpenHistory = { viewModel.openOverlay(BrowserOverlay.HISTORY) },
                                    onOpenBookmarks = { viewModel.openOverlay(BrowserOverlay.BOOKMARKS) },
                                )
                            }
                        } else {
                            PullToRefreshBox(
                                isRefreshing = manualRefreshing,
                                onRefresh = {
                                    manualRefreshing = true
                                    viewModel.reloadOrStop()
                                },
                                modifier = Modifier.fillMaxSize(),
                            ) {
                                AndroidView(
                                    modifier = Modifier.fillMaxSize(),
                                    factory = { ctx ->
                                        FrameLayout(ctx).apply {
                                            layoutParams = ViewGroup.LayoutParams(
                                                ViewGroup.LayoutParams.MATCH_PARENT,
                                                ViewGroup.LayoutParams.MATCH_PARENT,
                                            )
                                        }
                                    },
                                    update = { container ->
                                        val wv = viewModel.webViewManager.getOrCreateWebView(
                                            tabId = activeTab.id,
                                            isIncognito = activeTab.isIncognito,
                                            isDesktopSite = activeTab.isDesktopSite,
                                            settings = state.settings,
                                            darkMode = resolvedDark,
                                        )
                                        if (container.childCount != 1 || container.getChildAt(0) !== wv) {
                                            container.removeAllViews()
                                            (wv.parent as? ViewGroup)?.removeView(wv)
                                            container.addView(
                                                wv,
                                                FrameLayout.LayoutParams(
                                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                                ),
                                            )
                                        }
                                    },
                                )
                            }
                        }
                    }

                    if (state.settings.addressBarAtBottom) {
                        toolbarContent()
                    }

                    // Slim TW Tab Group Bottom Strip when active tab belongs to a group
                    val activeGroup = if (state.settings.showTabGroupStrip) {
                        activeTab?.groupId?.let { gid -> state.tabGroups.firstOrNull { it.id == gid } }
                    } else {
                        null
                    }
                    if (activeGroup != null) {
                        val siblings = state.standardTabs.filter { it.groupId == activeGroup.id }
                        if (siblings.isNotEmpty()) {
                            TwTabGroupStrip(
                                group = activeGroup,
                                groupTabs = siblings,
                                activeTabId = state.activeTabId,
                                onSelectTab = viewModel::selectTab,
                                onAddTabInGroup = {
                                    viewModel.openNewTab(incognito = false, groupId = activeGroup.id)
                                },
                                onOpenGroupOverview = {
                                    pendingExpandedGroupId = activeGroup.id
                                    viewModel.setTabSwitcherPage(0)
                                    viewModel.openOverlay(BrowserOverlay.TAB_SWITCHER)
                                },
                            )
                        }
                    }
                }
            }

            // Focused TW Omnibox Overlay
            AnimatedVisibility(
                visible = state.overlay == BrowserOverlay.OMNIBOX,
                enter = fadeIn(tween(140)),
                exit = fadeOut(tween(120)),
            ) {
                TwOmniboxOverlay(
                    query = state.omniboxQuery,
                    activeTab = activeTab,
                    searchEngineName = state.settings.searchEngine.displayName,
                    suggestions = state.omniboxSuggestions,
                    shortcuts = state.shortcuts,
                    onQueryChange = viewModel::updateOmniboxQuery,
                    onSubmit = viewModel::submitOmnibox,
                    onSuggestionClick = { suggestion ->
                        viewModel.closeOverlay()
                        if (suggestion.targetUrl.isNotBlank()) {
                            viewModel.navigateActiveTab(suggestion.targetUrl)
                        } else {
                            viewModel.submitOmnibox(suggestion.text)
                        }
                    },
                    onAppendSuggestion = { text -> viewModel.updateOmniboxQuery("$text ") },
                    onDeleteHistoryItem = { url ->
                        TwHaptics.tap(context)
                        viewModel.deleteHistoryByUrl(url)
                    },
                    onShortcutClick = { shortcut ->
                        viewModel.closeOverlay()
                        viewModel.navigateActiveTab(shortcut.url)
                    },
                    onVoiceSearchClick = launchVoiceSearch,
                    onCopyCurrentUrl = copyToClipboard,
                    onShareCurrentUrl = { url -> shareText(activeTab?.title ?: "TW BROWSER", url) },
                    onEditCurrentUrl = {
                        activeTab?.url?.let { url ->
                            viewModel.updateOmniboxQuery(viewModel.queryForEdit(url))
                        }
                    },
                    onDismiss = viewModel::closeOverlay,
                )
            }

            // TW Tab Grid Switcher Overlay (Zoom/Fade Animation)
            AnimatedVisibility(
                visible = state.overlay == BrowserOverlay.TAB_SWITCHER,
                enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.94f, animationSpec = tween(200)),
                exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.94f, animationSpec = tween(160)),
            ) {
                TwTabSwitcherScreen(
                    standardTabs = state.standardTabs,
                    incognitoTabs = state.incognitoTabs,
                    tabGroups = state.tabGroups,
                    activeTabId = state.activeTabId,
                    selectedPage = state.tabSwitcherPage,
                    confirmCloseAllTabs = state.settings.confirmCloseAllTabs,
                    initialExpandedGroupId = pendingExpandedGroupId,
                    onSelectPage = { p ->
                        pendingExpandedGroupId = null
                        viewModel.setTabSwitcherPage(p)
                    },
                    onSelectTab = { id ->
                        pendingExpandedGroupId = null
                        viewModel.selectTab(id)
                    },
                    onCloseTab = viewModel::closeTab,
                    onPinTab = viewModel::togglePinTab,
                    onMuteTab = viewModel::toggleMuteTab,
                    onBookmarkTab = viewModel::bookmarkTab,
                    onNewTab = { incognito ->
                        pendingExpandedGroupId = null
                        viewModel.openNewTab(incognito = incognito)
                    },
                    onNewTabInGroup = { gid ->
                        pendingExpandedGroupId = null
                        viewModel.openNewTab(incognito = false, groupId = gid)
                    },
                    onCloseAllTabs = viewModel::closeAllTabs,
                    onCreateGroup = viewModel::createTabGroup,
                    onAssignTabToGroup = viewModel::assignTabToGroup,
                    onRemoveTabFromGroup = viewModel::removeTabFromGroup,
                    onRenameAndRecolorGroup = viewModel::renameAndRecolorGroup,
                    onUngroupTabs = viewModel::ungroupTabs,
                    onCloseTabGroup = viewModel::closeTabGroup,
                    onOpenSettings = {
                        pendingExpandedGroupId = null
                        viewModel.openOverlay(BrowserOverlay.SETTINGS)
                    },
                    onDismiss = {
                        pendingExpandedGroupId = null
                        viewModel.closeOverlay()
                    },
                )
            }

            // Sub-screens with TW Slide-Up Animation
            AnimatedVisibility(
                visible = state.overlay == BrowserOverlay.HISTORY,
                enter = slideInVertically(tween(220)) { it / 6 } + fadeIn(tween(180)),
                exit = slideOutVertically(tween(180)) { it / 6 } + fadeOut(tween(150)),
            ) {
                HistoryScreen(
                    history = state.history,
                    onOpenUrl = { url ->
                        viewModel.closeOverlay()
                        viewModel.navigateActiveTab(url)
                    },
                    onDeleteItem = viewModel::deleteHistoryItem,
                    onDeleteBrowsingData = { viewModel.openDeleteDataDialog(true) },
                    onBack = viewModel::closeOverlay,
                )
            }

            AnimatedVisibility(
                visible = state.overlay == BrowserOverlay.BOOKMARKS,
                enter = slideInVertically(tween(220)) { it / 6 } + fadeIn(tween(180)),
                exit = slideOutVertically(tween(180)) { it / 6 } + fadeOut(tween(150)),
            ) {
                BookmarksScreen(
                    bookmarks = state.bookmarks,
                    onOpenUrl = { url ->
                        viewModel.closeOverlay()
                        viewModel.navigateActiveTab(url)
                    },
                    onAddBookmark = { title, url -> viewModel.addBookmark(title, url) },
                    onDeleteBookmark = viewModel::deleteBookmark,
                    onBack = viewModel::closeOverlay,
                )
            }

            AnimatedVisibility(
                visible = state.overlay == BrowserOverlay.DOWNLOADS,
                enter = slideInVertically(tween(220)) { it / 6 } + fadeIn(tween(180)),
                exit = slideOutVertically(tween(180)) { it / 6 } + fadeOut(tween(150)),
            ) {
                DownloadsScreen(
                    downloads = state.downloads,
                    onOpenUrl = { url ->
                        viewModel.closeOverlay()
                        viewModel.navigateActiveTab(url)
                    },
                    onShareUrl = shareText,
                    onCopyUrl = copyToClipboard,
                    onDeleteItem = viewModel::deleteDownloadItem,
                    onShowMessage = viewModel::showMessage,
                    onBack = viewModel::closeOverlay,
                )
            }

            AnimatedVisibility(
                visible = state.overlay == BrowserOverlay.RECENT_TABS,
                enter = slideInVertically(tween(220)) { it / 6 } + fadeIn(tween(180)),
                exit = slideOutVertically(tween(180)) { it / 6 } + fadeOut(tween(150)),
            ) {
                RecentTabsScreen(
                    recentClosed = state.recentClosedTabs,
                    onOpenUrl = { url ->
                        viewModel.closeOverlay()
                        viewModel.openNewTab(url = url)
                    },
                    onOpenHistory = { viewModel.openOverlay(BrowserOverlay.HISTORY) },
                    onBack = viewModel::closeOverlay,
                )
            }

            AnimatedVisibility(
                visible = state.overlay == BrowserOverlay.FLAGS,
                enter = slideInVertically(tween(220)) { it / 6 } + fadeIn(tween(180)),
                exit = slideOutVertically(tween(180)) { it / 6 } + fadeOut(tween(150)),
            ) {
                FlagsScreen(
                    settings = state.settings,
                    onUpdateSettings = viewModel::updateSettings,
                    onBack = viewModel::closeOverlay,
                )
            }

            AnimatedVisibility(
                visible = state.overlay == BrowserOverlay.SETTINGS,
                enter = slideInVertically(tween(220)) { it / 6 } + fadeIn(tween(180)),
                exit = slideOutVertically(tween(180)) { it / 6 } + fadeOut(tween(150)),
            ) {
                SettingsScreen(
                    settings = state.settings,
                    cacheSizeBytes = state.cacheSizeBytes,
                    runtimeInfo = state.runtimeInfo,
                    nativeLoaded = state.nativeLoaded,
                    nativeTelemetry = state.nativeTelemetry,
                    nativePropertiesDump = state.nativePropertiesDump,
                    blockedTrackersCount = state.blockedTrackersCount,
                    strippedParamsCount = state.strippedParamsCount,
                    totalBlockRulesCount = state.totalBlockRulesCount,
                    benchmarkResult = state.benchmarkResult,
                    savedPasswords = state.savedPasswords,
                    savedAddresses = state.savedAddresses,
                    onAddSavedPassword = viewModel::addSavedPassword,
                    onDeleteSavedPassword = viewModel::deleteSavedPassword,
                    onAddSavedAddress = viewModel::addSavedAddress,
                    onDeleteSavedAddress = viewModel::deleteSavedAddress,
                    onSetNativeProperty = viewModel::setCustomNativeProperty,
                    onAddCustomBlockDomain = viewModel::addCustomBlockDomain,
                    onRunPowerBenchmark = viewModel::runNativePowerBenchmark,
                    onResetShieldCounters = viewModel::resetNativeShieldCounters,
                    onRefreshDiagnostics = viewModel::refreshCacheSize,
                    onExportBackup = {
                        shareText("TW BROWSER V3.0 Backup", viewModel.buildProfileBackupText())
                    },
                    onCopyText = copyToClipboard,
                    onUpdateSettings = viewModel::updateSettings,
                    onDeleteBrowsingData = { viewModel.openDeleteDataDialog(true) },
                    onClearCacheNow = {
                        viewModel.clearBrowsingData(
                            clearHistory = false,
                            clearCookies = false,
                            clearCache = true,
                            sinceMillis = 0L,
                        )
                    },
                    onResetSettings = viewModel::resetAllSettings,
                    onOpenFlags = { viewModel.openOverlay(BrowserOverlay.FLAGS) },
                    onOpenAppLinks = { viewModel.openOverlay(BrowserOverlay.APP_LINKS) },
                    onOpenDownloadsManager = { viewModel.openOverlay(BrowserOverlay.DOWNLOADS) },
                    onOpenVersionPage = {
                        viewModel.closeOverlay()
                        viewModel.navigateActiveTab(TwUrlParser.URL_VERSION)
                    },
                    onOpenAbout = { viewModel.openOverlay(BrowserOverlay.ABOUT) },
                    onBack = viewModel::closeOverlay,
                )
            }

            AnimatedVisibility(
                visible = state.overlay == BrowserOverlay.APP_LINKS,
                enter = slideInVertically(tween(220)) { it / 6 } + fadeIn(tween(180)),
                exit = slideOutVertically(tween(180)) { it / 6 } + fadeOut(tween(150)),
            ) {
                AppLinksScreen(
                    settings = state.settings,
                    onSetAppLinkOverride = viewModel::setAppLinkOverride,
                    onUpdateSettings = viewModel::updateSettings,
                    onBack = { viewModel.openOverlay(BrowserOverlay.SETTINGS) },
                )
            }

            AnimatedVisibility(
                visible = state.overlay == BrowserOverlay.ABOUT,
                enter = slideInVertically(tween(220)) { it / 6 } + fadeIn(tween(180)),
                exit = slideOutVertically(tween(180)) { it / 6 } + fadeOut(tween(150)),
            ) {
                AboutBrowserScreen(
                    runtimeInfo = state.runtimeInfo,
                    onOpenVersionPage = {
                        viewModel.closeOverlay()
                        viewModel.navigateActiveTab(TwUrlParser.URL_VERSION)
                    },
                    onOpenCompatibilityPage = {
                        viewModel.closeOverlay()
                        viewModel.navigateActiveTab(TwUrlParser.URL_COMPATIBILITY)
                    },
                    onBack = viewModel::closeOverlay,
                )
            }

            // Fullscreen HTML5 Video Container
            state.fullscreenVideo?.let { fs ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black),
                    contentAlignment = Alignment.Center,
                ) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            FrameLayout(ctx).apply {
                                (fs.view.parent as? ViewGroup)?.removeView(fs.view)
                                addView(
                                    fs.view,
                                    FrameLayout.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                    ),
                                )
                            }
                        },
                    )
                }
            }

            // TW Page Info Bottom Sheet
            if (state.isPageInfoOpen && activeTab != null) {
                TwPageInfoSheet(
                    tab = activeTab,
                    onDismiss = { viewModel.openPageInfo(false) },
                    onToggleDesktopSite = viewModel::toggleDesktopSite,
                    onClearCookies = {
                        viewModel.clearBrowsingData(
                            clearHistory = false,
                            clearCookies = true,
                            clearCache = true,
                            sinceMillis = 0L,
                        )
                    },
                    onOpenSettings = { viewModel.openOverlay(BrowserOverlay.SETTINGS) },
                )
            }

            // Authentic TW Top-Floating Download Effect Banner (directly below toolbar)
            TwDownloadProgressBanner(
                banner = state.activeDownloadBanner,
                onOpenUrl = { url -> viewModel.navigateActiveTab(url) },
                onOpenDownloads = { viewModel.openOverlay(BrowserOverlay.DOWNLOADS) },
                onDismiss = viewModel::dismissDownloadBanner,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = if (state.settings.addressBarAtBottom) 8.dp else 56.dp),
            )

            // TW Long-Press Link / Image Bottom Sheet with Thumbnail & Extension Badge
            state.contextMenuTarget?.let { target ->
                TwLinkContextSheet(
                    target = target,
                    searchEngineName = state.settings.searchEngine.displayName,
                    onDismiss = viewModel::dismissContextMenu,
                    onOpenInNewTab = { url ->
                        val switchNow = !state.settings.openLinksInBackground
                        viewModel.openNewTab(url = url, incognito = false, switchToTab = switchNow)
                        if (!switchNow) viewModel.showMessage("Opened in new background tab")
                    },
                    onOpenInNewTabGroup = { url ->
                        val currentGroup = activeTab?.groupId
                        if (currentGroup != null) {
                            viewModel.openNewTab(url = url, incognito = false, groupId = currentGroup, switchToTab = false)
                            viewModel.showMessage("Opened in current tab group")
                        } else if (activeTab != null && !activeTab.isIncognito) {
                            viewModel.openNewTab(url = url, incognito = false, switchToTab = false)
                            val newest = viewModel.uiState.value.tabs.lastOrNull()
                            if (newest != null) {
                                viewModel.createTabGroup(
                                    title = activeTab.title.take(16).ifBlank { "Group" },
                                    tabIds = listOf(activeTab.id, newest.id),
                                )
                            }
                        } else {
                            viewModel.openNewTab(url = url, incognito = false, switchToTab = false)
                        }
                    },
                    onOpenInIncognito = { url ->
                        viewModel.openNewTab(url = url, incognito = true, switchToTab = true)
                    },
                    onCopyUrl = copyToClipboard,
                    onShareUrl = { url -> shareText(target.title, url) },
                    onDownloadUrl = { url, isImg ->
                        viewModel.triggerDirectDownload(url, isImg)
                    },
                    onSearchTarget = { query ->
                        viewModel.submitOmnibox(query)
                    },
                )
            }

            // Smooth Material 3 Animated 3-Dot Overflow Menu Overlay
            TwOverflowMenuOverlay(
                visible = overflowMenuOpen,
                activeTab = activeTab,
                isBookmarked = state.isCurrentTabBookmarked,
                isAtBottom = state.settings.addressBarAtBottom,
                offerTranslate = state.settings.offerTranslatePages,
                onDismiss = { overflowMenuOpen = false },
                onForwardClick = viewModel::goForward,
                onBookmarkToggle = viewModel::toggleCurrentBookmark,
                onSavePageClick = viewModel::saveCurrentPageOffline,
                onPageInfoClick = { viewModel.openPageInfo(true) },
                onReloadOrStopClick = viewModel::reloadOrStop,
                onNewTabClick = { viewModel.openNewTab(incognito = false) },
                onNewIncognitoTabClick = { viewModel.openNewTab(incognito = true) },
                onDuplicateTabClick = viewModel::duplicateActiveTab,
                onHistoryClick = { viewModel.openOverlay(BrowserOverlay.HISTORY) },
                onDeleteBrowsingDataClick = { viewModel.openDeleteDataDialog(true) },
                onDownloadsClick = { viewModel.openOverlay(BrowserOverlay.DOWNLOADS) },
                onBookmarksClick = { viewModel.openOverlay(BrowserOverlay.BOOKMARKS) },
                onRecentTabsClick = { viewModel.openOverlay(BrowserOverlay.RECENT_TABS) },
                onShareClick = { activeTab?.let { shareText(it.title, it.url) } },
                onFindInPageClick = viewModel::openFindInPage,
                onTranslatePageClick = { showTranslateDialog = true },
                onAddToHomeScreenClick = { activeTab?.let { addToHomeScreen(it.title, it.url) } },
                onDesktopSiteToggle = viewModel::toggleDesktopSite,
                onSettingsClick = {
                    viewModel.refreshCacheSize()
                    viewModel.openOverlay(BrowserOverlay.SETTINGS)
                },
                onAboutClick = { viewModel.openOverlay(BrowserOverlay.ABOUT) },
            )

            // Translate Page Language Selector Dialog
            if (showTranslateDialog) {
                val translateTargets = listOf(
                    "en" to "English",
                    "hi" to "हिन्दी (Hindi)",
                    "es" to "Español (Spanish)",
                    "fr" to "Français (French)",
                    "de" to "Deutsch (German)",
                    "ar" to "العربية (Arabic)",
                    "ja" to "日本語 (Japanese)",
                    "zh-CN" to "中文 (Chinese)",
                    "ru" to "Русский (Russian)",
                    "pt" to "Português (Portuguese)",
                )
                AlertDialog(
                    onDismissRequest = { showTranslateDialog = false },
                    title = { Text("Translate page to") },
                    text = {
                        Column {
                            translateTargets.forEach { (code, label) ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            showTranslateDialog = false
                                            viewModel.translateCurrentPage(code)
                                        }
                                        .padding(vertical = 10.dp, horizontal = 6.dp),
                                ) {
                                    Text(label, style = MaterialTheme.typography.bodyLarge)
                                }
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = { showTranslateDialog = false }) { Text("Cancel") }
                    },
                )
            }

            // Ask-Where-To-Save Download Confirmation Dialog (when enabled in Settings -> Downloads)
            state.pendingDownloadPrompt?.let { pending ->
                var customName by remember(pending) { mutableStateOf(pending.suggestedFileName) }
                AlertDialog(
                    onDismissRequest = viewModel::dismissPendingDownload,
                    title = { Text("Download file") },
                    text = {
                        Column {
                            Text("Save to TW BROWSER offline downloads & /Download:", style = MaterialTheme.typography.bodySmall)
                            OutlinedTextField(
                                value = customName,
                                onValueChange = { customName = it },
                                label = { Text("File name") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 10.dp),
                            )
                        }
                    },
                    confirmButton = {
                        Button(onClick = { viewModel.confirmPendingDownload(customName) }) {
                            Text("Download")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = viewModel::dismissPendingDownload) { Text("Cancel") }
                    },
                )
            }

            // External App Confirmation & Multi-App Chooser Bottom Sheet (reuses TwSheetsAndDialogs styling)
            state.pendingExternalAppPrompt?.let { prompt ->
                TwExternalAppPromptSheet(
                    result = prompt.result,
                    onSelectApp = { candidate, rememberOverride ->
                        viewModel.confirmOpenExternalApp(candidate, rememberOverride)
                    },
                    onStayInBrowser = { rememberNever ->
                        viewModel.cancelOpenExternalApp(rememberNever)
                    },
                )
            }

            // Delete Browsing Data Dialog
            if (state.isDeleteDataDialogOpen) {
                DeleteBrowsingDataDialog(
                    onDismiss = { viewModel.openDeleteDataDialog(false) },
                    onConfirm = viewModel::clearBrowsingData,
                )
            }

            // Clean Material 3 Web JavaScript Alert / Confirm / Prompt Dialog
            state.jsDialogRequest?.let { jsReq ->
                var promptInput by remember(jsReq) { mutableStateOf(jsReq.defaultPromptValue) }
                AlertDialog(
                    onDismissRequest = { viewModel.resolveJsDialog(confirmed = false) },
                    title = { Text(jsReq.origin) },
                    text = {
                        Column {
                            Text(jsReq.message)
                            if (jsReq.kind == JsDialogKind.PROMPT) {
                                OutlinedTextField(
                                    value = promptInput,
                                    onValueChange = { promptInput = it },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 12.dp),
                                )
                            }
                        }
                    },
                    confirmButton = {
                        Button(onClick = { viewModel.resolveJsDialog(confirmed = true, promptValue = promptInput) }) {
                            Text("OK")
                        }
                    },
                    dismissButton = if (jsReq.kind != JsDialogKind.ALERT) {
                        {
                            TextButton(onClick = { viewModel.resolveJsDialog(confirmed = false) }) {
                                Text("Cancel")
                            }
                        }
                    } else {
                        null
                    },
                )
            }
        }
    }
}
