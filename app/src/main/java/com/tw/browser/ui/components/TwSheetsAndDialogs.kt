package com.tw.browser.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Cookie
import androidx.compose.material.icons.outlined.DesktopWindows
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.tw.browser.data.AppLinkOverride
import com.tw.browser.data.BrowserTab
import com.tw.browser.data.ContextMenuTarget
import com.tw.browser.engine.TwAppLinkVerifier
import com.tw.browser.engine.TwExternalNavigationHandler
import com.tw.browser.engine.TwUrlParser

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TwPageInfoSheet(
    tab: BrowserTab,
    onDismiss: () -> Unit,
    onToggleDesktopSite: () -> Unit,
    onClearCookies: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val isInternal = tab.url.startsWith("tw://")
    val host = TwUrlParser.extractHost(tab.url).ifBlank { "TW BROWSER" }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = when {
                        isInternal -> Icons.Outlined.VerifiedUser
                        tab.isSecure -> Icons.Outlined.Lock
                        else -> Icons.Outlined.WarningAmber
                    },
                    contentDescription = null,
                    tint = when {
                        isInternal || tab.isSecure -> Color(0xFF188038)
                        else -> MaterialTheme.colorScheme.error
                    },
                    modifier = Modifier.size(24.dp),
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when {
                            isInternal -> "TW BROWSER internal page"
                            tab.isSecure -> "Connection is secure"
                            else -> "Your connection is not secure"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = host,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (tab.sslSummary.isNotBlank()) {
                Text(
                    text = tab.sslSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                )
            }

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 8.dp),
                color = MaterialTheme.colorScheme.outlineVariant,
            )

            ListItem(
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                headlineContent = { Text("Desktop site") },
                supportingContent = { Text(if (tab.isDesktopSite) "Desktop TW UA active" else "Mobile TW UA active") },
                leadingContent = { Icon(Icons.Outlined.DesktopWindows, contentDescription = null) },
                trailingContent = {
                    Switch(checked = tab.isDesktopSite, onCheckedChange = { onToggleDesktopSite() })
                },
                modifier = Modifier.clickable { onToggleDesktopSite() },
            )

            ListItem(
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                headlineContent = { Text("Cookies and site data") },
                supportingContent = { Text("Tap to clear cookies and cached site data") },
                leadingContent = { Icon(Icons.Outlined.Cookie, contentDescription = null) },
                modifier = Modifier.clickable {
                    onClearCookies()
                    onDismiss()
                },
            )

            ListItem(
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                headlineContent = { Text("Site settings") },
                supportingContent = { Text("JavaScript, pop-ups, text scaling, privacy") },
                leadingContent = { Icon(Icons.Outlined.Settings, contentDescription = null) },
                modifier = Modifier.clickable {
                    onDismiss()
                    onOpenSettings()
                },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TwLinkContextSheet(
    target: ContextMenuTarget,
    searchEngineName: String,
    onDismiss: () -> Unit,
    onOpenInNewTab: (String) -> Unit,
    onOpenInNewTabGroup: (String) -> Unit,
    onOpenInIncognito: (String) -> Unit,
    onCopyUrl: (String) -> Unit,
    onShareUrl: (String) -> Unit,
    onDownloadUrl: (url: String, isImage: Boolean) -> Unit,
    onSearchTarget: (String) -> Unit,
) {
    val previewImageUrl = target.imageUrl ?: if (target.isImage) target.url else null
    val (extColor, _) = remember(target.extension) { extensionVisualMeta(target.extension) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 24.dp),
        ) {
            // Header with In-Page Image Thumbnail + Extension Badge
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FileExtensionThumbnailBadge(
                    url = previewImageUrl ?: target.url,
                    fileName = target.title,
                    mimeType = if (previewImageUrl != null) "image/*" else "application/octet-stream",
                    size = 52.dp,
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = target.title.ifBlank { if (target.isImage) "Image" else "Link" },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = extColor.copy(alpha = 0.16f),
                        ) {
                            Text(
                                text = target.extension,
                                color = extColor,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                    Text(
                        text = target.url,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Large In-Page Image Preview Card when long-pressing an image or image-link
            if (previewImageUrl != null && (previewImageUrl.startsWith("http://") || previewImageUrl.startsWith("https://"))) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 6.dp)
                        .height(148.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center,
                ) {
                    AsyncImage(
                        model = previewImageUrl,
                        contentDescription = target.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxWidth().height(148.dp),
                    )
                }
            }

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 6.dp),
                color = MaterialTheme.colorScheme.outlineVariant,
            )

            if (target.isLink) {
                ListItem(
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    headlineContent = { Text("Open in new tab") },
                    leadingContent = { Icon(Icons.Outlined.Add, contentDescription = null) },
                    modifier = Modifier.clickable { onOpenInNewTab(target.url); onDismiss() },
                )
                ListItem(
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    headlineContent = { Text("Open in new tab in group") },
                    leadingContent = { Icon(Icons.Outlined.GridView, contentDescription = null) },
                    modifier = Modifier.clickable { onOpenInNewTabGroup(target.url); onDismiss() },
                )
                ListItem(
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    headlineContent = { Text("Open in Incognito tab") },
                    leadingContent = {
                        IncognitoEmblem(tint = MaterialTheme.colorScheme.onSurfaceVariant, size = 22.dp)
                    },
                    modifier = Modifier.clickable { onOpenInIncognito(target.url); onDismiss() },
                )
                ListItem(
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    headlineContent = { Text("Copy link address") },
                    leadingContent = { Icon(Icons.Outlined.ContentCopy, contentDescription = null) },
                    modifier = Modifier.clickable { onCopyUrl(target.url); onDismiss() },
                )
            }

            if (previewImageUrl != null) {
                ListItem(
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    headlineContent = { Text("Open image in new tab") },
                    leadingContent = { Icon(Icons.Outlined.Image, contentDescription = null) },
                    modifier = Modifier.clickable { onOpenInNewTab(previewImageUrl); onDismiss() },
                )
                ListItem(
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    headlineContent = { Text("Download image (${target.extension})") },
                    leadingContent = { Icon(Icons.Outlined.Download, contentDescription = null) },
                    modifier = Modifier.clickable { onDownloadUrl(previewImageUrl, true); onDismiss() },
                )
                ListItem(
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    headlineContent = { Text("Copy image address") },
                    leadingContent = { Icon(Icons.Outlined.ContentCopy, contentDescription = null) },
                    modifier = Modifier.clickable { onCopyUrl(previewImageUrl); onDismiss() },
                )
            } else {
                ListItem(
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    headlineContent = { Text("Download link") },
                    leadingContent = { Icon(Icons.Outlined.Download, contentDescription = null) },
                    modifier = Modifier.clickable { onDownloadUrl(target.url, false); onDismiss() },
                )
            }

            ListItem(
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                headlineContent = { Text(if (previewImageUrl != null) "Share image link" else "Share link") },
                leadingContent = { Icon(Icons.Outlined.Share, contentDescription = null) },
                modifier = Modifier.clickable { onShareUrl(previewImageUrl ?: target.url); onDismiss() },
            )
            ListItem(
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                headlineContent = { Text("Search $searchEngineName for this item") },
                leadingContent = { Icon(Icons.Outlined.Search, contentDescription = null) },
                modifier = Modifier.clickable { onSearchTarget(target.title.ifBlank { target.url }); onDismiss() },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DeleteBrowsingDataDialog(
    onDismiss: () -> Unit,
    onConfirm: (clearHistory: Boolean, clearCookies: Boolean, clearCache: Boolean, sinceMillis: Long) -> Unit,
) {
    val ranges = listOf(
        "Last 15 min" to 15 * 60 * 1000L,
        "Last hour" to 60 * 60 * 1000L,
        "Last 24 hours" to 24 * 60 * 60 * 1000L,
        "Last 7 days" to 7 * 24 * 60 * 60 * 1000L,
        "All time" to 0L,
    )
    var selectedRangeIndex by remember { mutableIntStateOf(4) }
    var clearHistory by remember { mutableStateOf(true) }
    var clearCookies by remember { mutableStateOf(true) }
    var clearCache by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Delete browsing data") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Time range",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    ranges.forEachIndexed { idx, (label, _) ->
                        FilterChip(
                            selected = selectedRangeIndex == idx,
                            onClick = { selectedRangeIndex = idx },
                            label = { Text(label) },
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { clearHistory = !clearHistory },
                ) {
                    Checkbox(checked = clearHistory, onCheckedChange = { clearHistory = it })
                    Column {
                        Text("Browsing history", style = MaterialTheme.typography.bodyMedium)
                        Text("Clears visited pages and Omnibox history", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { clearCookies = !clearCookies },
                ) {
                    Checkbox(checked = clearCookies, onCheckedChange = { clearCookies = it })
                    Column {
                        Text("Cookies and site data", style = MaterialTheme.typography.bodyMedium)
                        Text("Signs you out of most sites", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { clearCache = !clearCache },
                ) {
                    Checkbox(checked = clearCache, onCheckedChange = { clearCache = it })
                    Column {
                        Text("Cached images and files", style = MaterialTheme.typography.bodyMedium)
                        Text("Frees up WebView storage", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val duration = ranges[selectedRangeIndex].second
                    val since = if (duration == 0L) 0L else System.currentTimeMillis() - duration
                    onConfirm(clearHistory, clearCookies, clearCache, since)
                },
                enabled = clearHistory || clearCookies || clearCache,
            ) {
                Text("Delete data")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}

/**
 * Reusable Material 3 bottom sheet for external app confirmation (PROMPT_USER) and multi-app chooser (SHOW_CHOOSER).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TwExternalAppPromptSheet(
    result: TwExternalNavigationHandler.NavigationResult,
    onSelectApp: (TwExternalNavigationHandler.AppCandidate?, AppLinkOverride?) -> Unit,
    onStayInBrowser: (rememberNever: Boolean) -> Unit,
) {
    val isChooser = result.decision == TwExternalNavigationHandler.Decision.SHOW_CHOOSER && result.candidates.size > 1
    val isHttps = result.originalUrl.startsWith("https://", ignoreCase = true)
    val hostOrScheme = remember(result.originalUrl) {
        val h = TwUrlParser.extractRawHost(result.originalUrl)
        if (h.isNotBlank()) h else "${TwUrlParser.extractScheme(result.originalUrl)}://"
    }

    ModalBottomSheet(
        onDismissRequest = { onStayInBrowser(false) },
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 24.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = if (result.isLeavingIncognito) Icons.Outlined.WarningAmber else Icons.Outlined.OpenInNew,
                    contentDescription = null,
                    tint = if (result.isLeavingIncognito) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp),
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when {
                            result.isLeavingIncognito -> "Leave Incognito mode?"
                            isChooser -> "Choose an app to open link"
                            else -> "Open in ${result.targetAppName.ifBlank { "external app" }}?"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = hostOrScheme,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (result.isLeavingIncognito) {
                Text(
                    text = "This link will open outside Incognito mode. Choose \"Stay in browser\" to keep viewing privately in TW BROWSER.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                )
            }

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 8.dp),
                color = MaterialTheme.colorScheme.outlineVariant,
            )

            if (isChooser) {
                result.candidates.forEach { candidate ->
                    ListItem(
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        headlineContent = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(candidate.label, fontWeight = FontWeight.Medium)
                                LinkVerificationBadge(candidate.linkState)
                            }
                        },
                        supportingContent = {
                            Text(
                                candidate.packageName,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        leadingContent = {
                            Icon(Icons.Outlined.OpenInNew, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        },
                        modifier = Modifier.clickable { onSelectApp(candidate, null) },
                    )
                }
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 6.dp),
                    color = MaterialTheme.colorScheme.outlineVariant,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    TextButton(
                        onClick = { onStayInBrowser(false) },
                        modifier = Modifier.weight(1f),
                    ) { Text("Stay in browser") }
                    if (isHttps) {
                        TextButton(
                            onClick = { onStayInBrowser(true) },
                            modifier = Modifier.weight(1f),
                        ) { Text("Never for this site") }
                    }
                }
            } else {
                val single = result.candidates.firstOrNull()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    LinkVerificationBadge(result.linkState)
                    Text(
                        text = result.originalUrl,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    TextButton(
                        onClick = { onStayInBrowser(false) },
                        modifier = Modifier.weight(1f),
                    ) { Text("Stay in browser") }
                    Button(
                        onClick = { onSelectApp(single, null) },
                        modifier = Modifier.weight(1f),
                    ) { Text("Open app") }
                }
                if (isHttps && !result.isLeavingIncognito && single != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        TextButton(onClick = { onStayInBrowser(true) }) {
                            Text("Never for this site")
                        }
                        if (result.linkState == TwAppLinkVerifier.LinkState.VERIFIED) {
                            TextButton(onClick = { onSelectApp(single, AppLinkOverride.ALWAYS) }) {
                                Text("Always open")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LinkVerificationBadge(state: TwAppLinkVerifier.LinkState) {
    val (label, bg, fg) = when (state) {
        TwAppLinkVerifier.LinkState.VERIFIED -> Triple("Verified", Color(0x26188038), Color(0xFF188038))
        TwAppLinkVerifier.LinkState.SELECTED -> Triple("Selected", Color(0x261A73E8), Color(0xFF1A73E8))
        TwAppLinkVerifier.LinkState.UNVERIFIED -> Triple("Not verified", Color(0x225F6368), MaterialTheme.colorScheme.onSurfaceVariant)
        TwAppLinkVerifier.LinkState.UNKNOWN -> Triple("App link", Color(0x225F6368), MaterialTheme.colorScheme.onSurfaceVariant)
    }
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = bg,
    ) {
        Text(
            text = label,
            color = fg,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}
