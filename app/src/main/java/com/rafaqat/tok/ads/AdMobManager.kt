package com.rafaqat.tok.ads

import android.app.Activity
import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdLoader
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.VideoOptions
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdOptions
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.google.android.gms.ads.rewardedinterstitial.RewardedInterstitialAd
import com.google.android.gms.ads.rewardedinterstitial.RewardedInterstitialAdLoadCallback
import com.rafaqat.tok.BuildConfig
import com.rafaqat.tok.config.AdMobConfig
import com.startapp.sdk.ads.nativead.NativeAdDetails
import com.startapp.sdk.ads.nativead.NativeAdPreferences
import com.startapp.sdk.ads.nativead.StartAppNativeAd
import com.startapp.sdk.adsbase.Ad
import com.startapp.sdk.adsbase.StartAppAd
import com.startapp.sdk.adsbase.StartAppSDK
import com.startapp.sdk.adsbase.adlisteners.AdDisplayListener
import com.startapp.sdk.adsbase.adlisteners.AdEventListener
import com.startapp.sdk.adsbase.adlisteners.VideoListener
import java.lang.ref.WeakReference
import java.util.concurrent.atomic.AtomicBoolean

object AdMobManager {
    private const val TAG = "AdMobManager"
    private val mainHandler = Handler(Looper.getMainLooper())
    private val initialized = AtomicBoolean(false)
    private val initScheduled = AtomicBoolean(false)
    @Volatile private var hostActivityRef: WeakReference<Activity>? = null
    private var interstitialAd: InterstitialAd? = null
    private var isInterstitialLoading = false
    private var lastInterstitialShownAt = 0L

    private var rewardedAd: RewardedAd? = null
    private var isRewardedLoading = false
    private var rewardedInterstitialAd: RewardedInterstitialAd? = null
    private var isRewardedInterstitialLoading = false

    @Volatile private var startIoInitialized = false
    private var startIoInterstitial: StartAppAd? = null
    private var isStartIoInterstitialReady = false
    private var isStartIoInterstitialLoading = false

    private var startIoVideoAd: StartAppAd? = null
    private var isStartIoVideoReady = false
    private var isStartIoVideoLoading = false
    private var lastFeedAutoAdShownAt = 0L

    private var startIoRewarded: StartAppAd? = null
    private var isStartIoRewardedReady = false
    private var isStartIoRewardedLoading = false

    @Volatile private var preloadedAdMobNative: NativeAd? = null
    @Volatile private var isAdMobNativeLoading = false
    @Volatile private var preloadedStartIoNative: NativeAdDetails? = null
    @Volatile private var isStartIoNativeLoading = false

    private const val STARTIO_FAIL_COOLDOWN_MS = 20_000L
    private const val STARTIO_MIN_ATTEMPT_INTERVAL_MS = 3_500L
    private const val AD_LOAD_TIMEOUT_MS = 20_000L
    @Volatile private var adMobNativeLoadSeq = 0L
    @Volatile private var startIoNativeLoadSeq = 0L
    @Volatile private var interstitialLoadSeq = 0L
    @Volatile private var rewardedLoadSeq = 0L
    @Volatile private var rewardedInterstitialLoadSeq = 0L
    @Volatile private var startIoVideoLoadSeq = 0L
    @Volatile private var startIoInterstitialLoadSeq = 0L
    @Volatile private var startIoRewardedLoadSeq = 0L

    @Volatile private var lastStartIoVideoFailAt = 0L
    @Volatile private var lastStartIoInterstitialFailAt = 0L
    @Volatile private var lastStartIoRewardedFailAt = 0L
    @Volatile private var lastStartIoNativeFailAt = 0L
    @Volatile private var lastStartIoNativeAttemptAt = 0L
    @Volatile private var lastStartIoBannerFailAt = 0L
    @Volatile private var lastStartIoBannerAttemptAt = 0L
    @Volatile private var lastStartIoMrecFailAt = 0L
    @Volatile private var lastStartIoMrecAttemptAt = 0L
    private val pendingStartIoNativeCallbacks = mutableListOf<(NativeAdDetails?) -> Unit>()

    private fun isCooldownActive(lastFailAt: Long): Boolean {
        return lastFailAt > 0L && (System.currentTimeMillis() - lastFailAt) < STARTIO_FAIL_COOLDOWN_MS
    }

    private fun isAttemptTooRecent(lastAttemptAt: Long): Boolean {
        return lastAttemptAt > 0L && (System.currentTimeMillis() - lastAttemptAt) < STARTIO_MIN_ATTEMPT_INTERVAL_MS
    }

    fun resetStartIoCooldownsForManualRetry() {
        lastStartIoNativeFailAt = 0L
        lastStartIoNativeAttemptAt = 0L
        lastStartIoBannerFailAt = 0L
        lastStartIoBannerAttemptAt = 0L
        lastStartIoMrecFailAt = 0L
        lastStartIoMrecAttemptAt = 0L
        lastStartIoVideoFailAt = 0L
        lastStartIoInterstitialFailAt = 0L
        lastStartIoRewardedFailAt = 0L
        lastFeedAutoAdShownAt = 0L
    }

    fun canRequestStartIoNative(): Boolean {
        return !isRobolectricRuntime() &&
            startIoInitialized &&
            !isCooldownActive(lastStartIoNativeFailAt) &&
            !isAttemptTooRecent(lastStartIoNativeAttemptAt)
    }

    fun recordStartIoNativeFailure() {
        lastStartIoNativeFailAt = System.currentTimeMillis()
    }

    fun canRequestStartIoBanner(): Boolean {
        return !isRobolectricRuntime() &&
            startIoInitialized &&
            !isCooldownActive(lastStartIoBannerFailAt) &&
            !isAttemptTooRecent(lastStartIoBannerAttemptAt)
    }

    @Synchronized
    fun tryAcquireStartIoBannerSlot(): Boolean {
        if (!canRequestStartIoBanner()) return false
        lastStartIoBannerAttemptAt = System.currentTimeMillis()
        return true
    }

    fun recordStartIoBannerSuccess() {
        lastStartIoBannerFailAt = 0L
    }

    fun recordStartIoBannerFailure() {
        lastStartIoBannerFailAt = System.currentTimeMillis()
    }

    fun canRequestStartIoMrec(): Boolean {
        return !isRobolectricRuntime() &&
            startIoInitialized &&
            !isCooldownActive(lastStartIoMrecFailAt) &&
            !isAttemptTooRecent(lastStartIoMrecAttemptAt)
    }

    @Synchronized
    fun tryAcquireStartIoMrecSlot(): Boolean {
        if (!canRequestStartIoMrec()) return false
        lastStartIoMrecAttemptAt = System.currentTimeMillis()
        return true
    }

    fun recordStartIoMrecSuccess() {
        lastStartIoMrecFailAt = 0L
    }

    fun recordStartIoMrecFailure() {
        lastStartIoMrecFailAt = System.currentTimeMillis()
    }

    private fun runOnMainThread(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            runCatching(block).onFailure { Log.w(TAG, "Main thread ad task failed", it) }
        } else {
            mainHandler.post {
                runCatching(block).onFailure { Log.w(TAG, "Posted ad task failed", it) }
            }
        }
    }

    private fun isRobolectricRuntime(): Boolean {
        return Build.FINGERPRINT.equals("robolectric", ignoreCase = true)
    }

    private fun currentValidActivity(): Activity? {
        val act = hostActivityRef?.get() ?: return null
        return if (!act.isFinishing && !act.isDestroyed) act else null
    }

    fun isStartIoReady(): Boolean = startIoInitialized

    fun attachActivity(activity: Activity) {
        if (isRobolectricRuntime() || activity.isFinishing || activity.isDestroyed) return
        hostActivityRef = WeakReference(activity)
        if (!initialized.get()) {
            initialize(activity)
        } else {
            runOnMainThread {
                val appContext = activity.applicationContext
                preloadInterstitial(appContext)
                preloadRewarded(appContext)
                preloadAdMobNative(appContext)
                if (startIoInitialized) {
                    preloadStartIoVideo(activity)
                    preloadStartIoNative(appContext)
                }
            }
        }
    }

    fun detachActivity(activity: Activity) {
        val current = hostActivityRef?.get()
        if (current === activity) {
            hostActivityRef = null
            // Clear StartAppAd instances tied to the destroyed Activity to prevent leaks/BadToken crashes
            startIoVideoAd = null
            isStartIoVideoReady = false
            isStartIoVideoLoading = false
            startIoInterstitial = null
            isStartIoInterstitialReady = false
            isStartIoInterstitialLoading = false
            startIoRewarded = null
            isStartIoRewardedReady = false
            isStartIoRewardedLoading = false
        }
    }

    fun initialize(context: Context) {
        if (isRobolectricRuntime()) return
        if (context is Activity && !context.isFinishing && !context.isDestroyed) {
            hostActivityRef = WeakReference(context)
        }
        if (!initScheduled.compareAndSet(false, true)) return
        val appContext = context.applicationContext

        // Defer SDK initialization briefly until Activity window and first Compose frame settle
        mainHandler.postDelayed({
            if (!initialized.compareAndSet(false, true)) return@postDelayed

            try {
                StartAppSDK.setTestAdsEnabled(BuildConfig.DEBUG)
                StartAppSDK.enableReturnAds(false)
                StartAppSDK.initParams(appContext, AdMobConfig.STARTIO_APP_ID)
                    .setReturnAdsEnabled(false)
                    .setCallback {
                        markStartIoReadyAndPreload(appContext)
                    }
                    .init()
            } catch (t: Throwable) {
                Log.w(TAG, "Start.io initialization skipped", t)
            }

            // Fallback readiness mark in case StartAppInitProvider already initialized SDK and skipped callback
            mainHandler.postDelayed({
                if (!startIoInitialized) {
                    markStartIoReadyAndPreload(appContext)
                }
            }, 1800L)

            try {
                MobileAds.initialize(appContext) {
                    runOnMainThread {
                        preloadInterstitial(appContext)
                        preloadRewarded(appContext)
                        preloadAdMobNative(appContext)
                    }
                }
            } catch (t: Throwable) {
                Log.w(TAG, "MobileAds initialization skipped", t)
            }
        }, 450L)
    }

    private fun markStartIoReadyAndPreload(appContext: Context) {
        if (startIoInitialized) return
        startIoInitialized = true
        runOnMainThread {
            val activeActivity = currentValidActivity()
            if (activeActivity != null) {
                preloadStartIoVideo(activeActivity)
            }
            preloadStartIoNative(appContext)
            mainHandler.postDelayed({
                currentValidActivity()?.let { preloadStartIoInterstitial(it) }
            }, 1200L)
            mainHandler.postDelayed({
                currentValidActivity()?.let { preloadStartIoRewarded(it) }
            }, 2400L)
        }
    }

    fun preloadAdMobNative(context: Context) {
        if (isRobolectricRuntime()) return
        val appContext = context.applicationContext
        runOnMainThread {
            if (preloadedAdMobNative != null || isAdMobNativeLoading) return@runOnMainThread
            isAdMobNativeLoading = true
            val seq = ++adMobNativeLoadSeq
            mainHandler.postDelayed({
                if (isAdMobNativeLoading && adMobNativeLoadSeq == seq) {
                    isAdMobNativeLoading = false
                }
            }, AD_LOAD_TIMEOUT_MS)
            try {
                val videoOptions = VideoOptions.Builder()
                    .setStartMuted(false)
                    .build()
                val nativeOptions = NativeAdOptions.Builder()
                    .setVideoOptions(videoOptions)
                    .build()
                val loader = AdLoader.Builder(appContext, AdMobConfig.NATIVE_ADVANCED_AD_UNIT_ID)
                    .forNativeAd { nativeAd ->
                        isAdMobNativeLoading = false
                        val previous = preloadedAdMobNative
                        preloadedAdMobNative = nativeAd
                        if (previous != null && previous !== nativeAd) {
                            runCatching { previous.destroy() }
                        }
                    }
                    .withNativeAdOptions(nativeOptions)
                    .withAdListener(object : AdListener() {
                        override fun onAdFailedToLoad(error: LoadAdError) {
                            isAdMobNativeLoading = false
                            Log.d(TAG, "Preload AdMob native skipped: ${error.message}")
                        }
                    })
                    .build()
                loader.loadAd(AdRequest.Builder().build())
            } catch (t: Throwable) {
                isAdMobNativeLoading = false
                Log.w(TAG, "Preload AdMob native failed", t)
            }
        }
    }

    fun requestStartIoNative(
        context: Context,
        primaryImageSize: Int = 4,
        onResult: (NativeAdDetails?) -> Unit
    ) {
        if (isRobolectricRuntime() || !startIoInitialized) {
            runOnMainThread { onResult(null) }
            return
        }
        val appContext = context.applicationContext
        val seq = synchronized(this) {
            val cached = preloadedStartIoNative
            if (cached != null) {
                preloadedStartIoNative = null
                runOnMainThread { onResult(cached) }
                return
            }
            if (isStartIoNativeLoading) {
                pendingStartIoNativeCallbacks.add(onResult)
                return
            }
            if (isCooldownActive(lastStartIoNativeFailAt) || isAttemptTooRecent(lastStartIoNativeAttemptAt)) {
                null
            } else {
                isStartIoNativeLoading = true
                lastStartIoNativeAttemptAt = System.currentTimeMillis()
                pendingStartIoNativeCallbacks.add(onResult)
                ++startIoNativeLoadSeq
            }
        }

        if (seq == null) {
            runOnMainThread { onResult(null) }
            return
        }

        mainHandler.postDelayed({
            val timedOutCallbacks = synchronized(this@AdMobManager) {
                if (isStartIoNativeLoading && startIoNativeLoadSeq == seq) {
                    isStartIoNativeLoading = false
                    recordStartIoNativeFailure()
                    pendingStartIoNativeCallbacks.toList().also {
                        pendingStartIoNativeCallbacks.clear()
                    }
                } else {
                    emptyList()
                }
            }
            if (timedOutCallbacks.isNotEmpty()) {
                runOnMainThread { timedOutCallbacks.forEach { cb -> runCatching { cb(null) } } }
            }
        }, AD_LOAD_TIMEOUT_MS)

        runOnMainThread {
            try {
                val nativeAd = StartAppNativeAd(appContext)
                val prefs = NativeAdPreferences().apply {
                    adsNumber = 1
                    isAutoBitmapDownload = true
                    this.primaryImageSize = primaryImageSize
                }
                nativeAd.loadAd(prefs, object : AdEventListener {
                    override fun onReceiveAd(loaded: Ad) {
                        val details = nativeAd.nativeAds?.firstOrNull()
                        val callbacks = synchronized(this@AdMobManager) {
                            if (startIoNativeLoadSeq != seq) return
                            isStartIoNativeLoading = false
                            if (details != null) {
                                lastStartIoNativeFailAt = 0L
                            } else {
                                recordStartIoNativeFailure()
                            }
                            pendingStartIoNativeCallbacks.toList().also {
                                pendingStartIoNativeCallbacks.clear()
                            }
                        }
                        runOnMainThread {
                            if (callbacks.isEmpty()) {
                                preloadedStartIoNative = details
                            } else {
                                callbacks.forEachIndexed { idx, cb ->
                                    runCatching { cb(if (idx == 0) details else null) }
                                }
                            }
                        }
                    }

                    override fun onFailedToReceiveAd(failed: Ad?) {
                        val callbacks = synchronized(this@AdMobManager) {
                            if (startIoNativeLoadSeq != seq) return
                            isStartIoNativeLoading = false
                            recordStartIoNativeFailure()
                            pendingStartIoNativeCallbacks.toList().also {
                                pendingStartIoNativeCallbacks.clear()
                            }
                        }
                        runOnMainThread {
                            callbacks.forEach { cb -> runCatching { cb(null) } }
                        }
                    }
                })
            } catch (t: Throwable) {
                val callbacks = synchronized(this@AdMobManager) {
                    if (startIoNativeLoadSeq != seq) return@synchronized emptyList()
                    isStartIoNativeLoading = false
                    recordStartIoNativeFailure()
                    pendingStartIoNativeCallbacks.toList().also {
                        pendingStartIoNativeCallbacks.clear()
                    }
                }
                Log.w(TAG, "Start.io native load failed", t)
                runOnMainThread {
                    callbacks.forEach { cb -> runCatching { cb(null) } }
                }
            }
        }
    }

    fun preloadStartIoNative(context: Context) {
        if (!canRequestStartIoNative()) return
        val appContext = context.applicationContext
        val seq = synchronized(this) {
            if (preloadedStartIoNative != null || isStartIoNativeLoading || !canRequestStartIoNative()) {
                null
            } else {
                isStartIoNativeLoading = true
                lastStartIoNativeAttemptAt = System.currentTimeMillis()
                ++startIoNativeLoadSeq
            }
        } ?: return

        mainHandler.postDelayed({
            val timedOutCallbacks = synchronized(this@AdMobManager) {
                if (isStartIoNativeLoading && startIoNativeLoadSeq == seq) {
                    isStartIoNativeLoading = false
                    recordStartIoNativeFailure()
                    pendingStartIoNativeCallbacks.toList().also {
                        pendingStartIoNativeCallbacks.clear()
                    }
                } else {
                    emptyList()
                }
            }
            if (timedOutCallbacks.isNotEmpty()) {
                runOnMainThread { timedOutCallbacks.forEach { cb -> runCatching { cb(null) } } }
            }
        }, AD_LOAD_TIMEOUT_MS)

        runOnMainThread {
            try {
                val nativeAd = StartAppNativeAd(appContext)
                val prefs = NativeAdPreferences().apply {
                    adsNumber = 1
                    isAutoBitmapDownload = true
                    primaryImageSize = 4
                }
                nativeAd.loadAd(prefs, object : AdEventListener {
                    override fun onReceiveAd(loaded: Ad) {
                        val details = nativeAd.nativeAds?.firstOrNull()
                        val callbacks = synchronized(this@AdMobManager) {
                            if (startIoNativeLoadSeq != seq) return
                            isStartIoNativeLoading = false
                            if (details != null) {
                                lastStartIoNativeFailAt = 0L
                            } else {
                                recordStartIoNativeFailure()
                            }
                            pendingStartIoNativeCallbacks.toList().also {
                                pendingStartIoNativeCallbacks.clear()
                            }
                        }
                        runOnMainThread {
                            if (callbacks.isEmpty()) {
                                preloadedStartIoNative = details
                            } else {
                                callbacks.forEachIndexed { idx, cb ->
                                    runCatching { cb(if (idx == 0) details else null) }
                                }
                            }
                        }
                    }

                    override fun onFailedToReceiveAd(failed: Ad?) {
                        val callbacks = synchronized(this@AdMobManager) {
                            if (startIoNativeLoadSeq != seq) return
                            isStartIoNativeLoading = false
                            recordStartIoNativeFailure()
                            pendingStartIoNativeCallbacks.toList().also {
                                pendingStartIoNativeCallbacks.clear()
                            }
                        }
                        runOnMainThread {
                            callbacks.forEach { cb -> runCatching { cb(null) } }
                        }
                    }
                })
            } catch (t: Throwable) {
                val callbacks = synchronized(this@AdMobManager) {
                    if (startIoNativeLoadSeq != seq) return@synchronized emptyList()
                    isStartIoNativeLoading = false
                    recordStartIoNativeFailure()
                    pendingStartIoNativeCallbacks.toList().also {
                        pendingStartIoNativeCallbacks.clear()
                    }
                }
                Log.w(TAG, "Preload Start.io native failed", t)
                runOnMainThread {
                    callbacks.forEach { cb -> runCatching { cb(null) } }
                }
            }
        }
    }

    @Synchronized
    fun consumePreloadedAdMobNative(context: Context): NativeAd? {
        val ready = preloadedAdMobNative
        if (ready != null) {
            preloadedAdMobNative = null
        }
        val appContext = context.applicationContext
        mainHandler.post { preloadAdMobNative(appContext) }
        return ready
    }

    @Synchronized
    fun consumePreloadedStartIoNative(context: Context): NativeAdDetails? {
        val ready = preloadedStartIoNative
        if (ready != null) {
            preloadedStartIoNative = null
            val appContext = context.applicationContext
            mainHandler.post { preloadStartIoNative(appContext) }
        }
        return ready
    }

    fun preloadStartIoVideo(context: Context? = null) {
        if (isRobolectricRuntime() || !startIoInitialized || isCooldownActive(lastStartIoVideoFailAt)) return
        runOnMainThread {
            val activity = (context as? Activity)?.takeIf { !it.isFinishing && !it.isDestroyed }
                ?: currentValidActivity()
                ?: return@runOnMainThread
            if (isStartIoVideoReady || isStartIoVideoLoading || isCooldownActive(lastStartIoVideoFailAt)) return@runOnMainThread
            isStartIoVideoLoading = true
            val seq = ++startIoVideoLoadSeq
            mainHandler.postDelayed({
                if (isStartIoVideoLoading && startIoVideoLoadSeq == seq) {
                    isStartIoVideoLoading = false
                }
            }, AD_LOAD_TIMEOUT_MS)
            try {
                val ad = StartAppAd(activity)
                startIoVideoAd = ad
                ad.loadAd(StartAppAd.AdMode.VIDEO, object : AdEventListener {
                    override fun onReceiveAd(loadedAd: Ad) {
                        runOnMainThread {
                            if (startIoVideoLoadSeq != seq) return@runOnMainThread
                            isStartIoVideoLoading = false
                            isStartIoVideoReady = true
                            lastStartIoVideoFailAt = 0L
                        }
                    }

                    override fun onFailedToReceiveAd(failedAd: Ad?) {
                        runOnMainThread {
                            if (startIoVideoLoadSeq != seq) return@runOnMainThread
                            isStartIoVideoLoading = false
                            isStartIoVideoReady = false
                            lastStartIoVideoFailAt = System.currentTimeMillis()
                        }
                    }
                })
            } catch (t: Throwable) {
                isStartIoVideoLoading = false
                isStartIoVideoReady = false
                lastStartIoVideoFailAt = System.currentTimeMillis()
                Log.w(TAG, "Start.io video preload failed", t)
            }
        }
    }

    fun preloadStartIoInterstitial(context: Context? = null) {
        if (isRobolectricRuntime() || !startIoInitialized || isCooldownActive(lastStartIoInterstitialFailAt)) return
        runOnMainThread {
            val activity = (context as? Activity)?.takeIf { !it.isFinishing && !it.isDestroyed }
                ?: currentValidActivity()
                ?: return@runOnMainThread
            if (isStartIoInterstitialReady || isStartIoInterstitialLoading || isCooldownActive(lastStartIoInterstitialFailAt)) return@runOnMainThread
            isStartIoInterstitialLoading = true
            val seq = ++startIoInterstitialLoadSeq
            mainHandler.postDelayed({
                if (isStartIoInterstitialLoading && startIoInterstitialLoadSeq == seq) {
                    isStartIoInterstitialLoading = false
                }
            }, AD_LOAD_TIMEOUT_MS)
            try {
                val ad = StartAppAd(activity)
                startIoInterstitial = ad
                ad.loadAd(StartAppAd.AdMode.AUTOMATIC, object : AdEventListener {
                    override fun onReceiveAd(loadedAd: Ad) {
                        runOnMainThread {
                            if (startIoInterstitialLoadSeq != seq) return@runOnMainThread
                            isStartIoInterstitialLoading = false
                            isStartIoInterstitialReady = true
                            lastStartIoInterstitialFailAt = 0L
                        }
                    }

                    override fun onFailedToReceiveAd(failedAd: Ad?) {
                        runOnMainThread {
                            if (startIoInterstitialLoadSeq != seq) return@runOnMainThread
                            isStartIoInterstitialLoading = false
                            isStartIoInterstitialReady = false
                            lastStartIoInterstitialFailAt = System.currentTimeMillis()
                        }
                    }
                })
            } catch (t: Throwable) {
                isStartIoInterstitialLoading = false
                isStartIoInterstitialReady = false
                lastStartIoInterstitialFailAt = System.currentTimeMillis()
                Log.w(TAG, "Start.io interstitial preload failed", t)
            }
        }
    }

    fun preloadStartIoRewarded(context: Context? = null) {
        if (isRobolectricRuntime() || !startIoInitialized || isCooldownActive(lastStartIoRewardedFailAt)) return
        runOnMainThread {
            val activity = (context as? Activity)?.takeIf { !it.isFinishing && !it.isDestroyed }
                ?: currentValidActivity()
                ?: return@runOnMainThread
            if (isStartIoRewardedReady || isStartIoRewardedLoading || isCooldownActive(lastStartIoRewardedFailAt)) return@runOnMainThread
            isStartIoRewardedLoading = true
            val seq = ++startIoRewardedLoadSeq
            mainHandler.postDelayed({
                if (isStartIoRewardedLoading && startIoRewardedLoadSeq == seq) {
                    isStartIoRewardedLoading = false
                }
            }, AD_LOAD_TIMEOUT_MS)
            try {
                val ad = StartAppAd(activity)
                startIoRewarded = ad
                ad.loadAd(StartAppAd.AdMode.REWARDED_VIDEO, object : AdEventListener {
                    override fun onReceiveAd(loadedAd: Ad) {
                        runOnMainThread {
                            if (startIoRewardedLoadSeq != seq) return@runOnMainThread
                            isStartIoRewardedLoading = false
                            isStartIoRewardedReady = true
                            lastStartIoRewardedFailAt = 0L
                        }
                    }

                    override fun onFailedToReceiveAd(failedAd: Ad?) {
                        runOnMainThread {
                            if (startIoRewardedLoadSeq != seq) return@runOnMainThread
                            isStartIoRewardedLoading = false
                            isStartIoRewardedReady = false
                            lastStartIoRewardedFailAt = System.currentTimeMillis()
                        }
                    }
                })
            } catch (t: Throwable) {
                isStartIoRewardedLoading = false
                isStartIoRewardedReady = false
                lastStartIoRewardedFailAt = System.currentTimeMillis()
                Log.w(TAG, "Start.io rewarded preload failed", t)
            }
        }
    }

    fun preloadInterstitial(context: Context) {
        if (isRobolectricRuntime()) return
        val appContext = context.applicationContext
        runOnMainThread {
            if (startIoInitialized && !isCooldownActive(lastStartIoInterstitialFailAt)) {
                preloadStartIoInterstitial(context)
            }
            if (interstitialAd != null || isInterstitialLoading) return@runOnMainThread
            isInterstitialLoading = true
            val seq = ++interstitialLoadSeq
            mainHandler.postDelayed({
                if (isInterstitialLoading && interstitialLoadSeq == seq) {
                    isInterstitialLoading = false
                }
            }, AD_LOAD_TIMEOUT_MS)
            try {
                InterstitialAd.load(
                    appContext,
                    AdMobConfig.INTERSTITIAL_AD_UNIT_ID,
                    AdRequest.Builder().build(),
                    object : InterstitialAdLoadCallback() {
                        override fun onAdLoaded(ad: InterstitialAd) {
                            isInterstitialLoading = false
                            interstitialAd = ad
                        }

                        override fun onAdFailedToLoad(error: LoadAdError) {
                            isInterstitialLoading = false
                            interstitialAd = null
                            Log.d(TAG, "AdMob interstitial load skipped: ${error.message}")
                        }
                    }
                )
            } catch (t: Throwable) {
                isInterstitialLoading = false
                Log.w(TAG, "Interstitial request failed", t)
            }
        }
    }

    fun showInterstitialIfReady(
        activity: Activity?,
        minCooldownMillis: Long = 120_000L
    ): Boolean {
        if (activity == null || activity.isFinishing || activity.isDestroyed || isRobolectricRuntime()) {
            return false
        }
        val now = System.currentTimeMillis()
        if (now - lastInterstitialShownAt < minCooldownMillis) {
            return false
        }

        // 1. Prefer AdMob Interstitial when available
        val adMobAd = interstitialAd
        if (adMobAd != null) {
            interstitialAd = null
            lastInterstitialShownAt = now
            adMobAd.fullScreenContentCallback = object : FullScreenContentCallback() {
                override fun onAdDismissedFullScreenContent() {
                    preloadInterstitial(activity.applicationContext)
                }

                override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                    preloadInterstitial(activity.applicationContext)
                }
            }
            return try {
                adMobAd.show(activity)
                true
            } catch (t: Throwable) {
                Log.w(TAG, "Could not show AdMob interstitial", t)
                false
            }
        }

        // 2. Fallback to Start.io Interstitial (works on direct & alternative store APKs)
        val startIoAd = startIoInterstitial
        if (startIoAd != null && isStartIoInterstitialReady) {
            isStartIoInterstitialReady = false
            startIoInterstitial = null
            lastInterstitialShownAt = now
            return try {
                val shown = startIoAd.showAd(object : AdDisplayListener {
                    override fun adHidden(ad: Ad) {
                        preloadStartIoInterstitial(currentValidActivity())
                    }

                    override fun adDisplayed(ad: Ad) {}
                    override fun adClicked(ad: Ad) {}
                    override fun adNotDisplayed(ad: Ad) {
                        preloadStartIoInterstitial(currentValidActivity())
                    }
                })
                if (!shown) preloadStartIoInterstitial(currentValidActivity())
                shown
            } catch (t: Throwable) {
                Log.w(TAG, "Could not show Start.io interstitial", t)
                preloadStartIoInterstitial(currentValidActivity())
                false
            }
        }

        preloadInterstitial(activity)
        return false
    }

    /**
     * Auto-plays a preloaded full-screen video/interstitial ad when swiped into a feed ad slot
     * (matching TikTok auto-playing feed ads, zero "Watch Video Ad" prompt buttons).
     * Returns true if a live ad started displaying; [onAdClosed] is invoked once the user exits it.
     */
    fun showFeedAutoAdIfReady(
        activity: Activity?,
        minCooldownMillis: Long = 25_000L,
        onAdClosed: () -> Unit
    ): Boolean {
        if (activity == null || activity.isFinishing || activity.isDestroyed || isRobolectricRuntime()) {
            return false
        }
        val now = System.currentTimeMillis()
        if (now - lastFeedAutoAdShownAt < minCooldownMillis) {
            return false
        }
        val appContext = activity.applicationContext

        // 1. Preloaded AdMob Interstitial (plays video/rich interstitial automatically)
        val readyAdMobInterstitial = interstitialAd
        if (readyAdMobInterstitial != null) {
            interstitialAd = null
            lastFeedAutoAdShownAt = now
            readyAdMobInterstitial.fullScreenContentCallback = object : FullScreenContentCallback() {
                override fun onAdDismissedFullScreenContent() {
                    runOnMainThread {
                        preloadInterstitial(currentValidActivity() ?: appContext)
                        onAdClosed()
                    }
                }

                override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                    runOnMainThread {
                        preloadInterstitial(currentValidActivity() ?: appContext)
                        onAdClosed()
                    }
                }
            }
            return try {
                readyAdMobInterstitial.show(activity)
                true
            } catch (t: Throwable) {
                Log.w(TAG, "Feed auto AdMob interstitial failed", t)
                preloadInterstitial(currentValidActivity() ?: appContext)
                false
            }
        }

        // 2. Preloaded Start.io Video Ad (AdMode.VIDEO auto-plays automatically)
        val readyStartIoVideo = startIoVideoAd
        if (readyStartIoVideo != null && isStartIoVideoReady) {
            isStartIoVideoReady = false
            startIoVideoAd = null
            lastFeedAutoAdShownAt = now
            return try {
                val shown = readyStartIoVideo.showAd(object : AdDisplayListener {
                    override fun adHidden(ad: Ad) {
                        runOnMainThread {
                            preloadStartIoVideo(currentValidActivity())
                            onAdClosed()
                        }
                    }

                    override fun adDisplayed(ad: Ad) {}
                    override fun adClicked(ad: Ad) {}
                    override fun adNotDisplayed(ad: Ad) {
                        runOnMainThread {
                            preloadStartIoVideo(currentValidActivity())
                            onAdClosed()
                        }
                    }
                })
                if (!shown) preloadStartIoVideo(currentValidActivity())
                shown
            } catch (t: Throwable) {
                Log.w(TAG, "Feed auto Start.io video failed", t)
                preloadStartIoVideo(currentValidActivity())
                false
            }
        }

        // 3. Preloaded Start.io Automatic Interstitial
        val readyStartIoAuto = startIoInterstitial
        if (readyStartIoAuto != null && isStartIoInterstitialReady) {
            isStartIoInterstitialReady = false
            startIoInterstitial = null
            lastFeedAutoAdShownAt = now
            return try {
                val shown = readyStartIoAuto.showAd(object : AdDisplayListener {
                    override fun adHidden(ad: Ad) {
                        runOnMainThread {
                            preloadStartIoInterstitial(currentValidActivity())
                            onAdClosed()
                        }
                    }

                    override fun adDisplayed(ad: Ad) {}
                    override fun adClicked(ad: Ad) {}
                    override fun adNotDisplayed(ad: Ad) {
                        runOnMainThread {
                            preloadStartIoInterstitial(currentValidActivity())
                            onAdClosed()
                        }
                    }
                })
                if (!shown) preloadStartIoInterstitial(currentValidActivity())
                shown
            } catch (t: Throwable) {
                Log.w(TAG, "Feed auto Start.io interstitial failed", t)
                preloadStartIoInterstitial(currentValidActivity())
                false
            }
        }

        // 4. Preloaded AdMob Rewarded Interstitial
        val readyRewardedInterstitial = rewardedInterstitialAd
        if (readyRewardedInterstitial != null) {
            rewardedInterstitialAd = null
            lastFeedAutoAdShownAt = now
            readyRewardedInterstitial.fullScreenContentCallback = object : FullScreenContentCallback() {
                override fun onAdDismissedFullScreenContent() {
                    runOnMainThread {
                        preloadRewarded(currentValidActivity() ?: appContext)
                        onAdClosed()
                    }
                }

                override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                    runOnMainThread {
                        preloadRewarded(currentValidActivity() ?: appContext)
                        onAdClosed()
                    }
                }
            }
            return try {
                readyRewardedInterstitial.show(activity) {}
                true
            } catch (t: Throwable) {
                Log.w(TAG, "Feed auto AdMob rewarded interstitial failed", t)
                preloadRewarded(currentValidActivity() ?: appContext)
                false
            }
        }

        // Warm up all pools for the next swipe
        preloadInterstitial(activity)
        preloadStartIoVideo(activity)
        preloadRewarded(activity)
        preloadAdMobNative(appContext)
        preloadStartIoNative(appContext)
        return false
    }

    /**
     * Tries preloaded full-screen feed ads first; if none are cached, races a quick on-demand
     * AdMob Interstitial + Start.io Video load so the feed ad slot does not silently skip when
     * networks simply took a moment to warm up.
     */
    fun loadAndShowFeedAutoAd(
        activity: Activity?,
        minCooldownMillis: Long = 25_000L,
        timeoutMillis: Long = 4_000L,
        onStarted: () -> Unit = {},
        onFinished: (shown: Boolean) -> Unit
    ) {
        if (activity == null || activity.isFinishing || activity.isDestroyed || isRobolectricRuntime()) {
            onFinished(false)
            return
        }
        val now = System.currentTimeMillis()
        if (now - lastFeedAutoAdShownAt < minCooldownMillis) {
            onFinished(false)
            return
        }

        if (showFeedAutoAdIfReady(activity, minCooldownMillis = minCooldownMillis) { onFinished(true) }) {
            onStarted()
            return
        }

        val appContext = activity.applicationContext
        val settled = AtomicBoolean(false)
        val failuresCount = java.util.concurrent.atomic.AtomicInteger(0)
        val totalAttempts = if (startIoInitialized) 2 else 1

        fun failIfAllDone() {
            if (failuresCount.incrementAndGet() >= totalAttempts && settled.compareAndSet(false, true)) {
                runOnMainThread {
                    preloadInterstitial(currentValidActivity() ?: appContext)
                    preloadStartIoVideo(currentValidActivity())
                    preloadAdMobNative(appContext)
                    preloadStartIoNative(appContext)
                    onFinished(false)
                }
            }
        }

        mainHandler.postDelayed({
            if (settled.compareAndSet(false, true)) {
                runOnMainThread {
                    preloadInterstitial(currentValidActivity() ?: appContext)
                    preloadStartIoVideo(currentValidActivity())
                    onFinished(false)
                }
            }
        }, timeoutMillis)

        // 1. On-demand AdMob Interstitial
        try {
            InterstitialAd.load(
                appContext,
                AdMobConfig.INTERSTITIAL_AD_UNIT_ID,
                AdRequest.Builder().build(),
                object : InterstitialAdLoadCallback() {
                    override fun onAdLoaded(ad: InterstitialAd) {
                        if (!settled.compareAndSet(false, true)) {
                            if (interstitialAd == null) interstitialAd = ad
                            return
                        }
                        runOnMainThread {
                            if (activity.isFinishing || activity.isDestroyed) {
                                if (interstitialAd == null) interstitialAd = ad
                                onFinished(false)
                                return@runOnMainThread
                            }
                            lastFeedAutoAdShownAt = System.currentTimeMillis()
                            onStarted()
                            ad.fullScreenContentCallback = object : FullScreenContentCallback() {
                                override fun onAdDismissedFullScreenContent() {
                                    runOnMainThread {
                                        preloadInterstitial(currentValidActivity() ?: appContext)
                                        onFinished(true)
                                    }
                                }

                                override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                                    runOnMainThread {
                                        preloadInterstitial(currentValidActivity() ?: appContext)
                                        onFinished(false)
                                    }
                                }
                            }
                            runCatching { ad.show(activity) }.onFailure {
                                onFinished(false)
                            }
                        }
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        Log.d(TAG, "On-demand feed AdMob interstitial skipped: ${error.message}")
                        failIfAllDone()
                    }
                }
            )
        } catch (_: Throwable) {
            failIfAllDone()
        }

        // 2. On-demand Start.io Video
        if (startIoInitialized) {
            try {
                val onDemandStartIo = StartAppAd(activity)
                onDemandStartIo.loadAd(StartAppAd.AdMode.VIDEO, object : AdEventListener {
                    override fun onReceiveAd(loadedAd: Ad) {
                        if (!settled.compareAndSet(false, true)) {
                            if (startIoVideoAd == null) {
                                startIoVideoAd = onDemandStartIo
                                isStartIoVideoReady = true
                            }
                            return
                        }
                        runOnMainThread {
                            if (activity.isFinishing || activity.isDestroyed) {
                                onFinished(false)
                                return@runOnMainThread
                            }
                            lastFeedAutoAdShownAt = System.currentTimeMillis()
                            lastStartIoVideoFailAt = 0L
                            onStarted()
                            val shown = runCatching {
                                onDemandStartIo.showAd(object : AdDisplayListener {
                                    override fun adHidden(ad: Ad) {
                                        runOnMainThread {
                                            preloadStartIoVideo(currentValidActivity())
                                            onFinished(true)
                                        }
                                    }

                                    override fun adDisplayed(ad: Ad) {}
                                    override fun adClicked(ad: Ad) {}
                                    override fun adNotDisplayed(ad: Ad) {
                                        runOnMainThread {
                                            preloadStartIoVideo(currentValidActivity())
                                            onFinished(false)
                                        }
                                    }
                                })
                            }.getOrDefault(false)
                            if (!shown) {
                                onFinished(false)
                            }
                        }
                    }

                    override fun onFailedToReceiveAd(failedAd: Ad?) {
                        lastStartIoVideoFailAt = System.currentTimeMillis()
                        failIfAllDone()
                    }
                })
            } catch (_: Throwable) {
                failIfAllDone()
            }
        }
    }

    fun preloadRewarded(context: Context) {
        if (isRobolectricRuntime()) return
        val appContext = context.applicationContext
        runOnMainThread {
            if (startIoInitialized && !isCooldownActive(lastStartIoRewardedFailAt)) {
                preloadStartIoRewarded(context)
            }
            if (rewardedAd == null && !isRewardedLoading) {
                isRewardedLoading = true
                val rSeq = ++rewardedLoadSeq
                mainHandler.postDelayed({
                    if (isRewardedLoading && rewardedLoadSeq == rSeq) {
                        isRewardedLoading = false
                    }
                }, AD_LOAD_TIMEOUT_MS)
                try {
                    RewardedAd.load(
                        appContext,
                        AdMobConfig.REWARDED_AD_UNIT_ID,
                        AdRequest.Builder().build(),
                        object : RewardedAdLoadCallback() {
                            override fun onAdLoaded(ad: RewardedAd) {
                                isRewardedLoading = false
                                rewardedAd = ad
                            }

                            override fun onAdFailedToLoad(error: LoadAdError) {
                                isRewardedLoading = false
                                rewardedAd = null
                                Log.d(TAG, "AdMob rewarded load skipped: ${error.message}")
                            }
                        }
                    )
                } catch (t: Throwable) {
                    isRewardedLoading = false
                    Log.w(TAG, "Rewarded request failed", t)
                }
            }
            if (rewardedInterstitialAd == null && !isRewardedInterstitialLoading) {
                isRewardedInterstitialLoading = true
                val riSeq = ++rewardedInterstitialLoadSeq
                mainHandler.postDelayed({
                    if (isRewardedInterstitialLoading && rewardedInterstitialLoadSeq == riSeq) {
                        isRewardedInterstitialLoading = false
                    }
                }, AD_LOAD_TIMEOUT_MS)
                try {
                    RewardedInterstitialAd.load(
                        appContext,
                        AdMobConfig.REWARDED_INTERSTITIAL_AD_UNIT_ID,
                        AdRequest.Builder().build(),
                        object : RewardedInterstitialAdLoadCallback() {
                            override fun onAdLoaded(ad: RewardedInterstitialAd) {
                                isRewardedInterstitialLoading = false
                                rewardedInterstitialAd = ad
                            }

                            override fun onAdFailedToLoad(error: LoadAdError) {
                                isRewardedInterstitialLoading = false
                                rewardedInterstitialAd = null
                                Log.d(TAG, "AdMob rewarded interstitial load skipped: ${error.message}")
                            }
                        }
                    )
                } catch (t: Throwable) {
                    isRewardedInterstitialLoading = false
                    Log.w(TAG, "Rewarded interstitial request failed", t)
                }
            }
        }
    }

    fun showRewardedAd(
        activity: Activity?,
        onRewardEarned: () -> Unit,
        onUnavailable: (String) -> Unit
    ) {
        if (activity == null || activity.isFinishing || activity.isDestroyed || isRobolectricRuntime()) {
            onUnavailable("Rewarded ads are unavailable right now.")
            return
        }
        val appContext = activity.applicationContext

        // 1. Preloaded AdMob Rewarded
        val readyRewarded = rewardedAd
        if (readyRewarded != null) {
            rewardedAd = null
            readyRewarded.fullScreenContentCallback = object : FullScreenContentCallback() {
                override fun onAdDismissedFullScreenContent() {
                    preloadRewarded(currentValidActivity() ?: appContext)
                }

                override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                    preloadRewarded(currentValidActivity() ?: appContext)
                    showStartIoRewardedOrLoad(activity, onRewardEarned, onUnavailable)
                }
            }
            try {
                readyRewarded.show(activity) {
                    onRewardEarned()
                }
                return
            } catch (t: Throwable) {
                Log.w(TAG, "AdMob rewarded show failed", t)
            }
        }

        // 2. Preloaded AdMob Rewarded Interstitial
        val readyRewardedInterstitial = rewardedInterstitialAd
        if (readyRewardedInterstitial != null) {
            rewardedInterstitialAd = null
            readyRewardedInterstitial.fullScreenContentCallback = object : FullScreenContentCallback() {
                override fun onAdDismissedFullScreenContent() {
                    preloadRewarded(currentValidActivity() ?: appContext)
                }

                override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                    preloadRewarded(currentValidActivity() ?: appContext)
                    showStartIoRewardedOrLoad(activity, onRewardEarned, onUnavailable)
                }
            }
            try {
                readyRewardedInterstitial.show(activity) {
                    onRewardEarned()
                }
                return
            } catch (t: Throwable) {
                Log.w(TAG, "AdMob rewarded interstitial show failed", t)
            }
        }

        // 3. Preloaded Start.io Rewarded Video
        showStartIoRewardedOrLoad(activity, onRewardEarned, onUnavailable)
    }

    private fun showStartIoRewardedOrLoad(
        activity: Activity,
        onRewardEarned: () -> Unit,
        onUnavailable: (String) -> Unit
    ) {
        val readyStartIo = startIoRewarded
        if (readyStartIo != null && isStartIoRewardedReady) {
            isStartIoRewardedReady = false
            startIoRewarded = null
            try {
                readyStartIo.setVideoListener(object : VideoListener {
                    override fun onVideoCompleted() {
                        runOnMainThread { onRewardEarned() }
                    }
                })
                val shown = readyStartIo.showAd(object : AdDisplayListener {
                    override fun adHidden(ad: Ad) {
                        preloadStartIoRewarded(currentValidActivity())
                    }

                    override fun adDisplayed(ad: Ad) {}
                    override fun adClicked(ad: Ad) {}
                    override fun adNotDisplayed(ad: Ad) {
                        preloadStartIoRewarded(currentValidActivity())
                        runOnMainThread { tryAdMobRewardedOnDemand(activity, onRewardEarned, onUnavailable) }
                    }
                })
                if (!shown) {
                    preloadStartIoRewarded(currentValidActivity())
                    tryAdMobRewardedOnDemand(activity, onRewardEarned, onUnavailable)
                }
                return
            } catch (t: Throwable) {
                Log.w(TAG, "Start.io rewarded show failed", t)
            }
        }

        // Load Start.io Rewarded Video on demand right away
        if (!startIoInitialized) {
            tryAdMobRewardedOnDemand(activity, onRewardEarned, onUnavailable)
            return
        }
        val settled = AtomicBoolean(false)
        mainHandler.postDelayed({
            if (settled.compareAndSet(false, true)) {
                tryAdMobRewardedOnDemand(activity, onRewardEarned, onUnavailable)
            }
        }, 12_000L)
        try {
            val onDemandStartIo = StartAppAd(activity)
            onDemandStartIo.loadAd(StartAppAd.AdMode.REWARDED_VIDEO, object : AdEventListener {
                override fun onReceiveAd(loadedAd: Ad) {
                    if (!settled.compareAndSet(false, true)) return
                    runOnMainThread {
                        if (activity.isFinishing || activity.isDestroyed) {
                            onUnavailable("Please return to the app to watch the ad.")
                            return@runOnMainThread
                        }
                        onDemandStartIo.setVideoListener(object : VideoListener {
                            override fun onVideoCompleted() {
                                runOnMainThread { onRewardEarned() }
                            }
                        })
                        val shown = runCatching {
                            onDemandStartIo.showAd(object : AdDisplayListener {
                                override fun adHidden(ad: Ad) {
                                    preloadStartIoRewarded(currentValidActivity())
                                }

                                override fun adDisplayed(ad: Ad) {}
                                override fun adClicked(ad: Ad) {}
                                override fun adNotDisplayed(ad: Ad) {
                                    runOnMainThread { tryAdMobRewardedOnDemand(activity, onRewardEarned, onUnavailable) }
                                }
                            })
                        }.getOrDefault(false)
                        if (!shown) {
                            tryAdMobRewardedOnDemand(activity, onRewardEarned, onUnavailable)
                        }
                    }
                }

                override fun onFailedToReceiveAd(failedAd: Ad?) {
                    if (!settled.compareAndSet(false, true)) return
                    preloadStartIoRewarded(currentValidActivity())
                    runOnMainThread { tryAdMobRewardedOnDemand(activity, onRewardEarned, onUnavailable) }
                }
            })
        } catch (_: Throwable) {
            if (settled.compareAndSet(false, true)) {
                tryAdMobRewardedOnDemand(activity, onRewardEarned, onUnavailable)
            }
        }
    }

    private fun tryAdMobRewardedOnDemand(
        activity: Activity,
        onRewardEarned: () -> Unit,
        onUnavailable: (String) -> Unit
    ) {
        val appContext = activity.applicationContext
        try {
            RewardedAd.load(
                appContext,
                AdMobConfig.REWARDED_AD_UNIT_ID,
                AdRequest.Builder().build(),
                object : RewardedAdLoadCallback() {
                    override fun onAdLoaded(ad: RewardedAd) {
                        runOnMainThread {
                            if (activity.isFinishing || activity.isDestroyed) {
                                onUnavailable("Please return to the app to watch the ad.")
                                return@runOnMainThread
                            }
                            ad.fullScreenContentCallback = object : FullScreenContentCallback() {
                                override fun onAdDismissedFullScreenContent() {
                                    preloadRewarded(currentValidActivity() ?: appContext)
                                }

                                override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                                    preloadRewarded(currentValidActivity() ?: appContext)
                                    onUnavailable("Ad is preparing. Please try again shortly.")
                                }
                            }
                            runCatching {
                                ad.show(activity) { onRewardEarned() }
                            }.onFailure {
                                onUnavailable("Ad is preparing. Please try again shortly.")
                            }
                        }
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        preloadRewarded(currentValidActivity() ?: appContext)
                        runOnMainThread {
                            onUnavailable("Ad is loading from Start.io / AdMob. Please tap again in a few seconds.")
                        }
                    }
                }
            )
        } catch (_: Throwable) {
            runOnMainThread {
                onUnavailable("Ad is preparing. Please try again shortly.")
            }
        }
    }
}
