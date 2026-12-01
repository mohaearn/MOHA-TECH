package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.util.Locale

@Keep
@IgnoreExtraProperties
data class UserWallet(
    @DocumentId val id: String = "",
    val uid: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String? = null,
    val balanceCents: Long = 0L,
    val todayEarnedCents: Long = 0L,
    val totalEarnedCents: Long = 0L,
    val totalWithdrawnCents: Long = 0L,
    val lastEarnDate: String = "",
    val lastCheckInDate: String? = null,
    val checkInStreak: Long = 0L,
    val spinCountToday: Long = 0L,
    val completedOfferIds: List<String> = emptyList(),
    val referralCode: String = "",
    val referredByUid: String? = null,
    val level2ReferrerUid: String? = null,
    val level1Count: Long = 0L,
    val level2Count: Long = 0L,
    val deviceHash: String = "",
    val accountStatus: String = "active",
    val banReason: String? = null,
    val welcomeBonusCents: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun effectiveTodayEarnedCents(todayDate: String): Long =
        if (lastEarnDate == todayDate) todayEarnedCents else 0L

    fun effectiveSpinCountToday(todayDate: String): Long =
        if (lastEarnDate == todayDate) spinCountToday else 0L

    fun hasCheckedInToday(todayDate: String): Boolean =
        lastCheckInDate == todayDate

    fun activeAccount(): Boolean = accountStatus == "active"
}

@Keep
@IgnoreExtraProperties
data class ReferralCodeDoc(
    @DocumentId val id: String = "",
    val code: String = "",
    val ownerUid: String = "",
    val ownerName: String = "",
    val parentReferrerUid: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ReferralRecord(
    @DocumentId val id: String = "",
    val referrerUid: String = "",
    val level2ReferrerUid: String? = null,
    val referredUid: String = "",
    val referredName: String = "",
    val l1BonusCents: Long = 50L,
    val l2BonusCents: Long = 10L,
    val l1Claimed: Boolean = false,
    val l2Claimed: Boolean = false,
    val status: String = "verified",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

enum class TxType(val raw: String, val label: String) {
    REWARDED_AD("REWARDED_AD", "Rewarded Ad"),
    DAILY_CHECKIN("DAILY_CHECKIN", "Daily Check-in"),
    SPIN_WHEEL("SPIN_WHEEL", "Spin & Win"),
    OFFER("OFFER", "Task Offer"),
    REFERRAL_L1("REFERRAL_L1", "Level 1 Referral"),
    REFERRAL_L2("REFERRAL_L2", "Level 2 Referral"),
    WELCOME_BONUS("WELCOME_BONUS", "Referral Welcome Bonus"),
    WITHDRAWAL("WITHDRAWAL", "Withdrawal Request"),
    REFUND("REFUND", "Withdrawal Refund");

    companion object {
        fun fromRaw(raw: String): TxType =
            entries.firstOrNull { it.raw == raw } ?: OFFER
    }
}

@Keep
@IgnoreExtraProperties
data class WalletTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val type: String = TxType.OFFER.raw,
    val title: String = "",
    val amountCents: Long = 0L,
    val credit: Boolean = true,
    val status: String = "completed",
    val referenceId: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

enum class WithdrawMethod(val displayName: String, val accountHint: String) {
    PAYPAL("PayPal", "PayPal Email Address (e.g. name@domain.com)"),
    PAYONEER("Payoneer", "Payoneer Account Email"),
    USDT("USDT", "USDT Wallet Address (TRC20 / BEP20)"),
    BANK_TRANSFER("Bank Transfer", "Bank Name, Account Number / IBAN");

    companion object {
        fun fromRaw(raw: String): WithdrawMethod =
            entries.firstOrNull { it.displayName == raw } ?: PAYPAL
    }
}

@Keep
@IgnoreExtraProperties
data class WithdrawalRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userEmail: String = "",
    val fullName: String = "",
    val method: String = WithdrawMethod.PAYPAL.displayName,
    val accountDetails: String = "",
    val amountCents: Long = 0L,
    val status: String = "pending",
    val adminNote: String? = null,
    val txId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class PartnerOffer(
    val id: String,
    val title: String,
    val subtitle: String,
    val rewardCents: Long,
    val badge: String,
    val steps: List<String>
)

object AppConstants {
    const val DAILY_EARN_LIMIT_CENTS = 200L // $2.00/day anti-abuse cap
    const val MIN_WITHDRAW_CENTS = 500L     // $5.00 minimum withdrawal
    const val REWARDED_AD_CENTS = 5L        // +$0.05 per full rewarded ad
    const val DAILY_CHECKIN_CENTS = 10L     // +$0.10 per daily check-in
    const val REFERRAL_L1_CENTS = 50L       // $0.50 Level 1 referral
    const val REFERRAL_L2_CENTS = 10L       // $0.10 Level 2 referral
    const val WELCOME_NO_REFERRAL_CENTS = 10L   // $0.10 welcome bonus without referral
    const val WELCOME_WITH_REFERRAL_CENTS = 20L // $0.20 welcome bonus with referral
    const val MAX_SPINS_PER_DAY = 3L
    const val ADMIN_EMAIL = "aminibro88@gmail.com"
}

fun formatUsd(cents: Long): String {
    val safeCents = if (cents < 0L) 0L else cents
    val dollars = safeCents / 100.0
    return String.format(Locale.US, "$%.2f", dollars)
}
