package com.rafaqat.tok.ui.profile

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CurrencyRupee
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.rafaqat.tok.config.PlayStoreLinkHelper
import com.rafaqat.tok.data.model.AdsConfig
import com.rafaqat.tok.data.model.DailyTaskProgress
import com.rafaqat.tok.data.model.ProfileViewEvent
import com.rafaqat.tok.data.model.RafaqatUser
import com.rafaqat.tok.data.model.ReferralInviteItem
import com.rafaqat.tok.data.model.RemoteAppConfig
import com.rafaqat.tok.data.model.UserPrivacySettings
import com.rafaqat.tok.data.model.VideoPost
import com.rafaqat.tok.data.model.WithdrawRequestItem
import com.rafaqat.tok.data.repository.PickerMediaCopyHelper
import com.rafaqat.tok.data.repository.formatCount
import com.rafaqat.tok.safety.AppSafety
import com.rafaqat.tok.ui.components.InlineSponsoredAdCard
import com.rafaqat.tok.ui.theme.AuroraAmberGold
import com.rafaqat.tok.ui.theme.AuroraBorderSlate
import com.rafaqat.tok.ui.theme.AuroraCardSurface
import com.rafaqat.tok.ui.theme.AuroraCoral
import com.rafaqat.tok.ui.theme.AuroraEmerald
import com.rafaqat.tok.ui.theme.AuroraHeroGradient
import com.rafaqat.tok.ui.theme.AuroraIvory
import com.rafaqat.tok.ui.theme.AuroraMidnightSurface
import com.rafaqat.tok.ui.theme.OutfitFontFamily
import com.rafaqat.tok.ui.theme.TikTokBlack
import com.rafaqat.tok.ui.theme.TikTokBlueVerified
import com.rafaqat.tok.ui.theme.TikTokCardGray
import com.rafaqat.tok.ui.theme.TikTokCyan
import com.rafaqat.tok.ui.theme.TikTokDarkSurface
import com.rafaqat.tok.ui.theme.TikTokDividerGray
import com.rafaqat.tok.ui.theme.TikTokElevatedSurface
import com.rafaqat.tok.ui.theme.TikTokLiveGreen
import com.rafaqat.tok.ui.theme.TikTokMutedGray
import com.rafaqat.tok.ui.theme.TikTokRed
import com.rafaqat.tok.ui.theme.TikTokVipGold
import com.rafaqat.tok.ui.theme.TikTokWhite
import kotlinx.coroutines.delay

private enum class ProfileActiveOverlay {
    NONE,
    PROFILE_VIEWS,
    DRAWER_MENU,
    WALLET,
    BOOSTER,
    MONETIZATION,
    CREATOR_TOOLS,
    SETTINGS_PRIVACY,
    EDIT_PROFILE,
    GOOGLE_ACCOUNT,
    FOLLOWING_LIST,
    FOLLOWERS_LIST
}

private sealed interface SocialListEntry {
    val entryKey: String
    data class UserRow(val user: RafaqatUser) : SocialListEntry {
        override val entryKey: String = "soc_${user.uid}"
    }
    data class AdSlot(val slotIndex: Int) : SocialListEntry {
        override val entryKey: String = "soc_ad_$slotIndex"
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TikTokProfileScreen(
    userProfile: RafaqatUser,
    userVideos: List<VideoPost>,
    profileViews: List<ProfileViewEvent>,
    savedVideos: List<VideoPost> = emptyList(),
    likedVideos: List<VideoPost> = emptyList(),
    repostedVideos: List<VideoPost> = emptyList(),
    followingUserIds: Set<String> = emptySet(),
    currentUserId: String = "",
    isOwnProfile: Boolean = true,
    isFollowing: Boolean = false,
    isUserLoggedIn: Boolean = false,
    adsConfig: AdsConfig = AdsConfig(),
    remoteConfig: RemoteAppConfig = RemoteAppConfig(),
    onGoogleCredential: (com.google.firebase.auth.AuthCredential) -> Unit = {},
    onGoogleSessionReady: () -> Unit = {},
    onLogout: () -> Unit = {},
    onDeleteAccount: ((Result<Unit>) -> Unit) -> Unit = {},
    onToggleFollow: (String, Boolean) -> Unit = { _, _ -> },
    onLoadSocialUsers: suspend (String, Boolean) -> List<RafaqatUser> = { _, _ -> emptyList() },
    onOpenSocialUserProfile: (String) -> Unit = {},
    onUploadVideoClick: () -> Unit = {},
    onVideoClick: (VideoPost, Int) -> Unit = { _, _ -> },
    onUpdateProfile: (name: String, username: String, bio: String, photoUrl: String?) -> Unit = { _, _, _, _ -> },
    onUpdatePrivacySettings: (UserPrivacySettings) -> Unit = {},
    onUnblockUser: (String) -> Unit = {},
    onMessageCreator: (RafaqatUser) -> Unit = {},
    onSyncCloud: () -> Unit = {},
    onOpenWallet: () -> Unit = {},
    onWatchRewardedAd: () -> Unit = {},
    dailyTaskProgress: DailyTaskProgress = DailyTaskProgress(),
    withdrawRequests: List<WithdrawRequestItem> = emptyList(),
    referrals: List<ReferralInviteItem> = emptyList(),
    onActivateBooster: ((Result<Long>) -> Unit) -> Unit = {},
    onApplyMonetization: ((Result<Unit>) -> Unit) -> Unit = {},
    onClaimInviteCode: (String, (Result<String>) -> Unit) -> Unit = { _, _ -> },
    onSubmitMonetizationWithdraw: (Long, String, String, String, (Result<Unit>) -> Unit) -> Unit = { _, _, _, _, _ -> }
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    if (!isUserLoggedIn && isOwnProfile) {
        TikTokGoogleLoginScreen(
            onGoogleCredential = onGoogleCredential,
            onAuthSessionReady = onGoogleSessionReady
        )
        return
    }

    var selectedTabIndex by remember(userProfile.uid, isOwnProfile) { mutableIntStateOf(0) }
    var activeOverlay by remember(userProfile.uid, isUserLoggedIn) { mutableStateOf(ProfileActiveOverlay.NONE) }
    val currentNowMillis by produceState(initialValue = System.currentTimeMillis()) {
        while (true) {
            delay(60_000L)
            value = System.currentTimeMillis()
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            coroutineScope.launch {
                try {
                    val copied = PickerMediaCopyHelper.copyImageUriToAppCache(context, uri, prefix = "profile_avatar")
                    copied.onSuccess { localUri ->
                        onUpdateProfile(
                            userProfile.displayName,
                            userProfile.username,
                            userProfile.bio,
                            localUri.toString()
                        )
                    }.onFailure { err ->
                        AppSafety.safeToast(
                            context,
                            err.message ?: "Could not load selected profile photo."
                        )
                    }
                } catch (c: CancellationException) {
                    throw c
                } catch (t: Throwable) {
                    AppSafety.safeToast(
                        context,
                        t.message ?: "Could not load selected profile photo."
                    )
                }
            }
        }
    }

    val launchProfilePhotoPicker = {
        try {
            photoPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        } catch (_: Throwable) {
            AppSafety.safeToast(context, "Unable to open photo picker on this device.")
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(TikTokBlack)
            .windowInsetsPadding(WindowInsets.statusBars)
            .testTag("tiktok_profile_screen")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .background(TikTokBlack)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (isOwnProfile) AuroraCardSurface else Color.Transparent,
                border = if (isOwnProfile) BorderStroke(1.dp, AuroraBorderSlate) else null,
                modifier = Modifier
                    .let {
                        if (isOwnProfile) {
                            it.clickable { activeOverlay = ProfileActiveOverlay.GOOGLE_ACCOUNT }
                        } else it
                    }
                    .testTag("profile_header_name_row")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(
                        start = if (isOwnProfile) 12.dp else 36.dp,
                        end = 10.dp,
                        top = 6.dp,
                        bottom = 6.dp
                    )
                ) {
                    Text(
                        text = userProfile.displayName.ifBlank { userProfile.name.ifBlank { "Creator" } },
                        fontFamily = OutfitFontFamily,
                        color = TikTokWhite,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (userProfile.isVerified) {
                        Spacer(modifier = Modifier.width(5.dp))
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Verified Badge",
                            tint = TikTokBlueVerified,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            if (isOwnProfile) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        onClick = { activeOverlay = ProfileActiveOverlay.PROFILE_VIEWS },
                        shape = RoundedCornerShape(14.dp),
                        color = AuroraCardSurface,
                        border = BorderStroke(1.dp, AuroraBorderSlate),
                        modifier = Modifier.size(38.dp).testTag("profile_views_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Visibility,
                                contentDescription = "Recent Visitors",
                                tint = AuroraEmerald,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }

                    Surface(
                        onClick = { activeOverlay = ProfileActiveOverlay.DRAWER_MENU },
                        shape = RoundedCornerShape(14.dp),
                        color = AuroraCardSurface,
                        border = BorderStroke(1.dp, AuroraBorderSlate),
                        modifier = Modifier.size(38.dp).testTag("profile_hamburger_menu_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Menu,
                                contentDescription = "Creator Hub Menu",
                                tint = TikTokWhite,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            } else {
                Spacer(modifier = Modifier.width(36.dp))
            }
        }

        val isPrivateAccountLocked = !isOwnProfile && userProfile.privacySettings.isPrivateAccount && !isFollowing
        val isLikesLocked = !isOwnProfile && userProfile.privacySettings.likesPrivacy == "Only Me" && selectedTabIndex == 4
        val isSavedLocked = !isOwnProfile && userProfile.privacySettings.savedVideosPrivacy == "Only Me" && selectedTabIndex == 3
        val isPrivateTabLocked = !isOwnProfile && selectedTabIndex == 1

        val filteredVideos = remember(selectedTabIndex, userVideos, savedVideos, likedVideos, repostedVideos) {
            when (selectedTabIndex) {
                0 -> userVideos
                    .filter { !it.isPrivate }
                    .sortedWith(compareByDescending<VideoPost> { it.isPinned }.thenByDescending { it.timestamp })
                1 -> userVideos
                    .filter { it.isPrivate }
                    .sortedByDescending { it.timestamp }
                2 -> repostedVideos
                3 -> savedVideos
                4 -> likedVideos
                else -> userVideos
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 84.dp)
        ) {
            item {
                // Original Aurora Hero Profile Card (distinct from TikTok layout)
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color.Transparent,
                    border = BorderStroke(1.dp, AuroraBorderSlate),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(AuroraHeroGradient)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(96.dp)
                        ) {
                            AsyncImage(
                                model = userProfile.photoUrl.ifBlank { userProfile.avatarUrl },
                                contentDescription = "Profile Picture",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(92.dp)
                                    .clip(RoundedCornerShape(28.dp))
                                    .border(
                                        width = 2.dp,
                                        brush = Brush.linearGradient(listOf(AuroraEmerald, AuroraAmberGold)),
                                        shape = RoundedCornerShape(28.dp)
                                    )
                                    .clickable {
                                        if (isOwnProfile) {
                                            launchProfilePhotoPicker()
                                        }
                                    }
                                    .testTag("profile_avatar_image")
                            )

                            if (isOwnProfile) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .size(28.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(AuroraEmerald)
                                        .border(2.dp, AuroraMidnightSurface, RoundedCornerShape(10.dp))
                                        .clickable {
                                            launchProfilePhotoPicker()
                                        }
                                        .testTag("avatar_add_story_badge"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = "Change photo",
                                        tint = Color(0xFF042117),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Surface(
                            onClick = {
                                if (!AppSafety.safeCopyToClipboard(
                                        context,
                                        "Username",
                                        "@${userProfile.username.ifBlank { "creator" }}",
                                        "Handle copied!"
                                    )
                                ) {
                                    AppSafety.safeToast(context, "Could not copy handle.")
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = AuroraMidnightSurface.copy(alpha = 0.7f),
                            border = BorderStroke(0.8.dp, AuroraBorderSlate),
                            modifier = Modifier.testTag("profile_username_row")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = "@${userProfile.username.ifBlank { "creator" }}",
                                    color = AuroraIvory,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.Default.ContentCopy,
                                    contentDescription = "Copy username",
                                    tint = AuroraEmerald,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }

                        if (userProfile.boostExpiresAt > currentNowMillis) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Surface(
                                color = AuroraAmberGold.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(20.dp),
                                border = BorderStroke(1.dp, AuroraAmberGold.copy(alpha = 0.5f)),
                                modifier = Modifier.clickable {
                                    if (isOwnProfile) activeOverlay = ProfileActiveOverlay.BOOSTER
                                }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Bolt,
                                        contentDescription = "Spotlight Active",
                                        tint = AuroraAmberGold,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "24h Spotlight Boost Active",
                                        color = AuroraAmberGold,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // 3 Rounded Stat Tiles (not flat TikTok bar)
                        val totalLikes = maxOf(userProfile.totalLikes, userVideos.sumOf { it.likesCount })
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatTileCard(
                                count = formatCount(userProfile.followingCount),
                                label = "Following",
                                onClick = { activeOverlay = ProfileActiveOverlay.FOLLOWING_LIST },
                                tag = "metric_following",
                                modifier = Modifier.weight(1f)
                            )
                            StatTileCard(
                                count = formatCount(userProfile.followersCount),
                                label = "Followers",
                                onClick = { activeOverlay = ProfileActiveOverlay.FOLLOWERS_LIST },
                                tag = "metric_followers",
                                modifier = Modifier.weight(1f)
                            )
                            StatTileCard(
                                count = formatCount(totalLikes),
                                label = "Likes",
                                onClick = null,
                                tag = "metric_likes",
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        if (isOwnProfile) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = { activeOverlay = ProfileActiveOverlay.EDIT_PROFILE },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .testTag("edit_profile_button"),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = AuroraEmerald,
                                        contentColor = Color(0xFF042117)
                                    )
                                ) {
                                    Text(
                                        text = "Edit Space",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                OutlinedButton(
                                    onClick = {
                                        val sendIntent = Intent().apply {
                                            action = Intent.ACTION_SEND
                                            putExtra(
                                                Intent.EXTRA_TEXT,
                                                "Check out @${userProfile.username.ifBlank { "creator" }}'s channel on Vibza!\n${PlayStoreLinkHelper.PLAY_STORE_APP_URL}"
                                            )
                                            type = "text/plain"
                                        }
                                        val shareIntent = Intent.createChooser(sendIntent, "Share Channel").apply {
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                        AppSafety.safeStartActivity(context, shareIntent, "Unable to open share menu.")
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .testTag("share_profile_button"),
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, AuroraBorderSlate),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = AuroraCardSurface,
                                        contentColor = TikTokWhite
                                    )
                                ) {
                                    Text(
                                        text = "Share Card",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }

                                Surface(
                                    onClick = { activeOverlay = ProfileActiveOverlay.FOLLOWERS_LIST },
                                    modifier = Modifier
                                        .size(44.dp)
                                        .testTag("add_friends_button"),
                                    shape = RoundedCornerShape(14.dp),
                                    color = AuroraCardSurface,
                                    border = BorderStroke(1.dp, AuroraBorderSlate)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.PersonAdd,
                                            contentDescription = "View Followers",
                                            tint = AuroraEmerald,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                onClick = { activeOverlay = ProfileActiveOverlay.GOOGLE_ACCOUNT },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp)),
                                color = AuroraMidnightSurface.copy(alpha = 0.78f),
                                border = BorderStroke(1.dp, AuroraEmerald.copy(alpha = 0.35f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(20.dp)
                                                .clip(CircleShape)
                                                .background(Color.White),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "G",
                                                color = Color(0xFF4285F4),
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Black
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = userProfile.email.ifBlank { "Google Account" },
                                            color = AuroraIvory.copy(alpha = 0.9f),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(AuroraEmerald)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "Synced",
                                            color = AuroraEmerald,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = { onToggleFollow(userProfile.uid, isFollowing) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .testTag("other_user_follow_button"),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isFollowing) AuroraCardSurface else AuroraEmerald,
                                        contentColor = if (isFollowing) AuroraIvory else Color(0xFF042117)
                                    )
                                ) {
                                    Text(
                                        text = if (isFollowing) "In Circle" else "Follow",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                OutlinedButton(
                                    onClick = { onMessageCreator(userProfile) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .testTag("other_user_message_button"),
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, AuroraBorderSlate),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = AuroraCardSurface,
                                        contentColor = TikTokWhite
                                    )
                                ) {
                                    Text(
                                        text = "Message",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        if (userProfile.bio.isNotBlank()) {
                            Text(
                                text = userProfile.bio,
                                color = TikTokWhite,
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .padding(horizontal = 12.dp)
                                    .clickable { if (isOwnProfile) activeOverlay = ProfileActiveOverlay.EDIT_PROFILE }
                                    .testTag("profile_bio_text")
                            )
                        } else if (isOwnProfile) {
                            Text(
                                text = "Tap to add channel bio",
                                color = TikTokMutedGray,
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .clickable { activeOverlay = ProfileActiveOverlay.EDIT_PROFILE }
                                    .testTag("tap_to_add_bio_text")
                            )
                        }
                    }
                }

                // Segmented Rounded Pill Tabs (zero TikTok underline grid strip)
                val tabs = listOf(
                    Icons.Default.GridOn to "Clips",
                    Icons.Default.Lock to "Private",
                    Icons.Default.Repeat to "Shared",
                    Icons.Default.Bookmark to "Saved",
                    Icons.Default.Favorite to "Liked"
                )

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = AuroraMidnightSurface,
                    border = BorderStroke(1.dp, AuroraBorderSlate),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                        .testTag("profile_sticky_tab_row")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        tabs.forEachIndexed { index, (icon, label) ->
                            val isSelected = selectedTabIndex == index
                            Surface(
                                onClick = { selectedTabIndex = index },
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) AuroraEmerald else Color.Transparent,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("tab_icon_$index")
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(vertical = 8.dp)
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = label,
                                        tint = if (isSelected) Color(0xFF042117) else TikTokMutedGray,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = label,
                                        color = if (isSelected) Color(0xFF042117) else TikTokMutedGray,
                                        fontSize = 10.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (isPrivateAccountLocked) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp, horizontal = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "Private Account",
                            tint = TikTokMutedGray,
                            modifier = Modifier.size(64.dp)
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "This account is private",
                            color = TikTokWhite,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Follow @${userProfile.username.ifBlank { "creator" }} to see their videos and likes.",
                            color = TikTokMutedGray,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else if (isLikesLocked) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp, horizontal = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "Private Likes",
                            tint = TikTokMutedGray,
                            modifier = Modifier.size(64.dp)
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "This user's liked videos are private",
                            color = TikTokWhite,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Videos liked by @${userProfile.username.ifBlank { "creator" }} are currently hidden.",
                            color = TikTokMutedGray,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else if (isSavedLocked) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp, horizontal = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "Private Favorites",
                            tint = TikTokMutedGray,
                            modifier = Modifier.size(64.dp)
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "This user's favorites are private",
                            color = TikTokWhite,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Favorite videos are only visible to @${userProfile.username.ifBlank { "creator" }}.",
                            color = TikTokMutedGray,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else if (isPrivateTabLocked) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp, horizontal = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "Private Tab",
                            tint = TikTokMutedGray,
                            modifier = Modifier.size(64.dp)
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "Private videos",
                            color = TikTokWhite,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Only @${userProfile.username.ifBlank { "creator" }} can watch their private videos.",
                            color = TikTokMutedGray,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else if (filteredVideos.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp, horizontal = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.Videocam,
                            contentDescription = "Empty videos",
                            tint = TikTokMutedGray,
                            modifier = Modifier.size(64.dp)
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = when (selectedTabIndex) {
                                1 -> "Your private videos"
                                2 -> "No reposts yet"
                                3 -> "Favorite videos and sounds"
                                4 -> "Only you can see which videos you liked"
                                else -> "Share your first video"
                            },
                            color = TikTokWhite,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = when (selectedTabIndex) {
                                1 -> "Videos that only you can watch will appear here."
                                2 -> "Videos you repost will be saved here."
                                3 -> "Save videos to your favorites to watch them later."
                                4 -> "You can change this in Settings and Privacy."
                                else -> "Record with camera or upload from your device gallery."
                            },
                            color = TikTokMutedGray,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center
                        )
                        if (selectedTabIndex == 0 && isOwnProfile) {
                            Spacer(modifier = Modifier.height(20.dp))
                            Button(
                                onClick = onUploadVideoClick,
                                colors = ButtonDefaults.buttonColors(containerColor = TikTokRed),
                                shape = RoundedCornerShape(22.dp),
                                modifier = Modifier.testTag("empty_state_upload_button")
                            ) {
                                Text(
                                    text = "Upload video",
                                    color = TikTokWhite,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                            }
                        }
                    }
                }
            } else {
                val videoRows = filteredVideos.chunked(3)
                items(
                    count = videoRows.size,
                    key = { rowIdx -> "${selectedTabIndex}_${rowIdx}_${videoRows.getOrNull(rowIdx)?.firstOrNull()?.id.orEmpty()}" }
                ) { rowIndex ->
                    val rowVideos = videoRows[rowIndex]
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 4.dp)
                            .let { if (rowIndex == 0) it.testTag("profile_video_grid") else it },
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowVideos.forEachIndexed { colIndex, video ->
                            val globalIndex = rowIndex * 3 + colIndex
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(3f / 4f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(TikTokCardGray)
                                    .border(0.8.dp, AuroraBorderSlate, RoundedCornerShape(12.dp))
                                    .clickable { onVideoClick(video, globalIndex) }
                                    .testTag("video_grid_item_$globalIndex")
                            ) {
                                AsyncImage(
                                    model = ImageRequest.Builder(context)
                                        .data(video.thumbnailUrl)
                                        .size(360)
                                        .crossfade(false)
                                        .build(),
                                    contentDescription = video.caption,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(44.dp)
                                        .align(Alignment.BottomCenter)
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f))
                                            )
                                        )
                                )

                                if (video.isPinned && globalIndex < 3) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = AuroraEmerald,
                                        modifier = Modifier
                                            .padding(5.dp)
                                            .align(Alignment.TopStart)
                                    ) {
                                        Text(
                                            text = "Pinned",
                                            color = Color(0xFF042117),
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color.Black.copy(alpha = 0.52f),
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(5.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.PlayArrow,
                                            contentDescription = null,
                                            tint = AuroraEmerald,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Spacer(modifier = Modifier.width(2.dp))
                                        Text(
                                            text = formatCount(video.viewsCount),
                                            color = TikTokWhite,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                        repeat(3 - rowVideos.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        when (activeOverlay) {
            ProfileActiveOverlay.NONE -> Unit

            ProfileActiveOverlay.PROFILE_VIEWS -> {
                val sheetState = rememberModalBottomSheetState()
                ModalBottomSheet(
                    onDismissRequest = { activeOverlay = ProfileActiveOverlay.NONE },
                    sheetState = sheetState,
                    containerColor = TikTokDarkSurface
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                            .padding(horizontal = 20.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = "Profile Views",
                            color = TikTokWhite,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "People who viewed your profile in the past 30 days. Only you can see this.",
                            color = TikTokMutedGray,
                            fontSize = 12.sp
                        )
                        Spacer(modifier = Modifier.height(16.dp))

                        if (profileViews.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(160.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "No profile views recorded yet.",
                                    color = TikTokMutedGray,
                                    fontSize = 13.sp
                                )
                            }
                        } else {
                            LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxWidth().height(300.dp)
                            ) {
                                itemsIndexed(
                                    items = profileViews,
                                    key = { idx, item -> "pv_${idx}_${item.id}" }
                                ) { _, viewItem ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                if (viewItem.viewerId.isNotBlank()) {
                                                    activeOverlay = ProfileActiveOverlay.NONE
                                                    onOpenSocialUserProfile(viewItem.viewerId)
                                                }
                                            }
                                    ) {
                                        AsyncImage(
                                            model = viewItem.viewerAvatar,
                                            contentDescription = viewItem.viewerName,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(CircleShape)
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = viewItem.viewerName,
                                                color = TikTokWhite,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = "@${viewItem.viewerUsername}",
                                                color = TikTokMutedGray,
                                                fontSize = 12.sp
                                            )
                                        }
                                        Text(
                                            text = "Viewed",
                                            color = TikTokCyan,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                item(key = "pv_inline_ad") {
                                    InlineSponsoredAdCard(
                                        adsConfig = adsConfig,
                                        slotIndex = 6,
                                        placementLabel = "Profile Views Ad"
                                    )
                                }
                            }
                        }
                    }
                }
            }

            ProfileActiveOverlay.DRAWER_MENU -> {
                val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
                ModalBottomSheet(
                    onDismissRequest = { activeOverlay = ProfileActiveOverlay.NONE },
                    sheetState = sheetState,
                    containerColor = TikTokDarkSurface
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Creator Hub",
                                fontFamily = OutfitFontFamily,
                                color = AuroraIvory,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                            IconButton(onClick = { activeOverlay = ProfileActiveOverlay.NONE }) {
                                Icon(Icons.Default.Close, contentDescription = "Close", tint = TikTokWhite, modifier = Modifier.size(18.dp))
                            }
                        }

                        val isBoostLive = userProfile.boostExpiresAt > currentNowMillis
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = AuroraCardSurface,
                            border = BorderStroke(0.8.dp, AuroraBorderSlate),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                DrawerOptionRow(
                                    icon = Icons.Default.AccountBalanceWallet,
                                    title = "Studio Credits & Tasks",
                                    badge = "${userProfile.coinsBalance} Credits",
                                    tint = TikTokVipGold,
                                    onClick = { activeOverlay = ProfileActiveOverlay.WALLET }
                                )
                                HorizontalDivider(thickness = 0.5.dp, color = AuroraBorderSlate.copy(alpha = 0.5f), modifier = Modifier.padding(start = 52.dp, end = 12.dp))
                                DrawerOptionRow(
                                    icon = Icons.Default.RocketLaunch,
                                    title = "24h Spotlight Boost",
                                    badge = if (isBoostLive) "LIVE" else "1,000 Cr",
                                    tint = if (isBoostLive) TikTokVipGold else TikTokCyan,
                                    onClick = { activeOverlay = ProfileActiveOverlay.BOOSTER }
                                )
                                HorizontalDivider(thickness = 0.5.dp, color = AuroraBorderSlate.copy(alpha = 0.5f), modifier = Modifier.padding(start = 52.dp, end = 12.dp))
                                DrawerOptionRow(
                                    icon = Icons.Default.CurrencyRupee,
                                    title = "Creator Monetization & Referrals",
                                    badge = when (userProfile.monetizeStatus) {
                                        "active" -> "Rs. ${userProfile.monetizeBalancePkr}"
                                        "pending" -> "Pending"
                                        else -> "Earn PKR"
                                    },
                                    tint = TikTokLiveGreen,
                                    onClick = { activeOverlay = ProfileActiveOverlay.MONETIZATION }
                                )
                                HorizontalDivider(thickness = 0.5.dp, color = AuroraBorderSlate.copy(alpha = 0.5f), modifier = Modifier.padding(start = 52.dp, end = 12.dp))
                                DrawerOptionRow(
                                    icon = Icons.Default.Analytics,
                                    title = "Channel Analytics",
                                    badge = "Insights",
                                    tint = TikTokCyan,
                                    onClick = { activeOverlay = ProfileActiveOverlay.CREATOR_TOOLS }
                                )
                                HorizontalDivider(thickness = 0.5.dp, color = AuroraBorderSlate.copy(alpha = 0.5f), modifier = Modifier.padding(start = 52.dp, end = 12.dp))
                                DrawerOptionRow(
                                    icon = Icons.Default.Settings,
                                    title = "Settings & Privacy",
                                    badge = if (userProfile.privacySettings.isPrivateAccount) "Private" else "Public",
                                    tint = AuroraEmerald,
                                    onClick = { activeOverlay = ProfileActiveOverlay.SETTINGS_PRIVACY }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                    }
                }
            }

            ProfileActiveOverlay.EDIT_PROFILE -> {
                BackHandler { activeOverlay = ProfileActiveOverlay.NONE }
                var editName by remember(userProfile.displayName) { mutableStateOf(userProfile.displayName) }
                var editUsername by remember(userProfile.username) { mutableStateOf(userProfile.username) }
                var editBio by remember(userProfile.bio) { mutableStateOf(userProfile.bio) }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(TikTokBlack)
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .imePadding()
                        .padding(16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = { activeOverlay = ProfileActiveOverlay.NONE }) {
                                Icon(Icons.Default.Close, contentDescription = "Close", tint = TikTokWhite)
                            }
                            Text(
                                text = "Edit profile",
                                color = TikTokWhite,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Button(
                                onClick = {
                                    val cleanName = editName.trim()
                                    val cleanUsername = editUsername.trim().removePrefix("@")
                                    when {
                                        cleanName.isBlank() -> {
                                            AppSafety.safeToast(context, "Please enter your display name.")
                                        }
                                        !Regex("^[a-zA-Z0-9._]{2,30}$").matches(cleanUsername) -> {
                                            AppSafety.safeToast(context, "Username must be 2–30 letters, numbers, dots or underscores.")
                                        }
                                        else -> {
                                            onUpdateProfile(cleanName, cleanUsername, editBio.trim(), null)
                                            activeOverlay = ProfileActiveOverlay.NONE
                                        }
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = TikTokRed),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text("Save", color = TikTokWhite, fontWeight = FontWeight.Bold)
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            AsyncImage(
                                model = userProfile.photoUrl.ifBlank { userProfile.avatarUrl },
                                contentDescription = "Avatar",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(88.dp)
                                    .clip(CircleShape)
                                    .clickable { launchProfilePhotoPicker() }
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Change photo",
                                color = TikTokCyan,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.clickable { launchProfilePhotoPicker() }
                            )
                        }

                        Spacer(modifier = Modifier.height(24.dp))

                        OutlinedTextField(
                            value = editName,
                            onValueChange = { editName = it },
                            label = { Text("Name", color = TikTokMutedGray) },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = TikTokWhite,
                                unfocusedTextColor = TikTokWhite,
                                focusedBorderColor = TikTokCyan,
                                unfocusedBorderColor = TikTokDividerGray
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        OutlinedTextField(
                            value = editUsername,
                            onValueChange = { editUsername = it },
                            label = { Text("Username", color = TikTokMutedGray) },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = TikTokWhite,
                                unfocusedTextColor = TikTokWhite,
                                focusedBorderColor = TikTokCyan,
                                unfocusedBorderColor = TikTokDividerGray
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        OutlinedTextField(
                            value = editBio,
                            onValueChange = { if (it.length <= 80) editBio = it },
                            label = { Text("Bio (max 80 chars)", color = TikTokMutedGray) },
                            supportingText = { Text("${editBio.length}/80", color = TikTokMutedGray) },
                            minLines = 3,
                            maxLines = 4,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = TikTokWhite,
                                unfocusedTextColor = TikTokWhite,
                                focusedBorderColor = TikTokCyan,
                                unfocusedBorderColor = TikTokDividerGray
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            ProfileActiveOverlay.FOLLOWING_LIST, ProfileActiveOverlay.FOLLOWERS_LIST -> {
                val isFollowingTab = activeOverlay == ProfileActiveOverlay.FOLLOWING_LIST
                val listTitle = if (isFollowingTab) "Following" else "Followers"
                val sheetState = rememberModalBottomSheetState()
                ModalBottomSheet(
                    onDismissRequest = { activeOverlay = ProfileActiveOverlay.NONE },
                    sheetState = sheetState,
                    containerColor = TikTokDarkSurface
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                            .padding(horizontal = 20.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = listTitle,
                            color = TikTokWhite,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(14.dp))

                        val isFollowingListPrivate = isFollowingTab && !isOwnProfile && userProfile.privacySettings.followingListPrivacy == "Only Me"
                        val isFollowersListPrivate = !isFollowingTab && !isOwnProfile && userProfile.privacySettings.followersListPrivacy == "Only Me"

                        if (isFollowingListPrivate || isFollowersListPrivate) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 40.dp, horizontal = 20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = "Private List",
                                    tint = TikTokMutedGray,
                                    modifier = Modifier.size(54.dp)
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = if (isFollowingListPrivate) "This user's following list is private" else "This user's followers list is private",
                                    color = TikTokWhite,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Due to privacy settings, only @${userProfile.username.ifBlank { "creator" }} can view this list.",
                                    color = TikTokMutedGray,
                                    fontSize = 12.sp,
                                    textAlign = TextAlign.Center
                                )
                            }
                        } else {
                            var realUsers by remember { mutableStateOf<List<RafaqatUser>>(emptyList()) }
                            var isLoadingUsers by remember { mutableStateOf(true) }

                            LaunchedEffect(listTitle, userProfile.uid) {
                                isLoadingUsers = true
                                realUsers = try {
                                    if (userProfile.uid.isBlank()) emptyList()
                                    else onLoadSocialUsers(userProfile.uid, isFollowingTab)
                                } catch (c: CancellationException) {
                                    throw c
                                } catch (_: Throwable) {
                                    emptyList()
                                } finally {
                                    isLoadingUsers = false
                                }
                            }

                            if (isLoadingUsers) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(200.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(color = TikTokCyan, modifier = Modifier.size(32.dp))
                                }
                            } else if (realUsers.isEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(200.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (isFollowingTab) "Not following anyone yet." else "No followers yet.",
                                        color = TikTokMutedGray,
                                        fontSize = 13.sp
                                    )
                                }
                            } else {
                                val socialEntries = remember(realUsers, adsConfig.isEnabled, adsConfig.followAdInterval) {
                                    val interval = adsConfig.followAdInterval.coerceAtLeast(1)
                                    val built = mutableListOf<SocialListEntry>()
                                    var adSlot = 0
                                    realUsers
                                        .filter { it.uid.isNotBlank() }
                                        .distinctBy { it.uid }
                                        .forEachIndexed { idx, userItem ->
                                            built.add(SocialListEntry.UserRow(userItem))
                                            if (adsConfig.isEnabled && (idx + 1) % interval == 0) {
                                                built.add(SocialListEntry.AdSlot(adSlot++))
                                            }
                                        }
                                    built
                                }
                                LazyColumn(
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.fillMaxWidth().height(320.dp)
                                ) {
                                    itemsIndexed(socialEntries, key = { idx, entry -> "${idx}_${entry.entryKey}" }) { _, entry ->
                                        when (entry) {
                                            is SocialListEntry.AdSlot -> {
                                                InlineSponsoredAdCard(
                                                    adsConfig = adsConfig,
                                                    slotIndex = entry.slotIndex,
                                                    placementLabel = "$listTitle Follow Ad"
                                                )
                                            }
                                            is SocialListEntry.UserRow -> {
                                                val socialUser = entry.user
                                                val name = socialUser.displayName.ifBlank { socialUser.name.ifBlank { "Creator" } }
                                                val uname = socialUser.username.ifBlank { "user" }
                                                val avatar = socialUser.avatarUrl.ifBlank { socialUser.photoUrl }
                                                val amFollowing = followingUserIds.contains(socialUser.uid)

                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clickable {
                                                            if (socialUser.uid.isNotBlank()) {
                                                                activeOverlay = ProfileActiveOverlay.NONE
                                                                onOpenSocialUserProfile(socialUser.uid)
                                                            }
                                                        }
                                                ) {
                                                    AsyncImage(
                                                        model = avatar,
                                                        contentDescription = name,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.size(44.dp).clip(CircleShape)
                                                    )
                                                    Spacer(modifier = Modifier.width(12.dp))
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(name, color = TikTokWhite, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                                        Text("@$uname", color = TikTokMutedGray, fontSize = 12.sp)
                                                    }
                                                    if (currentUserId.isNotBlank() && socialUser.uid != currentUserId) {
                                                        Button(
                                                            onClick = { onToggleFollow(socialUser.uid, amFollowing) },
                                                            colors = ButtonDefaults.buttonColors(
                                                                containerColor = if (amFollowing) TikTokElevatedSurface else TikTokRed
                                                            ),
                                                            shape = RoundedCornerShape(6.dp),
                                                            modifier = Modifier.height(34.dp)
                                                        ) {
                                                            Text(
                                                                text = if (amFollowing) "Following" else "Follow",
                                                                color = TikTokWhite,
                                                                fontSize = 12.sp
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
            }

            ProfileActiveOverlay.CREATOR_TOOLS -> {
                CreatorToolsSheet(
                    userProfile = userProfile,
                    userVideos = userVideos,
                    profileViewsCount = profileViews.size,
                    adsConfig = adsConfig,
                    onOpenWallet = { activeOverlay = ProfileActiveOverlay.WALLET },
                    onOpenBooster = { activeOverlay = ProfileActiveOverlay.BOOSTER },
                    onOpenMonetization = { activeOverlay = ProfileActiveOverlay.MONETIZATION },
                    onDismiss = {
                        if (activeOverlay == ProfileActiveOverlay.CREATOR_TOOLS) {
                            activeOverlay = ProfileActiveOverlay.NONE
                        }
                    }
                )
            }

            ProfileActiveOverlay.WALLET -> {
                WalletBalanceSheet(
                    userProfile = userProfile,
                    dailyTaskProgress = dailyTaskProgress,
                    adsConfig = adsConfig,
                    onUploadVideoClick = onUploadVideoClick,
                    onWatchRewardedAd = onWatchRewardedAd,
                    onOpenBooster = { activeOverlay = ProfileActiveOverlay.BOOSTER },
                    onOpenMonetization = { activeOverlay = ProfileActiveOverlay.MONETIZATION },
                    onDismiss = {
                        if (activeOverlay == ProfileActiveOverlay.WALLET) {
                            activeOverlay = ProfileActiveOverlay.NONE
                        }
                    }
                )
            }

            ProfileActiveOverlay.BOOSTER -> {
                ProfileBoosterSheet(
                    userProfile = userProfile,
                    userVideos = userVideos,
                    adsConfig = adsConfig,
                    onActivateBooster = onActivateBooster,
                    onOpenCoinTasks = { activeOverlay = ProfileActiveOverlay.WALLET },
                    onDismiss = {
                        if (activeOverlay == ProfileActiveOverlay.BOOSTER) {
                            activeOverlay = ProfileActiveOverlay.NONE
                        }
                    }
                )
            }

            ProfileActiveOverlay.MONETIZATION -> {
                MonetizationSheet(
                    userProfile = userProfile,
                    userVideos = userVideos,
                    withdrawRequests = withdrawRequests,
                    referrals = referrals,
                    adsConfig = adsConfig,
                    onApplyMonetization = onApplyMonetization,
                    onClaimInviteCode = onClaimInviteCode,
                    onSubmitWithdraw = onSubmitMonetizationWithdraw,
                    onDismiss = {
                        if (activeOverlay == ProfileActiveOverlay.MONETIZATION) {
                            activeOverlay = ProfileActiveOverlay.NONE
                        }
                    }
                )
            }

            ProfileActiveOverlay.SETTINGS_PRIVACY -> {
                SettingsAndPrivacySheet(
                    userProfile = userProfile,
                    adsConfig = adsConfig,
                    remoteConfig = remoteConfig,
                    onOpenGoogleAccount = { activeOverlay = ProfileActiveOverlay.GOOGLE_ACCOUNT },
                    onSyncCloud = onSyncCloud,
                    onUpdatePrivacySettings = onUpdatePrivacySettings,
                    onUnblockUser = onUnblockUser,
                    onLogout = onLogout,
                    onDeleteAccount = onDeleteAccount,
                    onDismiss = {
                        if (activeOverlay == ProfileActiveOverlay.SETTINGS_PRIVACY) {
                            activeOverlay = ProfileActiveOverlay.NONE
                        }
                    }
                )
            }

            ProfileActiveOverlay.GOOGLE_ACCOUNT -> {
                BackHandler { activeOverlay = ProfileActiveOverlay.NONE }
                GoogleAccountDialog(
                    userProfile = userProfile,
                    onSyncCloud = onSyncCloud,
                    onDismiss = { activeOverlay = ProfileActiveOverlay.NONE }
                )
            }
        }
    }
}

@Composable
private fun StatTileCard(
    count: String,
    label: String,
    onClick: (() -> Unit)?,
    tag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = AuroraMidnightSurface.copy(alpha = 0.72f),
        border = BorderStroke(0.8.dp, AuroraBorderSlate),
        modifier = modifier
            .let { if (onClick != null) it.clickable { onClick() } else it }
            .testTag(tag)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp)
        ) {
            Text(
                text = count,
                fontFamily = OutfitFontFamily,
                color = AuroraIvory,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                color = TikTokMutedGray,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun DrawerOptionRow(
    icon: ImageVector,
    title: String,
    badge: String,
    tint: Color = TikTokCyan,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 10.dp, horizontal = 12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(tint.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = tint,
                modifier = Modifier.size(17.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = title,
            fontFamily = OutfitFontFamily,
            color = TikTokWhite,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Surface(
            color = tint.copy(alpha = 0.14f),
            shape = RoundedCornerShape(8.dp)
        ) {
            Text(
                text = badge,
                color = tint,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }
    }
}
