package com.tw.browser.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Android
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FolderZip
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.InsertDriveFile
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.VideoFile
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.tw.browser.R
import com.tw.browser.data.ActiveDownloadBanner
import com.tw.browser.engine.TwUrlParser
import com.tw.browser.ui.theme.TwWordBlue
import com.tw.browser.ui.theme.TwWordGreen
import com.tw.browser.ui.theme.TwWordRed
import com.tw.browser.ui.theme.TwWordYellow
import kotlinx.coroutines.delay

/**
 * TW's iconic rounded-square tab counter button (with ":D" Easter egg at 100+ tabs).
 */
@Composable
fun TwTabCountBadge(
    count: Int,
    contentColor: Color,
    modifier: Modifier = Modifier,
) {
    var bump by remember { mutableStateOf(false) }
    LaunchedEffect(count) {
        bump = true
        delay(160)
        bump = false
    }
    val scale by animateFloatAsState(
        targetValue = if (bump) 1.18f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "tabCountScale",
    )
    val label = if (count >= 100) ":D" else count.coerceAtLeast(1).toString()

    Box(
        modifier = modifier
            .scale(scale)
            .size(21.dp)
            .border(width = 1.8.dp, color = contentColor, shape = RoundedCornerShape(5.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = contentColor,
            fontSize = if (label.length >= 2) 10.sp else 11.5.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
    }
}

/**
 * Iconic TW Incognito Hat & Glasses emblem rendered cleanly with Compose Canvas.
 */
@Composable
fun IncognitoEmblem(
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        // Fedora hat crown
        val hatPath = Path().apply {
            moveTo(w * 0.22f, h * 0.44f)
            lineTo(w * 0.31f, h * 0.14f)
            lineTo(w * 0.50f, h * 0.21f)
            lineTo(w * 0.69f, h * 0.14f)
            lineTo(w * 0.78f, h * 0.44f)
            close()
        }
        drawPath(path = hatPath, color = tint)

        // Hat brim
        drawLine(
            color = tint,
            start = Offset(w * 0.08f, h * 0.49f),
            end = Offset(w * 0.92f, h * 0.49f),
            strokeWidth = h * 0.08f,
            cap = StrokeCap.Round,
        )

        // Left & right round glasses
        val lensRadius = w * 0.155f
        val lensY = h * 0.73f
        val leftX = w * 0.31f
        val rightX = w * 0.69f
        val strokeW = h * 0.075f

        drawCircle(
            color = tint,
            radius = lensRadius,
            center = Offset(leftX, lensY),
            style = Stroke(width = strokeW),
        )
        drawCircle(
            color = tint,
            radius = lensRadius,
            center = Offset(rightX, lensY),
            style = Stroke(width = strokeW),
        )
        // Glasses bridge
        drawLine(
            color = tint,
            start = Offset(leftX + lensRadius, lensY - h * 0.02f),
            end = Offset(rightX - lensRadius, lensY - h * 0.02f),
            strokeWidth = strokeW,
            cap = StrokeCap.Round,
        )
    }
}

@Composable
fun TwBrowserWordmark(
    modifier: Modifier = Modifier,
    showIcon: Boolean = true,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (showIcon) {
            Image(
                painter = painterResource(id = R.drawable.ic_tw_browser_logo),
                contentDescription = "TW BROWSER",
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape),
                contentScale = ContentScale.Crop,
            )
        }
        Text(
            text = buildAnnotatedString {
                withStyle(SpanStyle(color = TwWordBlue, fontWeight = FontWeight.Bold)) { append("T") }
                withStyle(SpanStyle(color = TwWordRed, fontWeight = FontWeight.Bold)) { append("W") }
                append(" ")
                withStyle(SpanStyle(color = TwWordYellow, fontWeight = FontWeight.SemiBold)) { append("B") }
                withStyle(SpanStyle(color = TwWordBlue, fontWeight = FontWeight.SemiBold)) { append("R") }
                withStyle(SpanStyle(color = TwWordGreen, fontWeight = FontWeight.SemiBold)) { append("O") }
                withStyle(SpanStyle(color = TwWordRed, fontWeight = FontWeight.SemiBold)) { append("W") }
                withStyle(SpanStyle(color = TwWordBlue, fontWeight = FontWeight.SemiBold)) { append("S") }
                withStyle(SpanStyle(color = TwWordYellow, fontWeight = FontWeight.SemiBold)) { append("E") }
                withStyle(SpanStyle(color = TwWordGreen, fontWeight = FontWeight.SemiBold)) { append("R") }
            },
            fontSize = 28.sp,
            letterSpacing = (-0.5).sp,
        )
    }
}

@Composable
fun SiteAvatarBadge(
    title: String,
    favicon: Bitmap?,
    accentColor: Color,
    size: Dp = 24.dp,
    modifier: Modifier = Modifier,
) {
    if (favicon != null) {
        Image(
            bitmap = favicon.asImageBitmap(),
            contentDescription = title,
            modifier = modifier
                .size(size)
                .clip(CircleShape),
            contentScale = ContentScale.Crop,
        )
    } else {
        val letter = title.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "W"
        Box(
            modifier = modifier
                .size(size)
                .clip(CircleShape)
                .background(accentColor.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = letter,
                color = accentColor,
                fontSize = (size.value * 0.48f).sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

fun extensionVisualMeta(extension: String): Pair<Color, ImageVector> {
    return when (extension.uppercase()) {
        "PNG", "JPG", "JPEG", "WEBP", "GIF", "SVG", "BMP", "AVIF", "IMG" -> Color(0xFF00897B) to Icons.Outlined.Image
        "PDF" -> Color(0xFFD93025) to Icons.Outlined.PictureAsPdf
        "APK" -> Color(0xFF188038) to Icons.Outlined.Android
        "ZIP", "RAR", "7Z", "TAR", "GZ" -> Color(0xFFE37400) to Icons.Outlined.FolderZip
        "MP4", "MKV", "WEBM", "MOV", "AVI" -> Color(0xFF9334E6) to Icons.Outlined.VideoFile
        "MP3", "WAV", "OGG", "FLAC", "M4A" -> Color(0xFFD01884) to Icons.Outlined.AudioFile
        "HTML", "HTM", "MHTML", "JSON", "JS", "CSS", "XML" -> Color(0xFF1A73E8) to Icons.Outlined.Code
        "DOC", "DOCX", "TXT", "CSV", "MD" -> Color(0xFF0B57D0) to Icons.Outlined.Description
        "LINK" -> Color(0xFF1A73E8) to Icons.Outlined.Link
        else -> Color(0xFF5F6368) to Icons.Outlined.InsertDriveFile
    }
}

/**
 * Displays either a live image thumbnail with extension pill overlay, or a crisp color-coded file extension icon badge.
 */
@Composable
fun FileExtensionThumbnailBadge(
    url: String,
    fileName: String,
    mimeType: String,
    size: Dp = 46.dp,
    modifier: Modifier = Modifier,
) {
    val ext = remember(url, fileName, mimeType) {
        TwUrlParser.extractFileExtension(url, fileName, mimeType)
    }
    val isImage = remember(url, fileName, mimeType) {
        TwUrlParser.isImageFile(url, fileName, mimeType)
    }
    val (accent, icon) = remember(ext) { extensionVisualMeta(ext) }

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
            .background(accent.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center,
    ) {
        if (isImage && (url.startsWith("http://") || url.startsWith("https://"))) {
            AsyncImage(
                model = url,
                contentDescription = fileName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Icon(
                imageVector = icon,
                contentDescription = ext,
                tint = accent,
                modifier = Modifier
                    .padding(bottom = 8.dp)
                    .size(size * 0.46f),
            )
        }

        // Crisp extension pill pinned to bottom
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(accent.copy(alpha = if (isImage) 0.85f else 0.92f))
                .padding(vertical = 1.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = ext.take(5),
                color = Color.White,
                fontSize = 8.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
        }
    }
}

/**
 * Authentic TW Android top-floating Download Message Banner (matches TW's "Downloading file... / Details" effect).
 */
@Composable
fun TwDownloadProgressBanner(
    banner: ActiveDownloadBanner?,
    onOpenUrl: (String) -> Unit,
    onOpenDownloads: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = banner != null,
        enter = slideInVertically(tween(240)) { -it } + fadeIn(tween(180)),
        exit = slideOutVertically(tween(200)) { -it } + fadeOut(tween(160)),
        modifier = modifier,
    ) {
        if (banner != null) {
            val animProgress by animateFloatAsState(
                targetValue = banner.progress.coerceIn(0f, 1f),
                animationSpec = tween(220),
                label = "dlBannerProgress",
            )
            val bounceTransition = rememberInfiniteTransition(label = "dlArrowBounce")
            val arrowOffsetY by bounceTransition.animateFloat(
                initialValue = -2.5f,
                targetValue = 2.5f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 520, easing = LinearEasing),
                    repeatMode = RepeatMode.Reverse,
                ),
                label = "dlArrowY",
            )
            val checkScale by animateFloatAsState(
                targetValue = if (banner.isCompleted) 1f else 0.7f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                label = "dlCheckScale",
            )

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                tonalElevation = 6.dp,
                shadowElevation = 8.dp,
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenDownloads() }
                            .padding(start = 16.dp, end = 12.dp, top = 14.dp, bottom = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // Left TW animated download arrow tray icon (morphs to check when done)
                        Box(
                            modifier = Modifier.size(34.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (!banner.isCompleted) {
                                Icon(
                                    imageVector = Icons.Outlined.Download,
                                    contentDescription = "Downloading",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .size(24.dp)
                                        .offset(y = arrowOffsetY.dp),
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.CheckCircle,
                                    contentDescription = "Downloaded",
                                    tint = Color(0xFF188038),
                                    modifier = Modifier
                                        .scale(checkScale)
                                        .size(24.dp),
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (banner.isCompleted) "File downloaded" else "Downloading file...",
                                style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp),
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (banner.isCompleted) {
                                    "${banner.fileName} (${banner.extension})"
                                } else {
                                    "See notification for download status"
                                },
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        TextButton(
                            onClick = {
                                if (banner.isCompleted) {
                                    onOpenUrl(banner.url)
                                    onDismiss()
                                } else {
                                    onOpenDownloads()
                                    onDismiss()
                                }
                            },
                        ) {
                            Text(
                                text = if (banner.isCompleted) "Open" else "Details",
                                style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.5.sp),
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }

                    if (!banner.isCompleted) {
                        LinearProgressIndicator(
                            progress = { animProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.5.dp),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                        )
                    }
                }
            }
        }
    }
}
