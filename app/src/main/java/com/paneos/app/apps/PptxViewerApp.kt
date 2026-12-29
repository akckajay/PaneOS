package com.paneos.app.apps

import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Xml
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import kotlin.math.max

private val PptAccent = Color(0xFFD24726)

private enum class PptViewMode(val label: String) {
    Normal("Slide"),
    Sorter("Sorter"),
    Outline("Outline")
}

private data class SlideParagraph(
    val text: String,
    val level: Int = 0,
    val isBullet: Boolean = false
)

private data class SlideTable(
    val rows: List<List<String>>
)

private data class PptxSlideData(
    val number: Int,
    val title: String,
    val subtitle: String = "",
    val body: List<SlideParagraph> = emptyList(),
    val tables: List<SlideTable> = emptyList(),
    val images: List<ImageBitmap> = emptyList(),
    val notes: String = "",
    val bgColor: Color? = null,
    val isTitleSlide: Boolean = false
)

private data class PptxPresentation(
    val slides: List<PptxSlideData>,
    val aspectRatio: Float = 16f / 9f,
    val aspectLabel: String = "16:9",
    val displayName: String = "Presentation"
)

/** Dedicated classical PowerPoint-style read-only .pptx viewer. */
class PptxViewerApp(
    private val pptxUriProvider: () -> Uri?,
    private val onPickPptx: () -> Unit = {},
    private val onSwitchToPdf: () -> Unit = {}
) : PaneApp {
    override val id = "pptx_viewer"
    override val title = "PPTX Viewer"
    override val icon: @Composable () -> Unit = { PaneIconView(PaneIcon.Slides, size = 20.dp) }
    override val defaultSize = DpSize(900.dp, 510.dp)
    override val minimumSize = DpSize(500.dp, 320.dp)

    override val content: @Composable (String) -> Unit = {
        val uri = pptxUriProvider()
        val context = LocalContext.current
        val colors = PaneTheme.colors

        var presentation by remember(uri) { mutableStateOf<PptxPresentation?>(null) }
        var usingDemo by remember(uri) { mutableStateOf(false) }
        var currentIdx by remember(uri) { mutableIntStateOf(0) }
        var loading by remember(uri) { mutableStateOf(false) }
        var errorMsg by remember(uri) { mutableStateOf<String?>(null) }
        var viewMode by remember { mutableStateOf(PptViewMode.Normal) }
        var isFullscreen by remember { mutableStateOf(false) }
        var autoAdvance by remember { mutableStateOf(false) }
        var showNotes by remember { mutableStateOf(false) }
        var laserEnabled by remember { mutableStateOf(false) }
        var laserPos by remember { mutableStateOf<Offset?>(null) }
        var zoom by remember { mutableFloatStateOf(1f) }
        val railListState = rememberLazyListState()

        val activeDeck = presentation ?: if (usingDemo) buildDemoDeck() else null
        val slides = activeDeck?.slides.orEmpty()
        val aspectRatio = activeDeck?.aspectRatio ?: (16f / 9f)
        val aspectLabel = activeDeck?.aspectLabel ?: "16:9"

        LaunchedEffect(currentIdx, slides.size) {
            if (slides.isNotEmpty() && currentIdx in slides.indices) {
                railListState.animateScrollToItem(currentIdx)
            }
        }

        LaunchedEffect(autoAdvance, slides.size, currentIdx, isFullscreen) {
            if (autoAdvance && slides.size > 1) {
                delay(5_000L)
                currentIdx = (currentIdx + 1) % slides.size
            }
        }

        LaunchedEffect(uri) {
            if (uri == null) return@LaunchedEffect
            usingDemo = false
            loading = true
            errorMsg = null
            runCatching {
                withContext(Dispatchers.IO) {
                    parsePptxFromUri(context.contentResolver, uri)
                }
            }.onSuccess { deck ->
                presentation = deck
                currentIdx = 0
                zoom = 1f
            }.onFailure { err ->
                errorMsg = "Could not open presentation: ${err.message ?: "Unsupported or corrupted file"}"
            }
            loading = false
        }

        if (isFullscreen && slides.isNotEmpty()) {
            val safeIdx = currentIdx.coerceIn(slides.indices)
            val slide = slides[safeIdx]
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF0A0C10))
                    .pointerInput(laserEnabled, slides.size) {
                        if (laserEnabled) {
                            detectDragGestures(
                                onDragStart = { laserPos = it },
                                onDrag = { change, _ -> laserPos = change.position },
                                onDragEnd = { laserPos = null },
                                onDragCancel = { laserPos = null }
                            )
                        } else {
                            detectTapGestures { offset ->
                                if (offset.x < size.width * 0.30f) {
                                    if (currentIdx > 0) currentIdx--
                                } else {
                                    if (currentIdx + 1 < slides.size) currentIdx++
                                }
                            }
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                ClassicSlideSheet(
                    slide = slide,
                    aspectRatio = aspectRatio,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp, vertical = 18.dp)
                )

                val dot = laserPos
                if (laserEnabled && dot != null) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawCircle(Color(0x55FF3B30), radius = 18f, center = dot)
                        drawCircle(Color(0xFFFF3B30), radius = 6.5f, center = dot)
                    }
                }

                // Minimal floating presenter controls
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 12.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0xCC181B22))
                        .border(1.dp, Color(0x44FFFFFF), RoundedCornerShape(20.dp))
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PaneTextButton("←", enabled = safeIdx > 0, onClick = { currentIdx = safeIdx - 1 })
                    Text(
                        "${safeIdx + 1} / ${slides.size}",
                        style = PaneTheme.typography.bodySemibold,
                        color = Color.White
                    )
                    PaneTextButton("→", enabled = safeIdx + 1 < slides.size, onClick = { currentIdx = safeIdx + 1 })
                    PaneTextButton(
                        if (laserEnabled) "Laser ON" else "Laser",
                        variant = if (laserEnabled) PaneButtonVariant.Accent else PaneButtonVariant.Standard,
                        onClick = { laserEnabled = !laserEnabled; if (!laserEnabled) laserPos = null }
                    )
                    PaneTextButton(
                        if (autoAdvance) "Pause" else "Auto 5s",
                        onClick = { autoAdvance = !autoAdvance }
                    )
                    PaneTextButton("Exit", variant = PaneButtonVariant.Accent, onClick = { isFullscreen = false })
                }
            }
            return@content
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.windowBackground)
        ) {
            // Classic Ribbon / Header Toolbar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.cardBackground)
                    .border(1.dp, colors.borderSubtle)
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(PaneTokens.Shapes.button)
                        .background(PptAccent)
                        .padding(horizontal = 7.dp, vertical = 3.dp)
                ) {
                    Text("PPTX", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }

                // View mode segmented strip
                PptViewMode.entries.forEach { mode ->
                    PaneTextButton(
                        mode.label,
                        variant = if (viewMode == mode) PaneButtonVariant.Accent else PaneButtonVariant.Standard,
                        onClick = { viewMode = mode }
                    )
                }

                Spacer(Modifier.width(4.dp))
                PaneTextButton("◀", enabled = currentIdx > 0, onClick = { currentIdx-- })
                Text(
                    if (slides.isNotEmpty()) "${currentIdx + 1} / ${slides.size}" else "0 / 0",
                    style = PaneTheme.typography.caption,
                    color = colors.textPrimary
                )
                PaneTextButton("▶", enabled = currentIdx + 1 < slides.size, onClick = { currentIdx++ })

                Spacer(Modifier.weight(1f))

                if (viewMode == PptViewMode.Normal && slides.isNotEmpty()) {
                    PaneTextButton("−", onClick = { zoom = (zoom - 0.15f).coerceAtLeast(0.6f) })
                    PaneTextButton("${(zoom * 100).toInt()}%", onClick = { zoom = 1f })
                    PaneTextButton("+", onClick = { zoom = (zoom + 0.15f).coerceAtMost(1.8f) })
                }

                PaneTextButton("Open", onClick = onPickPptx)
                PaneTextButton("PDF", onClick = onSwitchToPdf)
                PaneTextButton(
                    "Slideshow",
                    variant = PaneButtonVariant.Accent,
                    enabled = slides.isNotEmpty(),
                    onClick = { isFullscreen = true }
                )
            }

            // Main Workspace
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when {
                    loading -> Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(color = PptAccent, modifier = Modifier.size(30.dp), strokeWidth = 3.dp)
                        Text("Parsing presentation slides…", style = PaneTheme.typography.body, color = colors.textSecondary)
                    }

                    errorMsg != null -> Column(
                        modifier = Modifier.align(Alignment.Center).padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(errorMsg!!, color = colors.danger, style = PaneTheme.typography.body, textAlign = TextAlign.Center)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PaneTextButton("Open Another File", variant = PaneButtonVariant.Accent, onClick = onPickPptx)
                            PaneTextButton("Try Demo Deck", onClick = { errorMsg = null; usingDemo = true; currentIdx = 0 })
                        }
                    }

                    slides.isEmpty() -> Row(
                        modifier = Modifier.fillMaxSize().padding(PaneTokens.Spacing.lg),
                        horizontalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.lg),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.sample_slide_architecture),
                            contentDescription = "Sample presentation slide",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .weight(1.15f)
                                .aspectRatio(16f / 9f)
                                .shadow(6.dp, RoundedCornerShape(4.dp))
                                .clip(RoundedCornerShape(4.dp))
                                .border(1.dp, colors.borderSubtle, RoundedCornerShape(4.dp))
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("CLASSICAL SLIDE VIEWER", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = PptAccent)
                            Text("Built-in PPTX Presentation Viewer", style = PaneTheme.typography.title)
                            Text(
                                "Classic desktop slide layout with ordered thumbnails, slide sorter grid, outline view, tables, embedded images, speaker notes, laser pointer, and fullscreen slideshow.",
                                style = PaneTheme.typography.body,
                                color = colors.textSecondary
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                PaneTextButton("Open .pptx File", variant = PaneButtonVariant.Accent, onClick = onPickPptx)
                                PaneTextButton("Preview Demo Deck", onClick = { usingDemo = true; currentIdx = 0 })
                            }
                        }
                    }

                    viewMode == PptViewMode.Sorter -> {
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = 190.dp),
                            contentPadding = PaddingValues(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .fillMaxSize()
                                .background(colors.cardSecondary)
                        ) {
                            itemsIndexed(slides) { idx, slide ->
                                val selected = idx == currentIdx
                                Column(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(if (selected) PptAccent.copy(alpha = 0.14f) else colors.cardBackground)
                                        .border(if (selected) 2.dp else 1.dp, if (selected) PptAccent else colors.borderSubtle, RoundedCornerShape(4.dp))
                                        .clickable {
                                            currentIdx = idx
                                            viewMode = PptViewMode.Normal
                                        }
                                        .padding(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    ClassicSlideMiniPreview(slide = slide, aspectRatio = aspectRatio)
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(
                                            "${idx + 1}",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (selected) PptAccent else colors.textSecondary
                                        )
                                        Text(
                                            slide.title.ifBlank { "Untitled slide" },
                                            fontSize = 11.sp,
                                            color = colors.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f).padding(start = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    viewMode == PptViewMode.Outline -> {
                        LazyColumn(
                            contentPadding = PaddingValues(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxSize().background(colors.cardBackground)
                        ) {
                            itemsIndexed(slides) { idx, slide ->
                                val selected = idx == currentIdx
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(PaneTokens.Shapes.button)
                                        .background(if (selected) PptAccent.copy(alpha = 0.10f) else colors.cardSecondary)
                                        .border(1.dp, if (selected) PptAccent else colors.borderSubtle, PaneTokens.Shapes.button)
                                        .clickable {
                                            currentIdx = idx
                                            viewMode = PptViewMode.Normal
                                        }
                                        .padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        "${idx + 1}. ${slide.title.ifBlank { "(Untitled Slide)" }}",
                                        style = PaneTheme.typography.bodySemibold,
                                        color = if (selected) PptAccent else colors.textPrimary
                                    )
                                    if (slide.subtitle.isNotBlank()) {
                                        Text(slide.subtitle, style = PaneTheme.typography.caption, color = colors.textSecondary)
                                    }
                                    slide.body.forEach { p ->
                                        Text(
                                            text = "${"  ".repeat(p.level.coerceAtMost(4))}• ${p.text}",
                                            style = PaneTheme.typography.caption,
                                            color = colors.textPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        // Normal Classical PowerPoint Split View: Thumbnail Rail + Stage + Optional Notes
                        Row(modifier = Modifier.fillMaxSize()) {
                            // Left Thumbnail Rail
                            LazyColumn(
                                state = railListState,
                                contentPadding = PaddingValues(6.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .width(156.dp)
                                    .fillMaxHeight()
                                    .background(colors.cardSecondary)
                                    .border(1.dp, colors.borderSubtle)
                            ) {
                                itemsIndexed(slides) { idx, slide ->
                                    val selected = idx == currentIdx
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { currentIdx = idx },
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Text(
                                            "${idx + 1}",
                                            fontSize = 10.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                            color = if (selected) PptAccent else colors.textSecondary,
                                            modifier = Modifier.width(16.dp).padding(top = 2.dp),
                                            textAlign = TextAlign.End
                                        )
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(3.dp))
                                                .border(
                                                    width = if (selected) 2.dp else 1.dp,
                                                    color = if (selected) PptAccent else colors.borderSubtle,
                                                    shape = RoundedCornerShape(3.dp)
                                                )
                                        ) {
                                            ClassicSlideMiniPreview(slide = slide, aspectRatio = aspectRatio)
                                        }
                                    }
                                }
                            }

                            // Center Stage + Notes
                            Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                        .background(if (PaneTheme.isDark) Color(0xFF1F2229) else Color(0xFFE6E6E6))
                                        .pointerInput(laserEnabled) {
                                            if (laserEnabled) {
                                                detectDragGestures(
                                                    onDragStart = { laserPos = it },
                                                    onDrag = { change, _ -> laserPos = change.position },
                                                    onDragEnd = { laserPos = null },
                                                    onDragCancel = { laserPos = null }
                                                )
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    val slide = slides[currentIdx.coerceIn(slides.indices)]
                                    ClassicSlideSheet(
                                        slide = slide,
                                        aspectRatio = aspectRatio,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(14.dp)
                                            .graphicsLayer {
                                                scaleX = zoom
                                                scaleY = zoom
                                            }
                                    )

                                    val dot = laserPos
                                    if (laserEnabled && dot != null) {
                                        Canvas(modifier = Modifier.fillMaxSize()) {
                                            drawCircle(Color(0x55FF3B30), radius = 16f, center = dot)
                                            drawCircle(Color(0xFFFF3B30), radius = 6f, center = dot)
                                        }
                                    }
                                }

                                if (showNotes) {
                                    val activeNote = slides[currentIdx.coerceIn(slides.indices)].notes
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(74.dp)
                                            .background(colors.cardBackground)
                                            .border(1.dp, colors.borderSubtle)
                                            .verticalScroll(rememberScrollState())
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Text("SPEAKER NOTES", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = colors.textSecondary)
                                        Text(
                                            text = activeNote.ifBlank { "Click to add notes (no speaker notes on slide ${currentIdx + 1})." },
                                            style = PaneTheme.typography.caption,
                                            fontStyle = if (activeNote.isBlank()) FontStyle.Italic else FontStyle.Normal,
                                            color = if (activeNote.isBlank()) colors.textSecondary else colors.textPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Classic Status Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.cardBackground)
                    .border(1.dp, colors.borderSubtle)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (slides.isNotEmpty()) "Slide ${currentIdx + 1} of ${slides.size}" else "No deck loaded",
                        style = PaneTheme.typography.caption,
                        color = colors.textPrimary
                    )
                    Text(aspectLabel, style = PaneTheme.typography.caption, color = PptAccent)
                    activeDeck?.displayName?.let {
                        Text(it, style = PaneTheme.typography.caption, color = colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    PaneToggle(showNotes, { showNotes = it }, label = "Notes")
                    PaneToggle(laserEnabled, { laserEnabled = it; if (!it) laserPos = null }, label = "Laser")
                    PaneToggle(autoAdvance, { autoAdvance = it }, label = "Auto 5s")
                }
            }
        }
    }
}

@Composable
private fun ClassicSlideSheet(
    slide: PptxSlideData,
    aspectRatio: Float,
    modifier: Modifier = Modifier
) {
    val sheetBg = slide.bgColor ?: Color.White
    val isDarkBg = (sheetBg.red * 0.299f + sheetBg.green * 0.587f + sheetBg.blue * 0.114f) < 0.45f
    val titleColor = if (isDarkBg) Color.White else Color(0xFF1A1D24)
    val bodyColor = if (isDarkBg) Color(0xFFE6EBF5) else Color(0xFF2B303A)
    val subtleColor = if (isDarkBg) Color(0xFFB5C0D6) else Color(0xFF606775)

    BoxWithConstraints(modifier = modifier, contentAlignment = Alignment.Center) {
        val boxRatio = if (maxHeight > 0.dp) maxWidth / maxHeight else aspectRatio
        val sheetModifier = if (boxRatio > aspectRatio) {
            Modifier.fillMaxHeight().aspectRatio(aspectRatio)
        } else {
            Modifier.fillMaxWidth().aspectRatio(aspectRatio)
        }

        Column(
            modifier = sheetModifier
                .shadow(10.dp, RoundedCornerShape(2.dp))
                .background(sheetBg, RoundedCornerShape(2.dp))
                .border(1.dp, Color(0x33000000), RoundedCornerShape(2.dp))
        ) {
            // Subtle classic top accent strip
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (slide.isTitleSlide) 6.dp else 4.dp)
                    .background(PptAccent)
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 18.dp),
                verticalArrangement = if (slide.isTitleSlide) Arrangement.Center else Arrangement.spacedBy(8.dp),
                horizontalAlignment = if (slide.isTitleSlide) Alignment.CenterHorizontally else Alignment.Start
            ) {
                if (slide.title.isNotBlank()) {
                    Text(
                        text = slide.title,
                        fontSize = if (slide.isTitleSlide) 26.sp else 20.sp,
                        lineHeight = if (slide.isTitleSlide) 32.sp else 25.sp,
                        fontWeight = FontWeight.Bold,
                        color = titleColor,
                        textAlign = if (slide.isTitleSlide) TextAlign.Center else TextAlign.Start
                    )
                    if (!slide.isTitleSlide) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(if (isDarkBg) Color(0x33FFFFFF) else Color(0xFFDADCE0))
                        )
                    }
                }

                if (slide.subtitle.isNotBlank()) {
                    Text(
                        text = slide.subtitle,
                        fontSize = if (slide.isTitleSlide) 15.sp else 13.sp,
                        color = subtleColor,
                        textAlign = if (slide.isTitleSlide) TextAlign.Center else TextAlign.Start,
                        modifier = Modifier.padding(top = if (slide.isTitleSlide) 8.dp else 0.dp)
                    )
                }

                if (slide.body.isNotEmpty() || slide.images.isNotEmpty()) {
                    val hasSideBySide = slide.body.isNotEmpty() && slide.images.size == 1 && slide.tables.isEmpty()
                    if (hasSideBySide) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(
                                modifier = Modifier.weight(1.15f),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                slide.body.forEach { para ->
                                    SlideParagraphRow(para, bodyColor, PptAccent)
                                }
                            }
                            Image(
                                bitmap = slide.images.first(),
                                contentDescription = "Slide image",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .weight(0.85f)
                                    .height(190.dp)
                                    .clip(RoundedCornerShape(3.dp))
                            )
                        }
                    } else {
                        slide.body.forEach { para ->
                            SlideParagraphRow(para, bodyColor, PptAccent)
                        }
                        slide.images.forEach { img ->
                            Image(
                                bitmap = img,
                                contentDescription = "Slide image",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(180.dp)
                                    .padding(top = 6.dp)
                            )
                        }
                    }
                }

                slide.tables.forEach { tbl ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp)
                            .border(1.dp, if (isDarkBg) Color(0x44FFFFFF) else Color(0xFFBDC1C6))
                    ) {
                        tbl.rows.forEachIndexed { rIdx, row ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        when {
                                            rIdx == 0 -> PptAccent.copy(alpha = 0.16f)
                                            rIdx % 2 == 1 -> Color(0x0A000000)
                                            else -> Color.Transparent
                                        }
                                    )
                            ) {
                                row.forEach { cell ->
                                    Text(
                                        text = cell,
                                        fontSize = 11.sp,
                                        fontWeight = if (rIdx == 0) FontWeight.SemiBold else FontWeight.Normal,
                                        color = bodyColor,
                                        modifier = Modifier
                                            .weight(1f)
                                            .border(0.5.dp, if (isDarkBg) Color(0x33FFFFFF) else Color(0xFFDADCE0))
                                            .padding(horizontal = 6.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                if (slide.title.isBlank() && slide.body.isEmpty() && slide.images.isEmpty() && slide.tables.isEmpty()) {
                    Text("(Empty slide)", fontSize = 12.sp, color = subtleColor, fontStyle = FontStyle.Italic)
                }
            }

            // Slide footer number
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("PaneOS Slide Viewer", fontSize = 9.sp, color = subtleColor)
                Text("${slide.number}", fontSize = 9.sp, fontWeight = FontWeight.Medium, color = subtleColor)
            }
        }
    }
}

@Composable
private fun SlideParagraphRow(
    para: SlideParagraph,
    textColor: Color,
    bulletColor: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = (para.level.coerceIn(0, 4) * 14).dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.Top
    ) {
        if (para.isBullet) {
            Text(
                text = if (para.level == 0) "•" else "◦",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = bulletColor
            )
        }
        Text(
            text = para.text,
            fontSize = (13.5f - para.level.coerceAtMost(2) * 1f).sp,
            lineHeight = 18.sp,
            color = textColor
        )
    }
}

@Composable
private fun ClassicSlideMiniPreview(
    slide: PptxSlideData,
    aspectRatio: Float
) {
    val bg = slide.bgColor ?: Color.White
    val isDarkBg = (bg.red * 0.299f + bg.green * 0.587f + bg.blue * 0.114f) < 0.45f
    val fg = if (isDarkBg) Color.White else Color(0xFF1F2329)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(aspectRatio)
            .background(bg)
    ) {
        Box(modifier = Modifier.fillMaxWidth().height(2.dp).background(PptAccent))
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(5.dp),
            verticalArrangement = if (slide.isTitleSlide) Arrangement.Center else Arrangement.spacedBy(2.dp),
            horizontalAlignment = if (slide.isTitleSlide) Alignment.CenterHorizontally else Alignment.Start
        ) {
            Text(
                text = slide.title.ifBlank { "Slide ${slide.number}" },
                fontSize = 8.sp,
                lineHeight = 9.sp,
                fontWeight = FontWeight.Bold,
                color = fg,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = if (slide.isTitleSlide) TextAlign.Center else TextAlign.Start
            )
            slide.body.take(3).forEach { p ->
                Text(
                    text = "• ${p.text}",
                    fontSize = 6.sp,
                    lineHeight = 7.sp,
                    color = fg.copy(alpha = 0.72f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (slide.images.isNotEmpty()) {
                Spacer(Modifier.height(1.dp))
                Text(
                    text = "[${slide.images.size} img]",
                    fontSize = 6.sp,
                    color = PptAccent
                )
            } else if (slide.tables.isNotEmpty()) {
                Text(
                    text = "[table]",
                    fontSize = 6.sp,
                    color = PptAccent
                )
            }
        }
    }
}

private fun parsePptxFromUri(contentResolver: android.content.ContentResolver, uri: Uri): PptxPresentation {
    val slideXmls = mutableMapOf<String, ByteArray>()
    val relsXmls = mutableMapOf<String, ByteArray>()
    val notesXmls = mutableMapOf<Int, ByteArray>()
    val mediaBytes = mutableMapOf<String, ByteArray>()
    var presentationXml: ByteArray? = null
    var presentationRelsXml: ByteArray? = null

    contentResolver.openInputStream(uri)?.use { raw ->
        ZipInputStream(raw).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                val name = entry.name
                if (!entry.isDirectory) {
                    when {
                        name == "ppt/presentation.xml" -> presentationXml = zis.readBytes()
                        name == "ppt/_rels/presentation.xml.rels" -> presentationRelsXml = zis.readBytes()
                        name.matches(Regex("ppt/slides/slide\\d+\\.xml")) -> {
                            slideXmls[name.substringAfterLast('/')] = zis.readBytes()
                        }
                        name.matches(Regex("ppt/slides/_rels/slide\\d+\\.xml\\.rels")) -> {
                            val slideKey = name.substringAfterLast('/').removeSuffix(".rels")
                            relsXmls[slideKey] = zis.readBytes()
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
    } ?: error("Unable to open file stream")

    val (ratio, ratioLabel) = presentationXml?.let { extractSlideDimensions(it) } ?: (16f / 9f to "16:9")

    // Honor true deck order from presentation.xml + rels, falling back to natural numeric filename order
    val orderedFiles = if (presentationXml != null && presentationRelsXml != null) {
        extractPresentationOrder(presentationXml!!, presentationRelsXml!!)
            .filter { slideXmls.containsKey(it) }
            .ifEmpty { slideXmls.keys.sortedBy { Regex("\\d+").find(it)?.value?.toIntOrNull() ?: 0 } }
    } else {
        slideXmls.keys.sortedBy { Regex("\\d+").find(it)?.value?.toIntOrNull() ?: 0 }
    }

    val slides = orderedFiles.mapIndexed { idx, fileName ->
        val xmlBytes = slideXmls[fileName]!!
        val numericId = Regex("\\d+").find(fileName)?.value?.toIntOrNull() ?: (idx + 1)
        val parsed = parseSingleSlideXml(xmlBytes, slideNumber = idx + 1)
        val imageTargets = relsXmls[fileName]?.let { extractImageTargets(it) }.orEmpty()
        val decodedImages = imageTargets.mapNotNull { target ->
            val bytes = mediaBytes[target.substringAfterLast('/')] ?: return@mapNotNull null
            decodeSampledBitmap(bytes, maxDim = 1024)?.asImageBitmap()
        }
        val notesText = notesXmls[numericId]?.let { extractSpeakerNotes(it) }.orEmpty()
        parsed.copy(images = decodedImages, notes = notesText)
    }

    val displayName = uri.lastPathSegment?.substringAfterLast('/') ?: "Presentation.pptx"
    return PptxPresentation(
        slides = slides,
        aspectRatio = ratio,
        aspectLabel = ratioLabel,
        displayName = displayName
    )
}

private fun decodeSampledBitmap(bytes: ByteArray, maxDim: Int) = runCatching {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    var sample = 1
    while (max(bounds.outWidth / sample, bounds.outHeight / sample) > maxDim) {
        sample *= 2
    }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = sample })
}.getOrNull()

private fun extractSlideDimensions(presentationXml: ByteArray): Pair<Float, String> {
    return runCatching {
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, true)
        parser.setInput(ByteArrayInputStream(presentationXml), "UTF-8")
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.START_TAG && parser.name == "sldSz") {
                val cx = parser.getAttributeValue(null, "cx")?.toFloatOrNull() ?: 0f
                val cy = parser.getAttributeValue(null, "cy")?.toFloatOrNull() ?: 0f
                if (cx > 0f && cy > 0f) {
                    val ratio = (cx / cy).coerceIn(1.0f, 2.2f)
                    val label = when {
                        kotlin.math.abs(ratio - (4f / 3f)) < 0.08f -> "4:3"
                        kotlin.math.abs(ratio - (16f / 10f)) < 0.08f -> "16:10"
                        kotlin.math.abs(ratio - (16f / 9f)) < 0.08f -> "16:9"
                        else -> "%.2f:1".format(ratio)
                    }
                    return ratio to label
                }
            }
            event = parser.next()
        }
        16f / 9f to "16:9"
    }.getOrDefault(16f / 9f to "16:9")
}

private fun extractPresentationOrder(presentationXml: ByteArray, relsXml: ByteArray): List<String> {
    val ridToFile = mutableMapOf<String, String>()
    runCatching {
        val p = Xml.newPullParser()
        p.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        p.setInput(ByteArrayInputStream(relsXml), "UTF-8")
        var ev = p.eventType
        while (ev != XmlPullParser.END_DOCUMENT) {
            if (ev == XmlPullParser.START_TAG && p.name == "Relationship") {
                val id = p.getAttributeValue(null, "Id").orEmpty()
                val target = p.getAttributeValue(null, "Target").orEmpty()
                if (id.isNotBlank() && target.contains("slide")) {
                    ridToFile[id] = target.substringAfterLast('/')
                }
            }
            ev = p.next()
        }
    }

    val ordered = mutableListOf<String>()
    runCatching {
        val p = Xml.newPullParser()
        p.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, true)
        p.setInput(ByteArrayInputStream(presentationXml), "UTF-8")
        var ev = p.eventType
        while (ev != XmlPullParser.END_DOCUMENT) {
            if (ev == XmlPullParser.START_TAG && p.name == "sldId") {
                val rId = (0 until p.attributeCount)
                    .firstOrNull { p.getAttributeName(it) == "id" && p.getAttributeValue(it).startsWith("rId") }
                    ?.let { p.getAttributeValue(it) }
                if (rId != null) {
                    ridToFile[rId]?.let { ordered.add(it) }
                }
            }
            ev = p.next()
        }
    }
    return ordered
}

private fun parseSingleSlideXml(xmlBytes: ByteArray, slideNumber: Int): PptxSlideData {
    var title = ""
    var subtitle = ""
    val body = mutableListOf<SlideParagraph>()
    val tables = mutableListOf<SlideTable>()
    var bgColor: Color? = null
    var isTitleSlide = false

    val parser = Xml.newPullParser()
    parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, true)
    parser.setInput(ByteArrayInputStream(xmlBytes), "UTF-8")

    var inBg = false
    var inShape = false
    var inTable = false
    var inRow = false
    var inCell = false
    var inText = false
    var shapePhType = ""
    var paraLevel = 0
    val paraText = StringBuilder()
    val currentTableRows = mutableListOf<List<String>>()
    val currentRowCells = mutableListOf<String>()
    val cellText = StringBuilder()

    var event = parser.eventType
    while (event != XmlPullParser.END_DOCUMENT) {
        when (event) {
            XmlPullParser.START_TAG -> when (parser.name) {
                "bg" -> inBg = true
                "srgbClr" -> if (inBg && bgColor == null) {
                    val hex = parser.getAttributeValue(null, "val")
                    if (!hex.isNullOrBlank() && hex.length == 6) {
                        bgColor = runCatching { Color(android.graphics.Color.parseColor("#$hex")) }.getOrNull()
                    }
                }
                "sp" -> {
                    inShape = true
                    shapePhType = ""
                }
                "ph" -> if (inShape) {
                    shapePhType = parser.getAttributeValue(null, "type").orEmpty()
                    if (shapePhType == "ctrTitle") isTitleSlide = true
                }
                "tbl" -> {
                    inTable = true
                    currentTableRows.clear()
                }
                "tr" -> if (inTable) {
                    inRow = true
                    currentRowCells.clear()
                }
                "tc" -> if (inRow) {
                    inCell = true
                    cellText.setLength(0)
                }
                "p" -> {
                    paraText.setLength(0)
                    paraLevel = 0
                }
                "pPr" -> {
                    paraLevel = parser.getAttributeValue(null, "lvl")?.toIntOrNull() ?: 0
                }
                "t" -> inText = true
            }
            XmlPullParser.TEXT -> if (inText) {
                paraText.append(parser.text)
            }
            XmlPullParser.END_TAG -> when (parser.name) {
                "bg" -> inBg = false
                "t" -> inText = false
                "p" -> {
                    val clean = paraText.toString().trim()
                    if (clean.isNotEmpty()) {
                        when {
                            inCell -> {
                                if (cellText.isNotEmpty()) cellText.append(" ")
                                cellText.append(clean)
                            }
                            shapePhType == "sldNum" || shapePhType == "ftr" || shapePhType == "dt" -> Unit
                            shapePhType == "title" || shapePhType == "ctrTitle" -> {
                                title = if (title.isBlank()) clean else "$title $clean"
                            }
                            shapePhType == "subTitle" -> {
                                subtitle = if (subtitle.isBlank()) clean else "$subtitle\n$clean"
                            }
                            else -> {
                                if (title.isBlank() && shapePhType.isEmpty() && clean.length <= 72 && body.isEmpty()) {
                                    title = clean
                                } else {
                                    body.add(SlideParagraph(clean, level = paraLevel, isBullet = true))
                                }
                            }
                        }
                    }
                    paraText.setLength(0)
                }
                "tc" -> if (inCell) {
                    inCell = false
                    currentRowCells.add(cellText.toString().trim())
                }
                "tr" -> if (inRow) {
                    inRow = false
                    if (currentRowCells.any { it.isNotBlank() }) {
                        currentTableRows.add(currentRowCells.toList())
                    }
                }
                "tbl" -> if (inTable) {
                    inTable = false
                    if (currentTableRows.isNotEmpty()) {
                        tables.add(SlideTable(currentTableRows.toList()))
                    }
                }
                "sp" -> {
                    inShape = false
                    shapePhType = ""
                }
            }
        }
        event = parser.next()
    }

    return PptxSlideData(
        number = slideNumber,
        title = title,
        subtitle = subtitle,
        body = body,
        tables = tables,
        bgColor = bgColor,
        isTitleSlide = isTitleSlide
    )
}

private fun extractSpeakerNotes(xmlBytes: ByteArray): String {
    val parsed = parseSingleSlideXml(xmlBytes, 0)
    return buildList {
        if (parsed.title.isNotBlank()) add(parsed.title)
        parsed.body.forEach { add(it.text) }
    }.joinToString("\n")
}

private fun extractImageTargets(relsBytes: ByteArray): List<String> {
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

private fun buildDemoDeck(): PptxPresentation = PptxPresentation(
    aspectRatio = 16f / 9f,
    aspectLabel = "16:9",
    displayName = "PaneOS Demo Deck",
    slides = listOf(
        PptxSlideData(
            number = 1,
            title = "Welcome to PaneOS PPTX Viewer",
            subtitle = "Classical Desktop Presentation Experience on Android",
            bgColor = Color(0xFF14213D),
            isTitleSlide = true,
            notes = "Use the thumbnail rail on the left, or click Slideshow for fullscreen theatre mode."
        ),
        PptxSlideData(
            number = 2,
            title = "Classic PowerPoint-Style Workspace",
            body = listOf(
                SlideParagraph("Ordered slide thumbnails with live 16:9 & 4:3 mini-previews", isBullet = true),
                SlideParagraph("Multi-column Slide Sorter grid for quick overview", isBullet = true),
                SlideParagraph("Clean Outline view for fast reading & note review", isBullet = true),
                SlideParagraph("Speaker notes drawer directly below the slide canvas", isBullet = true)
            ),
            notes = "Switch between Slide, Sorter, and Outline in the top ribbon."
        ),
        PptxSlideData(
            number = 3,
            title = "Structured Table & Content Support",
            body = listOf(
                SlideParagraph("Extracts titles, subtitles, bullet levels, tables, and embedded images from .pptx files.", isBullet = true)
            ),
            tables = listOf(
                SlideTable(
                    rows = listOf(
                        listOf("Feature", "Mode", "Status"),
                        listOf("Slide Ordering", "presentation.xml", "Supported"),
                        listOf("Aspect Ratio", "16:9 / 4:3 / 16:10", "Auto-detected"),
                        listOf("Media Downsampling", "Safe inSampleSize", "Enabled")
                    )
                )
            ),
            notes = "Tables render with crisp borders and header highlights."
        ),
        PptxSlideData(
            number = 4,
            title = "Ready to Present Anywhere",
            body = listOf(
                SlideParagraph("Tap left or right edges during fullscreen slideshow to navigate", isBullet = true),
                SlideParagraph("Enable Laser Pointer to highlight points live on screen", isBullet = true),
                SlideParagraph("Turn on Auto 5s for hands-free kiosk presentations", isBullet = true)
            ),
            bgColor = Color(0xFFFDF8F5),
            notes = "Open any .pptx file from your phone using the Open button in the top bar."
        )
    )
)
