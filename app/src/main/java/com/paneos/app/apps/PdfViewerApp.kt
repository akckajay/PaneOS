package com.paneos.app.apps

import android.content.Context
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.paneos.app.theme.PaneIcon
import com.paneos.app.theme.PaneIconView
import com.paneos.app.theme.PaneTheme
import com.paneos.app.theme.PaneTokens
import com.paneos.app.theme.components.PaneButtonVariant
import com.paneos.app.theme.components.PaneTextBox
import com.paneos.app.theme.components.PaneTextButton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.min

private val PdfAccent = Color(0xFFC42B1C)

private val NightInvertMatrix = ColorMatrix(
    floatArrayOf(
        -1f, 0f, 0f, 0f, 255f,
        0f, -1f, 0f, 0f, 255f,
        0f, 0f, -1f, 0f, 255f,
        0f, 0f, 0f, 1f, 0f
    )
)

private class PdfSession(
    val pfd: ParcelFileDescriptor,
    val renderer: PdfRenderer,
    val mutex: Mutex = Mutex(),
    val pageCount: Int = renderer.pageCount,
    @Volatile var closed: Boolean = false
) {
    suspend fun renderPage(index: Int, maxDim: Int): ImageBitmap? = mutex.withLock {
        if (closed || index !in 0 until pageCount) return@withLock null
        runCatching {
            renderer.openPage(index).use { page ->
                val rawW = max(1, page.width)
                val rawH = max(1, page.height)
                val scale = min(maxDim.toFloat() / max(rawW, rawH), 2.5f)
                val targetW = max(1, (rawW * scale).toInt())
                val targetH = max(1, (rawH * scale).toInt())
                val bmp = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
                bmp.eraseColor(android.graphics.Color.WHITE)
                page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                bmp.asImageBitmap()
            }
        }.getOrNull()
    }

    suspend fun getAspectRatio(index: Int): Float = mutex.withLock {
        if (closed || index !in 0 until pageCount) return@withLock (1f / 1.414f)
        runCatching {
            renderer.openPage(index).use { page ->
                if (page.height > 0) page.width.toFloat() / page.height.toFloat() else (1f / 1.414f)
            }
        }.getOrDefault(1f / 1.414f)
    }

    fun closeSafely() {
        closed = true
        runCatching { renderer.close() }
        runCatching { pfd.close() }
    }
}

/** Dedicated desktop-style PDF Viewer powered by Android's built-in PdfRenderer. */
class PdfViewerApp(
    private val pdfUriProvider: () -> Uri?,
    private val onPickPdf: () -> Unit = {},
    private val onSwitchToSlides: () -> Unit = {}
) : PaneApp {
    override val id = "pdf_viewer"
    override val title = "PDF Viewer"
    override val icon: @Composable () -> Unit = { PaneIconView(PaneIcon.Docs, size = 20.dp) }
    override val defaultSize = DpSize(880.dp, 510.dp)
    override val minimumSize = DpSize(480.dp, 320.dp)

    override val content: @Composable (String) -> Unit = {
        val uri = pdfUriProvider()
        val context = LocalContext.current
        val colors = PaneTheme.colors
        val pdfPrefs = remember { context.getSharedPreferences("paneos_pdf_prefs", Context.MODE_PRIVATE) }

        var session by remember(uri) { mutableStateOf<PdfSession?>(null) }
        var loading by remember(uri) { mutableStateOf(false) }
        var errorMsg by remember(uri) { mutableStateOf<String?>(null) }
        var pageIndex by remember(uri) { mutableIntStateOf(0) }
        var pageJumpText by remember(uri) { mutableStateOf("1") }
        var pageBitmap by remember(uri) { mutableStateOf<ImageBitmap?>(null) }
        var defaultAspect by remember(uri) { mutableFloatStateOf(1f / 1.414f) }

        var zoom by remember { mutableFloatStateOf(1f) }
        var rotationDeg by remember { mutableFloatStateOf(0f) }
        var nightMode by remember { mutableStateOf(false) }
        var showThumbnails by remember { mutableStateOf(true) }
        var continuousMode by remember { mutableStateOf(false) }
        var cleanView by remember { mutableStateOf(false) }

        val thumbCache = remember(uri) { LruCache<Int, ImageBitmap>(40) }
        val thumbListState = rememberLazyListState()
        val continuousListState = rememberLazyListState()

        val colorFilter = if (nightMode) ColorFilter.colorMatrix(NightInvertMatrix) else null
        val pageCount = session?.pageCount ?: 0

        // Open PDF off the main thread
        LaunchedEffect(uri) {
            session?.closeSafely()
            session = null
            pageBitmap = null
            if (uri == null) return@LaunchedEffect
            loading = true
            errorMsg = null
            val opened = withContext(Dispatchers.IO) {
                runCatching {
                    val pfd = context.contentResolver.openFileDescriptor(uri, "r")
                        ?: error("Unable to open file descriptor")
                    val renderer = PdfRenderer(pfd)
                    PdfSession(pfd, renderer)
                }
            }
            opened.onSuccess { s ->
                val savedPage = pdfPrefs.getInt("last_page_${uri.toString().hashCode()}", 0)
                    .coerceIn(0, max(0, s.pageCount - 1))
                defaultAspect = withContext(Dispatchers.IO) { s.getAspectRatio(savedPage) }
                pageIndex = savedPage
                pageJumpText = (savedPage + 1).toString()
                session = s
            }.onFailure { err ->
                errorMsg = "Unable to open PDF: ${err.message ?: "Corrupted or permission denied"}"
            }
            loading = false
        }

        DisposableEffect(session) {
            val active = session
            onDispose { active?.closeSafely() }
        }

        // Persist last read page per PDF
        LaunchedEffect(uri, pageIndex, pageCount) {
            if (uri != null && pageCount > 0) {
                pdfPrefs.edit().putInt("last_page_${uri.toString().hashCode()}", pageIndex).apply()
                pageJumpText = (pageIndex + 1).toString()
                if (showThumbnails && pageIndex in 0 until pageCount) {
                    thumbListState.animateScrollToItem(pageIndex)
                }
            }
        }

        // Render active page in single-page mode
        LaunchedEffect(session, pageIndex, continuousMode) {
            val active = session ?: return@LaunchedEffect
            if (continuousMode || pageIndex !in 0 until active.pageCount) return@LaunchedEffect
            val bmp = withContext(Dispatchers.IO) { active.renderPage(pageIndex, maxDim = 1800) }
            if (bmp != null) pageBitmap = bmp
        }

        // Keep pageIndex synced while scrolling in continuous mode
        LaunchedEffect(continuousMode, continuousListState.firstVisibleItemIndex) {
            if (continuousMode && pageCount > 0) {
                val visible = continuousListState.firstVisibleItemIndex.coerceIn(0, pageCount - 1)
                if (visible != pageIndex) pageIndex = visible
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.windowBackground)
        ) {
            // Top Toolbar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.cardBackground)
                    .border(1.dp, colors.borderSubtle)
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (!cleanView) {
                    Box(
                        modifier = Modifier
                            .clip(PaneTokens.Shapes.button)
                            .background(PdfAccent)
                            .padding(horizontal = 7.dp, vertical = 3.dp)
                    ) {
                        Text("PDF", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                    PaneTextButton(
                        if (showThumbnails) "Hide Pages" else "Pages",
                        enabled = pageCount > 0,
                        onClick = { showThumbnails = !showThumbnails }
                    )
                }

                PaneTextButton("◀", enabled = pageIndex > 0, onClick = {
                    if (pageIndex > 0) pageIndex--
                })
                Box(modifier = Modifier.width(46.dp)) {
                    PaneTextBox(
                        value = pageJumpText,
                        onValueChange = { pageJumpText = it.filter(Char::isDigit).take(4) },
                        placeholder = "1",
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                PaneTextButton("Go", enabled = pageCount > 0, onClick = {
                    val target = pageJumpText.toIntOrNull()
                    if (target != null) {
                        pageIndex = (target - 1).coerceIn(0, max(0, pageCount - 1))
                    }
                })
                Text(
                    if (pageCount > 0) "/ $pageCount" else "/ 0",
                    style = PaneTheme.typography.caption,
                    color = colors.textSecondary
                )
                PaneTextButton("▶", enabled = pageIndex + 1 < pageCount, onClick = {
                    if (pageIndex + 1 < pageCount) pageIndex++
                })

                Spacer(Modifier.weight(1f))

                if (!cleanView && pageCount > 0) {
                    PaneTextButton(
                        if (continuousMode) "Single" else "Scroll",
                        onClick = { continuousMode = !continuousMode }
                    )
                }
                PaneTextButton("−", onClick = { zoom = (zoom - 0.2f).coerceAtLeast(0.6f) })
                PaneTextButton("${(zoom * 100).toInt()}%", onClick = { zoom = 1f })
                PaneTextButton("+", onClick = { zoom = (zoom + 0.2f).coerceAtMost(2.5f) })
                if (!cleanView) {
                    PaneTextButton("↻", onClick = { rotationDeg = (rotationDeg + 90f) % 360f })
                    PaneTextButton(
                        if (nightMode) "Light" else "Night",
                        variant = if (nightMode) PaneButtonVariant.Accent else PaneButtonVariant.Standard,
                        onClick = { nightMode = !nightMode }
                    )
                }
                PaneTextButton(if (cleanView) "Toolbar" else "Clean", onClick = { cleanView = !cleanView })
                if (!cleanView) {
                    PaneTextButton("PPTX", onClick = onSwitchToSlides)
                    PaneTextButton("Open", variant = PaneButtonVariant.Accent, onClick = onPickPdf)
                }
            }

            // Main Area: Thumbnail Rail + Page Viewport
            Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                if (!cleanView && showThumbnails && session != null && pageCount > 0) {
                    val activeSession = session!!
                    LazyColumn(
                        state = thumbListState,
                        contentPadding = PaddingValues(6.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .width(120.dp)
                            .fillMaxHeight()
                            .background(colors.cardSecondary)
                            .border(1.dp, colors.borderSubtle)
                    ) {
                        itemsIndexed((0 until pageCount).toList()) { idx, _ ->
                            val selected = idx == pageIndex
                            var thumb by remember(uri, idx) { mutableStateOf(thumbCache.get(idx)) }
                            LaunchedEffect(activeSession, idx) {
                                if (thumb == null) {
                                    val rendered = withContext(Dispatchers.IO) { activeSession.renderPage(idx, maxDim = 220) }
                                    if (rendered != null) {
                                        thumbCache.put(idx, rendered)
                                        thumb = rendered
                                    }
                                }
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { pageIndex = idx },
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(defaultAspect.coerceIn(0.55f, 1.8f))
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(if (nightMode) Color(0xFF1A1D24) else Color.White)
                                        .border(
                                            width = if (selected) 2.dp else 1.dp,
                                            color = if (selected) PdfAccent else colors.borderSubtle,
                                            shape = RoundedCornerShape(3.dp)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (thumb != null) {
                                        Image(
                                            bitmap = thumb!!,
                                            contentDescription = "Thumbnail page ${idx + 1}",
                                            contentScale = ContentScale.Fit,
                                            colorFilter = colorFilter,
                                            modifier = Modifier.fillMaxSize().padding(2.dp)
                                        )
                                    } else {
                                        Text("${idx + 1}", fontSize = 11.sp, color = colors.textSecondary)
                                    }
                                }
                                Text(
                                    "${idx + 1}",
                                    fontSize = 10.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (selected) PdfAccent else colors.textSecondary
                                )
                            }
                        }
                    }
                }

                // Viewport
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(
                            when {
                                cleanView || nightMode -> Color(0xFF101318)
                                PaneTheme.isDark -> Color(0xFF1D2026)
                                else -> Color(0xFFE5E7EB)
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        loading -> Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(color = PdfAccent, modifier = Modifier.size(30.dp), strokeWidth = 3.dp)
                            Text("Opening PDF document…", style = PaneTheme.typography.body, color = colors.textSecondary)
                        }

                        errorMsg != null -> Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(20.dp)
                        ) {
                            Text(errorMsg!!, color = colors.danger, style = PaneTheme.typography.body, textAlign = TextAlign.Center)
                            PaneTextButton("Open Another PDF", variant = PaneButtonVariant.Accent, onClick = onPickPdf)
                        }

                        uri == null || session == null -> Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(24.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(PdfAccent.copy(alpha = 0.14f))
                                    .border(1.dp, PdfAccent.copy(alpha = 0.45f), RoundedCornerShape(10.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("PDF", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = PdfAccent)
                            }
                            Text("Dedicated PDF Reader", style = PaneTheme.typography.title)
                            Text(
                                "Fast native rendering with page thumbnails, continuous scrolling, page jump, zoom, rotate, night mode, and last-page memory.",
                                style = PaneTheme.typography.body,
                                color = colors.textSecondary,
                                textAlign = TextAlign.Center
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                PaneTextButton("Open Phone PDF", variant = PaneButtonVariant.Accent, onClick = onPickPdf)
                                PaneTextButton("Open PPTX Viewer", onClick = onSwitchToSlides)
                            }
                        }

                        continuousMode -> {
                            val activeSession = session!!
                            LazyColumn(
                                state = continuousListState,
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                itemsIndexed((0 until pageCount).toList()) { idx, _ ->
                                    var bmp by remember(uri, idx) { mutableStateOf<ImageBitmap?>(null) }
                                    LaunchedEffect(activeSession, idx) {
                                        bmp = withContext(Dispatchers.IO) { activeSession.renderPage(idx, maxDim = 1500) }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth((0.88f * zoom.coerceAtMost(1.25f)).coerceAtMost(1f))
                                            .aspectRatio(defaultAspect.coerceIn(0.55f, 1.8f))
                                            .shadow(6.dp, RoundedCornerShape(2.dp))
                                            .background(if (nightMode) Color(0xFF14171D) else Color.White)
                                            .graphicsLayer { rotationZ = rotationDeg },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (bmp != null) {
                                            Image(
                                                bitmap = bmp!!,
                                                contentDescription = "PDF page ${idx + 1}",
                                                contentScale = ContentScale.Fit,
                                                colorFilter = colorFilter,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            Text("Loading page ${idx + 1}…", style = PaneTheme.typography.caption, color = colors.textSecondary)
                                        }
                                        Text(
                                            "${idx + 1}",
                                            fontSize = 10.sp,
                                            color = Color.White,
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .padding(6.dp)
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(Color(0x99000000))
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }

                        pageBitmap != null -> Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .horizontalScroll(rememberScrollState())
                                .padding(14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                bitmap = pageBitmap!!,
                                contentDescription = "PDF page ${pageIndex + 1}",
                                contentScale = ContentScale.Fit,
                                colorFilter = colorFilter,
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .shadow(8.dp, RoundedCornerShape(2.dp))
                                    .background(if (nightMode) Color(0xFF14171D) else Color.White)
                                    .graphicsLayer {
                                        scaleX = zoom
                                        scaleY = zoom
                                        rotationZ = rotationDeg
                                    }
                            )
                        }

                        else -> Text("Rendering page ${pageIndex + 1}…", style = PaneTheme.typography.body, color = colors.textSecondary)
                    }
                }
            }

            // Bottom Status Bar
            if (!cleanView) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.cardBackground)
                        .border(1.dp, colors.borderSubtle)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = uri?.lastPathSegment?.substringAfterLast('/') ?: "No document open",
                        style = PaneTheme.typography.caption,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            if (pageCount > 0) "Page ${pageIndex + 1} of $pageCount" else "Ready",
                            style = PaneTheme.typography.caption,
                            color = colors.textPrimary
                        )
                        Text(
                            if (continuousMode) "Continuous" else "Single Page",
                            style = PaneTheme.typography.caption,
                            color = PdfAccent
                        )
                        if (nightMode) {
                            Text("Night Mode", style = PaneTheme.typography.caption, color = colors.accent)
                        }
                    }
                }
            }
        }
    }
}
