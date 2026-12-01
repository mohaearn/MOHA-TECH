package com.example.ui.screens

import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PlayCircleFilled
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AppConstants
import com.example.data.model.PartnerOffer
import com.example.data.model.UserWallet
import com.example.data.model.formatUsd
import com.example.data.security.SecurityStatus
import com.example.ui.components.SectionHeader
import com.example.ui.components.SecurityBanner
import com.example.ui.components.SpinWheelDialog
import com.example.ui.components.StatusPill
import com.example.ui.theme.CodeMonoStyle
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.ElectricGold
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GoldMutedContainer
import com.example.ui.theme.NavyBackground
import com.example.ui.theme.NavySurface
import com.example.ui.theme.NavySurfaceElevated
import com.example.ui.theme.SoftSlate
import com.example.ui.theme.WarningAmber

@Composable
fun EarnScreen(
    wallet: UserWallet,
    todayDate: String,
    securityStatus: SecurityStatus,
    offers: List<PartnerOffer>,
    isBusy: Boolean,
    isRewardedAdLoading: Boolean,
    onWatchRewardedAd: (Activity?) -> Unit,
    onDailyCheckIn: (Activity?) -> Unit,
    onSpinComplete: (Activity?, Long) -> Unit,
    onCompleteOffer: (Activity?, PartnerOffer) -> Unit
) {
    val activity = LocalContext.current as? Activity
    val todayEarned = wallet.effectiveTodayEarnedCents(todayDate)
    val dailyRatio = (todayEarned.toFloat() / AppConstants.DAILY_EARN_LIMIT_CENTS.toFloat())
        .coerceIn(0f, 1f)
    val checkedInToday = wallet.hasCheckedInToday(todayDate)
    val spinsRemaining = (AppConstants.MAX_SPINS_PER_DAY - wallet.effectiveSpinCountToday(todayDate))
        .coerceAtLeast(0L)
    val canEarn = wallet.activeAccount() && !securityStatus.blockedFromEarning && !isBusy &&
        todayEarned < AppConstants.DAILY_EARN_LIMIT_CENTS

    var showSpinDialog by remember { mutableStateOf(false) }
    var activeOfferDialog by remember { mutableStateOf<PartnerOffer?>(null) }

    if (showSpinDialog) {
        SpinWheelDialog(
            spinsRemaining = spinsRemaining,
            onDismiss = { showSpinDialog = false },
            onSpinComplete = { cents ->
                onSpinComplete(activity, cents)
            }
        )
    }

    activeOfferDialog?.let { offer ->
        AlertDialog(
            onDismissRequest = { activeOfferDialog = null },
            containerColor = NavySurfaceElevated,
            title = {
                Text(
                    text = offer.title,
                    color = ElectricGold,
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = offer.subtitle,
                        color = SoftSlate,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    offer.steps.forEachIndexed { idx, step ->
                        Row(verticalAlignment = Alignment.Top) {
                            Text(
                                text = "${idx + 1}. ",
                                color = EmeraldGreen,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = step,
                                color = CrispWhite,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        activeOfferDialog = null
                        onCompleteOffer(activity, offer)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldGreen,
                        contentColor = NavyBackground
                    ),
                    modifier = Modifier.testTag("confirm_offer_button")
                ) {
                    Text("Claim +${formatUsd(offer.rewardCents)}", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { activeOfferDialog = null }) {
                    Text("Cancel", color = SoftSlate)
                }
            }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("earn_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "Earn Real USD",
                style = MaterialTheme.typography.headlineLarge,
                color = CrispWhite
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Watch rewarded ads, spin daily, and complete verified tasks.",
                style = MaterialTheme.typography.bodyMedium,
                color = SoftSlate
            )
        }

        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, GlassBorder, RoundedCornerShape(20.dp)),
                shape = RoundedCornerShape(20.dp),
                color = NavySurface
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Daily Earning Limit (Rule 5)",
                            style = MaterialTheme.typography.titleMedium,
                            color = CrispWhite
                        )
                        Text(
                            text = "${formatUsd(todayEarned)} / ${formatUsd(AppConstants.DAILY_EARN_LIMIT_CENTS)}",
                            style = CodeMonoStyle,
                            color = if (dailyRatio >= 1f) WarningAmber else ElectricGold
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { dailyRatio },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(8.dp)),
                        color = if (dailyRatio >= 1f) WarningAmber else EmeraldGreen,
                        trackColor = Color.White.copy(alpha = 0.1f),
                        strokeCap = StrokeCap.Round
                    )
                }
            }
        }

        item {
            SecurityBanner(wallet = wallet, securityStatus = securityStatus)
        }

        // 1. Watch AdMob Rewarded Ad (+$0.05)
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(NavySurfaceElevated, GoldMutedContainer)
                        )
                    )
                    .border(1.dp, ElectricGold.copy(alpha = 0.5f), RoundedCornerShape(22.dp))
                    .padding(18.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusPill(
                            label = "AdMob Rewarded",
                            color = ElectricGold,
                            containerColor = GoldMutedContainer
                        )
                        Text(
                            text = "+$0.05 USD",
                            style = CodeMonoStyle,
                            color = EmeraldGreen,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "Watch Full Video Ad",
                        style = MaterialTheme.typography.titleLarge,
                        color = CrispWhite
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "You must watch the complete ad to unlock +$0.05 USD. Revenue is shared directly with members.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SoftSlate
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Button(
                        onClick = { onWatchRewardedAd(activity) },
                        enabled = canEarn && !isRewardedAdLoading,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElectricGold,
                            contentColor = NavyBackground
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("earn_watch_ad_button")
                    ) {
                        if (isRewardedAdLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = NavyBackground,
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Loading Ad...", fontWeight = FontWeight.Bold)
                        } else {
                            Icon(Icons.Rounded.PlayCircleFilled, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Watch Ad & Earn +$0.05", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // 2. Daily Check-in (+$0.10) & 3. Spin Wheel
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .border(1.dp, GlassBorder, RoundedCornerShape(20.dp)),
                    shape = RoundedCornerShape(20.dp),
                    color = NavySurface
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(EmeraldContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CalendarToday,
                                contentDescription = "Daily Check-in",
                                tint = EmeraldGreen,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("Daily Check-in", style = MaterialTheme.typography.titleMedium, color = CrispWhite)
                        Text("+$0.10 • Streak ${wallet.checkInStreak}d", style = MaterialTheme.typography.bodyMedium, color = EmeraldGreen)
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = { onDailyCheckIn(activity) },
                            enabled = canEarn && !checkedInToday,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldGreen,
                                contentColor = NavyBackground
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("earn_checkin_button")
                        ) {
                            Text(if (checkedInToday) "Done" else "Claim", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .border(1.dp, GlassBorder, RoundedCornerShape(20.dp)),
                    shape = RoundedCornerShape(20.dp),
                    color = NavySurface
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(GoldMutedContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Casino,
                                contentDescription = "Spin Wheel",
                                tint = ElectricGold,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("Spin Wheel", style = MaterialTheme.typography.titleMedium, color = CrispWhite)
                        Text("Up to $0.15 • $spinsRemaining left", style = MaterialTheme.typography.bodyMedium, color = ElectricGold)
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = { showSpinDialog = true },
                            enabled = canEarn && spinsRemaining > 0L,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ElectricGold,
                                contentColor = NavyBackground
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("earn_spin_button")
                        ) {
                            Text(if (spinsRemaining > 0L) "Spin" else "Maxed", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        item {
            SectionHeader(
                title = "Complete Offers",
                trailing = "${offers.count { !wallet.completedOfferIds.contains(it.id) }} available"
            )
        }

        items(offers, key = { it.id }) { offer ->
            val completed = wallet.completedOfferIds.contains(offer.id)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, GlassBorder, RoundedCornerShape(18.dp)),
                shape = RoundedCornerShape(18.dp),
                color = NavySurface
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (completed) EmeraldContainer else NavySurfaceElevated),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (completed) Icons.Rounded.CheckCircle else Icons.Rounded.TaskAlt,
                            contentDescription = offer.title,
                            tint = if (completed) EmeraldGreen else ElectricGold
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(offer.title, style = MaterialTheme.typography.titleMedium, color = CrispWhite)
                        Text(offer.subtitle, style = MaterialTheme.typography.bodyMedium, color = SoftSlate)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { activeOfferDialog = offer },
                        enabled = canEarn && !completed,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (completed) EmeraldContainer else ElectricGold,
                            contentColor = if (completed) EmeraldGreen else NavyBackground
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("offer_btn_${offer.id}")
                    ) {
                        Text(
                            text = if (completed) "Done" else "+${formatUsd(offer.rewardCents)}",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}
