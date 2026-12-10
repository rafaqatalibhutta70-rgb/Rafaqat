package com.rafaqat.tok.ui.friends

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Comment
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.rafaqat.tok.config.PlayStoreLinkHelper
import com.rafaqat.tok.data.model.AdsConfig
import com.rafaqat.tok.data.model.RafaqatUser
import com.rafaqat.tok.data.model.VideoComment
import com.rafaqat.tok.data.model.VideoPost
import com.rafaqat.tok.data.repository.formatCount
import com.rafaqat.tok.safety.AppSafety
import com.rafaqat.tok.ui.components.InlineFollowAdCard
import com.rafaqat.tok.ui.components.InlineSponsoredAdCard
import com.rafaqat.tok.ui.feed.VideoCommentsBottomSheet
import com.rafaqat.tok.ui.feed.VideoPlayerSupport
import com.rafaqat.tok.ui.theme.AuroraAmberGold
import com.rafaqat.tok.ui.theme.AuroraBorderSlate
import com.rafaqat.tok.ui.theme.AuroraCardSurface
import com.rafaqat.tok.ui.theme.AuroraEmerald
import com.rafaqat.tok.ui.theme.AuroraIvory
import com.rafaqat.tok.ui.theme.AuroraMidnightSurface
import com.rafaqat.tok.ui.theme.AuroraObsidian
import com.rafaqat.tok.ui.theme.OutfitFontFamily
import com.rafaqat.tok.ui.theme.TikTokBlack
import com.rafaqat.tok.ui.theme.TikTokCardGray
import com.rafaqat.tok.ui.theme.TikTokCyan
import com.rafaqat.tok.ui.theme.TikTokDividerGray
import com.rafaqat.tok.ui.theme.TikTokElevatedSurface
import com.rafaqat.tok.ui.theme.TikTokMutedGray
import com.rafaqat.tok.ui.theme.TikTokRed
import com.rafaqat.tok.ui.theme.TikTokWhite
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

private sealed interface FollowStripEntry {
    val entryKey: String
    data class Creator(val user: RafaqatUser) : FollowStripEntry {
        override val entryKey: String = "creator_${user.uid}"
    }
    data class AdSlot(val slotIndex: Int) : FollowStripEntry {
        override val entryKey: String = "follow_ad_$slotIndex"
    }
}

private sealed interface FriendFeedEntry {
    val entryKey: String
    data class Post(val post: VideoPost) : FriendFeedEntry {
        override val entryKey: String = "post_${post.id}"
    }
    data class AdSlot(val slotIndex: Int) : FriendFeedEntry {
        override val entryKey: String = "friends_post_ad_$slotIndex"
    }
}

@Composable
fun TikTokFriendsScreen(
    currentUser: RafaqatUser,
    suggestedUsers: List<RafaqatUser> = emptyList(),
    followingUserIds: Set<String> = emptySet(),
    friendsPosts: List<VideoPost> = emptyList(),
    isScreenActive: Boolean = true,
    adsConfig: AdsConfig = AdsConfig(),
    onUserClick: (String) -> Unit = {},
    onToggleFollow: (String) -> Unit = {},
    onToggleLike: (String) -> Unit = {},
    onVideoViewed: (String) -> Unit = {},
    observeComments: (String) -> Flow<List<VideoComment>> = { flowOf(emptyList()) },
    onAddComment: (String, String) -> Unit = { _, _ -> },
    onRefreshCreators: () -> Unit = {},
    onSearchClick: () -> Unit = {}
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var activePlayingPostId by remember { mutableStateOf<String?>(null) }
    var isUserPaused by remember { mutableStateOf(false) }
    var isFirstFrameRendered by remember { mutableStateOf(false) }
    var isBuffering by remember { mutableStateOf(false) }
    var hasPlaybackError by remember { mutableStateOf(false) }
    var autoRetriedPostId by remember { mutableStateOf("") }
    var activeCommentsPost by remember { mutableStateOf<VideoPost?>(null) }
    val recordedViewsThisFriends = remember { mutableSetOf<String>() }
    val currentNowMillis by produceState(initialValue = System.currentTimeMillis()) {
        while (true) {
            delay(60_000L)
            value = System.currentTimeMillis()
        }
    }

    val latestIsScreenActive by rememberUpdatedState(isScreenActive)
    val latestActivePlayingPostId by rememberUpdatedState(activePlayingPostId)
    val latestIsUserPaused by rememberUpdatedState(isUserPaused)
    val latestHasPlaybackError by rememberUpdatedState(hasPlaybackError)
    val latestOnVideoViewed by rememberUpdatedState(onVideoViewed)

    val hasFriendsPosts = friendsPosts.isNotEmpty()
    var sharedExoPlayer by remember { mutableStateOf<androidx.media3.exoplayer.ExoPlayer?>(null) }

    LaunchedEffect(friendsPosts, isScreenActive, sharedExoPlayer) {
        val player = sharedExoPlayer
        if (!isScreenActive || friendsPosts.isEmpty()) {
            player?.let { p ->
                try {
                    p.playWhenReady = false
                    p.stop()
                    p.clearMediaItems()
                } catch (_: Exception) {}
            }
        } else if (activePlayingPostId == null) {
            activePlayingPostId = friendsPosts.first().id
        } else if (friendsPosts.none { it.id == activePlayingPostId }) {
            activePlayingPostId = friendsPosts.firstOrNull()?.id
        }
    }

    val activePost = remember(activePlayingPostId, friendsPosts) {
        friendsPosts.firstOrNull { it.id == activePlayingPostId }
    }

    LaunchedEffect(activePost?.id, activePost?.videoUrl, isScreenActive, sharedExoPlayer) {
        val player = sharedExoPlayer
        val target = activePost
        if (target == null || !isScreenActive || player == null) {
            player?.let { p ->
                try {
                    p.playWhenReady = false
                    p.stop()
                    p.clearMediaItems()
                } catch (_: Exception) {}
            }
            isBuffering = false
            isFirstFrameRendered = false
            return@LaunchedEffect
        }
        val cleanUrl = target.videoUrl.trim().let { raw ->
            if (raw.startsWith("http://")) raw.replaceFirst("http://", "https://") else raw
        }
        if (cleanUrl.isBlank()) return@LaunchedEffect
        isFirstFrameRendered = false
        hasPlaybackError = false
        isBuffering = true
        isUserPaused = false
        try {
            player.setMediaItem(MediaItem.fromUri(cleanUrl))
            player.prepare()
            player.playWhenReady = true
        } catch (_: Exception) {
            hasPlaybackError = true
            isBuffering = false
        }
    }

    DisposableEffect(isScreenActive, hasFriendsPosts, lifecycleOwner) {
        if (!isScreenActive || !hasFriendsPosts) {
            sharedExoPlayer = null
            isBuffering = false
            isFirstFrameRendered = false
            onDispose {}
        } else {
            val created = VideoPlayerSupport.tryBuildFastExoPlayer(context, repeatOne = true)
            sharedExoPlayer = created
            val playerListener = object : Player.Listener {
                override fun onPlaybackStateChanged(playbackState: Int) {
                    isBuffering = playbackState == Player.STATE_BUFFERING
                    if (playbackState == Player.STATE_READY) {
                        hasPlaybackError = false
                        val vid = latestActivePlayingPostId
                        if (latestIsScreenActive && !vid.isNullOrBlank() && recordedViewsThisFriends.add(vid)) {
                            latestOnVideoViewed(vid)
                        }
                    }
                }

                override fun onRenderedFirstFrame() {
                    isFirstFrameRendered = true
                    isBuffering = false
                }

                override fun onPlayerError(error: PlaybackException) {
                    val postId = latestActivePlayingPostId.orEmpty()
                    val cleanUrl = friendsPosts.firstOrNull { it.id == postId }?.videoUrl?.trim()?.let { raw ->
                        if (raw.startsWith("http://")) raw.replaceFirst("http://", "https://") else raw
                    }.orEmpty()
                    if (latestIsScreenActive && postId.isNotBlank() && cleanUrl.isNotBlank() && autoRetriedPostId != postId) {
                        autoRetriedPostId = postId
                        hasPlaybackError = false
                        isBuffering = true
                        val retried = runCatching {
                            created?.stop()
                            created?.setMediaItem(MediaItem.fromUri(cleanUrl))
                            created?.prepare()
                            created?.playWhenReady = !latestIsUserPaused
                        }.isSuccess
                        if (!retried) {
                            hasPlaybackError = true
                            isBuffering = false
                        }
                    } else {
                        hasPlaybackError = true
                        isBuffering = false
                    }
                }
            }
            created?.addListener(playerListener)

            val lifecycleObserver = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_PAUSE -> {
                        try {
                            created?.pause()
                        } catch (_: Exception) {}
                    }
                    Lifecycle.Event.ON_STOP -> {
                        try {
                            created?.playWhenReady = false
                            created?.stop()
                        } catch (_: Exception) {}
                    }
                    Lifecycle.Event.ON_RESUME -> {
                        if (latestIsScreenActive && latestActivePlayingPostId != null && !latestIsUserPaused && !latestHasPlaybackError) {
                            try {
                                if (created?.playbackState == Player.STATE_IDLE) {
                                    created.prepare()
                                }
                                created?.playWhenReady = true
                                created?.play()
                            } catch (_: Exception) {}
                        }
                    }
                    else -> {}
                }
            }
            lifecycleOwner.lifecycle.addObserver(lifecycleObserver)

            onDispose {
                lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
                created?.removeListener(playerListener)
                if (sharedExoPlayer === created) {
                    sharedExoPlayer = null
                }
                VideoPlayerSupport.releaseSafely(created)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(TikTokBlack)
            .windowInsetsPadding(WindowInsets.statusBars)
            .testTag("tiktok_friends_screen")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Creator Circle",
                        fontFamily = OutfitFontFamily,
                        color = AuroraIvory,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = AuroraEmerald.copy(alpha = 0.16f),
                        border = BorderStroke(0.8.dp, AuroraEmerald.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = "${followingUserIds.size}",
                            color = AuroraEmerald,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        onClick = onSearchClick,
                        shape = CircleShape,
                        color = AuroraCardSurface,
                        border = BorderStroke(1.dp, AuroraBorderSlate),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.PersonAdd,
                                contentDescription = "Find Creators",
                                tint = AuroraIvory,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                    Surface(
                        onClick = onSearchClick,
                        shape = CircleShape,
                        color = AuroraCardSurface,
                        border = BorderStroke(1.dp, AuroraBorderSlate),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Search",
                                tint = AuroraEmerald,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }

            val friendFeedEntries = remember(friendsPosts, adsConfig.isEnabled, adsConfig.optionAdInterval) {
                val interval = adsConfig.optionAdInterval.coerceAtLeast(1)
                val list = mutableListOf<FriendFeedEntry>()
                var adSlot = 0
                friendsPosts
                    .filter { it.id.isNotBlank() }
                    .distinctBy { it.id }
                    .forEachIndexed { idx, post ->
                        list.add(FriendFeedEntry.Post(post))
                        if (adsConfig.isEnabled && (idx + 1) % interval == 0) {
                            list.add(FriendFeedEntry.AdSlot(adSlot++))
                        }
                    }
                list
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 80.dp)
            ) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = AuroraCardSurface),
                        border = BorderStroke(1.dp, AuroraBorderSlate),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        Brush.linearGradient(listOf(AuroraEmerald.copy(alpha = 0.25f), AuroraAmberGold.copy(alpha = 0.2f)))
                                    )
                                    .border(1.dp, AuroraEmerald.copy(alpha = 0.5f), RoundedCornerShape(14.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Contacts,
                                    contentDescription = "Creators",
                                    tint = AuroraEmerald,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Discover Creators",
                                    fontFamily = OutfitFontFamily,
                                    color = AuroraIvory,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${suggestedUsers.size} active creators • In Circle ${followingUserIds.size}",
                                    color = TikTokMutedGray,
                                    fontSize = 11.sp
                                )
                            }
                            Button(
                                onClick = onRefreshCreators,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = AuroraEmerald,
                                    contentColor = Color(0xFF042117)
                                ),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                            ) {
                                Text("Refresh", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                item {
                    Text(
                        text = "Creators on Vibza",
                        fontFamily = OutfitFontFamily,
                        color = TikTokMutedGray,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    )
                    if (suggestedUsers.isEmpty()) {
                        Text(
                            text = "No other creators found yet.",
                            color = TikTokMutedGray,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    } else {
                        val followEntries = remember(suggestedUsers, adsConfig.isEnabled, adsConfig.followAdInterval) {
                            val interval = adsConfig.followAdInterval.coerceAtLeast(1)
                            val list = mutableListOf<FollowStripEntry>()
                            var adSlot = 0
                            suggestedUsers
                                .filter { it.uid.isNotBlank() }
                                .distinctBy { it.uid }
                                .forEachIndexed { idx, creator ->
                                    list.add(FollowStripEntry.Creator(creator))
                                    if (adsConfig.isEnabled && (idx + 1) % interval == 0) {
                                        list.add(FollowStripEntry.AdSlot(adSlot++))
                                    }
                                }
                            list
                        }
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            itemsIndexed(followEntries, key = { idx, entry -> "${idx}_${entry.entryKey}" }) { _, entry ->
                                when (entry) {
                                    is FollowStripEntry.AdSlot -> {
                                        InlineFollowAdCard(
                                            adsConfig = adsConfig,
                                            slotIndex = entry.slotIndex
                                        )
                                    }
                                    is FollowStripEntry.Creator -> {
                                        val userItem = entry.user
                                        val isFollowed = followingUserIds.contains(userItem.uid)
                                        val displayName = userItem.displayName.ifBlank { userItem.name.ifBlank { "Creator" } }
                                        val avatar = userItem.avatarUrl.ifBlank { userItem.photoUrl }
                                        Card(
                                            colors = CardDefaults.cardColors(containerColor = AuroraMidnightSurface),
                                            border = BorderStroke(1.dp, AuroraBorderSlate),
                                            shape = RoundedCornerShape(16.dp),
                                            modifier = Modifier
                                                .width(144.dp)
                                                .clickable { onUserClick(userItem.uid) }
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(12.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                val isUserOnline = currentUser.privacySettings.activityStatus &&
                                                    userItem.privacySettings.activityStatus &&
                                                    userItem.lastActiveAt > 0L &&
                                                    (currentNowMillis - userItem.lastActiveAt) < 5 * 60_000L
                                                Box(contentAlignment = Alignment.BottomEnd) {
                                                    AsyncImage(
                                                        model = ImageRequest.Builder(context)
                                                            .data(avatar)
                                                            .size(160)
                                                            .crossfade(false)
                                                            .build(),
                                                        contentDescription = displayName,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier
                                                            .size(54.dp)
                                                            .clip(RoundedCornerShape(18.dp))
                                                            .border(1.2.dp, AuroraEmerald.copy(alpha = 0.65f), RoundedCornerShape(18.dp))
                                                    )
                                                    if (isUserOnline) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(13.dp)
                                                                .clip(CircleShape)
                                                                .background(AuroraEmerald)
                                                                .border(2.dp, AuroraMidnightSurface, CircleShape)
                                                        )
                                                    }
                                                }
                                                Spacer(modifier = Modifier.height(8.dp))
                                                Text(
                                                    text = displayName,
                                                    fontFamily = OutfitFontFamily,
                                                    color = AuroraIvory,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "${formatCount(userItem.followersCount)} followers",
                                                    color = TikTokMutedGray,
                                                    fontSize = 10.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Spacer(modifier = Modifier.height(8.dp))
                                                Button(
                                                    onClick = { onToggleFollow(userItem.uid) },
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = if (isFollowed) AuroraCardSurface else AuroraEmerald,
                                                        contentColor = if (isFollowed) AuroraIvory else Color(0xFF042117)
                                                    ),
                                                    shape = RoundedCornerShape(10.dp),
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                    modifier = Modifier.fillMaxWidth().height(32.dp)
                                                ) {
                                                    Text(
                                                        text = if (isFollowed) "In Circle" else "Follow",
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Circle Updates",
                        fontFamily = OutfitFontFamily,
                        color = TikTokMutedGray,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    )
                }

                if (friendsPosts.isEmpty()) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = AuroraCardSurface),
                            border = BorderStroke(1.dp, AuroraBorderSlate),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Default.GroupAdd,
                                    contentDescription = null,
                                    tint = AuroraEmerald,
                                    modifier = Modifier.size(44.dp)
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "No clips from your Circle yet",
                                    fontFamily = OutfitFontFamily,
                                    color = AuroraIvory,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Follow creators above or on Discover to see their real clips here.",
                                    color = TikTokMutedGray,
                                    fontSize = 12.sp,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                } else {
                    itemsIndexed(friendFeedEntries, key = { idx, entry -> "${idx}_${entry.entryKey}" }) { _, entry ->
                        when (entry) {
                            is FriendFeedEntry.AdSlot -> {
                                InlineSponsoredAdCard(
                                    adsConfig = adsConfig,
                                    slotIndex = entry.slotIndex,
                                    placementLabel = "Circle Feed Ad",
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                )
                            }
                            is FriendFeedEntry.Post -> {
                                val post = entry.post
                                val isActivePost = post.id == activePlayingPostId && isScreenActive
                                FriendPostCard(
                                    post = post,
                                    isActivePlayer = isActivePost,
                                    isPaused = isUserPaused,
                                    isBuffering = isActivePost && isBuffering,
                                    hasPlaybackError = isActivePost && hasPlaybackError,
                                    isFirstFrameRendered = isActivePost && isFirstFrameRendered,
                                    sharedExoPlayer = sharedExoPlayer,
                                    onVideoClick = {
                                        if (activePlayingPostId != post.id) {
                                            activePlayingPostId = post.id
                                            isUserPaused = false
                                            hasPlaybackError = false
                                        } else if (hasPlaybackError) {
                                            val cleanUrl = post.videoUrl.trim().let { raw ->
                                                if (raw.startsWith("http://")) raw.replaceFirst("http://", "https://") else raw
                                            }
                                            val player = sharedExoPlayer
                                            if (cleanUrl.isNotBlank() && player != null) {
                                                hasPlaybackError = false
                                                isBuffering = true
                                                try {
                                                    player.setMediaItem(MediaItem.fromUri(cleanUrl))
                                                    player.prepare()
                                                    player.playWhenReady = true
                                                } catch (_: Exception) {
                                                    hasPlaybackError = true
                                                    isBuffering = false
                                                }
                                            }
                                        } else {
                                            val player = sharedExoPlayer ?: return@FriendPostCard
                                            try {
                                                if (player.isPlaying) {
                                                    player.pause()
                                                    isUserPaused = true
                                                } else {
                                                    player.play()
                                                    isUserPaused = false
                                                }
                                            } catch (_: Exception) {}
                                        }
                                    },
                                    onUserClick = onUserClick,
                                    onToggleLike = { onToggleLike(post.id) },
                                    onCommentClick = {
                                        if (post.allowComments) {
                                            activeCommentsPost = post
                                        } else {
                                            AppSafety.safeToast(context, "Comments are turned off for this video")
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        activeCommentsPost?.let { targetPost ->
            val liveTarget = remember(targetPost.id, friendsPosts) {
                friendsPosts.firstOrNull { it.id == targetPost.id } ?: targetPost
            }
            VideoCommentsBottomSheet(
                video = liveTarget,
                commentsFlow = observeComments(liveTarget.id),
                onAddComment = { commentText -> onAddComment(liveTarget.id, commentText) },
                onDismiss = { activeCommentsPost = null }
            )
        }
    }
}

@Composable
private fun FriendPostCard(
    post: VideoPost,
    isActivePlayer: Boolean,
    isPaused: Boolean,
    isBuffering: Boolean,
    hasPlaybackError: Boolean,
    isFirstFrameRendered: Boolean,
    sharedExoPlayer: Player?,
    onVideoClick: () -> Unit,
    onUserClick: (String) -> Unit,
    onToggleLike: () -> Unit,
    onCommentClick: () -> Unit
) {
    val context = LocalContext.current

    Card(
        colors = CardDefaults.cardColors(containerColor = AuroraCardSurface),
        border = BorderStroke(1.dp, AuroraBorderSlate),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp)
                    .clickable { onUserClick(post.userId) },
                verticalAlignment = Alignment.CenterVertically
            ) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(post.userAvatar)
                        .size(128)
                        .crossfade(false)
                        .build(),
                    contentDescription = post.username,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .border(1.dp, AuroraEmerald.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "@${post.username.ifBlank { "creator" }}",
                            fontFamily = OutfitFontFamily,
                            color = AuroraIvory,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .background(AuroraEmerald.copy(alpha = 0.18f), RoundedCornerShape(6.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text("In Circle", color = AuroraEmerald, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Text(
                        text = "${formatCount(post.viewsCount)} views",
                        color = TikTokMutedGray,
                        fontSize = 11.sp
                    )
                }
            }

            if (post.caption.isNotBlank()) {
                Text(
                    text = post.caption,
                    color = TikTokWhite,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(380.dp)
                    .background(Color.Black)
                    .clickable { onVideoClick() },
                contentAlignment = Alignment.Center
            ) {
                if (isActivePlayer && !hasPlaybackError && sharedExoPlayer != null) {
                    AndroidView(
                        factory = { ctx ->
                            AppSafety.createSafePlayerView(ctx).apply {
                                player = sharedExoPlayer
                            }
                        },
                        update = { playerView ->
                            runCatching {
                                if (playerView.player !== sharedExoPlayer) {
                                    playerView.player = sharedExoPlayer
                                }
                            }
                        },
                        onRelease = { playerView ->
                            runCatching { playerView.player = null }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }

                if (!isActivePlayer || !isFirstFrameRendered || hasPlaybackError) {
                    if (post.thumbnailUrl.isNotBlank()) {
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(post.thumbnailUrl)
                                .size(640)
                                .crossfade(false)
                                .build(),
                            contentDescription = post.caption,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                if (isActivePlayer && isBuffering && !isFirstFrameRendered && !hasPlaybackError) {
                    CircularProgressIndicator(
                        color = TikTokWhite.copy(alpha = 0.85f),
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(34.dp)
                    )
                }

                if (!isActivePlayer || isPaused || hasPlaybackError) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.55f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = if (hasPlaybackError) "Retry video" else "Play video",
                            tint = TikTokWhite,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onToggleLike) {
                        Icon(
                            imageVector = if (post.isLikedByMe) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Like",
                            tint = if (post.isLikedByMe) TikTokRed else TikTokWhite,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Text(
                        text = formatCount(post.likesCount),
                        color = TikTokWhite,
                        fontSize = 13.sp
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    IconButton(onClick = onCommentClick) {
                        Icon(
                            imageVector = Icons.Default.Comment,
                            contentDescription = "Comments",
                            tint = TikTokWhite,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Text(
                        text = formatCount(post.commentsCount),
                        color = TikTokWhite,
                        fontSize = 13.sp
                    )
                }

                IconButton(
                    onClick = {
                        val sendIntent = Intent().apply {
                            action = Intent.ACTION_SEND
                            putExtra(
                                Intent.EXTRA_TEXT,
                                "Watch @${post.username.ifBlank { "creator" }}'s clip on Vibza: ${post.caption}\n${PlayStoreLinkHelper.buildPlayStoreClipShareUrl(post.id)}"
                            )
                            type = "text/plain"
                        }
                        AppSafety.safeStartActivity(
                            context,
                            Intent.createChooser(sendIntent, "Share Video").apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            },
                            "Unable to open share dialog."
                        )
                    }
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = "Share",
                        tint = TikTokWhite,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}
