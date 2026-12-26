package com.paneos.app.shell

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.paneos.app.settings.PaneOsSettings
import com.paneos.app.theme.PaneAccents
import com.paneos.app.theme.PaneDepth
import com.paneos.app.theme.PaneIcon
import com.paneos.app.theme.PaneIconView
import com.paneos.app.theme.PaneOsLogo
import com.paneos.app.theme.PaneTheme
import com.paneos.app.theme.PaneTokens
import com.paneos.app.theme.PaneWallpaperCanvas
import com.paneos.app.theme.PaneWallpaperStyle
import com.paneos.app.theme.components.PaneButtonVariant
import com.paneos.app.theme.components.PaneCard
import com.paneos.app.theme.components.PaneTextBox
import com.paneos.app.theme.components.PaneTextButton
import com.paneos.app.theme.components.PaneToggle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.concurrent.thread
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class SessionStage {
    FirstRunSetup,
    Booting,
    Locked,
    SignIn,
    Desktop,
    Sleeping,
    FakeCrash
}

object PaneSoundPlayer {
    fun playStartupChime(enabled: Boolean) {
        if (!enabled) return
        playToneSequence(listOf(440.0 to 120, 554.37 to 120, 659.25 to 220))
    }

    fun playClick(enabled: Boolean) {
        if (!enabled) return
        playToneSequence(listOf(880.0 to 22))
    }

    private fun playToneSequence(notes: List<Pair<Double, Int>>) {
        thread(isDaemon = true) {
            runCatching {
                val sampleRate = 22050
                val totalSamples = notes.sumOf { (sampleRate * it.second) / 1000 }
                val pcm = ShortArray(totalSamples)
                var offset = 0
                notes.forEach { (freq, ms) ->
                    val count = (sampleRate * ms) / 1000
                    for (i in 0 until count) {
                        val env = 1.0 - (i.toDouble() / count)
                        val sample = sin(2.0 * PI * freq * i / sampleRate) * env * 0.25
                        pcm[offset++] = (sample * Short.MAX_VALUE).toInt().toShort()
                    }
                }
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(pcm.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(pcm, 0, pcm.size)
                track.play()
                Thread.sleep(450)
                track.release()
            }
        }
    }
}

@Composable
fun BootScreen(onFinished: () -> Unit) {
    LaunchedEffect(Unit) {
        delay(1800)
        onFinished()
    }
    val infiniteTransition = rememberInfiniteTransition(label = "boot")
    val angle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(1200, easing = LinearEasing)),
        label = "ring"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable { onFinished() },
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(28.dp)) {
            PaneOsLogo(size = 72.dp)
            Canvas(modifier = Modifier.size(36.dp)) {
                val r = size.minDimension / 2f - 4f
                for (i in 0 until 6) {
                    val rad = Math.toRadians((angle - i * 28f).toDouble())
                    val x = center.x + r * cos(rad).toFloat()
                    val y = center.y + r * sin(rad).toFloat()
                    drawCircle(Color.White.copy(alpha = 1f - i * 0.14f), radius = 3.2f, center = Offset(x, y))
                }
            }
            Text("Tap anywhere to skip", style = PaneTheme.typography.caption, color = Color.White.copy(alpha = 0.45f))
        }
    }
}

@Composable
fun FirstRunSetupScreen(
    settings: PaneOsSettings,
    onComplete: (PaneOsSettings) -> Unit
) {
    var name by remember { mutableStateOf(settings.userName) }
    var pin by remember { mutableStateOf(settings.pinCode) }
    var dark by remember { mutableStateOf(settings.darkTheme) }
    var accent by remember { mutableStateOf(settings.accentColor) }

    Box(Modifier.fillMaxSize()) {
        PaneWallpaperCanvas(if (dark) PaneWallpaperStyle.DarkCobalt else PaneWallpaperStyle.LightBloom)
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            PaneCard(depth = PaneDepth.Dialog, modifier = Modifier.width(500.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    PaneOsLogo(size = 32.dp)
                    Text("Welcome to PaneOS 26H2", style = PaneTheme.typography.subtitle)
                }
                Spacer(Modifier.height(12.dp))
                PaneTextBox(name, { name = it }, placeholder = "Your name")
                Spacer(Modifier.height(8.dp))
                PaneTextBox(pin, { pin = it.filter { c -> c.isDigit() }.take(6) }, placeholder = "Optional PIN (leave blank to skip)")
                Spacer(Modifier.height(8.dp))
                PaneToggle(dark, { dark = it }, label = if (dark) "Dark theme" else "Light theme")
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PaneAccents.presets.forEach { (_, c) ->
                        Box(
                            Modifier.size(24.dp).clip(CircleShape).background(c)
                                .border(if (accent == c) 2.dp else 1.dp, Color.White, CircleShape)
                                .clickable { accent = c }
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    PaneTextButton("Skip setup", onClick = {
                        onComplete(settings.copy(firstRunDone = true))
                    })
                    PaneTextButton("Finish", variant = PaneButtonVariant.Accent, onClick = {
                        onComplete(
                            settings.copy(
                                userName = name.ifBlank { "PaneOS User" },
                                pinCode = pin,
                                darkTheme = dark,
                                accentColor = accent,
                                wallpaper = if (dark) PaneWallpaperStyle.DarkCobalt else PaneWallpaperStyle.LightBloom,
                                firstRunDone = true
                            )
                        )
                    })
                }
            }
        }
    }
}

@Composable
fun LockScreen(
    wallpaper: PaneWallpaperStyle,
    onUnlock: () -> Unit
) {
    val timeStr = remember { SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date()) }
    val dateStr = remember { SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(Date()) }

    Box(Modifier.fillMaxSize().clickable(onClick = onUnlock)) {
        PaneWallpaperCanvas(wallpaper)
        Column(
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 64.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(timeStr, style = PaneTheme.typography.title.copy(fontSize = androidx.compose.ui.unit.TextUnit(64f, androidx.compose.ui.unit.TextUnitType.Sp)), color = Color.White)
            Text(dateStr, style = PaneTheme.typography.subtitle, color = Color.White.copy(alpha = 0.9f))
        }
        Text(
            text = "Tap anywhere to sign in",
            style = PaneTheme.typography.body,
            color = Color.White.copy(alpha = 0.85f),
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 36.dp)
        )
    }
}

@Composable
fun SignInScreen(
    settings: PaneOsSettings,
    onSignedIn: () -> Unit,
    onForgotPinReset: () -> Unit
) {
    var enteredPin by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Box(Modifier.fillMaxSize()) {
        PaneWallpaperCanvas(settings.wallpaper)
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f)), contentAlignment = Alignment.Center) {
            PaneCard(depth = PaneDepth.Dialog, modifier = Modifier.width(360.dp)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Box(Modifier.size(64.dp).clip(CircleShape).background(PaneTheme.colors.accentSubtle), contentAlignment = Alignment.Center) {
                        PaneIconView(PaneIcon.User, size = 32.dp)
                    }
                    Text(settings.userName, style = PaneTheme.typography.subtitle)
                    if (settings.pinCode.isEmpty()) {
                        PaneTextButton("Sign in", variant = PaneButtonVariant.Accent, onClick = onSignedIn)
                    } else {
                        PaneTextBox(enteredPin, { enteredPin = it; errorMsg = null }, placeholder = "Enter PIN")
                        if (errorMsg != null) {
                            Text(errorMsg!!, style = PaneTheme.typography.caption, color = PaneTheme.colors.danger)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PaneTextButton("I forgot my PIN", onClick = onForgotPinReset)
                            PaneTextButton("Sign in", variant = PaneButtonVariant.Accent, onClick = {
                                if (enteredPin == settings.pinCode) onSignedIn()
                                else errorMsg = "Incorrect PIN. Try again or reset PIN."
                            })
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SleepScreen(onWake: () -> Unit) {
    Box(
        modifier = Modifier.fillMaxSize().background(Color.Black).clickable(onClick = onWake),
        contentAlignment = Alignment.BottomCenter
    ) {
        Text("Sleeping · Tap to wake", style = PaneTheme.typography.caption, color = Color.White.copy(alpha = 0.35f), modifier = Modifier.padding(bottom = 24.dp))
    }
}

@Composable
fun FakeCrashScreen(onRestart: () -> Unit) {
    Box(
        modifier = Modifier.fillMaxSize().background(Color(0xFF005A9E)).clickable(onClick = onRestart).padding(64.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(":(", style = PaneTheme.typography.title.copy(fontSize = androidx.compose.ui.unit.TextUnit(72f, androidx.compose.ui.unit.TextUnitType.Sp)), color = Color.White)
            Text("PaneOS ran into a simulated problem and needs to restart.", style = PaneTheme.typography.subtitle, color = Color.White)
            Text("Stop code: PANEOS_SIMULATED_BSOD · Launched from Terminal\nTap anywhere to reboot.", style = PaneTheme.typography.body, color = Color.White.copy(alpha = 0.85f))
        }
    }
}
