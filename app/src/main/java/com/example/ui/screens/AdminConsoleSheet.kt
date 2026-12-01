package com.example.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.model.WithdrawalRequest
import com.example.data.model.formatUsd
import com.example.ui.components.StatusPill
import com.example.ui.theme.CodeMonoStyle
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.DangerContainer
import com.example.ui.theme.DangerRed
import com.example.ui.theme.ElectricGold
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.NavyBackground
import com.example.ui.theme.NavySurface
import com.example.ui.theme.NavySurfaceElevated
import com.example.ui.theme.SoftSlate
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningContainer

@Composable
fun AdminConsoleDialog(
    withdrawals: List<WithdrawalRequest>,
    isBusy: Boolean,
    onReview: (WithdrawalRequest, Boolean, String) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, ElectricGold.copy(alpha = 0.45f), RoundedCornerShape(24.dp)),
            shape = RoundedCornerShape(24.dp),
            color = NavySurface
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Admin Payout Queue",
                        style = MaterialTheme.typography.titleLarge,
                        color = ElectricGold
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close admin console",
                            tint = SoftSlate
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                if (withdrawals.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No withdrawal requests found.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SoftSlate
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 420.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(withdrawals, key = { it.id }) { wd ->
                            val (statusColor, statusBg) = when (wd.status) {
                                "approved" -> EmeraldGreen to EmeraldContainer
                                "rejected" -> DangerRed to DangerContainer
                                else -> WarningAmber to WarningContainer
                            }
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, GlassBorder, RoundedCornerShape(16.dp)),
                                shape = RoundedCornerShape(16.dp),
                                color = NavySurfaceElevated
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${wd.fullName} (${wd.method})",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = CrispWhite
                                        )
                                        Text(
                                            text = formatUsd(wd.amountCents),
                                            style = CodeMonoStyle,
                                            color = ElectricGold,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Text(
                                        text = "${wd.accountDetails} • ${wd.userEmail}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = SoftSlate
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    if (wd.status == "pending") {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Button(
                                                onClick = { onReview(wd, true, "Approved by Admin") },
                                                enabled = !isBusy,
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = EmeraldGreen,
                                                    contentColor = NavyBackground
                                                ),
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                                    .testTag("admin_approve_${wd.id}")
                                            ) {
                                                Text("Approve", fontWeight = FontWeight.Bold)
                                            }
                                            OutlinedButton(
                                                onClick = { onReview(wd, false, "Rejected & refunded") },
                                                enabled = !isBusy,
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                                    .testTag("admin_reject_${wd.id}")
                                            ) {
                                                Text("Reject", color = DangerRed, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    } else {
                                        StatusPill(
                                            label = wd.status.replaceFirstChar { it.uppercase() },
                                            color = statusColor,
                                            containerColor = statusBg
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
