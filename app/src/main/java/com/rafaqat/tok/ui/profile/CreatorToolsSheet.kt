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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rafaqat.tok.data.model.AdsConfig
import com.rafaqat.tok.data.model.RafaqatUser
import com.rafaqat.tok.data.model.VideoPost
import com.rafaqat.tok.data.repository.formatCount
import com.rafaqat.tok.ui.components.InlineSponsoredAdCard
import com.rafaqat.tok.ui.theme.AuroraBorderSlate
import com.rafaqat.tok.ui.theme.AuroraCardSurface
import com.rafaqat.tok.ui.theme.AuroraEmerald
import com.rafaqat.tok.ui.theme.AuroraIvory
import com.rafaqat.tok.ui.theme.AuroraMidnightSurface
import com.rafaqat.tok.ui.theme.OutfitFontFamily
import com.rafaqat.tok.ui.theme.TikTokCardGray
import com.rafaqat.tok.ui.theme.TikTokCyan
import com.rafaqat.tok.ui.theme.TikTokDarkSurface
import com.rafaqat.tok.ui.theme.TikTokElevatedSurface
import com.rafaqat.tok.ui.theme.TikTokLiveGreen
import com.rafaqat.tok.ui.theme.TikTokMutedGray
import com.rafaqat.tok.ui.theme.TikTokRed
import com.rafaqat.tok.ui.theme.TikTokVipGold
import com.rafaqat.tok.ui.theme.TikTokWhite

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreatorToolsSheet(
    userProfile: RafaqatUser = RafaqatUser(),
    userVideos: List<VideoPost> = emptyList(),
    profileViewsCount: Int = 0,
    adsConfig: AdsConfig = AdsConfig(),
    onOpenWallet: () -> Unit = {},
    onOpenBooster: () -> Unit = {},
    onOpenMonetization: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Insights", "Credits & Payouts")

    val totalVideoViews = remember(userVideos) { userVideos.sumOf { it.viewsCount } }
    val totalVideoLikes = remember(userProfile.totalLikes, userVideos) {
        maxOf(userProfile.totalLikes, userVideos.sumOf { it.likesCount })
    }
    val totalComments = remember(userVideos) { userVideos.sumOf { it.commentsCount } }
    val totalSaves = remember(userVideos) { userVideos.sumOf { it.savesCount } }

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
                .testTag("creator_tools_bottom_sheet")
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
                            .clip(RoundedCornerShape(12.dp))
                            .background(AuroraEmerald.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Analytics,
                            contentDescription = "Channel Analytics",
                            tint = AuroraEmerald,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Channel Analytics",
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

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = AuroraCardSurface,
                border = BorderStroke(1.dp, AuroraBorderSlate),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    tabs.forEachIndexed { index, title ->
                        val isSelected = selectedTab == index
                        Surface(
                            onClick = { selectedTab = index },
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) AuroraEmerald else Color.Transparent,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(vertical = 9.dp)
                            ) {
                                Text(
                                    text = title,
                                    fontFamily = OutfitFontFamily,
                                    color = if (isSelected) Color(0xFF042117) else TikTokMutedGray,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(420.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (selectedTab) {
                    0 -> {
                        item {
                            Text(
                                text = "Creator Overview (Live Firestore)",
                                color = TikTokWhite,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                MetricCard(
                                    title = "Video Views",
                                    value = formatCount(totalVideoViews),
                                    growth = "${userVideos.size} videos",
                                    modifier = Modifier.weight(1f)
                                )
                                MetricCard(
                                    title = "Profile Views",
                                    value = formatCount(profileViewsCount),
                                    growth = "Real visitors",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                MetricCard(
                                    title = "Followers",
                                    value = formatCount(userProfile.followersCount),
                                    growth = "${formatCount(userProfile.followingCount)} following",
                                    modifier = Modifier.weight(1f)
                                )
                                MetricCard(
                                    title = "Total Likes",
                                    value = formatCount(totalVideoLikes),
                                    growth = "${formatCount(totalComments)} comments",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = TikTokElevatedSurface),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.TrendingUp, contentDescription = null, tint = TikTokCyan, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Video Engagement", color = TikTokWhite, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "Saves: ${formatCount(totalSaves)} • Comments: ${formatCount(totalComments)}",
                                        color = TikTokMutedGray,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                    }
                    1 -> {
                        // 1. Coin Tasks & Booster (No Cash Withdraw)
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = TikTokElevatedSurface),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text("Coins Balance (For 24h Boosters)", color = TikTokMutedGray, fontSize = 12.sp)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "${formatCount(userProfile.coinsBalance)} Coins",
                                        color = TikTokVipGold,
                                        fontSize = 26.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Earn 50 Coins per video (max 3/day = 150 Coins). Spend 1,000 Coins to boost all profile videos for 24h.",
                                        color = TikTokWhite.copy(alpha = 0.8f),
                                        fontSize = 12.sp
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Button(
                                            onClick = {
                                                onDismiss()
                                                onOpenWallet()
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = TikTokRed),
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Coin Tasks", color = TikTokWhite, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                        Button(
                                            onClick = {
                                                onDismiss()
                                                onOpenBooster()
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = TikTokCyan),
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("24h Booster", color = Color.Black, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }

                        // 2. Creator Monetization (Separate PKR Balance)
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = TikTokCardGray),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text("Creator Monetization (PKR Cash)", color = TikTokMutedGray, fontSize = 12.sp)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Rs. ${userProfile.monetizeBalancePkr} PKR",
                                        color = TikTokLiveGreen,
                                        fontSize = 24.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "70% Creator / 30% Admin Ad Share • Requires 500 followers, 5K likes, 40K views & 3 active invites. Min Rs. ${com.rafaqat.tok.config.RafaqatTokConfig.MONETIZE_MIN_WITHDRAW_PKR} withdraw.",
                                        color = TikTokWhite.copy(alpha = 0.8f),
                                        fontSize = 12.sp
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Button(
                                        onClick = {
                                            onDismiss()
                                            onOpenMonetization()
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = TikTokLiveGreen),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Open Monetization & Withdraw", color = Color.Black, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
                item {
                    InlineSponsoredAdCard(
                        adsConfig = adsConfig,
                        slotIndex = if (selectedTab == 0) 4 else 5,
                        placementLabel = "Creator Tools Ad"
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
private fun MetricCard(
    title: String,
    value: String,
    growth: String,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = AuroraCardSurface),
        border = BorderStroke(0.8.dp, AuroraBorderSlate),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(title, color = TikTokMutedGray, fontSize = 11.sp)
            Spacer(modifier = Modifier.height(4.dp))
            Text(value, fontFamily = OutfitFontFamily, color = AuroraIvory, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(2.dp))
            Text(growth, color = AuroraEmerald, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}
