package com.rafaqat.tok.ui.create

import android.net.Uri
import android.widget.Toast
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Drafts
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rafaqat.tok.data.model.SoundTrack
import com.rafaqat.tok.data.repository.DraftsStore
import com.rafaqat.tok.data.repository.PickerMediaCopyHelper
import com.rafaqat.tok.safety.AppSafety
import com.rafaqat.tok.ui.theme.AuroraBorderSlate
import com.rafaqat.tok.ui.theme.AuroraCardSurface
import com.rafaqat.tok.ui.theme.AuroraEmerald
import com.rafaqat.tok.ui.theme.TikTokBlack
import com.rafaqat.tok.ui.theme.TikTokCyan
import com.rafaqat.tok.ui.theme.TikTokDarkSurface
import com.rafaqat.tok.ui.theme.TikTokElevatedSurface
import com.rafaqat.tok.ui.theme.TikTokMutedGray
import com.rafaqat.tok.ui.theme.TikTokRed
import com.rafaqat.tok.ui.theme.TikTokWhite
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Clean, 100% Real 3-Stage Creation & Posting Workflow:
 * STAGE 1: Simple CameraX Camera (Flip, Timer, Flash, Record) + Gallery Video Upload + Sound Picker
 * STAGE 2: Video Preview (Looping ExoPlayer, Play/Pause, Mute/Unmute, Discard, Next)
 * STAGE 3: Final Posting & Settings Screen (Caption, #Hashtags, @Mention, Cover, Privacy, Drafts, Post)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TikTokCreateStudioScreen(
    currentUserId: String = "",
    defaultPrivacy: String = "Everyone",
    availableSounds: List<SoundTrack> = emptyList(),
    submitResetKey: Int = 0,
    onPostVideoToCloudinary: (
        videoUri: Uri,
        caption: String,
        sound: SoundTrack,
        privacy: String,
        allowComments: Boolean,
        thumbnailUri: Uri?,
        saveToDevice: Boolean
    ) -> Unit,
    onCloseStudio: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var currentStage by remember { mutableIntStateOf(1) }
    var activeVideoUri by remember { mutableStateOf<Uri?>(null) }
    var activeSound by remember {
        mutableStateOf(
            SoundTrack(
                id = "sound_vibza_trending",
                title = "Original Audio - Vibza",
                author = "vibza_official"
            )
        )
    }

    var isFrontCamera by remember { mutableStateOf(true) }
    var isFlashOn by remember { mutableStateOf(false) }
    var timerSeconds by remember { mutableIntStateOf(0) } // 0, 3, or 10
    var activeCountdown by remember { mutableIntStateOf(0) }
    var selectedDurationMode by remember { mutableStateOf("15s") } // "15s", "60s", "3m"
    var isRecording by remember { mutableStateOf(false) }
    var isPreparingMedia by remember { mutableStateOf(false) }
    var recordProgress by remember { mutableFloatStateOf(0f) }
    var showSoundPickerSheet by remember { mutableStateOf(false) }
    var showDraftsSheet by remember { mutableStateOf(false) }
    var coverThumbnailUri by remember { mutableStateOf<Uri?>(null) }
    var draftCaptionOverride by remember { mutableStateOf("") }
    var savedDrafts by remember(currentUserId) {
        mutableStateOf(runCatching { DraftsStore.getDrafts(context, currentUserId) }.getOrDefault(emptyList()))
    }

    LaunchedEffect(isPreparingMedia) {
        if (isPreparingMedia) {
            delay(45_000L)
            isPreparingMedia = false
        }
    }

    val galleryVideoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null && !isPreparingMedia) {
            isPreparingMedia = true
            coroutineScope.launch {
                try {
                    val copied = PickerMediaCopyHelper.copyVideoUriToAppFile(context, uri)
                    copied.onSuccess { localUri ->
                        activeVideoUri = localUri
                        coverThumbnailUri = null
                        draftCaptionOverride = ""
                        currentStage = 2
                    }.onFailure { err ->
                        AppSafety.safeToast(
                            context,
                            err.message ?: "Could not load selected video.",
                            Toast.LENGTH_LONG
                        )
                    }
                } catch (c: CancellationException) {
                    throw c
                } catch (t: Throwable) {
                    AppSafety.safeToast(
                        context,
                        t.message ?: "Could not load selected video.",
                        Toast.LENGTH_LONG
                    )
                } finally {
                    isPreparingMedia = false
                }
            }
        }
    }

    val coverImagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null && !isPreparingMedia) {
            isPreparingMedia = true
            coroutineScope.launch {
                try {
                    val copied = PickerMediaCopyHelper.copyImageUriToAppCache(context, uri, prefix = "studio_cover")
                    copied.onSuccess { localUri ->
                        coverThumbnailUri = localUri
                    }.onFailure { err ->
                        AppSafety.safeToast(
                            context,
                            err.message ?: "Could not load selected cover image.",
                            Toast.LENGTH_SHORT
                        )
                    }
                } catch (c: CancellationException) {
                    throw c
                } catch (t: Throwable) {
                    AppSafety.safeToast(
                        context,
                        t.message ?: "Could not load selected cover image.",
                        Toast.LENGTH_SHORT
                    )
                } finally {
                    isPreparingMedia = false
                }
            }
        }
    }

    LaunchedEffect(activeCountdown) {
        if (activeCountdown > 0) {
            delay(1000L)
            activeCountdown -= 1
            if (activeCountdown == 0) {
                recordProgress = 0f
                isRecording = true
            }
        }
    }

    val maxDurationMillis = remember(selectedDurationMode) {
        when (selectedDurationMode) {
            "60s" -> 60_000L
            "3m" -> 180_000L
            else -> 15_000L
        }
    }

    BackHandler {
        when (currentStage) {
            3 -> currentStage = 2
            2 -> currentStage = 1
            else -> onCloseStudio()
        }
    }

    when (currentStage) {
        1 -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(TikTokBlack)
                    .testTag("stage_1_camera_screen")
            ) {
                CameraXViewfinder(
                    isFrontCamera = isFrontCamera,
                    isFlashOn = isFlashOn,
                    isRecording = isRecording,
                    maxDurationMillis = maxDurationMillis,
                    onRecordingProgress = { progress -> recordProgress = progress },
                    onVideoRecorded = { recordedUri ->
                        isRecording = false
                        recordProgress = 0f
                        activeVideoUri = recordedUri
                        coverThumbnailUri = null
                        draftCaptionOverride = ""
                        currentStage = 2
                    },
                    onRecordingFailed = { reason ->
                        isRecording = false
                        recordProgress = 0f
                        AppSafety.safeToast(context, reason, Toast.LENGTH_SHORT)
                    },
                    modifier = Modifier.fillMaxSize()
                )

                val controlsLocked = isRecording || activeCountdown > 0 || isPreparingMedia

                // Top Bar: Close + Add Sound + Drafts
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
                        onClick = { if (!controlsLocked) onCloseStudio() },
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.5f))
                            .testTag("camera_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = TikTokWhite
                        )
                    }

                    Surface(
                        onClick = { if (!controlsLocked) showSoundPickerSheet = true },
                        shape = RoundedCornerShape(20.dp),
                        color = Color.Black.copy(alpha = 0.6f),
                        border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.35f)),
                        modifier = Modifier.testTag("add_sound_pill_button")
                    ) {
                        Row(
                            modifier = Modifier
                                .padding(horizontal = 14.dp, vertical = 7.dp)
                                .widthIn(max = 180.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.MusicNote,
                                contentDescription = "Select Sound",
                                tint = TikTokCyan,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = activeSound.title,
                                color = TikTokWhite,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (savedDrafts.isNotEmpty()) {
                        Surface(
                            onClick = { if (!controlsLocked) showDraftsSheet = true },
                            shape = RoundedCornerShape(16.dp),
                            color = Color.Black.copy(alpha = 0.6f),
                            border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.35f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Drafts,
                                    contentDescription = "Saved Drafts",
                                    tint = TikTokWhite,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "${savedDrafts.size}",
                                    color = TikTokWhite,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.width(38.dp))
                    }
                }

                // Right-Side Real Camera Controls: Flip, Timer, Flash
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    CameraVerticalToolItem(
                        icon = Icons.Default.Cameraswitch,
                        label = "Flip",
                        isActive = !isFrontCamera,
                        onClick = {
                            if (!controlsLocked) {
                                isFrontCamera = !isFrontCamera
                                if (isFrontCamera) isFlashOn = false
                            }
                        }
                    )
                    CameraVerticalToolItem(
                        icon = Icons.Default.Timer,
                        label = if (timerSeconds == 0) "Timer" else "${timerSeconds}s",
                        isActive = timerSeconds > 0,
                        onClick = {
                            if (!controlsLocked) {
                                timerSeconds = when (timerSeconds) {
                                    0 -> 3
                                    3 -> 10
                                    else -> 0
                                }
                            }
                        }
                    )
                    if (!isFrontCamera) {
                        CameraVerticalToolItem(
                            icon = if (isFlashOn) Icons.Default.FlashOn else Icons.Default.FlashOff,
                            label = "Flash",
                            isActive = isFlashOn,
                            onClick = { if (!controlsLocked) isFlashOn = !isFlashOn }
                        )
                    }
                }

                // Countdown Overlay
                AnimatedVisibility(
                    visible = activeCountdown > 0,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier.align(Alignment.Center)
                ) {
                    Text(
                        text = activeCountdown.toString(),
                        color = TikTokRed,
                        fontSize = 110.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                // Bottom Bar: Duration Tabs + Record Shutter + Gallery Upload
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.88f))
                            )
                        )
                        .padding(bottom = 18.dp, top = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(bottom = 16.dp)
                    ) {
                        listOf("15s", "60s", "3m").forEach { mode ->
                            val isSelected = selectedDurationMode == mode
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clickable {
                                        if (!controlsLocked) selectedDurationMode = mode
                                    }
                                    .testTag("mode_tab_${mode.lowercase()}")
                            ) {
                                Text(
                                    text = mode,
                                    color = if (isSelected) TikTokWhite else TikTokMutedGray,
                                    fontSize = 13.sp,
                                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Box(
                                    modifier = Modifier
                                        .size(5.dp)
                                        .clip(CircleShape)
                                        .background(if (isSelected) TikTokWhite else Color.Transparent)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 36.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Left symmetrical spacer so Record stays centered
                        Spacer(modifier = Modifier.width(48.dp))

                        val innerCorner by animateDpAsState(
                            targetValue = if (isRecording) 10.dp else 36.dp,
                            label = "shutter_corner"
                        )
                        val innerSize by animateDpAsState(
                            targetValue = if (isRecording) 34.dp else 64.dp,
                            label = "shutter_size"
                        )

                        Box(
                            modifier = Modifier
                                .size(84.dp)
                                .clickable {
                                    if (isRecording) {
                                        isRecording = false
                                    } else if (activeCountdown > 0) {
                                        activeCountdown = 0
                                    } else if (timerSeconds > 0) {
                                        activeCountdown = timerSeconds
                                    } else {
                                        recordProgress = 0f
                                        isRecording = true
                                    }
                                }
                                .testTag("camera_record_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(80.dp)
                                    .clip(CircleShape)
                                    .border(4.5.dp, Color.White.copy(alpha = 0.9f), CircleShape)
                            )
                            if (isRecording || recordProgress > 0f) {
                                CircularProgressIndicator(
                                    progress = { recordProgress },
                                    modifier = Modifier.size(82.dp),
                                    color = TikTokRed,
                                    strokeWidth = 5.dp
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(innerSize)
                                    .clip(RoundedCornerShape(innerCorner))
                                    .background(TikTokRed)
                            )
                        }

                        // Bottom-Right: Gallery Video Upload
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clickable {
                                    if (!controlsLocked) {
                                        try {
                                            galleryVideoPickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                            )
                                        } catch (_: Throwable) {
                                            AppSafety.safeToast(context, "Unable to open video gallery on this device.", Toast.LENGTH_SHORT)
                                        }
                                    }
                                }
                                .testTag("camera_gallery_upload_button")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(AuroraCardSurface)
                                    .border(1.2.dp, AuroraEmerald.copy(alpha = 0.7f), RoundedCornerShape(14.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PhotoLibrary,
                                    contentDescription = "Upload from Gallery",
                                    tint = TikTokWhite,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Gallery",
                                color = TikTokWhite,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
        2 -> {
            val videoUri = activeVideoUri ?: Uri.EMPTY
            if (videoUri == Uri.EMPTY) {
                LaunchedEffect(Unit) {
                    currentStage = 1
                    AppSafety.safeToast(context, "Please record or select a video from gallery first.", Toast.LENGTH_SHORT)
                }
            } else {
                TikTokPreviewQuickEditScreen(
                    videoUri = videoUri,
                    selectedSound = activeSound,
                    onBackToCamera = { currentStage = 1 },
                    onProceedToPosting = { currentStage = 3 }
                )
            }
        }
        3 -> {
            val videoUri = activeVideoUri ?: Uri.EMPTY
            if (videoUri == Uri.EMPTY) {
                LaunchedEffect(Unit) {
                    currentStage = 1
                    AppSafety.safeToast(context, "Please record or select a video from gallery first.", Toast.LENGTH_SHORT)
                }
            } else {
                TikTokPostingSettingsScreen(
                    videoUri = videoUri,
                    selectedSound = activeSound,
                    initialHashtag = "",
                    initialCaption = draftCaptionOverride,
                    defaultPrivacy = defaultPrivacy,
                    coverThumbnailUrl = coverThumbnailUri?.toString(),
                    savedDraftsCount = savedDrafts.size,
                    submitResetKey = submitResetKey,
                    onBackToPreview = { currentStage = 2 },
                    onChangeCover = {
                        try {
                            coverImagePickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        } catch (_: Throwable) {
                            AppSafety.safeToast(context, "Unable to open image picker.", Toast.LENGTH_SHORT)
                        }
                    },
                    onSaveDraft = { draft ->
                        savedDrafts = runCatching { DraftsStore.saveDraft(context, currentUserId, draft) }.getOrDefault(savedDrafts)
                        AppSafety.safeToast(context, "Saved to Drafts (${savedDrafts.size})", Toast.LENGTH_SHORT)
                        onCloseStudio()
                    },
                    onOpenSavedDrafts = { showDraftsSheet = true },
                    onPostVideo = { uri, caption, whoCanWatch, allowComments, saveToDevice ->
                        onPostVideoToCloudinary(
                            uri,
                            caption,
                            activeSound,
                            whoCanWatch,
                            allowComments,
                            coverThumbnailUri,
                            saveToDevice
                        )
                    }
                )
            }
        }
    }

    if (showSoundPickerSheet) {
        val defaultOriginal = SoundTrack(
            id = "sound_vibza_original",
            title = "Original Audio - Vibza",
            author = "vibza_official",
            durationLabel = "00:30"
        )
        val mergedSounds = remember(availableSounds) {
            (listOf(defaultOriginal) + availableSounds).distinctBy { it.title.lowercase() }
        }
        ModalBottomSheet(
            onDismissRequest = { showSoundPickerSheet = false },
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
                    text = "Select Sound",
                    color = TikTokWhite,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(10.dp))
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(
                        items = mergedSounds,
                        key = { idx, s -> "sound_${idx}_${s.id}" }
                    ) { _, track ->
                        val isSelected = activeSound.title.equals(track.title, ignoreCase = true)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSelected) TikTokRed.copy(alpha = 0.2f) else TikTokElevatedSurface)
                                .clickable {
                                    activeSound = track
                                    showSoundPickerSheet = false
                                }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.MusicNote,
                                contentDescription = null,
                                tint = if (isSelected) TikTokRed else TikTokCyan,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = track.title,
                                    color = TikTokWhite,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (track.author.isNotBlank()) {
                                    Text(
                                        text = "@${track.author} · ${track.durationLabel}",
                                        color = TikTokMutedGray,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Selected",
                                    tint = TikTokCyan
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showDraftsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showDraftsSheet = false },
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
                    text = "Saved Drafts (${savedDrafts.size})",
                    color = TikTokWhite,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(10.dp))
                if (savedDrafts.isEmpty()) {
                    Text(
                        text = "No drafts saved on this device.",
                        color = TikTokMutedGray,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(vertical = 24.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 360.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        itemsIndexed(
                            items = savedDrafts,
                            key = { idx, d -> "draft_${idx}_${d.id}" }
                        ) { _, draft ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(TikTokElevatedSurface)
                                    .clickable {
                                        val parsedUri = try {
                                            Uri.parse(draft.videoUriString)
                                        } catch (_: Exception) {
                                            null
                                        }
                                        val isReadable = if (parsedUri == null || parsedUri == Uri.EMPTY) {
                                            false
                                        } else if (parsedUri.scheme == "file") {
                                            parsedUri.path?.let { java.io.File(it).exists() } == true
                                        } else {
                                            try {
                                                context.contentResolver.openInputStream(parsedUri)?.use { true } == true
                                            } catch (_: Exception) {
                                                false
                                            }
                                        }
                                        if (!isReadable || parsedUri == null) {
                                            savedDrafts = runCatching { DraftsStore.deleteDraft(context, currentUserId, draft.id) }.getOrDefault(savedDrafts)
                                            AppSafety.safeToast(context, "Draft video file was deleted from device storage.", Toast.LENGTH_SHORT)
                                        } else {
                                            activeVideoUri = parsedUri
                                            draftCaptionOverride = draft.caption
                                            coverThumbnailUri = draft.coverUriString
                                                .takeIf { it.isNotBlank() }
                                                ?.let { runCatching { Uri.parse(it) }.getOrNull() }
                                            if (draft.soundName.isNotBlank()) {
                                                activeSound = SoundTrack(
                                                    id = "draft_sound",
                                                    title = draft.soundName,
                                                    author = ""
                                                )
                                            }
                                            showDraftsSheet = false
                                            currentStage = 3
                                        }
                                    }
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Drafts,
                                    contentDescription = null,
                                    tint = TikTokCyan,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = draft.caption.ifBlank { "Untitled Draft" },
                                        color = TikTokWhite,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = draft.soundName.ifBlank { "Original Sound" },
                                        color = TikTokMutedGray,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        savedDrafts = runCatching { DraftsStore.deleteDraft(context, currentUserId, draft.id) }.getOrDefault(savedDrafts)
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Delete draft",
                                        tint = TikTokRed,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (isPreparingMedia) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.7f))
                .clickable(enabled = false) {},
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator(color = AuroraEmerald)
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Preparing media...",
                    color = TikTokWhite,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun CameraVerticalToolItem(
    icon: ImageVector,
    label: String,
    isActive: Boolean,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable { onClick() }
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(
                    if (isActive) TikTokRed.copy(alpha = 0.85f)
                    else Color.Black.copy(alpha = 0.45f)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = TikTokWhite,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            color = TikTokWhite,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}
