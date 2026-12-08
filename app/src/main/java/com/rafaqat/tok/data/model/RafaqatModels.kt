package com.rafaqat.tok.data.model

import androidx.annotation.Keep
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.Exclude
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName

@Keep
@IgnoreExtraProperties
data class UserPrivacySettings(
    val likesPrivacy: String = "Only Me", // "Everyone", "Only Me"
    val commentsPrivacy: String = "Everyone", // "Everyone", "Followers", "Friends"
    val followingListPrivacy: String = "Everyone", // "Everyone", "Only Me"
    val followersListPrivacy: String = "Everyone", // "Everyone", "Only Me"
    @get:PropertyName("isPrivateAccount") @field:PropertyName("isPrivateAccount")
    val isPrivateAccount: Boolean = false, // false = Public, true = Private Account
    val defaultVideoPrivacy: String = "Everyone", // "Everyone", "Followers", "Friends", "Only Me"
    val savedVideosPrivacy: String = "Only Me", // "Everyone", "Only Me"
    val activityStatus: Boolean = true, // On / Off
    val directMessagesPrivacy: String = "Everyone", // "Everyone", "Friends", "No One"
    val blockedUserIds: List<String> = emptyList()
)

@Keep
@IgnoreExtraProperties
data class RafaqatUser(
    @DocumentId val uid: String = "",
    val name: String = "",
    val displayName: String = "",
    val username: String = "",
    val avatarUrl: String = "",
    val photoUrl: String = "",
    val bio: String = "",
    val followersCount: Long = 0L,
    val followingCount: Long = 0L,
    val totalLikes: Long = 0L,
    val postsCount: Long = 0L,
    @get:PropertyName("isVerified") @field:PropertyName("isVerified")
    val isVerified: Boolean = false,
    val email: String = "",
    @get:PropertyName("isGoogleLinked") @field:PropertyName("isGoogleLinked")
    val isGoogleLinked: Boolean = false,
    val googleAccountName: String = "",
    val coinsBalance: Long = 0L,
    val boostStartedAt: Long = 0L,
    val boostExpiresAt: Long = 0L,
    val boostBaselineViews: Long = 0L,
    val boostBaselineLikes: Long = 0L,
    val boostBaselineFollowers: Long = 0L,
    val monetizeStatus: String = "none", // "none", "pending", "active", "rejected"
    val monetizeAppliedAt: Long = 0L,
    val monetizeBalancePkr: Long = 0L,
    val monetizeLifetimeEarnedPkr: Long = 0L,
    val monetizeSyncedViews: Long = 0L,
    val monetizePendingWithdrawPkr: Long = 0L,
    val inviteCode: String = "",
    val referredByUid: String = "",
    val referredByCode: String = "",
    val verifiedInvitesCount: Long = 0L,
    val pendingInvitesCount: Long = 0L,
    val signupDeviceId: String = "",
    val instagramHandle: String = "",
    val youtubeChannel: String = "",
    val liveTimeoutUntil: Long = 0L,
    val liveStrikesCount: Int = 0,
    @get:PropertyName("isLiveBanned") @field:PropertyName("isLiveBanned")
    val isLiveBanned: Boolean = false,
    val liveBanReason: String = "",
    val privacySettings: UserPrivacySettings = UserPrivacySettings(),
    val lastActiveAt: Long = 0L,
    val createdAt: Long = System.currentTimeMillis()
)

@Keep
@IgnoreExtraProperties
data class VideoPost(
    @DocumentId val id: String = "",
    val videoId: String = "",
    val videoUrl: String = "",
    val thumbnailUrl: String = "",
    val caption: String = "",
    val userId: String = "",
    val username: String = "",
    val userAvatar: String = "",
    val uploaderUsername: String = "",
    val uploaderAvatar: String = "",
    val likes: Long = 0L,
    val likesCount: Long = 0L,
    val views: Long = 0L,
    val viewsCount: Long = 0L,
    val savesCount: Long = 0L,
    val commentsCount: Long = 0L,
    val repostsCount: Long = 0L,
    @get:PropertyName("isPinned") @field:PropertyName("isPinned")
    val isPinned: Boolean = false,
    @get:PropertyName("isPrivate") @field:PropertyName("isPrivate")
    val isPrivate: Boolean = false,
    val privacy: String = "Everyone", // "Everyone", "Followers", "Friends", "Only Me"
    val allowComments: Boolean = true,
    @get:Exclude val isReposted: Boolean = false,
    @get:Exclude val isLikedByMe: Boolean = false,
    @get:Exclude val isSavedByMe: Boolean = false,
    val soundId: String = "",
    val soundName: String = "",
    val boostExpiresAt: Long = 0L,
    val timestamp: Long = System.currentTimeMillis()
)

@Keep
@IgnoreExtraProperties
data class VideoComment(
    @DocumentId val id: String = "",
    val videoId: String = "",
    val userId: String = "",
    val username: String = "",
    val userAvatar: String = "",
    val text: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

@Keep
@IgnoreExtraProperties
data class SoundTrack(
    @DocumentId val id: String = "",
    val title: String = "",
    val author: String = "",
    val coverUrl: String = "",
    val durationLabel: String = "00:30",
    val videosCount: Long = 0L,
    @get:PropertyName("isTrending") @field:PropertyName("isTrending")
    val isTrending: Boolean = false
)

@Keep
@IgnoreExtraProperties
data class ProfileViewEvent(
    @DocumentId val id: String = "",
    val viewerId: String = "",
    val viewerName: String = "",
    val viewerUsername: String = "",
    val viewerAvatar: String = "",
    val viewedAtMillis: Long = System.currentTimeMillis()
)

data class VideoDraft(
    val id: String,
    val videoUriString: String,
    val caption: String,
    val category: String,
    val locationTag: String,
    val soundName: String,
    val filterName: String,
    val coverUriString: String = "",
    val savedAtMillis: Long = System.currentTimeMillis()
)

data class ShopProduct(
    val id: String,
    val title: String,
    val customerPricePkr: Long
)

enum class CameraVisualFilter(val label: String, val tintOverlay: androidx.compose.ui.graphics.Color) {
    NORMAL("Normal", androidx.compose.ui.graphics.Color.Transparent),
    WARM("Warm", androidx.compose.ui.graphics.Color(0x38FF8A00)),
    COOL("Cool", androidx.compose.ui.graphics.Color(0x3800B0FF)),
    VINTAGE("Vintage", androidx.compose.ui.graphics.Color(0x40A1887F)),
    CYBERPUNK("Cyberpunk", androidx.compose.ui.graphics.Color(0x42D500F9)),
    BW("B&W", androidx.compose.ui.graphics.Color(0x66000000)),
    VIVID("Vivid", androidx.compose.ui.graphics.Color(0x33FE2C55))
}

@Keep
@IgnoreExtraProperties
data class LiveStreamSession(
    @DocumentId val id: String = "",
    val hostUid: String = "",
    val hostName: String = "",
    val hostUsername: String = "",
    val hostAvatar: String = "",
    val hostFollowersCount: Long = 0L,
    val title: String = "",
    val streamUrl: String = "",
    val viewerCount: Long = 0L,
    val coinsCount: Long = 0L,
    val isFriend: Boolean = false,
    val isFollowing: Boolean = false,
    val isLive: Boolean = true,
    val durationMinutesQuota: Int = 15,
    val startedAtMillis: Long = System.currentTimeMillis(),
    val guestSeats: List<LiveGuestSeat> = emptyList(),
    val tags: List<String> = emptyList(),
    val isVideoBlackedOut: Boolean = false,
    val blackoutReason: String = "",
    val isAgeRestricted18Plus: Boolean = false,
    val isFriendsOnly: Boolean = false,
    val isFlagSecureEnabled: Boolean = false,
    val isEmergencyCut: Boolean = false
)

@Keep
@IgnoreExtraProperties
data class LiveGuestSeat(
    val seatIndex: Int = 1,
    val guestUid: String = "",
    val guestName: String = "",
    val guestAvatar: String = "",
    val isSpeaking: Boolean = false,
    val isMuted: Boolean = false,
    val isVideoBlackedOut: Boolean = false
)

@Keep
@IgnoreExtraProperties
data class LiveCommentMessage(
    @DocumentId val id: String = "",
    val senderName: String = "",
    val senderAvatar: String = "",
    val message: String = "",
    val badge: String? = null,
    val isGift: Boolean = false,
    val giftIcon: String? = null,
    val giftCoins: Long = 0L,
    val timestamp: Long = System.currentTimeMillis()
)

data class LiveGift(
    val id: String,
    val name: String,
    val coins: Long,
    val emoji: String,
    val bannerText: String
)

enum class LiveModerationAction(val label: String, val description: String) {
    MUTE_VOICE("Mute User (Voice)", "Disable microphone for the current session"),
    BLACKOUT_CAMERA("Camera Blackout Shield", "Blackout user video feed and disable camera/audio"),
    KICK("Kick from Live", "Remove user from live room and disconnect audio/video"),
    BAN_10_MIN("Ban from Live (10 Mins)", "Impose immediate 10-minute timeout policy suspension"),
    BAN_24_HR("Ban from Live (24 Hours)", "Impose 24-hour severe violation lock"),
    TERMINATE_ROOM("Terminate Live Broadcast", "Immediately terminate room and suspend host for 10 minutes")
}

enum class LiveReportCategory(val label: String, val description: String) {
    NUDITY("Nudity or Sexual Activity", "Explicit nudity, pornography, or sexually suggestive acts"),
    VIOLENCE("Violence, Hate Speech & Fights", "Physical fights, verbal violence, hate speech, threats"),
    HARASSMENT("Harassment or Bullying", "Targeted harassment, humiliation, or personal attacks"),
    DANGEROUS("Dangerous Acts", "Self-harm, hazardous stunts, or illegal activities")
}

@Keep
@IgnoreExtraProperties
data class LiveViolationRecord(
    @DocumentId val id: String = "",
    val streamId: String = "",
    val offenderUid: String = "",
    val offenderUsername: String = "",
    val reason: String = "",
    val actionTaken: String = "WARNING",
    val bannedUntilMillis: Long = 0L,
    val reporterUid: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

@Keep
@IgnoreExtraProperties
data class LiveReportTicket(
    @DocumentId val id: String = "",
    val streamId: String = "",
    val reportedUid: String = "",
    val reportedUsername: String = "",
    val reporterUid: String = "",
    val category: String = "",
    val details: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

@Keep
@IgnoreExtraProperties
data class LiveSecurityAudit(
    @DocumentId val id: String = "",
    val streamId: String = "",
    val hostUid: String = "",
    val action: String = "EMERGENCY_CUT",
    val moderatorUid: String = "",
    val reason: String = "",
    val isEmergencyCut: Boolean = true,
    val purgedVideoChunks: Boolean = true,
    val snapshotData: Map<String, Any>? = null,
    val timestamp: Long = System.currentTimeMillis()
)

@Keep
@IgnoreExtraProperties
data class VideoTemplate(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val thumbnailUrl: String = "",
    val videoUrl: String = "",
    val soundName: String = "",
    val clipsCount: Int = 3,
    val usageCount: Long = 0L,
    val creatorUsername: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

@Keep
@IgnoreExtraProperties
data class RemoteAppConfig(
    val maintenanceMode: Boolean = false,
    val maintenanceMessage: String = "",
    val disableLiveStreaming: Boolean = false,
    val disableVideoUploads: Boolean = false,
    val disableRechargeAndWithdraw: Boolean = false,
    val emergencyLockdown: Boolean = false,
    val latestVersionCode: Long = 0L,
    val latestVersionName: String = "",
    val updateUrl: String = "",
    val updateMessage: String = "",
    val forceUpdate: Boolean = false
) {
    val isAppBlocked: Boolean get() = maintenanceMode || emergencyLockdown
    val blockMessage: String
        get() = maintenanceMessage.ifBlank {
            if (emergencyLockdown) "Vibza is temporarily locked. Please try again later."
            else "System upgrades in progress. We will be back shortly."
        }
}

object RemoteConfigGate {
    @Volatile
    var current: RemoteAppConfig = RemoteAppConfig()
}

@Keep
@IgnoreExtraProperties
data class NotificationEvent(
    @DocumentId val id: String = "",
    val type: String = "like", // "like", "comment", "follow", "repost"
    val fromUid: String = "",
    val fromUsername: String = "",
    val fromAvatar: String = "",
    val videoId: String = "",
    val message: String = "",
    val read: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)

@Keep
@IgnoreExtraProperties
data class ChatThread(
    @DocumentId val id: String = "",
    val participants: List<String> = emptyList(),
    val participantNames: Map<String, String> = emptyMap(),
    val participantAvatars: Map<String, String> = emptyMap(),
    val lastMessage: String = "",
    val lastTimestamp: Long = System.currentTimeMillis()
)

@Keep
@IgnoreExtraProperties
data class DirectMessage(
    @DocumentId val id: String = "",
    val chatId: String = "",
    val senderUid: String = "",
    val senderName: String = "",
    val text: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

@Keep
@IgnoreExtraProperties
data class DailyTaskProgress(
    @DocumentId val dateKey: String = "",
    val uploadRewardCount: Int = 0,
    val uploadCoinsToday: Long = 0L,
    val rewardedVideoIds: List<String> = emptyList(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Keep
@IgnoreExtraProperties
data class WithdrawRequestItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val amount: Long = 0L,
    val method: String = "",
    val accountInfo: String = "",
    val accountTitle: String = "",
    val source: String = "monetization_pkr",
    val status: String = "pending",
    val timestamp: Long = System.currentTimeMillis()
)

data class VideoUploadResult(
    val post: VideoPost,
    val coinsEarned: Long = 0L,
    val dailyUploadCount: Int = 0,
    val dailyRewardCapReached: Boolean = false,
    val skippedNonPublic: Boolean = false
)

@Keep
@IgnoreExtraProperties
data class SponsoredAdItem(
    @DocumentId val id: String = "",
    val title: String = "",
    val subtitle: String = "",
    val ctaText: String = "Learn More",
    val badgeText: String = "Ad",
    val clickUrl: String = "",
    val imageUrl: String = "",
    val videoUrl: String = "",
    val advertiserName: String = "Sponsored",
    val active: Boolean = true,
    val priority: Int = 0
)

@Keep
@IgnoreExtraProperties
data class AdsConfig(
    @get:PropertyName("isEnabled") @field:PropertyName("isEnabled")
    val isEnabled: Boolean = true,
    val feedAdInterval: Int = 5,
    val followAdInterval: Int = 5,
    val optionAdInterval: Int = 5,
    val defaultTitle: String = "",
    val defaultSubtitle: String = "",
    val defaultBadge: String = "Ad",
    val defaultCtaText: String = "Visit",
    val defaultClickUrl: String = "",
    val defaultImageUrl: String = "",
    val defaultVideoUrl: String = "",
    val creatorSharePercent: Int = 70,
    val adminSharePercent: Int = 30,
    val adRatePer1000AdsPkr: Long = 0L,
    val sponsoredAds: List<SponsoredAdItem> = emptyList()
) {
    val feedAdsPer1000Videos: Long
        get() = 1_000L / feedAdInterval.coerceAtLeast(1)

    val grossRevenuePer1000ViewsPkr: Long
        get() = (adRatePer1000AdsPkr.coerceAtLeast(0L) * feedAdsPer1000Videos) / 1_000L

    val creatorPer1000ViewsPkr: Long
        get() = (grossRevenuePer1000ViewsPkr * creatorSharePercent.coerceIn(0, 100)) / 100L

    val adminPer1000ViewsPkr: Long
        get() = (grossRevenuePer1000ViewsPkr - creatorPer1000ViewsPkr).coerceAtLeast(0L)

    val creatorPer1MViewsPkr: Long
        get() = creatorPer1000ViewsPkr * 1_000L

    val adminPer1MViewsPkr: Long
        get() = adminPer1000ViewsPkr * 1_000L
}

@Keep
@IgnoreExtraProperties
data class ReferralInviteItem(
    @DocumentId val id: String = "",
    val inviterUid: String = "",
    val inviteeUid: String = "",
    val inviteeName: String = "",
    val inviteeUsername: String = "",
    val inviteeAvatar: String = "",
    val inviteCode: String = "",
    val deviceId: String = "",
    val status: String = "pending", // "pending" until invitee uploads 1 public clip, then "verified"
    val createdAt: Long = System.currentTimeMillis(),
    val verifiedAt: Long = 0L
)

data class SavedAccountEntry(
    val uid: String = "",
    val displayName: String = "",
    val username: String = "",
    val email: String = "",
    val photoUrl: String = "",
    val lastUsedAt: Long = 0L
)

data class PublicFeedResult(
    val videos: List<VideoPost> = emptyList(),
    val isLoading: Boolean = true,
    val isPermissionDenied: Boolean = false,
    val errorMessage: String? = null
)
