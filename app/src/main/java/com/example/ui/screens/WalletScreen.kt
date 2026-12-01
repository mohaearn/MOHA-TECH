package com.example.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CurrencyBitcoin
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.AppConstants
import com.example.data.model.UserWallet
import com.example.data.model.WithdrawMethod
import com.example.data.model.WithdrawalRequest
import com.example.data.model.formatUsd
import com.example.data.security.SecurityStatus
import com.example.ui.components.SectionHeader
import com.example.ui.components.SecurityBanner
import com.example.ui.components.StatusPill
import com.example.ui.theme.CodeMonoStyle
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.DangerContainer
import com.example.ui.theme.DangerRed
import com.example.ui.theme.ElectricGold
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GoldMutedContainer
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
fun WalletScreen(
    wallet: UserWallet,
    securityStatus: SecurityStatus,
    withdrawals: List<WithdrawalRequest>,
    isBusy: Boolean,
    onSubmitWithdrawal: (String, WithdrawMethod, String, String) -> Unit
) {
    var selectedMethod by remember { mutableStateOf(WithdrawMethod.PAYPAL) }
    var fullName by remember { mutableStateOf(wallet.displayName) }
    var accountDetails by remember { mutableStateOf("") }
    var amountInput by remember { mutableStateOf("5.00") }

    val minProgress = (wallet.balanceCents.toFloat() / AppConstants.MIN_WITHDRAW_CENTS.toFloat())
        .coerceIn(0f, 1f)
    val eligibleToWithdraw = wallet.balanceCents >= AppConstants.MIN_WITHDRAW_CENTS &&
        wallet.activeAccount() && !securityStatus.blockedFromEarning

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("wallet_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "USD Wallet & Withdraw",
                style = MaterialTheme.typography.headlineLarge,
                color = CrispWhite
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Minimum withdrawal $5.00 USD • Processed in 24–72 hours.",
                style = MaterialTheme.typography.bodyMedium,
                color = SoftSlate
            )
        }

        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, ElectricGold.copy(alpha = 0.45f), RoundedCornerShape(22.dp)),
                shape = RoundedCornerShape(22.dp),
                color = NavySurfaceElevated
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "Available USD Balance",
                        style = MaterialTheme.typography.labelLarge,
                        color = SoftSlate
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = formatUsd(wallet.balanceCents),
                        style = MoneyHeroStyle,
                        color = ElectricGold
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Minimum Cash Out Goal ($5.00)",
                            style = MaterialTheme.typography.labelMedium,
                            color = SoftSlate
                        )
                        Text(
                            text = "${(minProgress * 100).toInt()}%",
                            style = CodeMonoStyle,
                            color = if (minProgress >= 1f) EmeraldGreen else ElectricGold
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { minProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(8.dp)),
                        color = if (minProgress >= 1f) EmeraldGreen else ElectricGold,
                        trackColor = Color.White.copy(alpha = 0.1f),
                        strokeCap = StrokeCap.Round
                    )
                }
            }
        }

        item {
            SecurityBanner(wallet = wallet, securityStatus = securityStatus)
        }

        item {
            SectionHeader(title = "Select Payout Method")
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                WithdrawMethod.entries.chunked(2).forEach { rowMethods ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowMethods.forEach { method ->
                            val selected = selectedMethod == method
                            val icon = when (method) {
                                WithdrawMethod.PAYPAL -> Icons.Rounded.Payments
                                WithdrawMethod.PAYONEER -> Icons.Rounded.AccountBalanceWallet
                                WithdrawMethod.USDT -> Icons.Rounded.CurrencyBitcoin
                                WithdrawMethod.BANK_TRANSFER -> Icons.Rounded.AccountBalance
                            }
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .border(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) ElectricGold else GlassBorder,
                                        shape = RoundedCornerShape(16.dp)
                                    )
                                    .clickable { selectedMethod = method }
                                    .testTag("method_${method.name.lowercase()}"),
                                shape = RoundedCornerShape(16.dp),
                                color = if (selected) GoldMutedContainer else NavySurface
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = method.displayName,
                                        tint = if (selected) ElectricGold else SoftSlate,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = method.displayName,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) ElectricGold else CrispWhite
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, GlassBorder, RoundedCornerShape(20.dp)),
                shape = RoundedCornerShape(20.dp),
                color = NavySurface
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Withdrawal Request Form",
                        style = MaterialTheme.typography.titleLarge,
                        color = CrispWhite
                    )

                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it.take(100) },
                        label = { Text("Full Name") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ElectricGold,
                            unfocusedBorderColor = GlassBorder,
                            focusedTextColor = CrispWhite,
                            unfocusedTextColor = CrispWhite,
                            focusedLabelColor = ElectricGold,
                            unfocusedLabelColor = SoftSlate
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("withdraw_fullname_input")
                    )

                    OutlinedTextField(
                        value = accountDetails,
                        onValueChange = { accountDetails = it.take(200) },
                        label = { Text(selectedMethod.accountHint) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ElectricGold,
                            unfocusedBorderColor = GlassBorder,
                            focusedTextColor = CrispWhite,
                            unfocusedTextColor = CrispWhite,
                            focusedLabelColor = ElectricGold,
                            unfocusedLabelColor = SoftSlate
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("withdraw_account_input")
                    )

                    OutlinedTextField(
                        value = amountInput,
                        onValueChange = { amountInput = it.take(12) },
                        label = { Text("Amount in USD (Min $5.00)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ElectricGold,
                            unfocusedBorderColor = GlassBorder,
                            focusedTextColor = ElectricGold,
                            unfocusedTextColor = ElectricGold,
                            focusedLabelColor = ElectricGold,
                            unfocusedLabelColor = SoftSlate
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("withdraw_amount_input")
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("5.00" to "$5", "10.00" to "$10", "25.00" to "$25").forEach { (amt, label) ->
                            FilterChip(
                                selected = amountInput == amt,
                                onClick = { amountInput = amt },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = GoldMutedContainer,
                                    selectedLabelColor = ElectricGold
                                )
                            )
                        }
                        FilterChip(
                            selected = false,
                            onClick = {
                                val maxStr = String.format(Locale.US, "%.2f", wallet.balanceCents / 100.0)
                                amountInput = maxStr
                            },
                            label = { Text("Max") }
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(NavySurfaceElevated)
                            .padding(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = ElectricGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Withdrawals require Admin review and settle within 24–72 hours.",
                            style = MaterialTheme.typography.labelMedium,
                            color = SoftSlate
                        )
                    }

                    Button(
                        onClick = {
                            onSubmitWithdrawal(fullName, selectedMethod, accountDetails, amountInput)
                        },
                        enabled = eligibleToWithdraw && !isBusy,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElectricGold,
                            contentColor = NavyBackground
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("withdraw_submit_button")
                    ) {
                        Text(
                            text = if (wallet.balanceCents < AppConstants.MIN_WITHDRAW_CENTS) {
                                "Need ${formatUsd(AppConstants.MIN_WITHDRAW_CENTS - wallet.balanceCents)} more to withdraw"
                            } else {
                                "Request USD Withdrawal"
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        item {
            SectionHeader(
                title = "Withdrawal Requests",
                trailing = "${withdrawals.size} total"
            )
        }

        if (withdrawals.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, GlassBorder, RoundedCornerShape(16.dp)),
                    shape = RoundedCornerShape(16.dp),
                    color = NavySurface
                ) {
                    Text(
                        text = "No withdrawal requests yet. Reach $5.00 USD to cash out.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SoftSlate,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            }
        } else {
            items(withdrawals, key = { it.id }) { wd ->
                val (statusColor, statusContainer) = when (wd.status) {
                    "approved" -> EmeraldGreen to EmeraldContainer
                    "rejected" -> DangerRed to DangerContainer
                    else -> WarningAmber to WarningContainer
                }
                val dateStr = wd.createdAt?.toDate()?.let {
                    SimpleDateFormat("MMM dd, yyyy", Locale.US).format(it)
                } ?: "Pending"

                Surface(
                    modifier = Modifier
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
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${wd.method} • ${wd.fullName}",
                                style = MaterialTheme.typography.titleMedium,
                                color = CrispWhite
                            )
                            Text(
                                text = "${wd.accountDetails} • $dateStr",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SoftSlate
                            )
                            if (!wd.adminNote.isNullOrBlank()) {
                                Text(
                                    text = "Admin: ${wd.adminNote}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = statusColor
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = formatUsd(wd.amountCents),
                                style = CodeMonoStyle,
                                color = ElectricGold,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            StatusPill(
                                label = wd.status.replaceFirstChar { it.uppercase() },
                                color = statusColor,
                                containerColor = statusContainer
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}
