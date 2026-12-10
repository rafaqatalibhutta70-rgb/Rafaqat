package com.rafaqat.tok.safety

import android.app.Activity
import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.Toast
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.rafaqat.tok.R
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.io.File

/**
 * Centralized defensive runtime guard and self-healing recovery utility.
 * Ensures corrupted caches, missing Firebase/Play Services initialization, broken OEM views,
 * Activity lifecycle races, or swallowed coroutine cancellations recover automatically instead of crashing.
 */
object AppSafety {
    private const val TAG = "AppSafety"
    private const val PREFS_SELF_HEAL = "vibza_self_heal_prefs"
    private const val KEY_CRASH_COUNT = "recent_crash_count"
    private const val KEY_LAST_CRASH_AT = "last_crash_at_ms"
    private const val CRASH_WINDOW_MS = 90_000L

    @Volatile
    private var appContext: Context? = null

    @Volatile
    private var exceptionHandlerInstalled = false

    @Volatile
    var selfHealedOnThisLaunch: Boolean = false
        private set

    private val mainHandler by lazy { Handler(Looper.getMainLooper()) }

    fun onAppCreate(application: Application) {
        val ctx = application.applicationContext
        appContext = ctx

        // 1. Detect rapid crash loops and automatically purge corrupt caches/temp files before UI boots.
        runCatching {
            val prefs = ctx.getSharedPreferences(PREFS_SELF_HEAL, Context.MODE_PRIVATE)
            val now = System.currentTimeMillis()
            val crashCount = prefs.getInt(KEY_CRASH_COUNT, 0)
            val lastCrashAt = prefs.getLong(KEY_LAST_CRASH_AT, 0L)
            val withinCrashWindow = lastCrashAt > 0L && (now - lastCrashAt) <= CRASH_WINDOW_MS
            if ((crashCount >= 1 && withinCrashWindow) || crashCount >= 2) {
                Log.w(TAG, "Crash loop detected (count=$crashCount). Running automatic self-heal cleanup.")
                performEmergencySelfHeal(ctx)
                selfHealedOnThisLaunch = true
                prefs.edit()
                    .putInt(KEY_CRASH_COUNT, 0)
                    .putLong(KEY_LAST_CRASH_AT, 0L)
                    .apply()
            }
        }

        // 2. Install non-blocking crash tracker so next launch self-heals automatically if an OEM crash happens.
        if (!exceptionHandlerInstalled) {
            exceptionHandlerInstalled = true
            val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
            Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
                runCatching {
                    val prefs = ctx.getSharedPreferences(PREFS_SELF_HEAL, Context.MODE_PRIVATE)
                    val now = System.currentTimeMillis()
                    val lastCrashAt = prefs.getLong(KEY_LAST_CRASH_AT, 0L)
                    val prevCount = if (lastCrashAt > 0L && (now - lastCrashAt) <= CRASH_WINDOW_MS) {
                        prefs.getInt(KEY_CRASH_COUNT, 0)
                    } else {
                        0
                    }
                    prefs.edit()
                        .putInt(KEY_CRASH_COUNT, (prevCount + 1).coerceAtMost(10))
                        .putLong(KEY_LAST_CRASH_AT, now)
                        .commit()
                    Log.e(TAG, "Recorded uncaught exception on thread=${thread.name}", throwable)
                }
                if (previousHandler != null && previousHandler !== Thread.getDefaultUncaughtExceptionHandler()) {
                    previousHandler.uncaughtException(thread, throwable)
                }
            }
        }

        // 3. Proactively bootstrap FirebaseApp so ViewModels/Repositories never hit uninitialized state.
        ensureFirebaseApp(ctx)
    }

    fun markHealthyRun(context: Context? = appContext) {
        val ctx = context?.applicationContext ?: appContext ?: return
        runCatching {
            val prefs = ctx.getSharedPreferences(PREFS_SELF_HEAL, Context.MODE_PRIVATE)
            if (prefs.getInt(KEY_CRASH_COUNT, 0) != 0) {
                prefs.edit()
                    .putInt(KEY_CRASH_COUNT, 0)
                    .putLong(KEY_LAST_CRASH_AT, 0L)
                    .apply()
            }
        }
    }

    fun performEmergencySelfHeal(context: Context) {
        val ctx = context.applicationContext
        runCatching {
            File(ctx.cacheDir, "vibza_video_cache").deleteRecursively()
        }
        runCatching {
            File(ctx.cacheDir, "image_cache").deleteRecursively()
        }
        runCatching {
            ctx.cacheDir.listFiles()?.forEach { child ->
                val name = child.name
                if (child.isFile && (
                        name.startsWith("upload_") ||
                            name.startsWith("cover_") ||
                            name.startsWith("camera_capture_") ||
                            name.startsWith("picked_img")
                        )
                ) {
                    child.delete()
                }
            }
        }
    }

    fun getAppContext(): Context? = appContext

    fun ensureFirebaseApp(context: Context? = appContext): Boolean {
        val ctx = context?.applicationContext ?: appContext ?: return false
        return try {
            if (FirebaseApp.getApps(ctx).isNotEmpty()) {
                true
            } else {
                FirebaseApp.initializeApp(ctx) != null
            }
        } catch (t: Throwable) {
            Log.w(TAG, "FirebaseApp initialization fallback triggered", t)
            false
        }
    }

    fun safeAuth(context: Context? = appContext): FirebaseAuth? {
        ensureFirebaseApp(context)
        return try {
            FirebaseAuth.getInstance()
        } catch (t: Throwable) {
            Log.w(TAG, "FirebaseAuth unavailable", t)
            null
        }
    }

    fun safeFirestore(context: Context? = appContext): FirebaseFirestore? {
        ensureFirebaseApp(context)
        return try {
            FirebaseFirestore.getInstance()
        } catch (t: Throwable) {
            Log.w(TAG, "FirebaseFirestore unavailable", t)
            null
        }
    }

    fun createSafePlayerView(context: Context): PlayerView {
        val inflated = try {
            LayoutInflater.from(context).inflate(R.layout.tiktok_player_view, null, false) as? PlayerView
        } catch (t: Throwable) {
            Log.w(TAG, "PlayerView XML inflation failed, creating fallback PlayerView", t)
            null
        }
        if (inflated != null) return inflated

        return PlayerView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            useController = false
            resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
            keepScreenOn = true
            setBackgroundColor(Color.BLACK)
        }
    }

    tailrec fun findActivity(context: Context?): Activity? {
        return when (context) {
            null -> null
            is Activity -> context
            is ContextWrapper -> findActivity(context.baseContext)
            else -> null
        }
    }

    fun isActivityAlive(context: Context?): Boolean {
        val activity = findActivity(context) ?: return false
        return !activity.isFinishing && !activity.isDestroyed
    }

    fun safeStartActivity(
        context: Context,
        intent: Intent,
        failureToast: String? = null
    ): Boolean {
        return try {
            val activity = findActivity(context)
            if (activity == null || activity.isFinishing || activity.isDestroyed) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                (context.applicationContext ?: context).startActivity(intent)
            } else {
                activity.startActivity(intent)
            }
            true
        } catch (t: Throwable) {
            Log.w(TAG, "safeStartActivity failed for action=${intent.action}", t)
            if (!failureToast.isNullOrBlank()) {
                safeToast(context, failureToast)
            }
            false
        }
    }

    fun safeOpenUrl(
        context: Context,
        rawUrl: String,
        failureToast: String? = "Could not open link on this device."
    ): Boolean {
        val clean = sanitizeUrl(rawUrl) ?: run {
            if (!failureToast.isNullOrBlank()) safeToast(context, failureToast)
            return false
        }
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(clean)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return safeStartActivity(context, intent, failureToast)
    }

    fun sanitizeUrl(rawUrl: String): String? {
        val trimmed = rawUrl.trim()
        if (trimmed.isBlank()) return null
        val normalized = if (
            trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true) ||
            trimmed.startsWith("mailto:", ignoreCase = true) ||
            trimmed.startsWith("market://", ignoreCase = true)
        ) {
            trimmed
        } else {
            "https://$trimmed"
        }
        return runCatching {
            val uri = Uri.parse(normalized)
            if (uri.scheme.isNullOrBlank()) null else normalized
        }.getOrNull()
    }

    fun safeCopyToClipboard(
        context: Context,
        label: String,
        text: String,
        toastMessage: String? = null
    ): Boolean {
        if (text.isBlank()) return false
        return try {
            val appCtx = context.applicationContext ?: context
            val clipboard = appCtx.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                ?: return false
            clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
            if (!toastMessage.isNullOrBlank()) {
                safeToast(appCtx, toastMessage)
            }
            true
        } catch (t: Throwable) {
            Log.w(TAG, "Clipboard copy failed", t)
            false
        }
    }

    fun safeToast(context: Context?, message: String, duration: Int = Toast.LENGTH_SHORT) {
        if (message.isBlank()) return
        val ctx = context?.applicationContext ?: appContext ?: return
        if (Looper.myLooper() == Looper.getMainLooper()) {
            runCatching { Toast.makeText(ctx, message, duration).show() }
        } else {
            mainHandler.post {
                runCatching { Toast.makeText(ctx, message, duration).show() }
            }
        }
    }

    fun rethrowIfCancellation(t: Throwable) {
        if (t is CancellationException) throw t
    }

    fun safeLaunch(
        scope: CoroutineScope,
        onError: ((Throwable) -> Unit)? = null,
        block: suspend CoroutineScope.() -> Unit
    ): Job {
        val handler = CoroutineExceptionHandler { _, throwable ->
            Log.w(TAG, "Recovered uncaught coroutine exception", throwable)
            runCatching { onError?.invoke(throwable) }
        }
        return scope.launch(handler) {
            try {
                block()
            } catch (c: CancellationException) {
                throw c
            } catch (t: Throwable) {
                Log.w(TAG, "Recovered coroutine failure", t)
                runCatching { onError?.invoke(t) }
            }
        }
    }
}
