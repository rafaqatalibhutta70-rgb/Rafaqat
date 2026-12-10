package com.rafaqat.tok.ui.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rafaqat.tok.config.RafaqatTokConfig
import com.rafaqat.tok.data.model.AdsConfig
import com.rafaqat.tok.data.model.RafaqatUser
import com.rafaqat.tok.data.model.VideoPost
import com.rafaqat.tok.data.repository.formatCount
import com.rafaqat.tok.ui.components.InlineSponsoredAdCard
import com.rafaqat.tok.ui.theme.AuroraIvory
import com.rafaqat.tok.ui.theme.OutfitFontFamily
import com.rafaqat.tok.ui.theme.TikTokCardGray
import com.rafaqat.tok.ui.theme.TikTokCyan
import com.rafaqat.tok.ui.theme.TikTokDarkSurface
import com.rafaqat.tok.ui.theme.TikTokDividerGray
import com.rafaqat.tok.ui.theme.TikTokElevatedSurface
import com.rafaqat.tok.ui.theme.TikTokLiveGreen
import com.rafaqat.tok.ui.theme.TikTokMutedGray
import com.rafaqat.tok.ui.theme.TikTokVipGold
import com.rafaqat.tok.ui.theme.TikTokWhite
import kotlinx.coroutines.delay
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileBoosterSheet(
    userProfile: RafaqatUser,
    userVideos: List<VideoPost>,
    adsConfig: AdsConfig = AdsConfig(),
    onActivateBooster: ((Result<Long>) -> Unit) -> Unit,
    onOpenCoinTasks: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var isActivating by remember { mutableStateOf(false) }

    val remainingMillis = (userProfile.boostExpiresAt - nowMillis).coerceAtLeast(0L)
    val isBoostActive = remainingMillis > 0L

    LaunchedEffect(userProfile.boostExpiresAt) {
        while (userProfile.boostExpiresAt > System.currentTimeMillis()) {
            nowMillis = System.currentTimeMillis()
            delay(1000L)
        }
        nowMillis = System.currentTimeMillis()
    }

    LaunchedEffect(isActivating) {
        if (isActivating) {
            delay(20_000L)
            isActivating = false
        }
    }

    val publicVideos = remember(userVideos) { userVideos.filter { !it.isPrivate } }
    val publicVideosCount = publicVideos.size
    val currentViews = remember(publicVideos) { publicVideos.sumOf { it.viewsCount } }
    val currentLikes = remember(userProfile.totalLikes, publicVideos) {
        maxOf(userProfile.totalLikes, publicVideos.sumOf { it.likesCount })
    }
    val extraViews = (currentViews - userProfile.boostBaselineViews).coerceAtLeast(0L)
    val extraLikes = (currentLikes - userProfile.boostBaselineLikes).coerceAtLeast(0L)
    val extraFollowers = (userProfile.followersCount - userProfile.boostBaselineFollowers).coerceAtLeast(0L)

    val coinsBalance = userProfile.coinsBalance
    val canAfford = coinsBalance >= RafaqatTokConfig.PROFILE_BOOSTER_COST_COINS
    val coinsProgress = (coinsBalance.toFloat() / RafaqatTokConfig.PROFILE_BOOSTER_COST_COINS.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)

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
                .testTag("profile_booster_bottom_sheet")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(TikTokCyan.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.RocketLaunch,
                            contentDescription = "24h Profile Booster",
                            tint = TikTokCyan,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "24h Spotlight Boost",
                        fontFamily = OutfitFontFamily,
                        color = AuroraIvory,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = TikTokWhite)
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 520.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 1. Live Boost Status Card
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = TikTokElevatedSurface),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(
                            1.5.dp,
                            if (isBoostActive) TikTokVipGold else TikTokDividerGray
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    if (isBoostActive) {
                                        Brush.linearGradient(
                                            listOf(
                                                TikTokVipGold.copy(alpha = 0.14f),
                                                TikTokCyan.copy(alpha = 0.10f)
                                            )
                                        )
                                    } else {
                                        Brush.linearGradient(listOf(TikTokElevatedSurface, TikTokElevatedSurface))
                                    }
                                )
                                .padding(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = if (isBoostActive) Icons.Default.Bolt else Icons.Default.Timer,
                                        contentDescription = null,
                                        tint = if (isBoostActive) TikTokVipGold else TikTokMutedGray,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (isBoostActive) "24h Boost is LIVE" else "Booster Ready",
                                        color = if (isBoostActive) TikTokVipGold else TikTokWhite,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Surface(
                                    color = if (isBoostActive) TikTokLiveGreen.copy(alpha = 0.2f) else TikTokCardGray,
                                    shape = RoundedCornerShape(20.dp)
                                ) {
                                    Text(
                                        text = if (isBoostActive) formatRemainingTime(remainingMillis) else "Inactive",
                                        color = if (isBoostActive) TikTokLiveGreen else TikTokMutedGray,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            if (isBoostActive) {
                                val boostProgress = (1f - (remainingMillis.toFloat() / RafaqatTokConfig.PROFILE_BOOSTER_DURATION_MILLIS.coerceAtLeast(1L).toFloat()))
                                    .coerceIn(0f, 1f)
                                LinearProgressIndicator(
                                    progress = { 1f - boostProgress },
                                    color = TikTokVipGold,
                                    trackColor = TikTokCardGray,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "All $publicVideosCount public clips + new uploads are spotlighted in the Discover feed!",
                                    color = TikTokWhite.copy(alpha = 0.9f),
                                    fontSize = 12.sp
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    BoostImpactBox("Extra Views", "+${formatCount(extraViews)}", Modifier.weight(1f))
                                    BoostImpactBox("Extra Likes", "+${formatCount(extraLikes)}", Modifier.weight(1f))
                                    BoostImpactBox("Followers", "+${formatCount(extraFollowers)}", Modifier.weight(1f))
                                }
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            Icons.Default.MonetizationOn,
                                            contentDescription = null,
                                            tint = TikTokVipGold,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "$coinsBalance / 1,000 Coins",
                                            color = TikTokVipGold,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Text(
                                        text = if (canAfford) "Ready!" else "${(1000L - coinsBalance).coerceAtLeast(0L)} needed",
                                        color = if (canAfford) TikTokLiveGreen else TikTokMutedGray,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                LinearProgressIndicator(
                                    progress = { coinsProgress },
                                    color = if (canAfford) TikTokLiveGreen else TikTokCyan,
                                    trackColor = TikTokCardGray,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                )
                            }
                        }
                    }
                }

                // 2. Booster Package Details & Activate Button
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = TikTokElevatedSurface),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, TikTokDividerGray),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "24-Hour Full Profile Mega Boost",
                                color = TikTokWhite,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(10.dp))

                            BoosterPerkRow("Boosts all $publicVideosCount public videos on your profile")
                            BoosterPerkRow("New videos uploaded in next 24h are also auto-boosted")
                            BoosterPerkRow("Priority placement in Discover feed + Spotlight badge")
                            BoosterPerkRow("Costs 1,000 Coins (Earned from daily video upload tasks)")

                            Spacer(modifier = Modifier.height(14.dp))

                            Button(
                                enabled = !isBoostActive && canAfford && !isActivating,
                                onClick = {
                                    isActivating = true
                                    onActivateBooster { _ ->
                                        isActivating = false
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = TikTokVipGold,
                                    disabledContainerColor = TikTokCardGray
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("activate_24h_booster_button")
                            ) {
                                Text(
                                    text = when {
                                        isActivating -> "Activating Boost..."
                                        isBoostActive -> "24h Boost Already Active"
                                        canAfford -> "Activate 24h Boost (1,000 Coins)"
                                        else -> "Need 1,000 Coins to Boost"
                                    },
                                    color = if (!isBoostActive && canAfford && !isActivating) Color.Black else TikTokMutedGray,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            if (!canAfford && !isBoostActive) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Button(
                                    onClick = {
                                        onDismiss()
                                        onOpenCoinTasks()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = TikTokCardGray),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(44.dp)
                                ) {
                                    Text(
                                        text = "Earn 50 Coins / Video in Daily Tasks",
                                        color = TikTokCyan,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    InlineSponsoredAdCard(
                        adsConfig = adsConfig,
                        slotIndex = 2,
                        placementLabel = "Profile Booster Ad"
                    )
                }

                item {
                    Spacer(modifier = Modifier.height(20.dp))
                }
            }
        }
    }
}

@Composable
private fun BoostImpactBox(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = TikTokDarkSurface.copy(alpha = 0.7f),
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, color = TikTokCyan, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Text(label, color = TikTokMutedGray, fontSize = 10.sp)
        }
    }
}

@Composable
private fun BoosterPerkRow(text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(vertical = 4.dp)
    ) {
        Icon(
            imageVector = Icons.Default.CheckCircle,
            contentDescription = null,
            tint = TikTokCyan,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = text, color = TikTokWhite.copy(alpha = 0.88f), fontSize = 12.sp)
    }
}

private fun formatRemainingTime(millis: Long): String {
    return runCatching {
        val totalSec = (millis / 1000L).coerceAtLeast(0L)
        val hrs = totalSec / 3600L
        val mins = (totalSec % 3600L) / 60L
        val secs = totalSec % 60L
        String.format(Locale.US, "%02dh %02dm %02ds", hrs, mins, secs)
    }.getOrDefault("24h 00m 00s")
}
