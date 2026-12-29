package com.paneos.app.apps

import android.net.Uri
import android.widget.MediaController
import android.widget.VideoView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
                    key(uri.toString()) {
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
