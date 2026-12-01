package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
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
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ReferralRecord
import com.example.data.model.UserWallet
import com.example.data.model.formatUsd
import com.example.ui.components.MetricGlassCard
import com.example.ui.components.SectionHeader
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
import com.example.ui.theme.WarningContainer

@Composable
fun ReferralScreen(
    wallet: UserWallet,
    referrals: List<ReferralRecord>,
    isBusy: Boolean,
    onApplyReferralCode: (String) -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val referralLink = "https://hoobirrii.app/invite?ref=${wallet.referralCode}"
    var friendCode by remember { mutableStateOf("") }

    fun copyText(label: String, value: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(label, value))
        onNotify("$label copied to clipboard!")
    }

    fun shareToPackage(pkg: String?, appLabel: String) {
        val shareText = "Join HOO BIRRII and earn real USD daily! Use my referral code ${wallet.referralCode} for a $0.10 welcome bonus: $referralLink"
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, shareText)
            if (pkg != null) setPackage(pkg)
        }
        try {
            if (pkg != null) {
                context.startActivity(intent)
            } else {
                context.startActivity(Intent.createChooser(intent, "Share Referral Link"))
            }
        } catch (_: Exception) {
            // Fallback to system chooser if WhatsApp/Telegram isn't installed
            onNotify("$appLabel not installed — opening share sheet.")
            val fallback = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, shareText)
            }
            context.startActivity(Intent.createChooser(fallback, "Share Referral Link"))
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("referral_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "Refer & Earn USD",
                style = MaterialTheme.typography.headlineLarge,
                color = CrispWhite
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Build a 2-tier referral network with automatic USD rewards.",
                style = MaterialTheme.typography.bodyMedium,
                color = SoftSlate
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricGlassCard(
                    title = "Level 1 Bonus",
                    value = "$0.50",
                    subtitle = "${wallet.level1Count} direct friends",
                    accentColor = ElectricGold,
                    modifier = Modifier.weight(1f)
                )
                MetricGlassCard(
                    title = "Level 2 Bonus",
                    value = "$0.10",
                    subtitle = "${wallet.level2Count} tier-2 invites",
                    accentColor = EmeraldGreen,
                    modifier = Modifier.weight(1f)
                )
            }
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
                        text = "Your Unique Referral Code",
                        style = MaterialTheme.typography.labelLarge,
                        color = SoftSlate
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(NavyBackground)
                            .border(1.dp, GlassBorder, RoundedCornerShape(14.dp))
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = wallet.referralCode,
                            style = CodeMonoStyle.copy(fontWeight = FontWeight.Bold),
                            color = ElectricGold,
                            modifier = Modifier.testTag("referral_code_text")
                        )
                        IconButton(
                            onClick = { copyText("Referral Code", wallet.referralCode) },
                            modifier = Modifier.testTag("copy_referral_code_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "Copy referral code",
                                tint = ElectricGold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(NavyBackground)
                            .border(1.dp, GlassBorder, RoundedCornerShape(14.dp))
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = referralLink,
                            style = MaterialTheme.typography.bodyMedium,
                            color = CrispWhite,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { copyText("Referral Link", referralLink) },
                            modifier = Modifier.testTag("copy_referral_link_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "Copy referral link",
                                tint = SoftSlate
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { shareToPackage("com.whatsapp", "WhatsApp") },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldGreen,
                                contentColor = NavyBackground
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("share_whatsapp_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("WhatsApp", fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = { shareToPackage("org.telegram.messenger", "Telegram") },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ElectricGold,
                                contentColor = NavyBackground
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("share_telegram_button")
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Telegram", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        if (wallet.referredByUid == null) {
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, GlassBorder, RoundedCornerShape(20.dp)),
                    shape = RoundedCornerShape(20.dp),
                    color = NavySurface
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Enter Friend's Referral Code",
                            style = MaterialTheme.typography.titleMedium,
                            color = CrispWhite
                        )
                        Text(
                            text = "Boost your welcome bonus to $0.20 USD total (once per account).",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SoftSlate
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = friendCode,
                                onValueChange = { friendCode = it.uppercase().take(20) },
                                placeholder = { Text("HB-XXXXXX") },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = ElectricGold,
                                    unfocusedBorderColor = GlassBorder,
                                    focusedTextColor = CrispWhite,
                                    unfocusedTextColor = CrispWhite
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("apply_referral_input")
                            )
                            OutlinedButton(
                                onClick = { onApplyReferralCode(friendCode) },
                                enabled = !isBusy && friendCode.isNotBlank(),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .height(54.dp)
                                    .testTag("apply_referral_button")
                            ) {
                                Text("Apply", color = ElectricGold, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        item {
            SectionHeader(
                title = "Referral History",
                trailing = "${referrals.size} total"
            )
        }

        if (referrals.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, GlassBorder, RoundedCornerShape(18.dp)),
                    shape = RoundedCornerShape(18.dp),
                    color = NavySurface
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GroupAdd,
                            contentDescription = "No referrals yet",
                            tint = SoftSlate,
                            modifier = Modifier.size(36.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "No referrals yet",
                            style = MaterialTheme.typography.titleMedium,
                            color = CrispWhite
                        )
                        Text(
                            text = "Share your code via WhatsApp or Telegram to earn $0.50 per friend.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SoftSlate
                        )
                    }
                }
            }
        } else {
            items(referrals, key = { it.id }) { ref ->
                val isL1 = ref.referrerUid == wallet.uid
                val bonus = if (isL1) ref.l1BonusCents else ref.l2BonusCents
                val claimed = if (isL1) ref.l1Claimed else ref.l2Claimed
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
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(GoldMutedContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (isL1) "L1" else "L2",
                                style = CodeMonoStyle,
                                color = ElectricGold,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(ref.referredName, style = MaterialTheme.typography.titleMedium, color = CrispWhite)
                            Text(
                                text = if (isL1) "Direct Friend (Level 1)" else "Tier-2 Referral (Level 2)",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SoftSlate
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "+${formatUsd(bonus)}",
                                style = CodeMonoStyle,
                                color = EmeraldGreen,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            StatusPill(
                                label = if (claimed) "Credited" else "Pending",
                                color = if (claimed) EmeraldGreen else WarningAmber,
                                containerColor = if (claimed) EmeraldContainer else WarningContainer
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}
