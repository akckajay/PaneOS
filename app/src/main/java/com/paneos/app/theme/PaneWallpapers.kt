package com.paneos.app.theme

import android.content.Context
import android.graphics.BitmapFactory
import android.media.MediaPlayer
import android.net.Uri
import android.os.PowerManager
import android.widget.VideoView
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.paneos.app.R

enum class PaneWallpaperStyle(val label: String, val isDark: Boolean) {
    LightBloom("Daylight Bloom", false),
    LightMist("Morning Mist", false),
    LightDune("Soft Dune", false),
    LightPrism("Arctic Prism", false),
    DarkCobaltSilk("Cobalt Silk (HD)", true),
    DarkCobalt("Midnight Cobalt", true),
    DarkAurora("Aurora Silk", true),
    DarkObsidian("Obsidian Wave", true),
    DarkNebula("Velvet Nebula", true);

    companion object {
        val lightWallpapers = entries.filter { !it.isDark }
        val darkWallpapers = entries.filter { it.isDark }
    }
}

@Composable
fun PaneOsLogo(
    modifier: Modifier = Modifier,
    size: Dp = 32.dp,
    primaryColor: Color = PaneTheme.colors.accent,
    secondaryColor: Color = Color(0xFF5CC0FF)
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val r = CornerRadius(w * 0.12f, h * 0.12f)

        // Back pane
        drawRoundRect(
            color = primaryColor,
            topLeft = Offset(w * 0.10f, h * 0.10f),
            size = Size(w * 0.56f, h * 0.56f),
            cornerRadius = r
        )
        // Front floating pane
        drawRoundRect(
            color = secondaryColor.copy(alpha = 0.92f),
            topLeft = Offset(w * 0.34f, h * 0.34f),
            size = Size(w * 0.56f, h * 0.56f),
            cornerRadius = r
        )
        // Subtle top highlight on front pane
        drawRoundRect(
            color = Color.White.copy(alpha = 0.30f),
            topLeft = Offset(w * 0.34f, h * 0.34f),
            size = Size(w * 0.56f, h * 0.14f),
            cornerRadius = r
        )
    }
}

@Composable
fun PaneWallpaperCanvas(
    style: PaneWallpaperStyle,
    modifier: Modifier = Modifier,
    customWallpaperUri: String? = null,
    customVideoWallpaperUri: String? = null,
    videoPaused: Boolean = false,
    pauseOnBatterySaver: Boolean = true,
    reducedMotion: Boolean = LocalReducedMotion.current
) {
    val context = LocalContext.current
    val powerSaveActive = remember(pauseOnBatterySaver) {
        if (!pauseOnBatterySaver) false
        else runCatching {
            val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            pm?.isPowerSaveMode == true
        }.getOrDefault(false)
    }

    var videoError by remember(customVideoWallpaperUri) { mutableStateOf(false) }
    val showLiveVideo = !customVideoWallpaperUri.isNullOrBlank() && !videoError && !reducedMotion

    if (showLiveVideo) {
        val shouldPlay = !videoPaused && !powerSaveActive
        key(customVideoWallpaperUri) {
            AndroidView(
                factory = { ctx ->
                    VideoView(ctx).apply {
                        setOnErrorListener { _, _, _ ->
                            videoError = true
                            true
                        }
                        setOnPreparedListener { mp ->
                            mp.isLooping = true
                            mp.setVolume(0f, 0f)
                            runCatching {
                                mp.setVideoScalingMode(MediaPlayer.VIDEO_SCALING_MODE_SCALE_TO_FIT_WITH_CROPPING)
                            }
                            if (shouldPlay) start() else seekTo(0)
                        }
                        runCatching {
                            setVideoURI(Uri.parse(customVideoWallpaperUri))
                        }.onFailure { videoError = true }
                    }
                },
                update = { view ->
                    runCatching {
                        if (shouldPlay) {
                            if (!view.isPlaying) view.start()
                        } else {
                            if (view.isPlaying) view.pause()
                        }
                    }
                },
                modifier = modifier.fillMaxSize()
            )
        }
        return
    }

    val customBitmap = remember(customWallpaperUri) {
        if (customWallpaperUri.isNullOrBlank()) null
        else runCatching {
            val uri = Uri.parse(customWallpaperUri)
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream)?.asImageBitmap()
            }
        }.getOrNull()
    }
    if (customBitmap != null) {
        Image(
            bitmap = customBitmap,
            contentDescription = "Wallpaper",
            contentScale = ContentScale.Crop,
            modifier = modifier.fillMaxSize()
        )
        return
    }

    if (style == PaneWallpaperStyle.DarkCobaltSilk) {
        Image(
            painter = painterResource(id = R.drawable.wallpaper_cobalt_silk),
            contentDescription = "Cobalt Silk Wallpaper",
            contentScale = ContentScale.Crop,
            modifier = modifier.fillMaxSize()
        )
        return
    }

    val auroraPhase = if (style == PaneWallpaperStyle.DarkAurora && !reducedMotion) {
        val transition = rememberInfiniteTransition(label = "aurora")
        val anim by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 12_000, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "auroraPhase"
        )
        anim
    } else 0.5f

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        when (style) {
            PaneWallpaperStyle.DarkCobaltSilk -> {
                // Handled by Image composable above
            }
            PaneWallpaperStyle.LightBloom -> {
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFFE7F1FB), Color(0xFFF6EEF9), Color(0xFFDCEAFB)),
                        start = Offset.Zero,
                        end = Offset(w, h)
                    )
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x887EC8FF), Color(0x007EC8FF)),
                        center = Offset(w * 0.62f, h * 0.45f),
                        radius = h * 0.72f
                    ),
                    center = Offset(w * 0.62f, h * 0.45f),
                    radius = h * 0.72f
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x66C79EFF), Color(0x00C79EFF)),
                        center = Offset(w * 0.35f, h * 0.68f),
                        radius = h * 0.58f
                    ),
                    center = Offset(w * 0.35f, h * 0.68f),
                    radius = h * 0.58f
                )
            }
            PaneWallpaperStyle.LightMist -> {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFFE3F2F1), Color(0xFFF4F8F7))
                    )
                )
                val path = Path().apply {
                    moveTo(0f, h * 0.55f)
                    cubicTo(w * 0.3f, h * 0.35f, w * 0.65f, h * 0.75f, w, h * 0.45f)
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                drawPath(
                    path = path,
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0x5548B8B0), Color(0x33A8E0DA)),
                        start = Offset(0f, h * 0.4f),
                        end = Offset(w, h)
                    )
                )
            }
            PaneWallpaperStyle.LightDune -> {
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFFFAF1E6), Color(0xFFF5E3D3), Color(0xFFEBD2BE))
                    )
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x66F3B178), Color(0x00F3B178)),
                        center = Offset(w * 0.72f, h * 0.32f),
                        radius = h * 0.6f
                    ),
                    center = Offset(w * 0.72f, h * 0.32f),
                    radius = h * 0.6f
                )
            }
            PaneWallpaperStyle.LightPrism -> {
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFFEDF2FA), Color(0xFFE0E9F8), Color(0xFFF7F9FC))
                    )
                )
                val prism = Path().apply {
                    moveTo(w * 0.25f, h)
                    lineTo(w * 0.55f, h * 0.15f)
                    lineTo(w * 0.85f, h)
                    close()
                }
                drawPath(
                    path = prism,
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0x444B8EF5), Color(0x2299C2FF)),
                        start = Offset(w * 0.55f, h * 0.15f),
                        end = Offset(w * 0.7f, h)
                    )
                )
            }
            PaneWallpaperStyle.DarkCobalt -> {
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFF071324), Color(0xFF0B2240), Color(0xFF06101E)),
                        start = Offset.Zero,
                        end = Offset(w, h)
                    )
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xAA1B6CE0), Color(0x001B6CE0)),
                        center = Offset(w * 0.55f, h * 0.48f),
                        radius = h * 0.68f
                    ),
                    center = Offset(w * 0.55f, h * 0.48f),
                    radius = h * 0.68f
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x7700A6E8), Color(0x0000A6E8)),
                        center = Offset(w * 0.38f, h * 0.65f),
                        radius = h * 0.45f
                    ),
                    center = Offset(w * 0.38f, h * 0.65f),
                    radius = h * 0.45f
                )
            }
            PaneWallpaperStyle.DarkAurora -> {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFF071718), Color(0xFF0D2829))
                    )
                )
                val shift = (auroraPhase - 0.5f) * 0.22f
                val ribbon = Path().apply {
                    moveTo(0f, h * (0.62f + shift))
                    cubicTo(w * 0.28f, h * (0.28f - shift), w * 0.68f, h * (0.78f + shift * 0.8f), w, h * (0.34f - shift * 0.6f))
                    lineTo(w, h * (0.56f - shift * 0.6f))
                    cubicTo(w * 0.65f, h * (0.96f + shift * 0.8f), w * 0.30f, h * (0.48f - shift), 0f, h * (0.80f + shift))
                    close()
                }
                drawPath(
                    path = ribbon,
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color(0x7714B8A6), Color(0x8838BDF8), Color(0x66818CF8)),
                        startX = w * (auroraPhase * 0.15f),
                        endX = w * (0.85f + auroraPhase * 0.15f)
                    )
                )
                val ribbon2 = Path().apply {
                    moveTo(0f, h * (0.42f - shift * 0.7f))
                    cubicTo(w * 0.35f, h * (0.68f + shift), w * 0.72f, h * (0.18f - shift), w, h * (0.52f + shift * 0.5f))
                    lineTo(w, h * (0.64f + shift * 0.5f))
                    cubicTo(w * 0.70f, h * (0.30f - shift), w * 0.32f, h * (0.80f + shift), 0f, h * (0.54f - shift * 0.7f))
                    close()
                }
                drawPath(
                    path = ribbon2,
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color(0x44818CF8), Color(0x552DD4BF), Color(0x3338BDF8))
                    )
                )
            }
            PaneWallpaperStyle.DarkObsidian -> {
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFF111115), Color(0xFF1C1D24), Color(0xFF0E0E12))
                    )
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x55525B76), Color(0x00525B76)),
                        center = Offset(w * 0.70f, h * 0.35f),
                        radius = h * 0.75f
                    ),
                    center = Offset(w * 0.70f, h * 0.35f),
                    radius = h * 0.75f
                )
            }
            PaneWallpaperStyle.DarkNebula -> {
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFF150B24), Color(0xFF23113A), Color(0xFF0D0818))
                    )
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x889333EA), Color(0x009333EA)),
                        center = Offset(w * 0.42f, h * 0.44f),
                        radius = h * 0.62f
                    ),
                    center = Offset(w * 0.42f, h * 0.44f),
                    radius = h * 0.62f
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x66EC4899), Color(0x00EC4899)),
                        center = Offset(w * 0.68f, h * 0.62f),
                        radius = h * 0.50f
                    ),
                    center = Offset(w * 0.68f, h * 0.62f),
                    radius = h * 0.50f
                )
            }
        }
    }
}
