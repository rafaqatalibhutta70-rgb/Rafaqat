package com.rafaqat.tok.ui.feed

import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Comment
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.google.firebase.auth.AuthCredential
import com.rafaqat.tok.config.PlayStoreLinkHelper
import com.rafaqat.tok.data.model.AdsConfig
import com.rafaqat.tok.data.model.PublicFeedResult
import com.rafaqat.tok.data.model.VideoComment
import com.rafaqat.tok.data.model.VideoPost
import com.rafaqat.tok.data.repository.formatCount
import com.rafaqat.tok.safety.AppSafety
import com.rafaqat.tok.ui.components.FeedSponsoredAdPage
import com.rafaqat.tok.ui.components.InlineSponsoredAdCard
import com.rafaqat.tok.ui.profile.launchRealGoogleSignIn
import com.rafaqat.tok.ui.theme.AuroraAmberGold
import com.rafaqat.tok.ui.theme.AuroraBorderSlate
import com.rafaqat.tok.ui.theme.AuroraCoral
import com.rafaqat.tok.ui.theme.AuroraEmerald
import com.rafaqat.tok.ui.theme.AuroraIvory
import com.rafaqat.tok.ui.theme.AuroraMidnightSurface
import com.rafaqat.tok.ui.theme.OutfitFontFamily
import com.rafaqat.tok.ui.theme.TikTokBlack
import com.rafaqat.tok.ui.theme.TikTokCyan
import com.rafaqat.tok.ui.theme.TikTokDarkSurface
import com.rafaqat.tok.ui.theme.TikTokDividerGray
import com.rafaqat.tok.ui.theme.TikTokElevatedSurface
import com.rafaqat.tok.ui.theme.TikTokMutedGray
import com.rafaqat.tok.ui.theme.TikTokRed
import com.rafaqat.tok.ui.theme.TikTokVipGold
import com.rafaqat.tok.ui.theme.TikTokWhite
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

private sealed interface FeedPageEntry {
    val pageKey: String
    data class VideoItem(val video: VideoPost) : FeedPageEntry {
        override val pageKey: String = "vid_${video.id}"
    }
    data class AdItem(val slotIndex: Int) : FeedPageEntry {
        override val pageKey: String = "feed_ad_$slotIndex"
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TikTokFeedScreen(
    videos: List<VideoPost>,
    currentUserId: String = "",
    followingUserIds: Set<String> = emptySet(),
    uploadProgress: Int? = null,
    isScreenActive: Boolean = true,
    showTopTabs: Boolean = true,
    adsConfig: AdsConfig = AdsConfig(),
    isUserLoggedIn: Boolean = false,
    feedStatus: PublicFeedResult = PublicFeedResult(isLoading = false),
    onRetryFeed: () -> Unit = {},
    onGoogleCredential: ((AuthCredential) -> Unit)? = null,
    onGoogleSessionReady: (() -> Unit)? = null,
    onUserAvatarClick: (String) -> Unit = {},
    onUploadClick: () -> Unit = {},
    onToggleLike: (String) -> Unit = {},
    onToggleSave: (String) -> Unit = {},
    onToggleFollow: (String) -> Unit = {},
    onVideoViewed: (String) -> Unit = {},
    observeComments: (String) -> Flow<List<VideoComment>> = { flowOf(emptyList()) },
    onAddComment: (String, String) -> Unit = { _, _ -> },
    onSearchClick: () -> Unit = {},
    onToggleRepost: (String) -> Unit = {},
    onReportVideo: (videoId: String, reportedUid: String, reason: String) -> Unit = { _, _, _ -> },
    onBlockUser: (targetUid: String, username: String) -> Unit = { _, _ -> },
    onTogglePinVideo: (videoId: String, pinned: Boolean) -> Unit = { _, _ -> },
    onDeleteVideo: (videoId: String) -> Unit = {},
    onWatchRewardedAd: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    var isGoogleSigningIn by remember { mutableStateOf(false) }
    var selectedFeedTab by remember { mutableIntStateOf(1) } // 0 = Following, 1 = For You
    var activeCommentVideo by remember { mutableStateOf<VideoPost?>(null) }
    var activeShareVideo by remember { mutableStateOf<VideoPost?>(null) }

    val allValidVideos = remember(videos) {
        videos.filter { it.id.isNotBlank() && it.videoUrl.isNotBlank() }.distinctBy { it.id }
    }
    val displayVideos = remember(allValidVideos, selectedFeedTab, followingUserIds) {
        if (selectedFeedTab == 0) {
            allValidVideos.filter { followingUserIds.contains(it.userId) }
        } else {
            allValidVideos
        }
    }
    val feedPages = remember(displayVideos, adsConfig.isEnabled, adsConfig.feedAdInterval) {
        if (displayVideos.isEmpty()) {
            emptyList()
        } else {
            val interval = adsConfig.feedAdInterval.coerceAtLeast(1)
            val built = mutableListOf<FeedPageEntry>()
            var adSlot = 0
            displayVideos.forEachIndexed { idx, video ->
                built.add(FeedPageEntry.VideoItem(video))
                if (adsConfig.isEnabled && (idx + 1) % interval == 0) {
                    built.add(FeedPageEntry.AdItem(adSlot++))
                }
            }
            built
        }
    }

    val hasFeedPages = feedPages.isNotEmpty()
    var sharedPlayer by remember { mutableStateOf<androidx.media3.exoplayer.ExoPlayer?>(null) }

    var loadedVideoId by remember { mutableStateOf("") }
    var loadedVideoUrl by remember { mutableStateOf("") }
    var isBuffering by remember { mutableStateOf(false) }
    var isFirstFrameRendered by remember { mutableStateOf(false) }
    var hasError by remember { mutableStateOf(false) }
    var isPausedByUser by remember { mutableStateOf(false) }
    var autoRetriedVideoId by remember { mutableStateOf("") }
    val recordedViewsThisFeed = remember { mutableSetOf<String>() }
    val currentNowMillis by produceState(initialValue = System.currentTimeMillis()) {
        while (true) {
            delay(60_000L)
            value = System.currentTimeMillis()
        }
    }

    val latestIsScreenActive by rememberUpdatedState(isScreenActive)
    val latestLoadedVideoId by rememberUpdatedState(loadedVideoId)
    val latestLoadedVideoUrl by rememberUpdatedState(loadedVideoUrl)
    val latestOnVideoViewed by rememberUpdatedState(onVideoViewed)
    val latestIsPausedByUser by rememberUpdatedState(isPausedByUser)
    val latestHasError by rememberUpdatedState(hasError)

    DisposableEffect(isScreenActive, hasFeedPages) {
        if (!isScreenActive || !hasFeedPages) {
            sharedPlayer = null
            loadedVideoId = ""
            loadedVideoUrl = ""
            isBuffering = false
            isFirstFrameRendered = false
            onDispose {}
        } else {
            val created = VideoPlayerSupport.tryBuildFastExoPlayer(context, repeatOne = true)
            sharedPlayer = created
            val listener = object : Player.Listener {
                override fun onPlaybackStateChanged(playbackState: Int) {
                    isBuffering = playbackState == Player.STATE_BUFFERING
                    if (playbackState == Player.STATE_READY) {
                        hasError = false
                        val vid = latestLoadedVideoId
                        if (latestIsScreenActive && vid.isNotBlank() && recordedViewsThisFeed.add(vid)) {
                            latestOnVideoViewed(vid)
                        }
                    }
                }

                override fun onRenderedFirstFrame() {
                    isFirstFrameRendered = true
                    isBuffering = false
                }

                override fun onPlayerError(error: PlaybackException) {
                    Log.e("TikTokFeed", "ExoPlayer error on URL: $latestLoadedVideoUrl", error)
                    val vid = latestLoadedVideoId
                    val url = latestLoadedVideoUrl
                    if (latestIsScreenActive && vid.isNotBlank() && url.isNotBlank() && autoRetriedVideoId != vid) {
                        autoRetriedVideoId = vid
                        hasError = false
                        isBuffering = true
                        val retried = runCatching {
                            created?.stop()
                            created?.setMediaItem(MediaItem.fromUri(url))
                            created?.prepare()
                            created?.playWhenReady = !latestIsPausedByUser
                        }.isSuccess
                        if (!retried) {
                            hasError = true
                            isBuffering = false
                        }
                    } else {
                        hasError = true
                        isBuffering = false
                    }
                }
            }
            created?.addListener(listener)
            onDispose {
                created?.removeListener(listener)
                if (sharedPlayer === created) {
                    sharedPlayer = null
                }
                VideoPlayerSupport.releaseSafely(created)
            }
        }
    }

    DisposableEffect(lifecycleOwner, sharedPlayer) {
        val player = sharedPlayer
        if (player == null) {
            onDispose {}
        } else {
            val observer = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_PAUSE -> {
                        try { player.pause() } catch (_: Exception) {}
                    }
                    Lifecycle.Event.ON_STOP -> {
                        try {
                            player.playWhenReady = false
                            player.stop()
                        } catch (_: Exception) {}
                    }
                    Lifecycle.Event.ON_RESUME -> {
                        if (
                            latestIsScreenActive &&
                            !latestIsPausedByUser &&
                            !latestHasError &&
                            latestLoadedVideoUrl.isNotBlank()
                        ) {
                            try {
                                if (player.playbackState == Player.STATE_IDLE) {
                                    player.setMediaItem(MediaItem.fromUri(latestLoadedVideoUrl))
                                    player.prepare()
                                }
                                player.playWhenReady = true
                                player.play()
                            } catch (_: Exception) {}
                        }
                    }
                    else -> {}
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observer)
            }
        }
    }

    Box(modifier = modifier.fillMaxSize().background(TikTokBlack)) {
        if (feedPages.isEmpty()) {
            LaunchedEffect(sharedPlayer) {
                sharedPlayer?.let { p ->
                    try {
                        p.playWhenReady = false
                        p.stop()
                        p.clearMediaItems()
                    } catch (_: Exception) {}
                }
                loadedVideoId = ""
                loadedVideoUrl = ""
            }
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                val isDiscoverLoading = selectedFeedTab == 1 && feedStatus.isLoading
                val isDiscoverAuthNeeded = selectedFeedTab == 1 && feedStatus.isPermissionDenied && !isUserLoggedIn
                val isDiscoverError = selectedFeedTab == 1 && !feedStatus.isLoading && feedStatus.errorMessage != null

                if (isDiscoverLoading) {
                    CircularProgressIndicator(
                        color = AuroraEmerald,
                        strokeWidth = 3.dp,
                        modifier = Modifier.size(44.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Loading Vibza clips...",
                        fontFamily = OutfitFontFamily,
                        color = TikTokWhite,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                } else {
                    Box(contentAlignment = Alignment.Center) {
                        Box(
                            modifier = Modifier
                                .size(84.dp)
                                .clip(RoundedCornerShape(26.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            if (isDiscoverAuthNeeded || isDiscoverError) AuroraAmberGold.copy(alpha = 0.45f) else AuroraEmerald.copy(alpha = 0.45f),
                                            AuroraCoral.copy(alpha = 0.35f)
                                        )
                                    )
                                )
                        )
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .clip(RoundedCornerShape(22.dp))
                                .background(TikTokElevatedSurface),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isDiscoverAuthNeeded) Icons.Default.Lock else Icons.Default.Videocam,
                                contentDescription = "Vibza Feed Status",
                                tint = if (isDiscoverAuthNeeded || isDiscoverError) AuroraAmberGold else AuroraEmerald,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Text(
                        text = when {
                            selectedFeedTab == 0 -> "No clips from your circle yet"
                            isDiscoverAuthNeeded -> "Sign in to watch Vibza clips"
                            isDiscoverError -> "Could not load Discover feed"
                            else -> "No clips uploaded yet"
                        },
                        fontFamily = OutfitFontFamily,
                        color = TikTokWhite,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = when {
                            selectedFeedTab == 0 ->
                                "Follow creators in Discover or Circle to watch their latest clips here."
                            isDiscoverAuthNeeded ->
                                "Sign in with Google to load community clips and publish your own videos."
                            isDiscoverError ->
                                feedStatus.errorMessage ?: "Check your internet connection or Firebase rules and tap Retry."
                            else ->
                                "Start fresh. Record or upload your first clip to share with the Vibza community."
                        },
                        color = TikTokMutedGray,
                        fontSize = 13.sp,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        lineHeight = 18.sp
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    if (isDiscoverAuthNeeded && onGoogleCredential != null) {
                        var retryFeedSignIn by remember { mutableStateOf(false) }
                        Button(
                            onClick = {
                                if (!isGoogleSigningIn) {
                                    launchRealGoogleSignIn(
                                        context = context,
                                        scope = scope,
                                        clearPreviousStateFirst = retryFeedSignIn,
                                        onLoadingChanged = { isGoogleSigningIn = it },
                                        onCredentialReady = { cred ->
                                            retryFeedSignIn = false
                                            onGoogleCredential(cred)
                                        },
                                        onAuthSessionReady = {
                                            retryFeedSignIn = false
                                            onGoogleSessionReady?.invoke()
                                        },
                                        onError = { msg ->
                                            retryFeedSignIn = true
                                            AppSafety.safeToast(context, msg)
                                            onUploadClick()
                                        }
                                    )
                                }
                            },
                            enabled = !isGoogleSigningIn,
                            colors = ButtonDefaults.buttonColors(containerColor = AuroraEmerald),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .fillMaxWidth(0.76f)
                                .testTag("feed_google_signin_button")
                        ) {
                            if (isGoogleSigningIn) {
                                CircularProgressIndicator(
                                    color = Color(0xFF042117),
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            Text(
                                text = if (isGoogleSigningIn) "Signing in..." else "Sign in with Google",
                                color = Color(0xFF042117),
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = onRetryFeed,
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, AuroraBorderSlate),
                            modifier = Modifier
                                .height(48.dp)
                                .fillMaxWidth(0.76f)
                                .testTag("feed_retry_button")
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, tint = AuroraIvory, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Retry Feed", color = AuroraIvory, fontWeight = FontWeight.SemiBold)
                        }
                    } else if (isDiscoverError) {
                        Button(
                            onClick = onRetryFeed,
                            colors = ButtonDefaults.buttonColors(containerColor = AuroraEmerald),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .fillMaxWidth(0.7f)
                                .testTag("feed_retry_button")
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, tint = Color(0xFF042117))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Retry Feed", color = Color(0xFF042117), fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Button(
                            onClick = {
                                if (selectedFeedTab == 0) selectedFeedTab = 1 else onUploadClick()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = AuroraEmerald),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.height(48.dp).fillMaxWidth(0.7f)
                        ) {
                            Icon(Icons.Default.Videocam, contentDescription = null, tint = Color(0xFF042117))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (selectedFeedTab == 0) "Explore Discover" else "Open Clip Studio",
                                color = Color(0xFF042117),
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (selectedFeedTab == 1) {
                            Spacer(modifier = Modifier.height(8.dp))
                            TextButton(
                                onClick = onRetryFeed,
                                modifier = Modifier.testTag("feed_refresh_button")
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, tint = AuroraIvory, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Refresh Feed", color = AuroraIvory)
                            }
                        }
                    }
                }
            }
        } else {
            val pagerState = rememberPagerState(pageCount = { feedPages.size })

            LaunchedEffect(selectedFeedTab) {
                if (feedPages.isNotEmpty()) {
                    try { pagerState.scrollToPage(0) } catch (_: Exception) {}
                }
            }

            LaunchedEffect(feedPages.size) {
                if (feedPages.isNotEmpty() && pagerState.currentPage >= feedPages.size) {
                    try { pagerState.scrollToPage(feedPages.lastIndex) } catch (_: Exception) {}
                }
            }

            val currentEntry = feedPages.getOrNull(pagerState.currentPage)
            val currentVideo = (currentEntry as? FeedPageEntry.VideoItem)?.video
            val currentCleanUrl = remember(currentVideo?.videoUrl) {
                val raw = currentVideo?.videoUrl?.trim().orEmpty()
                if (raw.startsWith("http://")) raw.replaceFirst("http://", "https://") else raw
            }

            LaunchedEffect(currentEntry?.pageKey, currentCleanUrl, isScreenActive, sharedPlayer) {
                val player = sharedPlayer
                if (!isScreenActive || player == null || currentVideo == null || currentCleanUrl.isBlank()) {
                    player?.let { p ->
                        try {
                            p.playWhenReady = false
                            p.stop()
                            p.clearMediaItems()
                        } catch (_: Exception) {}
                    }
                    loadedVideoId = ""
                    loadedVideoUrl = ""
                    isBuffering = false
                    isFirstFrameRendered = false
                } else if (loadedVideoId != currentVideo.id || loadedVideoUrl != currentCleanUrl) {
                    loadedVideoId = currentVideo.id
                    loadedVideoUrl = currentCleanUrl
                    autoRetriedVideoId = ""
                    hasError = false
                    isBuffering = true
                    isFirstFrameRendered = false
                    isPausedByUser = false
                    try {
                        player.setMediaItem(MediaItem.fromUri(currentCleanUrl))
                        player.prepare()
                        player.playWhenReady = isScreenActive
                    } catch (t: Throwable) {
                        AppSafety.rethrowIfCancellation(t)
                        Log.e("TikTokFeed", "Error preparing video", t)
                        hasError = true
                        isBuffering = false
                    }
                }
            }

            LaunchedEffect(isScreenActive, isPausedByUser, hasError, loadedVideoUrl, currentVideo?.id, sharedPlayer) {
                val player = sharedPlayer ?: return@LaunchedEffect
                try {
                    if (isScreenActive && currentVideo != null && !isPausedByUser && !hasError && loadedVideoUrl.isNotBlank()) {
                        player.playWhenReady = true
                        player.play()
                    } else {
                        player.playWhenReady = false
                        player.pause()
                    }
                } catch (_: Exception) {}
            }

            VerticalPager(
                state = pagerState,
                beyondViewportPageCount = 1,
                key = { page -> feedPages.getOrNull(page)?.pageKey ?: page },
                modifier = Modifier.fillMaxSize()
            ) { page ->
                when (val entry = feedPages.getOrNull(page)) {
                    is FeedPageEntry.AdItem -> {
                        val isCurrentPage = pagerState.currentPage == page
                        FeedSponsoredAdPage(
                            adsConfig = adsConfig,
                            slotIndex = entry.slotIndex,
                            isActivePage = isScreenActive && isCurrentPage,
                            onSkipToNextClip = {
                                scope.launch {
                                    if (pagerState.currentPage == page) {
                                        val targetPage = when {
                                            page + 1 < feedPages.size -> page + 1
                                            feedPages.size > 1 -> 0
                                            else -> page
                                        }
                                        if (targetPage != page) {
                                            runCatching { pagerState.animateScrollToPage(targetPage) }
                                        }
                                    }
                                }
                            },
                            onWatchRewardedAd = onWatchRewardedAd
                        )
                    }
                    is FeedPageEntry.VideoItem -> {
                        val video = entry.video
                        val isCurrentPage = pagerState.currentPage == page
                        val isFollowing = followingUserIds.contains(video.userId)

                        TikTokVideoPageItem(
                            video = video,
                            nowMillis = currentNowMillis,
                            isScreenActive = isScreenActive,
                            isCurrentPage = isCurrentPage,
                            sharedPlayer = sharedPlayer,
                            isFirstFrameRendered = isCurrentPage && isFirstFrameRendered && loadedVideoId == video.id,
                            isBuffering = isCurrentPage && isBuffering && loadedVideoId == video.id,
                            hasError = isCurrentPage && hasError && loadedVideoId == video.id,
                            isPausedByUser = isCurrentPage && isPausedByUser,
                            isOwnVideo = currentUserId.isNotBlank() && video.userId == currentUserId,
                            isFollowing = isFollowing,
                            onTogglePlayPause = {
                                val player = sharedPlayer
                                if (hasError && loadedVideoUrl.isNotBlank() && player != null) {
                                    hasError = false
                                    isBuffering = true
                                    try {
                                        player.setMediaItem(MediaItem.fromUri(loadedVideoUrl))
                                        player.prepare()
                                        player.playWhenReady = true
                                    } catch (_: Exception) {
                                        hasError = true
                                    }
                                } else {
                                    isPausedByUser = !isPausedByUser
                                }
                            },
                            onUserAvatarClick = { onUserAvatarClick(video.userId) },
                            onToggleLike = { onToggleLike(video.id) },
                            onToggleSave = { onToggleSave(video.id) },
                            onToggleFollow = { onToggleFollow(video.userId) },
                            onCommentClick = { activeCommentVideo = video },
                            onShareClick = { activeShareVideo = video }
                        )
                    }
                    null -> Unit
                }
            }
        }

        // Original Aurora Top Navigation Header (Segmented Frosted Pill Switcher)
        if (showTopTabs) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = AuroraMidnightSurface.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, AuroraBorderSlate.copy(alpha = 0.75f))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(AuroraEmerald)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Clips",
                            fontFamily = OutfitFontFamily,
                            color = AuroraIvory,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = AuroraMidnightSurface.copy(alpha = 0.78f),
                    border = BorderStroke(1.dp, AuroraBorderSlate.copy(alpha = 0.85f))
                ) {
                    Row(
                        modifier = Modifier.padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val tabs = listOf(0 to "My Circle", 1 to "Discover")
                        tabs.forEach { (idx, title) ->
                            val isSelected = selectedFeedTab == idx
                            Surface(
                                onClick = { selectedFeedTab = idx },
                                shape = RoundedCornerShape(20.dp),
                                color = if (isSelected) AuroraEmerald else Color.Transparent
                            ) {
                                Text(
                                    text = title,
                                    fontFamily = OutfitFontFamily,
                                    color = if (isSelected) Color(0xFF042117) else AuroraIvory.copy(alpha = 0.85f),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }

                Surface(
                    onClick = onSearchClick,
                    shape = CircleShape,
                    color = AuroraMidnightSurface.copy(alpha = 0.78f),
                    border = BorderStroke(1.dp, AuroraBorderSlate.copy(alpha = 0.85f)),
                    modifier = Modifier
                        .size(42.dp)
                        .testTag("feed_search_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search",
                            tint = AuroraIvory,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // Upload Progress Overlay
        uploadProgress?.let { progress ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(top = 56.dp, start = 16.dp, end = 16.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = TikTokElevatedSurface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Uploading video...", color = TikTokWhite, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text("$progress%", color = TikTokCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { progress / 100f },
                            modifier = Modifier.fillMaxWidth().height(4.dp),
                            color = TikTokCyan,
                            trackColor = TikTokDividerGray
                        )
                    }
                }
            }
        }

        activeCommentVideo?.let { commentVideo ->
            val liveCommentVideo = remember(commentVideo.id, videos) {
                videos.firstOrNull { it.id == commentVideo.id } ?: commentVideo
            }
            VideoCommentsBottomSheet(
                video = liveCommentVideo,
                commentsFlow = observeComments(liveCommentVideo.id),
                onAddComment = { text -> onAddComment(liveCommentVideo.id, text) },
                onDismiss = { activeCommentVideo = null }
            )
        }

        activeShareVideo?.let { shareVideo ->
            val liveShareVideo = remember(shareVideo.id, videos) {
                videos.firstOrNull { it.id == shareVideo.id } ?: shareVideo
            }
            VideoShareAndMoreBottomSheet(
                video = liveShareVideo,
                adsConfig = adsConfig,
                isOwnVideo = currentUserId.isNotBlank() && liveShareVideo.userId == currentUserId,
                onToggleRepost = {
                    onToggleRepost(liveShareVideo.id)
                    activeShareVideo = null
                },
                onTogglePin = {
                    onTogglePinVideo(liveShareVideo.id, !liveShareVideo.isPinned)
                    activeShareVideo = null
                },
                onDelete = {
                    onDeleteVideo(liveShareVideo.id)
                    activeShareVideo = null
                },
                onReport = { reason ->
                    onReportVideo(liveShareVideo.id, liveShareVideo.userId, reason)
                    activeShareVideo = null
                },
                onBlock = {
                    onBlockUser(liveShareVideo.userId, liveShareVideo.username)
                    activeShareVideo = null
                },
                onDismiss = { activeShareVideo = null }
            )
        }
    }
}

@Composable
private fun TikTokVideoPageItem(
    video: VideoPost,
    nowMillis: Long,
    isScreenActive: Boolean,
    isCurrentPage: Boolean,
    sharedPlayer: androidx.media3.exoplayer.ExoPlayer?,
    isFirstFrameRendered: Boolean,
    isBuffering: Boolean,
    hasError: Boolean,
    isPausedByUser: Boolean,
    isOwnVideo: Boolean,
    isFollowing: Boolean,
    onTogglePlayPause: () -> Unit,
    onUserAvatarClick: () -> Unit,
    onToggleLike: () -> Unit,
    onToggleSave: () -> Unit,
    onToggleFollow: () -> Unit,
    onCommentClick: () -> Unit,
    onShareClick: () -> Unit
) {
    val context = LocalContext.current
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(TikTokBlack)
            .clickable(
                interactionSource = interactionSource,
                indication = null
            ) {
                if (isCurrentPage) onTogglePlayPause()
            }
    ) {
        if (isScreenActive && isCurrentPage && !hasError && sharedPlayer != null) {
            AndroidView(
                factory = { ctx ->
                    AppSafety.createSafePlayerView(ctx).apply {
                        player = sharedPlayer
                    }
                },
                update = { view ->
                    runCatching {
                        if (view.player !== sharedPlayer) {
                            view.player = sharedPlayer
                        }
                    }
                },
                onRelease = { view ->
                    runCatching { view.player = null }
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        if (!isCurrentPage || !isFirstFrameRendered || hasError) {
            AsyncImage(
                model = remember(video.thumbnailUrl, video.userAvatar) {
                    ImageRequest.Builder(context)
                        .data(video.thumbnailUrl.ifBlank { video.userAvatar })
                        .size(720, 1280)
                        .crossfade(false)
                        .build()
                },
                contentDescription = "Video thumbnail",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        if (isCurrentPage && isBuffering && !isFirstFrameRendered && !hasError) {
            CircularProgressIndicator(
                color = TikTokWhite.copy(alpha = 0.85f),
                strokeWidth = 2.5.dp,
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(36.dp)
            )
        }

        if (isCurrentPage && (isPausedByUser || hasError)) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.45f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = if (hasError) "Tap to retry" else "Play",
                    tint = TikTokWhite.copy(alpha = 0.9f),
                    modifier = Modifier.size(38.dp)
                )
            }
        }

        // Subtle bottom readability gradient
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(240.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color(0xCC060A12))
                    )
                )
        )

        // Original Bottom-Left Creator & Audio Chip Card (distinct from TikTok layout)
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(start = 14.dp, end = 88.dp, bottom = 18.dp)
        ) {
            if (video.boostExpiresAt > nowMillis) {
                Surface(
                    color = AuroraAmberGold.copy(alpha = 0.24f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(0.8.dp, AuroraAmberGold.copy(alpha = 0.5f)),
                    modifier = Modifier.padding(bottom = 8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Bolt,
                            contentDescription = "Spotlight Boost",
                            tint = AuroraAmberGold,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "Spotlight",
                            color = AuroraAmberGold,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = 8.dp)
            ) {
                AsyncImage(
                    model = remember(video.userAvatar, video.thumbnailUrl) {
                        ImageRequest.Builder(context)
                            .data(video.userAvatar.ifBlank { video.thumbnailUrl })
                            .size(140)
                            .build()
                    },
                    contentDescription = "Creator avatar",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.5.dp, AuroraEmerald, RoundedCornerShape(12.dp))
                        .clickable { onUserAvatarClick() }
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f, fill = false)) {
                    Text(
                        text = "@${video.username.ifBlank { "creator" }}",
                        fontFamily = OutfitFontFamily,
                        color = AuroraIvory,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.clickable { onUserAvatarClick() }
                    )
                    Text(
                        text = "${formatCount(video.viewsCount)} views",
                        color = AuroraIvory.copy(alpha = 0.7f),
                        fontSize = 11.sp
                    )
                }
                if (!isOwnVideo && !isFollowing && video.userId.isNotBlank()) {
                    Spacer(modifier = Modifier.width(10.dp))
                    Surface(
                        onClick = onToggleFollow,
                        shape = RoundedCornerShape(14.dp),
                        color = AuroraEmerald,
                        modifier = Modifier.testTag("feed_follow_button_${video.id}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Follow creator",
                                tint = Color(0xFF042117),
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(
                                text = "Follow",
                                color = Color(0xFF042117),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            if (video.caption.isNotBlank()) {
                Text(
                    text = video.caption,
                    color = AuroraIvory,
                    fontSize = 14.sp,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 19.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = AuroraMidnightSurface.copy(alpha = 0.65f),
                border = BorderStroke(0.8.dp, AuroraEmerald.copy(alpha = 0.35f))
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.MusicNote,
                        contentDescription = null,
                        tint = AuroraEmerald,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = video.soundName.ifBlank { "Original Audio - @${video.username}" },
                        color = AuroraIvory,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Original Frosted Glass Vertical Action Capsule on Right Edge
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = AuroraMidnightSurface.copy(alpha = 0.68f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(end = 12.dp, bottom = 18.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FeedSideActionButton(
                    icon = Icons.Default.Favorite,
                    label = formatCount(video.likesCount),
                    tint = if (video.isLikedByMe) AuroraCoral else AuroraIvory,
                    isHighlighted = video.isLikedByMe,
                    testTag = "feed_like_button_${video.id}",
                    onClick = onToggleLike
                )

                FeedSideActionButton(
                    icon = Icons.Default.Comment,
                    label = formatCount(video.commentsCount),
                    tint = AuroraIvory,
                    testTag = "feed_comment_button_${video.id}",
                    onClick = {
                        if (video.allowComments) {
                            onCommentClick()
                        } else {
                            AppSafety.safeToast(context, "Replies are turned off for this clip")
                        }
                    }
                )

                FeedSideActionButton(
                    icon = Icons.Default.Bookmark,
                    label = if (video.isSavedByMe) "Saved" else "Save",
                    tint = if (video.isSavedByMe) AuroraAmberGold else AuroraIvory,
                    isHighlighted = video.isSavedByMe,
                    testTag = "feed_save_button_${video.id}",
                    onClick = onToggleSave
                )

                FeedSideActionButton(
                    icon = Icons.Default.Share,
                    label = "Share",
                    tint = AuroraEmerald,
                    testTag = "feed_share_button_${video.id}",
                    onClick = onShareClick
                )
            }
        }
    }
}

@Composable
private fun FeedSideActionButton(
    icon: ImageVector,
    label: String,
    tint: Color,
    isHighlighted: Boolean = false,
    testTag: String = "",
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .padding(horizontal = 4.dp, vertical = 2.dp)
            .let { if (testTag.isNotBlank()) it.testTag(testTag) else it }
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(if (isHighlighted) tint.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.08f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(21.dp)
            )
        }
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            color = AuroraIvory,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VideoCommentsBottomSheet(
    video: VideoPost,
    commentsFlow: Flow<List<VideoComment>>,
    onAddComment: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val comments by commentsFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    var commentText by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = TikTokDarkSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .windowInsetsPadding(WindowInsets.navigationBars)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${formatCount(maxOf(video.commentsCount, comments.size.toLong()))} Comments",
                    color = TikTokWhite,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close comments", tint = TikTokWhite)
                }
            }

            HorizontalDivider(color = TikTokDividerGray)

            if (comments.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No comments yet. Be the first to comment!",
                        color = TikTokMutedGray,
                        fontSize = 13.sp
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(280.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(vertical = 12.dp)
                ) {
                    itemsIndexed(comments, key = { idx, item -> "comment_${idx}_${item.id}" }) { _, item ->
                        Row(
                            verticalAlignment = Alignment.Top,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            AsyncImage(
                                model = item.userAvatar,
                                contentDescription = item.username,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(TikTokElevatedSurface)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "@${item.username.ifBlank { "creator" }}",
                                    color = TikTokMutedGray,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = item.text,
                                    color = TikTokWhite,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = commentText,
                    onValueChange = { commentText = it },
                    placeholder = { Text("Add comment...", color = TikTokMutedGray, fontSize = 13.sp) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TikTokWhite,
                        unfocusedTextColor = TikTokWhite,
                        focusedContainerColor = TikTokElevatedSurface,
                        unfocusedContainerColor = TikTokElevatedSurface,
                        focusedBorderColor = TikTokCyan,
                        unfocusedBorderColor = Color.Transparent
                    ),
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(
                    onClick = {
                        val trimmedComment = commentText.trim()
                        if (trimmedComment.isNotBlank()) {
                            onAddComment(trimmedComment)
                            commentText = ""
                        }
                    },
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(TikTokRed)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Send comment",
                        tint = TikTokWhite,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VideoShareAndMoreBottomSheet(
    video: VideoPost,
    adsConfig: AdsConfig,
    isOwnVideo: Boolean,
    onToggleRepost: () -> Unit,
    onTogglePin: () -> Unit,
    onDelete: () -> Unit,
    onReport: (String) -> Unit,
    onBlock: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showReportReasons by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = TikTokDarkSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 18.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Share & Options",
                color = TikTokWhite,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(4.dp))

            ShareOptionRow(
                icon = Icons.Default.Repeat,
                title = if (video.isReposted) "Remove Repost" else "Repost Video (${formatCount(video.repostsCount)})",
                tint = if (video.isReposted) TikTokVipGold else TikTokCyan,
                onClick = onToggleRepost
            )

            ShareOptionRow(
                icon = Icons.Default.Share,
                title = "Share via Apps",
                tint = TikTokWhite,
                onClick = {
                    val sendIntent = Intent().apply {
                        action = Intent.ACTION_SEND
                        putExtra(
                            Intent.EXTRA_TEXT,
                            "Watch @${video.username.ifBlank { "creator" }} on Vibza: ${video.caption}\n${PlayStoreLinkHelper.buildPlayStoreClipShareUrl(video.id)}"
                        )
                        type = "text/plain"
                    }
                    AppSafety.safeStartActivity(
                        context,
                        Intent.createChooser(sendIntent, "Share Clip").apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        },
                        "Unable to open share dialog."
                    )
                    onDismiss()
                }
            )

            ShareOptionRow(
                icon = Icons.Default.ContentCopy,
                title = "Copy Clip Link",
                tint = TikTokWhite,
                onClick = {
                    if (!AppSafety.safeCopyToClipboard(
                            context,
                            "Vibza Clip",
                            PlayStoreLinkHelper.buildPlayStoreClipShareUrl(video.id),
                            "Vibza clip link copied!"
                        )
                    ) {
                        AppSafety.safeToast(context, "Could not copy link.")
                    }
                    onDismiss()
                }
            )

            ShareOptionRow(
                icon = Icons.Default.Person,
                title = "Copy App Link",
                tint = TikTokWhite,
                onClick = {
                    if (!AppSafety.safeCopyToClipboard(
                            context,
                            "Vibza APKPure",
                            PlayStoreLinkHelper.APP_STORE_URL,
                            "Vibza APKPure link copied!"
                        )
                    ) {
                        AppSafety.safeToast(context, "Could not copy link.")
                    }
                    onDismiss()
                }
            )

            if (isOwnVideo) {
                ShareOptionRow(
                    icon = Icons.Default.PushPin,
                    title = if (video.isPinned) "Unpin from Profile" else "Pin to Profile",
                    tint = TikTokCyan,
                    onClick = onTogglePin
                )
                ShareOptionRow(
                    icon = Icons.Default.Delete,
                    title = "Delete Video",
                    tint = TikTokRed,
                    onClick = { showDeleteConfirm = true }
                )
            } else {
                ShareOptionRow(
                    icon = Icons.Default.Flag,
                    title = "Report Video",
                    tint = TikTokRed,
                    onClick = { showReportReasons = !showReportReasons }
                )
                if (showReportReasons) {
                    listOf(
                        "Spam or misleading",
                        "Harassment or hate speech",
                        "Violence or dangerous acts",
                        "Inappropriate content"
                    ).forEach { reason ->
                        Surface(
                            onClick = { onReport(reason) },
                            shape = RoundedCornerShape(8.dp),
                            color = TikTokElevatedSurface,
                            modifier = Modifier.fillMaxWidth().padding(start = 24.dp)
                        ) {
                            Text(
                                text = reason,
                                color = TikTokWhite,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
                ShareOptionRow(
                    icon = Icons.Default.Block,
                    title = "Block @${video.username.ifBlank { "creator" }}",
                    tint = TikTokRed,
                    onClick = onBlock
                )
            }
            InlineSponsoredAdCard(
                adsConfig = adsConfig,
                slotIndex = 0,
                placementLabel = "Share Options Ad",
                modifier = Modifier.padding(top = 4.dp)
            )
            Spacer(Modifier.height(14.dp))
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = TikTokDarkSurface,
            titleContentColor = TikTokWhite,
            textContentColor = TikTokMutedGray,
            title = { Text("Delete Clip?") },
            text = { Text("This will permanently remove your clip from Vibza.") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    onDelete()
                }) {
                    Text("Delete", color = TikTokRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel", color = TikTokWhite)
                }
            }
        )
    }
}

@Composable
private fun ShareOptionRow(
    icon: ImageVector,
    title: String,
    tint: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = TikTokElevatedSurface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(imageVector = icon, contentDescription = title, tint = tint, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(12.dp))
            Text(text = title, color = TikTokWhite, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

