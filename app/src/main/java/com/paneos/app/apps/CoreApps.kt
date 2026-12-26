package com.paneos.app.apps

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.paneos.app.filesystem.VirtualFileSystem
import com.paneos.app.theme.PaneIcon
import com.paneos.app.theme.PaneIconView
import com.paneos.app.theme.PaneTheme
import com.paneos.app.theme.PaneTokens
import com.paneos.app.theme.PaneWallpaperCanvas
import com.paneos.app.theme.PaneWallpaperStyle
import com.paneos.app.theme.components.PaneButtonVariant
import com.paneos.app.theme.components.PaneTabStrip
import com.paneos.app.theme.components.PaneTextBox
import com.paneos.app.theme.components.PaneTextButton
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.sin
import kotlin.math.sqrt

// 1. CALCULATOR
class CalculatorApp : PaneApp {
    override val id = "calculator"
    override val title = "Calculator"
    override val icon: @Composable () -> Unit = { PaneIconView(PaneIcon.Calculator, size = 20.dp) }
    override val defaultSize = DpSize(360.dp, 460.dp)
    override val minimumSize = DpSize(300.dp, 380.dp)

    override val content: @Composable (String) -> Unit = {
        val colors = PaneTheme.colors
        var mode by remember { mutableIntStateOf(0) } // 0=Std, 1=Sci, 2=Prog, 3=Conv
        var display by remember { mutableStateOf("0") }
        var memory by remember { mutableStateOf(0.0) }
        val history = remember { mutableStateListOf<String>() }
        var unitInput by remember { mutableStateOf("100") }

        fun evalExpr(raw: String): Double {
            val clean = raw.replace("×", "*").replace("÷", "/")
            val tokens = clean.split(Regex("(?=[+\\-*/])|(?<=[+\\-*/])")).filter { it.isNotBlank() }
            if (tokens.isEmpty()) return 0.0
            var acc = tokens[0].toDoubleOrNull() ?: 0.0
            var i = 1
            while (i + 1 < tokens.size) {
                val op = tokens[i]
                val rhs = tokens[i + 1].toDoubleOrNull() ?: 0.0
                acc = when (op) {
                    "+" -> acc + rhs
                    "-" -> acc - rhs
                    "*" -> acc * rhs
                    "/" -> if (rhs != 0.0) acc / rhs else Double.NaN
                    else -> acc
                }
                i += 2
            }
            return acc
        }

        Column(modifier = Modifier.fillMaxSize().padding(PaneTokens.Spacing.sm), verticalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.sm)) {
            PaneTabStrip(
                tabs = listOf("Std", "Sci", "Prog", "Conv"),
                selectedIndex = mode,
                onTabSelected = { mode = it }
            )

            if (mode == 3) {
                Text("Length: cm → inches", style = PaneTheme.typography.bodySemibold)
                PaneTextBox(value = unitInput, onValueChange = { unitInput = it }, placeholder = "Centimetres")
                val cm = unitInput.toDoubleOrNull() ?: 0.0
                Text("${"%.2f".format(cm / 2.54)} inches · ${"%.4f".format(cm / 100.0)} m", style = PaneTheme.typography.subtitle, color = colors.accent)
            } else {
                // Display
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(PaneTokens.Shapes.button)
                        .background(colors.cardBackground)
                        .border(1.dp, colors.borderSubtle, PaneTokens.Shapes.button)
                        .padding(PaneTokens.Spacing.md),
                    horizontalAlignment = Alignment.End
                ) {
                    Text(history.lastOrNull() ?: "Mem: ${"%.2f".format(memory)}", style = PaneTheme.typography.caption, color = colors.textSecondary)
                    Text(display, style = PaneTheme.typography.title, maxLines = 1)
                }

                if (mode == 2) {
                    val intVal = display.toDoubleOrNull()?.toLong() ?: 0L
                    Text("HEX: ${intVal.toString(16).uppercase()}  BIN: ${intVal.toString(2)}", style = PaneTheme.typography.caption, color = colors.accent)
                }

                if (mode == 1) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf("sin", "cos", "√", "ln").forEach { fn ->
                            PaneTextButton(fn, modifier = Modifier.weight(1f), onClick = {
                                val v = display.toDoubleOrNull() ?: 0.0
                                val res = when (fn) {
                                    "sin" -> sin(Math.toRadians(v))
                                    "cos" -> cos(Math.toRadians(v))
                                    "√" -> sqrt(v)
                                    else -> ln(v.coerceAtLeast(0.0001))
                                }
                                display = "%.4f".format(res).trimEnd('0').trimEnd('.')
                            })
                        }
                    }
                }

                // Memory row
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    PaneTextButton("MC", modifier = Modifier.weight(1f), onClick = { memory = 0.0 })
                    PaneTextButton("MR", modifier = Modifier.weight(1f), onClick = { display = memory.toString().removeSuffix(".0") })
                    PaneTextButton("M+", modifier = Modifier.weight(1f), onClick = { memory += display.toDoubleOrNull() ?: 0.0 })
                    PaneTextButton("C", modifier = Modifier.weight(1f), variant = PaneButtonVariant.Danger, onClick = { display = "0" })
                }

                val rows = listOf(
                    listOf("7", "8", "9", "÷"),
                    listOf("4", "5", "6", "×"),
                    listOf("1", "2", "3", "-"),
                    listOf("0", ".", "=", "+")
                )
                rows.forEach { row ->
                    Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        row.forEach { key ->
                            PaneTextButton(
                                text = key,
                                variant = if (key == "=") PaneButtonVariant.Accent else PaneButtonVariant.Standard,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    when (key) {
                                        "=" -> {
                                            val res = evalExpr(display)
                                            val formatted = if (res % 1.0 == 0.0) res.toLong().toString() else "%.4f".format(res).trimEnd('0').trimEnd('.')
                                            history.add("$display = $formatted")
                                            display = formatted
                                        }
                                        else -> {
                                            display = if (display == "0" && key !in listOf(".", "+", "-", "×", "÷")) key else display + key
                                        }
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

// 2. PAINT
private data class PaintStroke(val points: List<Offset>, val color: Color, val width: Float)

class PaintApp(private val vfs: VirtualFileSystem) : PaneApp {
    override val id = "paint"
    override val title = "Paint"
    override val icon: @Composable () -> Unit = { PaneIconView(PaneIcon.Paint, size = 20.dp) }
    override val defaultSize = DpSize(700.dp, 440.dp)
    override val minimumSize = DpSize(440.dp, 300.dp)

    override val content: @Composable (String) -> Unit = {
        val colors = PaneTheme.colors
        val strokes = remember { mutableStateListOf<PaintStroke>() }
        val redoStack = remember { mutableStateListOf<PaintStroke>() }
        var currentPoints by remember { mutableStateOf<List<Offset>>(emptyList()) }
        var brushColor by remember { mutableStateOf(Color(0xFF0067C0)) }
        var brushSize by remember { mutableFloatStateOf(5f) }
        var isEraser by remember { mutableStateOf(false) }
        var savedBanner by remember { mutableStateOf<String?>(null) }

        val palette = listOf(Color.Black, Color.White, Color(0xFF0067C0), Color(0xFFC42B1C), Color(0xFF107C10), Color(0xFFF59E0B), Color(0xFF8B5CF6))

        Column(modifier = Modifier.fillMaxSize().padding(PaneTokens.Spacing.sm), verticalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.xs)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.xs), verticalAlignment = Alignment.CenterVertically) {
                PaneTextButton("Brush", selected = !isEraser, onClick = { isEraser = false })
                PaneTextButton("Eraser", selected = isEraser, onClick = { isEraser = true })
                PaneTextButton("Undo", enabled = strokes.isNotEmpty(), onClick = {
                    val last = strokes.removeAt(strokes.lastIndex)
                    redoStack.add(last)
                })
                PaneTextButton("Redo", enabled = redoStack.isNotEmpty(), onClick = {
                    val item = redoStack.removeAt(redoStack.lastIndex)
                    strokes.add(item)
                })
                PaneTextButton("Clear", onClick = { strokes.clear(); redoStack.clear() })
                PaneTextButton("Save PNG", variant = PaneButtonVariant.Accent, onClick = {
                    val name = "Artwork_${System.currentTimeMillis() % 10000}.png"
                    vfs.createOrUpdateFile("C:/Pictures", name, "PANEOS_PAINT_STROKES:${strokes.size}", "image/png")
                    savedBanner = "Saved $name to C:/Pictures"
                })
                Spacer(Modifier.weight(1f))
                palette.forEach { c ->
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(c)
                            .border(if (brushColor == c && !isEraser) 2.dp else 1.dp, colors.borderStrong, CircleShape)
                            .clickable { brushColor = c; isEraser = false }
                    )
                }
            }

            if (savedBanner != null) {
                Text(savedBanner!!, style = PaneTheme.typography.caption, color = colors.success)
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(PaneTokens.Shapes.button)
                    .background(Color.White)
                    .border(1.dp, colors.borderStrong, PaneTokens.Shapes.button)
                    .pointerInput(brushColor, brushSize, isEraser) {
                        detectDragGestures(
                            onDragStart = { start ->
                                redoStack.clear()
                                currentPoints = listOf(start)
                            },
                            onDragEnd = {
                                if (currentPoints.isNotEmpty()) {
                                    strokes.add(PaintStroke(currentPoints, if (isEraser) Color.White else brushColor, if (isEraser) 16f else brushSize))
                                    currentPoints = emptyList()
                                }
                            }
                        ) { change, _ ->
                            change.consume()
                            currentPoints = currentPoints + change.position
                        }
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    fun drawStroke(s: PaintStroke) {
                        if (s.points.size < 2) return
                        val p = Path().apply {
                            moveTo(s.points.first().x, s.points.first().y)
                            s.points.drop(1).forEach { lineTo(it.x, it.y) }
                        }
                        drawPath(p, s.color, style = Stroke(width = s.width, cap = StrokeCap.Round))
                    }
                    strokes.forEach(::drawStroke)
                    if (currentPoints.size >= 2) {
                        drawStroke(PaintStroke(currentPoints, if (isEraser) Color.White else brushColor, if (isEraser) 16f else brushSize))
                    }
                }
            }
        }
    }
}

// 3. PHOTOS
class PhotosApp(private val onSetWallpaper: (PaneWallpaperStyle) -> Unit) : PaneApp {
    override val id = "photos"
    override val title = "Photos"
    override val icon: @Composable () -> Unit = { PaneIconView(PaneIcon.Photos, size = 20.dp) }
    override val defaultSize = DpSize(660.dp, 420.dp)
    override val minimumSize = DpSize(400.dp, 280.dp)

    override val content: @Composable (String) -> Unit = {
        var idx by remember { mutableIntStateOf(0) }
        var rotation by remember { mutableFloatStateOf(0f) }
        var slideshow by remember { mutableStateOf(false) }
        val styles = PaneWallpaperStyle.entries

        LaunchedEffect(slideshow) {
            while (slideshow) {
                delay(2000)
                idx = (idx + 1) % styles.size
            }
        }

        Column(modifier = Modifier.fillMaxSize().padding(PaneTokens.Spacing.sm), verticalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.sm)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.xs), verticalAlignment = Alignment.CenterVertically) {
                PaneTextButton("Prev", onClick = { idx = (idx - 1 + styles.size) % styles.size })
                PaneTextButton("Next", onClick = { idx = (idx + 1) % styles.size })
                PaneTextButton("Rotate", onClick = { rotation = (rotation + 90f) % 360f })
                PaneTextButton(if (slideshow) "Stop" else "Slideshow", onClick = { slideshow = !slideshow })
                PaneTextButton("Set wallpaper", variant = PaneButtonVariant.Accent, onClick = { onSetWallpaper(styles[idx]) })
                Spacer(Modifier.weight(1f))
                Text(styles[idx].label, style = PaneTheme.typography.caption)
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(PaneTokens.Shapes.window)
                    .rotate(rotation)
            ) {
                PaneWallpaperCanvas(style = styles[idx])
            }
        }
    }
}

// 4. CLOCK
class ClockApp : PaneApp {
    override val id = "clock"
    override val title = "Clock"
    override val icon: @Composable () -> Unit = { PaneIconView(PaneIcon.Clock, size = 20.dp) }
    override val defaultSize = DpSize(480.dp, 360.dp)
    override val minimumSize = DpSize(340.dp, 260.dp)

    override val content: @Composable (String) -> Unit = {
        val colors = PaneTheme.colors
        var tab by remember { mutableIntStateOf(0) }
        var swRunning by remember { mutableStateOf(false) }
        var swMillis by remember { mutableStateOf(0L) }
        var timerSec by remember { mutableIntStateOf(60) }
        var timerRunning by remember { mutableStateOf(false) }

        LaunchedEffect(swRunning) {
            while (swRunning) {
                delay(100)
                swMillis += 100
            }
        }
        LaunchedEffect(timerRunning) {
            while (timerRunning && timerSec > 0) {
                delay(1000)
                timerSec--
            }
            if (timerSec == 0) timerRunning = false
        }

        Column(modifier = Modifier.fillMaxSize().padding(PaneTokens.Spacing.md), verticalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.md)) {
            PaneTabStrip(listOf("World", "Stopwatch", "Timer"), tab, { tab = it })
            when (tab) {
                0 -> {
                    val zones = listOf("Local" to TimeZone.getDefault(), "London" to TimeZone.getTimeZone("Europe/London"), "Tokyo" to TimeZone.getTimeZone("Asia/Tokyo"))
                    zones.forEach { (city, tz) ->
                        val fmt = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).apply { timeZone = tz }
                        Row(Modifier.fillMaxWidth().clip(PaneTokens.Shapes.button).background(colors.cardBackground).padding(PaneTokens.Spacing.md), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(city, style = PaneTheme.typography.bodySemibold)
                            Text(fmt.format(Date()), style = PaneTheme.typography.subtitle, color = colors.accent)
                        }
                    }
                }
                1 -> {
                    Text("${swMillis / 1000}.${(swMillis % 1000) / 100} s", style = PaneTheme.typography.title)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PaneTextButton(if (swRunning) "Pause" else "Start", variant = PaneButtonVariant.Accent, onClick = { swRunning = !swRunning })
                        PaneTextButton("Reset", onClick = { swRunning = false; swMillis = 0L })
                    }
                }
                2 -> {
                    Text("%02d:%02d".format(timerSec / 60, timerSec % 60), style = PaneTheme.typography.title)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PaneTextButton(if (timerRunning) "Pause" else "Start", variant = PaneButtonVariant.Accent, onClick = { timerRunning = !timerRunning })
                        PaneTextButton("+1 min", onClick = { timerSec += 60 })
                        PaneTextButton("Reset", onClick = { timerRunning = false; timerSec = 60 })
                    }
                }
            }
        }
    }
}

// 5. TERMINAL
class TerminalApp(
    private val vfs: VirtualFileSystem,
    private val onTriggerBsod: () -> Unit,
    private val onShutdown: () -> Unit
) : PaneApp {
    override val id = "terminal"
    override val title = "Terminal"
    override val icon: @Composable () -> Unit = { PaneIconView(PaneIcon.Terminal, size = 20.dp) }
    override val defaultSize = DpSize(640.dp, 380.dp)
    override val minimumSize = DpSize(400.dp, 260.dp)

    override val content: @Composable (String) -> Unit = {
        var shellMode by remember { mutableIntStateOf(0) } // 0=PaneShell, 1=CmdShell
        var cwd by remember { mutableStateOf("C:/Desktop") }
        var input by remember { mutableStateOf("") }
        val log = remember {
            mutableStateListOf(
                "PaneOS Terminal [Version 26H2]",
                "Type 'help' for commands, or 'bsod' for a fun crash screen."
            )
        }

        fun runCmd(raw: String) {
            val line = raw.trim()
            if (line.isEmpty()) return
            log.add("$cwd> $line")
            val parts = line.split(" ", limit = 2)
            val cmd = parts[0].lowercase()
            val arg = parts.getOrNull(1)?.trim().orEmpty()

            when (cmd) {
                "help" -> log.add("Commands: help, dir, cd, mkdir, del, copy, move, type, cls, echo, ipconfig, ping, date, ver, shutdown, bsod")
                "dir" -> {
                    val children = vfs.listChildren(cwd)
                    if (children.isEmpty()) log.add("(empty)")
                    else children.forEach { log.add(if (it.isDirectory) "<DIR>  ${it.name}" else "       ${it.name} (${it.content.length} B)") }
                }
                "cd" -> {
                    if (arg == "..") cwd = cwd.substringBeforeLast('/', "C:")
                    else if (arg.isNotEmpty()) {
                        val target = if (arg.startsWith("C:")) arg else "$cwd/$arg"
                        if (target == "C:" || vfs.findNode(target)?.isDirectory == true) cwd = target
                        else log.add("Directory not found: $arg")
                    }
                }
                "mkdir" -> if (arg.isNotEmpty()) { vfs.createFolder(cwd, arg); log.add("Created $arg") }
                "del" -> {
                    val node = vfs.listChildren(cwd).firstOrNull { it.name == arg }
                    if (node != null) { vfs.moveToTrash(node.id); log.add("Moved $arg to Recycle Bin") }
                    else log.add("File not found: $arg")
                }
                "type" -> {
                    val node = vfs.listChildren(cwd).firstOrNull { it.name == arg && !it.isDirectory }
                    log.add(node?.content ?: "File not found: $arg")
                }
                "cls" -> log.clear()
                "echo" -> log.add(arg)
                "ipconfig" -> log.add("PaneOS Virtual Adapter · IPv4: 192.168.1.42 (Simulated)")
                "ping" -> log.add("Pinging ${arg.ifBlank { "localhost" }} with 32 bytes: Reply time=1ms (Simulated)")
                "date" -> log.add(Date().toString())
                "ver" -> log.add("PaneOS 26H2 (Build 26200)")
                "bsod" -> onTriggerBsod()
                "shutdown" -> onShutdown()
                else -> log.add("'$cmd' is not recognised. Type 'help'.")
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF14171F))
                .padding(PaneTokens.Spacing.sm),
            verticalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.xs)
        ) {
            PaneTabStrip(listOf("PaneShell", "CmdShell"), shellMode, { shellMode = it })
            Column(
                modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                log.forEach { line ->
                    Text(line, style = PaneTheme.typography.caption, color = Color(0xFFD6E4FF))
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(PaneTokens.Spacing.xs), verticalAlignment = Alignment.CenterVertically) {
                PaneTextBox(value = input, onValueChange = { input = it }, placeholder = "$cwd>", modifier = Modifier.weight(1f))
                PaneTextButton("Run", variant = PaneButtonVariant.Accent, onClick = {
                    runCmd(input)
                    input = ""
                })
            }
        }
    }
}
