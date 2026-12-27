package com.paneos.app.apps

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.util.Xml
import android.widget.MediaController
import android.widget.VideoView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.paneos.app.R
import com.paneos.app.theme.PaneIcon
import com.paneos.app.theme.PaneIconView
import com.paneos.app.theme.PaneTheme
import com.paneos.app.theme.PaneTokens
import com.paneos.app.theme.components.PaneButtonVariant
import com.paneos.app.theme.components.PaneTextButton
import com.paneos.app.theme.components.PaneToggle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import java.io.ByteArrayInputStream
import java.util.zip.ZipInputStream

/** In-window video/audio player using Android's built-in VideoView + MediaController (no extra library). */
class MediaViewerApp(
    private val mediaUriProvider: () -> Uri?,
    private val onPickMedia: () -> Unit = {}
) : PaneApp {
    override val id = "media_viewer"
    override val title = "Media Player"
    override val icon: @Composable () -> Unit = { PaneIconView(PaneIcon.MediaPlayer, size = 20.dp) }
    override val defaultSize = DpSize(720.dp, 440.dp)
    override val minimumSize = DpSize(400.dp, 260.dp)

    override val content: @Composable (String) -> Unit = {
        val uri = mediaUriProvider()
        val colors = PaneTheme.colors
        if (uri == null) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.sm, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Open a video or audio file to play it here.", style = PaneTheme.typography.body, color = colors.textSecondary)
                PaneTextButton("Open video or audio…", variant = PaneButtonVariant.Accent, onClick = onPickMedia)
            }
        } else {
            Column(Modifier.fillMaxSize().padding(PaneTokens.Spacing.sm), verticalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.xs)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.sm)
                ) {
                    Text(
                        uri.lastPathSegment ?: uri.toString(),
                        style = PaneTheme.typography.caption,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    PaneTextButton("Open file…", onClick = onPickMedia)
                }
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(PaneTokens.Shapes.button)
                        .background(Color.Black),
                    contentAlignment = Alignment.Center
                ) {
                    androidx.compose.runtime.key(uri.toString()) {
                        AndroidView(
                            factory = { ctx ->
                                VideoView(ctx).apply {
                                    val controller = MediaController(ctx)
                                    controller.setAnchorView(this)
                                    setMediaController(controller)
                                    setVideoURI(uri)
                                    setOnPreparedListener { mp ->
                                        mp.isLooping = false
                                        start()
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }
    }
}

/** In-window PDF viewer powered by Android's built-in PdfRenderer. */
class PdfViewerApp(
    private val pdfUriProvider: () -> Uri?,
    private val onPickPdf: () -> Unit = {},
    private val onSwitchToSlides: () -> Unit = {}
) : PaneApp {
    override val id = "pdf_viewer"
    override val title = "PDF Reader"
    override val icon: @Composable () -> Unit = { PaneIconView(PaneIcon.Docs, size = 20.dp) }
    override val defaultSize = DpSize(780.dp, 480.dp)
    override val minimumSize = DpSize(440.dp, 300.dp)

    override val content: @Composable (String) -> Unit = {
        val uri = pdfUriProvider()
        val context = LocalContext.current
        val colors = PaneTheme.colors
        var pageIndex by remember(uri) { mutableIntStateOf(0) }
        var pageCount by remember(uri) { mutableIntStateOf(0) }
        var pageBitmap by remember(uri) { mutableStateOf<ImageBitmap?>(null) }
        var errorMsg by remember(uri) { mutableStateOf<String?>(null) }
        var zoom by remember { mutableFloatStateOf(1f) }
        var cleanView by remember { mutableStateOf(false) }

        val rendererHolder = remember(uri) {
            if (uri == null) null
            else runCatching {
                val pfd = context.contentResolver.openFileDescriptor(uri, "r") ?: return@runCatching null
                val r = PdfRenderer(pfd)
                pageCount = r.pageCount
                pfd to r
            }.onFailure { errorMsg = "Unable to open PDF: ${it.message}" }.getOrNull()
        }

        DisposableEffect(rendererHolder) {
            onDispose {
                runCatching { rendererHolder?.second?.close() }
                runCatching { rendererHolder?.first?.close() }
            }
        }

        LaunchedEffect(rendererHolder, pageIndex) {
            val renderer = rendererHolder?.second ?: return@LaunchedEffect
            if (pageIndex in 0 until renderer.pageCount) {
                val bmp = withContext(Dispatchers.IO) {
                    renderer.openPage(pageIndex).use { page ->
                        val scale = 2
                        val b = Bitmap.createBitmap(page.width * scale, page.height * scale, Bitmap.Config.ARGB_8888)
                        b.eraseColor(android.graphics.Color.WHITE)
                        page.render(b, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        b.asImageBitmap()
                    }
                }
                pageBitmap = bmp
            }
        }

        Column(Modifier.fillMaxSize().padding(if (cleanView) 4.dp else PaneTokens.Spacing.sm), verticalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.xs)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.xs)) {
                if (!cleanView) {
                    PaneTextButton("PPTX Slides", onClick = onSwitchToSlides)
                    Box(
                        Modifier
                            .clip(PaneTokens.Shapes.button)
                            .background(colors.accentSubtle)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text("PDF", style = PaneTheme.typography.caption, color = colors.accent)
                    }
                }
                PaneTextButton("←", enabled = pageIndex > 0, onClick = { pageIndex-- })
                Text(
                    if (pageCount > 0) "Page ${pageIndex + 1} / $pageCount" else "No PDF open",
                    style = PaneTheme.typography.bodySemibold
                )
                PaneTextButton("→", enabled = pageIndex + 1 < pageCount, onClick = { pageIndex++ })
                Spacer(Modifier.weight(1f))
                PaneTextButton("−", onClick = { zoom = (zoom - 0.25f).coerceAtLeast(0.75f) })
                Text("Zoom ${(zoom * 100).toInt()}%", style = PaneTheme.typography.caption, color = colors.textSecondary)
                PaneTextButton("+", onClick = { zoom = (zoom + 0.25f).coerceAtMost(2.0f) })
                PaneTextButton(if (cleanView) "Exit Clean" else "Clean View", onClick = { cleanView = !cleanView })
                PaneTextButton("Open Phone File", variant = PaneButtonVariant.Accent, onClick = onPickPdf)
            }

            if (!cleanView && uri != null) {
                Text(
                    uri.lastPathSegment?.substringAfterLast('/') ?: uri.toString(),
                    style = PaneTheme.typography.caption,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Box(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(PaneTokens.Shapes.button)
                    .background(if (cleanView) Color(0xFF101318) else colors.cardSecondary)
                    .border(1.dp, colors.borderSubtle, PaneTokens.Shapes.button),
                contentAlignment = Alignment.Center
            ) {
                when {
                    uri == null -> Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.sm)
                    ) {
                        Text("PaneDocs PDF Reader — open a .pdf file from phone storage.", color = colors.textSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.sm)) {
                            PaneTextButton("Open Phone File", variant = PaneButtonVariant.Accent, onClick = onPickPdf)
                            PaneTextButton("Switch to PPTX Slides", onClick = onSwitchToSlides)
                        }
                    }
                    errorMsg != null -> Text(errorMsg!!, color = colors.danger)
                    pageBitmap != null -> Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .horizontalScroll(rememberScrollState()),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            bitmap = pageBitmap!!,
                            contentDescription = "PDF page ${pageIndex + 1}",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(4.dp)
                                .graphicsLayer {
                                    scaleX = zoom
                                    scaleY = zoom
                                }
                        )
                    }
                    else -> Text("Rendering page…", color = colors.textSecondary)
                }
            }
        }
    }
}

private data class PptxSlide(
    val number: Int,
    val texts: List<String>,
    val images: List<ImageBitmap>,
    val notes: String = ""
)

/** Read-only .pptx viewer with slide thumbnail rail, presenter notes, auto-advance, laser pointer, and slideshow mode. */
class PptxViewerApp(
    private val pptxUriProvider: () -> Uri?,
    private val onPickPptx: () -> Unit = {},
    private val onSwitchToPdf: () -> Unit = {}
) : PaneApp {
    override val id = "pptx_viewer"
    override val title = "PaneDocs Viewer"
    override val icon: @Composable () -> Unit = { PaneIconView(PaneIcon.Slides, size = 20.dp) }
    override val defaultSize = DpSize(840.dp, 500.dp)
    override val minimumSize = DpSize(480.dp, 320.dp)

    override val content: @Composable (String) -> Unit = {
        val uri = pptxUriProvider()
        val context = LocalContext.current
        val colors = PaneTheme.colors
        var slides by remember(uri) { mutableStateOf<List<PptxSlide>>(emptyList()) }
        var currentIdx by remember(uri) { mutableIntStateOf(0) }
        var loading by remember(uri) { mutableStateOf(false) }
        var errorMsg by remember(uri) { mutableStateOf<String?>(null) }
        var isFullscreen by remember { mutableStateOf(false) }
        var autoAdvance by remember { mutableStateOf(false) }
        var showNotes by remember { mutableStateOf(false) }
        var laserEnabled by remember { mutableStateOf(false) }
        var laserPos by remember { mutableStateOf<Offset?>(null) }
        var zoom by remember { mutableFloatStateOf(1f) }

        LaunchedEffect(autoAdvance, slides.size, currentIdx) {
            if (autoAdvance && slides.size > 1) {
                delay(5_000L)
                currentIdx = (currentIdx + 1) % slides.size
            }
        }

        LaunchedEffect(uri) {
            if (uri == null) return@LaunchedEffect
            loading = true
            errorMsg = null
            runCatching {
                withContext(Dispatchers.IO) {
                    val slideXmls = mutableMapOf<Int, ByteArray>()
                    val relsXmls = mutableMapOf<Int, ByteArray>()
                    val notesXmls = mutableMapOf<Int, ByteArray>()
                    val mediaBytes = mutableMapOf<String, ByteArray>()

                    context.contentResolver.openInputStream(uri)?.use { raw ->
                        ZipInputStream(raw).use { zis ->
                            var entry = zis.nextEntry
                            while (entry != null) {
                                val name = entry.name
                                if (!entry.isDirectory) {
                                    when {
                                        name.matches(Regex("ppt/slides/slide\\d+\\.xml")) -> {
                                            val num = Regex("\\d+").find(name)?.value?.toIntOrNull()
                                            if (num != null) slideXmls[num] = zis.readBytes()
                                        }
                                        name.matches(Regex("ppt/slides/_rels/slide\\d+\\.xml\\.rels")) -> {
                                            val num = Regex("\\d+").find(name)?.value?.toIntOrNull()
                                            if (num != null) relsXmls[num] = zis.readBytes()
                                        }
                                        name.matches(Regex("ppt/notesSlides/notesSlide\\d+\\.xml")) -> {
                                            val num = Regex("\\d+").find(name)?.value?.toIntOrNull()
                                            if (num != null) notesXmls[num] = zis.readBytes()
                                        }
                                        name.startsWith("ppt/media/") -> {
                                            mediaBytes[name.substringAfterLast('/')] = zis.readBytes()
                                        }
                                    }
                                }
                                zis.closeEntry()
                                entry = zis.nextEntry
                            }
                        }
                    }

                    slideXmls.keys.sorted().map { num ->
                        val texts = extractPptxTexts(slideXmls[num]!!)
                        val imageNames = relsXmls[num]?.let { extractPptxImageTargets(it) }.orEmpty()
                        val bitmaps = imageNames.mapNotNull { target ->
                            val bytes = mediaBytes[target.substringAfterLast('/')] ?: return@mapNotNull null
                            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
                        }
                        val noteText = notesXmls[num]?.let { extractPptxTexts(it).joinToString("\n") }.orEmpty()
                        PptxSlide(num, texts, bitmaps, noteText)
                    }
                }
            }.onSuccess {
                slides = it
                currentIdx = 0
            }.onFailure {
                errorMsg = "Could not read presentation: ${it.message}"
            }
            loading = false
        }

        Column(
            Modifier
                .fillMaxSize()
                .padding(if (isFullscreen) 4.dp else PaneTokens.Spacing.sm),
            verticalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.xs)
        ) {
            // Top Toolbar
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.xs)
            ) {
                if (!isFullscreen) {
                    Box(
                        Modifier
                            .clip(PaneTokens.Shapes.button)
                            .background(colors.accentSubtle)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text("PPTX", style = PaneTheme.typography.caption, color = colors.accent)
                    }
                    PaneTextButton("PDF Reader", onClick = onSwitchToPdf)
                }
                PaneTextButton("←", enabled = currentIdx > 0, onClick = { currentIdx-- })
                Text(
                    if (slides.isNotEmpty()) "Slide ${currentIdx + 1} / ${slides.size}" else "Slide 0 / 0",
                    style = PaneTheme.typography.bodySemibold
                )
                PaneTextButton("→", enabled = currentIdx + 1 < slides.size, onClick = { currentIdx++ })
                Spacer(Modifier.weight(1f))
                if (!isFullscreen) {
                    PaneTextButton("−", onClick = { zoom = (zoom - 0.15f).coerceAtLeast(0.7f) })
                    Text("${(zoom * 100).toInt()}%", style = PaneTheme.typography.caption, color = colors.textSecondary)
                    PaneTextButton("+", onClick = { zoom = (zoom + 0.15f).coerceAtMost(1.6f) })
                }
                PaneTextButton("Open Phone File", onClick = onPickPptx)
                PaneTextButton(
                    if (isFullscreen) "Exit Slideshow" else "Start Slideshow",
                    variant = PaneButtonVariant.Accent,
                    onClick = { isFullscreen = !isFullscreen }
                )
            }

            // Main Workspace: Thumbnail Rail + Stage
            Row(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.sm)
            ) {
                if (!isFullscreen && slides.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .width(126.dp)
                            .fillMaxHeight()
                            .clip(PaneTokens.Shapes.button)
                            .background(colors.cardSecondary)
                            .border(1.dp, colors.borderSubtle, PaneTokens.Shapes.button)
                            .verticalScroll(rememberScrollState())
                            .padding(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("Slides", style = PaneTheme.typography.caption, color = colors.textSecondary)
                        slides.forEachIndexed { idx, s ->
                            val selected = idx == currentIdx
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(PaneTokens.Shapes.button)
                                    .background(if (selected) colors.accentSubtle else colors.cardBackground)
                                    .border(if (selected) 2.dp else 1.dp, if (selected) colors.accent else colors.borderSubtle, PaneTokens.Shapes.button)
                                    .clickable { currentIdx = idx }
                                    .padding(6.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text("Slide ${idx + 1}", style = PaneTheme.typography.caption, color = if (selected) colors.accent else colors.textSecondary)
                                Text(
                                    s.texts.firstOrNull()?.take(26) ?: "(Slide)",
                                    style = PaneTheme.typography.caption,
                                    color = colors.textPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // Slide Stage
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(PaneTokens.Shapes.button)
                        .background(if (isFullscreen) Color(0xFF101318) else colors.cardBackground)
                        .border(1.dp, colors.borderSubtle, PaneTokens.Shapes.button)
                        .pointerInput(laserEnabled) {
                            if (laserEnabled) {
                                detectDragGestures(
                                    onDragStart = { laserPos = it },
                                    onDrag = { change, _ -> laserPos = change.position },
                                    onDragEnd = { laserPos = null },
                                    onDragCancel = { laserPos = null }
                                )
                            }
                        }
                        .pointerInput(laserEnabled) {
                            if (laserEnabled) {
                                detectTapGestures { laserPos = it }
                            }
                        }
                ) {
                    when {
                        uri == null -> Row(
                            modifier = Modifier.fillMaxSize().padding(PaneTokens.Spacing.md),
                            horizontalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.md),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.sample_slide_architecture),
                                contentDescription = "PaneOS Architecture sample preview",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .weight(1.1f)
                                    .fillMaxHeight()
                                    .clip(PaneTokens.Shapes.button)
                                    .border(1.dp, colors.borderSubtle, PaneTokens.Shapes.button)
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.sm)
                            ) {
                                Text("PaneOS Architecture · 2026", style = PaneTheme.typography.caption, color = colors.accent)
                                Text("Desktop Windowing on Mobile", style = PaneTheme.typography.title)
                                Text(
                                    "Native PDF rendering, PPTX slide parsing with thumbnails, presenter notes, laser pointer, and fullscreen slideshow directly from phone storage.",
                                    style = PaneTheme.typography.body,
                                    color = colors.textSecondary
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.xs)) {
                                    PaneTextButton("Open Phone File", variant = PaneButtonVariant.Accent, onClick = onPickPptx)
                                    PaneTextButton("PDF Reader", onClick = onSwitchToPdf)
                                }
                            }
                        }
                        loading -> Text("Loading slides…", color = colors.textSecondary, modifier = Modifier.align(Alignment.Center))
                        errorMsg != null -> Text(errorMsg!!, color = colors.danger, modifier = Modifier.align(Alignment.Center))
                        slides.isEmpty() -> Text("No slides found in this file.", color = colors.textSecondary, modifier = Modifier.align(Alignment.Center))
                        else -> {
                            val slide = slides[currentIdx.coerceIn(slides.indices)]
                            val textColor = if (isFullscreen) Color.White else colors.textPrimary
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(PaneTokens.Spacing.lg)
                                    .verticalScroll(rememberScrollState())
                                    .graphicsLayer {
                                        scaleX = zoom
                                        scaleY = zoom
                                    },
                                verticalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.sm)
                            ) {
                                Text(
                                    "16:9 Widescreen · Page ${slide.number.toString().padStart(2, '0')}",
                                    style = PaneTheme.typography.caption,
                                    color = colors.accent
                                )
                                slide.texts.forEachIndexed { idx, line ->
                                    Text(
                                        text = line,
                                        style = if (idx == 0) PaneTheme.typography.title else PaneTheme.typography.body,
                                        color = textColor
                                    )
                                }
                                if (slide.images.isNotEmpty()) {
                                    Spacer(Modifier.height(PaneTokens.Spacing.xs))
                                    slide.images.forEach { img ->
                                        Image(
                                            bitmap = img,
                                            contentDescription = "Slide ${slide.number} image",
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier.fillMaxWidth().height(220.dp)
                                        )
                                    }
                                }
                                if (slide.texts.isEmpty() && slide.images.isEmpty()) {
                                    Text("(Empty slide)", style = PaneTheme.typography.caption, color = colors.textSecondary)
                                }
                            }
                        }
                    }

                    // Laser pointer dot overlay
                    val dot = laserPos
                    if (laserEnabled && dot != null) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawCircle(Color(0x55FF3B30), radius = 16f, center = dot)
                            drawCircle(Color(0xFFFF3B30), radius = 6f, center = dot)
                        }
                    }
                }
            }

            // Collapsible Presenter Notes
            if (showNotes && slides.isNotEmpty()) {
                val activeNote = slides[currentIdx.coerceIn(slides.indices)].notes
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(PaneTokens.Shapes.button)
                        .background(colors.cardSecondary)
                        .border(1.dp, colors.borderSubtle, PaneTokens.Shapes.button)
                        .padding(PaneTokens.Spacing.sm)
                ) {
                    Text(
                        text = if (activeNote.isNotBlank()) "Notes: $activeNote" else "Notes: No presenter notes for Slide ${currentIdx + 1}.",
                        style = PaneTheme.typography.caption,
                        color = colors.textSecondary,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Bottom Presenter Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.md), verticalAlignment = Alignment.CenterVertically) {
                    PaneToggle(autoAdvance, { autoAdvance = it }, label = "Auto-advance (5s)")
                    PaneToggle(showNotes, { showNotes = it }, label = "Presenter Notes")
                    PaneToggle(laserEnabled, { laserEnabled = it; if (!it) laserPos = null }, label = "Laser Pointer")
                }
                Text(
                    if (slides.isEmpty()) "Ready to present" else if (autoAdvance) "Auto-advancing" else "Presenting",
                    style = PaneTheme.typography.caption,
                    color = colors.textSecondary
                )
            }
        }
    }
}

private fun extractPptxTexts(xmlBytes: ByteArray): List<String> {
    val result = mutableListOf<String>()
    val parser = Xml.newPullParser()
    parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, true)
    parser.setInput(ByteArrayInputStream(xmlBytes), "UTF-8")
    val para = StringBuilder()
    var inText = false
    var event = parser.eventType
    while (event != XmlPullParser.END_DOCUMENT) {
        when (event) {
            XmlPullParser.START_TAG -> {
                if (parser.name == "t") inText = true
                if (parser.name == "p") para.setLength(0)
            }
            XmlPullParser.TEXT -> {
                if (inText) para.append(parser.text)
            }
            XmlPullParser.END_TAG -> {
                if (parser.name == "t") inText = false
                if (parser.name == "p") {
                    val line = para.toString().trim()
                    if (line.isNotEmpty()) result.add(line)
                    para.setLength(0)
                }
            }
        }
        event = parser.next()
    }
    return result
}

private fun extractPptxImageTargets(relsBytes: ByteArray): List<String> {
    val targets = mutableListOf<String>()
    val parser = Xml.newPullParser()
    parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
    parser.setInput(ByteArrayInputStream(relsBytes), "UTF-8")
    var event = parser.eventType
    while (event != XmlPullParser.END_DOCUMENT) {
        if (event == XmlPullParser.START_TAG && parser.name == "Relationship") {
            val type = parser.getAttributeValue(null, "Type").orEmpty()
            val target = parser.getAttributeValue(null, "Target").orEmpty()
            if (type.endsWith("/image") && target.isNotBlank()) {
                targets.add(target)
            }
        }
        event = parser.next()
    }
    return targets
}
