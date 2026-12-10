package com.rafaqat.tok.ui.create

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Drafts
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import coil.compose.AsyncImage
import com.rafaqat.tok.safety.AppSafety
import com.rafaqat.tok.ui.feed.VideoPlayerSupport
import com.rafaqat.tok.data.model.SoundTrack
import com.rafaqat.tok.data.model.VideoDraft
import com.rafaqat.tok.ui.theme.AuroraBorderSlate
import com.rafaqat.tok.ui.theme.AuroraCardSurface
import com.rafaqat.tok.ui.theme.AuroraEmerald
import com.rafaqat.tok.ui.theme.AuroraIvory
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

/**
 * Stage 3: TikTok Final Posting & Settings Screen.
 * Caption, #Hashtags, @Mention, Video cover frame thumbnail, Privacy settings, Allow comments, Post button.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TikTokPostingSettingsScreen(
    videoUri: Uri,
    selectedSound: SoundTrack,
    initialHashtag: String,
    initialCaption: String = "",
    defaultPrivacy: String = "Everyone",
    coverThumbnailUrl: String?,
    savedDraftsCount: Int,
    submitResetKey: Int = 0,
    onBackToPreview: () -> Unit,
    onChangeCover: () -> Unit,
    onSaveDraft: (VideoDraft) -> Unit,
    onOpenSavedDrafts: () -> Unit = {},
    onPostVideo: (
        videoUri: Uri,
        caption: String,
        whoCanWatch: String,
        allowComments: Boolean,
        saveToDevice: Boolean
    ) -> Unit
) {
    var caption by remember(initialCaption, initialHashtag) {
        mutableStateOf(
            when {
                initialCaption.isNotBlank() -> initialCaption
                initialHashtag.isNotBlank() -> "$initialHashtag #vibza"
                else -> ""
            }
        )
    }

    var whoCanWatch by remember(defaultPrivacy) { mutableStateOf(defaultPrivacy.ifBlank { "Everyone" }) }
    var allowComments by remember { mutableStateOf(true) }
    var saveToDevice by remember { mutableStateOf(true) }
    var showPrivacySheet by remember { mutableStateOf(false) }
    var isSubmittingPost by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val showLiveVideoPreview = coverThumbnailUrl.isNullOrBlank() && videoUri != Uri.EMPTY
    val miniPlayer = remember(videoUri, showLiveVideoPreview) {
        if (!showLiveVideoPreview) null
        else VideoPlayerSupport.tryBuildFastExoPlayer(context, repeatOne = true)?.apply {
            volume = 0f
            playWhenReady = true
            try {
                setMediaItem(MediaItem.fromUri(videoUri))
                prepare()
            } catch (_: Throwable) {}
        }
    }

    DisposableEffect(miniPlayer, lifecycleOwner) {
        val player = miniPlayer
        if (player == null) {
            onDispose {}
        } else {
            val observer = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> runCatching { player.pause() }
                    Lifecycle.Event.ON_RESUME -> runCatching { player.play() }
                    else -> Unit
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observer)
                VideoPlayerSupport.releaseSafely(player)
            }
        }
    }

    LaunchedEffect(submitResetKey) {
        if (submitResetKey > 0) {
            isSubmittingPost = false
        }
    }

    LaunchedEffect(isSubmittingPost) {
        if (isSubmittingPost) {
            delay(20_000L)
            isSubmittingPost = false
        }
    }

    val privacyOptions = listOf(
        "Everyone" to "Anyone on Vibza can watch this clip",
        "Followers" to "Only your approved followers can watch",
        "Friends" to "Only mutual friends you follow back can watch",
        "Only Me" to "Only you can see this clip in your private tab"
    )

    BackHandler {
        onBackToPreview()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(TikTokBlack)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .imePadding()
            .testTag("tiktok_posting_settings_screen")
    ) {
        // Top Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBackToPreview) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back to Preview",
                    tint = TikTokWhite
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Publish Clip",
                fontFamily = OutfitFontFamily,
                color = AuroraIvory,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold
            )
        }

        HorizontalDivider(color = TikTokDividerGray)

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top Row: Caption + Quick Pill Buttons + Video Cover Thumbnail
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    OutlinedTextField(
                        value = caption,
                        onValueChange = { caption = it },
                        placeholder = {
                            Text(
                                text = "Describe your video...",
                                color = TikTokMutedGray,
                                fontSize = 14.sp
                            )
                        },
                        minLines = 3,
                        maxLines = 5,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent,
                            focusedContainerColor = TikTokBlack,
                            unfocusedContainerColor = TikTokBlack,
                            focusedTextColor = TikTokWhite,
                            unfocusedTextColor = TikTokWhite
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("post_caption_input")
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            onClick = {
                                caption = (caption.trimEnd() + " #vibza #discover #trending #creator ").trimStart()
                            },
                            shape = RoundedCornerShape(16.dp),
                            color = AuroraCardSurface,
                            border = BorderStroke(0.8.dp, AuroraBorderSlate),
                            modifier = Modifier.testTag("quick_hashtags_pill")
                        ) {
                            Text(
                                text = "#Hashtags",
                                color = TikTokWhite,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }

                        Surface(
                            onClick = {
                                caption = (caption.trimEnd() + " @").trimStart()
                            },
                            shape = RoundedCornerShape(16.dp),
                            color = TikTokElevatedSurface,
                            border = BorderStroke(0.8.dp, TikTokDividerGray),
                            modifier = Modifier.testTag("quick_mention_pill")
                        ) {
                            Text(
                                text = "@Mention",
                                color = TikTokWhite,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                // Right Video Live Preview / Cover Box
                Box(
                    modifier = Modifier
                        .size(width = 96.dp, height = 128.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(TikTokCardGray)
                        .border(1.dp, AuroraBorderSlate, RoundedCornerShape(10.dp))
                        .clickable { onBackToPreview() }
                        .testTag("video_cover_thumbnail_box")
                ) {
                    if (miniPlayer != null && coverThumbnailUrl.isNullOrBlank()) {
                        AndroidView(
                            factory = { ctx ->
                                AppSafety.createSafePlayerView(ctx).apply {
                                    player = miniPlayer
                                }
                            },
                            update = { playerView ->
                                runCatching {
                                    if (playerView.player !== miniPlayer) {
                                        playerView.player = miniPlayer
                                    }
                                }
                            },
                            onRelease = { playerView ->
                                runCatching { playerView.player = null }
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(5.dp)
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.6f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = "Full Preview",
                                tint = TikTokWhite,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    } else {
                        AsyncImage(
                            model = coverThumbnailUrl ?: selectedSound.coverUrl,
                            contentDescription = "Video Cover Frame Thumbnail",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter)
                            .background(Color.Black.copy(alpha = 0.72f))
                            .clickable { onChangeCover() }
                            .padding(vertical = 5.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (coverThumbnailUrl.isNullOrBlank()) "Select cover" else "Change cover",
                            color = TikTokWhite,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            HorizontalDivider(color = TikTokDividerGray)

            // Settings List
            Surface(
                onClick = { showPrivacySheet = true },
                shape = RoundedCornerShape(10.dp),
                color = TikTokElevatedSurface,
                modifier = Modifier.fillMaxWidth().testTag("who_can_watch_row")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            tint = TikTokCyan,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Who can watch this video",
                                color = TikTokWhite,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = whoCanWatch,
                                color = TikTokMutedGray,
                                fontSize = 12.sp
                            )
                        }
                    }

                    Text(
                        text = "Edit >",
                        color = TikTokCyan,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Allow Comments Toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Allow comments",
                    color = TikTokWhite,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Switch(
                    checked = allowComments,
                    onCheckedChange = { allowComments = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = TikTokWhite,
                        checkedTrackColor = TikTokRed,
                        uncheckedThumbColor = TikTokMutedGray,
                        uncheckedTrackColor = TikTokCardGray
                    )
                )
            }

            // Save to Device Toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Save to device",
                    color = TikTokWhite,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Switch(
                    checked = saveToDevice,
                    onCheckedChange = { saveToDevice = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = TikTokWhite,
                        checkedTrackColor = TikTokRed,
                        uncheckedThumbColor = TikTokMutedGray,
                        uncheckedTrackColor = TikTokCardGray
                    )
                )
            }
        }

        HorizontalDivider(color = TikTokDividerGray)

        // Bottom Action Row: Drafts + Post
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(TikTokBlack)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = {
                    onSaveDraft(
                        VideoDraft(
                            id = "draft_${System.currentTimeMillis()}",
                            videoUriString = videoUri.toString(),
                            caption = caption.trim(),
                            category = "General",
                            locationTag = "",
                            soundName = selectedSound.title,
                            filterName = "Normal",
                            coverUriString = coverThumbnailUrl.orEmpty()
                        )
                    )
                },
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, TikTokDividerGray),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = TikTokElevatedSurface,
                    contentColor = TikTokWhite
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
                    .testTag("drafts_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Drafts,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (savedDraftsCount > 0) "Save Draft ($savedDraftsCount)" else "Save Draft",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
            }

            Button(
                onClick = {
                    if (!isSubmittingPost) {
                        isSubmittingPost = true
                        onPostVideo(
                            videoUri,
                            caption,
                            whoCanWatch,
                            allowComments,
                            saveToDevice
                        )
                    }
                },
                enabled = !isSubmittingPost,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AuroraEmerald,
                    contentColor = Color(0xFF042117)
                ),
                modifier = Modifier
                    .weight(1.3f)
                    .height(52.dp)
                    .testTag("post_video_button")
            ) {
                Icon(
                    imageVector = Icons.Default.RadioButtonChecked,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Publish",
                    fontFamily = OutfitFontFamily,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Privacy Sheet
        if (showPrivacySheet) {
            val sheetState = rememberModalBottomSheetState()
            ModalBottomSheet(
                onDismissRequest = { showPrivacySheet = false },
                sheetState = sheetState,
                containerColor = TikTokElevatedSurface
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "Who can watch this video",
                        color = TikTokWhite,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )

                    privacyOptions.forEach { (optionTitle, optionDesc) ->
                        val isSelected = whoCanWatch == optionTitle
                        Surface(
                            onClick = {
                                whoCanWatch = optionTitle
                                showPrivacySheet = false
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) TikTokRed.copy(alpha = 0.2f) else TikTokCardGray,
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) TikTokRed else Color.Transparent
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = optionTitle,
                                    color = TikTokWhite,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = optionDesc,
                                    color = TikTokMutedGray,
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
