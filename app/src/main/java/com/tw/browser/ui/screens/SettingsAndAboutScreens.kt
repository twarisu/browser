package com.tw.browser.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings as AndroidSettings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Brightness6
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.Cookie
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DesktopWindows
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Javascript
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.LinearScale
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Password
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.Tab
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tw.browser.R
import com.tw.browser.data.BrowserSettings
import com.tw.browser.data.SafeBrowsingLevel
import com.tw.browser.data.SavedAddressItem
import com.tw.browser.data.SavedPasswordItem
import com.tw.browser.data.ToolbarShortcutAction
import com.tw.browser.data.UserAgentPreset
import com.tw.browser.engine.TwEngineBridge
import com.tw.browser.engine.TwUrlParser
import com.tw.browser.ui.theme.TwAccentTheme
import com.tw.browser.ui.theme.ThemeMode
import java.util.Locale
import kotlin.math.roundToInt

private enum class SettingsSubPage(val title: String) {
    ROOT("Settings"),
    SEARCH_ENGINE("Search engine"),
    ADDRESS_BAR("Address bar"),
    PRIVACY("Privacy and security"),
    SAFETY_CHECK("Safety check"),
    DEFAULT_BROWSER("Default browser"),
    AUTOFILL("Autofill and passwords"),
    TABS("Tabs and tab groups"),
    HOMEPAGE("Homepage"),
    NOTIFICATIONS("Notifications"),
    APPEARANCE("Appearance"),
    ACCESSIBILITY("Accessibility"),
    SITE_SETTINGS("Site settings"),
    LANGUAGES("Languages"),
    DOWNLOADS("Downloads"),
    DEVELOPER_MODE("Developer mode"),
    POWER_AND_PROPERTIES("TW Power, Shield & C++ Services"),
}

private data class TwSettingRow(
    val title: String,
    val subtitle: String? = null,
    val keywords: String = "",
    val onClick: () -> Unit,
)

private val supportedLanguages = listOf(
    "en-US" to "English (United States)",
    "en-GB" to "English (United Kingdom)",
    "hi-IN" to "हिन्दी (Hindi)",
    "es-ES" to "Español (Spanish)",
    "fr-FR" to "Français (French)",
    "de-DE" to "Deutsch (German)",
    "ja-JP" to "日本語 (Japanese)",
    "zh-CN" to "中文 (Simplified Chinese)",
    "ko-KR" to "한국어 (Korean)",
    "pt-BR" to "Português (Brasil)",
    "ar-SA" to "العربية (Arabic)",
    "ru-RU" to "Русский (Russian)",
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: BrowserSettings,
    cacheSizeBytes: Long,
    runtimeInfo: TwEngineBridge.EngineRuntimeInfo?,
    nativeLoaded: Boolean,
    nativeTelemetry: String,
    nativePropertiesDump: String,
    blockedTrackersCount: Long,
    strippedParamsCount: Long,
    totalBlockRulesCount: Int,
    benchmarkResult: String,
    savedPasswords: List<SavedPasswordItem>,
    savedAddresses: List<SavedAddressItem>,
    onAddSavedPassword: (site: String, username: String, password: String) -> Unit,
    onDeleteSavedPassword: (String) -> Unit,
    onAddSavedAddress: (name: String, street: String, city: String, phone: String, email: String) -> Unit,
    onDeleteSavedAddress: (String) -> Unit,
    onSetNativeProperty: (key: String, value: String) -> Unit,
    onAddCustomBlockDomain: (String) -> Unit,
    onRunPowerBenchmark: () -> Unit,
    onResetShieldCounters: () -> Unit,
    onRefreshDiagnostics: () -> Unit,
    onExportBackup: () -> Unit,
    onCopyText: (String) -> Unit,
    onUpdateSettings: ((BrowserSettings) -> BrowserSettings) -> Unit,
    onDeleteBrowsingData: () -> Unit,
    onClearCacheNow: () -> Unit,
    onResetSettings: () -> Unit,
    onOpenFlags: () -> Unit,
    onOpenAppLinks: () -> Unit,
    onOpenDownloadsManager: () -> Unit,
    onOpenVersionPage: () -> Unit,
    onOpenAbout: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    var subPage by remember { mutableStateOf(SettingsSubPage.ROOT) }
    var searchQuery by remember { mutableStateOf("") }
    var showHelpDialog by remember { mutableStateOf(false) }
    var showCustomSearchDialog by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }
    var showDeveloperWarning by remember { mutableStateOf(false) }
    var showAddPasswordDialog by remember { mutableStateOf(false) }
    var showAddAddressDialog by remember { mutableStateOf(false) }
    var safetyChecked by remember { mutableStateOf(false) }
    var lastSafetyCheckLabel by remember { mutableStateOf("Not checked yet") }

    BackHandler(enabled = subPage != SettingsSubPage.ROOT) {
        subPage = if (subPage == SettingsSubPage.POWER_AND_PROPERTIES) {
            SettingsSubPage.DEVELOPER_MODE
        } else {
            SettingsSubPage.ROOT
        }
    }

    val cacheFormatted = remember(cacheSizeBytes) {
        when {
            cacheSizeBytes < 1024L -> "$cacheSizeBytes B"
            cacheSizeBytes < 1024L * 1024L -> String.format(Locale.US, "%.1f KB", cacheSizeBytes / 1024.0)
            else -> String.format(Locale.US, "%.2f MB", cacheSizeBytes / (1024.0 * 1024.0))
        }
    }

    val currentLanguageName = remember(settings.preferredLanguageCode) {
        supportedLanguages.firstOrNull { it.first == settings.preferredLanguageCode }?.second ?: settings.preferredLanguageCode
    }

    val openAndroidDefaultBrowserSettings = {
        runCatching {
            val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                Intent(AndroidSettings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS)
            } else {
                Intent(AndroidSettings.ACTION_SETTINGS)
            }
            context.startActivity(intent)
        }
    }

    val openAndroidNotificationSettings = {
        runCatching {
            val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                Intent(AndroidSettings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                    putExtra(AndroidSettings.EXTRA_APP_PACKAGE, context.packageName)
                }
            } else {
                Intent(AndroidSettings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.fromParts("package", context.packageName, null)
                }
            }
            context.startActivity(intent)
        }
    }

    val screenBg = MaterialTheme.colorScheme.surfaceContainer

    Scaffold(
        containerColor = screenBg,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = screenBg),
                title = {
                    Text(
                        text = subPage.title,
                        fontWeight = FontWeight.Normal,
                        fontSize = 21.sp,
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            if (subPage == SettingsSubPage.POWER_AND_PROPERTIES) {
                                subPage = SettingsSubPage.DEVELOPER_MODE
                            } else if (subPage != SettingsSubPage.ROOT) {
                                subPage = SettingsSubPage.ROOT
                            } else {
                                onBack()
                            }
                        },
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { showHelpDialog = true }) {
                        Icon(Icons.Outlined.HelpOutline, contentDescription = "Help & System")
                    }
                },
            )
        },
    ) { padding ->
        when (subPage) {
            SettingsSubPage.ROOT -> {
                val basicsGroup = listOf(
                    TwSettingRow(
                        title = "Search engine",
                        subtitle = if (settings.customSearchUrl.isNotBlank()) "Custom" else settings.searchEngine.displayName,
                        keywords = "search engine google duckduckgo bing brave autocomplete suggestions custom",
                        onClick = { subPage = SettingsSubPage.SEARCH_ENGINE },
                    ),
                    TwSettingRow(
                        title = "Address bar",
                        subtitle = if (settings.addressBarAtBottom) "Bottom" else "Top",
                        keywords = "address bar omnibox top bottom toolbar scroll swipe loading shimmer",
                        onClick = { subPage = SettingsSubPage.ADDRESS_BAR },
                    ),
                    TwSettingRow(
                        title = "Privacy and security",
                        keywords = "privacy security delete browsing data safe browsing https cookies incognito do not track mixed content cache",
                        onClick = { subPage = SettingsSubPage.PRIVACY },
                    ),
                    TwSettingRow(
                        title = "Safety check",
                        keywords = "safety check updates safe browsing audit security",
                        onClick = { subPage = SettingsSubPage.SAFETY_CHECK },
                    ),
                    TwSettingRow(
                        title = "Default browser",
                        keywords = "default browser system app links",
                        onClick = { subPage = SettingsSubPage.DEFAULT_BROWSER },
                    ),
                    TwSettingRow(
                        title = "Autofill and passwords",
                        keywords = "autofill passwords addresses payment forms",
                        onClick = { subPage = SettingsSubPage.AUTOFILL },
                    ),
                )

                val advancedGroup = listOf(
                    TwSettingRow(
                        title = "Tabs and tab groups",
                        keywords = "tabs tab groups inactive background swipe close",
                        onClick = { subPage = SettingsSubPage.TABS },
                    ),
                    TwSettingRow(
                        title = "Homepage",
                        subtitle = if (settings.showHomeButton) "On" else "Off",
                        keywords = "homepage home button url new tab",
                        onClick = { subPage = SettingsSubPage.HOMEPAGE },
                    ),
                    TwSettingRow(
                        title = "Notifications",
                        keywords = "notifications download banner alerts popup",
                        onClick = { subPage = SettingsSubPage.NOTIFICATIONS },
                    ),
                    TwSettingRow(
                        title = "Appearance",
                        keywords = "appearance theme dark mode light discover feed user agent shimmer",
                        onClick = { subPage = SettingsSubPage.APPEARANCE },
                    ),
                    TwSettingRow(
                        title = "Accessibility",
                        keywords = "accessibility text scaling zoom font simplified view",
                        onClick = { subPage = SettingsSubPage.ACCESSIBILITY },
                    ),
                    TwSettingRow(
                        title = "Site settings",
                        keywords = "site settings javascript popups images location geolocation autoplay desktop cookies",
                        onClick = { subPage = SettingsSubPage.SITE_SETTINGS },
                    ),
                    TwSettingRow(
                        title = "Languages",
                        subtitle = currentLanguageName,
                        keywords = "languages translate hindi english accept-language",
                        onClick = { subPage = SettingsSubPage.LANGUAGES },
                    ),
                    TwSettingRow(
                        title = "Downloads",
                        keywords = "downloads location banner cache storage ask save",
                        onClick = { subPage = SettingsSubPage.DOWNLOADS },
                    ),
                    TwSettingRow(
                        title = "About TW BROWSER",
                        subtitle = "${runtimeInfo?.versionName ?: "V3.0"} • TW MRMK (arisu)",
                        keywords = "about tw browser version creator flags reset diagnostics",
                        onClick = onOpenAbout,
                    ),
                )

                val q = searchQuery.trim()
                val filteredBasics = remember(q, settings) {
                    if (q.isEmpty()) basicsGroup else basicsGroup.filter {
                        it.title.contains(q, true) || (it.subtitle?.contains(q, true) == true) || it.keywords.contains(q, true)
                    }
                }
                val filteredAdvanced = remember(q, settings) {
                    if (q.isEmpty()) advancedGroup else advancedGroup.filter {
                        it.title.contains(q, true) || (it.subtitle?.contains(q, true) == true) || it.keywords.contains(q, true)
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 28.dp),
                ) {
                    // Authentic TW Pill "Search settings" Bar
                    item {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp),
                            shape = RoundedCornerShape(25.dp),
                            color = MaterialTheme.colorScheme.surface,
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Search,
                                    contentDescription = "Search settings",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(22.dp),
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                BasicTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    singleLine = true,
                                    textStyle = TextStyle(
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontSize = 16.sp,
                                    ),
                                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                    modifier = Modifier.weight(1f),
                                    decorationBox = { inner ->
                                        Box(contentAlignment = Alignment.CenterStart) {
                                            if (searchQuery.isEmpty()) {
                                                Text(
                                                    text = "Search settings",
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    fontSize = 16.sp,
                                                )
                                            }
                                            inner()
                                        }
                                    },
                                )
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }, modifier = Modifier.size(28.dp)) {
                                        Icon(Icons.Outlined.Close, contentDescription = "Clear", modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                    }

                    // Group 1: TW Material 3 Expressive Segmented Cards
                    if (filteredBasics.isNotEmpty()) {
                        item {
                            TwGroupedSettingsCard(rows = filteredBasics)
                            Spacer(modifier = Modifier.height(20.dp))
                        }
                    }

                    // Section Header: Advanced
                    if (filteredAdvanced.isNotEmpty()) {
                        item {
                            Text(
                                text = "Advanced",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 12.dp, bottom = 10.dp),
                            )
                            TwGroupedSettingsCard(rows = filteredAdvanced)
                            Spacer(modifier = Modifier.height(16.dp))
                        }
                    }

                    // System Card: Developer mode (with warning!) + Reset all settings
                    if (q.isEmpty() || "developer power shield adblock c++ native properties flags experiments diagnostics version reset system".contains(q, true)) {
                        item {
                            Text(
                                text = "System",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 12.dp, bottom = 10.dp),
                            )
                            TwGroupedSettingsCard(
                                rows = listOf(
                                    TwSettingRow(
                                        title = "Developer mode",
                                        subtitle = "C++ core, experimental flags & engine diagnostics",
                                        onClick = { showDeveloperWarning = true },
                                    ),
                                    TwSettingRow(
                                        title = "Reset all settings",
                                        subtitle = "Restore default preferences",
                                        onClick = { showResetConfirm = true },
                                    ),
                                ),
                            )
                        }
                    }
                }
            }

            SettingsSubPage.SEARCH_ENGINE -> {
                SettingsSubPageContainer(padding = padding) {
                    TwSectionCard {
                        TwUrlParser.SearchEngine.entries.forEachIndexed { idx, engine ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onUpdateSettings { it.copy(searchEngineName = engine.name, customSearchUrl = "") }
                                    }
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                RadioButton(
                                    selected = settings.searchEngine == engine && settings.customSearchUrl.isBlank(),
                                    onClick = null,
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(engine.displayName, style = MaterialTheme.typography.bodyLarge)
                                    Text(engine.domain, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            if (idx < TwUrlParser.SearchEngine.entries.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    TwSectionCard {
                        ListItem(
                            headlineContent = { Text("Custom search URL template") },
                            supportingContent = { Text(settings.customSearchUrl.ifBlank { "Optional (%s placeholder)" }) },
                            leadingContent = { Icon(Icons.Outlined.Tune, contentDescription = null) },
                            modifier = Modifier.clickable { showCustomSearchDialog = true },
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
                        ListItem(
                            headlineContent = { Text("Search autocomplete suggestions") },
                            supportingContent = { Text("Show live query suggestions in the Omnibox") },
                            leadingContent = { Icon(Icons.Outlined.AutoAwesome, contentDescription = null) },
                            trailingContent = {
                                Switch(
                                    checked = settings.searchSuggestionsEnabled,
                                    onCheckedChange = { v -> onUpdateSettings { it.copy(searchSuggestionsEnabled = v) } },
                                )
                            },
                        )
                    }
                }
            }

            SettingsSubPage.ADDRESS_BAR -> {
                SettingsSubPageContainer(padding = padding) {
                    TwSectionCard {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onUpdateSettings { it.copy(addressBarAtBottom = false) } }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = !settings.addressBarAtBottom, onClick = null)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Top", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                                Text("Classic TW toolbar at top of screen", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onUpdateSettings { it.copy(addressBarAtBottom = true) } }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = settings.addressBarAtBottom, onClick = null)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Bottom", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                                Text("One-handed reach at bottom of screen", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    TwSectionCard {
                        ListItem(
                            headlineContent = { Text("Auto-hide toolbar on scroll") },
                            supportingContent = { Text("Hide Omnibox while scrolling down webpages") },
                            leadingContent = { Icon(Icons.Outlined.SwapVert, contentDescription = null) },
                            trailingContent = {
                                Switch(
                                    checked = settings.autoHideToolbarOnScroll,
                                    onCheckedChange = { v -> onUpdateSettings { it.copy(autoHideToolbarOnScroll = v) } },
                                )
                            },
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
                        ListItem(
                            headlineContent = { Text("Swipe address bar to switch tabs") },
                            supportingContent = { Text("Swipe horizontally on toolbar for quick tab switching") },
                            leadingContent = { Icon(Icons.Outlined.SwapHoriz, contentDescription = null) },
                            trailingContent = {
                                Switch(
                                    checked = settings.toolbarSwipeEnabled,
                                    onCheckedChange = { v -> onUpdateSettings { it.copy(toolbarSwipeEnabled = v) } },
                                )
                            },
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
                        ListItem(
                            headlineContent = { Text("Enhanced shimmer loading bar") },
                            supportingContent = { Text("Animated gradient progress indicator during loads") },
                            leadingContent = { Icon(Icons.Outlined.LinearScale, contentDescription = null) },
                            trailingContent = {
                                Switch(
                                    checked = settings.enhancedLoadingBar,
                                    onCheckedChange = { v -> onUpdateSettings { it.copy(enhancedLoadingBar = v) } },
                                )
                            },
                        )
                    }
                }
            }

            SettingsSubPage.PRIVACY -> {
                SettingsSubPageContainer(padding = padding) {
                    TwSectionCard {
                        ListItem(
                            headlineContent = { Text("Delete browsing data") },
                            supportingContent = { Text("Clear history, cookies, site data, and cache") },
                            leadingContent = { Icon(Icons.Outlined.DeleteOutline, contentDescription = null) },
                            modifier = Modifier.clickable(onClick = onDeleteBrowsingData),
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
                        ListItem(
                            headlineContent = { Text("Safe Browsing") },
                            supportingContent = { Text("TW Web Engine phishing & malware protection") },
                            leadingContent = { Icon(Icons.Outlined.Shield, contentDescription = null) },
                            trailingContent = {
                                Switch(
                                    checked = settings.safeBrowsingEnabled,
                                    onCheckedChange = { v -> onUpdateSettings { it.copy(safeBrowsingEnabled = v) } },
                                )
                            },
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
                        ListItem(
                            headlineContent = { Text("Always use secure connections") },
                            supportingContent = { Text("Upgrade typed domains and HTTP links to HTTPS") },
                            leadingContent = { Icon(Icons.Outlined.Lock, contentDescription = null) },
                            trailingContent = {
                                Switch(
                                    checked = settings.httpsFirstEnabled,
                                    onCheckedChange = { v -> onUpdateSettings { it.copy(httpsFirstEnabled = v) } },
                                )
                            },
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
                        ListItem(
                            headlineContent = { Text("Block insecure mixed content") },
                            supportingContent = { Text("Block HTTP subresources inside HTTPS pages") },
                            leadingContent = { Icon(Icons.Outlined.Security, contentDescription = null) },
                            trailingContent = {
                                Switch(
                                    checked = settings.strictMixedContent,
                                    onCheckedChange = { v -> onUpdateSettings { it.copy(strictMixedContent = v) } },
                                )
                            },
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
                        ListItem(
                            headlineContent = { Text("Block third-party cookies") },
                            supportingContent = { Text("Prevent cross-site tracking in standard tabs") },
                            leadingContent = { Icon(Icons.Outlined.Cookie, contentDescription = null) },
                            trailingContent = {
                                Switch(
                                    checked = settings.blockThirdPartyCookies,
                                    onCheckedChange = { v -> onUpdateSettings { it.copy(blockThirdPartyCookies = v) } },
                                )
                            },
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
                        ListItem(
                            headlineContent = { Text("Block third-party cookies in Incognito") },
                            supportingContent = { Text("Enforce strict cookie policy in Incognito tabs") },
                            leadingContent = { Icon(Icons.Outlined.Cookie, contentDescription = null) },
                            trailingContent = {
                                Switch(
                                    checked = settings.incognitoBlockThirdPartyCookies,
                                    onCheckedChange = { v -> onUpdateSettings { it.copy(incognitoBlockThirdPartyCookies = v) } },
                                )
                            },
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
                        ListItem(
                            headlineContent = { Text("Send \"Do Not Track\" request") },
                            supportingContent = { Text("Send DNT: 1 header with browsing traffic") },
                            leadingContent = { Icon(Icons.Outlined.VisibilityOff, contentDescription = null) },
                            trailingContent = {
                                Switch(
                                    checked = settings.doNotTrack,
                                    onCheckedChange = { v -> onUpdateSettings { it.copy(doNotTrack = v) } },
                                )
                            },
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
                        ListItem(
                            headlineContent = { Text("Preload pages") },
                            supportingContent = { Text("Faster browsing & searching with standard page preloading") },
                            leadingContent = { Icon(Icons.Outlined.Speed, contentDescription = null) },
                            trailingContent = {
                                Switch(
                                    checked = settings.preloadPagesEnabled,
                                    onCheckedChange = { v -> onUpdateSettings { it.copy(preloadPagesEnabled = v) } },
                                )
                            },
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
                        ListItem(
                            headlineContent = { Text("Clear cache on exit") },
                            supportingContent = { Text("Purge cached WebView files automatically on exit") },
                            leadingContent = { Icon(Icons.Outlined.DeleteOutline, contentDescription = null) },
                            trailingContent = {
                                Switch(
                                    checked = settings.clearCacheOnExit,
                                    onCheckedChange = { v -> onUpdateSettings { it.copy(clearCacheOnExit = v) } },
                                )
                            },
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Text("Safe Browsing protection level", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 8.dp, bottom = 8.dp))
                    TwSectionCard {
                        SafeBrowsingLevel.entries.forEachIndexed { idx, level ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onUpdateSettings {
                                            it.copy(
                                                safeBrowsingLevelName = level.name,
                                                safeBrowsingEnabled = level != SafeBrowsingLevel.OFF,
                                            )
                                        }
                                    }
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                RadioButton(selected = settings.safeBrowsingLevel == level, onClick = null)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(level.label, style = MaterialTheme.typography.bodyLarge)
                                    Text(level.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            if (idx < SafeBrowsingLevel.entries.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
                            }
                        }
                    }
                }
            }

            SettingsSubPage.SAFETY_CHECK -> {
                val allSafe = settings.safeBrowsingEnabled && settings.httpsFirstEnabled && settings.blockPopups
                SettingsSubPageContainer(padding = padding) {
                    TwSectionCard {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("TW BROWSER Safety Check", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text(
                                "Last checked: $lastSafetyCheckLabel • Verify browser updates, Safe Browsing, HTTPS-First, and pop-up protection.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(onClick = {
                                    safetyChecked = true
                                    lastSafetyCheckLabel = "Just now"
                                }) {
                                    Text(if (safetyChecked) "Check again" else "Check now")
                                }
                                if (safetyChecked && !allSafe) {
                                    OutlinedButton(onClick = {
                                        onUpdateSettings {
                                            it.copy(
                                                safeBrowsingEnabled = true,
                                                safeBrowsingLevelName = SafeBrowsingLevel.STANDARD.name,
                                                httpsFirstEnabled = true,
                                                blockPopups = true,
                                            )
                                        }
                                    }) {
                                        Text("Fix all")
                                    }
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    TwSectionCard {
                        SafetyAuditRow(
                            title = "Browser version",
                            subtitle = "TW BROWSER ${runtimeInfo?.versionName ?: "V3.0"} (${runtimeInfo?.versionCode ?: 3000}) • TW Engine ${runtimeInfo?.engineVersion ?: "System WebView"}",
                            isSafe = true,
                            checked = safetyChecked,
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
                        SafetyAuditRow(
                            title = "Safe Browsing",
                            subtitle = if (settings.safeBrowsingEnabled) "${settings.safeBrowsingLevel.label} is on" else "Protection is off — tap Fix all or Privacy",
                            isSafe = settings.safeBrowsingEnabled,
                            checked = safetyChecked,
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
                        SafetyAuditRow(
                            title = "HTTPS-First connections",
                            subtitle = if (settings.httpsFirstEnabled) "Upgrading connections to HTTPS" else "HTTP connections allowed without upgrade",
                            isSafe = settings.httpsFirstEnabled,
                            checked = safetyChecked,
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
                        SafetyAuditRow(
                            title = "Pop-ups & redirects",
                            subtitle = if (settings.blockPopups) "Pop-ups are blocked" else "Pop-ups are currently allowed",
                            isSafe = settings.blockPopups,
                            checked = safetyChecked,
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
                        SafetyAuditRow(
                            title = "Saved passwords",
                            subtitle = "${savedPasswords.size} local login${if (savedPasswords.size == 1) "" else "s"} stored on device",
                            isSafe = true,
                            checked = safetyChecked,
                        )
                    }
                }
            }

            SettingsSubPage.DEFAULT_BROWSER -> {
                SettingsSubPageContainer(padding = padding) {
                    TwSectionCard {
                        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(Icons.Outlined.OpenInBrowser, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(36.dp))
                            Text("Make TW BROWSER your default browser", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text(
                                "Open web links from other apps directly in TW BROWSER (com.tw.browser). Android manages the default browser role in System Settings.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Button(onClick = { openAndroidDefaultBrowserSettings() }) {
                                Icon(Icons.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Open Android Default Apps")
                            }
                        }
                    }
                }
            }

            SettingsSubPage.AUTOFILL -> {
                SettingsSubPageContainer(padding = padding) {
                    TwSectionCard {
                        ListItem(
                            headlineContent = { Text("Save passwords locally") },
                            supportingContent = { Text("Store site logins in TW BROWSER local vault") },
                            leadingContent = { Icon(Icons.Outlined.Password, contentDescription = null) },
                            trailingContent = {
                                Switch(
                                    checked = settings.savePasswordsEnabled,
                                    onCheckedChange = { v -> onUpdateSettings { it.copy(savePasswordsEnabled = v) } },
                                )
                            },
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
                        ListItem(
                            headlineContent = { Text("Auto sign-in & Android Autofill") },
                            supportingContent = { Text("Use Android system Autofill service in web forms") },
                            leadingContent = { Icon(Icons.Outlined.Lock, contentDescription = null) },
                            trailingContent = {
                                Switch(
                                    checked = settings.autofillFormsEnabled,
                                    onCheckedChange = { v -> onUpdateSettings { it.copy(autofillFormsEnabled = v) } },
                                )
                            },
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
                        ListItem(
                            headlineContent = { Text("Save and fill payment methods") },
                            supportingContent = { Text("Local device preference (Google Pay cloud sync unavailable)") },
                            leadingContent = { Icon(Icons.Outlined.CreditCard, contentDescription = null) },
                            trailingContent = {
                                Switch(
                                    checked = settings.savePaymentMethodsEnabled,
                                    onCheckedChange = { v -> onUpdateSettings { it.copy(savePaymentMethodsEnabled = v) } },
                                )
                            },
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
                        ListItem(
                            headlineContent = { Text("Save and fill addresses") },
                            supportingContent = { Text("Store contact & shipping addresses on this device") },
                            leadingContent = { Icon(Icons.Outlined.LocationOn, contentDescription = null) },
                            trailingContent = {
                                Switch(
                                    checked = settings.saveAddressesEnabled,
                                    onCheckedChange = { v -> onUpdateSettings { it.copy(saveAddressesEnabled = v) } },
                                )
                            },
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Saved passwords (${savedPasswords.size})", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        TextButton(onClick = { showAddPasswordDialog = true }) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Add login")
                        }
                    }
                    TwSectionCard {
                        if (savedPasswords.isEmpty()) {
                            ListItem(
                                headlineContent = { Text("No saved passwords yet") },
                                supportingContent = { Text("Tap \"Add login\" to store credentials locally on this device") },
                            )
                        } else {
                            savedPasswords.forEachIndexed { idx, item ->
                                var revealed by remember(item.id) { mutableStateOf(false) }
                                ListItem(
                                    headlineContent = { Text(item.site, fontWeight = FontWeight.Medium) },
                                    supportingContent = {
                                        Text("${item.username} • ${if (revealed) item.password else "••••••••"}")
                                    },
                                    trailingContent = {
                                        Row {
                                            IconButton(onClick = { revealed = !revealed }) {
                                                Icon(if (revealed) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility, contentDescription = "Toggle password")
                                            }
                                            IconButton(onClick = { onCopyText(item.password) }) {
                                                Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy password")
                                            }
                                            IconButton(onClick = { onDeleteSavedPassword(item.id) }) {
                                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete")
                                            }
                                        }
                                    },
                                )
                                if (idx < savedPasswords.lastIndex) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Saved addresses (${savedAddresses.size})", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        TextButton(onClick = { showAddAddressDialog = true }) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Add address")
                        }
                    }
                    TwSectionCard {
                        if (savedAddresses.isEmpty()) {
                            ListItem(
                                headlineContent = { Text("No saved addresses yet") },
                                supportingContent = { Text("Tap \"Add address\" to save local address info") },
                            )
                        } else {
                            savedAddresses.forEachIndexed { idx, addr ->
                                ListItem(
                                    headlineContent = { Text(addr.fullName, fontWeight = FontWeight.Medium) },
                                    supportingContent = { Text("${addr.streetAddress}, ${addr.city}") },
                                    trailingContent = {
                                        IconButton(onClick = { onDeleteSavedAddress(addr.id) }) {
                                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete")
                                        }
                                    },
                                )
                                if (idx < savedAddresses.lastIndex) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
                                }
                            }
                        }
                    }
                }
            }

            SettingsSubPage.TABS -> {
                SettingsSubPageContainer(padding = padding) {
                    TwSectionCard {
                        ListItem(
                            headlineContent = { Text("Show bottom Tab Group strip") },
                            supportingContent = { Text("Display sibling tabs bar when browsing inside a tab group") },
                            leadingContent = { Icon(Icons.Outlined.Tab, contentDescription = null) },
                            trailingContent = {
                                Switch(
                                    checked = settings.showTabGroupStrip,
                                    onCheckedChange = { v -> onUpdateSettings { it.copy(showTabGroupStrip = v) } },
                                )
                            },
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
                        ListItem(
                            headlineContent = { Text("Open links in background tab") },
                            supportingContent = { Text("Stay on current page when opening links in new tabs") },
                            leadingContent = { Icon(Icons.Outlined.Tab, contentDescription = null) },
                            trailingContent = {
                                Switch(
                                    checked = settings.openLinksInBackground,
                                    onCheckedChange = { v -> onUpdateSettings { it.copy(openLinksInBackground = v) } },
                                )
                            },
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
                        ListItem(
                            headlineContent = { Text("Toolbar swipe tab switching") },
                            supportingContent = { Text("Swipe horizontally on Omnibox to switch tabs") },
                            leadingContent = { Icon(Icons.Outlined.SwapHoriz, contentDescription = null) },
                            trailingContent = {
                                Switch(
                                    checked = settings.toolbarSwipeEnabled,
                                    onCheckedChange = { v -> onUpdateSettings { it.copy(toolbarSwipeEnabled = v) } },
                                )
                            },
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
                        ListItem(
                            headlineContent = { Text("Confirm before closing all tabs") },
                            supportingContent = { Text("Prevent accidental closure of all open tabs") },
                            leadingContent = { Icon(Icons.Outlined.WarningAmber, contentDescription = null) },
                            trailingContent = {
                                Switch(
                                    checked = settings.confirmCloseAllTabs,
                                    onCheckedChange = { v -> onUpdateSettings { it.copy(confirmCloseAllTabs = v) } },
                                )
                            },
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "Auto-archive inactive tabs",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 8.dp, bottom = 8.dp),
                    )
                    TwSectionCard {
                        val options = listOf(0 to "Never", 7 to "After 7 days", 14 to "After 14 days", 21 to "After 21 days")
                        options.forEachIndexed { idx, (days, label) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onUpdateSettings { it.copy(autoCloseInactiveTabsDays = days) } }
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                RadioButton(selected = settings.autoCloseInactiveTabsDays == days, onClick = null)
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(label, style = MaterialTheme.typography.bodyLarge)
                            }
                            if (idx < options.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
                            }
                        }
                    }
                }
            }

            SettingsSubPage.HOMEPAGE -> {
                var homeUrlText by remember(settings.homepageUrl) { mutableStateOf(settings.homepageUrl) }
                SettingsSubPageContainer(padding = padding) {
                    TwSectionCard {
                        ListItem(
                            headlineContent = { Text("Show Home button on toolbar") },
                            supportingContent = { Text(if (settings.showHomeButton) "On" else "Off") },
                            leadingContent = { Icon(Icons.Outlined.Home, contentDescription = null) },
                            trailingContent = {
                                Switch(
                                    checked = settings.showHomeButton,
                                    onCheckedChange = { v -> onUpdateSettings { it.copy(showHomeButton = v) } },
                                )
                            },
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = homeUrlText,
                                onValueChange = { homeUrlText = it },
                                label = { Text("Homepage address") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(onClick = {
                                    onUpdateSettings { it.copy(homepageUrl = homeUrlText.ifBlank { TwUrlParser.URL_NEWTAB }) }
                                }) {
                                    Text("Save homepage")
                                }
                                OutlinedButton(onClick = {
                                    homeUrlText = TwUrlParser.URL_NEWTAB
                                    onUpdateSettings { it.copy(homepageUrl = TwUrlParser.URL_NEWTAB) }
                                }) {
                                    Text("Use New Tab")
                                }
                            }
                        }
                    }
                }
            }

            SettingsSubPage.NOTIFICATIONS -> {
                SettingsSubPageContainer(padding = padding) {
                    TwSectionCard {
                        ListItem(
                            headlineContent = { Text("Download status popup banner") },
                            supportingContent = { Text("Show TW top card when downloading files") },
                            leadingContent = { Icon(Icons.Outlined.Download, contentDescription = null) },
                            trailingContent = {
                                Switch(
                                    checked = settings.showDownloadBanner,
                                    onCheckedChange = { v -> onUpdateSettings { it.copy(showDownloadBanner = v) } },
                                )
                            },
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
                        ListItem(
                            headlineContent = { Text("System download notifications") },
                            supportingContent = { Text("Show download progress in Android notification shade") },
                            leadingContent = { Icon(Icons.Outlined.Notifications, contentDescription = null) },
                            trailingContent = {
                                Switch(
                                    checked = settings.downloadNotificationsEnabled,
                                    onCheckedChange = { v -> onUpdateSettings { it.copy(downloadNotificationsEnabled = v) } },
                                )
                            },
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
                        ListItem(
                            headlineContent = { Text("Android app notification settings") },
                            supportingContent = { Text("Manage channels and permissions in Android Settings") },
                            leadingContent = { Icon(Icons.Outlined.OpenInNew, contentDescription = null) },
                            modifier = Modifier.clickable { openAndroidNotificationSettings() },
                        )
                    }
                }
            }

            SettingsSubPage.APPEARANCE -> {
                SettingsSubPageContainer(padding = padding) {
                    Text("Theme", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 8.dp, bottom = 8.dp))
                    TwSectionCard {
                        ThemeMode.entries.forEachIndexed { idx, mode ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onUpdateSettings { it.copy(themeModeName = mode.name) } }
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                RadioButton(selected = settings.themeMode == mode, onClick = null)
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(mode.label, style = MaterialTheme.typography.bodyLarge)
                            }
                            if (idx < ThemeMode.entries.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Text("Color palette (Material You)", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 8.dp, bottom = 8.dp))
                    TwSectionCard {
                        TwAccentTheme.entries.forEachIndexed { idx, palette ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onUpdateSettings { it.copy(accentThemeName = palette.name) } }
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                RadioButton(selected = settings.accentTheme == palette, onClick = null)
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(palette.label, style = MaterialTheme.typography.bodyLarge)
                            }
                            if (idx < TwAccentTheme.entries.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Text("Toolbar shortcut button", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 8.dp, bottom = 8.dp))
                    TwSectionCard {
                        ToolbarShortcutAction.entries.forEachIndexed { idx, action ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onUpdateSettings { it.copy(toolbarShortcutName = action.name) } }
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                RadioButton(selected = settings.toolbarShortcut == action, onClick = null)
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(action.label, style = MaterialTheme.typography.bodyLarge)
                            }
                            if (idx < ToolbarShortcutAction.entries.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    TwSectionCard {
                        ListItem(
                            headlineContent = { Text("Dark theme for web pages") },
                            supportingContent = { Text("Apply TW algorithmic darkening to light sites") },
                            leadingContent = { Icon(Icons.Outlined.Brightness6, contentDescription = null) },
                            trailingContent = {
                                Switch(
                                    checked = settings.forceDarkWebPages,
                                    onCheckedChange = { v -> onUpdateSettings { it.copy(forceDarkWebPages = v) } },
                                )
                            },
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
                        ListItem(
                            headlineContent = { Text("Show Discover feed on New Tab page") },
                            supportingContent = { Text("Display curated articles below shortcuts") },
                            leadingContent = { Icon(Icons.Outlined.Explore, contentDescription = null) },
                            trailingContent = {
                                Switch(
                                    checked = settings.showDiscoverFeed,
                                    onCheckedChange = { v -> onUpdateSettings { it.copy(showDiscoverFeed = v) } },
                                )
                            },
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
                        ListItem(
                            headlineContent = { Text("Enhanced shimmer loading bar") },
                            supportingContent = { Text("Smooth animated progress gradient under toolbar") },
                            leadingContent = { Icon(Icons.Outlined.LinearScale, contentDescription = null) },
                            trailingContent = {
                                Switch(
                                    checked = settings.enhancedLoadingBar,
                                    onCheckedChange = { v -> onUpdateSettings { it.copy(enhancedLoadingBar = v) } },
                                )
                            },
                        )
                    }
                }
            }

            SettingsSubPage.ACCESSIBILITY -> {
                SettingsSubPageContainer(padding = padding) {
                    TwSectionCard {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.TextFields, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(12.dp))
                                Text("Text scaling: ${settings.textZoomPercent}%", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            }
                            Slider(
                                value = settings.textZoomPercent.toFloat(),
                                onValueChange = { v ->
                                    val snapped = (v / 10f).roundToInt() * 10
                                    onUpdateSettings { it.copy(textZoomPercent = snapped.coerceIn(50, 200)) }
                                },
                                valueRange = 50f..200f,
                                steps = 14,
                            )
                            Text(
                                text = "Preview: Drag the slider until you can read this comfortably.",
                                fontSize = (14f * (settings.textZoomPercent / 100f)).sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
                        ListItem(
                            headlineContent = { Text("Force enable zoom") },
                            supportingContent = { Text("Override website requests to prevent zooming") },
                            leadingContent = { Icon(Icons.Outlined.ZoomIn, contentDescription = null) },
                            trailingContent = {
                                Switch(
                                    checked = settings.forceEnableZoom,
                                    onCheckedChange = { v -> onUpdateSettings { it.copy(forceEnableZoom = v) } },
                                )
                            },
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
                        ListItem(
                            headlineContent = { Text("Simplified view for web pages") },
                            supportingContent = { Text("Prefer cleaner readable layouts on articles") },
                            leadingContent = { Icon(Icons.Outlined.TextFields, contentDescription = null) },
                            trailingContent = {
                                Switch(
                                    checked = settings.simplifiedViewEnabled,
                                    onCheckedChange = { v -> onUpdateSettings { it.copy(simplifiedViewEnabled = v) } },
                                )
                            },
                        )
                    }
                }
            }

            SettingsSubPage.SITE_SETTINGS -> {
                SettingsSubPageContainer(padding = padding) {
                    TwSectionCard {
                        ListItem(
                            headlineContent = { Text("JavaScript") },
                            supportingContent = { Text(if (settings.javaScriptEnabled) "Allowed" else "Blocked") },
                            leadingContent = { Icon(Icons.Outlined.Javascript, contentDescription = null) },
                            trailingContent = {
                                Switch(
                                    checked = settings.javaScriptEnabled,
                                    onCheckedChange = { v -> onUpdateSettings { it.copy(javaScriptEnabled = v) } },
                                )
                            },
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
                        ListItem(
                            headlineContent = { Text("Pop-ups and redirects") },
                            supportingContent = { Text(if (settings.blockPopups) "Blocked (recommended)" else "Allowed") },
                            leadingContent = { Icon(Icons.Outlined.Security, contentDescription = null) },
                            trailingContent = {
                                Switch(
                                    checked = settings.blockPopups,
                                    onCheckedChange = { v -> onUpdateSettings { it.copy(blockPopups = v) } },
                                )
                            },
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
                        ListItem(
                            headlineContent = { Text("Images") },
                            supportingContent = { Text(if (settings.loadImagesAutomatically) "Show all images" else "Data saver (text only)") },
                            leadingContent = { Icon(Icons.Outlined.Image, contentDescription = null) },
                            trailingContent = {
                                Switch(
                                    checked = settings.loadImagesAutomatically,
                                    onCheckedChange = { v -> onUpdateSettings { it.copy(loadImagesAutomatically = v) } },
                                )
                            },
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
                        ListItem(
                            headlineContent = { Text("Location") },
                            supportingContent = { Text(if (settings.geolocationEnabled) "Ask before accessing" else "Blocked") },
                            leadingContent = { Icon(Icons.Outlined.LocationOn, contentDescription = null) },
                            trailingContent = {
                                Switch(
                                    checked = settings.geolocationEnabled,
                                    onCheckedChange = { v -> onUpdateSettings { it.copy(geolocationEnabled = v) } },
                                )
                            },
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
                        ListItem(
                            headlineContent = { Text("Camera") },
                            supportingContent = { Text(if (settings.cameraPermissionAllowed) "Ask before allowing sites" else "Blocked") },
                            leadingContent = { Icon(Icons.Outlined.CameraAlt, contentDescription = null) },
                            trailingContent = {
                                Switch(
                                    checked = settings.cameraPermissionAllowed,
                                    onCheckedChange = { v -> onUpdateSettings { it.copy(cameraPermissionAllowed = v) } },
                                )
                            },
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
                        ListItem(
                            headlineContent = { Text("Microphone") },
                            supportingContent = { Text(if (settings.micPermissionAllowed) "Ask before allowing sites" else "Blocked") },
                            leadingContent = { Icon(Icons.Outlined.Mic, contentDescription = null) },
                            trailingContent = {
                                Switch(
                                    checked = settings.micPermissionAllowed,
                                    onCheckedChange = { v -> onUpdateSettings { it.copy(micPermissionAllowed = v) } },
                                )
                            },
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
                        ListItem(
                            headlineContent = { Text("Site notifications") },
                            supportingContent = { Text(if (settings.siteNotificationsAllowed) "Ask before sending" else "Blocked") },
                            leadingContent = { Icon(Icons.Outlined.Notifications, contentDescription = null) },
                            trailingContent = {
                                Switch(
                                    checked = settings.siteNotificationsAllowed,
                                    onCheckedChange = { v -> onUpdateSettings { it.copy(siteNotificationsAllowed = v) } },
                                )
                            },
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
                        ListItem(
                            headlineContent = { Text("Sound") },
                            supportingContent = { Text(if (settings.siteSoundAllowed) "Allow sites to play sound" else "Muted") },
                            leadingContent = { Icon(Icons.Outlined.VolumeUp, contentDescription = null) },
                            trailingContent = {
                                Switch(
                                    checked = settings.siteSoundAllowed,
                                    onCheckedChange = { v -> onUpdateSettings { it.copy(siteSoundAllowed = v) } },
                                )
                            },
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
                        ListItem(
                            headlineContent = { Text("Clipboard") },
                            supportingContent = { Text(if (settings.clipboardAccessAllowed) "Ask before reading clipboard" else "Blocked") },
                            leadingContent = { Icon(Icons.Outlined.ContentPaste, contentDescription = null) },
                            trailingContent = {
                                Switch(
                                    checked = settings.clipboardAccessAllowed,
                                    onCheckedChange = { v -> onUpdateSettings { it.copy(clipboardAccessAllowed = v) } },
                                )
                            },
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
                        ListItem(
                            headlineContent = { Text("Media autoplay") },
                            supportingContent = { Text(if (settings.mediaAutoplayAllowed) "Allowed" else "Require tap to play") },
                            leadingContent = { Icon(Icons.Outlined.PlayCircleOutline, contentDescription = null) },
                            trailingContent = {
                                Switch(
                                    checked = settings.mediaAutoplayAllowed,
                                    onCheckedChange = { v -> onUpdateSettings { it.copy(mediaAutoplayAllowed = v) } },
                                )
                            },
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
                        ListItem(
                            headlineContent = { Text("Ask before opening external apps") },
                            supportingContent = {
                                Text(
                                    if (settings.askBeforeExternalApp) {
                                        "Prompt before opening links in installed apps"
                                    } else {
                                        "Automatically open verified app links & deep links in installed apps"
                                    },
                                )
                            },
                            leadingContent = { Icon(Icons.Outlined.OpenInNew, contentDescription = null) },
                            trailingContent = {
                                Switch(
                                    checked = settings.askBeforeExternalApp,
                                    onCheckedChange = { v -> onUpdateSettings { it.copy(askBeforeExternalApp = v) } },
                                )
                            },
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
                        ListItem(
                            headlineContent = { Text("Open links in apps (App Links)") },
                            supportingContent = { Text("Per-app Verified / Not verified & Always / Ask / Never controls") },
                            leadingContent = { Icon(Icons.Outlined.OpenInBrowser, contentDescription = null) },
                            modifier = Modifier.clickable(onClick = onOpenAppLinks),
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
                        ListItem(
                            headlineContent = { Text("Stay in browser for same-site links") },
                            supportingContent = {
                                Text(
                                    if (settings.stayInBrowserForSameSite) {
                                        "On — keep same-domain links in TW BROWSER"
                                    } else {
                                        "Off — allow same-site verified app links to open installed apps"
                                    },
                                )
                            },
                            leadingContent = { Icon(Icons.Outlined.OpenInNew, contentDescription = null) },
                            trailingContent = {
                                Switch(
                                    checked = settings.stayInBrowserForSameSite,
                                    onCheckedChange = { v -> onUpdateSettings { it.copy(stayInBrowserForSameSite = v) } },
                                )
                            },
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
                        ListItem(
                            headlineContent = { Text("Desktop site by default") },
                            supportingContent = { Text(if (settings.desktopSiteByDefault) "Desktop layout" else "Mobile layout") },
                            leadingContent = { Icon(Icons.Outlined.DesktopWindows, contentDescription = null) },
                            trailingContent = {
                                Switch(
                                    checked = settings.desktopSiteByDefault,
                                    onCheckedChange = { v -> onUpdateSettings { it.copy(desktopSiteByDefault = v) } },
                                )
                            },
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Text("User-Agent profile", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 8.dp, bottom = 8.dp))
                    TwSectionCard {
                        UserAgentPreset.entries.forEachIndexed { idx, preset ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onUpdateSettings { it.copy(userAgentPresetId = preset.id) } }
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                RadioButton(selected = settings.userAgentPreset == preset, onClick = null)
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(preset.label, style = MaterialTheme.typography.bodyLarge)
                            }
                            if (idx < UserAgentPreset.entries.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
                            }
                        }
                    }
                }
            }

            SettingsSubPage.LANGUAGES -> {
                SettingsSubPageContainer(padding = padding) {
                    TwSectionCard {
                        ListItem(
                            headlineContent = { Text("Offer to translate pages") },
                            supportingContent = { Text("Enable Translate action in menu for foreign pages") },
                            leadingContent = { Icon(Icons.Outlined.Translate, contentDescription = null) },
                            trailingContent = {
                                Switch(
                                    checked = settings.offerTranslatePages,
                                    onCheckedChange = { v -> onUpdateSettings { it.copy(offerTranslatePages = v) } },
                                )
                            },
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Text("Preferred web language (Accept-Language)", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 8.dp, bottom = 8.dp))
                    TwSectionCard {
                        supportedLanguages.forEachIndexed { idx, (code, name) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onUpdateSettings { it.copy(preferredLanguageCode = code) } }
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                RadioButton(selected = settings.preferredLanguageCode == code, onClick = null)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(name, style = MaterialTheme.typography.bodyLarge)
                                    Text(code, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            if (idx < supportedLanguages.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
                            }
                        }
                    }
                }
            }

            SettingsSubPage.DOWNLOADS -> {
                SettingsSubPageContainer(padding = padding) {
                    TwSectionCard {
                        ListItem(
                            headlineContent = { Text("Download location") },
                            supportingContent = { Text("/storage/emulated/0/Download") },
                            leadingContent = { Icon(Icons.Outlined.Storage, contentDescription = null) },
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
                        ListItem(
                            headlineContent = { Text("Ask where to save files") },
                            supportingContent = { Text("Confirm download details before saving") },
                            leadingContent = { Icon(Icons.Outlined.Download, contentDescription = null) },
                            trailingContent = {
                                Switch(
                                    checked = settings.askWhereToSaveDownloads,
                                    onCheckedChange = { v -> onUpdateSettings { it.copy(askWhereToSaveDownloads = v) } },
                                )
                            },
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
                        ListItem(
                            headlineContent = { Text("Show download progress banner") },
                            supportingContent = { Text("TW top-floating \"Downloading file...\" card") },
                            leadingContent = { Icon(Icons.Outlined.Notifications, contentDescription = null) },
                            trailingContent = {
                                Switch(
                                    checked = settings.showDownloadBanner,
                                    onCheckedChange = { v -> onUpdateSettings { it.copy(showDownloadBanner = v) } },
                                )
                            },
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
                        ListItem(
                            headlineContent = { Text("Open Downloads manager") },
                            supportingContent = { Text("View downloaded files, thumbnails & extensions") },
                            leadingContent = { Icon(Icons.Outlined.OpenInNew, contentDescription = null) },
                            modifier = Modifier.clickable(onClick = onOpenDownloadsManager),
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
                        ListItem(
                            headlineContent = { Text("Clear WebView cache") },
                            supportingContent = { Text("Current cache size: $cacheFormatted") },
                            leadingContent = { Icon(Icons.Outlined.DeleteOutline, contentDescription = null) },
                            modifier = Modifier.clickable(onClick = onClearCacheNow),
                        )
                    }
                }
            }

            SettingsSubPage.DEVELOPER_MODE -> {
                SettingsSubPageContainer(padding = padding) {
                    TwSectionCard {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                            Column {
                                Text("Developer Mode — Not for normal users", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text(
                                    "Native C++20 engine controls, experimental flags, and low-level diagnostics live here.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    TwGroupedSettingsCard(
                        rows = listOf(
                            TwSettingRow(
                                title = "TW Power, Shield & C++ Property Services",
                                subtitle = if (nativeLoaded) "C++20 Native Active • $blockedTrackersCount ads/trackers blocked" else "Native shield & runtime property services",
                                onClick = {
                                    onRefreshDiagnostics()
                                    subPage = SettingsSubPage.POWER_AND_PROPERTIES
                                },
                            ),
                            TwSettingRow(
                                title = "Experiments (tw://flags)",
                                subtitle = "Toggle UI & TW Web Engine flags",
                                onClick = onOpenFlags,
                            ),
                            TwSettingRow(
                                title = "TW Engine Diagnostics",
                                subtitle = "Blink/V8 ${runtimeInfo?.engineVersion ?: "WebView"} • Cache: $cacheFormatted",
                                onClick = onOpenVersionPage,
                            ),
                        ),
                    )
                }
            }

            SettingsSubPage.POWER_AND_PROPERTIES -> {
                var propKey by remember { mutableStateOf("tw.custom.power_profile") }
                var propVal by remember { mutableStateOf("ultra") }
                var customBlockHost by remember { mutableStateOf("") }
                SettingsSubPageContainer(padding = padding) {
                    TwSectionCard {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Outlined.Memory, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text(
                                    text = if (nativeLoaded) "Native C++20 Full Power Core Active" else "Native C++20 Core (Fallback)",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                            Text(
                                text = nativeTelemetry.ifBlank { "libtw_core_native.so ready" },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (benchmarkResult.isNotBlank()) {
                                Text(
                                    text = "Benchmark: $benchmarkResult",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = onRunPowerBenchmark) { Text("Run C++ Benchmark") }
                                OutlinedButton(onClick = onRefreshDiagnostics) { Text("Refresh") }
                                OutlinedButton(onClick = onResetShieldCounters) { Text("Reset") }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Text("Native C++20 Shield & Power Controls ($totalBlockRulesCount rules)", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 8.dp, bottom = 8.dp))
                    TwSectionCard {
                        ListItem(
                            headlineContent = { Text("Native C++ Ad & Tracker Shield") },
                            supportingContent = { Text("Blocks ads, telemetry & miners in C++ ($blockedTrackersCount blocked)") },
                            leadingContent = { Icon(Icons.Outlined.Shield, contentDescription = null) },
                            trailingContent = {
                                Switch(
                                    checked = settings.adBlockEnabled,
                                    onCheckedChange = { v -> onUpdateSettings { it.copy(adBlockEnabled = v) } },
                                )
                            },
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = customBlockHost,
                                onValueChange = { customBlockHost = it },
                                label = { Text("Add custom C++ blocked domain") },
                                placeholder = { Text("ads.example.com") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedButton(
                                onClick = {
                                    if (customBlockHost.isNotBlank()) {
                                        onAddCustomBlockDomain(customBlockHost)
                                        customBlockHost = ""
                                    }
                                },
                                enabled = customBlockHost.isNotBlank(),
                            ) { Text("Add C++ Block Rule") }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
                        ListItem(
                            headlineContent = { Text("Strip URL tracking parameters") },
                            supportingContent = { Text("Removes utm_*, fbclid, gclid in C++ ($strippedParamsCount stripped)") },
                            leadingContent = { Icon(Icons.Outlined.Security, contentDescription = null) },
                            trailingContent = {
                                Switch(
                                    checked = settings.stripTrackingParams,
                                    onCheckedChange = { v -> onUpdateSettings { it.copy(stripTrackingParams = v) } },
                                )
                            },
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
                        ListItem(
                            headlineContent = { Text("Anti-Fingerprinting Guard") },
                            supportingContent = { Text("Hardens navigator/battery/beacon/automation APIs via C++ JS injection") },
                            leadingContent = { Icon(Icons.Outlined.Lock, contentDescription = null) },
                            trailingContent = {
                                Switch(
                                    checked = settings.fingerprintGuardEnabled,
                                    onCheckedChange = { v -> onUpdateSettings { it.copy(fingerprintGuardEnabled = v) } },
                                )
                            },
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
                        ListItem(
                            headlineContent = { Text("Turbo Hardware Performance Mode") },
                            supportingContent = { Text("GPU hardware layer + async lazy image boost + native URL engine") },
                            leadingContent = { Icon(Icons.Outlined.Speed, contentDescription = null) },
                            trailingContent = {
                                Switch(
                                    checked = settings.turboPerformanceMode,
                                    onCheckedChange = { v -> onUpdateSettings { it.copy(turboPerformanceMode = v) } },
                                )
                            },
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Text("Live C++ Property Service Registry", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 8.dp, bottom = 8.dp))
                    TwSectionCard {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = propKey,
                                onValueChange = { propKey = it },
                                label = { Text("Property key") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedTextField(
                                value = propVal,
                                onValueChange = { propVal = it },
                                label = { Text("Property value") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = { onSetNativeProperty(propKey, propVal) },
                                    enabled = propKey.isNotBlank(),
                                ) { Text("Set C++ Property") }
                                OutlinedButton(onClick = onExportBackup) { Text("Export Backup") }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
                            Text(
                                text = nativePropertiesDump.ifBlank { "No properties registered" },
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }

    if (showHelpDialog) {
        AlertDialog(
            onDismissRequest = { showHelpDialog = false },
            title = { Text("TW BROWSER Help & System") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("TW BROWSER ${runtimeInfo?.versionName ?: "V3.0"} (${runtimeInfo?.versionCode ?: 3000}) • com.tw.browser", fontWeight = FontWeight.SemiBold)
                    Text("Creator: TW MRMK (arisu)", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Medium)
                    Text("Engine: TW Web Engine (${runtimeInfo?.engineVersion ?: "System"})", style = MaterialTheme.typography.bodySmall)
                    Spacer(modifier = Modifier.height(4.dp))
                    OutlinedButton(
                        onClick = { showHelpDialog = false; onOpenVersionPage() },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Open tw://version") }
                    OutlinedButton(
                        onClick = { showHelpDialog = false; onOpenFlags() },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Open tw://flags") }
                }
            },
            confirmButton = { TextButton(onClick = { showHelpDialog = false }) { Text("Close") } },
        )
    }

    if (showCustomSearchDialog) {
        var template by remember { mutableStateOf(settings.customSearchUrl) }
        AlertDialog(
            onDismissRequest = { showCustomSearchDialog = false },
            title = { Text("Custom search URL") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Enter a search URL containing %s where your query should be placed. Leave empty to use the built-in search engine.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = template,
                        onValueChange = { template = it },
                        label = { Text("URL template") },
                        placeholder = { Text("https://duckduckgo.com/?q=%s") },
                        singleLine = true,
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateSettings { it.copy(customSearchUrl = template.trim()) }
                    showCustomSearchDialog = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showCustomSearchDialog = false }) { Text("Cancel") } },
        )
    }

    if (showDeveloperWarning) {
        AlertDialog(
            onDismissRequest = { showDeveloperWarning = false },
            icon = { Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
            title = { Text("Developer Mode") },
            text = {
                Text(
                    "Not for normal users.\n\nDeveloper Mode contains native C++20 engine controls, experimental flags, and diagnostic tools. Changing these options may affect browser stability.",
                )
            },
            confirmButton = {
                Button(onClick = {
                    showDeveloperWarning = false
                    onRefreshDiagnostics()
                    subPage = SettingsSubPage.DEVELOPER_MODE
                }) { Text("Continue") }
            },
            dismissButton = {
                TextButton(onClick = { showDeveloperWarning = false }) { Text("Cancel") }
            },
        )
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("Reset all settings?") },
            text = { Text("This restores search engine, theme, privacy, downloads, languages, and site settings to defaults.") },
            confirmButton = {
                Button(onClick = { onResetSettings(); showResetConfirm = false }) { Text("Reset") }
            },
            dismissButton = { TextButton(onClick = { showResetConfirm = false }) { Text("Cancel") } },
        )
    }

    if (showAddPasswordDialog) {
        var site by remember { mutableStateOf("") }
        var user by remember { mutableStateOf("") }
        var pass by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddPasswordDialog = false },
            title = { Text("Add saved password") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = site, onValueChange = { site = it }, label = { Text("Site (e.g. github.com)") }, singleLine = true)
                    OutlinedTextField(value = user, onValueChange = { user = it }, label = { Text("Username / Email") }, singleLine = true)
                    OutlinedTextField(value = pass, onValueChange = { pass = it }, label = { Text("Password") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (site.isNotBlank() && user.isNotBlank() && pass.isNotBlank()) {
                            onAddSavedPassword(site, user, pass)
                            showAddPasswordDialog = false
                        }
                    },
                    enabled = site.isNotBlank() && user.isNotBlank() && pass.isNotBlank(),
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddPasswordDialog = false }) { Text("Cancel") } },
        )
    }

    if (showAddAddressDialog) {
        var name by remember { mutableStateOf("") }
        var street by remember { mutableStateOf("") }
        var city by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        var email by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddAddressDialog = false },
            title = { Text("Add saved address") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Full name") }, singleLine = true)
                    OutlinedTextField(value = street, onValueChange = { street = it }, label = { Text("Street address") }, singleLine = true)
                    OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("City / Postal code") }, singleLine = true)
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone (optional)") }, singleLine = true)
                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email (optional)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isNotBlank() && street.isNotBlank()) {
                            onAddSavedAddress(name, street, city, phone, email)
                            showAddAddressDialog = false
                        }
                    },
                    enabled = name.isNotBlank() && street.isNotBlank(),
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddAddressDialog = false }) { Text("Cancel") } },
        )
    }
}

/**
 * TW Material 3 Expressive segmented card group (large outer corners, crisp 4dp inner corners, 2dp gap).
 */
@Composable
private fun TwGroupedSettingsCard(rows: List<TwSettingRow>) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        rows.forEachIndexed { idx, row ->
            val topRadius = if (idx == 0) 22.dp else 4.dp
            val bottomRadius = if (idx == rows.lastIndex) 22.dp else 4.dp
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(
                        RoundedCornerShape(
                            topStart = topRadius,
                            topEnd = topRadius,
                            bottomStart = bottomRadius,
                            bottomEnd = bottomRadius,
                        ),
                    )
                    .clickable(onClick = row.onClick),
                shape = RoundedCornerShape(
                    topStart = topRadius,
                    topEnd = topRadius,
                    bottomStart = bottomRadius,
                    bottomEnd = bottomRadius,
                ),
                color = MaterialTheme.colorScheme.surface,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                ) {
                    Text(
                        text = row.title,
                        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.5.sp),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (!row.subtitle.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = row.subtitle,
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSubPageContainer(
    padding: PaddingValues,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
        content()
        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
internal fun TwSectionCard(content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            content()
        }
    }
}

@Composable
private fun SafetyAuditRow(
    title: String,
    subtitle: String,
    isSafe: Boolean,
    checked: Boolean,
) {
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = { Text(subtitle) },
        leadingContent = {
            Icon(
                imageVector = if (!checked) Icons.Outlined.Shield else if (isSafe) Icons.Outlined.CheckCircle else Icons.Outlined.WarningAmber,
                contentDescription = null,
                tint = if (!checked) MaterialTheme.colorScheme.onSurfaceVariant else if (isSafe) Color(0xFF188038) else MaterialTheme.colorScheme.error,
            )
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutBrowserScreen(
    runtimeInfo: TwEngineBridge.EngineRuntimeInfo?,
    onOpenVersionPage: () -> Unit,
    onOpenCompatibilityPage: () -> Unit,
    onBack: () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("About TW BROWSER") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_tw_browser_logo),
                            contentDescription = "TW BROWSER",
                            modifier = Modifier
                                .size(72.dp)
                                .clip(CircleShape),
                            contentScale = ContentScale.Crop,
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "TW BROWSER",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Version ${runtimeInfo?.versionName ?: "V3.0"} (Build ${runtimeInfo?.versionCode ?: 3000})",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Button(onClick = onOpenVersionPage) {
                                Icon(Icons.Outlined.OpenInBrowser, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("tw://version")
                            }
                            OutlinedButton(onClick = onOpenCompatibilityPage) {
                                Text("Compatibility")
                            }
                        }
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                ) {
                    Column(modifier = Modifier.padding(vertical = 4.dp)) {
                        ListItem(
                            headlineContent = { Text("Creator", fontWeight = FontWeight.SemiBold) },
                            supportingContent = {
                                Text(
                                    text = runtimeInfo?.creator ?: "TW MRMK (arisu)",
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold,
                                )
                            },
                            leadingContent = { Icon(Icons.Outlined.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        ListItem(
                            headlineContent = { Text("Application version") },
                            supportingContent = { Text("TW BROWSER ${runtimeInfo?.versionName ?: "V3.0"} (versionCode ${runtimeInfo?.versionCode ?: 3000})") },
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        ListItem(
                            headlineContent = { Text("Package / applicationId") },
                            supportingContent = { Text(runtimeInfo?.applicationId ?: "com.tw.browser") },
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        ListItem(
                            headlineContent = { Text("AndroidManifest <meta-data>") },
                            supportingContent = { Text("com.tw.browser.CREATOR = ${runtimeInfo?.manifestCreator ?: "TW MRMK (arisu)"}") },
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        ListItem(
                            headlineContent = { Text("TW Engine Runtime") },
                            supportingContent = {
                                Text(
                                    "TW Engine ${runtimeInfo?.engineVersion ?: "System WebView"} (${runtimeInfo?.webViewPackageName ?: "Android System WebView"} ${runtimeInfo?.webViewVersionName ?: ""})",
                                )
                            },
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        ListItem(
                            headlineContent = { Text("Operating system") },
                            supportingContent = { Text(runtimeInfo?.osVersion ?: "Android") },
                        )
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "Engine & Feature Transparency",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = "TW BROWSER renders web content via Android's WebView engine (Blink + V8 + Skia) with a Java/Kotlin/Jetpack Compose TW Browser interface and HTML/CSS/JS WebUI pages.\n\n" +
                                "Features that cannot be replicated without a full native C++ engine checkout (>=100 GB, depot_tools/GN/Siso/Ninja, NDK) or proprietary Google services:\n" +
                                "• Custom C++ Blink/V8/GPU compilation & engine flags\n" +
                                "• Google Account Sync, Google Password Manager cloud sync, Google Pay Autofill\n" +
                                "• Google Lens ML visual search & Built-in Google Translate server API\n" +
                                "• Desktop Desktop Browser Extensions API & process-isolated OS-level Incognito cookie jars",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}
