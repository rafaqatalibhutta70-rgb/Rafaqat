package com.rafaqat.tok.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.text.TextUtils
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button as AndroidButton
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdLoader
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.VideoController
import com.google.android.gms.ads.VideoOptions
import com.google.android.gms.ads.nativead.MediaView
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdOptions
import com.google.android.gms.ads.nativead.NativeAdView
import com.rafaqat.tok.R
import com.rafaqat.tok.ads.AdMobManager
import com.rafaqat.tok.config.AdMobConfig
import com.rafaqat.tok.config.PlayStoreLinkHelper
import com.rafaqat.tok.data.model.AdsConfig
import com.rafaqat.tok.safety.AppSafety
import com.rafaqat.tok.ui.feed.VideoPlayerSupport
import kotlinx.coroutines.delay
import com.rafaqat.tok.ui.theme.AuroraBorderSlate
import com.rafaqat.tok.ui.theme.AuroraEmerald
import com.rafaqat.tok.ui.theme.AuroraIvory
import com.rafaqat.tok.ui.theme.TikTokBlack
import com.rafaqat.tok.ui.theme.TikTokCardGray
import com.rafaqat.tok.ui.theme.TikTokCyan
import com.rafaqat.tok.ui.theme.TikTokDividerGray
import com.rafaqat.tok.ui.theme.TikTokElevatedSurface
import com.rafaqat.tok.ui.theme.TikTokMutedGray
import com.rafaqat.tok.ui.theme.TikTokRed
import com.rafaqat.tok.ui.theme.TikTokVipGold
import com.rafaqat.tok.ui.theme.TikTokWhite
import com.startapp.sdk.ads.banner.Banner
import com.startapp.sdk.ads.banner.BannerListener
import com.startapp.sdk.ads.banner.Mrec
import com.startapp.sdk.ads.nativead.NativeAdDetails
import com.startapp.sdk.ads.nativead.NativeAdPreferences
import com.startapp.sdk.ads.nativead.StartAppNativeAd
import com.startapp.sdk.adsbase.Ad
import com.startapp.sdk.adsbase.adlisteners.AdEventListener

@Immutable
data class ResolvedAdSlot(
    val id: String,
    val title: String,
    val subtitle: String,
    val badgeText: String,
    val ctaText: String,
    val clickUrl: String,
    val imageUrl: String,
    val videoUrl: String = "",
    val advertiserName: String
) {
    val hasRealLink: Boolean
        get() = clickUrl.startsWith("http://", ignoreCase = true) ||
            clickUrl.startsWith("https://", ignoreCase = true)

    val hasVideoUrl: Boolean
        get() = videoUrl.startsWith("http://", ignoreCase = true) ||
            videoUrl.startsWith("https://", ignoreCase = true)

    val isVerifiedCustomAd: Boolean
        get() = (hasRealLink || hasVideoUrl) &&
            title.isNotBlank() &&
            !isDemoPlaceholderText(title) &&
            !isDemoPlaceholderText(subtitle)
}

private fun isDemoPlaceholderText(value: String): Boolean {
    val normalized = value.trim().lowercase()
    if (normalized.isEmpty()) return false
    return normalized == "sponsored promotion" ||
        normalized.contains("promote your brand") ||
        normalized.contains("add real ad link") ||
        normalized.contains("via firebase") ||
        normalized.contains("real ad slot active") ||
        normalized == "sponsored partner" ||
        normalized == "vibza partner" ||
        normalized == "open link"
}

private fun cleanPromoText(value: String): String {
    val trimmed = value.trim()
    return if (isDemoPlaceholderText(trimmed)) "" else trimmed
}

fun resolveAdForSlot(adsConfig: AdsConfig, slotIndex: Int): ResolvedAdSlot {
    val activeItems = adsConfig.sponsoredAds.filter { item ->
        val hasUrl = item.clickUrl.trim().startsWith("http://", ignoreCase = true) ||
            item.clickUrl.trim().startsWith("https://", ignoreCase = true)
        val hasVid = item.videoUrl.trim().startsWith("http://", ignoreCase = true) ||
            item.videoUrl.trim().startsWith("https://", ignoreCase = true)
        item.active &&
            (hasUrl || hasVid) &&
            cleanPromoText(item.title).isNotBlank()
    }
    return if (activeItems.isNotEmpty()) {
        val picked = activeItems[slotIndex.mod(activeItems.size)]
        ResolvedAdSlot(
            id = picked.id.ifBlank { "ad_$slotIndex" },
            title = cleanPromoText(picked.title),
            subtitle = cleanPromoText(picked.subtitle),
            badgeText = picked.badgeText.ifBlank { adsConfig.defaultBadge.ifBlank { "Ad" } },
            ctaText = cleanPromoText(picked.ctaText).ifBlank { "Visit" },
            clickUrl = picked.clickUrl.trim(),
            imageUrl = picked.imageUrl.trim().ifBlank { adsConfig.defaultImageUrl.trim() },
            videoUrl = picked.videoUrl.trim().ifBlank { adsConfig.defaultVideoUrl.trim() },
            advertiserName = cleanPromoText(picked.advertiserName).ifBlank { "Sponsored" }
        )
    } else {
        val cleanDefaultTitle = cleanPromoText(adsConfig.defaultTitle)
        val cleanDefaultSub = cleanPromoText(adsConfig.defaultSubtitle)
        val cleanDefaultUrl = adsConfig.defaultClickUrl.trim()
        ResolvedAdSlot(
            id = "default_ad_$slotIndex",
            title = cleanDefaultTitle,
            subtitle = cleanDefaultSub,
            badgeText = adsConfig.defaultBadge.ifBlank { "Ad" },
            ctaText = cleanPromoText(adsConfig.defaultCtaText).ifBlank { "Visit" },
            clickUrl = cleanDefaultUrl,
            imageUrl = adsConfig.defaultImageUrl.trim(),
            videoUrl = adsConfig.defaultVideoUrl.trim(),
            advertiserName = "Sponsored"
        )
    }
}

fun openAdLinkSafely(context: Context, ad: ResolvedAdSlot) {
    val rawUrl = ad.clickUrl.trim().ifBlank { PlayStoreLinkHelper.APP_STORE_URL }
    AppSafety.safeOpenUrl(context, rawUrl, "Could not open link.")
}

private val uiHandler = Handler(Looper.getMainLooper())

private fun Context.findActivity(): Activity? {
    return AppSafety.findActivity(this)?.takeIf { AppSafety.isActivityAlive(it) }
}

private fun isRobolectricTest(): Boolean {
    return Build.FINGERPRINT.equals("robolectric", ignoreCase = true)
}

/**
 * Compact Banner card supporting AdMob Banner with rapid live fallback to Start.io Banner.
 * Never renders placeholder demo cards when no live ad fills and no verified sponsor link exists.
 */
@Composable
fun InlineSponsoredAdCard(
    adsConfig: AdsConfig,
    slotIndex: Int,
    placementLabel: String = "Sponsored",
    modifier: Modifier = Modifier
) {
    if (!adsConfig.isEnabled) return
    val context = LocalContext.current
    val hostActivity = remember(context) { context.findActivity() }
    val ad = resolveAdForSlot(adsConfig, slotIndex)
    var isAdMobLoaded by remember(slotIndex) { mutableStateOf(false) }
    var isAdMobFailed by remember(slotIndex) { mutableStateOf(isRobolectricTest()) }
    var shouldTryStartIo by remember(slotIndex) { mutableStateOf(false) }
    var isStartIoSdkReady by remember(slotIndex) { mutableStateOf(AdMobManager.isStartIoReady()) }
    var isStartIoLoaded by remember(slotIndex) { mutableStateOf(false) }

    val adView = remember(context, slotIndex) {
        if (isRobolectricTest()) null
        else try {
            AdView(context).apply {
                setAdSize(AdSize.BANNER)
                adUnitId = AdMobConfig.BANNER_AD_UNIT_ID
                adListener = object : AdListener() {
                    override fun onAdLoaded() {
                        isAdMobLoaded = true
                        isAdMobFailed = false
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        isAdMobLoaded = false
                        isAdMobFailed = true
                        shouldTryStartIo = true
                    }
                }
                loadAd(AdRequest.Builder().build())
            }
        } catch (_: Throwable) {
            isAdMobFailed = true
            shouldTryStartIo = true
            null
        }
    }

    LaunchedEffect(slotIndex, isAdMobLoaded, shouldTryStartIo) {
        if (!isAdMobLoaded && !shouldTryStartIo && !isRobolectricTest()) {
            delay(1200L)
            if (!isAdMobLoaded) {
                shouldTryStartIo = true
            }
        }
    }

    LaunchedEffect(slotIndex, shouldTryStartIo) {
        if (shouldTryStartIo && !isStartIoSdkReady && !isRobolectricTest()) {
            repeat(12) {
                if (AdMobManager.isStartIoReady()) {
                    isStartIoSdkReady = true
                    return@LaunchedEffect
                }
                delay(250L)
            }
            isStartIoSdkReady = AdMobManager.isStartIoReady()
        }
    }

    var isStartIoFailed by remember(slotIndex) { mutableStateOf(false) }

    val startIoContainer = remember(hostActivity, slotIndex, shouldTryStartIo, isStartIoSdkReady) {
        val activity = hostActivity
        if (!shouldTryStartIo || !isStartIoSdkReady || activity == null || isRobolectricTest() || !AdMobManager.tryAcquireStartIoBannerSlot()) {
            if (shouldTryStartIo && isStartIoSdkReady) {
                isStartIoFailed = true
            }
            null
        } else try {
            val density = activity.resources.displayMetrics.density
            val wrapper = FrameLayout(activity).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
            }
            var createdBanner: Banner? = null
            val banner = Banner(activity, object : BannerListener {
                override fun onReceiveAd(bannerView: View?) {
                    uiHandler.post {
                        isStartIoLoaded = true
                        isStartIoFailed = false
                        AdMobManager.recordStartIoBannerSuccess()
                        runCatching { createdBanner?.showBanner() }
                    }
                }

                override fun onFailedToReceiveAd(bannerView: View?) {
                    uiHandler.post {
                        isStartIoLoaded = false
                        isStartIoFailed = true
                        AdMobManager.recordStartIoBannerFailure()
                    }
                }

                override fun onImpression(bannerView: View?) {}
                override fun onClick(bannerView: View?) {}
            })
            createdBanner = banner
            wrapper.tag = banner
            val params = FrameLayout.LayoutParams(
                (320 * density).toInt(),
                (50 * density).toInt(),
                Gravity.CENTER
            )
            wrapper.addView(banner, params)
            banner.loadAd(320, 50)
            wrapper
        } catch (_: Throwable) {
            isStartIoFailed = true
            AdMobManager.recordStartIoBannerFailure()
            null
        }
    }

    DisposableEffect(adView) {
        onDispose {
            runCatching { adView?.destroy() }
        }
    }

    DisposableEffect(startIoContainer) {
        onDispose {
            runCatching { (startIoContainer?.tag as? Banner)?.hideBanner() }
            runCatching { startIoContainer?.removeAllViews() }
        }
    }

    val hasLiveNetworkAd = isAdMobLoaded || isStartIoLoaded
    val showCard = hasLiveNetworkAd || ad.isVerifiedCustomAd
    val keepAdHostMounted = !isRobolectricTest() && (!isAdMobFailed || (shouldTryStartIo && !isStartIoFailed))

    if (!showCard && !keepAdHostMounted) return

    Box(
        modifier = if (showCard) {
            modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(TikTokElevatedSurface)
                .border(1.dp, TikTokVipGold.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                .clickable(enabled = !hasLiveNetworkAd && ad.isVerifiedCustomAd) {
                    openAdLinkSafely(context, ad)
                }
                .testTag("inline_ad_card_$slotIndex")
        } else {
            Modifier
                .fillMaxWidth()
                .height(1.dp)
                .alpha(0.01f)
        }
    ) {
        if (adView != null && !isAdMobFailed && !isStartIoLoaded) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (isAdMobLoaded) Modifier.heightIn(min = 54.dp)
                        else Modifier.height(0.dp).clipToBounds()
                    ),
                contentAlignment = Alignment.Center
            ) {
                AndroidView(
                    factory = {
                        (adView.parent as? ViewGroup)?.removeView(adView)
                        adView
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (isAdMobLoaded) Modifier else Modifier.requiredHeight(54.dp).alpha(0.01f))
                )
            }
        }

        if (startIoContainer != null && !isAdMobLoaded && !isStartIoFailed) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (isStartIoLoaded) Modifier.heightIn(min = 56.dp)
                        else Modifier.height(0.dp).clipToBounds()
                    ),
                contentAlignment = Alignment.Center
            ) {
                AndroidView(
                    factory = {
                        (startIoContainer.parent as? ViewGroup)?.removeView(startIoContainer)
                        startIoContainer
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (isStartIoLoaded) Modifier else Modifier.requiredHeight(56.dp).alpha(0.01f))
                )
            }
        }

        if (!hasLiveNetworkAd && ad.isVerifiedCustomAd) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (ad.imageUrl.isNotBlank()) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(ad.imageUrl)
                            .size(160)
                            .crossfade(false)
                            .build(),
                        contentDescription = ad.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(TikTokCardGray)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(TikTokVipGold.copy(alpha = 0.28f), TikTokCyan.copy(alpha = 0.25f))
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Campaign,
                            contentDescription = "Sponsored Ad",
                            tint = TikTokVipGold,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            color = TikTokVipGold.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = ad.badgeText,
                                color = TikTokVipGold,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = ad.advertiserName.ifBlank { placementLabel },
                            color = TikTokCyan,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = ad.title,
                        color = TikTokWhite,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (ad.subtitle.isNotBlank()) {
                        Text(
                            text = ad.subtitle,
                            color = TikTokMutedGray,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Button(
                    onClick = { openAdLinkSafely(context, ad) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TikTokCyan
                    ),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.height(34.dp)
                ) {
                    Text(
                        text = ad.ctaText,
                        color = Color.Black,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

/**
 * Matching 140dp-wide Ad card placed after every 5 creators in the Follow / Creators horizontal strip.
 * Waterfall: Preloaded AdMob/Start.io Native -> Fresh AdMob Native -> Start.io Native -> Verified Sponsor Card.
 */
@Composable
fun InlineFollowAdCard(
    adsConfig: AdsConfig,
    slotIndex: Int
) {
    if (!adsConfig.isEnabled) return
    val context = LocalContext.current
    val ad = resolveAdForSlot(adsConfig, slotIndex)
    var loadedAdMobNative by remember(slotIndex) {
        mutableStateOf(AdMobManager.consumePreloadedAdMobNative(context))
    }
    var loadedStartIoNative by remember(slotIndex) {
        mutableStateOf(AdMobManager.consumePreloadedStartIoNative(context))
    }
    var startIoTriggered by remember(slotIndex) { mutableStateOf(false) }

    DisposableEffect(slotIndex, adsConfig.isEnabled) {
        var activeAdMob: NativeAd? = loadedAdMobNative
        var disposed = false

        fun loadStartIoCompactNative() {
            if (disposed || startIoTriggered || isRobolectricTest() || loadedStartIoNative != null) return
            startIoTriggered = true
            AdMobManager.requestStartIoNative(context, primaryImageSize = 3) { details ->
                if (!disposed && details != null) {
                    loadedStartIoNative = details
                }
            }
        }

        if (!isRobolectricTest() && loadedAdMobNative == null) {
            try {
                val loader = AdLoader.Builder(context, AdMobConfig.NATIVE_ADVANCED_AD_UNIT_ID)
                    .forNativeAd { nativeAd ->
                        if (disposed) {
                            nativeAd.destroy()
                        } else {
                            activeAdMob?.destroy()
                            activeAdMob = nativeAd
                            loadedAdMobNative = nativeAd
                        }
                    }
                    .withNativeAdOptions(NativeAdOptions.Builder().build())
                    .withAdListener(object : AdListener() {
                        override fun onAdFailedToLoad(error: LoadAdError) {
                            if (!disposed) {
                                loadedAdMobNative = null
                                loadStartIoCompactNative()
                            }
                        }
                    })
                    .build()
                loader.loadAd(AdRequest.Builder().build())
            } catch (_: Throwable) {
                loadStartIoCompactNative()
            }
        }

        onDispose {
            disposed = true
            loadedAdMobNative = null
            loadedStartIoNative = null
            runCatching { activeAdMob?.destroy() }
        }
    }

    LaunchedEffect(slotIndex, adsConfig.isEnabled, loadedAdMobNative, loadedStartIoNative, startIoTriggered) {
        if (adsConfig.isEnabled && !isRobolectricTest() && loadedAdMobNative == null && loadedStartIoNative == null && !startIoTriggered) {
            delay(1500L)
            if (loadedAdMobNative == null && loadedStartIoNative == null && !startIoTriggered) {
                startIoTriggered = true
                AdMobManager.requestStartIoNative(context, primaryImageSize = 3) { details ->
                    if (details != null) {
                        loadedStartIoNative = details
                    }
                }
            }
        }
    }

    val liveAdMob = loadedAdMobNative
    val liveStartIo = loadedStartIoNative
    if (liveAdMob == null && liveStartIo == null && !ad.isVerifiedCustomAd) return

    Card(
        colors = CardDefaults.cardColors(containerColor = TikTokElevatedSurface),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, TikTokVipGold.copy(alpha = 0.45f)),
        modifier = Modifier
            .width(140.dp)
            .clickable(enabled = liveAdMob == null && liveStartIo == null && ad.isVerifiedCustomAd) {
                openAdLinkSafely(context, ad)
            }
            .testTag("follow_inline_ad_$slotIndex")
    ) {
        when {
            liveAdMob != null -> {
                AndroidView(
                    factory = { ctx -> buildFollowAdMobNativeView(ctx) },
                    update = { view -> bindFollowAdMobNativeView(view, liveAdMob) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            liveStartIo != null -> {
                AndroidView(
                    factory = { ctx -> buildFollowStartIoNativeView(ctx) },
                    update = { view -> bindFollowStartIoNativeView(view, liveStartIo) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            else -> {
                Column(
                    modifier = Modifier.padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (ad.imageUrl.isNotBlank()) {
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(ad.imageUrl)
                                .size(160)
                                .crossfade(false)
                                .build(),
                            contentDescription = ad.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .border(1.dp, TikTokVipGold, CircleShape)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(TikTokVipGold.copy(alpha = 0.2f))
                                .border(1.dp, TikTokVipGold, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Campaign,
                                contentDescription = "Sponsored Ad",
                                tint = TikTokVipGold,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = ad.title,
                        color = TikTokWhite,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${ad.badgeText} • ${ad.advertiserName}",
                        color = TikTokVipGold,
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = { openAdLinkSafely(context, ad) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TikTokCyan
                        ),
                        shape = RoundedCornerShape(6.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(30.dp)
                    ) {
                        Text(
                            text = ad.ctaText,
                            color = Color.Black,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/**
 * Full-height TikTok-style auto-playing Feed Ad slide shown in VerticalPager.
 * Waterfall:
 * 1. AdMob Native Video / Native Advanced (MediaView auto-plays with audio via VideoOptions)
 * 2. Start.io Native Ad (full-bleed vertical sponsor card)
 * 3. Custom Firebase Sponsored Video (ExoPlayer auto-play) or Poster
 * 4. AdMob / Start.io MREC (300x250)
 * 5. Automatic full-screen AdMob Interstitial / Start.io AdMode.VIDEO auto-play -> smooth advance to next clip
 * Never renders a manual "Watch Video Ad" button wall inside the video feed.
 */
@Composable
fun FeedSponsoredAdPage(
    adsConfig: AdsConfig,
    slotIndex: Int,
    isActivePage: Boolean = true,
    onSkipToNextClip: () -> Unit = {},
    onWatchRewardedAd: () -> Unit = {}
) {
    val context = LocalContext.current
    val hostActivity = remember(context) { context.findActivity() }
    val ad = resolveAdForSlot(adsConfig, slotIndex)
    var retryKey by remember(slotIndex) { mutableIntStateOf(0) }
    val latestOnSkip by rememberUpdatedState(onSkipToNextClip)

    var loadedAdMobNative by remember(slotIndex, retryKey) {
        mutableStateOf(AdMobManager.consumePreloadedAdMobNative(context))
    }
    var loadedStartIoNative by remember(slotIndex, retryKey) {
        mutableStateOf(AdMobManager.consumePreloadedStartIoNative(context))
    }
    var isAdMobNativeFailed by remember(slotIndex, retryKey) { mutableStateOf(false) }
    var isStartIoNativeFailed by remember(slotIndex, retryKey) { mutableStateOf(false) }
    var startIoNativeAttempted by remember(slotIndex, retryKey) { mutableStateOf(false) }
    var tryAdMobMrec by remember(slotIndex, retryKey) { mutableStateOf(false) }
    var isAdMobMrecLoaded by remember(slotIndex, retryKey) { mutableStateOf(false) }
    var isAdMobMrecFailed by remember(slotIndex, retryKey) { mutableStateOf(false) }
    var tryStartIoMrec by remember(slotIndex, retryKey) { mutableStateOf(false) }
    var isStartIoSdkReady by remember(slotIndex, retryKey) { mutableStateOf(AdMobManager.isStartIoReady()) }
    var isStartIoMrecLoaded by remember(slotIndex, retryKey) { mutableStateOf(false) }
    var isStartIoMrecFailed by remember(slotIndex, retryKey) { mutableStateOf(false) }
    var loadingTimedOut by remember(slotIndex, retryKey) { mutableStateOf(isRobolectricTest()) }
    var autoFullscreenTriggered by remember(slotIndex, retryKey) { mutableStateOf(false) }
    var isTryingAutoFullscreen by remember(slotIndex, retryKey) { mutableStateOf(false) }
    var noAdAvailable by remember(slotIndex, retryKey) { mutableStateOf(false) }
    var wasActiveBefore by remember(slotIndex) { mutableStateOf(false) }

    val triggerStartIoNative = remember(slotIndex, retryKey, context, isActivePage) {
        {
            if (isActivePage && !startIoNativeAttempted && !isRobolectricTest() && loadedStartIoNative == null) {
                startIoNativeAttempted = true
                AdMobManager.requestStartIoNative(context, primaryImageSize = 4) { details ->
                    if (details != null) {
                        loadedStartIoNative = details
                        isStartIoNativeFailed = false
                    } else {
                        isStartIoNativeFailed = true
                        tryAdMobMrec = true
                        tryStartIoMrec = true
                    }
                }
            }
        }
    }

    DisposableEffect(slotIndex, retryKey, adsConfig.isEnabled) {
        var activeAdMob: NativeAd? = loadedAdMobNative
        var disposed = false

        if (adsConfig.isEnabled && !isRobolectricTest() && loadedAdMobNative == null) {
            try {
                val videoOptions = VideoOptions.Builder()
                    .setStartMuted(false)
                    .build()
                val nativeOptions = NativeAdOptions.Builder()
                    .setVideoOptions(videoOptions)
                    .build()
                val loader = AdLoader.Builder(context, AdMobConfig.NATIVE_ADVANCED_AD_UNIT_ID)
                    .forNativeAd { nativeAd ->
                        if (disposed) {
                            nativeAd.destroy()
                        } else {
                            activeAdMob?.destroy()
                            activeAdMob = nativeAd
                            loadedAdMobNative = nativeAd
                            isAdMobNativeFailed = false
                        }
                    }
                    .withNativeAdOptions(nativeOptions)
                    .withAdListener(object : AdListener() {
                        override fun onAdFailedToLoad(error: LoadAdError) {
                            if (!disposed) {
                                loadedAdMobNative = null
                                isAdMobNativeFailed = true
                                triggerStartIoNative()
                                tryAdMobMrec = true
                                tryStartIoMrec = true
                            }
                        }
                    })
                    .build()
                loader.loadAd(AdRequest.Builder().build())
            } catch (_: Throwable) {
                loadedAdMobNative = null
                isAdMobNativeFailed = true
                triggerStartIoNative()
                tryAdMobMrec = true
                tryStartIoMrec = true
            }
        }
        onDispose {
            disposed = true
            loadedAdMobNative = null
            loadedStartIoNative = null
            runCatching { activeAdMob?.destroy() }
        }
    }

    val hasInlineOrCustomAd = loadedAdMobNative != null ||
        loadedStartIoNative != null ||
        isAdMobMrecLoaded ||
        isStartIoMrecLoaded ||
        ad.isVerifiedCustomAd

    // Reset expired ad slots automatically if the pager kept this composable alive across swipes
    LaunchedEffect(isActivePage) {
        if (isActivePage) {
            if (wasActiveBefore && !hasInlineOrCustomAd && (loadingTimedOut || noAdAvailable)) {
                AdMobManager.resetStartIoCooldownsForManualRetry()
                retryKey++
            }
            wasActiveBefore = true
        }
    }

    LaunchedEffect(slotIndex, retryKey, adsConfig.isEnabled, loadedAdMobNative, loadedStartIoNative, isActivePage) {
        if (!adsConfig.isEnabled || isRobolectricTest()) {
            loadingTimedOut = true
            return@LaunchedEffect
        }
        if (isActivePage && loadedAdMobNative == null && loadedStartIoNative == null && !ad.isVerifiedCustomAd) {
            delay(350L)
            if (loadedAdMobNative == null && loadedStartIoNative == null) {
                triggerStartIoNative()
                tryAdMobMrec = true
                tryStartIoMrec = true
            }
            delay(4_650L)
            if (loadedAdMobNative == null && loadedStartIoNative == null && !isAdMobMrecLoaded && !isStartIoMrecLoaded) {
                loadingTimedOut = true
            }
        }
    }

    val allInlineFailed = isAdMobNativeFailed && isStartIoNativeFailed && isAdMobMrecFailed && isStartIoMrecFailed
    LaunchedEffect(isActivePage, allInlineFailed, hasInlineOrCustomAd) {
        if (isActivePage && allInlineFailed && !hasInlineOrCustomAd && !loadingTimedOut) {
            loadingTimedOut = true
        }
    }

    LaunchedEffect(isActivePage, loadingTimedOut, hasInlineOrCustomAd, autoFullscreenTriggered, slotIndex, retryKey) {
        if (isActivePage && loadingTimedOut && !hasInlineOrCustomAd && !autoFullscreenTriggered) {
            autoFullscreenTriggered = true
            if (!adsConfig.isEnabled || isRobolectricTest()) {
                delay(180L)
                latestOnSkip()
                return@LaunchedEffect
            }
            isTryingAutoFullscreen = true
            AdMobManager.loadAndShowFeedAutoAd(
                activity = hostActivity,
                minCooldownMillis = 25_000L,
                timeoutMillis = 3_800L,
                onStarted = {
                    isTryingAutoFullscreen = false
                },
                onFinished = { shown ->
                    isTryingAutoFullscreen = false
                    if (shown) {
                        latestOnSkip()
                    } else {
                        noAdAvailable = true
                    }
                }
            )
        }
    }

    LaunchedEffect(slotIndex, retryKey, tryStartIoMrec, isActivePage) {
        if ((tryStartIoMrec || isActivePage) && !isStartIoSdkReady && !isRobolectricTest()) {
            repeat(16) {
                if (AdMobManager.isStartIoReady()) {
                    isStartIoSdkReady = true
                    return@LaunchedEffect
                }
                delay(250L)
            }
            isStartIoSdkReady = AdMobManager.isStartIoReady()
        }
    }

    val liveAdMob = loadedAdMobNative
    if (liveAdMob != null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(TikTokBlack)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .testTag("feed_native_ad_page_$slotIndex"),
            contentAlignment = Alignment.Center
        ) {
            AndroidView(
                factory = { ctx -> buildFullScreenNativeAdView(ctx) },
                update = { nativeAdView -> bindNativeAdView(nativeAdView, liveAdMob) },
                modifier = Modifier.fillMaxSize()
            )
        }
        return
    }

    val liveStartIoNative = loadedStartIoNative
    if (liveStartIoNative != null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(TikTokBlack)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .testTag("feed_startio_native_ad_page_$slotIndex"),
            contentAlignment = Alignment.Center
        ) {
            AndroidView(
                factory = { ctx -> buildStartIoNativeAdView(ctx) },
                update = { container -> bindStartIoNativeAdView(container, liveStartIoNative) },
                modifier = Modifier.fillMaxSize()
            )
        }
        return
    }

    val adMobMrecView = remember(context, slotIndex, retryKey, tryAdMobMrec) {
        if (!tryAdMobMrec || isRobolectricTest()) null
        else try {
            AdView(context).apply {
                setAdSize(AdSize.MEDIUM_RECTANGLE)
                adUnitId = AdMobConfig.BANNER_AD_UNIT_ID
                adListener = object : AdListener() {
                    override fun onAdLoaded() {
                        isAdMobMrecLoaded = true
                        isAdMobMrecFailed = false
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        isAdMobMrecLoaded = false
                        isAdMobMrecFailed = true
                        tryStartIoMrec = true
                    }
                }
                loadAd(AdRequest.Builder().build())
            }
        } catch (_: Throwable) {
            isAdMobMrecFailed = true
            tryStartIoMrec = true
            null
        }
    }

    DisposableEffect(adMobMrecView) {
        onDispose {
            runCatching { adMobMrecView?.destroy() }
        }
    }

    val startIoMrecWrapper = remember(hostActivity, slotIndex, retryKey, tryStartIoMrec, isStartIoSdkReady) {
        val activity = hostActivity
        if (!tryStartIoMrec || !isStartIoSdkReady || activity == null || isRobolectricTest() || !AdMobManager.tryAcquireStartIoMrecSlot()) {
            if (tryStartIoMrec && isStartIoSdkReady) {
                isStartIoMrecFailed = true
            }
            null
        } else try {
            val density = activity.resources.displayMetrics.density
            val wrapper = FrameLayout(activity).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
            }
            var createdMrec: Mrec? = null
            val mrec = Mrec(activity, object : BannerListener {
                override fun onReceiveAd(view: View?) {
                    uiHandler.post {
                        isStartIoMrecLoaded = true
                        isStartIoMrecFailed = false
                        AdMobManager.recordStartIoMrecSuccess()
                        runCatching { createdMrec?.showBanner() }
                    }
                }

                override fun onFailedToReceiveAd(view: View?) {
                    uiHandler.post {
                        isStartIoMrecLoaded = false
                        isStartIoMrecFailed = true
                        AdMobManager.recordStartIoMrecFailure()
                    }
                }

                override fun onImpression(view: View?) {}
                override fun onClick(view: View?) {}
            })
            createdMrec = mrec
            wrapper.tag = mrec
            val params = FrameLayout.LayoutParams(
                (300 * density).toInt(),
                (250 * density).toInt(),
                Gravity.CENTER
            )
            wrapper.addView(mrec, params)
            mrec.loadAd(300, 250)
            wrapper
        } catch (_: Throwable) {
            isStartIoMrecFailed = true
            AdMobManager.recordStartIoMrecFailure()
            null
        }
    }

    DisposableEffect(startIoMrecWrapper) {
        onDispose {
            runCatching { (startIoMrecWrapper?.tag as? Mrec)?.hideBanner() }
            runCatching { startIoMrecWrapper?.removeAllViews() }
        }
    }

    val showingAdMobMrec = adMobMrecView != null && isAdMobMrecLoaded
    val showingStartIoMrec = !showingAdMobMrec && startIoMrecWrapper != null && isStartIoMrecLoaded
    val allMrecFailed = isAdMobMrecFailed && isStartIoMrecFailed
    val isStillLoading = !showingAdMobMrec && !showingStartIoMrec && !loadingTimedOut && !allMrecFailed

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF0E1420), TikTokBlack, Color(0xFF16111B))
                )
            )
            .testTag(
                when {
                    showingAdMobMrec -> "feed_admob_mrec_ad_page_$slotIndex"
                    showingStartIoMrec -> "feed_startio_mrec_ad_page_$slotIndex"
                    else -> "feed_sponsored_ad_page_$slotIndex"
                }
            )
    ) {
        // Keep MREC views measured at real 300x250 dp even before expansion so AdMob/Start.io never reject on 1dp size
        val showingAnyMrec = showingAdMobMrec || showingStartIoMrec
        if (!isRobolectricTest() && (showingAnyMrec || !allMrecFailed)) {
            Box(
                modifier = if (showingAnyMrec) {
                    Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(horizontal = 18.dp, vertical = 24.dp)
                } else {
                    Modifier
                        .size(0.dp)
                        .clipToBounds()
                },
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (showingAnyMrec) {
                        Surface(
                            color = TikTokVipGold,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = if (showingAdMobMrec) "Ad • Sponsored" else "Sponsored Ad",
                                color = Color.Black,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                    Surface(
                        color = if (showingAnyMrec) Color(0xFF111722) else Color.Transparent,
                        shape = RoundedCornerShape(20.dp),
                        border = if (showingAnyMrec) BorderStroke(1.dp, Color(0xFF2A3548)) else null
                    ) {
                        Box(
                            modifier = Modifier
                                .then(if (showingAnyMrec) Modifier.padding(14.dp) else Modifier)
                                .requiredSize(width = 300.dp, height = 250.dp)
                                .alpha(if (showingAnyMrec) 1f else 0.01f),
                            contentAlignment = Alignment.Center
                        ) {
                            if (adMobMrecView != null && !isAdMobMrecFailed && !showingStartIoMrec) {
                                AndroidView(
                                    factory = {
                                        (adMobMrecView.parent as? ViewGroup)?.removeView(adMobMrecView)
                                        adMobMrecView
                                    },
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            if (startIoMrecWrapper != null && !isStartIoMrecFailed && !showingAdMobMrec) {
                                AndroidView(
                                    factory = {
                                        (startIoMrecWrapper.parent as? ViewGroup)?.removeView(startIoMrecWrapper)
                                        startIoMrecWrapper
                                    },
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                    if (showingAnyMrec) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "Swipe up anytime to watch next clip",
                            color = TikTokMutedGray,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }

        if (showingAdMobMrec || showingStartIoMrec) {
            // MREC container above is expanded and visible
        } else if (ad.isVerifiedCustomAd) {
            if (ad.hasVideoUrl) {
                val sponsorPlayer = remember(ad.videoUrl) {
                    if (isRobolectricTest()) null
                    else VideoPlayerSupport.tryBuildFastExoPlayer(context, repeatOne = true)?.apply {
                        try {
                            setMediaItem(MediaItem.fromUri(ad.videoUrl))
                            prepare()
                        } catch (_: Throwable) {}
                    }
                }
                LaunchedEffect(sponsorPlayer, isActivePage) {
                    val p = sponsorPlayer ?: return@LaunchedEffect
                    runCatching {
                        p.playWhenReady = isActivePage
                        if (isActivePage) p.play() else p.pause()
                    }
                }
                DisposableEffect(sponsorPlayer) {
                    onDispose {
                        VideoPlayerSupport.releaseSafely(sponsorPlayer)
                    }
                }
                if (sponsorPlayer != null) {
                    AndroidView(
                        factory = { ctx ->
                            AppSafety.createSafePlayerView(ctx).apply {
                                layoutParams = ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                                player = sponsorPlayer
                            }
                        },
                        update = { view ->
                            runCatching {
                                if (view.player !== sponsorPlayer) {
                                    view.player = sponsorPlayer
                                }
                            }
                        },
                        onRelease = { view ->
                            runCatching { view.player = null }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Black.copy(alpha = 0.25f),
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.88f)
                                )
                            )
                        )
                )
            } else if (ad.imageUrl.isNotBlank()) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(ad.imageUrl)
                        .size(720, 1280)
                        .crossfade(false)
                        .build(),
                    contentDescription = ad.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Black.copy(alpha = 0.35f),
                                    Color.Black.copy(alpha = 0.25f),
                                    Color.Black.copy(alpha = 0.85f)
                                )
                            )
                        )
                )
            } else {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(86.dp)
                            .clip(CircleShape)
                            .background(TikTokVipGold.copy(alpha = 0.16f))
                            .border(1.5.dp, TikTokVipGold.copy(alpha = 0.6f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Campaign,
                            contentDescription = "Sponsored Ad",
                            tint = TikTokVipGold,
                            modifier = Modifier.size(42.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Surface(
                        color = TikTokVipGold.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(
                            text = "${ad.badgeText} • ${ad.advertiserName}",
                            color = TikTokVipGold,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = ad.title,
                        color = TikTokWhite,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    if (ad.subtitle.isNotBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = ad.subtitle,
                            color = TikTokMutedGray,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center,
                            lineHeight = 18.sp
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 20.dp, vertical = 28.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = TikTokVipGold,
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = ad.badgeText,
                            color = Color.Black,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = ad.advertiserName,
                        color = TikTokWhite,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = ad.title,
                    color = TikTokWhite,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Swipe up anytime to watch next clip",
                    color = TikTokMutedGray,
                    fontSize = 11.sp
                )
                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = { openAdLinkSafely(context, ad) },
                    colors = ButtonDefaults.buttonColors(containerColor = TikTokRed),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text(
                        text = ad.ctaText,
                        color = TikTokWhite,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = null,
                        tint = TikTokWhite,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        } else if (noAdAvailable && !isTryingAutoFullscreen) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    color = TikTokVipGold.copy(alpha = 0.2f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = "Sponsored",
                        color = TikTokVipGold,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Ad is not available right now",
                    color = AuroraIvory,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Check internet or turn off any ad-blocker / Private DNS, then tap Retry Ad.",
                    color = TikTokMutedGray,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                    lineHeight = 17.sp
                )
                Spacer(modifier = Modifier.height(20.dp))
                Button(
                    onClick = {
                        AdMobManager.resetStartIoCooldownsForManualRetry()
                        retryKey++
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AuroraEmerald),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("feed_ad_retry_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = null,
                        tint = Color.Black,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Retry Ad",
                        color = Color.Black,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = { latestOnSkip() },
                    border = BorderStroke(1.dp, AuroraBorderSlate),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("feed_ad_next_clip_button")
                ) {
                    Text(
                        text = "Next Clip",
                        color = AuroraIvory,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = AuroraIvory,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CircularProgressIndicator(
                    color = AuroraEmerald,
                    strokeWidth = 3.dp,
                    modifier = Modifier.size(40.dp)
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = if (isStillLoading || isTryingAutoFullscreen) "Loading sponsored ad..." else "Sponsored",
                    color = AuroraIvory,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(14.dp))
                TextButton(
                    onClick = { latestOnSkip() },
                    modifier = Modifier.testTag("feed_ad_skip_button")
                ) {
                    Text(
                        text = "Skip to Next Clip",
                        color = TikTokMutedGray,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}

private const val TAG_NATIVE_MEDIA = "vibza_native_media"
private const val TAG_NATIVE_ICON = "vibza_native_icon"
private const val TAG_NATIVE_HEADLINE = "vibza_native_headline"
private const val TAG_NATIVE_ADVERTISER = "vibza_native_advertiser"
private const val TAG_NATIVE_BODY = "vibza_native_body"
private const val TAG_NATIVE_CTA = "vibza_native_cta"

private const val TAG_STARTIO_HERO = "startio_native_hero"
private const val TAG_STARTIO_ICON = "startio_native_icon"
private const val TAG_STARTIO_TITLE = "startio_native_title"
private const val TAG_STARTIO_CATEGORY = "startio_native_category"
private const val TAG_STARTIO_BODY = "startio_native_body"
private const val TAG_STARTIO_CTA = "startio_native_cta"

private fun buildStartIoNativeAdView(context: Context): LinearLayout {
    val density = context.resources.displayMetrics.density
    fun dp(v: Int): Int = (v * density).toInt()

    val container = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER_VERTICAL
        layoutParams = ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )
        background = GradientDrawable().apply {
            setColor(AndroidColor.parseColor("#111722"))
            cornerRadius = dp(20).toFloat()
            setStroke(dp(1), AndroidColor.parseColor("#2A3548"))
        }
        setPadding(dp(16), dp(20), dp(16), dp(20))
    }

    val badgeRow = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
    }
    val adBadge = TextView(context).apply {
        text = "Ad"
        textSize = 11f
        setTypeface(null, Typeface.BOLD)
        setTextColor(AndroidColor.BLACK)
        background = GradientDrawable().apply {
            setColor(AndroidColor.parseColor("#FFD15C"))
            cornerRadius = dp(6).toFloat()
        }
        setPadding(dp(8), dp(2), dp(8), dp(2))
    }
    val categoryView = TextView(context).apply {
        tag = TAG_STARTIO_CATEGORY
        textSize = 12f
        setTextColor(AndroidColor.parseColor("#8FA0B8"))
        setPadding(dp(10), 0, 0, 0)
    }
    badgeRow.addView(adBadge)
    badgeRow.addView(categoryView)
    container.addView(badgeRow)

    val heroImageView = ImageView(context).apply {
        tag = TAG_STARTIO_HERO
        scaleType = ImageView.ScaleType.CENTER_CROP
        background = GradientDrawable().apply {
            setColor(AndroidColor.parseColor("#0B0F17"))
            cornerRadius = dp(14).toFloat()
        }
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            dp(260)
        ).apply {
            topMargin = dp(14)
            bottomMargin = dp(14)
        }
    }
    container.addView(heroImageView)

    val headerRow = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
    }
    val iconView = ImageView(context).apply {
        tag = TAG_STARTIO_ICON
        layoutParams = LinearLayout.LayoutParams(dp(46), dp(46)).apply {
            marginEnd = dp(12)
        }
        scaleType = ImageView.ScaleType.CENTER_CROP
    }
    val titleView = TextView(context).apply {
        tag = TAG_STARTIO_TITLE
        textSize = 17f
        setTypeface(null, Typeface.BOLD)
        setTextColor(AndroidColor.WHITE)
        maxLines = 2
        ellipsize = TextUtils.TruncateAt.END
        layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
    }
    headerRow.addView(iconView)
    headerRow.addView(titleView)
    container.addView(headerRow)

    val bodyView = TextView(context).apply {
        tag = TAG_STARTIO_BODY
        textSize = 13f
        setTextColor(AndroidColor.parseColor("#C2CCDB"))
        maxLines = 3
        ellipsize = TextUtils.TruncateAt.END
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply {
            topMargin = dp(8)
            bottomMargin = dp(14)
        }
    }
    container.addView(bodyView)

    val ctaButton = AndroidButton(context).apply {
        tag = TAG_STARTIO_CTA
        textSize = 14f
        setTypeface(null, Typeface.BOLD)
        setTextColor(AndroidColor.parseColor("#042117"))
        background = GradientDrawable().apply {
            setColor(AndroidColor.parseColor("#1ED7A6"))
            cornerRadius = dp(14).toFloat()
        }
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            dp(48)
        )
    }
    container.addView(ctaButton)

    val swipeHint = TextView(context).apply {
        text = "Swipe up anytime to watch next clip"
        textSize = 11f
        gravity = Gravity.CENTER
        setTextColor(AndroidColor.parseColor("#8FA0B8"))
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply {
            topMargin = dp(12)
        }
    }
    container.addView(swipeHint)

    return container
}

private fun bindStartIoNativeAdView(container: LinearLayout, details: NativeAdDetails) {
    if (container.tag === details) return
    container.tag = details
    container.findViewWithTag<TextView>(TAG_STARTIO_TITLE)?.text = details.title.orEmpty().ifBlank { "Sponsored App" }
    container.findViewWithTag<TextView>(TAG_STARTIO_CATEGORY)?.text =
        details.category?.takeIf { it.isNotBlank() } ?: "Sponsored"

    val bodyView = container.findViewWithTag<TextView>(TAG_STARTIO_BODY)
    val desc = details.description.orEmpty()
    if (desc.isBlank()) {
        bodyView?.visibility = View.GONE
    } else {
        bodyView?.visibility = View.VISIBLE
        bodyView?.text = desc
    }

    val heroImage = container.findViewWithTag<ImageView>(TAG_STARTIO_HERO)
    val heroBitmap = details.secondaryImageBitmap ?: details.imageBitmap
    if (heroBitmap != null) {
        heroImage?.visibility = View.VISIBLE
        heroImage?.setImageBitmap(heroBitmap)
    } else {
        heroImage?.visibility = View.GONE
    }

    val iconView = container.findViewWithTag<ImageView>(TAG_STARTIO_ICON)
    val iconBitmap = details.imageBitmap ?: details.secondaryImageBitmap
    if (iconBitmap != null) {
        iconView?.visibility = View.VISIBLE
        iconView?.setImageBitmap(iconBitmap)
    } else {
        iconView?.visibility = View.GONE
    }

    val ctaButton = container.findViewWithTag<AndroidButton>(TAG_STARTIO_CTA)
    ctaButton?.text = details.callToAction?.takeIf { it.isNotBlank() } ?: "Learn More"

    runCatching {
        val clickableViews = listOfNotNull<View>(ctaButton, heroImage, iconView)
        if (clickableViews.isNotEmpty()) {
            details.registerViewForInteraction(container, clickableViews)
        } else {
            details.registerViewForInteraction(container)
        }
    }
}

private fun buildFullScreenNativeAdView(context: Context): NativeAdView {
    val density = context.resources.displayMetrics.density
    fun dp(v: Int): Int = (v * density).toInt()

    val root = NativeAdView(context).apply {
        layoutParams = ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )
    }

    val container = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER_VERTICAL
        layoutParams = ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )
        background = GradientDrawable().apply {
            setColor(AndroidColor.parseColor("#111722"))
            cornerRadius = dp(20).toFloat()
            setStroke(dp(1), AndroidColor.parseColor("#2A3548"))
        }
        setPadding(dp(16), dp(20), dp(16), dp(20))
    }

    val badgeRow = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
    }
    val adBadge = TextView(context).apply {
        text = "Ad"
        textSize = 11f
        setTypeface(null, Typeface.BOLD)
        setTextColor(AndroidColor.BLACK)
        background = GradientDrawable().apply {
            setColor(AndroidColor.parseColor("#FFD15C"))
            cornerRadius = dp(6).toFloat()
        }
        setPadding(dp(8), dp(2), dp(8), dp(2))
    }
    val advertiserView = TextView(context).apply {
        tag = TAG_NATIVE_ADVERTISER
        textSize = 12f
        setTextColor(AndroidColor.parseColor("#8FA0B8"))
        setPadding(dp(10), 0, 0, 0)
    }
    badgeRow.addView(adBadge)
    badgeRow.addView(advertiserView)
    container.addView(badgeRow)

    val mediaView = MediaView(context).apply {
        tag = TAG_NATIVE_MEDIA
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            0,
            1f
        ).apply {
            topMargin = dp(12)
            bottomMargin = dp(12)
        }
    }
    container.addView(mediaView)

    val headerRow = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
    }
    val iconView = ImageView(context).apply {
        tag = TAG_NATIVE_ICON
        layoutParams = LinearLayout.LayoutParams(dp(44), dp(44)).apply {
            marginEnd = dp(12)
        }
        scaleType = ImageView.ScaleType.CENTER_CROP
    }
    val headlineView = TextView(context).apply {
        tag = TAG_NATIVE_HEADLINE
        textSize = 17f
        setTypeface(null, Typeface.BOLD)
        setTextColor(AndroidColor.WHITE)
        maxLines = 2
        ellipsize = TextUtils.TruncateAt.END
        layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
    }
    headerRow.addView(iconView)
    headerRow.addView(headlineView)
    container.addView(headerRow)

    val bodyView = TextView(context).apply {
        tag = TAG_NATIVE_BODY
        textSize = 13f
        setTextColor(AndroidColor.parseColor("#C2CCDB"))
        maxLines = 3
        ellipsize = TextUtils.TruncateAt.END
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply {
            topMargin = dp(8)
            bottomMargin = dp(14)
        }
    }
    container.addView(bodyView)

    val ctaButton = AndroidButton(context).apply {
        tag = TAG_NATIVE_CTA
        textSize = 14f
        setTypeface(null, Typeface.BOLD)
        setTextColor(AndroidColor.parseColor("#042117"))
        background = GradientDrawable().apply {
            setColor(AndroidColor.parseColor("#1ED7A6"))
            cornerRadius = dp(14).toFloat()
        }
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            dp(48)
        )
    }
    container.addView(ctaButton)

    val swipeHint = TextView(context).apply {
        text = "Swipe up anytime to watch next clip"
        textSize = 11f
        gravity = Gravity.CENTER
        setTextColor(AndroidColor.parseColor("#8FA0B8"))
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply {
            topMargin = dp(12)
        }
    }
    container.addView(swipeHint)

    root.addView(container)
    root.mediaView = mediaView
    root.iconView = iconView
    root.headlineView = headlineView
    root.advertiserView = advertiserView
    root.bodyView = bodyView
    root.callToActionView = ctaButton
    return root
}

private fun bindNativeAdView(nativeAdView: NativeAdView, nativeAd: NativeAd) {
    if (nativeAdView.tag === nativeAd) return
    nativeAdView.tag = nativeAd
    (nativeAdView.findViewWithTag<TextView>(TAG_NATIVE_HEADLINE))?.text = nativeAd.headline.orEmpty()
    val bodyView = nativeAdView.findViewWithTag<TextView>(TAG_NATIVE_BODY)
    if (nativeAd.body.isNullOrBlank()) {
        bodyView?.visibility = View.GONE
    } else {
        bodyView?.visibility = View.VISIBLE
        bodyView?.text = nativeAd.body
    }
    val advertiserView = nativeAdView.findViewWithTag<TextView>(TAG_NATIVE_ADVERTISER)
    advertiserView?.text = nativeAd.advertiser ?: "Sponsored"

    val iconView = nativeAdView.findViewWithTag<ImageView>(TAG_NATIVE_ICON)
    if (nativeAd.icon != null) {
        iconView?.visibility = View.VISIBLE
        iconView?.setImageDrawable(nativeAd.icon?.drawable)
    } else {
        iconView?.visibility = View.GONE
    }

    val ctaButton = nativeAdView.findViewWithTag<AndroidButton>(TAG_NATIVE_CTA)
    if (nativeAd.callToAction.isNullOrBlank()) {
        ctaButton?.visibility = View.GONE
    } else {
        ctaButton?.visibility = View.VISIBLE
        ctaButton?.text = nativeAd.callToAction
    }

    runCatching {
        val mediaContent = nativeAd.mediaContent
        nativeAdView.mediaView?.mediaContent = mediaContent
        if (mediaContent != null && mediaContent.hasVideoContent()) {
            mediaContent.videoController.setVideoLifecycleCallbacks(
                object : VideoController.VideoLifecycleCallbacks() {}
            )
        }
        nativeAdView.setNativeAd(nativeAd)
    }
}

private const val TAG_FOLLOW_STARTIO_ICON = "follow_startio_icon"
private const val TAG_FOLLOW_STARTIO_TITLE = "follow_startio_title"
private const val TAG_FOLLOW_STARTIO_SUBTITLE = "follow_startio_subtitle"
private const val TAG_FOLLOW_STARTIO_CTA = "follow_startio_cta"

private fun buildFollowStartIoNativeView(context: Context): LinearLayout {
    val density = context.resources.displayMetrics.density
    fun dp(v: Int): Int = (v * density).toInt()

    val root = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        setPadding(dp(12), dp(12), dp(12), dp(12))
        layoutParams = ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
    }

    val iconView = ImageView(context).apply {
        tag = TAG_FOLLOW_STARTIO_ICON
        scaleType = ImageView.ScaleType.CENTER_CROP
        background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(AndroidColor.parseColor("#2A3548"))
            setStroke(dp(1), AndroidColor.parseColor("#FFD15C"))
        }
        clipToOutline = true
        layoutParams = LinearLayout.LayoutParams(dp(52), dp(52))
    }
    root.addView(iconView)

    val titleView = TextView(context).apply {
        tag = TAG_FOLLOW_STARTIO_TITLE
        textSize = 13f
        setTypeface(null, Typeface.BOLD)
        setTextColor(AndroidColor.WHITE)
        gravity = Gravity.CENTER
        maxLines = 1
        ellipsize = TextUtils.TruncateAt.END
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(6) }
    }
    root.addView(titleView)

    val subtitleView = TextView(context).apply {
        tag = TAG_FOLLOW_STARTIO_SUBTITLE
        textSize = 10f
        setTextColor(AndroidColor.parseColor("#FFD15C"))
        gravity = Gravity.CENTER
        maxLines = 1
        ellipsize = TextUtils.TruncateAt.END
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
    }
    root.addView(subtitleView)

    val ctaButton = AndroidButton(context).apply {
        tag = TAG_FOLLOW_STARTIO_CTA
        textSize = 11f
        setTypeface(null, Typeface.BOLD)
        setTextColor(AndroidColor.BLACK)
        setPadding(dp(8), dp(2), dp(8), dp(2))
        background = GradientDrawable().apply {
            setColor(AndroidColor.parseColor("#25F4EE"))
            cornerRadius = dp(6).toFloat()
        }
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            dp(30)
        ).apply { topMargin = dp(8) }
    }
    root.addView(ctaButton)
    return root
}

private fun bindFollowStartIoNativeView(container: LinearLayout, details: NativeAdDetails) {
    if (container.tag === details) return
    container.tag = details
    container.findViewWithTag<TextView>(TAG_FOLLOW_STARTIO_TITLE)?.text =
        details.title.orEmpty().ifBlank { "Sponsored" }
    container.findViewWithTag<TextView>(TAG_FOLLOW_STARTIO_SUBTITLE)?.text =
        "Ad • ${details.category?.takeIf { it.isNotBlank() } ?: "Partner"}"
    val iconView = container.findViewWithTag<ImageView>(TAG_FOLLOW_STARTIO_ICON)
    val bmp = details.imageBitmap ?: details.secondaryImageBitmap
    if (bmp != null) {
        iconView?.setImageBitmap(bmp)
    }
    val ctaButton = container.findViewWithTag<AndroidButton>(TAG_FOLLOW_STARTIO_CTA)
    ctaButton?.text = details.callToAction?.takeIf { it.isNotBlank() } ?: "Install"
    runCatching {
        val clickables = listOfNotNull<View>(ctaButton, iconView)
        if (clickables.isNotEmpty()) {
            details.registerViewForInteraction(container, clickables)
        } else {
            details.registerViewForInteraction(container)
        }
    }
}

private fun buildFollowAdMobNativeView(context: Context): NativeAdView {
    val density = context.resources.displayMetrics.density
    fun dp(v: Int): Int = (v * density).toInt()

    val root = NativeAdView(context).apply {
        layoutParams = ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
    }
    val container = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        setPadding(dp(12), dp(12), dp(12), dp(12))
        layoutParams = ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
    }
    val iconView = ImageView(context).apply {
        tag = TAG_FOLLOW_STARTIO_ICON
        scaleType = ImageView.ScaleType.CENTER_CROP
        background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(AndroidColor.parseColor("#2A3548"))
            setStroke(dp(1), AndroidColor.parseColor("#FFD15C"))
        }
        clipToOutline = true
        layoutParams = LinearLayout.LayoutParams(dp(52), dp(52))
    }
    container.addView(iconView)

    val titleView = TextView(context).apply {
        tag = TAG_FOLLOW_STARTIO_TITLE
        textSize = 13f
        setTypeface(null, Typeface.BOLD)
        setTextColor(AndroidColor.WHITE)
        gravity = Gravity.CENTER
        maxLines = 1
        ellipsize = TextUtils.TruncateAt.END
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(6) }
    }
    container.addView(titleView)

    val subtitleView = TextView(context).apply {
        tag = TAG_FOLLOW_STARTIO_SUBTITLE
        textSize = 10f
        setTextColor(AndroidColor.parseColor("#FFD15C"))
        gravity = Gravity.CENTER
        maxLines = 1
        ellipsize = TextUtils.TruncateAt.END
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
    }
    container.addView(subtitleView)

    val ctaButton = AndroidButton(context).apply {
        tag = TAG_FOLLOW_STARTIO_CTA
        textSize = 11f
        setTypeface(null, Typeface.BOLD)
        setTextColor(AndroidColor.BLACK)
        setPadding(dp(8), dp(2), dp(8), dp(2))
        background = GradientDrawable().apply {
            setColor(AndroidColor.parseColor("#25F4EE"))
            cornerRadius = dp(6).toFloat()
        }
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            dp(30)
        ).apply { topMargin = dp(8) }
    }
    container.addView(ctaButton)

    root.addView(container)
    root.iconView = iconView
    root.headlineView = titleView
    root.advertiserView = subtitleView
    root.callToActionView = ctaButton
    return root
}

private fun bindFollowAdMobNativeView(nativeAdView: NativeAdView, nativeAd: NativeAd) {
    if (nativeAdView.tag === nativeAd) return
    nativeAdView.tag = nativeAd
    nativeAdView.findViewWithTag<TextView>(TAG_FOLLOW_STARTIO_TITLE)?.text =
        nativeAd.headline.orEmpty().ifBlank { "Sponsored" }
    nativeAdView.findViewWithTag<TextView>(TAG_FOLLOW_STARTIO_SUBTITLE)?.text =
        "Ad • ${nativeAd.advertiser?.takeIf { it.isNotBlank() } ?: "Partner"}"
    val iconView = nativeAdView.findViewWithTag<ImageView>(TAG_FOLLOW_STARTIO_ICON)
    if (nativeAd.icon != null) {
        iconView?.setImageDrawable(nativeAd.icon?.drawable)
    }
    nativeAdView.findViewWithTag<AndroidButton>(TAG_FOLLOW_STARTIO_CTA)?.text =
        nativeAd.callToAction?.takeIf { it.isNotBlank() } ?: "Open"
    runCatching {
        nativeAdView.setNativeAd(nativeAd)
    }
}
