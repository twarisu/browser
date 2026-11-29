package com.tw.browser.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.LinkOff
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tab
import androidx.compose.material.icons.outlined.VolumeOff
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import com.tw.browser.data.BrowserTab
import com.tw.browser.data.TabGroup
import com.tw.browser.engine.TwUrlParser
import com.tw.browser.ui.components.IncognitoEmblem
import com.tw.browser.ui.components.SiteAvatarBadge
import com.tw.browser.ui.components.TwTabCountBadge
import com.tw.browser.ui.theme.IncognitoBackground
import com.tw.browser.ui.theme.IncognitoCard
import com.tw.browser.ui.theme.IncognitoOnSurface
import com.tw.browser.ui.theme.TabGroupColors
import kotlin.math.hypot

private sealed interface TabGridSlot {
    val slotKey: String

    data class SingleTab(val tab: BrowserTab) : TabGridSlot {
        override val slotKey: String get() = "tab:${tab.id}"
    }

    data class GroupStack(val group: TabGroup, val tabs: List<BrowserTab>) : TabGridSlot {
        override val slotKey: String get() = "grp:${group.id}"
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TwTabSwitcherScreen(
    standardTabs: List<BrowserTab>,
    incognitoTabs: List<BrowserTab>,
    tabGroups: List<TabGroup>,
    activeTabId: String,
    selectedPage: Int,
    confirmCloseAllTabs: Boolean,
    initialExpandedGroupId: String? = null,
    onSelectPage: (Int) -> Unit,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onPinTab: (String) -> Unit,
    onMuteTab: (String) -> Unit,
    onBookmarkTab: (String) -> Unit,
    onNewTab: (incognito: Boolean) -> Unit,
    onNewTabInGroup: (groupId: String) -> Unit,
    onCloseAllTabs: (incognitoOnly: Boolean) -> Unit,
    onCreateGroup: (title: String, tabIds: List<String>, colorArgb: Long) -> Unit,
    onAssignTabToGroup: (tabId: String, groupId: String?) -> Unit,
    onRemoveTabFromGroup: (tabId: String) -> Unit,
    onRenameAndRecolorGroup: (groupId: String, title: String, colorArgb: Long) -> Unit,
    onUngroupTabs: (groupId: String) -> Unit,
    onCloseTabGroup: (groupId: String) -> Unit,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    var pendingGroupTabIds by remember { mutableStateOf<List<String>?>(null) }
    var editingGroup by remember { mutableStateOf<TabGroup?>(null) }
    var expandedGroupId by remember(initialExpandedGroupId) { mutableStateOf(initialExpandedGroupId) }
    var longPressedTabForMenu by remember { mutableStateOf<BrowserTab?>(null) }
    var showCloseAllConfirm by remember { mutableStateOf(false) }

    // Drag-and-drop bounds for BOTH single tabs AND collapsed group cards
    val slotBounds = remember { mutableStateMapOf<String, Rect>() }
    var draggingTabId by remember { mutableStateOf<String?>(null) }
    var dragOffset by remember { mutableStateOf(Offset.Zero) }
    var hoveredTargetSlotKey by remember { mutableStateOf<String?>(null) }

    val isIncognitoView = selectedPage == 1
    val bgColor = if (isIncognitoView) IncognitoBackground else MaterialTheme.colorScheme.background
    val fgColor = if (isIncognitoView) IncognitoOnSurface else MaterialTheme.colorScheme.onSurface

    // Build unified grid slots: pinned tabs -> collapsed Tab Group Cards (2x2 preview) -> ungrouped tabs
    val standardSlots = remember(standardTabs, tabGroups) {
        val groupedIds = tabGroups.map { it.id }.toSet()
        val ungrouped = standardTabs.filter { it.groupId == null || it.groupId !in groupedIds }
        val pinnedSingle = ungrouped.filter { it.isPinned }.map { TabGridSlot.SingleTab(it) }
        val regularSingle = ungrouped.filterNot { it.isPinned }.map { TabGridSlot.SingleTab(it) }
        val groupSlots = tabGroups.mapNotNull { g ->
            val members = standardTabs.filter { it.groupId == g.id }
            if (members.isNotEmpty()) TabGridSlot.GroupStack(g, members) else null
        }
        pinnedSingle + groupSlots + regularSingle
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = bgColor,
        contentColor = fgColor,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
        ) {
            // Material 3 Expressive Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Surface(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onNewTab(isIncognitoView) },
                    color = if (isIncognitoView) Color(0xFF3C4043) else MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = "New tab",
                            tint = if (isIncognitoView) IncognitoOnSurface else MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }

                // Segmented Pill Switcher: Standard Tabs | Incognito | Tab Groups
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = if (isIncognitoView) Color(0xFF303134) else MaterialTheme.colorScheme.surfaceVariant,
                ) {
                    Row(
                        modifier = Modifier.padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SwitcherSegment(
                            selected = selectedPage == 0,
                            isIncognitoSurface = isIncognitoView,
                            onClick = { onSelectPage(0) },
                        ) { tint ->
                            TwTabCountBadge(count = standardTabs.size, contentColor = tint)
                        }
                        SwitcherSegment(
                            selected = selectedPage == 1,
                            isIncognitoSurface = isIncognitoView,
                            onClick = { onSelectPage(1) },
                        ) { tint ->
                            IncognitoEmblem(tint = tint, size = 21.dp)
                        }
                        SwitcherSegment(
                            selected = selectedPage == 2,
                            isIncognitoSurface = isIncognitoView,
                            onClick = { onSelectPage(2) },
                        ) { tint ->
                            Icon(
                                imageVector = Icons.Outlined.GridView,
                                contentDescription = "Tab groups",
                                tint = tint,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }

                Box {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(Icons.Outlined.MoreVert, contentDescription = "Tab options", tint = fgColor)
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                    ) {
                        DropdownMenuItem(
                            text = { Text("New tab") },
                            leadingIcon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                            onClick = { menuExpanded = false; onNewTab(false) },
                        )
                        DropdownMenuItem(
                            text = { Text("New Incognito tab") },
                            leadingIcon = { IncognitoEmblem(tint = MaterialTheme.colorScheme.onSurfaceVariant, size = 20.dp) },
                            onClick = { menuExpanded = false; onNewTab(true) },
                        )
                        DropdownMenuItem(
                            text = { Text("Group ungrouped tabs") },
                            leadingIcon = { Icon(Icons.Outlined.GridView, contentDescription = null) },
                            enabled = standardTabs.any { it.groupId == null },
                            onClick = {
                                menuExpanded = false
                                pendingGroupTabIds = standardTabs.filter { it.groupId == null }.map { it.id }
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(if (isIncognitoView) "Close all Incognito tabs" else "Close all tabs") },
                            leadingIcon = { Icon(Icons.Outlined.DeleteOutline, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                if (confirmCloseAllTabs) {
                                    showCloseAllConfirm = true
                                } else {
                                    onCloseAllTabs(isIncognitoView)
                                }
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Settings") },
                            leadingIcon = { Icon(Icons.Outlined.Settings, contentDescription = null) },
                            onClick = { menuExpanded = false; onOpenSettings() },
                        )
                    }
                }
            }

            when (selectedPage) {
                0 -> {
                    if (standardSlots.isEmpty()) {
                        EmptyTabsState(isIncognito = false, fgColor = fgColor, onNewTab = { onNewTab(false) })
                    } else {
                        if (standardSlots.size >= 2) {
                            Text(
                                text = "Drag a tab onto another tab or group to organize • Hold a tab for options",
                                style = MaterialTheme.typography.labelSmall,
                                color = fgColor.copy(alpha = 0.6f),
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp),
                            )
                        }

                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            items(standardSlots, key = { it.slotKey }) { slot ->
                                when (slot) {
                                    is TabGridSlot.GroupStack -> {
                                        val isHoverTarget = hoveredTargetSlotKey == slot.slotKey
                                        val scale by animateFloatAsState(
                                            targetValue = if (isHoverTarget) 0.96f else 1f,
                                            label = "groupCardScale",
                                        )
                                        val dismissState = rememberSwipeToDismissBoxState(
                                            positionalThreshold = { it * 0.72f },
                                            confirmValueChange = { value ->
                                                if (value != SwipeToDismissBoxValue.Settled && draggingTabId == null) {
                                                    onCloseTabGroup(slot.group.id)
                                                    true
                                                } else {
                                                    false
                                                }
                                            },
                                        )
                                        Box(
                                            modifier = Modifier
                                                .onGloballyPositioned { coords ->
                                                    slotBounds[slot.slotKey] = coords.boundsInRoot()
                                                }
                                                .graphicsLayer {
                                                    scaleX = scale
                                                    scaleY = scale
                                                },
                                        ) {
                                            SwipeToDismissBox(
                                                state = dismissState,
                                                gesturesEnabled = draggingTabId == null,
                                                backgroundContent = {},
                                            ) {
                                                CollapsedTabGroupCard(
                                                    group = slot.group,
                                                    tabs = slot.tabs,
                                                    containsActiveTab = slot.tabs.any { it.id == activeTabId },
                                                    isHoverTarget = isHoverTarget,
                                                    onClick = { expandedGroupId = slot.group.id },
                                                    onAddTab = { onNewTabInGroup(slot.group.id) },
                                                    onEditGroup = { editingGroup = slot.group },
                                                    onUngroup = { onUngroupTabs(slot.group.id) },
                                                    onCloseGroup = { onCloseTabGroup(slot.group.id) },
                                                )
                                            }
                                        }
                                    }

                                    is TabGridSlot.SingleTab -> {
                                        val tab = slot.tab
                                        val isBeingDragged = draggingTabId == tab.id
                                        val isHoverTarget = hoveredTargetSlotKey == slot.slotKey
                                        val dismissState = rememberSwipeToDismissBoxState(
                                            positionalThreshold = { it * 0.72f },
                                            confirmValueChange = { value ->
                                                if (value != SwipeToDismissBoxValue.Settled && draggingTabId == null && !tab.isPinned) {
                                                    onCloseTab(tab.id)
                                                    true
                                                } else {
                                                    false
                                                }
                                            },
                                        )
                                        val scale by animateFloatAsState(
                                            targetValue = when {
                                                isBeingDragged -> 1.05f
                                                isHoverTarget -> 0.96f
                                                else -> 1f
                                            },
                                            label = "tabCardScale",
                                        )

                                        Box(
                                            modifier = Modifier
                                                .zIndex(if (isBeingDragged) 20f else 0f)
                                                .onGloballyPositioned { coords ->
                                                    slotBounds[slot.slotKey] = coords.boundsInRoot()
                                                }
                                                .graphicsLayer {
                                                    scaleX = scale
                                                    scaleY = scale
                                                    if (isBeingDragged) {
                                                        translationX = dragOffset.x
                                                        translationY = dragOffset.y
                                                        shadowElevation = 18f
                                                    }
                                                },
                                        ) {
                                            SwipeToDismissBox(
                                                state = dismissState,
                                                gesturesEnabled = draggingTabId == null && !tab.isPinned,
                                                backgroundContent = {},
                                            ) {
                                                TabPreviewCard(
                                                    tab = tab,
                                                    group = null,
                                                    isActive = tab.id == activeTabId,
                                                    isHoverTarget = isHoverTarget,
                                                    onClick = { onSelectTab(tab.id) },
                                                    onClose = { onCloseTab(tab.id) },
                                                    onToggleMute = { onMuteTab(tab.id) },
                                                    modifier = Modifier.pointerInput(tab.id) {
                                                        detectDragGesturesAfterLongPress(
                                                            onDragStart = {
                                                                draggingTabId = tab.id
                                                                dragOffset = Offset.Zero
                                                                hoveredTargetSlotKey = null
                                                            },
                                                            onDrag = { change, dragAmount ->
                                                                change.consume()
                                                                dragOffset += dragAmount
                                                                val srcRect = slotBounds[slot.slotKey]
                                                                if (srcRect != null) {
                                                                    val fingerCenter = srcRect.center + dragOffset
                                                                    hoveredTargetSlotKey = slotBounds.entries
                                                                        .firstOrNull { (otherKey, rect) ->
                                                                            otherKey != slot.slotKey && rect.contains(fingerCenter)
                                                                        }?.key
                                                                }
                                                            },
                                                            onDragEnd = {
                                                                val targetKey = hoveredTargetSlotKey
                                                                val totalMove = hypot(dragOffset.x, dragOffset.y)
                                                                draggingTabId = null
                                                                dragOffset = Offset.Zero
                                                                hoveredTargetSlotKey = null

                                                                when {
                                                                    targetKey != null && targetKey.startsWith("grp:") -> {
                                                                        // Dropped directly onto an existing Group Card -> add to group immediately!
                                                                        val targetGroupId = targetKey.removePrefix("grp:")
                                                                        onAssignTabToGroup(tab.id, targetGroupId)
                                                                    }
                                                                    targetKey != null && targetKey.startsWith("tab:") -> {
                                                                        // Dropped onto another single tab -> open Create Tab Group popup!
                                                                        val targetTabId = targetKey.removePrefix("tab:")
                                                                        pendingGroupTabIds = listOf(tab.id, targetTabId)
                                                                    }
                                                                    totalMove < 36f -> {
                                                                        // Held in place -> open 5-option Tab Action sheet!
                                                                        longPressedTabForMenu = tab
                                                                    }
                                                                }
                                                            },
                                                            onDragCancel = {
                                                                draggingTabId = null
                                                                dragOffset = Offset.Zero
                                                                hoveredTargetSlotKey = null
                                                            },
                                                        )
                                                    },
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    // Incognito Tabs Grid
                    val incList = remember(incognitoTabs) { incognitoTabs.sortedByDescending { it.isPinned } }
                    if (incList.isEmpty()) {
                        EmptyTabsState(isIncognito = true, fgColor = fgColor, onNewTab = { onNewTab(true) })
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            items(incList, key = { it.id }) { tab ->
                                val dismissState = rememberSwipeToDismissBoxState(
                                    positionalThreshold = { it * 0.72f },
                                    confirmValueChange = { value ->
                                        if (value != SwipeToDismissBoxValue.Settled && !tab.isPinned) {
                                            onCloseTab(tab.id)
                                            true
                                        } else {
                                            false
                                        }
                                    },
                                )
                                SwipeToDismissBox(
                                    state = dismissState,
                                    gesturesEnabled = !tab.isPinned,
                                    backgroundContent = {},
                                ) {
                                    TabPreviewCard(
                                        tab = tab,
                                        group = null,
                                        isActive = tab.id == activeTabId,
                                        isHoverTarget = false,
                                        onClick = { onSelectTab(tab.id) },
                                        onClose = { onCloseTab(tab.id) },
                                        onToggleMute = { onMuteTab(tab.id) },
                                        modifier = Modifier.pointerInput(tab.id) {
                                            detectDragGesturesAfterLongPress(
                                                onDragStart = {},
                                                onDrag = { _, _ -> },
                                                onDragEnd = { longPressedTabForMenu = tab },
                                            )
                                        },
                                    )
                                }
                            }
                        }
                    }
                }

                else -> {
                    // Dedicated Tab Groups Manager Tab (selectedPage == 2)
                    if (tabGroups.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.padding(32.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.GridView,
                                    contentDescription = null,
                                    modifier = Modifier.size(48.dp),
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                                Text("Organize your tabs with Tab Groups", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Drag one tab onto another in the tab grid or tap below to create your first color-coded group.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Button(
                                    onClick = { pendingGroupTabIds = standardTabs.map { it.id } },
                                    enabled = standardTabs.isNotEmpty(),
                                ) {
                                    Text("Create group from open tabs")
                                }
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(tabGroups, key = { it.id }) { group ->
                                val groupTabs = standardTabs.filter { it.groupId == group.id }
                                val groupColor = Color(group.colorArgb)
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { expandedGroupId = group.id },
                                    shape = RoundedCornerShape(18.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                    border = BorderStroke(1.2.dp, groupColor.copy(alpha = 0.55f)),
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(16.dp)
                                                    .clip(CircleShape)
                                                    .background(groupColor),
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = group.title,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                )
                                                Text(
                                                    text = "${groupTabs.size} tab${if (groupTabs.size == 1) "" else "s"} • Tap to expand",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                            IconButton(onClick = { onNewTabInGroup(group.id) }) {
                                                Icon(Icons.Outlined.Add, contentDescription = "Add tab")
                                            }
                                            IconButton(onClick = { editingGroup = group }) {
                                                Icon(Icons.Outlined.Edit, contentDescription = "Edit group")
                                            }
                                            IconButton(onClick = { onUngroupTabs(group.id) }) {
                                                Icon(Icons.Outlined.LinkOff, contentDescription = "Ungroup")
                                            }
                                            IconButton(onClick = { onCloseTabGroup(group.id) }) {
                                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Close group")
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(8.dp))
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            items(groupTabs, key = { it.id }) { t ->
                                                Surface(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .clickable { onSelectTab(t.id) },
                                                    shape = RoundedCornerShape(12.dp),
                                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                    ) {
                                                        SiteAvatarBadge(t.title, t.favicon, groupColor, size = 18.dp)
                                                        Spacer(modifier = Modifier.width(6.dp))
                                                        Text(
                                                            text = t.title.take(18),
                                                            style = MaterialTheme.typography.labelMedium,
                                                            maxLines = 1,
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
        }
    }

    // EXPANDED TAB GROUP DIALOG (Full interactive group view with live rename, 9-color picker, + tab, ungroup & close)
    expandedGroupId?.let { gid ->
        val group = tabGroups.firstOrNull { it.id == gid }
        val members = standardTabs.filter { it.groupId == gid }
        if (group == null || members.isEmpty()) {
            expandedGroupId = null
        } else {
            ExpandedTabGroupDialog(
                group = group,
                tabs = members,
                activeTabId = activeTabId,
                onDismiss = { expandedGroupId = null },
                onSelectTab = { tabId ->
                    expandedGroupId = null
                    onSelectTab(tabId)
                },
                onCloseTab = onCloseTab,
                onToggleMute = onMuteTab,
                onLongPressTab = { tab -> longPressedTabForMenu = tab },
                onAddNewTab = {
                    expandedGroupId = null
                    onNewTabInGroup(group.id)
                },
                onRenameAndRecolor = { newTitle, newColor ->
                    onRenameAndRecolorGroup(group.id, newTitle, newColor)
                },
                onUngroup = {
                    expandedGroupId = null
                    onUngroupTabs(group.id)
                },
                onCloseGroup = {
                    expandedGroupId = null
                    onCloseTabGroup(group.id)
                },
            )
        }
    }

    // 5-Option Long-Press Tab Action Sheet (plus "Remove from group" when tab is inside a group!)
    longPressedTabForMenu?.let { tab ->
        ModalBottomSheet(
            onDismissRequest = { longPressedTabForMenu = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
                Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                    Text(
                        text = tab.title.ifBlank { "New tab" },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = TwUrlParser.extractHost(tab.url).ifBlank { tab.url },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                ListItem(
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    headlineContent = { Text("Close tab") },
                    leadingContent = { Icon(Icons.Outlined.Close, contentDescription = null) },
                    modifier = Modifier.clickable {
                        longPressedTabForMenu = null
                        onCloseTab(tab.id)
                    },
                )
                if (tab.groupId != null) {
                    ListItem(
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        headlineContent = { Text("Remove from group") },
                        leadingContent = { Icon(Icons.Outlined.LinkOff, contentDescription = null) },
                        modifier = Modifier.clickable {
                            longPressedTabForMenu = null
                            onRemoveTabFromGroup(tab.id)
                        },
                    )
                } else if (!tab.isIncognito) {
                    ListItem(
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        headlineContent = { Text("Add to group tab") },
                        leadingContent = { Icon(Icons.Outlined.GridView, contentDescription = null) },
                        modifier = Modifier.clickable {
                            longPressedTabForMenu = null
                            pendingGroupTabIds = listOf(tab.id)
                        },
                    )
                }
                ListItem(
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    headlineContent = { Text("Save to bookmark") },
                    leadingContent = { Icon(Icons.Outlined.BookmarkBorder, contentDescription = null) },
                    modifier = Modifier.clickable {
                        longPressedTabForMenu = null
                        onBookmarkTab(tab.id)
                    },
                )
                ListItem(
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    headlineContent = { Text(if (tab.isMuted) "Unmute site" else "Mute site") },
                    leadingContent = {
                        Icon(
                            if (tab.isMuted) Icons.Outlined.VolumeUp else Icons.Outlined.VolumeOff,
                            contentDescription = null,
                        )
                    },
                    modifier = Modifier.clickable {
                        longPressedTabForMenu = null
                        onMuteTab(tab.id)
                    },
                )
                ListItem(
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    headlineContent = { Text(if (tab.isPinned) "Unpin tab" else "Pin tab") },
                    leadingContent = { Icon(Icons.Outlined.PushPin, contentDescription = null) },
                    modifier = Modifier.clickable {
                        longPressedTabForMenu = null
                        onPinTab(tab.id)
                    },
                )
            }
        }
    }

    // Edit Existing Group Name & Color Dialog
    editingGroup?.let { group ->
        var editTitle by remember(group.id) { mutableStateOf(group.title) }
        var editColor by remember(group.id) { mutableLongStateOf(group.colorArgb) }
        AlertDialog(
            onDismissRequest = { editingGroup = null },
            title = { Text("Edit tab group") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = editTitle,
                        onValueChange = { editTitle = it },
                        label = { Text("Group name") },
                        singleLine = true,
                    )
                    GroupColorPickerRow(selectedColor = editColor, onSelect = { editColor = it })
                }
            },
            confirmButton = {
                Button(onClick = {
                    onRenameAndRecolorGroup(group.id, editTitle, editColor)
                    editingGroup = null
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editingGroup = null }) { Text("Cancel") }
            },
        )
    }

    // Create / Assign Tab Group Popup (triggered by dragging one tab onto another OR "Add to group tab")
    pendingGroupTabIds?.let { tabIds ->
        var groupTitle by remember { mutableStateOf("") }
        var selectedColor by remember { mutableLongStateOf(TabGroupColors.first()) }
        AlertDialog(
            onDismissRequest = { pendingGroupTabIds = null },
            title = { Text("Create tab group (${tabIds.size} tab${if (tabIds.size == 1) "" else "s"})") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (tabGroups.isNotEmpty() && tabIds.size == 1) {
                        Text("Add to existing group:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        tabGroups.forEach { existing ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        onAssignTabToGroup(tabIds.first(), existing.id)
                                        pendingGroupTabIds = null
                                    }
                                    .padding(vertical = 6.dp, horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(Color(existing.colorArgb)))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(existing.title, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                    OutlinedTextField(
                        value = groupTitle,
                        onValueChange = { groupTitle = it },
                        label = { Text("New group name") },
                        placeholder = { Text("Work, Study, News...") },
                        singleLine = true,
                    )
                    GroupColorPickerRow(selectedColor = selectedColor, onSelect = { selectedColor = it })
                }
            },
            confirmButton = {
                Button(onClick = {
                    onCreateGroup(groupTitle, tabIds, selectedColor)
                    pendingGroupTabIds = null
                }) {
                    Text("Create group")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingGroupTabIds = null }) { Text("Cancel") }
            },
        )
    }

    if (showCloseAllConfirm) {
        AlertDialog(
            onDismissRequest = { showCloseAllConfirm = false },
            title = { Text(if (isIncognitoView) "Close all Incognito tabs?" else "Close all open tabs?") },
            text = { Text("All open tabs in this section will be closed.") },
            confirmButton = {
                Button(onClick = {
                    showCloseAllConfirm = false
                    onCloseAllTabs(isIncognitoView)
                }) { Text("Close all") }
            },
            dismissButton = {
                TextButton(onClick = { showCloseAllConfirm = false }) { Text("Cancel") }
            },
        )
    }
}

/**
 * Collapsed Tab Group Card inside the main 2-column tab grid (colored dot + title + 2x2 mini preview quadrant grid!).
 */
@Composable
private fun CollapsedTabGroupCard(
    group: TabGroup,
    tabs: List<BrowserTab>,
    containsActiveTab: Boolean,
    isHoverTarget: Boolean,
    onClick: () -> Unit,
    onAddTab: () -> Unit,
    onEditGroup: () -> Unit,
    onUngroup: () -> Unit,
    onCloseGroup: () -> Unit,
) {
    var groupMenuOpen by remember { mutableStateOf(false) }
    val groupColor = Color(group.colorArgb)
    val borderColor = when {
        isHoverTarget -> MaterialTheme.colorScheme.tertiary
        containsActiveTab -> groupColor
        else -> groupColor.copy(alpha = 0.65f)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(0.82f)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = groupColor.copy(alpha = 0.12f)),
        border = BorderStroke(if (containsActiveTab || isHoverTarget) 2.4.dp else 1.4.dp, borderColor),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Group Header Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(38.dp)
                    .padding(start = 10.dp, end = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(groupColor),
                )
                Spacer(modifier = Modifier.width(7.dp))
                Text(
                    text = group.title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Box {
                    IconButton(onClick = { groupMenuOpen = true }, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Outlined.MoreVert, contentDescription = "Group options", modifier = Modifier.size(16.dp))
                    }
                    DropdownMenu(expanded = groupMenuOpen, onDismissRequest = { groupMenuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text("New tab in group") },
                            leadingIcon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                            onClick = { groupMenuOpen = false; onAddTab() },
                        )
                        DropdownMenuItem(
                            text = { Text("Rename & color") },
                            leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                            onClick = { groupMenuOpen = false; onEditGroup() },
                        )
                        DropdownMenuItem(
                            text = { Text("Ungroup tabs") },
                            leadingIcon = { Icon(Icons.Outlined.LinkOff, contentDescription = null) },
                            onClick = { groupMenuOpen = false; onUngroup() },
                        )
                        DropdownMenuItem(
                            text = { Text("Close group") },
                            leadingIcon = { Icon(Icons.Outlined.DeleteOutline, contentDescription = null) },
                            onClick = { groupMenuOpen = false; onCloseGroup() },
                        )
                    }
                }
            }

            if (isHoverTarget) {
                Box(
                    modifier = Modifier
                        .padding(horizontal = 10.dp, vertical = 2.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(groupColor)
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                ) {
                    Text("Drop to add to group", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }

            // 2x2 Mini-Thumbnail Quadrant Grid (up to 3 tabs + 4th tab or "+N" overflow counter!)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Row(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    MiniQuadrantTile(tab = tabs.getOrNull(0), accent = groupColor, modifier = Modifier.weight(1f).fillMaxHeight())
                    MiniQuadrantTile(tab = tabs.getOrNull(1), accent = groupColor, modifier = Modifier.weight(1f).fillMaxHeight())
                }
                Row(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    MiniQuadrantTile(tab = tabs.getOrNull(2), accent = groupColor, modifier = Modifier.weight(1f).fillMaxHeight())
                    if (tabs.size > 4) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(8.dp))
                                .background(groupColor.copy(alpha = 0.22f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "+${tabs.size - 3}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = groupColor,
                            )
                        }
                    } else {
                        MiniQuadrantTile(tab = tabs.getOrNull(3), accent = groupColor, modifier = Modifier.weight(1f).fillMaxHeight())
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniQuadrantTile(
    tab: BrowserTab?,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(
                if (tab != null) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (tab != null) {
            if (tab.thumbnail != null && !tab.isNewTab) {
                Image(
                    bitmap = tab.thumbnail.asImageBitmap(),
                    contentDescription = tab.title,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
            } else {
                SiteAvatarBadge(
                    title = tab.title,
                    favicon = tab.favicon,
                    accentColor = accent,
                    size = 24.dp,
                )
            }
        }
    }
}

/**
 * Interactive Expanded Tab Group Dialog (live inline rename, 9-color picker, + Add Tab, 2-col mini grid, Ungroup/Close).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExpandedTabGroupDialog(
    group: TabGroup,
    tabs: List<BrowserTab>,
    activeTabId: String,
    onDismiss: () -> Unit,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onToggleMute: (String) -> Unit,
    onLongPressTab: (BrowserTab) -> Unit,
    onAddNewTab: () -> Unit,
    onRenameAndRecolor: (title: String, colorArgb: Long) -> Unit,
    onUngroup: () -> Unit,
    onCloseGroup: () -> Unit,
) {
    var titleText by remember(group.id, group.title) { mutableStateOf(group.title) }
    var currentColor by remember(group.id, group.colorArgb) { mutableLongStateOf(group.colorArgb) }
    var showColorStrip by remember { mutableStateOf(false) }
    var overflowOpen by remember { mutableStateOf(false) }
    val groupColor = Color(currentColor)

    Dialog(
        onDismissRequest = {
            if (titleText.trim() != group.title || currentColor != group.colorArgb) {
                onRenameAndRecolor(titleText, currentColor)
            }
            onDismiss()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 36.dp)
                .heightIn(min = 280.dp, max = 560.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            tonalElevation = 8.dp,
            border = BorderStroke(1.5.dp, groupColor.copy(alpha = 0.65f)),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header: Tappable Color Dot | Inline Editable Title | + Add Tab | Overflow Menu
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(groupColor)
                            .clickable { showColorStrip = !showColorStrip },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Palette,
                            contentDescription = "Change group color",
                            tint = Color.White,
                            modifier = Modifier.size(13.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    BasicTextField(
                        value = titleText,
                        onValueChange = { titleText = it },
                        singleLine = true,
                        textStyle = TextStyle(
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        cursorBrush = SolidColor(groupColor),
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onAddNewTab) {
                        Icon(Icons.Outlined.Add, contentDescription = "Add new tab in group")
                    }
                    Box {
                        IconButton(onClick = { overflowOpen = true }) {
                            Icon(Icons.Outlined.MoreVert, contentDescription = "Group options")
                        }
                        DropdownMenu(expanded = overflowOpen, onDismissRequest = { overflowOpen = false }) {
                            DropdownMenuItem(
                                text = { Text("Change color") },
                                leadingIcon = { Icon(Icons.Outlined.Palette, contentDescription = null) },
                                onClick = { overflowOpen = false; showColorStrip = !showColorStrip },
                            )
                            DropdownMenuItem(
                                text = { Text("Add new tab") },
                                leadingIcon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                                onClick = { overflowOpen = false; onAddNewTab() },
                            )
                            DropdownMenuItem(
                                text = { Text("Ungroup tabs") },
                                leadingIcon = { Icon(Icons.Outlined.LinkOff, contentDescription = null) },
                                onClick = { overflowOpen = false; onUngroup() },
                            )
                            DropdownMenuItem(
                                text = { Text("Close group") },
                                leadingIcon = { Icon(Icons.Outlined.DeleteOutline, contentDescription = null) },
                                onClick = { overflowOpen = false; onCloseGroup() },
                            )
                        }
                    }
                }

                // Inline 9-Color Picker Strip
                AnimatedVisibility(visible = showColorStrip) {
                    Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                        GroupColorPickerRow(
                            selectedColor = currentColor,
                            onSelect = { newCol ->
                                currentColor = newCol
                                onRenameAndRecolor(titleText, newCol)
                                showColorStrip = false
                            },
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.6.dp)

                // 2-Column Grid of Tabs inside the Expanded Group
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
                    contentPadding = PaddingValues(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(tabs, key = { it.id }) { tab ->
                        val dismissState = rememberSwipeToDismissBoxState(
                            positionalThreshold = { it * 0.72f },
                            confirmValueChange = { v ->
                                if (v != SwipeToDismissBoxValue.Settled) {
                                    onCloseTab(tab.id)
                                    true
                                } else {
                                    false
                                }
                            },
                        )
                        SwipeToDismissBox(state = dismissState, modifier = Modifier.animateItem(), backgroundContent = {}) {
                            TabPreviewCard(
                                tab = tab,
                                group = group,
                                isActive = tab.id == activeTabId,
                                isHoverTarget = false,
                                onClick = {
                                    if (titleText.trim() != group.title || currentColor != group.colorArgb) {
                                        onRenameAndRecolor(titleText, currentColor)
                                    }
                                    onSelectTab(tab.id)
                                },
                                onClose = { onCloseTab(tab.id) },
                                onToggleMute = { onToggleMute(tab.id) },
                                modifier = Modifier.pointerInput(tab.id) {
                                    detectDragGesturesAfterLongPress(
                                        onDragStart = {},
                                        onDrag = { _, _ -> },
                                        onDragEnd = { onLongPressTab(tab) },
                                    )
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GroupColorPickerRow(
    selectedColor: Long,
    onSelect: (Long) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        TabGroupColors.forEach { colorHex ->
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(Color(colorHex))
                    .clickable { onSelect(colorHex) },
                contentAlignment = Alignment.Center,
            ) {
                if (selectedColor == colorHex) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(Color.White),
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyTabsState(
    isIncognito: Boolean,
    fgColor: Color,
    onNewTab: () -> Unit,
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (isIncognito) {
                IncognitoEmblem(tint = Color(0xFF9AA0A6), size = 56.dp)
                Text("No Incognito tabs", style = MaterialTheme.typography.titleMedium, color = fgColor)
            } else {
                Icon(Icons.Outlined.Tab, contentDescription = null, modifier = Modifier.size(48.dp))
                Text("No open tabs", style = MaterialTheme.typography.titleMedium)
            }
            Button(onClick = onNewTab) {
                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (isIncognito) "New Incognito tab" else "New tab")
            }
        }
    }
}

@Composable
private fun SwitcherSegment(
    selected: Boolean,
    isIncognitoSurface: Boolean,
    onClick: () -> Unit,
    content: @Composable (tint: Color) -> Unit,
) {
    val bg = when {
        selected && isIncognitoSurface -> Color(0xFF4A4D52)
        selected -> MaterialTheme.colorScheme.surface
        else -> Color.Transparent
    }
    val tint = when {
        selected && isIncognitoSurface -> Color.White
        selected -> MaterialTheme.colorScheme.primary
        isIncognitoSurface -> Color(0xFF9AA0A6)
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Box(
        modifier = Modifier
            .height(34.dp)
            .width(52.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(bg)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        content(tint)
    }
}

@Composable
private fun TabPreviewCard(
    tab: BrowserTab,
    group: TabGroup?,
    isActive: Boolean,
    isHoverTarget: Boolean,
    onClick: () -> Unit,
    onClose: () -> Unit,
    onToggleMute: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cardColor = if (tab.isIncognito) IncognitoCard else MaterialTheme.colorScheme.surfaceContainerLow
    val borderColor = when {
        isHoverTarget -> MaterialTheme.colorScheme.tertiary
        isActive -> MaterialTheme.colorScheme.primary
        group != null -> Color(group.colorArgb)
        tab.isIncognito -> Color(0xFF3C4043)
        else -> MaterialTheme.colorScheme.outlineVariant
    }
    val headerTextColor = if (tab.isIncognito) IncognitoOnSurface else MaterialTheme.colorScheme.onSurface

    Card(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(0.82f)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = cardColor),
        border = BorderStroke(if (isHoverTarget || isActive) 2.4.dp else 1.dp, borderColor),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Card Header Strip with Favicon, Pin, Volume/Mute indicator & Close button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(38.dp)
                    .padding(start = 10.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (tab.isPinned) {
                    Icon(
                        imageVector = Icons.Outlined.PushPin,
                        contentDescription = "Pinned",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(15.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                }
                if (tab.isIncognito) {
                    IncognitoEmblem(tint = headerTextColor, size = 16.dp)
                } else {
                    SiteAvatarBadge(
                        title = tab.title,
                        favicon = tab.favicon,
                        accentColor = group?.let { Color(it.colorArgb) } ?: MaterialTheme.colorScheme.primary,
                        size = 18.dp,
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = tab.title.ifBlank { "New tab" },
                    style = MaterialTheme.typography.labelLarge,
                    color = headerTextColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )

                if (tab.isPlayingAudio || tab.isMuted) {
                    IconButton(
                        onClick = onToggleMute,
                        modifier = Modifier.size(28.dp),
                    ) {
                        Icon(
                            imageVector = if (tab.isMuted) Icons.Outlined.VolumeOff else Icons.Outlined.VolumeUp,
                            contentDescription = if (tab.isMuted) "Muted" else "Playing audio",
                            tint = if (tab.isMuted) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }

                IconButton(
                    onClick = onClose,
                    modifier = Modifier.size(28.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Close tab",
                        tint = headerTextColor.copy(alpha = 0.78f),
                        modifier = Modifier.size(16.dp),
                    )
                }
            }

            if (isHoverTarget) {
                Box(
                    modifier = Modifier
                        .padding(horizontal = 10.dp, vertical = 2.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = "Drop to create tab group",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }

            // Tab Thumbnail Body
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 6.dp, vertical = 6.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (tab.isIncognito) Color(0xFF202124) else MaterialTheme.colorScheme.surface),
                contentAlignment = Alignment.Center,
            ) {
                if (tab.thumbnail != null && !tab.isNewTab) {
                    Image(
                        bitmap = tab.thumbnail.asImageBitmap(),
                        contentDescription = tab.title,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                    )
                } else if (tab.isIncognito) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        IncognitoEmblem(tint = Color(0xFF9AA0A6), size = 38.dp)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (tab.isNewTab) "Incognito" else TwUrlParser.extractHost(tab.url),
                            fontSize = 11.sp,
                            color = Color(0xFF9AA0A6),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(12.dp),
                    ) {
                        Text(
                            text = if (tab.isNewTab) "TW BROWSER" else TwUrlParser.extractHost(tab.url),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (tab.isNewTab) "New Tab" else tab.url,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}
