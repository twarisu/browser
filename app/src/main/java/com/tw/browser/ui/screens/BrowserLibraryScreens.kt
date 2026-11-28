package com.tw.browser.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.net.Uri
import android.widget.MediaController
import android.widget.VideoView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Tab
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import coil3.compose.AsyncImage
import com.tw.browser.data.BookmarkItem
import com.tw.browser.data.BrowserSettings
import com.tw.browser.data.DownloadItem
import com.tw.browser.data.HistoryItem
import com.tw.browser.engine.TwUrlParser
import com.tw.browser.ui.components.FileExtensionThumbnailBadge
import com.tw.browser.ui.components.SiteAvatarBadge
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    history: List<HistoryItem>,
    onOpenUrl: (String) -> Unit,
    onDeleteItem: (String) -> Unit,
    onDeleteBrowsingData: () -> Unit,
    onBack: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(history, query) {
        if (query.isBlank()) history else history.filter {
            it.title.contains(query, true) || it.url.contains(query, true)
        }
    }
    val dateFormat = remember { SimpleDateFormat("MMM d, yyyy • h:mm a", Locale.getDefault()) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("History") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    TextButton(onClick = onDeleteBrowsingData) {
                        Text("Clear data")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search history") },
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
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            )

            if (filtered.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Outlined.History, contentDescription = null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("No browsing history yet", style = MaterialTheme.typography.titleMedium)
                        Text("Pages you visit in standard tabs will appear here", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            } else {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(filtered, key = { it.id }) { item ->
                        ListItem(
                            headlineContent = { Text(item.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            supportingContent = {
                                Column {
                                    Text(item.url, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall)
                                    Text(dateFormat.format(Date(item.visitedAt)), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            },
                            leadingContent = {
                                SiteAvatarBadge(item.title, null, MaterialTheme.colorScheme.primary, size = 34.dp)
                            },
                            trailingContent = {
                                IconButton(onClick = { onDeleteItem(item.id) }) {
                                    Icon(Icons.Outlined.Close, contentDescription = "Remove")
                                }
                            },
                            modifier = Modifier.clickable { onOpenUrl(item.url) },
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookmarksScreen(
    bookmarks: List<BookmarkItem>,
    onOpenUrl: (String) -> Unit,
    onAddBookmark: (title: String, url: String) -> Unit,
    onDeleteBookmark: (String) -> Unit,
    onBack: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var showAddDialog by remember { mutableStateOf(false) }

    val filtered = remember(bookmarks, query) {
        if (query.isBlank()) bookmarks else bookmarks.filter {
            it.title.contains(query, true) || it.url.contains(query, true)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Bookmarks") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddDialog = true }) {
                Icon(Icons.Outlined.Add, contentDescription = "Add bookmark")
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search bookmarks") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            )

            if (filtered.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Outlined.BookmarkBorder, contentDescription = null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("No bookmarks found", style = MaterialTheme.typography.titleMedium)
                    }
                }
            } else {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(filtered, key = { it.id }) { bm ->
                        ListItem(
                            headlineContent = { Text(bm.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            supportingContent = { Text(bm.url, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            leadingContent = {
                                SiteAvatarBadge(bm.title, null, MaterialTheme.colorScheme.primary, size = 34.dp)
                            },
                            trailingContent = {
                                IconButton(onClick = { onDeleteBookmark(bm.id) }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete bookmark")
                                }
                            },
                            modifier = Modifier.clickable { onOpenUrl(bm.url) },
                        )
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var title by remember { mutableStateOf("") }
        var url by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Add bookmark") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true)
                    OutlinedTextField(value = url, onValueChange = { url = it }, label = { Text("URL") }, placeholder = { Text("https://...") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (url.isNotBlank()) {
                            onAddBookmark(title, url)
                            showAddDialog = false
                        }
                    },
                    enabled = url.isNotBlank(),
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text("Cancel") } },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DownloadsScreen(
    downloads: List<DownloadItem>,
    onOpenUrl: (String) -> Unit,
    onShareUrl: (title: String, url: String) -> Unit,
    onCopyUrl: (String) -> Unit,
    onDeleteItem: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    var filter by remember { mutableStateOf("All") }
    var searchQuery by remember { mutableStateOf("") }

    // Built-in OFFLINE Media Previewers (Image, Video, Audio — ZERO internet required!)
    var previewImageItem by remember { mutableStateOf<DownloadItem?>(null) }
    var previewVideoItem by remember { mutableStateOf<DownloadItem?>(null) }
    var previewAudioItem by remember { mutableStateOf<DownloadItem?>(null) }

    val dateFormat = remember { SimpleDateFormat("MMM d • h:mm a", Locale.getDefault()) }

    val filtered = remember(downloads, filter, searchQuery) {
        downloads.filter { dl ->
            val ext = TwUrlParser.extractFileExtension(dl.url, dl.fileName, dl.mimeType)
            val isImg = TwUrlParser.isImageFile(dl.url, dl.fileName, dl.mimeType)
            val matchesFilter = when (filter) {
                "Images" -> isImg
                "Videos" -> isVideoExt(ext, dl.mimeType)
                "Audio" -> isAudioExt(ext, dl.mimeType)
                "Pages" -> dl.status.contains("offline", true) || ext in listOf("MHT", "MHTML", "HTML", "HTM")
                "Documents" -> ext in listOf("PDF", "DOC", "DOCX", "TXT", "CSV", "MD", "JSON")
                "APKs & Files" -> ext in listOf("APK", "ZIP", "RAR", "7Z", "TAR", "GZ", "FILE")
                else -> true
            }
            val matchesQuery = searchQuery.isBlank() ||
                dl.fileName.contains(searchQuery, ignoreCase = true) ||
                dl.url.contains(searchQuery, ignoreCase = true) ||
                ext.contains(searchQuery, ignoreCase = true)
            matchesFilter && matchesQuery
        }
    }

    val totalBytes = remember(downloads) { downloads.sumOf { it.sizeBytes.coerceAtLeast(0L) } }

    fun handleOpenDownload(dl: DownloadItem) {
        val ext = TwUrlParser.extractFileExtension(dl.url, dl.fileName, dl.mimeType)
        val localFile = dl.localPath.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.exists() }
        val isImg = TwUrlParser.isImageFile(dl.url, dl.fileName, dl.mimeType)
        val isVid = isVideoExt(ext, dl.mimeType)
        val isAud = isAudioExt(ext, dl.mimeType)
        val isPage = ext in listOf("MHT", "MHTML", "HTML", "HTM")

        when {
            isImg -> previewImageItem = dl
            isVid -> previewVideoItem = dl
            isAud -> previewAudioItem = dl
            isPage && localFile != null -> onOpenUrl("file://${localFile.absolutePath}")
            localFile != null -> {
                runCatching {
                    val uri = FileProvider.getUriForFile(context, "com.tw.browser.fileprovider", localFile)
                    val intent = Intent(Intent.ACTION_VIEW).apply {
                        setDataAndType(uri, dl.mimeType.ifBlank { "*/*" })
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(Intent.createChooser(intent, "Open ${dl.fileName}"))
                }.onFailure {
                    onShowMessage("Saved offline at ${localFile.name} (no viewer app found)")
                }
            }
            else -> onOpenUrl(dl.url)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Downloads") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search downloads (video, song, image, pdf...)") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Outlined.Close, contentDescription = "Clear")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
            )

            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val categories = listOf("All", "Images", "Videos", "Audio", "Pages", "Documents", "APKs & Files")
                items(categories) { tab ->
                    FilterChip(
                        selected = filter == tab,
                        onClick = { filter = tab },
                        label = { Text(tab) },
                    )
                }
            }

            if (downloads.isNotEmpty()) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "${downloads.size} file${if (downloads.size == 1) "" else "s"} • Offline ready",
                            style = MaterialTheme.typography.labelLarge,
                        )
                        Text(
                            text = if (totalBytes > 0L) formatFileSize(totalBytes) else "Local storage",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(52.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = if (downloads.isEmpty()) "No downloads yet" else "No matching downloads",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = "Downloaded images, videos, songs & pages open offline here",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(filtered, key = { it.id }) { dl ->
                        val ext = TwUrlParser.extractFileExtension(dl.url, dl.fileName, dl.mimeType)
                        val localFile = remember(dl.localPath) {
                            dl.localPath.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.exists() }
                        }
                        val isOfflineReady = localFile != null
                        val sizeText = if (dl.sizeBytes > 0L) formatFileSize(dl.sizeBytes) else dl.status

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { handleOpenDownload(dl) },
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                OfflineDownloadThumbnail(
                                    item = dl,
                                    localFile = localFile,
                                    extension = ext,
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = dl.fileName,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "$sizeText • ${if (isOfflineReady) "Offline" else dl.status} • ${dateFormat.format(Date(dl.downloadedAt))}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isOfflineReady) Color(0xFF188038) else MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = TwUrlParser.extractHost(dl.url).ifBlank { dl.url },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                IconButton(onClick = { onShareUrl(dl.fileName, dl.url) }, modifier = Modifier.size(34.dp)) {
                                    Icon(Icons.Outlined.Share, contentDescription = "Share", modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { onDeleteItem(dl.id) }, modifier = Modifier.size(34.dp)) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // 1. In-App Offline Image Viewer
    previewImageItem?.let { item ->
        val localFile = item.localPath.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.exists() }
        Dialog(
            onDismissRequest = { previewImageItem = null },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black),
            ) {
                AsyncImage(
                    model = localFile ?: item.url,
                    contentDescription = item.fileName,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .background(Color.Black.copy(alpha = 0.55f))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = { previewImageItem = null }) {
                        Icon(Icons.Outlined.Close, contentDescription = "Close", tint = Color.White)
                    }
                    Text(
                        text = item.fileName,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }

    // 2. In-App Offline Video Player (VideoView + MediaController, plays directly from local file!)
    previewVideoItem?.let { item ->
        val localFile = item.localPath.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.exists() }
        val videoUri = remember(item) {
            if (localFile != null) Uri.fromFile(localFile) else Uri.parse(item.url)
        }
        Dialog(
            onDismissRequest = { previewVideoItem = null },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black),
            ) {
                AndroidView(
                    modifier = Modifier.fillMaxSize().align(Alignment.Center),
                    factory = { ctx ->
                        VideoView(ctx).apply {
                            val mc = MediaController(ctx)
                            mc.setAnchorView(this)
                            setMediaController(mc)
                            setVideoURI(videoUri)
                            setOnPreparedListener { mp ->
                                mp.isLooping = false
                                start()
                            }
                            setOnErrorListener { _, _, _ ->
                                onShowMessage("Unable to play video format")
                                true
                            }
                        }
                    },
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .background(Color.Black.copy(alpha = 0.55f))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = { previewVideoItem = null }) {
                        Icon(Icons.Outlined.Close, contentDescription = "Close video", tint = Color.White)
                    }
                    Text(
                        text = item.fileName + if (localFile != null) " (Offline)" else "",
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }

    // 3. In-App Offline Audio / Song Player (MediaPlayer with live SeekBar, plays directly from local file!)
    previewAudioItem?.let { item ->
        OfflineAudioPlayerDialog(
            item = item,
            onDismiss = { previewAudioItem = null },
            onError = { onShowMessage(it) },
        )
    }
}

@Composable
private fun OfflineDownloadThumbnail(
    item: DownloadItem,
    localFile: File?,
    extension: String,
) {
    val isImg = TwUrlParser.isImageFile(item.url, item.fileName, item.mimeType)
    val isVid = isVideoExt(extension, item.mimeType)

    if (isImg && localFile != null) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
        ) {
            AsyncImage(
                model = localFile,
                contentDescription = item.fileName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(Color(0xCC00897B))
                    .padding(vertical = 1.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(extension.take(4), color = Color.White, fontSize = 8.5.sp, fontWeight = FontWeight.Bold)
            }
        }
    } else if (isVid) {
        val frameBitmap by produceState<Bitmap?>(initialValue = null, localFile?.absolutePath) {
            value = withContext(Dispatchers.IO) {
                if (localFile == null || !localFile.exists()) return@withContext null
                runCatching {
                    val retriever = MediaMetadataRetriever()
                    retriever.setDataSource(localFile.absolutePath)
                    val frame = retriever.getFrameAtTime(1_000_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    retriever.release()
                    frame
                }.getOrNull()
            }
        }
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF2B1B3D)),
            contentAlignment = Alignment.Center,
        ) {
            if (frameBitmap != null) {
                Image(
                    bitmap = frameBitmap!!.asImageBitmap(),
                    contentDescription = item.fileName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.65f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Outlined.PlayArrow, contentDescription = "Play video", tint = Color.White, modifier = Modifier.size(18.dp))
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(Color(0xCC9334E6))
                    .padding(vertical = 1.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(extension.take(4), color = Color.White, fontSize = 8.5.sp, fontWeight = FontWeight.Bold)
            }
        }
    } else {
        FileExtensionThumbnailBadge(
            url = item.url,
            fileName = item.fileName,
            mimeType = item.mimeType,
            size = 56.dp,
        )
    }
}

@Composable
private fun OfflineAudioPlayerDialog(
    item: DownloadItem,
    onDismiss: () -> Unit,
    onError: (String) -> Unit,
) {
    val context = LocalContext.current
    val localFile = remember(item.localPath) {
        item.localPath.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.exists() }
    }
    var isPlaying by remember { mutableStateOf(false) }
    var durationMs by remember { mutableIntStateOf(1) }
    var positionMs by remember { mutableIntStateOf(0) }
    var mediaPlayer by remember { mutableStateOf<MediaPlayer?>(null) }

    DisposableEffect(item) {
        val mp = MediaPlayer()
        runCatching {
            if (localFile != null) {
                mp.setDataSource(localFile.absolutePath)
            } else {
                mp.setDataSource(context, Uri.parse(item.url))
            }
            mp.setOnPreparedListener {
                durationMs = it.duration.coerceAtLeast(1)
                it.start()
                isPlaying = true
            }
            mp.setOnCompletionListener {
                isPlaying = false
                positionMs = 0
            }
            mp.prepareAsync()
            mediaPlayer = mp
        }.onFailure {
            onError("Unable to play audio file")
        }
        onDispose {
            runCatching {
                if (mp.isPlaying) mp.stop()
                mp.release()
            }
        }
    }

    LaunchedEffect(isPlaying, mediaPlayer) {
        while (isPlaying) {
            mediaPlayer?.let { mp ->
                runCatching { positionMs = mp.currentPosition }
            }
            delay(300L)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Outlined.AudioFile, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(item.fileName, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (localFile != null) "Playing locally (Offline)" else "Streaming audio",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFF188038),
                )
                Slider(
                    value = positionMs.toFloat().coerceIn(0f, durationMs.toFloat()),
                    onValueChange = { pos ->
                        positionMs = pos.toInt()
                        runCatching { mediaPlayer?.seekTo(positionMs) }
                    },
                    valueRange = 0f..durationMs.toFloat(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(formatDurationMs(positionMs), style = MaterialTheme.typography.labelSmall)
                    Text(formatDurationMs(durationMs), style = MaterialTheme.typography.labelSmall)
                }
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Button(
                        onClick = {
                            mediaPlayer?.let { mp ->
                                runCatching {
                                    if (mp.isPlaying) {
                                        mp.pause()
                                        isPlaying = false
                                    } else {
                                        mp.start()
                                        isPlaying = true
                                    }
                                }
                            }
                        },
                    ) {
                        Icon(if (isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isPlaying) "Pause" else "Play")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
    )
}

private fun isVideoExt(ext: String, mime: String): Boolean =
    mime.startsWith("video/", ignoreCase = true) || ext.uppercase() in listOf("MP4", "MKV", "WEBM", "MOV", "AVI", "3GP", "M4V")

private fun isAudioExt(ext: String, mime: String): Boolean =
    mime.startsWith("audio/", ignoreCase = true) || ext.uppercase() in listOf("MP3", "WAV", "OGG", "M4A", "FLAC", "AAC", "OPUS")

private fun formatDurationMs(ms: Int): String {
    val totalSec = (ms / 1000).coerceAtLeast(0)
    val min = totalSec / 60
    val sec = totalSec % 60
    return String.format(Locale.US, "%d:%02d", min, sec)
}

private fun formatFileSize(bytes: Long): String {
    return when {
        bytes < 1024L -> "$bytes B"
        bytes < 1024L * 1024L -> String.format(Locale.US, "%.1f KB", bytes / 1024.0)
        bytes < 1024L * 1024L * 1024L -> String.format(Locale.US, "%.2f MB", bytes / (1024.0 * 1024.0))
        else -> String.format(Locale.US, "%.2f GB", bytes / (1024.0 * 1024.0 * 1024.0))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecentTabsScreen(
    recentClosed: List<HistoryItem>,
    onOpenUrl: (String) -> Unit,
    onOpenHistory: () -> Unit,
    onBack: () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Recent tabs") },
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
        ) {
            item {
                Text(
                    text = "Recently closed",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                )
            }
            if (recentClosed.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Outlined.Tab, contentDescription = null, modifier = Modifier.size(40.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("No recently closed tabs", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            } else {
                items(recentClosed, key = { it.id }) { item ->
                    ListItem(
                        headlineContent = { Text(item.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        supportingContent = { Text(item.url, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        leadingContent = { SiteAvatarBadge(item.title, null, MaterialTheme.colorScheme.primary, size = 30.dp) },
                        modifier = Modifier.clickable { onOpenUrl(item.url) },
                    )
                }
            }
            item {
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                ListItem(
                    headlineContent = { Text("Show full history") },
                    leadingContent = { Icon(Icons.Outlined.History, contentDescription = null) },
                    modifier = Modifier.clickable(onClick = onOpenHistory),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FlagsScreen(
    settings: BrowserSettings,
    onUpdateSettings: ((BrowserSettings) -> BrowserSettings) -> Unit,
    onBack: () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("tw://flags — Experiments") },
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
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        ) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
                        Icon(Icons.Outlined.Science, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("TW BROWSER Experimental Features", fontWeight = FontWeight.SemiBold)
                            Text(
                                "Available UI and WebView flags take effect immediately. Low-level C++ Blink/V8 flags require a custom from-source TW Engine build and are marked unavailable below.",
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }
            }

            item {
                FlagToggleCard(
                    name = "#bottom-omnibox-toolbar",
                    title = "Bottom Address Bar",
                    description = "Move the TW-style Omnibox toolbar to the bottom of the screen for one-handed reach.",
                    checked = settings.addressBarAtBottom,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(addressBarAtBottom = v) } },
                )
            }
            item {
                FlagToggleCard(
                    name = "#enable-force-dark-web-contents",
                    title = "Auto Dark Mode for Web Contents",
                    description = "Apply TW Web Engine Algorithmic Darkening to render light websites in dark mode.",
                    checked = settings.forceDarkWebPages,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(forceDarkWebPages = v) } },
                )
            }
            item {
                FlagToggleCard(
                    name = "#toolbar-horizontal-tab-swipe",
                    title = "Toolbar Swipe Tab Switching",
                    description = "Swipe horizontally across the Omnibox toolbar to switch between open tabs.",
                    checked = settings.toolbarSwipeEnabled,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(toolbarSwipeEnabled = v) } },
                )
            }
            item {
                FlagToggleCard(
                    name = "#https-first-mode-v2",
                    title = "HTTPS-First Navigation Upgrade",
                    description = "Automatically upgrade typed domains and HTTP links to HTTPS.",
                    checked = settings.httpsFirstEnabled,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(httpsFirstEnabled = v) } },
                )
            }
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
                        Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("#enable-unsafe-webgpu / #skia-graphite / #v8-maglev", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("Not Configurable (Requires Custom Native C++ Engine Build)", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "Android System WebView does not allow apps to inject arbitrary C++ command-line switches into Blink or V8.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FlagToggleCard(
    name: String,
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(name, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.height(2.dp))
                Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(modifier = Modifier.width(12.dp))
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}
