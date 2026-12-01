package com.example.ui.screens

import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ads.AdMobBanner
import com.example.data.model.AppConstants
import com.example.data.model.UserWallet
import com.example.data.model.WalletTransaction
import com.example.data.model.formatUsd
import com.example.data.security.SecurityStatus
import com.example.ui.components.GoldWalletCard
import com.example.ui.components.MetricGlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.SecurityBanner
import com.example.ui.components.TransactionRow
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

private data class QuickTaskShortcut(
    val tag: String,
    val title: String,
    val subtitle: String,
    val reward: String,
    val icon: ImageVector,
    val onClick: () -> Unit
)

@Composable
fun HomeScreen(
    wallet: UserWallet,
    todayDate: String,
    securityStatus: SecurityStatus,
    recentTransactions: List<WalletTransaction>,
    isBusy: Boolean,
    onDailyCheckIn: (Activity?) -> Unit,
    onWatchRewardedAd: (Activity?) -> Unit,
    onNavigateToEarn: () -> Unit,
    onNavigateToRefer: () -> Unit,
    onNavigateToWallet: () -> Unit
) {
    val activity = LocalContext.current as? Activity
    val todayEarned = wallet.effectiveTodayEarnedCents(todayDate)
    val checkedInToday = wallet.hasCheckedInToday(todayDate)
    val totalReferrals = wallet.level1Count + wallet.level2Count

    val quickTasks = listOf(
        QuickTaskShortcut(
            tag = "quick_task_watch_ad",
            title = "Watch Rewarded Ad",
            subtitle = "Watch full video ad for instant USD",
            reward = "+$0.05",
            icon = Icons.Rounded.PlayCircle,
            onClick = { onWatchRewardedAd(activity) }
        ),
        QuickTaskShortcut(
            tag = "quick_task_spin_wheel",
            title = "Spin & Win Wheel",
            subtitle = "${(AppConstants.MAX_SPINS_PER_DAY - wallet.effectiveSpinCountToday(todayDate)).coerceAtLeast(0L)} spins left today",
            reward = "Up to $0.15",
            icon = Icons.Rounded.Casino,
            onClick = onNavigateToEarn
        ),
        QuickTaskShortcut(
            tag = "quick_task_offers",
            title = "Complete Verified Offers",
            subtitle = "Quick surveys & partner missions",
            reward = "+$0.15–$0.35",
            icon = Icons.Rounded.TaskAlt,
            onClick = onNavigateToEarn
        ),
        QuickTaskShortcut(
            tag = "quick_task_refer",
            title = "Invite Friends (2-Tier)",
            subtitle = "Earn $0.50 Level 1 + $0.10 Level 2",
            reward = "+$0.50",
            icon = Icons.Rounded.GroupAdd,
            onClick = onNavigateToRefer
        )
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("home_screen")
    ) {
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Welcome back,",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SoftSlate
                        )
                        Text(
                            text = wallet.displayName,
                            style = MaterialTheme.typography.headlineMedium,
                            color = CrispWhite
                        )
                    }
                    Surface(
                        onClick = onNavigateToWallet,
                        shape = RoundedCornerShape(50),
                        color = GoldMutedContainer,
                        modifier = Modifier
                            .border(1.dp, ElectricGold.copy(alpha = 0.45f), RoundedCornerShape(50))
                            .testTag("home_withdraw_chip")
                    ) {
                        Text(
                            text = "Cash Out",
                            style = MaterialTheme.typography.labelLarge,
                            color = ElectricGold,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            item {
                GoldWalletCard(
                    wallet = wallet,
                    todayEarnedCents = todayEarned
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MetricGlassCard(
                        title = "Today's Earnings",
                        value = formatUsd(todayEarned),
                        subtitle = "Cap ${formatUsd(AppConstants.DAILY_EARN_LIMIT_CENTS)}/day",
                        accentColor = EmeraldGreen,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_today_earnings_card")
                    )
                    MetricGlassCard(
                        title = "Total Referrals",
                        value = totalReferrals.toString(),
                        subtitle = "L1: ${wallet.level1Count} • L2: ${wallet.level2Count}",
                        accentColor = ElectricGold,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_referrals_card")
                    )
                }
            }

            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, GlassBorder, RoundedCornerShape(20.dp)),
                    shape = RoundedCornerShape(20.dp),
                    color = NavySurfaceElevated
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(if (checkedInToday) EmeraldContainer else GoldMutedContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (checkedInToday) Icons.Rounded.CheckCircle else Icons.Rounded.CalendarToday,
                                contentDescription = "Daily check-in",
                                tint = if (checkedInToday) EmeraldGreen else ElectricGold
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Daily Check-in (+$0.10)",
                                style = MaterialTheme.typography.titleMedium,
                                color = CrispWhite
                            )
                            Text(
                                text = "Current streak: ${wallet.checkInStreak} days",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SoftSlate
                            )
                        }
                        Button(
                            onClick = { onDailyCheckIn(activity) },
                            enabled = !checkedInToday && !isBusy && !securityStatus.blockedFromEarning && wallet.activeAccount(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (checkedInToday) EmeraldContainer else ElectricGold,
                                contentColor = if (checkedInToday) EmeraldGreen else NavyBackground
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("home_daily_checkin_button")
                        ) {
                            Text(
                                text = if (checkedInToday) "Claimed" else "Check In",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            item {
                SecurityBanner(
                    wallet = wallet,
                    securityStatus = securityStatus
                )
            }

            item {
                SectionHeader(
                    title = "Quick Earn Tasks",
                    trailing = "View all"
                )
            }

            items(quickTasks, key = { it.tag }) { task ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, GlassBorder, RoundedCornerShape(18.dp))
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(enabled = !isBusy) { task.onClick() }
                        .testTag(task.tag),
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
                                .background(GoldMutedContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = task.icon,
                                contentDescription = task.title,
                                tint = ElectricGold
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = task.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = CrispWhite
                            )
                            Text(
                                text = task.subtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = SoftSlate
                            )
                        }
                        Text(
                            text = task.reward,
                            style = MaterialTheme.typography.labelLarge,
                            color = EmeraldGreen,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = SoftSlate
                        )
                    }
                }
            }

            if (recentTransactions.isNotEmpty()) {
                item {
                    SectionHeader(title = "Recent Activity")
                }
                items(recentTransactions.take(3), key = { it.id.ifBlank { it.title + it.createdAt } }) { tx ->
                    TransactionRow(tx = tx)
                }
            }

            item { Spacer(modifier = Modifier.height(4.dp)) }
        }

        // AdMob Banner Ad pinned at Home bottom
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(NavyBackground)
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            AdMobBanner()
        }
    }
}
