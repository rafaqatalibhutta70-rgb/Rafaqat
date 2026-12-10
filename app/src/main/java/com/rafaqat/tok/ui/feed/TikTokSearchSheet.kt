package com.rafaqat.tok.ui.feed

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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.rafaqat.tok.data.model.AdsConfig
import com.rafaqat.tok.data.model.RafaqatUser
import com.rafaqat.tok.data.model.VideoPost
import com.rafaqat.tok.data.repository.formatCount
import com.rafaqat.tok.ui.components.InlineSponsoredAdCard
import com.rafaqat.tok.ui.theme.AuroraBorderSlate
import com.rafaqat.tok.ui.theme.AuroraEmerald
import com.rafaqat.tok.ui.theme.AuroraIvory
import com.rafaqat.tok.ui.theme.AuroraMidnightSurface
import com.rafaqat.tok.ui.theme.OutfitFontFamily
import com.rafaqat.tok.ui.theme.TikTokBlack
import com.rafaqat.tok.ui.theme.TikTokCardGray
import com.rafaqat.tok.ui.theme.TikTokCyan
import com.rafaqat.tok.ui.theme.TikTokDividerGray
import com.rafaqat.tok.ui.theme.TikTokElevatedSurface
import com.rafaqat.tok.ui.theme.TikTokMutedGray
import com.rafaqat.tok.ui.theme.TikTokRed
import com.rafaqat.tok.ui.theme.TikTokWhite

private sealed interface SearchVideoGridEntry {
    val entryKey: String
    data class Video(val video: VideoPost) : SearchVideoGridEntry {
        override val entryKey: String = "sv_${video.id}"
    }
    data class AdSlot(val slotIndex: Int) : SearchVideoGridEntry {
        override val entryKey: String = "sv_ad_$slotIndex"
    }
}

private sealed interface SearchCreatorEntry {
    val entryKey: String
    data class Creator(val user: RafaqatUser) : SearchCreatorEntry {
        override val entryKey: String = "sc_${user.uid}"
    }
    data class AdSlot(val slotIndex: Int) : SearchCreatorEntry {
        override val entryKey: String = "sc_ad_$slotIndex"
    }
}

@Composable
fun TikTokSearchSheet(
    videos: List<VideoPost>,
    users: List<RafaqatUser>,
    adsConfig: AdsConfig = AdsConfig(),
    onDismiss: () -> Unit,
    onVideoClick: (VideoPost) -> Unit,
    onUserClick: (String) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Videos, 1 = Creators

    val normalizedQuery = remember(query) { query.trim().lowercase() }

    val filteredVideos = remember(videos, normalizedQuery) {
        if (normalizedQuery.isEmpty()) {
            videos.take(30)
        } else {
            videos.filter { video ->
                video.caption.lowercase().contains(normalizedQuery) ||
                    video.username.lowercase().contains(normalizedQuery) ||
                    video.soundName.lowercase().contains(normalizedQuery)
            }
        }
    }

    val filteredUsers = remember(users, normalizedQuery) {
        if (normalizedQuery.isEmpty()) {
            users.take(30)
        } else {
            users.filter { user ->
                user.username.lowercase().contains(normalizedQuery) ||
                    user.displayName.lowercase().contains(normalizedQuery) ||
                    user.name.lowercase().contains(normalizedQuery) ||
                    user.bio.lowercase().contains(normalizedQuery)
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(TikTokBlack)
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Close search",
                        tint = TikTokWhite
                    )
                }
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = {
                        Text(
                            "Search videos, @creators, #tags, sounds...",
                            color = TikTokMutedGray,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = TikTokMutedGray,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Clear search",
                                    tint = TikTokMutedGray,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TikTokWhite,
                        unfocusedTextColor = TikTokWhite,
                        focusedBorderColor = TikTokCyan,
                        unfocusedBorderColor = TikTokCardGray
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("search_input")
                )
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = AuroraMidnightSurface,
                border = BorderStroke(1.dp, AuroraBorderSlate),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val searchTabs = listOf(
                        0 to "Clips (${filteredVideos.size})",
                        1 to "Creators (${filteredUsers.size})"
                    )
                    searchTabs.forEach { (idx, title) ->
                        val isSelected = selectedTab == idx
                        Surface(
                            onClick = { selectedTab = idx },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) AuroraEmerald else Color.Transparent,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(vertical = 9.dp)
                            ) {
                                Text(
                                    text = title,
                                    fontFamily = OutfitFontFamily,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) Color(0xFF042117) else AuroraIvory.copy(alpha = 0.78f)
                                )
                            }
                        }
                    }
                }
            }

            if (selectedTab == 0) {
                if (filteredVideos.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = "No matching videos found.",
                            color = TikTokMutedGray,
                            fontSize = 14.sp
                        )
                    }
                } else {
                    val videoGridEntries = remember(filteredVideos, adsConfig.isEnabled, adsConfig.optionAdInterval) {
                        val interval = adsConfig.optionAdInterval.coerceAtLeast(1)
                        val list = mutableListOf<SearchVideoGridEntry>()
                        var adSlot = 0
                        filteredVideos
                            .filter { it.id.isNotBlank() }
                            .distinctBy { it.id }
                            .forEachIndexed { idx, video ->
                                list.add(SearchVideoGridEntry.Video(video))
                                if (adsConfig.isEnabled && (idx + 1) % interval == 0) {
                                    list.add(SearchVideoGridEntry.AdSlot(adSlot++))
                                }
                            }
                        list
                    }
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        itemsIndexed(
                            items = videoGridEntries,
                            key = { idx, entry -> "${idx}_${entry.entryKey}" },
                            span = { _, entry ->
                                GridItemSpan(if (entry is SearchVideoGridEntry.AdSlot) maxLineSpan else 1)
                            }
                        ) { _, entry ->
                            when (entry) {
                                is SearchVideoGridEntry.AdSlot -> {
                                    InlineSponsoredAdCard(
                                        adsConfig = adsConfig,
                                        slotIndex = entry.slotIndex,
                                        placementLabel = "Search Videos Ad"
                                    )
                                }
                                is SearchVideoGridEntry.Video -> {
                                    val video = entry.video
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(0.66f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(TikTokCardGray)
                                    .border(0.8.dp, AuroraBorderSlate, RoundedCornerShape(14.dp))
                                    .clickable {
                                        onDismiss()
                                        onVideoClick(video)
                                    }
                            ) {
                                if (video.thumbnailUrl.isNotBlank()) {
                                    AsyncImage(
                                        model = video.thumbnailUrl,
                                        contentDescription = video.caption,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color.Black.copy(alpha = 0.25f))
                                )
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = "Play video",
                                    tint = TikTokWhite.copy(alpha = 0.85f),
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .size(36.dp)
                                )
                                Column(
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .fillMaxWidth()
                                        .background(Color.Black.copy(alpha = 0.58f))
                                        .padding(8.dp)
                                ) {
                                    Text(
                                        text = video.caption.ifBlank { "@${video.username}" },
                                        color = TikTokWhite,
                                        fontSize = 12.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "@${video.username}",
                                            color = TikTokCyan,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Default.Favorite,
                                                contentDescription = null,
                                                tint = TikTokRed,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Spacer(Modifier.width(3.dp))
                                            Text(
                                                text = formatCount(video.likesCount),
                                                color = TikTokWhite,
                                                fontSize = 11.sp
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
            } else {
                if (filteredUsers.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = "No matching creators found.",
                            color = TikTokMutedGray,
                            fontSize = 14.sp
                        )
                    }
                } else {
                    val creatorEntries = remember(filteredUsers, adsConfig.isEnabled, adsConfig.optionAdInterval) {
                        val interval = adsConfig.optionAdInterval.coerceAtLeast(1)
                        val list = mutableListOf<SearchCreatorEntry>()
                        var adSlot = 0
                        filteredUsers
                            .filter { it.uid.isNotBlank() }
                            .distinctBy { it.uid }
                            .forEachIndexed { idx, user ->
                                list.add(SearchCreatorEntry.Creator(user))
                                if (adsConfig.isEnabled && (idx + 1) % interval == 0) {
                                    list.add(SearchCreatorEntry.AdSlot(adSlot++))
                                }
                            }
                        list
                    }
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        itemsIndexed(
                            items = creatorEntries,
                            key = { idx, entry -> "${idx}_${entry.entryKey}" }
                        ) { _, entry ->
                            when (entry) {
                                is SearchCreatorEntry.AdSlot -> {
                                    InlineSponsoredAdCard(
                                        adsConfig = adsConfig,
                                        slotIndex = entry.slotIndex,
                                        placementLabel = "Search Creators Ad"
                                    )
                                }
                                is SearchCreatorEntry.Creator -> {
                                    val user = entry.user
                            val uname = user.username.ifBlank { user.displayName.ifBlank { "creator" } }
                            val avatar = user.avatarUrl.ifBlank { user.photoUrl }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(TikTokElevatedSurface)
                                    .clickable {
                                        onDismiss()
                                        onUserClick(user.uid)
                                    }
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(CircleShape)
                                        .background(TikTokCardGray)
                                        .border(1.dp, TikTokDividerGray, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (avatar.isNotBlank()) {
                                        AsyncImage(
                                            model = avatar,
                                            contentDescription = uname,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.Person,
                                            contentDescription = uname,
                                            tint = TikTokWhite
                                        )
                                    }
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = user.displayName.ifBlank { uname },
                                        color = TikTokWhite,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "@$uname · ${formatCount(user.followersCount)} followers",
                                        color = TikTokMutedGray,
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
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
    }
}
