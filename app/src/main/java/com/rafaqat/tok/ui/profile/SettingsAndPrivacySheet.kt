package com.rafaqat.tok.ui.profile

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Comment
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.MailOutline
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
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
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.rafaqat.tok.BuildConfig
import com.rafaqat.tok.config.AdMobConfig
import com.rafaqat.tok.config.AppUpdateChecker
import com.rafaqat.tok.config.AppUpdateInfo
import com.rafaqat.tok.config.RafaqatTokConfig
import com.rafaqat.tok.data.model.AdsConfig
import com.rafaqat.tok.data.model.RafaqatUser
import com.rafaqat.tok.data.model.RemoteAppConfig
import com.rafaqat.tok.data.model.UserPrivacySettings
import com.rafaqat.tok.safety.AppSafety
import com.rafaqat.tok.ui.feed.VideoPlayerSupport
import com.rafaqat.tok.ui.theme.AuroraBorderSlate
import com.rafaqat.tok.ui.theme.AuroraCardSurface
import com.rafaqat.tok.ui.theme.AuroraEmerald
import com.rafaqat.tok.ui.theme.AuroraIvory
import com.rafaqat.tok.ui.theme.AuroraMidnightSurface
import com.rafaqat.tok.ui.theme.OutfitFontFamily
import com.rafaqat.tok.ui.theme.TikTokCardGray
import com.rafaqat.tok.ui.theme.TikTokCyan
import com.rafaqat.tok.ui.theme.TikTokDarkSurface
import com.rafaqat.tok.ui.theme.TikTokDividerGray
import com.rafaqat.tok.ui.theme.TikTokElevatedSurface
import com.rafaqat.tok.ui.theme.TikTokMutedGray
import com.rafaqat.tok.ui.theme.TikTokRed
import com.rafaqat.tok.ui.theme.TikTokWhite
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

private data class PickerConfig(
    val title: String,
    val options: List<Pair<String, String>>,
    val selected: String,
    val onSelect: (String) -> Unit
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsAndPrivacySheet(
    userProfile: RafaqatUser,
    adsConfig: AdsConfig = AdsConfig(),
    remoteConfig: RemoteAppConfig = RemoteAppConfig(),
    onOpenGoogleAccount: () -> Unit = {},
    onSyncCloud: () -> Unit = {},
    onUpdatePrivacySettings: (UserPrivacySettings) -> Unit = {},
    onUnblockUser: (String) -> Unit = {},
    onLogout: () -> Unit = {},
    onDeleteAccount: ((Result<Unit>) -> Unit) -> Unit = {},
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var cacheSizeBytes by remember { mutableLongStateOf(0L) }

    LaunchedEffect(Unit) {
        val bytes = withContext(Dispatchers.IO) {
            runCatching { VideoPlayerSupport.calculateCacheSizeBytes(context) }.getOrDefault(0L)
        }
        cacheSizeBytes = bytes
    }

    val privacy = userProfile.privacySettings
    var activePickerConfig by remember { mutableStateOf<PickerConfig?>(null) }
    var showBlockedAccountsDialog by remember { mutableStateOf(false) }
    var showDeleteAccountDialog by remember { mutableStateOf(false) }
    var legalDialogContent by remember { mutableStateOf<Pair<String, String>?>(null) }
    var isDeletingAccount by remember { mutableStateOf(false) }
    var isCheckingUpdate by remember { mutableStateOf(false) }
    var settingsUpdateInfo by remember { mutableStateOf<AppUpdateInfo?>(null) }

    LaunchedEffect(isDeletingAccount) {
        if (isDeletingAccount) {
            delay(25_000L)
            isDeletingAccount = false
        }
    }
    LaunchedEffect(isCheckingUpdate) {
        if (isCheckingUpdate) {
            delay(20_000L)
            isCheckingUpdate = false
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = TikTokDarkSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 16.dp)
                .testTag("settings_and_privacy_bottom_sheet")
        ) {
            // Compact Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(AuroraEmerald.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Settings",
                            tint = AuroraEmerald,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Settings & Privacy",
                        fontFamily = OutfitFontFamily,
                        color = AuroraIvory,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = TikTokWhite,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 520.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Linked Account Summary + Cloud Sync (No Add Account option)
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = AuroraCardSurface,
                        border = BorderStroke(0.8.dp, AuroraEmerald.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onDismiss()
                                onOpenGoogleAccount()
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AsyncImage(
                                model = userProfile.photoUrl.ifBlank { userProfile.avatarUrl },
                                contentDescription = "Account photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(AuroraMidnightSurface)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = userProfile.displayName.ifBlank { userProfile.name.ifBlank { "Creator" } },
                                    color = AuroraIvory,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = userProfile.email.ifBlank { "Signed in with Google" },
                                    color = TikTokMutedGray,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Surface(
                                onClick = {
                                    onSyncCloud()
                                    AppSafety.safeToast(context, "Syncing account...")
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = AuroraEmerald.copy(alpha = 0.16f),
                                border = BorderStroke(0.8.dp, AuroraEmerald.copy(alpha = 0.45f)),
                                modifier = Modifier.heightIn(min = 34.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Sync,
                                        contentDescription = "Sync",
                                        tint = AuroraEmerald,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Sync",
                                        color = AuroraEmerald,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                // Section Label: Essential Privacy
                item {
                    Text(
                        text = "PRIVACY",
                        color = TikTokMutedGray,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        modifier = Modifier.padding(start = 4.dp, top = 2.dp)
                    )
                }

                // Single Grouped Card for Essential Privacy Controls
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = AuroraCardSurface,
                        border = BorderStroke(0.8.dp, AuroraBorderSlate),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            CompactSwitchRow(
                                icon = Icons.Default.Lock,
                                title = "Private Account",
                                isChecked = privacy.isPrivateAccount,
                                testTag = "settings_privacy_toggle_private_account",
                                onCheckedChange = { isChecked ->
                                    onUpdatePrivacySettings(privacy.copy(isPrivateAccount = isChecked))
                                }
                            )
                            GroupRowDivider()
                            CompactSwitchRow(
                                icon = Icons.Default.Visibility,
                                title = "Activity Status",
                                isChecked = privacy.activityStatus,
                                testTag = "settings_privacy_toggle_activity_status",
                                onCheckedChange = { isChecked ->
                                    onUpdatePrivacySettings(privacy.copy(activityStatus = isChecked))
                                }
                            )
                            GroupRowDivider()
                            CompactValueRow(
                                icon = Icons.Default.Videocam,
                                title = "Clip Audience",
                                value = privacy.defaultVideoPrivacy,
                                testTag = "settings_privacy_item_videos",
                                onClick = {
                                    activePickerConfig = PickerConfig(
                                        title = "Who can watch your clips",
                                        options = listOf(
                                            "Everyone" to "Anyone on Vibza can watch",
                                            "Followers" to "Only approved followers can watch",
                                            "Friends" to "Only mutual friends can watch",
                                            "Only Me" to "Only visible in your private tab"
                                        ),
                                        selected = privacy.defaultVideoPrivacy,
                                        onSelect = { selected ->
                                            onUpdatePrivacySettings(privacy.copy(defaultVideoPrivacy = selected))
                                        }
                                    )
                                }
                            )
                            GroupRowDivider()
                            CompactValueRow(
                                icon = Icons.Default.Comment,
                                title = "Comments",
                                value = privacy.commentsPrivacy,
                                testTag = "settings_privacy_item_comments",
                                onClick = {
                                    activePickerConfig = PickerConfig(
                                        title = "Who can comment",
                                        options = listOf(
                                            "Everyone" to "Anyone who can watch your clips",
                                            "Followers" to "Only accounts following you",
                                            "Friends" to "Only mutual friends"
                                        ),
                                        selected = privacy.commentsPrivacy,
                                        onSelect = { selected ->
                                            onUpdatePrivacySettings(privacy.copy(commentsPrivacy = selected))
                                        }
                                    )
                                }
                            )
                            GroupRowDivider()
                            CompactValueRow(
                                icon = Icons.Default.MailOutline,
                                title = "Direct Messages",
                                value = privacy.directMessagesPrivacy,
                                testTag = "settings_privacy_item_direct_messages",
                                onClick = {
                                    activePickerConfig = PickerConfig(
                                        title = "Who can message you",
                                        options = listOf(
                                            "Everyone" to "Anyone on Vibza can message you",
                                            "Friends" to "Only mutual friends",
                                            "No One" to "Disable direct messages"
                                        ),
                                        selected = privacy.directMessagesPrivacy,
                                        onSelect = { selected ->
                                            onUpdatePrivacySettings(privacy.copy(directMessagesPrivacy = selected))
                                        }
                                    )
                                }
                            )
                            GroupRowDivider()
                            CompactValueRow(
                                icon = Icons.Default.Favorite,
                                title = "Liked Clips",
                                value = privacy.likesPrivacy,
                                testTag = "settings_privacy_item_likes",
                                onClick = {
                                    activePickerConfig = PickerConfig(
                                        title = "Who can see your liked clips",
                                        options = listOf(
                                            "Everyone" to "Anyone can view your liked tab",
                                            "Only Me" to "Only you can see your liked clips"
                                        ),
                                        selected = privacy.likesPrivacy,
                                        onSelect = { selected ->
                                            onUpdatePrivacySettings(privacy.copy(likesPrivacy = selected))
                                        }
                                    )
                                }
                            )
                            GroupRowDivider()
                            CompactValueRow(
                                icon = Icons.Default.Bookmark,
                                title = "Saved Clips",
                                value = privacy.savedVideosPrivacy,
                                testTag = "settings_privacy_item_saved",
                                onClick = {
                                    activePickerConfig = PickerConfig(
                                        title = "Who can see your saved clips",
                                        options = listOf(
                                            "Everyone" to "Anyone can view your saved tab",
                                            "Only Me" to "Only you can see your saved clips"
                                        ),
                                        selected = privacy.savedVideosPrivacy,
                                        onSelect = { selected ->
                                            onUpdatePrivacySettings(privacy.copy(savedVideosPrivacy = selected))
                                        }
                                    )
                                }
                            )
                            GroupRowDivider()
                            CompactValueRow(
                                icon = Icons.Default.Group,
                                title = "Following List",
                                value = privacy.followingListPrivacy,
                                testTag = "settings_privacy_item_following_list",
                                onClick = {
                                    activePickerConfig = PickerConfig(
                                        title = "Who can see accounts you follow",
                                        options = listOf(
                                            "Everyone" to "Anyone can see who you follow",
                                            "Only Me" to "Only you can view your following list"
                                        ),
                                        selected = privacy.followingListPrivacy,
                                        onSelect = { selected ->
                                            onUpdatePrivacySettings(privacy.copy(followingListPrivacy = selected))
                                        }
                                    )
                                }
                            )
                            GroupRowDivider()
                            CompactValueRow(
                                icon = Icons.Default.People,
                                title = "Followers List",
                                value = privacy.followersListPrivacy,
                                testTag = "settings_privacy_item_followers_list",
                                onClick = {
                                    activePickerConfig = PickerConfig(
                                        title = "Who can see your followers",
                                        options = listOf(
                                            "Everyone" to "Anyone can see your followers list",
                                            "Only Me" to "Only you can view your followers list"
                                        ),
                                        selected = privacy.followersListPrivacy,
                                        onSelect = { selected ->
                                            onUpdatePrivacySettings(privacy.copy(followersListPrivacy = selected))
                                        }
                                    )
                                }
                            )
                            GroupRowDivider()
                            CompactValueRow(
                                icon = Icons.Default.Block,
                                title = "Blocked Accounts",
                                value = if (privacy.blockedUserIds.isEmpty()) "0" else "${privacy.blockedUserIds.size}",
                                tint = if (privacy.blockedUserIds.isNotEmpty()) TikTokRed else TikTokCyan,
                                testTag = "settings_privacy_item_blocked_accounts",
                                onClick = { showBlockedAccountsDialog = true }
                            )
                        }
                    }
                }

                // Compact Storage Row
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = AuroraCardSurface,
                        border = BorderStroke(0.8.dp, AuroraBorderSlate),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        CompactValueRow(
                            icon = Icons.Default.Delete,
                            title = "Clear App Cache",
                            value = VideoPlayerSupport.formatBytes(cacheSizeBytes),
                            tint = TikTokCyan,
                            onClick = {
                                coroutineScope.launch {
                                    try {
                                        val remaining = withContext(Dispatchers.IO) {
                                            VideoPlayerSupport.clearAppCaches(context)
                                        }
                                        cacheSizeBytes = remaining
                                        AppSafety.safeToast(context, "Cache cleared!")
                                    } catch (c: CancellationException) {
                                        throw c
                                    } catch (_: Throwable) {
                                        AppSafety.safeToast(context, "Could not clear cache.")
                                    }
                                }
                            }
                        )
                    }
                }

                // Compact Legal & Support Card (Play Store Compliance)
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = AuroraCardSurface,
                        border = BorderStroke(0.8.dp, AuroraBorderSlate),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            CompactValueRow(
                                icon = Icons.Default.Policy,
                                title = "Privacy Policy",
                                value = "View",
                                tint = TikTokCyan,
                                testTag = "settings_privacy_policy_item",
                                onClick = {
                                    legalDialogContent = "Privacy Policy" to
                                        "Vibza uses Google Sign-In solely for creator authentication, stores uploaded clips & profile details in Firebase/Cloudinary, and displays ads via Google AdMob and Start.io. You can permanently delete your account and clips anytime from Settings.\n\nFull Policy:\nhttps://write.as/ss1vnuwzelbw6"
                                }
                            )
                            GroupRowDivider()
                            CompactValueRow(
                                icon = Icons.Default.Info,
                                title = "Community Guidelines",
                                value = "View",
                                tint = AuroraEmerald,
                                testTag = "settings_community_guidelines_item",
                                onClick = {
                                    legalDialogContent = "Community Guidelines" to
                                        "Share original short clips responsibly. Spam, harassment, hate speech, dangerous acts, and unauthorized content are prohibited. Creators can report or block accounts directly from any clip."
                                }
                            )
                            GroupRowDivider()
                            CompactValueRow(
                                icon = Icons.Default.SupportAgent,
                                title = "Contact Support",
                                value = "Email",
                                tint = TikTokCyan,
                                testTag = "settings_contact_support_item",
                                onClick = {
                                    val intent = Intent(Intent.ACTION_SENDTO).apply {
                                        data = Uri.parse("mailto:${AdMobConfig.SUPPORT_EMAIL}")
                                        putExtra(Intent.EXTRA_SUBJECT, "Vibza Support Request")
                                    }
                                    if (!AppSafety.safeStartActivity(context, intent)) {
                                        legalDialogContent = "Contact Support" to "Email us anytime at: ${AdMobConfig.SUPPORT_EMAIL}"
                                    }
                                }
                            )
                            GroupRowDivider()
                            CompactValueRow(
                                icon = Icons.Default.SystemUpdate,
                                title = "App Updates",
                                value = if (isCheckingUpdate) "Checking..." else "v${BuildConfig.VERSION_NAME}",
                                tint = AuroraEmerald,
                                testTag = "settings_check_updates_item",
                                onClick = {
                                    if (!isCheckingUpdate) {
                                        isCheckingUpdate = true
                                        coroutineScope.launch {
                                            try {
                                                val found = AppUpdateChecker.checkFromRemoteConfig(remoteConfig)
                                                    ?: AppUpdateChecker.checkLiveStoreUpdate()
                                                if (found != null) {
                                                    settingsUpdateInfo = found
                                                } else {
                                                    AppSafety.safeToast(
                                                        context,
                                                        "You are on the latest version (v${BuildConfig.VERSION_NAME})."
                                                    )
                                                }
                                            } catch (c: CancellationException) {
                                                throw c
                                            } catch (_: Throwable) {
                                                AppSafety.safeToast(context, "Could not check updates right now.")
                                            } finally {
                                                isCheckingUpdate = false
                                            }
                                        }
                                    }
                                }
                            )
                        }
                    }
                }

                // Compact Session Actions Footer (Side-by-Side)
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                onLogout()
                                onDismiss()
                            },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, AuroraBorderSlate),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = AuroraCardSurface,
                                contentColor = TikTokWhite
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Logout,
                                contentDescription = null,
                                tint = TikTokWhite,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Log Out",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }

                        OutlinedButton(
                            onClick = { showDeleteAccountDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, TikTokRed.copy(alpha = 0.55f)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = TikTokRed.copy(alpha = 0.12f),
                                contentColor = TikTokRed
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("settings_delete_account_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteForever,
                                contentDescription = null,
                                tint = TikTokRed,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Delete",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }

    // Modal Pickers
    activePickerConfig?.let { cfg ->
        PrivacyOptionPickerDialog(
            title = cfg.title,
            options = cfg.options,
            selectedOption = cfg.selected,
            onOptionSelected = { selected ->
                cfg.onSelect(selected)
                activePickerConfig = null
            },
            onDismiss = { activePickerConfig = null }
        )
    }

    if (showBlockedAccountsDialog) {
        BlockedAccountsDialog(
            blockedUids = privacy.blockedUserIds,
            onUnblock = { unblockUid ->
                onUnblockUser(unblockUid)
            },
            onDismiss = { showBlockedAccountsDialog = false }
        )
    }

    if (showDeleteAccountDialog) {
        AlertDialog(
            onDismissRequest = { if (!isDeletingAccount) showDeleteAccountDialog = false },
            containerColor = TikTokDarkSurface,
            titleContentColor = TikTokWhite,
            textContentColor = TikTokMutedGray,
            title = {
                Text(
                    text = "Delete Vibza Account?",
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "This permanently deletes your Vibza profile, uploaded clips, and sign-in account. This action cannot be undone.",
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                Button(
                    enabled = !isDeletingAccount,
                    onClick = {
                        isDeletingAccount = true
                        onDeleteAccount { result ->
                            isDeletingAccount = false
                            result.onSuccess {
                                showDeleteAccountDialog = false
                                onDismiss()
                            }.onFailure { err ->
                                showDeleteAccountDialog = false
                                AppSafety.safeToast(
                                    context,
                                    err.message ?: "Could not delete account.",
                                    Toast.LENGTH_LONG
                                )
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TikTokRed),
                    modifier = Modifier.testTag("confirm_delete_account_button")
                ) {
                    Text(
                        text = if (isDeletingAccount) "Deleting..." else "Delete Permanently",
                        color = TikTokWhite,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !isDeletingAccount,
                    onClick = { showDeleteAccountDialog = false }
                ) {
                    Text("Cancel", color = TikTokWhite)
                }
            }
        )
    }

    legalDialogContent?.let { (title, body) ->
        AlertDialog(
            onDismissRequest = { legalDialogContent = null },
            containerColor = TikTokDarkSurface,
            titleContentColor = TikTokWhite,
            textContentColor = TikTokMutedGray,
            title = {
                Text(
                    text = title,
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(text = body, fontSize = 13.sp, lineHeight = 19.sp)
            },
            dismissButton = if (title == "Privacy Policy") {
                {
                    TextButton(
                        onClick = {
                            AppSafety.safeOpenUrl(
                                context,
                                "https://write.as/ss1vnuwzelbw6",
                                "Could not open Privacy Policy link."
                            )
                        }
                    ) {
                        Text("Read Online", color = TikTokCyan, fontWeight = FontWeight.Bold)
                    }
                }
            } else null,
            confirmButton = {
                TextButton(onClick = { legalDialogContent = null }) {
                    Text("Close", color = AuroraEmerald, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    settingsUpdateInfo?.let { info ->
        AlertDialog(
            onDismissRequest = { if (!info.isForceUpdate) settingsUpdateInfo = null },
            containerColor = TikTokDarkSurface,
            titleContentColor = TikTokWhite,
            textContentColor = TikTokMutedGray,
            title = {
                Text(
                    text = "Update Available (${info.latestVersionName})",
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "${info.releaseNotes}\n\nInstalled: v${BuildConfig.VERSION_NAME}",
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        AppUpdateChecker.openUpdateUrl(context, info.updateUrl)
                        if (!info.isForceUpdate) settingsUpdateInfo = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AuroraEmerald),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Update Now", color = Color(0xFF042117), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = if (!info.isForceUpdate) {
                {
                    TextButton(
                        onClick = { settingsUpdateInfo = null },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Later", color = TikTokWhite)
                    }
                }
            } else null
        )
    }
}

@Composable
private fun GroupRowDivider() {
    HorizontalDivider(
        thickness = 0.5.dp,
        color = AuroraBorderSlate.copy(alpha = 0.55f),
        modifier = Modifier.padding(start = 42.dp, end = 12.dp)
    )
}

@Composable
private fun CompactValueRow(
    icon: ImageVector,
    title: String,
    value: String,
    tint: Color = AuroraEmerald,
    testTag: String = "",
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .then(if (testTag.isNotBlank()) Modifier.testTag(testTag) else Modifier)
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = tint,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = title,
            color = TikTokWhite,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Surface(
            color = AuroraMidnightSurface.copy(alpha = 0.85f),
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(0.6.dp, AuroraBorderSlate)
        ) {
            Text(
                text = value,
                color = TikTokCyan,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }
        Spacer(modifier = Modifier.width(4.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = TikTokMutedGray,
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun CompactSwitchRow(
    icon: ImageVector,
    title: String,
    isChecked: Boolean,
    testTag: String = "",
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .then(if (testTag.isNotBlank()) Modifier.testTag(testTag) else Modifier)
            .clickable { onCheckedChange(!isChecked) }
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = if (isChecked) AuroraEmerald else TikTokMutedGray,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = title,
            color = TikTokWhite,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Switch(
            checked = isChecked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.scale(0.84f),
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color(0xFF042117),
                checkedTrackColor = AuroraEmerald,
                uncheckedThumbColor = TikTokMutedGray,
                uncheckedTrackColor = TikTokDividerGray
            )
        )
    }
}

@Composable
private fun PrivacyOptionPickerDialog(
    title: String,
    options: List<Pair<String, String>>,
    selectedOption: String,
    onOptionSelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = TikTokDarkSurface,
            border = BorderStroke(1.dp, TikTokDividerGray),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("privacy_option_picker_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        color = TikTokWhite,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = TikTokMutedGray
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                options.forEach { (optionName, description) ->
                    val isSelected = selectedOption.equals(optionName, ignoreCase = true)
                    Surface(
                        onClick = { onOptionSelected(optionName) },
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected) AuroraEmerald.copy(alpha = 0.14f) else TikTokCardGray,
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) AuroraEmerald else Color.Transparent
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp)
                            .testTag("privacy_option_${optionName.lowercase().replace(" ", "_")}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = optionName,
                                    color = if (isSelected) AuroraEmerald else TikTokWhite,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                if (description.isNotBlank()) {
                                    Text(
                                        text = description,
                                        color = TikTokMutedGray,
                                        fontSize = 11.5.sp
                                    )
                                }
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Selected",
                                    tint = AuroraEmerald,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BlockedAccountsDialog(
    blockedUids: List<String>,
    onUnblock: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var blockedUsersList by remember { mutableStateOf<List<Triple<String, String, String>>>(emptyList()) }
    var isLoading by remember { mutableStateOf(blockedUids.isNotEmpty()) }
    var unblockingUids by remember { mutableStateOf<Set<String>>(emptySet()) }

    LaunchedEffect(blockedUids) {
        if (blockedUids.isEmpty()) {
            blockedUsersList = emptyList()
            unblockingUids = emptySet()
            isLoading = false
            return@LaunchedEffect
        }
        isLoading = true
        unblockingUids = unblockingUids.intersect(blockedUids.toSet())
        try {
            val db = AppSafety.safeFirestore(context)
            if (db == null) {
                blockedUsersList = blockedUids.map { uid ->
                    Triple(uid, "Blocked Account", uid.take(8))
                }
            } else {
                val fetched = mutableListOf<Triple<String, String, String>>()
                for (uid in blockedUids.filter { it.isNotBlank() }) {
                    try {
                        val snap = db
                            .collection(RafaqatTokConfig.COLLECTION_USERS)
                            .document(uid)
                            .get()
                            .await()
                        if (snap.exists()) {
                            val name = snap.getString("displayName") ?: snap.getString("name") ?: "User"
                            val uname = snap.getString("username") ?: uid.take(6)
                            fetched.add(Triple(uid, name, uname))
                        } else {
                            fetched.add(Triple(uid, "Blocked User", uid.take(8)))
                        }
                    } catch (c: CancellationException) {
                        throw c
                    } catch (_: Throwable) {
                        fetched.add(Triple(uid, "Blocked Account", uid.take(8)))
                    }
                }
                blockedUsersList = fetched
            }
        } finally {
            isLoading = false
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = TikTokDarkSurface,
            border = BorderStroke(1.dp, TikTokDividerGray),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("blocked_accounts_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Block,
                            contentDescription = null,
                            tint = TikTokRed,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Blocked Accounts",
                            color = TikTokWhite,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = TikTokMutedGray
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (isLoading) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = TikTokCyan, modifier = Modifier.size(30.dp))
                    }
                } else if (blockedUsersList.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 26.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.Block,
                            contentDescription = null,
                            tint = TikTokMutedGray,
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "No Blocked Accounts",
                            color = TikTokWhite,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Accounts you block won't be able to view your profile or clips.",
                            color = TikTokMutedGray,
                            fontSize = 11.5.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        itemsIndexed(blockedUsersList, key = { idx, entry -> "blk_${idx}_${entry.first}" }) { _, (uid, name, uname) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(TikTokCardGray, RoundedCornerShape(10.dp))
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(TikTokElevatedSurface),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = name.take(1).uppercase(),
                                            color = TikTokWhite,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = name,
                                            color = TikTokWhite,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "@$uname",
                                            color = TikTokMutedGray,
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                                val isUnblocking = unblockingUids.contains(uid)
                                Button(
                                    enabled = !isUnblocking,
                                    onClick = {
                                        unblockingUids = unblockingUids + uid
                                        onUnblock(uid)
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = TikTokElevatedSurface),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.testTag("unblock_button_$uid")
                                ) {
                                    Text(
                                        text = if (isUnblocking) "..." else "Unblock",
                                        color = TikTokWhite,
                                        fontSize = 12.sp,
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
