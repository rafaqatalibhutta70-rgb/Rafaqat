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
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Videocam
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rafaqat.tok.config.RafaqatTokConfig
import com.rafaqat.tok.data.model.AdsConfig
import com.rafaqat.tok.data.model.DailyTaskProgress
import com.rafaqat.tok.data.model.RafaqatUser
import com.rafaqat.tok.ui.components.InlineSponsoredAdCard
import com.rafaqat.tok.ui.theme.AuroraEmerald
import com.rafaqat.tok.ui.theme.AuroraIvory
import com.rafaqat.tok.ui.theme.OutfitFontFamily
import com.rafaqat.tok.ui.theme.TikTokCardGray
import com.rafaqat.tok.ui.theme.TikTokCyan
import com.rafaqat.tok.ui.theme.TikTokDarkSurface
import com.rafaqat.tok.ui.theme.TikTokDividerGray
import com.rafaqat.tok.ui.theme.TikTokElevatedSurface
import com.rafaqat.tok.ui.theme.TikTokLiveGreen
import com.rafaqat.tok.ui.theme.TikTokMutedGray
import com.rafaqat.tok.ui.theme.TikTokRed
import com.rafaqat.tok.ui.theme.TikTokVipGold
import com.rafaqat.tok.ui.theme.TikTokWhite

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WalletBalanceSheet(
    userProfile: RafaqatUser,
    dailyTaskProgress: DailyTaskProgress = DailyTaskProgress(),
    adsConfig: AdsConfig = AdsConfig(),
    onUploadVideoClick: () -> Unit = {},
    onWatchRewardedAd: () -> Unit = {},
    onOpenBooster: () -> Unit = {},
    onOpenMonetization: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val currentCoins = userProfile.coinsBalance
    val rewardedCount = dailyTaskProgress.uploadRewardCount.coerceIn(0, RafaqatTokConfig.DAILY_UPLOAD_REWARD_LIMIT)
    val earnedToday = dailyTaskProgress.uploadCoinsToday.coerceIn(0L, 150L)
    val taskProgress = rewardedCount.toFloat() / RafaqatTokConfig.DAILY_UPLOAD_REWARD_LIMIT.toFloat()
    val isCapComplete = rewardedCount >= RafaqatTokConfig.DAILY_UPLOAD_REWARD_LIMIT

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
                .testTag("wallet_balance_bottom_sheet")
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
                            .background(TikTokVipGold.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.AccountBalanceWallet,
                            contentDescription = "Coin Tasks & Balance",
                            tint = TikTokVipGold,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Studio Credits & Tasks",
                        fontFamily = OutfitFontFamily,
                        color = AuroraIvory,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = TikTokWhite
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 520.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 1. Coins Balance Card (Booster Only - No Withdraw)
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = TikTokElevatedSurface),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, TikTokVipGold.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Your Coins Balance", color = TikTokMutedGray, fontSize = 12.sp)
                                Surface(
                                    color = TikTokVipGold.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(20.dp)
                                ) {
                                    Text(
                                        text = "Booster Only",
                                        color = TikTokVipGold,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.MonetizationOn,
                                    contentDescription = null,
                                    tint = TikTokVipGold,
                                    modifier = Modifier.size(30.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "$currentCoins Coins",
                                    color = TikTokVipGold,
                                    fontSize = 28.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Coins cannot be withdrawn to cash. Use 1,000 Coins to boost all your profile videos for 24 hours.",
                                color = TikTokWhite.copy(alpha = 0.78f),
                                fontSize = 12.sp,
                                lineHeight = 17.sp
                            )
                        }
                    }
                }

                // 2. Daily Upload Coin Task (50 Coins x Max 3/day = 150 Coins)
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = TikTokElevatedSurface),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, TikTokDividerGray),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("daily_upload_task_card")
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = if (isCapComplete) Icons.Default.CheckCircle else Icons.Default.Videocam,
                                        contentDescription = null,
                                        tint = if (isCapComplete) TikTokLiveGreen else TikTokRed,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Daily Video Upload Task",
                                        color = TikTokWhite,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Surface(
                                    color = TikTokCyan.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text(
                                        text = "+50 Coins / video",
                                        color = TikTokCyan,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "$rewardedCount / 3 Rewarded Videos Today",
                                    color = TikTokWhite,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "$earnedToday / 150 Coins",
                                    color = TikTokVipGold,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            LinearProgressIndicator(
                                progress = { taskProgress },
                                color = if (isCapComplete) TikTokLiveGreen else TikTokVipGold,
                                trackColor = TikTokCardGray,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp))
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            Text(
                                text = if (isCapComplete) {
                                    "Daily 150 Coins completed! You can still upload unlimited extra videos today — new coin rewards reset tomorrow (PKT)."
                                } else {
                                    "Earn 50 Coins per public video up to 3 videos/day (150 Coins/day). Video uploads are unlimited!"
                                },
                                color = TikTokMutedGray,
                                fontSize = 12.sp,
                                lineHeight = 17.sp
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            Button(
                                onClick = {
                                    onDismiss()
                                    onUploadVideoClick()
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isCapComplete) TikTokCardGray else TikTokRed
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("task_upload_video_button")
                            ) {
                                Text(
                                    text = if (isCapComplete) "Upload More Videos" else "Upload Video (+50 Coins)",
                                    color = TikTokWhite,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // 2B. Watch Short Ad for +25 Credits (AdMob Rewarded)
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = TikTokElevatedSurface),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, AuroraEmerald.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(AuroraEmerald.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PlayCircle,
                                        contentDescription = "Watch Rewarded Ad",
                                        tint = AuroraEmerald,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "Watch Short Ad",
                                        fontFamily = OutfitFontFamily,
                                        color = TikTokWhite,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Earn +${com.rafaqat.tok.config.AdMobConfig.REWARDED_AD_COINS_BONUS} Bonus Credits",
                                        color = AuroraEmerald,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = onWatchRewardedAd,
                                colors = ButtonDefaults.buttonColors(containerColor = AuroraEmerald),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .height(40.dp)
                                    .testTag("wallet_watch_rewarded_ad_button")
                            ) {
                                Text(
                                    text = "+25",
                                    color = Color(0xFF042117),
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 12.5.sp
                                )
                            }
                        }
                    }
                }

                // 3. Quick Option to Open 24h Booster
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = TikTokElevatedSurface),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, TikTokCyan.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.RocketLaunch,
                                    contentDescription = null,
                                    tint = TikTokCyan,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "24h Spotlight Boost",
                                    fontFamily = OutfitFontFamily,
                                    color = TikTokWhite,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Spend 1,000 Credits to spotlight every public clip on your channel for 24 hours in the Discover feed.",
                                color = TikTokMutedGray,
                                fontSize = 12.sp,
                                lineHeight = 17.sp
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = {
                                    onDismiss()
                                    onOpenBooster()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = TikTokCyan),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("wallet_open_booster_button")
                            ) {
                                Text(
                                    text = "Open 24h Booster (1,000 Coins)",
                                    color = Color.Black,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // 4. Quick Info for Separate Cash Monetization
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = TikTokCardGray),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Creator Partner Program?",
                                    fontFamily = OutfitFontFamily,
                                    color = TikTokWhite,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "EasyPaisa / JazzCash payouts are available in the Creator Partner Program.",
                                    color = TikTokMutedGray,
                                    fontSize = 11.sp
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = {
                                    onDismiss()
                                    onOpenMonetization()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = AuroraEmerald),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.height(38.dp)
                            ) {
                                Text(
                                    text = "Partner",
                                    color = Color(0xFF042117),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                item {
                    InlineSponsoredAdCard(
                        adsConfig = adsConfig,
                        slotIndex = 1,
                        placementLabel = "Coins & Tasks Ad"
                    )
                }

                item {
                    Spacer(modifier = Modifier.height(20.dp))
                }
            }
        }
    }
}
