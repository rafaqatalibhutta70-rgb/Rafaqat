package com.rafaqat.tok.ui.inbox

import android.text.format.DateUtils
import android.widget.Toast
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddComment
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Comment
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MarkChatUnread
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.rafaqat.tok.data.model.AdsConfig
import com.rafaqat.tok.data.model.ChatThread
import com.rafaqat.tok.data.model.DirectMessage
import com.rafaqat.tok.data.model.NotificationEvent
import com.rafaqat.tok.data.model.RafaqatUser
import com.rafaqat.tok.safety.AppSafety
import com.rafaqat.tok.ui.components.InlineSponsoredAdCard
import com.rafaqat.tok.ui.theme.AuroraBorderSlate
import com.rafaqat.tok.ui.theme.AuroraCardSurface
import com.rafaqat.tok.ui.theme.AuroraCoral
import com.rafaqat.tok.ui.theme.AuroraEmerald
import com.rafaqat.tok.ui.theme.AuroraIvory
import com.rafaqat.tok.ui.theme.AuroraMidnightSurface
import com.rafaqat.tok.ui.theme.OutfitFontFamily
import com.rafaqat.tok.ui.theme.TikTokBlack
import com.rafaqat.tok.ui.theme.TikTokCardGray
import com.rafaqat.tok.ui.theme.TikTokCyan
import com.rafaqat.tok.ui.theme.TikTokDarkSurface
import com.rafaqat.tok.ui.theme.TikTokDividerGray
import com.rafaqat.tok.ui.theme.TikTokElevatedSurface
import com.rafaqat.tok.ui.theme.TikTokMutedGray
import com.rafaqat.tok.ui.theme.TikTokRed
import com.rafaqat.tok.ui.theme.TikTokWhite
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

private sealed interface InboxNotifEntry {
    val entryKey: String
    data class Event(val notif: NotificationEvent) : InboxNotifEntry {
        override val entryKey: String = "notif_${notif.id}"
    }
    data class AdSlot(val slotIndex: Int) : InboxNotifEntry {
        override val entryKey: String = "notif_ad_$slotIndex"
    }
}

private sealed interface InboxChatEntry {
    val entryKey: String
    data class Thread(val thread: ChatThread) : InboxChatEntry {
        override val entryKey: String = "chat_${thread.id}"
    }
    data class AdSlot(val slotIndex: Int) : InboxChatEntry {
        override val entryKey: String = "chat_ad_$slotIndex"
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TikTokInboxScreen(
    isUserLoggedIn: Boolean,
    currentUser: RafaqatUser,
    notifications: List<NotificationEvent>,
    chatThreads: List<ChatThread>,
    allUsers: List<RafaqatUser>,
    observeMessages: (String) -> Flow<List<DirectMessage>>,
    onSendDirectMessage: (String, String, (Result<String>) -> Unit) -> Unit,
    onMarkNotificationsRead: () -> Unit,
    onOpenUserProfile: (String) -> Unit,
    onOpenVideo: (String) -> Unit,
    onSignInClick: () -> Unit,
    adsConfig: AdsConfig = AdsConfig(),
    initialChatPeer: RafaqatUser? = null,
    onConsumeInitialChatPeer: () -> Unit = {}
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Activity, 1 = Messages
    var showNewChatPicker by remember { mutableStateOf(false) }
    var activeChatPeer by remember { mutableStateOf<Triple<String, String, String>?>(null) } // uid, name, avatar

    val currentNowMillis by produceState(initialValue = System.currentTimeMillis()) {
        while (true) {
            delay(60_000L)
            value = System.currentTimeMillis()
        }
    }

    LaunchedEffect(initialChatPeer) {
        initialChatPeer?.let { target ->
            if (target.uid.isNotBlank()) {
                selectedTab = 1
                activeChatPeer = Triple(
                    target.uid,
                    target.username.ifBlank { target.displayName.ifBlank { "creator" } },
                    target.avatarUrl.ifBlank { target.photoUrl }
                )
            }
            onConsumeInitialChatPeer()
        }
    }

    LaunchedEffect(selectedTab, notifications.size, isUserLoggedIn) {
        if (isUserLoggedIn && selectedTab == 0 && notifications.any { !it.read }) {
            delay(1500L)
            runCatching { onMarkNotificationsRead() }
        }
    }

    val unreadCount = remember(notifications) { notifications.count { !it.read } }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(TikTokBlack)
            .windowInsetsPadding(WindowInsets.statusBars)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Alerts & Chats",
                    fontFamily = OutfitFontFamily,
                    color = AuroraIvory,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
                if (isUserLoggedIn) {
                    Surface(
                        onClick = {
                            selectedTab = 1
                            showNewChatPicker = true
                        },
                        shape = CircleShape,
                        color = AuroraCardSurface,
                        border = BorderStroke(1.dp, AuroraBorderSlate),
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("inbox_new_message_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.AddComment,
                                contentDescription = "New message",
                                tint = AuroraEmerald,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }

            if (!isUserLoggedIn) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.widthIn(max = 360.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = TikTokElevatedSurface,
                            modifier = Modifier.size(72.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Notifications,
                                    contentDescription = "Inbox notifications",
                                    tint = TikTokCyan,
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                        Text(
                            text = "Notifications & Messages",
                            color = TikTokWhite,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Sign in with Google to receive real-time activity alerts and send direct messages.",
                            color = TikTokMutedGray,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(18.dp))
                        Button(
                            onClick = onSignInClick,
                            colors = ButtonDefaults.buttonColors(containerColor = TikTokRed),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.testTag("inbox_sign_in_button")
                        ) {
                            Text("Sign in with Google", color = TikTokWhite, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                return@Column
            }

            // Segmented Pill Switcher (Aurora Obsidian)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = AuroraMidnightSurface,
                border = BorderStroke(1.dp, AuroraBorderSlate),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        onClick = { selectedTab = 0 },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selectedTab == 0) AuroraEmerald else Color.Transparent,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("inbox_activity_tab")
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(vertical = 10.dp)
                        ) {
                            Text(
                                text = "Activity",
                                fontFamily = OutfitFontFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (selectedTab == 0) Color(0xFF042117) else TikTokMutedGray
                            )
                            if (unreadCount > 0) {
                                Spacer(Modifier.width(6.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(if (selectedTab == 0) Color(0xFF042117) else AuroraCoral)
                                        .padding(horizontal = 6.dp, vertical = 1.dp)
                                ) {
                                    Text(
                                        text = if (unreadCount > 99) "99+" else unreadCount.toString(),
                                        color = AuroraIvory,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    Surface(
                        onClick = { selectedTab = 1 },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selectedTab == 1) AuroraEmerald else Color.Transparent,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("inbox_messages_tab")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(vertical = 10.dp)
                        ) {
                            Text(
                                text = "Messages (${chatThreads.size})",
                                fontFamily = OutfitFontFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (selectedTab == 1) Color(0xFF042117) else TikTokMutedGray
                            )
                        }
                    }
                }
            }

            if (selectedTab == 0) {
                if (notifications.isEmpty()) {
                    EmptyInboxState(
                        icon = Icons.Default.Notifications,
                        title = "No Activity Yet",
                        subtitle = "Likes, comments, new followers, and reposts on your videos will appear here in real time."
                    )
                } else {
                    val notifEntries = remember(notifications, adsConfig.isEnabled, adsConfig.optionAdInterval) {
                        val interval = adsConfig.optionAdInterval.coerceAtLeast(1)
                        val list = mutableListOf<InboxNotifEntry>()
                        var adSlot = 0
                        notifications.distinctBy { it.id }.forEachIndexed { idx, notif ->
                            list.add(InboxNotifEntry.Event(notif))
                            if (adsConfig.isEnabled && (idx + 1) % interval == 0) {
                                list.add(InboxNotifEntry.AdSlot(adSlot++))
                            }
                        }
                        list
                    }
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(vertical = 8.dp, horizontal = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        itemsIndexed(
                            items = notifEntries,
                            key = { idx, entry -> "${idx}_${entry.entryKey}" }
                        ) { _, entry ->
                            when (entry) {
                                is InboxNotifEntry.AdSlot -> {
                                    InlineSponsoredAdCard(
                                        adsConfig = adsConfig,
                                        slotIndex = entry.slotIndex,
                                        placementLabel = "Activity Ad"
                                    )
                                }
                                is InboxNotifEntry.Event -> {
                                    val notif = entry.notif
                                    NotificationRow(
                                        notif = notif,
                                        nowMillis = currentNowMillis,
                                        onClick = {
                                            if (notif.videoId.isNotBlank()) {
                                                onOpenVideo(notif.videoId)
                                            } else if (notif.fromUid.isNotBlank()) {
                                                onOpenUserProfile(notif.fromUid)
                                            }
                                        },
                                        onAvatarClick = {
                                            if (notif.fromUid.isNotBlank()) {
                                                onOpenUserProfile(notif.fromUid)
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                if (chatThreads.isEmpty()) {
                    EmptyInboxState(
                        icon = Icons.Default.ChatBubbleOutline,
                        title = "No Messages Yet",
                        subtitle = "Tap + above to start a real conversation with creators on Vibza.",
                        actionLabel = "Start a Chat",
                        onAction = { showNewChatPicker = true }
                    )
                } else {
                    val chatEntries = remember(chatThreads, adsConfig.isEnabled, adsConfig.optionAdInterval) {
                        val interval = adsConfig.optionAdInterval.coerceAtLeast(1)
                        val list = mutableListOf<InboxChatEntry>()
                        var adSlot = 0
                        chatThreads.distinctBy { it.id }.forEachIndexed { idx, thread ->
                            list.add(InboxChatEntry.Thread(thread))
                            if (adsConfig.isEnabled && (idx + 1) % interval == 0) {
                                list.add(InboxChatEntry.AdSlot(adSlot++))
                            }
                        }
                        list
                    }
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(vertical = 8.dp, horizontal = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        itemsIndexed(
                            items = chatEntries,
                            key = { idx, entry -> "${idx}_${entry.entryKey}" }
                        ) { _, entry ->
                            when (entry) {
                                is InboxChatEntry.AdSlot -> {
                                    InlineSponsoredAdCard(
                                        adsConfig = adsConfig,
                                        slotIndex = entry.slotIndex,
                                        placementLabel = "Messages Ad"
                                    )
                                }
                                is InboxChatEntry.Thread -> {
                                    val thread = entry.thread
                                    val peerUid = thread.participants.firstOrNull { it != currentUser.uid } ?: ""
                                    val peerName = thread.participantNames[peerUid]?.ifBlank { null } ?: "Creator"
                                    val peerAvatar = thread.participantAvatars[peerUid] ?: ""
                                    val peerUser = allUsers.firstOrNull { it.uid == peerUid }
                                    val isPeerOnline = currentUser.privacySettings.activityStatus &&
                                        peerUser != null &&
                                        peerUser.privacySettings.activityStatus &&
                                        peerUser.lastActiveAt > 0L &&
                                        (currentNowMillis - peerUser.lastActiveAt) < 5 * 60_000L
                                    ChatThreadRow(
                                        peerName = peerName,
                                        peerAvatar = peerAvatar,
                                        isPeerOnline = isPeerOnline,
                                        lastMessage = thread.lastMessage,
                                        lastTimestamp = thread.lastTimestamp,
                                        nowMillis = currentNowMillis,
                                        onClick = {
                                            if (peerUid.isNotBlank()) {
                                                activeChatPeer = Triple(peerUid, peerName, peerAvatar)
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNewChatPicker) {
        val messageableUsers = remember(allUsers) {
            allUsers.filter { !it.privacySettings.directMessagesPrivacy.equals("No One", ignoreCase = true) }
        }
        ModalBottomSheet(
            onDismissRequest = { showNewChatPicker = false },
            containerColor = TikTokDarkSurface,
            contentColor = TikTokWhite
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "New Message",
                    color = TikTokWhite,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Select a creator to message",
                    color = TikTokMutedGray,
                    fontSize = 12.sp
                )
                Spacer(Modifier.height(12.dp))
                if (messageableUsers.isEmpty()) {
                    Text(
                        text = "No creators available to message right now.",
                        color = TikTokMutedGray,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(vertical = 24.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(340.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        itemsIndexed(
                            items = messageableUsers,
                            key = { idx, u -> "dm_pick_${idx}_${u.uid}" }
                        ) { _, u ->
                            val name = u.username.ifBlank { u.displayName.ifBlank { "creator" } }
                            val avatar = u.avatarUrl.ifBlank { u.photoUrl }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(TikTokElevatedSurface)
                                    .clickable {
                                        showNewChatPicker = false
                                        activeChatPeer = Triple(u.uid, name, avatar)
                                    }
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AvatarCircle(avatarUrl = avatar, sizeDp = 42)
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = u.displayName.ifBlank { name },
                                        color = TikTokWhite,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "@$name",
                                        color = TikTokMutedGray,
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = "Message",
                                    color = TikTokCyan,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    activeChatPeer?.let { (peerUid, peerName, peerAvatar) ->
        val chatId = remember(currentUser.uid, peerUid) {
            listOf(currentUser.uid, peerUid).sorted().joinToString("_")
        }
        val messagesFlow = remember(chatId) {
            if (chatId.isNotBlank()) observeMessages(chatId) else flowOf(emptyList())
        }
        val messages by messagesFlow.collectAsStateWithLifecycle(initialValue = emptyList())
        ChatConversationDialog(
            currentUserId = currentUser.uid,
            peerUid = peerUid,
            peerName = peerName,
            peerAvatar = peerAvatar,
            messages = messages,
            onDismiss = { activeChatPeer = null },
            onOpenProfile = {
                activeChatPeer = null
                onOpenUserProfile(peerUid)
            },
            onSend = { text, onDone ->
                onSendDirectMessage(peerUid, text) { result ->
                    result.onFailure { err ->
                        AppSafety.safeToast(context, err.message ?: "Could not send message", Toast.LENGTH_SHORT)
                    }
                    onDone()
                }
            }
        )
    }
}

@Composable
private fun NotificationRow(
    notif: NotificationEvent,
    nowMillis: Long,
    onClick: () -> Unit,
    onAvatarClick: () -> Unit
) {
    val typeIcon = when (notif.type) {
        "like" -> Icons.Default.Favorite
        "comment" -> Icons.Default.Comment
        "follow" -> Icons.Default.PersonAdd
        "repost" -> Icons.Default.Repeat
        else -> Icons.Default.Notifications
    }
    val typeColor = when (notif.type) {
        "like" -> TikTokRed
        "comment" -> TikTokCyan
        "follow" -> Color(0xFF4CAF50)
        "repost" -> Color(0xFFFFD54F)
        else -> TikTokWhite
    }
    val relTime = remember(notif.timestamp, nowMillis) {
        if (notif.timestamp <= 0L) "Just now"
        else try {
            DateUtils.getRelativeTimeSpanString(
                notif.timestamp,
                nowMillis,
                DateUtils.MINUTE_IN_MILLIS
            ).toString()
        } catch (_: Exception) {
            "Recently"
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (!notif.read) AuroraCardSurface else AuroraMidnightSurface)
            .border(0.8.dp, if (!notif.read) AuroraEmerald.copy(alpha = 0.45f) else AuroraBorderSlate, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.clickable(onClick = onAvatarClick)) {
            AvatarCircle(avatarUrl = notif.fromAvatar, sizeDp = 44)
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "@${notif.fromUsername.ifBlank { "creator" }} ${notif.message}",
                color = TikTokWhite,
                fontSize = 13.sp,
                fontWeight = if (!notif.read) FontWeight.Bold else FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = relTime,
                color = TikTokMutedGray,
                fontSize = 11.sp
            )
        }
        Spacer(Modifier.width(10.dp))
        Surface(
            shape = CircleShape,
            color = typeColor.copy(alpha = 0.16f),
            modifier = Modifier.size(34.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = typeIcon,
                    contentDescription = notif.type,
                    tint = typeColor,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun ChatThreadRow(
    peerName: String,
    peerAvatar: String,
    isPeerOnline: Boolean,
    lastMessage: String,
    lastTimestamp: Long,
    nowMillis: Long,
    onClick: () -> Unit
) {
    val relTime = remember(lastTimestamp, nowMillis) {
        if (lastTimestamp <= 0L) "Just now"
        else try {
            DateUtils.getRelativeTimeSpanString(
                lastTimestamp,
                nowMillis,
                DateUtils.MINUTE_IN_MILLIS
            ).toString()
        } catch (_: Exception) {
            "Recently"
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(AuroraCardSurface)
            .border(0.8.dp, AuroraBorderSlate, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(contentAlignment = Alignment.BottomEnd) {
            AvatarCircle(avatarUrl = peerAvatar, sizeDp = 46)
            if (isPeerOnline) {
                Box(
                    modifier = Modifier
                        .size(13.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF25D366))
                        .border(2.dp, TikTokElevatedSurface, CircleShape)
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "@$peerName",
                    color = TikTokWhite,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = relTime,
                    color = TikTokMutedGray,
                    fontSize = 11.sp
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = lastMessage.ifBlank { "Tap to chat" },
                color = TikTokMutedGray,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ChatConversationDialog(
    currentUserId: String,
    peerUid: String,
    peerName: String,
    peerAvatar: String,
    messages: List<DirectMessage>,
    onDismiss: () -> Unit,
    onOpenProfile: () -> Unit,
    onSend: (String, () -> Unit) -> Unit
) {
    var draftText by remember { mutableStateOf("") }
    var isSending by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    LaunchedEffect(isSending) {
        if (isSending) {
            delay(20_000L)
            isSending = false
        }
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            try {
                listState.animateScrollToItem(messages.lastIndex)
            } catch (_: Exception) {}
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
                .imePadding()
        ) {
            // Chat Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(TikTokDarkSurface)
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = TikTokWhite
                    )
                }
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onOpenProfile),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AvatarCircle(avatarUrl = peerAvatar, sizeDp = 36)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "@$peerName",
                        color = TikTokWhite,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            HorizontalDivider(color = TikTokDividerGray)

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (messages.isEmpty()) {
                    item(key = "chat_empty") {
                        Box(
                            modifier = Modifier
                                .fillParentMaxSize()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Say salam or hello to @$peerName!",
                                color = TikTokMutedGray,
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    itemsIndexed(
                        items = messages,
                        key = { idx, msg -> "msg_${idx}_${msg.id}" }
                    ) { _, msg ->
                        val isMe = msg.senderUid == currentUserId
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = if (isMe) Arrangement.End else Arrangement.Start
                        ) {
                            Surface(
                                shape = RoundedCornerShape(
                                    topStart = 14.dp,
                                    topEnd = 14.dp,
                                    bottomStart = if (isMe) 14.dp else 4.dp,
                                    bottomEnd = if (isMe) 4.dp else 14.dp
                                ),
                                color = if (isMe) TikTokRed else TikTokElevatedSurface,
                                modifier = Modifier.widthIn(max = 280.dp)
                            ) {
                                Text(
                                    text = msg.text,
                                    color = TikTokWhite,
                                    fontSize = 14.sp,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = TikTokDividerGray)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(TikTokDarkSurface)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = draftText,
                    onValueChange = { draftText = it },
                    placeholder = { Text("Send a message...", color = TikTokMutedGray, fontSize = 13.sp) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TikTokWhite,
                        unfocusedTextColor = TikTokWhite,
                        focusedBorderColor = TikTokCyan,
                        unfocusedBorderColor = TikTokCardGray
                    ),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_message_input")
                )
                Spacer(Modifier.width(8.dp))
                IconButton(
                    enabled = draftText.isNotBlank() && !isSending,
                    onClick = {
                        val textToSend = draftText.trim()
                        if (textToSend.isNotBlank() && !isSending) {
                            isSending = true
                            draftText = ""
                            onSend(textToSend) {
                                isSending = false
                            }
                        }
                    },
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(if (draftText.isNotBlank()) TikTokRed else TikTokCardGray)
                        .testTag("chat_send_button")
                ) {
                    if (isSending) {
                        CircularProgressIndicator(
                            color = TikTokWhite,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Send message",
                            tint = TikTokWhite,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyInboxState(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(28.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Surface(
                shape = CircleShape,
                color = TikTokElevatedSurface,
                modifier = Modifier.size(68.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = TikTokCyan,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = title,
                color = TikTokWhite,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = subtitle,
                color = TikTokMutedGray,
                fontSize = 13.sp,
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = onAction,
                    colors = ButtonDefaults.buttonColors(containerColor = TikTokRed),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(actionLabel, color = TikTokWhite, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun AvatarCircle(avatarUrl: String, sizeDp: Int) {
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(RoundedCornerShape((sizeDp * 0.32f).dp))
            .background(AuroraCardSurface)
            .border(1.dp, AuroraBorderSlate, RoundedCornerShape((sizeDp * 0.32f).dp)),
        contentAlignment = Alignment.Center
    ) {
        if (avatarUrl.isNotBlank()) {
            AsyncImage(
                model = avatarUrl,
                contentDescription = "User avatar",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = Icons.Default.Person,
                contentDescription = "Default avatar",
                tint = TikTokWhite,
                modifier = Modifier.size((sizeDp * 0.55f).dp)
            )
        }
    }
}
