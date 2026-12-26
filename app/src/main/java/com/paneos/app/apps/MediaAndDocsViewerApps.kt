package com.paneos.app.apps

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.util.Xml
import android.widget.MediaController
import android.widget.VideoView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.paneos.app.theme.PaneIcon
import com.paneos.app.theme.PaneIconView
import com.paneos.app.theme.PaneTheme
import com.paneos.app.theme.PaneTokens
import com.paneos.app.theme.components.PaneButtonVariant
import com.paneos.app.theme.components.PaneTextButton
import kotlinx.coroutines.Dispatchers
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
    private val onPickPdf: () -> Unit = {}
) : PaneApp {
    override val id = "pdf_viewer"
    override val title = "PDF Viewer"
    override val icon: @Composable () -> Unit = { PaneIconView(PaneIcon.TextFile, size = 20.dp) }
    override val defaultSize = DpSize(740.dp, 480.dp)
    override val minimumSize = DpSize(420.dp, 300.dp)

    override val content: @Composable (String) -> Unit = {
        val uri = pdfUriProvider()
        val context = LocalContext.current
        val colors = PaneTheme.colors
        var pageIndex by remember(uri) { mutableIntStateOf(0) }
        var pageCount by remember(uri) { mutableIntStateOf(0) }
        var pageBitmap by remember(uri) { mutableStateOf<ImageBitmap?>(null) }
        var errorMsg by remember(uri) { mutableStateOf<String?>(null) }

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

        Column(Modifier.fillMaxSize().padding(PaneTokens.Spacing.sm), verticalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.xs)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.xs)) {
                PaneTextButton("← Prev", enabled = pageIndex > 0, onClick = { pageIndex-- })
                Text(
                    if (pageCount > 0) "Page ${pageIndex + 1} / $pageCount" else "No PDF open",
                    style = PaneTheme.typography.bodySemibold
                )
                PaneTextButton("Next →", enabled = pageIndex + 1 < pageCount, onClick = { pageIndex++ })
                Spacer(Modifier.weight(1f))
                Text(uri?.lastPathSegment ?: "", style = PaneTheme.typography.caption, color = colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                PaneTextButton("Open PDF…", variant = PaneButtonVariant.Accent, onClick = onPickPdf)
            }

            Box(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(PaneTokens.Shapes.button)
                    .background(colors.cardSecondary)
                    .border(1.dp, colors.borderSubtle, PaneTokens.Shapes.button),
                contentAlignment = Alignment.Center
            ) {
                when {
                    uri == null -> Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.sm)
                    ) {
                        Text("Open a .pdf file to view it here.", color = colors.textSecondary)
                        PaneTextButton("Open PDF…", variant = PaneButtonVariant.Accent, onClick = onPickPdf)
                    }
                    errorMsg != null -> Text(errorMsg!!, color = colors.danger)
                    pageBitmap != null -> Image(
                        bitmap = pageBitmap!!,
                        contentDescription = "PDF page ${pageIndex + 1}",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize().padding(4.dp)
                    )
                    else -> Text("Rendering page…", color = colors.textSecondary)
                }
            }
        }
    }
}

private data class PptxSlide(
    val number: Int,
    val texts: List<String>,
    val images: List<ImageBitmap>
)

/** Read-only .pptx viewer using only ZipInputStream + XmlPullParser (zero extra libraries). */
class PptxViewerApp(
    private val pptxUriProvider: () -> Uri?,
    private val onPickPptx: () -> Unit = {}
) : PaneApp {
    override val id = "pptx_viewer"
    override val title = "Slides Viewer"
    override val icon: @Composable () -> Unit = { PaneIconView(PaneIcon.Slides, size = 20.dp) }
    override val defaultSize = DpSize(780.dp, 480.dp)
    override val minimumSize = DpSize(440.dp, 300.dp)

    override val content: @Composable (String) -> Unit = {
        val uri = pptxUriProvider()
        val context = LocalContext.current
        val colors = PaneTheme.colors
        var slides by remember(uri) { mutableStateOf<List<PptxSlide>>(emptyList()) }
        var currentIdx by remember(uri) { mutableIntStateOf(0) }
        var loading by remember(uri) { mutableStateOf(false) }
        var errorMsg by remember(uri) { mutableStateOf<String?>(null) }
        var isFullscreen by remember { mutableStateOf(false) }

        LaunchedEffect(uri) {
            if (uri == null) return@LaunchedEffect
            loading = true
            errorMsg = null
            runCatching {
                withContext(Dispatchers.IO) {
                    val slideXmls = mutableMapOf<Int, ByteArray>()
                    val relsXmls = mutableMapOf<Int, ByteArray>()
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
                        PptxSlide(num, texts, bitmaps)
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

        Column(Modifier.fillMaxSize().padding(if (isFullscreen) 4.dp else PaneTokens.Spacing.sm), verticalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.xs)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.xs)) {
                PaneTextButton("← Prev", enabled = currentIdx > 0, onClick = { currentIdx-- })
                Text(
                    if (slides.isNotEmpty()) "Slide ${currentIdx + 1} / ${slides.size}" else "Slides Viewer",
                    style = PaneTheme.typography.bodySemibold
                )
                PaneTextButton("Next →", enabled = currentIdx + 1 < slides.size, onClick = { currentIdx++ })
                Spacer(Modifier.weight(1f))
                PaneTextButton("Open .pptx…", onClick = onPickPptx)
                PaneTextButton(
                    if (isFullscreen) "Exit Fullscreen" else "Fullscreen",
                    variant = PaneButtonVariant.Accent,
                    onClick = { isFullscreen = !isFullscreen }
                )
            }

            Box(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(PaneTokens.Shapes.button)
                    .background(if (isFullscreen) Color(0xFF101318) else colors.cardBackground)
                    .border(1.dp, colors.borderSubtle, PaneTokens.Shapes.button)
                    .padding(PaneTokens.Spacing.lg)
            ) {
                when {
                    uri == null -> Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.sm)
                    ) {
                        Text("Open a .pptx presentation to view it here.", color = colors.textSecondary)
                        PaneTextButton("Open .pptx…", variant = PaneButtonVariant.Accent, onClick = onPickPptx)
                    }
                    loading -> Text("Loading slides…", color = colors.textSecondary, modifier = Modifier.align(Alignment.Center))
                    errorMsg != null -> Text(errorMsg!!, color = colors.danger, modifier = Modifier.align(Alignment.Center))
                    slides.isEmpty() -> Text("No slides found in this file.", color = colors.textSecondary, modifier = Modifier.align(Alignment.Center))
                    else -> {
                        val slide = slides[currentIdx.coerceIn(slides.indices)]
                        val textColor = if (isFullscreen) Color.White else colors.textPrimary
                        Column(
                            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.sm)
                        ) {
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
