package com.rafaqat.tok.ui.create

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.view.ViewGroup
import android.widget.Toast
import com.rafaqat.tok.safety.AppSafety
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.FallbackStrategy
import androidx.camera.video.FileOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.rafaqat.tok.ui.theme.TikTokBlack
import com.rafaqat.tok.ui.theme.TikTokCyan
import com.rafaqat.tok.ui.theme.TikTokMutedGray
import com.rafaqat.tok.ui.theme.TikTokRed
import com.rafaqat.tok.ui.theme.TikTokWhite
import java.io.File

private const val PERM_PREFS_NAME = "vibza_permissions_prefs"
private const val KEY_CAMERA_REQUESTED_ONCE = "camera_perm_requested_once"
private const val KEY_AUDIO_REQUESTED_ONCE = "audio_perm_requested_once"

internal fun buildAppSettingsIntent(packageName: String, fromActivity: Boolean): Intent {
    return Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.fromParts("package", packageName, null)
    ).apply {
        addCategory(Intent.CATEGORY_DEFAULT)
        if (!fromActivity) {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
}

private fun openAppPermissionSettings(context: Context) {
    val activity = context.findCameraActivity()
    val intent = buildAppSettingsIntent(context.packageName, activity != null)
    if (AppSafety.safeStartActivity(context, intent)) return

    val fallback = Intent(Settings.ACTION_SETTINGS)
    AppSafety.safeStartActivity(
        context,
        fallback,
        failureToast = "Open Phone Settings -> Apps -> Vibza -> Permissions to allow Camera & Mic."
    )
}

private fun Context.findCameraActivity(): Activity? =
    AppSafety.findActivity(this)?.takeIf { AppSafety.isActivityAlive(it) }

/**
 * Clean, real CameraX Viewfinder & MP4 VideoRecorder Composable.
 * Supports front/back camera switching, back-camera flash/torch, ON_RESUME permission re-check,
 * Android Settings redirect when permanently denied, and real MP4 video + audio recording.
 */
@SuppressLint("MissingPermission")
@Composable
fun CameraXViewfinder(
    isFrontCamera: Boolean,
    isFlashOn: Boolean,
    isRecording: Boolean = false,
    maxDurationMillis: Long = 15_000L,
    onRecordingProgress: (Float) -> Unit = {},
    onVideoRecorded: (Uri) -> Unit = {},
    onRecordingFailed: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val permPrefs = remember(context) {
        runCatching {
            context.applicationContext.getSharedPreferences(PERM_PREFS_NAME, Context.MODE_PRIVATE)
        }.getOrNull()
    }

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        )
    }
    var hasAudioPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
        )
    }
    var cameraRequestedOnce by remember {
        mutableStateOf(runCatching { permPrefs?.getBoolean(KEY_CAMERA_REQUESTED_ONCE, false) }.getOrNull() == true)
    }
    var audioRequestedOnce by remember {
        mutableStateOf(runCatching { permPrefs?.getBoolean(KEY_AUDIO_REQUESTED_ONCE, false) }.getOrNull() == true)
    }

    val refreshPermissionStates = remember(context) {
        {
            hasCameraPermission = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
            hasAudioPermission = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
        }
    }

    val activity = remember(context) { context.findCameraActivity() }
    val isCameraPermanentlyDenied = remember(hasCameraPermission, cameraRequestedOnce, activity) {
        !hasCameraPermission &&
            cameraRequestedOnce &&
            (activity != null && !ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.CAMERA))
    }
    val isAudioPermanentlyDenied = remember(hasAudioPermission, audioRequestedOnce, activity) {
        !hasAudioPermission &&
            audioRequestedOnce &&
            (activity != null && !ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.RECORD_AUDIO))
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        runCatching {
            permPrefs?.edit()
                ?.putBoolean(KEY_CAMERA_REQUESTED_ONCE, true)
                ?.putBoolean(KEY_AUDIO_REQUESTED_ONCE, true)
                ?.apply()
        }
        cameraRequestedOnce = true
        audioRequestedOnce = true
        hasCameraPermission = permissions[Manifest.permission.CAMERA] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        hasAudioPermission = permissions[Manifest.permission.RECORD_AUDIO] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
    }

    val audioOnlyLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        runCatching {
            permPrefs?.edit()?.putBoolean(KEY_AUDIO_REQUESTED_ONCE, true)?.apply()
        }
        audioRequestedOnce = true
        hasAudioPermission = granted ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshPermissionStates()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(Unit) {
        refreshPermissionStates()
        if (!hasCameraPermission && !isCameraPermanentlyDenied) {
            try {
                runCatching {
                    permPrefs?.edit()
                        ?.putBoolean(KEY_CAMERA_REQUESTED_ONCE, true)
                        ?.putBoolean(KEY_AUDIO_REQUESTED_ONCE, true)
                        ?.apply()
                }
                cameraRequestedOnce = true
                audioRequestedOnce = true
                permissionLauncher.launch(
                    arrayOf(
                        Manifest.permission.CAMERA,
                        Manifest.permission.RECORD_AUDIO
                    )
                )
            } catch (_: Throwable) {}
        }
    }

    var cameraInstance by remember { mutableStateOf<Camera?>(null) }
    var videoCaptureInstance by remember { mutableStateOf<VideoCapture<Recorder>?>(null) }
    var activeRecording by remember { mutableStateOf<Recording?>(null) }
    var cameraBindingFailed by remember { mutableStateOf(false) }
    var previewViewRef by remember { mutableStateOf<PreviewView?>(null) }
    var isComposed by remember { mutableStateOf(true) }

    DisposableEffect(Unit) {
        isComposed = true
        onDispose {
            isComposed = false
        }
    }

    LaunchedEffect(hasCameraPermission, isFrontCamera, previewViewRef, lifecycleOwner) {
        val pv = previewViewRef ?: return@LaunchedEffect
        if (!hasCameraPermission) {
            cameraInstance = null
            videoCaptureInstance = null
            cameraBindingFailed = false
            return@LaunchedEffect
        }
        cameraBindingFailed = false

        try {
            val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
            cameraProviderFuture.addListener({
                try {
                    if (!isComposed || previewViewRef !== pv) {
                        return@addListener
                    }
                    if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) !=
                        PackageManager.PERMISSION_GRANTED
                    ) {
                        hasCameraPermission = false
                        return@addListener
                    }
                    if (!lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
                        return@addListener
                    }
                    val cameraProvider = cameraProviderFuture.get()
                    if (!isComposed || previewViewRef !== pv) {
                        return@addListener
                    }
                    val targetSelector = if (isFrontCamera) {
                        when {
                            cameraProvider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA) -> CameraSelector.DEFAULT_FRONT_CAMERA
                            cameraProvider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA) -> CameraSelector.DEFAULT_BACK_CAMERA
                            else -> null
                        }
                    } else {
                        when {
                            cameraProvider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA) -> CameraSelector.DEFAULT_BACK_CAMERA
                            cameraProvider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA) -> CameraSelector.DEFAULT_FRONT_CAMERA
                            else -> null
                        }
                    }

                    if (targetSelector == null) {
                        cameraBindingFailed = true
                        return@addListener
                    }

                    val preview = Preview.Builder().build().also {
                        it.setSurfaceProvider(pv.surfaceProvider)
                    }

                    val recorder = Recorder.Builder()
                        .setQualitySelector(
                            QualitySelector.from(
                                Quality.HD,
                                FallbackStrategy.lowerQualityOrHigherThan(Quality.SD)
                            )
                        )
                        .build()
                    val videoCapture = VideoCapture.withOutput(recorder)

                    cameraProvider.unbindAll()
                    val boundCamera = cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        targetSelector,
                        preview,
                        videoCapture
                    )
                    cameraInstance = boundCamera
                    videoCaptureInstance = videoCapture
                    cameraBindingFailed = false
                } catch (_: Throwable) {
                    cameraBindingFailed = true
                }
            }, ContextCompat.getMainExecutor(context))
        } catch (_: Throwable) {
            cameraBindingFailed = true
        }
    }

    LaunchedEffect(isRecording) {
        if (isRecording) {
            if (activeRecording != null) return@LaunchedEffect
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
                hasCameraPermission = false
                onRecordingFailed("Camera permission is required to record.")
                return@LaunchedEffect
            }
            val vc = videoCaptureInstance
            if (vc == null) {
                onRecordingFailed("Camera is not ready yet. You can also upload from gallery.")
                return@LaunchedEffect
            }

            try {
                val outFile = File(context.cacheDir, "camera_capture_${System.currentTimeMillis()}.mp4").apply {
                    runCatching { parentFile?.mkdirs() }
                }
                val outputOptions = FileOutputOptions.Builder(outFile).build()
                var pending = vc.output.prepareRecording(context, outputOptions)
                if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                    PackageManager.PERMISSION_GRANTED
                ) {
                    pending = pending.withAudioEnabled()
                }
                activeRecording = pending.start(ContextCompat.getMainExecutor(context)) { event ->
                    when (event) {
                        is VideoRecordEvent.Status -> {
                            val recordedMs = event.recordingStats.recordedDurationNanos / 1_000_000L
                            val progress = (recordedMs.toFloat() / maxDurationMillis.coerceAtLeast(1000L)).coerceIn(0f, 1f)
                            onRecordingProgress(progress)
                            if (recordedMs >= maxDurationMillis) {
                                try {
                                    activeRecording?.stop()
                                } catch (_: Exception) {}
                            }
                        }
                        is VideoRecordEvent.Finalize -> {
                            activeRecording = null
                            if (!event.hasError() && outFile.exists() && outFile.length() > 0L) {
                                onVideoRecorded(Uri.fromFile(outFile))
                            } else {
                                try {
                                    outFile.delete()
                                } catch (_: Exception) {}
                                onRecordingFailed(event.cause?.localizedMessage ?: "Recording could not be saved.")
                            }
                        }
                    }
                }
            } catch (e: Throwable) {
                activeRecording = null
                onRecordingFailed(e.localizedMessage ?: "Could not start recording.")
            }
        } else {
            try {
                activeRecording?.stop()
            } catch (_: Exception) {}
        }
    }

    DisposableEffect(lifecycleOwner) {
        onDispose {
            try {
                activeRecording?.close()
            } catch (_: Exception) {}
            activeRecording = null
            cameraInstance = null
            videoCaptureInstance = null
            try {
                val providerFuture = ProcessCameraProvider.getInstance(context)
                if (providerFuture.isDone) {
                    providerFuture.get().unbindAll()
                }
            } catch (_: Exception) {}
        }
    }

    LaunchedEffect(isFlashOn, isFrontCamera, cameraInstance) {
        try {
            val cam = cameraInstance ?: return@LaunchedEffect
            if (cam.cameraInfo.hasFlashUnit()) {
                cam.cameraControl.enableTorch(!isFrontCamera && isFlashOn)
            }
        } catch (_: Exception) {}
    }

    Box(modifier = modifier.fillMaxSize().background(TikTokBlack)) {
        if (hasCameraPermission && !cameraBindingFailed) {
            AndroidView(
                factory = { ctx ->
                    PreviewView(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                        scaleType = PreviewView.ScaleType.FILL_CENTER
                    }.also {
                        previewViewRef = it
                    }
                },
                onRelease = { pv ->
                    if (previewViewRef === pv) {
                        previewViewRef = null
                    }
                },
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        if (isFrontCamera) scaleX = -1f
                    }
            )

            if (!hasAudioPermission && !isRecording) {
                Surface(
                    onClick = {
                        if (isAudioPermanentlyDenied) {
                            openAppPermissionSettings(context)
                        } else {
                            try {
                                runCatching { permPrefs?.edit()?.putBoolean(KEY_AUDIO_REQUESTED_ONCE, true)?.apply() }
                                audioRequestedOnce = true
                                audioOnlyLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            } catch (_: Throwable) {
                                openAppPermissionSettings(context)
                            }
                        }
                    },
                    shape = RoundedCornerShape(20.dp),
                    color = Color.Black.copy(alpha = 0.72f),
                    border = BorderStroke(0.8.dp, TikTokCyan.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .padding(top = 60.dp)
                        .testTag("mic_permission_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.MicOff,
                            contentDescription = "Microphone disabled",
                            tint = TikTokCyan,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (isAudioPermanentlyDenied) "Mic muted · Open Settings" else "Mic muted · Tap to allow",
                            color = TikTokWhite,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        } else if (!hasCameraPermission) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.Videocam,
                        contentDescription = "Camera Permission",
                        tint = TikTokRed,
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Camera & Audio Access Needed",
                        color = TikTokWhite,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (isCameraPermanentlyDenied) {
                            "Camera permission is blocked in phone settings. Open App Settings -> Permissions -> Camera & Microphone -> Allow, or use Gallery below."
                        } else {
                            "Allow camera and microphone access to record clips on Vibza, or pick a video from your Gallery below."
                        },
                        color = Color.White.copy(alpha = 0.75f),
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    Button(
                        onClick = {
                            if (isCameraPermanentlyDenied) {
                                openAppPermissionSettings(context)
                            } else {
                                try {
                                    runCatching {
                                        permPrefs?.edit()
                                            ?.putBoolean(KEY_CAMERA_REQUESTED_ONCE, true)
                                            ?.putBoolean(KEY_AUDIO_REQUESTED_ONCE, true)
                                            ?.apply()
                                    }
                                    cameraRequestedOnce = true
                                    audioRequestedOnce = true
                                    permissionLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.CAMERA,
                                            Manifest.permission.RECORD_AUDIO
                                        )
                                    )
                                } catch (_: Throwable) {
                                    openAppPermissionSettings(context)
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = TikTokRed),
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("camera_grant_permission_button")
                    ) {
                        Text(
                            text = if (isCameraPermanentlyDenied) "Open App Settings" else "Grant Permission",
                            color = TikTokWhite,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (!isCameraPermanentlyDenied) {
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = { openAppPermissionSettings(context) },
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("camera_open_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = "Open App Settings",
                                tint = TikTokWhite,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Open App Settings", color = TikTokWhite, fontSize = 13.sp)
                        }
                    }
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.VideocamOff,
                        contentDescription = "Camera unavailable",
                        tint = TikTokMutedGray,
                        modifier = Modifier.size(56.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Camera preview unavailable on this device",
                        color = TikTokWhite,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Use the Gallery button below to pick a video from your device.",
                        color = TikTokMutedGray,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}
