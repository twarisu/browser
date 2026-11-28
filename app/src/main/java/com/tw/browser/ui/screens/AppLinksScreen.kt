package com.tw.browser.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tw.browser.data.AppLinkOverride
import com.tw.browser.data.BrowserSettings
import com.tw.browser.engine.TwAppLinkVerifier
import com.tw.browser.engine.TwExternalNavigationHandler
import com.tw.browser.ui.components.LinkVerificationBadge
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppLinksScreen(
    settings: BrowserSettings,
    onSetAppLinkOverride: (packageName: String, host: String, override: AppLinkOverride) -> Unit,
    onUpdateSettings: ((BrowserSettings) -> BrowserSettings) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }

    val installedApps by produceState<List<TwExternalNavigationHandler.InstalledWebAppInfo>>(
        initialValue = emptyList(),
        context,
    ) {
        value = withContext(Dispatchers.IO) {
            TwExternalNavigationHandler.discoverInstalledWebLinkApps(context)
        }
    }

    val filtered = remember(installedApps, query) {
        val q = query.trim()
        if (q.isEmpty()) {
            installedApps
        } else {
            installedApps.filter { app ->
                app.label.contains(q, true) ||
                    app.packageName.contains(q, true) ||
                    app.hostStates.keys.any { it.contains(q, true) }
            }
        }
    }

    val screenBg = MaterialTheme.colorScheme.surfaceContainer

    Scaffold(
        containerColor = screenBg,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = screenBg),
                title = { Text("Open links in apps") },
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
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                TwSectionCard {
                    ListItem(
                        headlineContent = { Text("Ask before opening external apps") },
                        supportingContent = {
                            Text(
                                if (settings.askBeforeExternalApp) {
                                    "Always confirm before handing off verified links"
                                } else {
                                    "Verified links with Always open directly"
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
                        headlineContent = { Text("Stay in browser for same-site links") },
                        supportingContent = {
                            Text(
                                if (settings.stayInBrowserForSameSite) {
                                    "Keep links on the same domain inside TW BROWSER"
                                } else {
                                    "Allow same-site verified app links to open installed apps"
                                },
                            )
                        },
                        leadingContent = { Icon(Icons.Outlined.VerifiedUser, contentDescription = null) },
                        trailingContent = {
                            Switch(
                                checked = settings.stayInBrowserForSameSite,
                                onCheckedChange = { v -> onUpdateSettings { it.copy(stayInBrowserForSameSite = v) } },
                            )
                        },
                    )
                }
            }

            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search installed apps or domains") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Outlined.Close, contentDescription = "Clear")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            if (filtered.isEmpty()) {
                item {
                    TwSectionCard {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.Outlined.OpenInNew,
                                    contentDescription = null,
                                    modifier = Modifier.size(36.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = if (installedApps.isEmpty()) {
                                        "No third-party web link apps found"
                                    } else {
                                        "No matching apps or domains"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                )
                                Text(
                                    text = "Installed apps with verified HTTPS App Links or deep links will appear here.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            } else {
                items(filtered, key = { it.packageName }) { app ->
                    TwSectionCard {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = app.label,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = app.packageName,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (app.hostStates.isEmpty()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Handles web links (domain verification details require Android 12+)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            } else {
                                app.hostStates.entries.forEachIndexed { idx, (host, state) ->
                                    if (idx > 0) {
                                        HorizontalDivider(
                                            modifier = Modifier.padding(vertical = 8.dp),
                                            color = MaterialTheme.colorScheme.outlineVariant,
                                            thickness = 0.5.dp,
                                        )
                                    } else {
                                        Spacer(modifier = Modifier.height(10.dp))
                                    }
                                    val key = TwExternalNavigationHandler.overrideKey(app.packageName, host)
                                    val defaultMode = if (state == TwAppLinkVerifier.LinkState.VERIFIED) {
                                        AppLinkOverride.ALWAYS
                                    } else {
                                        AppLinkOverride.ASK
                                    }
                                    val currentMode = settings.appLinkOverrides[key] ?: defaultMode

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = host,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        LinkVerificationBadge(state)
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        AppLinkOverride.entries.forEach { option ->
                                            FilterChip(
                                                selected = currentMode == option,
                                                onClick = { onSetAppLinkOverride(app.packageName, host, option) },
                                                label = { Text(option.label) },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
