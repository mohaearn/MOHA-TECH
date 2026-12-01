package com.example.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.UserWallet
import com.example.data.model.WalletTransaction
import com.example.data.model.WithdrawalRequest
import com.example.data.model.formatUsd
import com.example.data.security.SecurityStatus
import com.example.ui.components.SectionHeader
import com.example.ui.components.SecurityBanner
import com.example.ui.components.StatusPill
import com.example.ui.components.TransactionRow
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.DangerRed
import com.example.ui.theme.ElectricGold
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GoldDeep
import com.example.ui.theme.GoldMutedContainer
import com.example.ui.theme.NavyBackground
import com.example.ui.theme.NavySurface
import com.example.ui.theme.NavySurfaceElevated
import com.example.ui.theme.SoftSlate

@Composable
fun ProfileScreen(
    wallet: UserWallet,
    securityStatus: SecurityStatus,
    transactions: List<WalletTransaction>,
    isAdminUser: Boolean,
    adminWithdrawals: List<WithdrawalRequest>,
    isBusy: Boolean,
    onAdminReview: (WithdrawalRequest, Boolean, String) -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    var showRulesDialog by remember { mutableStateOf(false) }
    var showSupportDialog by remember { mutableStateOf(false) }
    var showAllTransactions by remember { mutableStateOf(false) }
    var showAdminConsole by remember { mutableStateOf(false) }

    if (showRulesDialog) {
        AlertDialog(
            onDismissRequest = { showRulesDialog = false },
            containerColor = NavySurfaceElevated,
            title = {
                Text(stringResource(id = R.string.rules_title), color = ElectricGold)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        R.string.rule_1,
                        R.string.rule_2,
                        R.string.rule_3,
                        R.string.rule_4,
                        R.string.rule_5,
                        R.string.rule_6
                    ).forEach { res ->
                        Text(
                            text = stringResource(id = res),
                            style = MaterialTheme.typography.bodyMedium,
                            color = CrispWhite
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showRulesDialog = false }) {
                    Text("Understood", color = ElectricGold)
                }
            }
        )
    }

    if (showSupportDialog) {
        val supportEmail = stringResource(id = R.string.support_email)
        AlertDialog(
            onDismissRequest = { showSupportDialog = false },
            containerColor = NavySurfaceElevated,
            title = { Text("Hoo Birrii Support", color = ElectricGold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Need help with a payout, referral bonus, or account review?",
                        style = MaterialTheme.typography.bodyMedium,
                        color = CrispWhite
                    )
                    Text(
                        text = "Support Email: $supportEmail\nResponse SLA: 24 hours",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SoftSlate
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSupportDialog = false
                        val intent = Intent(Intent.ACTION_SENDTO).apply {
                            data = Uri.parse("mailto:$supportEmail")
                            putExtra(Intent.EXTRA_SUBJECT, "Hoo Birrii Support (${wallet.referralCode})")
                        }
                        try {
                            context.startActivity(intent)
                        } catch (_: Exception) {
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ElectricGold,
                        contentColor = NavyBackground
                    )
                ) {
                    Text("Email Support", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSupportDialog = false }) {
                    Text("Close", color = SoftSlate)
                }
            }
        )
    }

    if (showAdminConsole && isAdminUser) {
        AdminConsoleDialog(
            withdrawals = adminWithdrawals,
            isBusy = isBusy,
            onReview = onAdminReview,
            onDismiss = { showAdminConsole = false }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("profile_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, GlassBorder, RoundedCornerShape(22.dp)),
                shape = RoundedCornerShape(22.dp),
                color = NavySurfaceElevated
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!wallet.photoUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = wallet.photoUrl,
                            contentDescription = "User avatar",
                            modifier = Modifier
                                .size(62.dp)
                                .clip(CircleShape)
                                .border(2.dp, ElectricGold, CircleShape),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(62.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(ElectricGold, GoldDeep))),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = wallet.displayName.take(1).uppercase(),
                                style = MaterialTheme.typography.headlineMedium,
                                color = NavyBackground,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(wallet.displayName, style = MaterialTheme.typography.titleLarge, color = CrispWhite)
                        Text(wallet.email, style = MaterialTheme.typography.bodyMedium, color = SoftSlate)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatusPill(
                                label = "Balance ${formatUsd(wallet.balanceCents)}",
                                color = EmeraldGreen,
                                containerColor = EmeraldContainer
                            )
                            if (isAdminUser) {
                                StatusPill(
                                    label = "ADMIN",
                                    color = ElectricGold,
                                    containerColor = GoldMutedContainer
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            SecurityBanner(wallet = wallet, securityStatus = securityStatus)
        }

        if (isAdminUser) {
            item {
                val pendingCount = adminWithdrawals.count { it.status == "pending" }
                ProfileActionRow(
                    tag = "profile_admin_console_button",
                    icon = Icons.Rounded.AdminPanelSettings,
                    title = "Admin Payout Console",
                    subtitle = "$pendingCount pending withdrawal request(s)",
                    accentGold = true,
                    onClick = { showAdminConsole = true }
                )
            }
        }

        item {
            ProfileActionRow(
                tag = "profile_transactions_toggle",
                icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                title = "Transaction History",
                subtitle = "${transactions.size} ledger record(s) saved",
                onClick = { showAllTransactions = !showAllTransactions }
            )
        }

        item {
            ProfileActionRow(
                tag = "profile_rules_button",
                icon = Icons.Rounded.Gavel,
                title = "Terms & Platform Rules (Seera)",
                subtitle = "1-device policy, VPN ban, $5.00 min withdraw",
                onClick = { showRulesDialog = true }
            )
        }

        item {
            ProfileActionRow(
                tag = "profile_support_button",
                icon = Icons.Rounded.SupportAgent,
                title = "Support & Payout Help",
                subtitle = "24–72h withdrawal support desk",
                onClick = { showSupportDialog = true }
            )
        }

        item {
            SectionHeader(
                title = if (showAllTransactions) "All Transactions" else "Recent Transactions",
                trailing = if (showAllTransactions) "Showing all" else "Tap History to expand"
            )
        }

        val visibleTx = if (showAllTransactions) transactions else transactions.take(5)
        if (visibleTx.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, GlassBorder, RoundedCornerShape(16.dp)),
                    shape = RoundedCornerShape(16.dp),
                    color = NavySurface
                ) {
                    Text(
                        text = "No transactions recorded yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SoftSlate,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            }
        } else {
            items(visibleTx, key = { it.id.ifBlank { it.title + it.createdAt } }) { tx ->
                TransactionRow(tx = tx)
            }
        }

        item {
            OutlinedButton(
                onClick = onSignOut,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("profile_sign_out_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                    contentDescription = "Sign Out",
                    tint = DangerRed
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Sign Out", color = DangerRed, fontWeight = FontWeight.Bold)
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}

@Composable
private fun ProfileActionRow(
    tag: String,
    icon: ImageVector,
    title: String,
    subtitle: String,
    accentGold: Boolean = false,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                if (accentGold) ElectricGold.copy(alpha = 0.5f) else GlassBorder,
                RoundedCornerShape(18.dp)
            )
            .clip(RoundedCornerShape(18.dp))
            .clickable { onClick() }
            .testTag(tag),
        shape = RoundedCornerShape(18.dp),
        color = if (accentGold) GoldMutedContainer else NavySurface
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
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (accentGold) NavyBackground else NavySurfaceElevated),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = ElectricGold
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = CrispWhite)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = SoftSlate)
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = SoftSlate
            )
        }
    }
}
