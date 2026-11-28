package com.tw.browser.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddToHomeScreen
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DesktopWindows
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FileCopy
import androidx.compose.material.icons.outlined.FindInPage
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.Tab
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tw.browser.data.BrowserTab
import com.tw.browser.data.TabGroup
import com.tw.browser.data.ToolbarShortcutAction
import com.tw.browser.engine.TwUrlParser

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TwToolbar(
    activeTab: BrowserTab?,
    tabCount: Int,
    showHomeButton: Boolean,
    isBookmarked: Boolean,
    isAtBottom: Boolean,
    enhancedLoadingBar: Boolean,
    toolbarShortcut: ToolbarShortcutAction,
    onHomeClick: () -> Unit,
    onOmniboxClick: () -> Unit,
    onPageInfoClick: () -> Unit,
    onVoiceSearchClick: () -> Unit,
    onTabSwitcherClick: () -> Unit,
    onToolbarSwipe: (Int) -> Unit,
    onBookmarkToggle: () -> Unit,
    onReloadOrStopClick: () -> Unit,
    onNewTabClick: () -> Unit,
    onNewIncognitoTabClick: () -> Unit,
    onCloseCurrentTabClick: () -> Unit,
    onAddCurrentTabToGroupClick: () -> Unit,
    onShareClick: () -> Unit,
    onOpenOverflowMenu: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var tabLongPressMenuOpen by remember { mutableStateOf(false) }
    var dragX by remember { mutableFloatStateOf(0f) }
    var dragY by remember { mutableFloatStateOf(0f) }

    val isLoading = activeTab?.isLoading == true && (activeTab.progress in 1..99)
    val animatedProgress by animateFloatAsState(
        targetValue = (activeTab?.progress ?: 0) / 100f,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "twProgress",
    )

    val displayUrl = remember(activeTab?.url) {
        TwUrlParser.formatDisplayUrl(activeTab?.url)
    }
    val hostPart = remember(activeTab?.url) {
        TwUrlParser.extractHost(activeTab?.url)
    }

    val isStandardHomePage = (activeTab == null || activeTab.isNewTab) && activeTab?.isIncognito != true

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = {
                        dragX = 0f
                        dragY = 0f
                    },
                    onDrag = { _, dragAmount ->
                        dragX += dragAmount.x
                        dragY += dragAmount.y
                    },
                    onDragEnd = {
                        if (kotlin.math.abs(dragY) > kotlin.math.abs(dragX) && dragY > 72f && !isAtBottom) {
                            onTabSwitcherClick()
                        } else if (kotlin.math.abs(dragY) > kotlin.math.abs(dragX) && dragY < -72f && isAtBottom) {
                            onTabSwitcherClick()
                        } else if (dragX > 90f) {
                            onToolbarSwipe(-1)
                        } else if (dragX < -90f) {
                            onToolbarSwipe(1)
                        }
                        dragX = 0f
                        dragY = 0f
                    },
                )
            },
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = if (isAtBottom) 3.dp else 0.dp,
    ) {
        Column {
            if (isAtBottom) {
                TwProgressBar(visible = isLoading, progress = animatedProgress, enhanced = enhancedLoadingBar)
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (showHomeButton && !isStandardHomePage) {
                    IconButton(
                        onClick = onHomeClick,
                        modifier = Modifier.size(40.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Home,
                            contentDescription = "Home",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }

                // Hide the upper Omnibox pill on the Standard Home Page (NTP already has the single centered search bar, just like Chrome!)
                if (isStandardHomePage) {
                    Spacer(modifier = Modifier.weight(1f))
                } else {
                    // TW Pill Omnibox (shown on active websites & Incognito tabs)
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .clip(RoundedCornerShape(21.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .clickable(onClick = onOmniboxClick)
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val isNewTab = activeTab == null || activeTab.isNewTab
                        val isIncognito = activeTab?.isIncognito == true

                        if (isIncognito) {
                            IncognitoEmblem(
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                size = 18.dp,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable(enabled = !isNewTab, onClick = onPageInfoClick),
                            )
                        } else if (isNewTab) {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = "Search",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        } else {
                            Icon(
                                imageVector = if (activeTab.isSecure) Icons.Outlined.Tune else Icons.Outlined.WarningAmber,
                                contentDescription = "Page info",
                                tint = if (activeTab.isSecure) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error,
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .clickable(onClick = onPageInfoClick)
                                    .padding(4.dp),
                            )
                        }

                        Spacer(modifier = Modifier.width(6.dp))

                        if (isNewTab || displayUrl.isEmpty()) {
                            Text(
                                text = "Search or type URL",
                                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                        } else {
                            val pathPart = displayUrl.removePrefix(hostPart)
                            Text(
                                text = buildAnnotatedString {
                                    withStyle(
                                        SpanStyle(
                                            color = MaterialTheme.colorScheme.onSurface,
                                            fontWeight = FontWeight.Normal,
                                        ),
                                    ) {
                                        append(hostPart)
                                    }
                                    if (pathPart.isNotEmpty()) {
                                        withStyle(
                                            SpanStyle(
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            ),
                                        ) {
                                            append(pathPart)
                                        }
                                    }
                                },
                                fontSize = 15.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                        }

                        if (isNewTab) {
                            IconButton(
                                onClick = onVoiceSearchClick,
                                modifier = Modifier.size(30.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Mic,
                                    contentDescription = "Voice search",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                        } else if (isLoading) {
                            IconButton(
                                onClick = onReloadOrStopClick,
                                modifier = Modifier.size(30.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Stop loading",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        } else {
                            IconButton(
                                onClick = onShareClick,
                                modifier = Modifier.size(30.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Share,
                                    contentDescription = "Share page",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }

                // Configurable Toolbar Shortcut (Default: "+" New Tab)
                when (toolbarShortcut) {
                    ToolbarShortcutAction.NEW_TAB -> {
                        IconButton(
                            onClick = {
                                if (activeTab?.isIncognito == true) onNewIncognitoTabClick() else onNewTabClick()
                            },
                            modifier = Modifier.size(40.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = "New tab",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(23.dp),
                            )
                        }
                    }
                    ToolbarShortcutAction.SHARE -> {
                        IconButton(
                            onClick = onShareClick,
                            enabled = activeTab != null && !activeTab.isNewTab,
                            modifier = Modifier.size(40.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Share,
                                contentDescription = "Share",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    ToolbarShortcutAction.VOICE_SEARCH -> {
                        IconButton(
                            onClick = onVoiceSearchClick,
                            modifier = Modifier.size(40.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Mic,
                                contentDescription = "Voice search",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    ToolbarShortcutAction.BOOKMARK -> {
                        IconButton(
                            onClick = onBookmarkToggle,
                            enabled = activeTab != null && !activeTab.isNewTab,
                            modifier = Modifier.size(40.dp),
                        ) {
                            Icon(
                                imageVector = if (isBookmarked) Icons.Outlined.Star else Icons.Outlined.BookmarkBorder,
                                contentDescription = "Bookmark",
                                tint = if (isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(21.dp),
                            )
                        }
                    }
                    ToolbarShortcutAction.NONE -> Unit
                }

                // Tab Switcher Count Badge with Long-Press Quick Actions Menu (Close tab, New tab, New Incognito, Add to group)
                Box {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .combinedClickable(
                                onClick = onTabSwitcherClick,
                                onLongClick = { tabLongPressMenuOpen = true },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        TwTabCountBadge(
                            count = tabCount,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    DropdownMenu(
                        expanded = tabLongPressMenuOpen,
                        onDismissRequest = { tabLongPressMenuOpen = false },
                        modifier = Modifier.background(MaterialTheme.colorScheme.surfaceContainerLow),
                    ) {
                        DropdownMenuItem(
                            text = { Text("Close tab") },
                            leadingIcon = { Icon(Icons.Outlined.Close, contentDescription = null) },
                            onClick = {
                                tabLongPressMenuOpen = false
                                onCloseCurrentTabClick()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("New tab") },
                            leadingIcon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                            onClick = {
                                tabLongPressMenuOpen = false
                                onNewTabClick()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("New Incognito tab") },
                            leadingIcon = {
                                IncognitoEmblem(tint = MaterialTheme.colorScheme.onSurfaceVariant, size = 20.dp)
                            },
                            onClick = {
                                tabLongPressMenuOpen = false
                                onNewIncognitoTabClick()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Add tab to group") },
                            leadingIcon = { Icon(Icons.Outlined.GridView, contentDescription = null) },
                            onClick = {
                                tabLongPressMenuOpen = false
                                onAddCurrentTabToGroupClick()
                            },
                        )
                    }
                }

                // 3-Dot Overflow Button (triggers smooth animated overlay menu)
                IconButton(
                    onClick = onOpenOverflowMenu,
                    modifier = Modifier.size(38.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.MoreVert,
                        contentDescription = "More options",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }

            if (!isAtBottom) {
                TwProgressBar(visible = isLoading, progress = animatedProgress, enhanced = enhancedLoadingBar)
                if (!isStandardHomePage) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
                }
            }
        }
    }
}

/**
 * Smooth, springy Material 3 3-Dot Overflow Menu Overlay (clean animation + cleaned Chrome-authentic item list).
 */
@Composable
fun TwOverflowMenuOverlay(
    visible: Boolean,
    activeTab: BrowserTab?,
    isBookmarked: Boolean,
    isAtBottom: Boolean,
    offerTranslate: Boolean,
    onDismiss: () -> Unit,
    onForwardClick: () -> Unit,
    onBookmarkToggle: () -> Unit,
    onSavePageClick: () -> Unit,
    onPageInfoClick: () -> Unit,
    onReloadOrStopClick: () -> Unit,
    onNewTabClick: () -> Unit,
    onNewIncognitoTabClick: () -> Unit,
    onDuplicateTabClick: () -> Unit,
    onHistoryClick: () -> Unit,
    onDeleteBrowsingDataClick: () -> Unit,
    onDownloadsClick: () -> Unit,
    onBookmarksClick: () -> Unit,
    onRecentTabsClick: () -> Unit,
    onShareClick: () -> Unit,
    onFindInPageClick: () -> Unit,
    onTranslatePageClick: () -> Unit,
    onAddToHomeScreenClick: () -> Unit,
    onDesktopSiteToggle: () -> Unit,
    onSettingsClick: () -> Unit,
    onAboutClick: () -> Unit,
) {
    val isLoading = activeTab?.isLoading == true && (activeTab.progress in 1..99)

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(150)),
        exit = fadeOut(tween(140)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.18f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                )
                .statusBarsPadding()
                .padding(horizontal = 10.dp, vertical = 8.dp),
        ) {
            AnimatedVisibility(
                visible = visible,
                modifier = Modifier.align(if (isAtBottom) Alignment.BottomEnd else Alignment.TopEnd),
                enter = scaleIn(
                    initialScale = 0.86f,
                    transformOrigin = if (isAtBottom) TransformOrigin(0.95f, 1f) else TransformOrigin(0.95f, 0f),
                    animationSpec = tween(190, easing = FastOutSlowInEasing),
                ) + fadeIn(tween(150)),
                exit = scaleOut(
                    targetScale = 0.88f,
                    transformOrigin = if (isAtBottom) TransformOrigin(0.95f, 1f) else TransformOrigin(0.95f, 0f),
                    animationSpec = tween(140, easing = FastOutSlowInEasing),
                ) + fadeOut(tween(120)),
            ) {
                Surface(
                    modifier = Modifier
                        .width(276.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {},
                        ),
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    tonalElevation = 8.dp,
                    shadowElevation = 12.dp,
                ) {
                    Column(
                        modifier = Modifier
                            .verticalScroll(rememberScrollState())
                            .padding(vertical = 6.dp),
                    ) {
                        // Top 5-Icon Action Strip
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconButton(
                                onClick = { onDismiss(); onForwardClick() },
                                enabled = activeTab?.canGoForward == true,
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Forward")
                            }
                            IconButton(
                                onClick = { onDismiss(); onBookmarkToggle() },
                                enabled = activeTab != null && !activeTab.isNewTab,
                            ) {
                                Icon(
                                    imageVector = if (isBookmarked) Icons.Outlined.Star else Icons.Outlined.BookmarkBorder,
                                    contentDescription = "Bookmark",
                                    tint = if (isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            IconButton(
                                onClick = { onDismiss(); onSavePageClick() },
                                enabled = activeTab != null && !activeTab.isNewTab,
                            ) {
                                Icon(Icons.Outlined.Download, contentDescription = "Save page offline")
                            }
                            IconButton(
                                onClick = { onDismiss(); onPageInfoClick() },
                            ) {
                                Icon(Icons.Outlined.Info, contentDescription = "Page info")
                            }
                            IconButton(
                                onClick = { onDismiss(); onReloadOrStopClick() },
                                enabled = activeTab != null && !activeTab.isNewTab,
                            ) {
                                Icon(
                                    imageVector = if (isLoading) Icons.Outlined.Close else Icons.Outlined.Refresh,
                                    contentDescription = if (isLoading) "Stop" else "Reload",
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.6.dp)

                        OverflowMenuRow("New tab", Icons.Outlined.Add) { onDismiss(); onNewTabClick() }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onDismiss(); onNewIncognitoTabClick() }
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IncognitoEmblem(tint = MaterialTheme.colorScheme.onSurfaceVariant, size = 21.dp)
                            Spacer(modifier = Modifier.width(14.dp))
                            Text("New Incognito tab", style = MaterialTheme.typography.bodyLarge)
                        }
                        OverflowMenuRow(
                            label = "Duplicate tab",
                            icon = Icons.Outlined.FileCopy,
                            enabled = activeTab != null && !activeTab.isNewTab,
                        ) { onDismiss(); onDuplicateTabClick() }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.6.dp)

                        OverflowMenuRow("History", Icons.Outlined.History) { onDismiss(); onHistoryClick() }
                        OverflowMenuRow("Delete browsing data", Icons.Outlined.DeleteOutline) { onDismiss(); onDeleteBrowsingDataClick() }
                        OverflowMenuRow("Downloads", Icons.Outlined.Download) { onDismiss(); onDownloadsClick() }
                        OverflowMenuRow("Bookmarks", Icons.Outlined.Bookmarks) { onDismiss(); onBookmarksClick() }
                        OverflowMenuRow("Recent tabs", Icons.Outlined.Tab) { onDismiss(); onRecentTabsClick() }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.6.dp)

                        OverflowMenuRow(
                            label = "Share...",
                            icon = Icons.Outlined.Share,
                            enabled = activeTab != null && !activeTab.isNewTab,
                        ) { onDismiss(); onShareClick() }
                        OverflowMenuRow(
                            label = "Find in page",
                            icon = Icons.Outlined.FindInPage,
                            enabled = activeTab != null && !activeTab.isNewTab,
                        ) { onDismiss(); onFindInPageClick() }
                        if (offerTranslate) {
                            OverflowMenuRow(
                                label = "Translate...",
                                icon = Icons.Outlined.Translate,
                                enabled = activeTab != null && !activeTab.isNewTab && !activeTab.url.startsWith("tw://"),
                            ) { onDismiss(); onTranslatePageClick() }
                        }
                        OverflowMenuRow(
                            label = "Add to Home screen",
                            icon = Icons.Outlined.AddToHomeScreen,
                            enabled = activeTab != null && !activeTab.isNewTab,
                        ) { onDismiss(); onAddToHomeScreenClick() }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onDismiss(); onDesktopSiteToggle() }
                                .padding(start = 16.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DesktopWindows,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(21.dp),
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Text(
                                text = "Desktop site",
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.weight(1f),
                            )
                            Checkbox(
                                checked = activeTab?.isDesktopSite == true,
                                onCheckedChange = { onDismiss(); onDesktopSiteToggle() },
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.6.dp)

                        OverflowMenuRow("Settings", Icons.Outlined.Settings) { onDismiss(); onSettingsClick() }
                        OverflowMenuRow("About TW BROWSER", Icons.Outlined.Info) { onDismiss(); onAboutClick() }
                    }
                }
            }
        }
    }
}

@Composable
private fun OverflowMenuRow(
    label: String,
    icon: ImageVector,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val alpha = if (enabled) 1f else 0.42f
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = alpha),
            modifier = Modifier.size(21.dp),
        )
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = alpha),
        )
    }
}

@Composable
private fun TwProgressBar(
    visible: Boolean,
    progress: Float,
    enhanced: Boolean = true,
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(110)),
        exit = fadeOut(tween(300)),
    ) {
        if (!enhanced) {
            LinearProgressIndicator(
                progress = { progress.coerceIn(0.05f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
            )
        } else {
            val infiniteTransition = rememberInfiniteTransition(label = "twShimmer")
            val shimmerOffset by infiniteTransition.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 950, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart,
                ),
                label = "shimmerOffset",
            )
            val primary = MaterialTheme.colorScheme.primary
            val highlight = Color(0xFF8AB4F8)
            val clamped = progress.coerceIn(0.08f, 1f)

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.2.dp)
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(clamped)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(topEnd = 3.dp, bottomEnd = 3.dp))
                        .background(
                            Brush.horizontalGradient(
                                colorStops = arrayOf(
                                    0.0f to primary,
                                    (shimmerOffset * 0.7f).coerceIn(0.05f, 0.85f) to highlight,
                                    1.0f to primary,
                                ),
                            ),
                        ),
                )
            }
        }
    }
}

@Composable
fun TwFindInPageBar(
    query: String,
    activeMatch: Int,
    totalMatches: Int,
    onQueryChange: (String) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(50)
        runCatching { focusRequester.requestFocus() }
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 16.sp,
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onNext() }),
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(focusRequester),
                    decorationBox = { inner ->
                        Box(contentAlignment = Alignment.CenterStart) {
                            if (query.isEmpty()) {
                                Text(
                                    text = "Find in page",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 16.sp,
                                )
                            }
                            inner()
                        }
                    },
                )

                if (query.isNotEmpty()) {
                    Text(
                        text = "$activeMatch/$totalMatches",
                        color = if (totalMatches == 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(horizontal = 8.dp),
                    )
                }

                IconButton(onClick = onPrevious, enabled = totalMatches > 0) {
                    Icon(Icons.Outlined.KeyboardArrowUp, contentDescription = "Previous match")
                }
                IconButton(onClick = onNext, enabled = totalMatches > 0) {
                    Icon(Icons.Outlined.KeyboardArrowDown, contentDescription = "Next match")
                }
                IconButton(onClick = onClose) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close find in page")
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}

/**
 * Slim bottom Tab Group strip when viewing a grouped tab.
 */
@Composable
fun TwTabGroupStrip(
    group: TabGroup,
    groupTabs: List<BrowserTab>,
    activeTabId: String,
    onSelectTab: (String) -> Unit,
    onAddTabInGroup: () -> Unit,
    onOpenGroupOverview: () -> Unit,
) {
    val groupColor = Color(group.colorArgb)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 2.dp,
    ) {
        Column {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.5.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onOpenGroupOverview),
                    shape = RoundedCornerShape(12.dp),
                    color = groupColor.copy(alpha = 0.16f),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(groupColor),
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = group.title,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = groupColor,
                            maxLines = 1,
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                LazyRow(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    items(groupTabs, key = { it.id }) { tab ->
                        val selected = tab.id == activeTabId
                        Surface(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .clickable { onSelectTab(tab.id) },
                            shape = CircleShape,
                            color = if (selected) groupColor.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceVariant,
                            border = if (selected) BorderStroke(1.8.dp, groupColor) else null,
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                SiteAvatarBadge(
                                    title = tab.title,
                                    favicon = tab.favicon,
                                    accentColor = groupColor,
                                    size = 22.dp,
                                )
                            }
                        }
                    }
                }
                IconButton(onClick = onAddTabInGroup, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Outlined.Add, contentDescription = "Add tab to group", modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}
