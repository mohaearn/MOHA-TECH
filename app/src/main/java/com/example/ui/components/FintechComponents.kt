package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.GppBad
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppConstants
import com.example.data.model.UserWallet
import com.example.data.model.WalletTransaction
import com.example.data.model.formatUsd
import com.example.data.security.SecurityStatus
import com.example.ui.theme.CodeMonoStyle
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.DangerContainer
import com.example.ui.theme.DangerRed
import com.example.ui.theme.ElectricGold
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GoldBorder
import com.example.ui.theme.GoldDeep
import com.example.ui.theme.GoldShimmerLight
import com.example.ui.theme.MoneyCardStyle
import com.example.ui.theme.MoneyHeroStyle
import com.example.ui.theme.NavyBackground
import com.example.ui.theme.NavySurface
import com.example.ui.theme.NavySurfaceElevated
import com.example.ui.theme.SoftSlate
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningContainer
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun GoldWalletCard(
    wallet: UserWallet,
    todayEarnedCents: Long,
    modifier: Modifier = Modifier
) {
    val balanceAnimated by animateFloatAsState(
        targetValue = wallet.balanceCents.toFloat(),
        animationSpec = tween(durationMillis = 450),
        label = "balance_anim"
    )
    val dailyRatio = (todayEarnedCents.toFloat() / AppConstants.DAILY_EARN_LIMIT_CENTS.toFloat())
        .coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .border(
                width = 1.2.dp,
                brush = Brush.linearGradient(listOf(ElectricGold, GoldDeep, EmeraldGreen.copy(alpha = 0.6f))),
                shape = RoundedCornerShape(24.dp)
            )
            .testTag("gold_wallet_card")
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_wallet_mesh),
            contentDescription = "Gold wallet metallic backdrop",
            modifier = Modifier
                .matchParentSize()
                .alpha(0.45f),
            contentScale = ContentScale.Crop
        )

        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.linearGradient(
                        listOf(
                            NavySurfaceElevated.copy(alpha = 0.85f),
                            NavyBackground.copy(alpha = 0.90f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "HOO BIRRII USD WALLET",
                        style = MaterialTheme.typography.labelSmall,
                        color = GoldShimmerLight,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = wallet.referralCode,
                        style = CodeMonoStyle,
                        color = SoftSlate
                    )
                }

                StatusPill(
                    label = if (wallet.activeAccount()) "Verified USD" else "Restricted",
                    color = if (wallet.activeAccount()) EmeraldGreen else DangerRed,
                    containerColor = if (wallet.activeAccount()) EmeraldContainer else DangerContainer
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = formatUsd(balanceAnimated.toLong()),
                style = MoneyHeroStyle,
                color = ElectricGold,
                modifier = Modifier.testTag("wallet_balance_text")
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Lifetime earned: ${formatUsd(wallet.totalEarnedCents)}  •  Withdrawn: ${formatUsd(wallet.totalWithdrawnCents)}",
                style = MaterialTheme.typography.bodyMedium,
                color = SoftSlate
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Daily Earning Limit",
                    style = MaterialTheme.typography.labelMedium,
                    color = SoftSlate
                )
                Text(
                    text = "${formatUsd(todayEarnedCents)} / ${formatUsd(AppConstants.DAILY_EARN_LIMIT_CENTS)}",
                    style = CodeMonoStyle,
                    color = if (dailyRatio >= 1f) WarningAmber else CrispWhite
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            LinearProgressIndicator(
                progress = { dailyRatio },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(8.dp)),
                color = if (dailyRatio >= 1f) WarningAmber else EmeraldGreen,
                trackColor = Color.White.copy(alpha = 0.12f),
                strokeCap = StrokeCap.Round
            )
        }
    }
}

@Composable
fun MetricGlassCard(
    title: String,
    value: String,
    subtitle: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .border(1.dp, GlassBorder, RoundedCornerShape(18.dp)),
        shape = RoundedCornerShape(18.dp),
        color = NavySurface
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = SoftSlate,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = value,
                style = MoneyCardStyle,
                color = accentColor,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = SoftSlate,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun SecurityBanner(
    wallet: UserWallet,
    securityStatus: SecurityStatus,
    modifier: Modifier = Modifier
) {
    val isBanned = !wallet.activeAccount()
    val vpnBlocked = securityStatus.vpnActive
    val isEmulatorPreview = securityStatus.emulatorDetected && securityStatus.debugPreviewBypass

    val (bg, border, icon, title, msg, tint) = when {
        isBanned -> Sextuple(
            DangerContainer, DangerRed, Icons.Rounded.GppBad,
            "Account Restricted",
            wallet.banReason ?: "Multiple accounts or Seera violation detected.",
            DangerRed
        )
        vpnBlocked -> Sextuple(
            DangerContainer, DangerRed, Icons.Rounded.WarningAmber,
            "VPN Detected (Rule 2)",
            "Disable your VPN connection to claim rewards or submit withdrawals.",
            DangerRed
        )
        isEmulatorPreview -> Sextuple(
            WarningContainer, WarningAmber, Icons.Rounded.Security,
            "Device Integrity Notice",
            "Emulator environment detected (Debug Preview allowed; production APK enforces Rule 2).",
            WarningAmber
        )
        else -> Sextuple(
            EmeraldContainer, EmeraldGreen.copy(alpha = 0.45f), Icons.Rounded.VerifiedUser,
            "Security Shield Active",
            "1-Device Lock verified • No VPN detected • Payouts eligible",
            EmeraldGreen
        )
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(16.dp))
            .padding(14.dp)
            .testTag("security_shield_banner"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = tint
            )
            Text(
                text = msg,
                style = MaterialTheme.typography.bodyMedium,
                color = CrispWhite.copy(alpha = 0.88f)
            )
        }
    }
}

@Composable
fun StatusPill(
    label: String,
    color: Color,
    containerColor: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(containerColor)
            .border(1.dp, color.copy(alpha = 0.4f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
fun TransactionRow(
    tx: WalletTransaction,
    modifier: Modifier = Modifier
) {
    val dateStr = tx.createdAt?.toDate()?.let {
        SimpleDateFormat("MMM dd, HH:mm", Locale.US).format(it)
    } ?: "Just now"

    val statusColor = when (tx.status) {
        "completed", "approved" -> EmeraldGreen
        "pending" -> WarningAmber
        else -> DangerRed
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, GlassBorder, RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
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
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(
                        if (tx.credit) EmeraldContainer else GoldBorder.copy(alpha = 0.18f)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (tx.credit) Icons.Rounded.ArrowDownward else Icons.Rounded.ArrowUpward,
                    contentDescription = if (tx.credit) "Credit" else "Debit",
                    tint = if (tx.credit) EmeraldGreen else ElectricGold,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tx.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = CrispWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "$dateStr • ${tx.status.replaceFirstChar { it.uppercase() }}",
                    style = MaterialTheme.typography.labelSmall,
                    color = statusColor
                )
            }

            Text(
                text = "${if (tx.credit) "+" else "-"}${formatUsd(tx.amountCents)}",
                style = CodeMonoStyle,
                color = if (tx.credit) EmeraldGreen else ElectricGold,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    trailing: String? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = CrispWhite
        )
        if (trailing != null) {
            Text(
                text = trailing,
                style = MaterialTheme.typography.labelMedium,
                color = ElectricGold
            )
        }
    }
}

private data class Sextuple<A, B, C, D, E, F>(
    val a: A,
    val b: B,
    val c: C,
    val d: D,
    val e: E,
    val f: F
)
