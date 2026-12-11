package com.rafaqat.tok

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rafaqat.tok.data.model.AdsConfig
import com.rafaqat.tok.data.model.RafaqatUser
import com.rafaqat.tok.data.model.SoundTrack
import com.rafaqat.tok.data.model.VideoPost
import com.rafaqat.tok.ui.create.TikTokCreateStudioScreen
import com.rafaqat.tok.ui.feed.TikTokFeedScreen
import com.rafaqat.tok.ui.feed.TikTokSearchSheet
import com.rafaqat.tok.ui.friends.TikTokFriendsScreen
import com.rafaqat.tok.ui.inbox.TikTokInboxScreen
import com.rafaqat.tok.ui.profile.TikTokProfileScreen
import com.rafaqat.tok.ui.theme.AuroraAmberGold
import com.rafaqat.tok.ui.theme.AuroraBorderSlate
import com.rafaqat.tok.ui.theme.AuroraCoral
import com.rafaqat.tok.ui.theme.AuroraEmerald
import com.rafaqat.tok.ui.theme.AuroraIvory
import com.rafaqat.tok.ui.theme.AuroraMidnightSurface
import com.rafaqat.tok.ui.theme.AuroraMutedSlate
import com.rafaqat.tok.ui.theme.AuroraObsidian
import com.rafaqat.tok.ui.theme.OutfitFontFamily
import com.rafaqat.tok.ui.theme.RafaqatTokTheme
import com.rafaqat.tok.ui.theme.TikTokBlack
import com.rafaqat.tok.ui.theme.TikTokWhite
import com.rafaqat.tok.ads.AdMobManager
import com.rafaqat.tok.config.AppUpdateChecker
import com.rafaqat.tok.config.AppUpdateInfo
import com.rafaqat.tok.config.PlayStoreLinkHelper
import com.rafaqat.tok.data.repository.PlayInstallReferrerManager
import com.rafaqat.tok.data.repository.SavedAccountsStore
import com.rafaqat.tok.safety.AppSafety
import com.rafaqat.tok.ui.viewmodel.RafaqatTokViewModel
import kotlinx.coroutines.CancellationException

enum class MainNavTab {
    HOME,
    FRIENDS,
    INBOX,
    PROFILE
}

sealed class DeepLinkInfo {
    data class Profile(val username: String) : DeepLinkInfo()
    data class Video(val videoId: String) : DeepLinkInfo()
    data class Invite(val code: String) : DeepLinkInfo()
}

class MainActivity : ComponentActivity() {
    private val viewModel: RafaqatTokViewModel by viewModels()
    private var pendingDeepLink by mutableStateOf<DeepLinkInfo?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AppSafety.ensureFirebaseApp(this)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        pendingDeepLink = extractDeepLinkFromIntent(intent)

        setContent {
            RafaqatTokTheme {
                RafaqatTokAppRoot(
                    viewModel = viewModel,
                    deepLink = pendingDeepLink,
                    onConsumeDeepLink = { pendingDeepLink = null }
                )
            }
        }
        runCatching { AdMobManager.initialize(this) }
    }

    override fun onResume() {
        super.onResume()
        AppSafety.markHealthyRun(this)
        runCatching { AdMobManager.attachActivity(this) }
    }

    override fun onDestroy() {
        runCatching { AdMobManager.detachActivity(this) }
        super.onDestroy()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        runCatching {
            extractDeepLinkFromIntent(intent)?.let { link ->
                pendingDeepLink = link
            }
        }
    }

    private fun extractDeepLinkFromIntent(intent: Intent?): DeepLinkInfo? {
        return try {
            val data: Uri = intent?.data ?: return null
            val pathSegments = data.pathSegments ?: emptyList()
            val path = data.path?.trim('/').orEmpty()

            if (pathSegments.size >= 2 && (pathSegments[0].equals("video", ignoreCase = true) || pathSegments[0].equals("post", ignoreCase = true))) {
                val videoId = pathSegments[1].trim()
                if (videoId.isNotBlank()) return DeepLinkInfo.Video(videoId)
            }

            if (pathSegments.size >= 2 && pathSegments[0].equals("invite", ignoreCase = true)) {
                val code = pathSegments[1].trim().uppercase()
                if (code.isNotBlank()) return DeepLinkInfo.Invite(code)
            }

            PlayStoreLinkHelper.extractInviteCodeFromUri(data)?.let { code ->
                return DeepLinkInfo.Invite(code)
            }

            if (path.startsWith("@") && path.length > 1) {
                return DeepLinkInfo.Profile(path.removePrefix("@").trim())
            }
            null
        } catch (_: Throwable) {
            null
        }
    }
}

@Composable
fun RafaqatTokAppRoot(
    viewModel: RafaqatTokViewModel,
    deepLink: DeepLinkInfo? = null,
    onConsumeDeepLink: () -> Unit = {}
) {
    val context = LocalContext.current
    var currentTab by rememberSaveable { mutableStateOf(MainNavTab.HOME) }
    var showCreateStudio by remember { mutableStateOf(false) }
    var submitResetKey by remember { mutableIntStateOf(0) }
    var showSearchSheet by remember { mutableStateOf(false) }
    var pendingChatPeer by remember { mutableStateOf<RafaqatUser?>(null) }
    var activeTappedVideo by remember { mutableStateOf<VideoPost?>(null) }

    val currentUserId by viewModel.currentUserId.collectAsStateWithLifecycle()
    val userProfile by viewModel.currentUserProfile.collectAsStateWithLifecycle()
    val userVideos by viewModel.userVideos.collectAsStateWithLifecycle()
    val publicFeedState by viewModel.publicFeedState.collectAsStateWithLifecycle()
    val feedVideos by viewModel.feedVideos.collectAsStateWithLifecycle()
    val likedVideos by viewModel.likedVideos.collectAsStateWithLifecycle()
    val savedVideos by viewModel.savedVideos.collectAsStateWithLifecycle()
    val repostedVideos by viewModel.repostedVideos.collectAsStateWithLifecycle()
    val friendsVideos by viewModel.friendsVideos.collectAsStateWithLifecycle()
    val followingUserIds by viewModel.followingUserIds.collectAsStateWithLifecycle()
    val allUsers by viewModel.allUsers.collectAsStateWithLifecycle()
    val inspectedUserId by viewModel.inspectedUserId.collectAsStateWithLifecycle()
    val inspectedUserProfile by viewModel.inspectedUserProfile.collectAsStateWithLifecycle()
    val inspectedUserVideos by viewModel.inspectedUserVideos.collectAsStateWithLifecycle()
    val inspectedUserRepostedVideos by viewModel.inspectedUserRepostedVideos.collectAsStateWithLifecycle()
    val inspectedUserSavedVideos by viewModel.inspectedUserSavedVideos.collectAsStateWithLifecycle()
    val inspectedUserLikedVideos by viewModel.inspectedUserLikedVideos.collectAsStateWithLifecycle()
    val isUserLoggedIn by viewModel.isUserLoggedIn.collectAsStateWithLifecycle()
    val profileViews by viewModel.profileViews.collectAsStateWithLifecycle()
    val uploadProgress by viewModel.uploadProgress.collectAsStateWithLifecycle()
    val bannerMessage by viewModel.bannerMessage.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val chatThreads by viewModel.chatThreads.collectAsStateWithLifecycle()
    val soundsList by viewModel.soundsList.collectAsStateWithLifecycle()
    val remoteConfig by viewModel.remoteConfig.collectAsStateWithLifecycle()
    val adsConfig by viewModel.adsConfig.collectAsStateWithLifecycle()
    val dailyTaskProgress by viewModel.dailyTaskProgress.collectAsStateWithLifecycle()
    val withdrawRequests by viewModel.withdrawRequests.collectAsStateWithLifecycle()
    val referrals by viewModel.referrals.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val unreadNotificationsCount = remember(notifications) { notifications.count { !it.read } }

    val availableSounds = remember(soundsList, feedVideos, userVideos) {
        val fromVideos = (feedVideos + userVideos)
            .filter { it.soundName.isNotBlank() }
            .distinctBy { it.soundName.lowercase() }
            .map { v ->
                SoundTrack(
                    id = v.soundId.ifBlank { "snd_${v.id}" },
                    title = v.soundName,
                    author = v.username,
                    coverUrl = v.thumbnailUrl
                )
            }
        (soundsList + fromVideos).distinctBy { it.title.lowercase() }
    }

    LaunchedEffect(Unit) {
        AppSafety.markHealthyRun(context)
        try {
            PlayInstallReferrerManager.checkOnce(context) { code ->
                Handler(Looper.getMainLooper()).post {
                    runCatching {
                        if (viewModel.isUserLoggedIn.value) {
                            viewModel.claimInviteCode(code, context) { res ->
                                res.onSuccess {
                                    SavedAccountsStore.clearPendingInviteCode(context)
                                }
                            }
                        } else {
                            viewModel.showBanner("Invite code $code detected! Sign in with Google to activate.")
                        }
                    }
                }
            }
        } catch (c: CancellationException) {
            throw c
        } catch (_: Throwable) {
        }
    }

    var availableUpdate by remember { mutableStateOf<AppUpdateInfo?>(null) }
    var dismissedUpdateVersion by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(remoteConfig) {
        runCatching { AppUpdateChecker.checkFromRemoteConfig(remoteConfig) }.getOrNull()?.let { info ->
            availableUpdate = info
        }
    }

    LaunchedEffect(Unit) {
        val storeInfo = try {
            AppUpdateChecker.checkLiveStoreUpdate()
        } catch (c: CancellationException) {
            throw c
        } catch (_: Throwable) {
            null
        }
        storeInfo?.let { info ->
            val existing = availableUpdate
            if (existing == null || AppUpdateChecker.compareVersionNames(info.latestVersionName, existing.latestVersionName) > 0) {
                availableUpdate = info.copy(
                    isForceUpdate = existing?.isForceUpdate ?: info.isForceUpdate
                )
            }
        }
    }

    LaunchedEffect(bannerMessage) {
        bannerMessage?.let { msg ->
            try {
                snackbarHostState.showSnackbar(msg)
            } catch (c: CancellationException) {
                throw c
            } catch (_: Throwable) {
            } finally {
                viewModel.dismissBanner()
            }
        }
    }

    LaunchedEffect(deepLink, allUsers, userProfile, isUserLoggedIn) {
        when (val link = deepLink) {
            is DeepLinkInfo.Profile -> {
                val handle = link.username.lowercase()
                if (userProfile.username.equals(handle, ignoreCase = true) || userProfile.uid.equals(handle, ignoreCase = true)) {
                    currentTab = MainNavTab.PROFILE
                    onConsumeDeepLink()
                } else {
                    val match = allUsers.firstOrNull {
                        it.username.equals(handle, ignoreCase = true) || it.uid.equals(handle, ignoreCase = true)
                    }
                    if (match != null) {
                        viewModel.openUserProfile(match.uid)
                        onConsumeDeepLink()
                    }
                }
            }
            is DeepLinkInfo.Video -> {
                viewModel.openVideoDeepLink(link.videoId) { video ->
                    activeTappedVideo = video
                }
                onConsumeDeepLink()
            }
            is DeepLinkInfo.Invite -> {
                SavedAccountsStore.setPendingInviteCode(context, link.code)
                if (isUserLoggedIn) {
                    viewModel.claimInviteCode(link.code, context) { res ->
                        res.onSuccess {
                            SavedAccountsStore.clearPendingInviteCode(context)
                        }
                    }
                } else {
                    currentTab = MainNavTab.PROFILE
                    viewModel.showBanner("Invite code ${link.code} saved! Sign in with Google to activate.")
                }
                onConsumeDeepLink()
            }
            null -> {}
        }
    }

    BackHandler(
        enabled = currentTab != MainNavTab.HOME &&
            !showCreateStudio &&
            !showSearchSheet &&
            activeTappedVideo == null &&
            inspectedUserId == null
    ) {
        currentTab = MainNavTab.HOME
    }

    Box(modifier = Modifier.fillMaxSize().background(TikTokBlack)) {
        if (showCreateStudio) {
            TikTokCreateStudioScreen(
                currentUserId = currentUserId,
                defaultPrivacy = userProfile.privacySettings.defaultVideoPrivacy,
                availableSounds = availableSounds,
                submitResetKey = submitResetKey,
                onPostVideoToCloudinary = { uri, caption, sound, privacy, allowComments, thumbnailUri, saveToDevice ->
                    val isPrivate = privacy.equals("Only Me", ignoreCase = true)
                    viewModel.uploadVideo(
                        context = context,
                        videoUri = uri,
                        caption = caption,
                        sound = sound,
                        isPrivate = isPrivate,
                        allowComments = allowComments,
                        privacy = privacy,
                        thumbnailUri = thumbnailUri,
                        saveToDevice = saveToDevice,
                        onValidationFailed = { submitResetKey++ },
                        onStarted = {
                            showCreateStudio = false
                            currentTab = MainNavTab.HOME
                            runCatching {
                                AdMobManager.showInterstitialIfReady(context.findHostActivity())
                            }
                        }
                    )
                },
                onCloseStudio = {
                    showCreateStudio = false
                }
            )
        } else {
            Scaffold(
                containerColor = TikTokBlack,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    TikTokBottomNavigationBar(
                        currentTab = currentTab,
                        unreadInboxCount = unreadNotificationsCount,
                        onTabSelected = { currentTab = it },
                        onPlusClicked = {
                            if (isUserLoggedIn) {
                                showCreateStudio = true
                            } else {
                                currentTab = MainNavTab.PROFILE
                                viewModel.showBanner("Please sign in with Google to create and upload videos.")
                            }
                        }
                    )
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = innerPadding.calculateBottomPadding())
                ) {
                    when (currentTab) {
                        MainNavTab.HOME -> {
                            TikTokFeedScreen(
                                videos = feedVideos,
                                currentUserId = currentUserId,
                                followingUserIds = followingUserIds,
                                uploadProgress = uploadProgress,
                                isScreenActive = currentTab == MainNavTab.HOME && !showCreateStudio && !showSearchSheet && activeTappedVideo == null && inspectedUserId == null,
                                adsConfig = adsConfig,
                                isUserLoggedIn = isUserLoggedIn,
                                feedStatus = publicFeedState,
                                onRetryFeed = { viewModel.refreshPublicFeed() },
                                onGoogleCredential = { credential ->
                                    viewModel.signInWithCredential(credential, context)
                                },
                                onGoogleSessionReady = {
                                    viewModel.completeExistingFirebaseSignIn(context)
                                },
                                onUserAvatarClick = { clickedUid ->
                                    if (clickedUid.isBlank() || clickedUid == currentUserId) {
                                        currentTab = MainNavTab.PROFILE
                                    } else {
                                        viewModel.openUserProfile(clickedUid)
                                    }
                                },
                                onUploadClick = {
                                    if (isUserLoggedIn) showCreateStudio = true else currentTab = MainNavTab.PROFILE
                                },
                                onToggleLike = { videoId -> viewModel.toggleLike(videoId) },
                                onToggleSave = { videoId -> viewModel.toggleSave(videoId) },
                                onToggleFollow = { targetUid -> viewModel.toggleFollow(targetUid) },
                                onVideoViewed = { videoId -> viewModel.recordVideoView(videoId) },
                                observeComments = { videoId -> viewModel.observeComments(videoId) },
                                onAddComment = { videoId, text -> viewModel.addComment(videoId, text) },
                                onSearchClick = { showSearchSheet = true },
                                onToggleRepost = { videoId -> viewModel.toggleRepost(videoId) },
                                onReportVideo = { vidId, reportedUid, reason -> viewModel.reportVideo(vidId, reportedUid, reason) },
                                onBlockUser = { targetUid, uname -> viewModel.blockUser(targetUid, uname) },
                                onTogglePinVideo = { vidId, pinned -> viewModel.togglePinVideo(vidId, pinned) },
                                onDeleteVideo = { vidId -> viewModel.deleteOwnVideo(vidId) },
                                onWatchRewardedAd = {
                                    runCatching {
                                        AdMobManager.showRewardedAd(
                                            activity = context.findHostActivity(),
                                            onRewardEarned = { viewModel.claimRewardedAdBonus() },
                                            onUnavailable = { msg -> viewModel.showBanner(msg) }
                                        )
                                    }.onFailure {
                                        viewModel.showBanner("Ad is preparing. Please try again shortly.")
                                    }
                                }
                            )
                        }
                        MainNavTab.FRIENDS -> {
                            TikTokFriendsScreen(
                                currentUser = userProfile,
                                suggestedUsers = allUsers,
                                followingUserIds = followingUserIds,
                                friendsPosts = friendsVideos,
                                isScreenActive = currentTab == MainNavTab.FRIENDS && !showCreateStudio && !showSearchSheet && activeTappedVideo == null && inspectedUserId == null,
                                adsConfig = adsConfig,
                                onUserClick = { clickedUid ->
                                    if (clickedUid.isBlank() || clickedUid == currentUserId) {
                                        currentTab = MainNavTab.PROFILE
                                    } else {
                                        viewModel.openUserProfile(clickedUid)
                                    }
                                },
                                onToggleFollow = { targetUid -> viewModel.toggleFollow(targetUid) },
                                onToggleLike = { videoId -> viewModel.toggleLike(videoId) },
                                onVideoViewed = { videoId -> viewModel.recordVideoView(videoId) },
                                observeComments = { videoId -> viewModel.observeComments(videoId) },
                                onAddComment = { videoId, text -> viewModel.addComment(videoId, text) },
                                onRefreshCreators = { viewModel.refreshCreators() },
                                onSearchClick = { showSearchSheet = true }
                            )
                        }
                        MainNavTab.INBOX -> {
                            TikTokInboxScreen(
                                isUserLoggedIn = isUserLoggedIn,
                                currentUser = userProfile,
                                notifications = notifications,
                                chatThreads = chatThreads,
                                allUsers = allUsers,
                                observeMessages = { chatId -> viewModel.observeMessages(chatId) },
                                onSendDirectMessage = { targetUid, text, onResult ->
                                    viewModel.sendDirectMessage(targetUid, text, onResult)
                                },
                                onMarkNotificationsRead = { viewModel.markNotificationsRead() },
                                onOpenUserProfile = { uid ->
                                    if (uid.isNotBlank() && uid != currentUserId) {
                                        viewModel.openUserProfile(uid)
                                    } else if (uid == currentUserId) {
                                        currentTab = MainNavTab.PROFILE
                                    }
                                },
                                onOpenVideo = { videoId ->
                                    val found = (userVideos + feedVideos + likedVideos + savedVideos + repostedVideos)
                                        .firstOrNull { it.id == videoId }
                                    if (found != null) {
                                        activeTappedVideo = found
                                    } else if (videoId.isNotBlank()) {
                                        viewModel.openVideoDeepLink(videoId) { remoteVideo ->
                                            activeTappedVideo = remoteVideo
                                        }
                                    }
                                },
                                onSignInClick = { currentTab = MainNavTab.PROFILE },
                                adsConfig = adsConfig,
                                initialChatPeer = pendingChatPeer,
                                onConsumeInitialChatPeer = { pendingChatPeer = null }
                            )
                        }
                        MainNavTab.PROFILE -> {
                            TikTokProfileScreen(
                                userProfile = userProfile,
                                userVideos = userVideos,
                                profileViews = profileViews,
                                savedVideos = savedVideos,
                                likedVideos = likedVideos,
                                repostedVideos = repostedVideos,
                                followingUserIds = followingUserIds,
                                currentUserId = currentUserId,
                                isOwnProfile = true,
                                isFollowing = false,
                                isUserLoggedIn = isUserLoggedIn,
                                adsConfig = adsConfig,
                                remoteConfig = remoteConfig,
                                onGoogleCredential = { credential ->
                                    viewModel.signInWithCredential(credential, context)
                                },
                                onGoogleSessionReady = {
                                    viewModel.completeExistingFirebaseSignIn(context)
                                },
                                onLogout = { viewModel.logout(context) },
                                onDeleteAccount = { onDone -> viewModel.deleteOwnAccount(context, onDone) },
                                onSyncCloud = { viewModel.syncCloudAccount(context) },
                                onToggleFollow = { targetId, _ ->
                                    viewModel.toggleFollow(targetId)
                                },
                                onLoadSocialUsers = { uid, isFollowingList ->
                                    viewModel.repository.fetchSocialListUsers(uid, isFollowingList)
                                },
                                onOpenSocialUserProfile = { socialUid ->
                                    if (socialUid.isNotBlank() && socialUid != currentUserId) {
                                        viewModel.openUserProfile(socialUid)
                                    }
                                },
                                onUploadVideoClick = {
                                    if (isUserLoggedIn) showCreateStudio = true
                                },
                                onVideoClick = { video, _ ->
                                    activeTappedVideo = video
                                },
                                onUpdateProfile = { name, uname, bio, photo ->
                                    viewModel.updateProfile(name, uname, bio, photo, context)
                                },
                                onOpenWallet = {
                                    viewModel.showBanner("Wallet Coins Balance: ${userProfile.coinsBalance} Coins")
                                },
                                onWatchRewardedAd = {
                                    runCatching {
                                        AdMobManager.showRewardedAd(
                                            activity = context.findHostActivity(),
                                            onRewardEarned = {
                                                viewModel.claimRewardedAdBonus()
                                            },
                                            onUnavailable = { msg ->
                                                viewModel.showBanner(msg)
                                            }
                                        )
                                    }.onFailure {
                                        viewModel.showBanner("Ad is preparing. Please try again shortly.")
                                    }
                                },
                                onUpdatePrivacySettings = { newSettings ->
                                    viewModel.updatePrivacySettings(newSettings)
                                },
                                onUnblockUser = { unblockUid ->
                                    viewModel.unblockUser(unblockUid)
                                },
                                dailyTaskProgress = dailyTaskProgress,
                                withdrawRequests = withdrawRequests,
                                referrals = referrals,
                                onActivateBooster = { onComplete ->
                                    viewModel.activateProfileBooster(onComplete)
                                },
                                onApplyMonetization = { onComplete ->
                                    viewModel.applyForMonetization(onComplete)
                                },
                                onClaimInviteCode = { code, onComplete ->
                                    viewModel.claimInviteCode(code, context, onComplete)
                                },
                                onSubmitMonetizationWithdraw = { amount, method, phone, title, onComplete ->
                                    viewModel.submitMonetizationWithdraw(amount, method, phone, title, onComplete)
                                }
                            )
                        }
                    }
                }
            }
        }

        if (showSearchSheet) {
            TikTokSearchSheet(
                videos = (feedVideos + userVideos.filter { !it.isPrivate }).distinctBy { it.id },
                users = allUsers,
                adsConfig = adsConfig,
                onDismiss = { showSearchSheet = false },
                onVideoClick = { selectedVideo ->
                    activeTappedVideo = selectedVideo
                },
                onUserClick = { clickedUid ->
                    if (clickedUid.isBlank() || clickedUid == currentUserId) {
                        currentTab = MainNavTab.PROFILE
                    } else {
                        viewModel.openUserProfile(clickedUid)
                    }
                }
            )
        }

        AnimatedVisibility(
            visible = inspectedUserId != null && activeTappedVideo == null,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            inspectedUserId?.let { targetUid ->
                BackHandler { viewModel.closeInspectedProfile() }
                Box(modifier = Modifier.fillMaxSize().background(TikTokBlack)) {
                    TikTokProfileScreen(
                        userProfile = inspectedUserProfile,
                        userVideos = inspectedUserVideos,
                        profileViews = emptyList(),
                        savedVideos = inspectedUserSavedVideos,
                        likedVideos = inspectedUserLikedVideos,
                        repostedVideos = inspectedUserRepostedVideos,
                        followingUserIds = followingUserIds,
                        currentUserId = currentUserId,
                        isOwnProfile = false,
                        isFollowing = followingUserIds.contains(targetUid),
                        isUserLoggedIn = isUserLoggedIn,
                        adsConfig = adsConfig,
                        onToggleFollow = { uidToToggle, _ ->
                            viewModel.toggleFollow(uidToToggle)
                        },
                        onLoadSocialUsers = { uid, isFollowingList ->
                            viewModel.repository.fetchSocialListUsers(uid, isFollowingList)
                        },
                        onOpenSocialUserProfile = { socialUid ->
                            if (socialUid == currentUserId && currentUserId.isNotBlank()) {
                                viewModel.closeInspectedProfile()
                                currentTab = MainNavTab.PROFILE
                            } else if (socialUid.isNotBlank()) {
                                viewModel.openUserProfile(socialUid)
                            }
                        },
                        onVideoClick = { video, _ ->
                            activeTappedVideo = video
                        },
                        onMessageCreator = { creator ->
                            if (creator.uid.isNotBlank()) {
                                viewModel.closeInspectedProfile()
                                pendingChatPeer = creator
                                currentTab = MainNavTab.INBOX
                            }
                        }
                    )
                    IconButton(
                        onClick = { viewModel.closeInspectedProfile() },
                        modifier = Modifier
                            .windowInsetsPadding(WindowInsets.statusBars)
                            .padding(8.dp)
                            .align(Alignment.TopStart)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = TikTokWhite
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = activeTappedVideo != null,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            activeTappedVideo?.let { tapped ->
                BackHandler { activeTappedVideo = null }
                val liveTapped = remember(tapped.id, feedVideos, userVideos, likedVideos, savedVideos, repostedVideos, inspectedUserVideos) {
                    (userVideos + feedVideos + likedVideos + savedVideos + repostedVideos + inspectedUserVideos)
                        .firstOrNull { it.id == tapped.id } ?: tapped
                }
                Box(modifier = Modifier.fillMaxSize().background(TikTokBlack)) {
                    TikTokFeedScreen(
                        videos = listOf(liveTapped),
                        currentUserId = currentUserId,
                        followingUserIds = followingUserIds,
                        uploadProgress = null,
                        isScreenActive = activeTappedVideo != null && !showCreateStudio,
                        showTopTabs = false,
                        adsConfig = AdsConfig(isEnabled = false),
                        onUserAvatarClick = { clickedUid ->
                            activeTappedVideo = null
                            if (clickedUid.isBlank() || clickedUid == currentUserId) {
                                currentTab = MainNavTab.PROFILE
                            } else {
                                viewModel.openUserProfile(clickedUid)
                            }
                        },
                        onToggleLike = { videoId -> viewModel.toggleLike(videoId) },
                        onToggleSave = { videoId -> viewModel.toggleSave(videoId) },
                        onToggleFollow = { targetUid -> viewModel.toggleFollow(targetUid) },
                        onVideoViewed = { videoId -> viewModel.recordVideoView(videoId) },
                        observeComments = { videoId -> viewModel.observeComments(videoId) },
                        onAddComment = { videoId, text -> viewModel.addComment(videoId, text) },
                        onSearchClick = {
                            activeTappedVideo = null
                            showSearchSheet = true
                        },
                        onToggleRepost = { videoId -> viewModel.toggleRepost(videoId) },
                        onReportVideo = { vidId, reportedUid, reason -> viewModel.reportVideo(vidId, reportedUid, reason) },
                        onBlockUser = { targetUid, uname ->
                            viewModel.blockUser(targetUid, uname)
                            activeTappedVideo = null
                        },
                        onTogglePinVideo = { vidId, pinned -> viewModel.togglePinVideo(vidId, pinned) },
                        onDeleteVideo = { vidId ->
                            viewModel.deleteOwnVideo(vidId)
                            activeTappedVideo = null
                        }
                    )
                    IconButton(
                        onClick = { activeTappedVideo = null },
                        modifier = Modifier
                            .windowInsetsPadding(WindowInsets.statusBars)
                            .padding(16.dp)
                            .align(Alignment.TopStart)
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.5f))
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close player",
                            tint = TikTokWhite
                        )
                    }
                }
            }
        }

        if (remoteConfig.isAppBlocked) {
            Box(modifier = Modifier.fillMaxSize().background(TikTokBlack).clickable(enabled = true, onClick = {}), contentAlignment = Alignment.Center) {
                Text(text = remoteConfig.blockMessage, color = TikTokWhite, fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.padding(32.dp))
            }
        } else {
            val activeUpdate = availableUpdate
            if (activeUpdate != null && (activeUpdate.isForceUpdate || activeUpdate.latestVersionName != dismissedUpdateVersion)) {
                AlertDialog(
                    onDismissRequest = {
                        if (!activeUpdate.isForceUpdate) {
                            dismissedUpdateVersion = activeUpdate.latestVersionName
                        }
                    },
                    containerColor = AuroraMidnightSurface,
                    titleContentColor = AuroraIvory,
                    textContentColor = AuroraMutedSlate,
                    modifier = Modifier.testTag("app_update_dialog"),
                    title = {
                        Text(
                            text = "New Update Available (${activeUpdate.latestVersionName})",
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    text = {
                        Text(
                            text = "${activeUpdate.releaseNotes}\n\nInstalled: v${BuildConfig.VERSION_NAME}",
                            fontSize = 13.5.sp,
                            lineHeight = 19.sp
                        )
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                runCatching {
                                    AppUpdateChecker.openUpdateUrl(context, activeUpdate.updateUrl)
                                }
                                if (!activeUpdate.isForceUpdate) {
                                    dismissedUpdateVersion = activeUpdate.latestVersionName
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = AuroraEmerald),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("update_now_button")
                        ) {
                            Text("Update Now", color = Color(0xFF042117), fontWeight = FontWeight.Bold)
                        }
                    },
                    dismissButton = if (!activeUpdate.isForceUpdate) {
                        {
                            TextButton(
                                onClick = { dismissedUpdateVersion = activeUpdate.latestVersionName },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("update_later_button")
                            ) {
                                Text("Later", color = TikTokWhite)
                            }
                        }
                    } else null
                )
            }
        }
    }
}

@Composable
fun TikTokBottomNavigationBar(
    currentTab: MainNavTab,
    unreadInboxCount: Int = 0,
    onTabSelected: (MainNavTab) -> Unit,
    onPlusClicked: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(AuroraObsidian.copy(alpha = 0.88f))
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag("tiktok_bottom_nav_bar")
    ) {
        Surface(
            color = AuroraMidnightSurface.copy(alpha = 0.96f),
            shape = RoundedCornerShape(26.dp),
            border = BorderStroke(1.dp, AuroraBorderSlate),
            shadowElevation = 10.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .padding(horizontal = 6.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BottomNavItem(
                    icon = Icons.Default.Home,
                    label = "Feed",
                    tagKey = "home",
                    isSelected = currentTab == MainNavTab.HOME,
                    onClick = { onTabSelected(MainNavTab.HOME) }
                )

                BottomNavItem(
                    icon = Icons.Default.Group,
                    label = "Circle",
                    tagKey = "friends",
                    isSelected = currentTab == MainNavTab.FRIENDS,
                    onClick = { onTabSelected(MainNavTab.FRIENDS) }
                )

                // Original Emerald-to-Gold Rounded Studio Button (zero TikTok split layers)
                Box(
                    modifier = Modifier
                        .size(width = 50.dp, height = 40.dp)
                        .clip(RoundedCornerShape(15.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(AuroraEmerald, AuroraAmberGold)
                            )
                        )
                        .clickable { onPlusClicked() }
                        .testTag("nav_plus_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Open Studio",
                        tint = Color(0xFF042117),
                        modifier = Modifier.size(24.dp)
                    )
                }

                BottomNavItem(
                    icon = Icons.Default.ChatBubbleOutline,
                    label = "Alerts",
                    tagKey = "inbox",
                    isSelected = currentTab == MainNavTab.INBOX,
                    showBadgeDot = unreadInboxCount > 0,
                    onClick = { onTabSelected(MainNavTab.INBOX) }
                )

                BottomNavItem(
                    icon = Icons.Default.Person,
                    label = "Space",
                    tagKey = "profile",
                    isSelected = currentTab == MainNavTab.PROFILE,
                    onClick = { onTabSelected(MainNavTab.PROFILE) }
                )
            }
        }
    }
}

@Composable
private fun BottomNavItem(
    icon: ImageVector,
    label: String,
    tagKey: String,
    isSelected: Boolean,
    showBadgeDot: Boolean = false,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .testTag("nav_item_$tagKey")
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(if (isSelected) AuroraEmerald.copy(alpha = 0.16f) else Color.Transparent)
                .padding(horizontal = 10.dp, vertical = 3.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (isSelected) AuroraEmerald else AuroraMutedSlate,
                modifier = Modifier.size(21.dp)
            )
            if (showBadgeDot) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(AuroraCoral)
                        .align(Alignment.TopEnd)
                        .offset(x = 4.dp, y = (-2).dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(1.dp))
        Text(
            text = label,
            fontFamily = OutfitFontFamily,
            color = if (isSelected) AuroraIvory else AuroraMutedSlate,
            fontSize = 10.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
        )
    }
}

private fun Context.findHostActivity(): Activity? {
    return AppSafety.findActivity(this)?.takeIf { AppSafety.isActivityAlive(it) }
}
