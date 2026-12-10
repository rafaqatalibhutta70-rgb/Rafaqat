package com.rafaqat.tok.ui.create

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import com.rafaqat.tok.data.model.SoundTrack
import com.rafaqat.tok.safety.AppSafety
import com.rafaqat.tok.ui.feed.VideoPlayerSupport
import com.rafaqat.tok.ui.theme.TikTokBlack
import com.rafaqat.tok.ui.theme.TikTokCyan
import com.rafaqat.tok.ui.theme.TikTokRed
import com.rafaqat.tok.ui.theme.TikTokWhite

/**
 * Stage 2: Clean, Real Video Preview Screen.
 * Full-screen looping ExoPlayer with tap-to-pause, mute/unmute preview audio, Discard, and Next.
 */
@Composable
fun TikTokPreviewQuickEditScreen(
    videoUri: Uri,
    selectedSound: SoundTrack,
    onBackToCamera: () -> Unit,
    onProceedToPosting: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var isPaused by remember(videoUri) { mutableStateOf(false) }
    var isMuted by remember { mutableStateOf(false) }
    var hasPreviewError by remember(videoUri) { mutableStateOf(false) }

    val exoPlayer = remember(videoUri) {
        VideoPlayerSupport.tryBuildFastExoPlayer(context, repeatOne = true)?.apply {
            playWhenReady = true
            addListener(object : Player.Listener {
                override fun onPlayerError(error: PlaybackException) {
                    hasPreviewError = true
                }
            })
            try {
                setMediaItem(MediaItem.fromUri(videoUri))
                seekTo(0)
                prepare()
            } catch (_: Throwable) {
                hasPreviewError = true
            }
        }.also { created ->
            if (created == null) hasPreviewError = true
        }
    }

    val latestIsPaused by rememberUpdatedState(isPaused)

    DisposableEffect(exoPlayer, lifecycleOwner) {
        val player = exoPlayer
        if (player == null) {
            onDispose {}
        } else {
            val observer = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> {
                        try { player.pause() } catch (_: Exception) {}
                    }
                    Lifecycle.Event.ON_RESUME -> {
                        if (!latestIsPaused) {
                            try { player.play() } catch (_: Exception) {}
                        }
                    }
                    else -> {}
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observer)
                VideoPlayerSupport.releaseSafely(player)
            }
        }
    }

    DisposableEffect(isMuted, exoPlayer) {
        try {
            exoPlayer?.volume = if (isMuted) 0f else 1f
        } catch (_: Exception) {}
        onDispose {}
    }

    BackHandler {
        onBackToCamera()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(TikTokBlack)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                isPaused = !isPaused
                try {
                    if (isPaused) exoPlayer?.pause() else exoPlayer?.play()
                } catch (_: Exception) {}
            }
            .testTag("tiktok_video_preview_screen")
    ) {
        if (exoPlayer != null && !hasPreviewError) {
            AndroidView(
                factory = { ctx ->
                    AppSafety.createSafePlayerView(ctx).apply {
                        player = exoPlayer
                        keepScreenOn = true
                    }
                },
                update = { playerView ->
                    runCatching {
                        if (playerView.player !== exoPlayer) {
                            playerView.player = exoPlayer
                        }
                    }
                },
                onRelease = { playerView ->
                    runCatching { playerView.player = null }
                },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = "Preview unavailable, but you can still tap Next to publish or Discard.",
                color = TikTokWhite.copy(alpha = 0.8f),
                fontSize = 14.sp,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 32.dp)
            )
        }

        if (isPaused) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(68.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.55f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = "Play Preview",
                    tint = TikTokWhite,
                    modifier = Modifier.size(40.dp)
                )
            }
        }

        // Top Bar: Back + Sound Pill + Mute/Unmute Toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 14.dp, vertical = 10.dp)
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBackToCamera,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.5f))
                    .testTag("preview_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back to Camera",
                    tint = TikTokWhite
                )
            }

            if (selectedSound.title.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color.Black.copy(alpha = 0.6f),
                    border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.3f))
                ) {
                    Row(
                        modifier = Modifier
                            .padding(horizontal = 14.dp, vertical = 7.dp)
                            .widthIn(max = 180.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.MusicNote,
                            contentDescription = null,
                            tint = TikTokCyan,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = selectedSound.title,
                            color = TikTokWhite,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            } else {
                Spacer(modifier = Modifier.width(40.dp))
            }

            IconButton(
                onClick = { isMuted = !isMuted },
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.5f))
                    .testTag("preview_mute_button")
            ) {
                Icon(
                    imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = if (isMuted) "Unmute Preview" else "Mute Preview",
                    tint = TikTokWhite
                )
            }
        }

        // Bottom Action Bar: Discard Left + Red Next Button Right
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.9f))
                    )
                )
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = onBackToCamera,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White.copy(alpha = 0.18f),
                    contentColor = TikTokWhite
                ),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.height(48.dp)
            ) {
                Text(text = "Discard", fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }

            Button(
                onClick = onProceedToPosting,
                colors = ButtonDefaults.buttonColors(
                    containerColor = TikTokRed,
                    contentColor = TikTokWhite
                ),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .height(48.dp)
                    .width(130.dp)
                    .testTag("preview_next_button")
            ) {
                Text(
                    text = "Next",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp
                )
            }
        }
    }
}
