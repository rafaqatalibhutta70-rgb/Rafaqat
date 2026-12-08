package com.rafaqat.tok.ui.profile

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CurrencyRupee
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.rafaqat.tok.config.PlayStoreLinkHelper
import com.rafaqat.tok.config.RafaqatTokConfig
import com.rafaqat.tok.data.model.AdsConfig
import com.rafaqat.tok.data.model.RafaqatUser
import com.rafaqat.tok.data.model.ReferralInviteItem
import com.rafaqat.tok.data.model.RemoteConfigGate
import com.rafaqat.tok.data.model.VideoPost
import com.rafaqat.tok.data.model.WithdrawRequestItem
import com.rafaqat.tok.data.repository.formatCount
import com.rafaqat.tok.ui.components.InlineSponsoredAdCard
import com.rafaqat.tok.ui.theme.AuroraAmberGold
import com.rafaqat.tok.ui.theme.AuroraBorderSlate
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MonetizationSheet(
    userProfile: RafaqatUser,
    userVideos: List<VideoPost>,
    withdrawRequests: List<WithdrawRequestItem> = emptyList(),
    referrals: List<ReferralInviteItem> = emptyList(),
    adsConfig: AdsConfig = AdsConfig(),
    onApplyMonetization: ((Result<Unit>) -> Unit) -> Unit,
    onClaimInviteCode: (String, (Result<String>) -> Unit) -> Unit = { _, _ -> },
    onSubmitWithdraw: (amountPkr: Long, method: String, phone: String, title: String, onComplete: (Result<Unit>) -> Unit) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val publicVideos = remember(userVideos) { userVideos.filter { !it.isPrivate } }
    val followersCount = userProfile.followersCount
    val totalLikes = remember(userProfile.totalLikes, publicVideos) {
        maxOf(userProfile.totalLikes, publicVideos.sumOf { it.likesCount })
    }
    val totalViews = remember(publicVideos) { publicVideos.sumOf { it.viewsCount } }

    val followersOk = followersCount >= RafaqatTokConfig.MONETIZE_MIN_FOLLOWERS
    val likesOk = totalLikes >= RafaqatTokConfig.MONETIZE_MIN_LIKES
    val viewsOk = totalViews >= RafaqatTokConfig.MONETIZE_MIN_VIEWS
    val verifiedInvitesCount = remember(userProfile.verifiedInvitesCount, referrals) {
        maxOf(
            userProfile.verifiedInvitesCount,
            referrals.count { it.status.equals("verified", ignoreCase = true) }.toLong()
        )
    }
    val invitesOk = verifiedInvitesCount >= RafaqatTokConfig.MONETIZE_MIN_INVITES
    val isEligible = followersOk && likesOk && viewsOk && invitesOk
    val isMonetized = userProfile.monetizeStatus == "active"
    val isPendingReview = userProfile.monetizeStatus == "pending"
    val isRejected = userProfile.monetizeStatus == "rejected"
    val hasPendingWithdraw = remember(withdrawRequests) {
        withdrawRequests.any { it.status.equals("pending", ignoreCase = true) }
    }
    val unsettledViews = remember(totalViews, userProfile.monetizeSyncedViews, isMonetized) {
        if (!isMonetized) 0L
        else (totalViews - userProfile.monetizeSyncedViews).coerceAtLeast(0L)
    }
    val estimatedUnsettledPkr = remember(unsettledViews, adsConfig.creatorPer1000ViewsPkr) {
        (unsettledViews * adsConfig.creatorPer1000ViewsPkr) / 1_000L
    }

    var isApplying by remember { mutableStateOf(false) }
    var inviteCodeInput by remember { mutableStateOf("") }
    var isClaimingInvite by remember { mutableStateOf(false) }
    var selectedMethod by remember { mutableStateOf("EasyPaisa") }
    var accountPhone by remember { mutableStateOf("") }
    var accountTitle by remember { mutableStateOf(userProfile.displayName) }
    var amountInput by remember {
        mutableStateOf(
            userProfile.monetizeBalancePkr
                .coerceAtLeast(RafaqatTokConfig.MONETIZE_MIN_WITHDRAW_PKR)
                .toString()
        )
    }
    var isWithdrawing by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = TikTokDarkSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .imePadding()
                .padding(horizontal = 16.dp)
                .testTag("monetization_bottom_sheet")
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
                            .background(TikTokLiveGreen.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.CurrencyRupee,
                            contentDescription = "Creator Monetization",
                            tint = TikTokLiveGreen,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Creator Partner Program",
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
                    .heightIn(max = 540.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 1. Separate Monetization Balance Card (PKR Only - Not Coins)
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = TikTokElevatedSurface),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(
                            1.dp,
                            if (isMonetized) TikTokLiveGreen.copy(alpha = 0.5f) else TikTokDividerGray
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Verified Withdraw Balance", color = TikTokMutedGray, fontSize = 12.sp)
                                Surface(
                                    color = when {
                                        isMonetized -> TikTokLiveGreen.copy(alpha = 0.2f)
                                        isPendingReview -> TikTokVipGold.copy(alpha = 0.2f)
                                        isRejected -> TikTokRed.copy(alpha = 0.2f)
                                        isEligible -> TikTokCyan.copy(alpha = 0.2f)
                                        else -> TikTokCardGray
                                    },
                                    shape = RoundedCornerShape(20.dp)
                                ) {
                                    Text(
                                        text = when {
                                            isMonetized -> "Monetization Active"
                                            isPendingReview -> "Pending Admin Review"
                                            isRejected -> "Rejected • Re-apply"
                                            isEligible -> "Eligible to Apply"
                                            else -> "Requirements Pending"
                                        },
                                        color = when {
                                            isMonetized -> TikTokLiveGreen
                                            isPendingReview -> TikTokVipGold
                                            isRejected -> TikTokRed
                                            isEligible -> TikTokCyan
                                            else -> TikTokMutedGray
                                        },
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            Text(
                                text = "Rs. ${userProfile.monetizeBalancePkr} PKR",
                                color = TikTokLiveGreen,
                                fontSize = 28.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Separate from Coins • Ad Revenue Pool (${adsConfig.creatorSharePercent}% Creator / ${adsConfig.adminSharePercent}% Admin) • Min Withdraw Rs. ${formatCount(RafaqatTokConfig.MONETIZE_MIN_WITHDRAW_PKR)}.",
                                color = TikTokWhite.copy(alpha = 0.78f),
                                fontSize = 12.sp
                            )

                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                color = TikTokDarkSurface,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "Live Ad Revenue Share (1 Ad / ${adsConfig.feedAdInterval} Videos = ${adsConfig.feedAdsPer1000Videos} Ads per 1K Views)",
                                        color = TikTokCyan,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (adsConfig.adRatePer1000AdsPkr > 0L) {
                                        Text(
                                            text = "1,000 Views: Creator Rs. ${adsConfig.creatorPer1000ViewsPkr} (${adsConfig.creatorSharePercent}%) • Admin Rs. ${adsConfig.adminPer1000ViewsPkr} (${adsConfig.adminSharePercent}%)",
                                            color = TikTokWhite,
                                            fontSize = 11.sp
                                        )
                                        Text(
                                            text = "1M Views: Creator Rs. ${adsConfig.creatorPer1MViewsPkr} • Admin Rs. ${adsConfig.adminPer1MViewsPkr}",
                                            color = TikTokMutedGray,
                                            fontSize = 11.sp
                                        )
                                    } else {
                                        Text(
                                            text = "Zero-Loss Pool Active: Earnings settle strictly from verified Ad revenue (0 out-of-pocket risk).",
                                            color = TikTokMutedGray,
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                            }

                            if (isMonetized) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Lifetime Settled: Rs. ${userProfile.monetizeLifetimeEarnedPkr}",
                                        color = TikTokCyan,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "Pending Payout: Rs. ${userProfile.monetizePendingWithdrawPkr}",
                                        color = TikTokVipGold,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                if (unsettledViews > 0L) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = if (adsConfig.adRatePer1000AdsPkr > 0L) {
                                            "Unsettled unique views: ${formatCount(unsettledViews)} (Est. ~Rs. $estimatedUnsettledPkr pending Admin settlement)"
                                        } else {
                                            "Unsettled unique views: ${formatCount(unsettledViews)} (Credited when Admin settles monthly Ad pool)"
                                        },
                                        color = TikTokMutedGray,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                    }
                }

                // 2. Monetization Eligibility Requirements (500 Followers, 5,000 Likes, 40,000 Views, 3 Verified Invites)
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = TikTokElevatedSurface),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, TikTokDividerGray),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("monetize_eligibility_card")
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "Monetization Eligibility Criteria",
                                color = TikTokWhite,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Complete all 4 real milestones to apply for PKR monetization:",
                                color = TikTokMutedGray,
                                fontSize = 12.sp
                            )
                            Spacer(modifier = Modifier.height(12.dp))

                            EligibilityCriterionRow(
                                icon = Icons.Default.Group,
                                title = "Real Followers",
                                current = followersCount,
                                target = RafaqatTokConfig.MONETIZE_MIN_FOLLOWERS
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            EligibilityCriterionRow(
                                icon = Icons.Default.Favorite,
                                title = "Total Real Likes",
                                current = totalLikes,
                                target = RafaqatTokConfig.MONETIZE_MIN_LIKES
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            EligibilityCriterionRow(
                                icon = Icons.Default.Visibility,
                                title = "Total Real Views",
                                current = totalViews,
                                target = RafaqatTokConfig.MONETIZE_MIN_VIEWS
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            EligibilityCriterionRow(
                                icon = Icons.Default.GroupAdd,
                                title = "Verified Active Invites (1+ Public Clip)",
                                current = verifiedInvitesCount,
                                target = RafaqatTokConfig.MONETIZE_MIN_INVITES
                            )

                            if (!isMonetized) {
                                Spacer(modifier = Modifier.height(14.dp))
                                Button(
                                    enabled = isEligible && !isApplying && !isPendingReview,
                                    onClick = {
                                        isApplying = true
                                        onApplyMonetization { _ ->
                                            isApplying = false
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isPendingReview) TikTokVipGold else TikTokLiveGreen,
                                        disabledContainerColor = TikTokCardGray
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("apply_monetization_button")
                                ) {
                                    Text(
                                        text = when {
                                            isApplying -> "Verifying & Submitting..."
                                            isPendingReview -> "Pending Admin Verification"
                                            isEligible && isRejected -> "Re-apply for Monetization"
                                            isEligible -> "Apply for Monetization (Admin Review)"
                                            else -> "Reach 500 Followers, 5K Likes, 40K Views & 3 Invites"
                                        },
                                        color = if (isEligible && !isApplying && !isPendingReview) Color.Black else TikTokMutedGray,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                    }
                }

                // 2B. Invite 3 Active Creators Program (Anti-cheat Verified Referrals)
                item {
                    val myInviteCode = userProfile.inviteCode.ifBlank { "VBZ-CREATOR" }
                    val inviteShareUrl = PlayStoreLinkHelper.buildPlayStoreInviteUrl(myInviteCode)
                    Card(
                        colors = CardDefaults.cardColors(containerColor = TikTokElevatedSurface),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(
                            1.dp,
                            if (invitesOk) AuroraEmerald.copy(alpha = 0.55f) else AuroraBorderSlate
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("invite_3_creators_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.GroupAdd,
                                        contentDescription = "Invite 3 Creators",
                                        tint = AuroraEmerald,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Invite 3 Creators -> Monetize",
                                        color = AuroraIvory,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Surface(
                                    color = if (invitesOk) AuroraEmerald.copy(alpha = 0.2f) else AuroraAmberGold.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text(
                                        text = "${verifiedInvitesCount}/${RafaqatTokConfig.MONETIZE_MIN_INVITES} Active",
                                        color = if (invitesOk) AuroraEmerald else AuroraAmberGold,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            Text(
                                text = "Share your APKPure link & invite code — when friends download Vibza from APKPure, enter your code, and upload 1 clip, your referral verifies automatically.",
                                color = TikTokMutedGray,
                                fontSize = 11.5.sp,
                                lineHeight = 16.sp
                            )

                            Surface(
                                color = TikTokDarkSurface,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, AuroraBorderSlate),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("Your Vibza Invite Code", color = TikTokMutedGray, fontSize = 10.5.sp)
                                            Text(
                                                text = myInviteCode,
                                                fontFamily = OutfitFontFamily,
                                                color = AuroraIvory,
                                                fontSize = 18.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.testTag("my_invite_code_text")
                                            )
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedButton(
                                                onClick = {
                                                    try {
                                                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                                        if (clipboard != null) {
                                                            clipboard.setPrimaryClip(ClipData.newPlainText("Vibza APKPure Invite", inviteShareUrl))
                                                            Toast.makeText(context, "APKPure referral link copied!", Toast.LENGTH_SHORT).show()
                                                        } else {
                                                            Toast.makeText(context, "Clipboard unavailable on this device.", Toast.LENGTH_SHORT).show()
                                                        }
                                                    } catch (_: Throwable) {
                                                        Toast.makeText(context, "Could not copy invite link.", Toast.LENGTH_SHORT).show()
                                                    }
                                                },
                                                border = BorderStroke(1.dp, TikTokCyan.copy(alpha = 0.6f)),
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier.testTag("copy_invite_code_button")
                                            ) {
                                                Icon(Icons.Default.ContentCopy, contentDescription = "Copy Link", tint = TikTokCyan, modifier = Modifier.size(15.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Copy Link", color = TikTokCyan, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                            }
                                            Button(
                                                onClick = {
                                                    try {
                                                        val shareText = "Download Vibza on APKPure & join with my invite code $myInviteCode:\n$inviteShareUrl"
                                                        val intent = Intent(Intent.ACTION_SEND).apply {
                                                            type = "text/plain"
                                                            putExtra(Intent.EXTRA_TEXT, shareText)
                                                        }
                                                        context.startActivity(
                                                            Intent.createChooser(intent, "Share APKPure Invite").apply {
                                                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                            }
                                                        )
                                                    } catch (_: Throwable) {
                                                        Toast.makeText(context, "Unable to open share dialog.", Toast.LENGTH_SHORT).show()
                                                    }
                                                },
                                                colors = ButtonDefaults.buttonColors(containerColor = AuroraEmerald),
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier.testTag("share_invite_link_button")
                                            ) {
                                                Icon(Icons.Default.Share, contentDescription = "Share Invite", tint = Color(0xFF042117), modifier = Modifier.size(15.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Invite", color = Color(0xFF042117), fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                    Text(
                                        text = "APKPure link: $inviteShareUrl",
                                        color = TikTokCyan.copy(alpha = 0.85f),
                                        fontSize = 10.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.testTag("play_store_invite_url_text")
                                    )
                                }
                            }

                            if (referrals.isNotEmpty()) {
                                Text(
                                    text = "Invited Creators (${referrals.size})",
                                    color = AuroraIvory,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                referrals.take(6).forEach { refItem ->
                                    val isVerifiedInvite = refItem.status.equals("verified", ignoreCase = true)
                                    Surface(
                                        color = TikTokCardGray,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                AsyncImage(
                                                    model = ImageRequest.Builder(context)
                                                        .data(refItem.inviteeAvatar.ifBlank { null })
                                                        .crossfade(true)
                                                        .build(),
                                                    contentDescription = refItem.inviteeUsername,
                                                    modifier = Modifier
                                                        .size(30.dp)
                                                        .clip(CircleShape)
                                                        .background(TikTokDarkSurface)
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = refItem.inviteeName.ifBlank { "@${refItem.inviteeUsername}" },
                                                        color = AuroraIvory,
                                                        fontSize = 12.5.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = "@${refItem.inviteeUsername}",
                                                        color = TikTokMutedGray,
                                                        fontSize = 10.5.sp,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                            Surface(
                                                color = if (isVerifiedInvite) AuroraEmerald.copy(alpha = 0.2f) else AuroraAmberGold.copy(alpha = 0.16f),
                                                shape = RoundedCornerShape(10.dp)
                                            ) {
                                                Text(
                                                    text = if (isVerifiedInvite) "Verified Active" else "Pending (Upload 1 Clip)",
                                                    color = if (isVerifiedInvite) AuroraEmerald else AuroraAmberGold,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            if (userProfile.referredByUid.isBlank()) {
                                Surface(
                                    color = TikTokDarkSurface,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "Invited by a friend? Enter their code",
                                            color = AuroraIvory,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            OutlinedTextField(
                                                value = inviteCodeInput,
                                                onValueChange = { inviteCodeInput = it.uppercase().take(16) },
                                                placeholder = { Text("VBZ-XXXXXX", color = TikTokMutedGray) },
                                                singleLine = true,
                                                colors = OutlinedTextFieldDefaults.colors(
                                                    focusedTextColor = TikTokWhite,
                                                    unfocusedTextColor = TikTokWhite,
                                                    focusedBorderColor = AuroraEmerald,
                                                    unfocusedBorderColor = TikTokDividerGray
                                                ),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("claim_invite_code_input")
                                            )
                                            Button(
                                                enabled = inviteCodeInput.trim().isNotBlank() && !isClaimingInvite,
                                                onClick = {
                                                    isClaimingInvite = true
                                                    onClaimInviteCode(inviteCodeInput.trim()) { res ->
                                                        isClaimingInvite = false
                                                        res.onSuccess {
                                                            inviteCodeInput = ""
                                                        }
                                                    }
                                                },
                                                colors = ButtonDefaults.buttonColors(containerColor = TikTokCyan),
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier
                                                    .height(48.dp)
                                                    .testTag("claim_invite_code_button")
                                            ) {
                                                Text(
                                                    text = if (isClaimingInvite) "..." else "Apply",
                                                    color = Color.Black,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 12.sp
                                                )
                                            }
                                        }
                                    }
                                }
                            } else {
                                Surface(
                                    color = AuroraEmerald.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Joined via creator invite code ${userProfile.referredByCode}",
                                        color = AuroraEmerald,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // 3. Cash Out / Withdraw Form (EasyPaisa / JazzCash - Monetize PKR Only)
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = TikTokElevatedSurface),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, TikTokDividerGray),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Withdraw Monetize Earnings (PKR)",
                                color = TikTokWhite,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Minimum withdrawal: Rs. ${RafaqatTokConfig.MONETIZE_MIN_WITHDRAW_PKR} PKR via EasyPaisa / JazzCash",
                                color = TikTokMutedGray,
                                fontSize = 12.sp
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                PaymentOptionChip(
                                    name = "EasyPaisa",
                                    isSelected = selectedMethod == "EasyPaisa",
                                    onClick = { selectedMethod = "EasyPaisa" },
                                    modifier = Modifier.weight(1f)
                                )
                                PaymentOptionChip(
                                    name = "JazzCash",
                                    isSelected = selectedMethod == "JazzCash",
                                    onClick = { selectedMethod = "JazzCash" },
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            OutlinedTextField(
                                value = amountInput,
                                onValueChange = { input ->
                                    amountInput = input.filter { it.isDigit() }
                                },
                                label = { Text("Withdraw Amount (PKR)") },
                                placeholder = { Text("3000", color = TikTokMutedGray) },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = TikTokWhite,
                                    unfocusedTextColor = TikTokWhite,
                                    focusedBorderColor = TikTokCyan,
                                    unfocusedBorderColor = TikTokDividerGray
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )

                            OutlinedTextField(
                                value = accountPhone,
                                onValueChange = { input ->
                                    accountPhone = input.filter { it.isDigit() }.take(11)
                                },
                                label = { Text("$selectedMethod Mobile Number") },
                                placeholder = { Text("03001234567", color = TikTokMutedGray) },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = TikTokWhite,
                                    unfocusedTextColor = TikTokWhite,
                                    focusedBorderColor = TikTokCyan,
                                    unfocusedBorderColor = TikTokDividerGray
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )

                            OutlinedTextField(
                                value = accountTitle,
                                onValueChange = { accountTitle = it },
                                label = { Text("Account Title / Full Name") },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = TikTokWhite,
                                    unfocusedTextColor = TikTokWhite,
                                    focusedBorderColor = TikTokCyan,
                                    unfocusedBorderColor = TikTokDividerGray
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )

                            Button(
                                enabled = !isWithdrawing && isMonetized && !hasPendingWithdraw,
                                onClick = {
                                    val requestedAmount = amountInput.toLongOrNull() ?: 0L
                                    val cleanPhone = accountPhone.filter { it.isDigit() }
                                    val cleanTitle = accountTitle.trim()
                                    when {
                                        RemoteConfigGate.current.isAppBlocked || RemoteConfigGate.current.disableRechargeAndWithdraw -> {
                                            Toast.makeText(context, "Withdrawals are temporarily paused by admin.", Toast.LENGTH_SHORT).show()
                                        }
                                        hasPendingWithdraw -> {
                                            Toast.makeText(context, "You already have a pending withdrawal under review.", Toast.LENGTH_SHORT).show()
                                        }
                                        requestedAmount < RafaqatTokConfig.MONETIZE_MIN_WITHDRAW_PKR -> {
                                            Toast.makeText(context, "Minimum withdrawal is Rs. ${RafaqatTokConfig.MONETIZE_MIN_WITHDRAW_PKR} PKR", Toast.LENGTH_SHORT).show()
                                        }
                                        userProfile.monetizeBalancePkr < requestedAmount -> {
                                            Toast.makeText(context, "Insufficient Verified Balance (Rs. ${userProfile.monetizeBalancePkr})", Toast.LENGTH_SHORT).show()
                                        }
                                        !Regex("^03\\d{9}$").matches(cleanPhone) -> {
                                            Toast.makeText(context, "Enter valid 11-digit number (03XXXXXXXXX)", Toast.LENGTH_SHORT).show()
                                        }
                                        cleanTitle.length < 3 -> {
                                            Toast.makeText(context, "Enter valid account title / full name", Toast.LENGTH_SHORT).show()
                                        }
                                        else -> {
                                            isWithdrawing = true
                                            onSubmitWithdraw(requestedAmount, selectedMethod, cleanPhone, cleanTitle) { res ->
                                                isWithdrawing = false
                                                res.onSuccess {
                                                    accountPhone = ""
                                                }
                                            }
                                        }
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = TikTokCyan,
                                    disabledContainerColor = TikTokCardGray
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("submit_withdraw_button")
                            ) {
                                Text(
                                    text = when {
                                        isWithdrawing -> "Submitting..."
                                        hasPendingWithdraw -> "Pending Withdraw Under Review"
                                        !isMonetized -> "Admin Monetization Approval Required"
                                        else -> "Request PKR Withdrawal (Min Rs. 3,000)"
                                    },
                                    color = if (isMonetized && !isWithdrawing && !hasPendingWithdraw) Color.Black else TikTokMutedGray,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                }

                // 4. Withdraw History
                if (withdrawRequests.isNotEmpty()) {
                    item {
                        Text(
                            text = "Recent Withdraw History",
                            color = TikTokWhite,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    itemsIndexed(withdrawRequests.take(10), key = { idx, req -> "wd_${idx}_${req.id}" }) { _, req ->
                        WithdrawHistoryRow(req)
                    }
                }

                item {
                    InlineSponsoredAdCard(
                        adsConfig = adsConfig,
                        slotIndex = 3,
                        placementLabel = "Monetization Partner Ad"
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
private fun EligibilityCriterionRow(
    icon: ImageVector,
    title: String,
    current: Long,
    target: Long
) {
    val met = current >= target
    val progress = (current.toFloat() / target.toFloat()).coerceIn(0f, 1f)
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (met) Icons.Default.CheckCircle else icon,
                    contentDescription = title,
                    tint = if (met) TikTokLiveGreen else TikTokCyan,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(title, color = TikTokWhite, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
            Text(
                text = "${formatCount(current)} / ${formatCount(target)}",
                color = if (met) TikTokLiveGreen else TikTokWhite,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = { progress },
            color = if (met) TikTokLiveGreen else TikTokRed,
            trackColor = TikTokCardGray,
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(4.dp))
        )
    }
}

@Composable
private fun PaymentOptionChip(
    name: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) TikTokCyan.copy(alpha = 0.2f) else TikTokDarkSurface
        ),
        border = if (isSelected) BorderStroke(1.5.dp, TikTokCyan) else BorderStroke(1.dp, TikTokDividerGray),
        shape = RoundedCornerShape(10.dp),
        modifier = modifier.clickable { onClick() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Default.Payments,
                contentDescription = name,
                tint = if (isSelected) TikTokCyan else TikTokWhite,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = name,
                color = if (isSelected) TikTokCyan else TikTokWhite,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun WithdrawHistoryRow(req: WithdrawRequestItem) {
    val dateStr = remember(req.timestamp) {
        if (req.timestamp <= 0L) "Pending"
        else try {
            SimpleDateFormat("dd MMM, hh:mm a", Locale.US).format(Date(req.timestamp))
        } catch (_: Exception) {
            "Recently"
        }
    }
    val statusColor = when (req.status.lowercase()) {
        "approved", "paid", "completed" -> TikTokLiveGreen
        "rejected", "declined" -> TikTokRed
        else -> TikTokVipGold
    }
    Card(
        colors = CardDefaults.cardColors(containerColor = TikTokCardGray),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Rs. ${req.amount} PKR • ${req.method}",
                    color = TikTokWhite,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${req.accountInfo} • $dateStr",
                    color = TikTokMutedGray,
                    fontSize = 11.sp
                )
            }
            Surface(
                color = statusColor.copy(alpha = 0.18f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = req.status.uppercase(),
                    color = statusColor,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}
