package com.example.ui.viewmodel

import android.app.Activity
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ads.AdMobManager
import com.example.data.model.AppConstants
import com.example.data.model.PartnerOffer
import com.example.data.model.ReferralRecord
import com.example.data.model.TxType
import com.example.data.model.UserWallet
import com.example.data.model.WalletTransaction
import com.example.data.model.WithdrawMethod
import com.example.data.model.WithdrawalRequest
import com.example.data.model.formatUsd
import com.example.data.preferences.OnboardingPreferences
import com.example.data.remote.HooBirriiRepository
import com.example.data.security.SecurityStatus
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

class MainViewModel(
    private val repository: HooBirriiRepository,
    private val onboardingPrefs: OnboardingPreferences,
    private val currentUserId: String,
    private val userDisplayName: String,
    private val userEmail: String,
    private val userPhotoUrl: String?,
    private val initialSecurityStatus: SecurityStatus
) : ViewModel() {

    val isAdminUser: Boolean = userEmail.equals(AppConstants.ADMIN_EMAIL, ignoreCase = true)

    private val _securityStatus = MutableStateFlow(initialSecurityStatus)
    val securityStatus: StateFlow<SecurityStatus> = _securityStatus.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events = _events.asSharedFlow()

    val walletState: StateFlow<UiState<UserWallet>> = repository.observeUserWallet(currentUserId)
        .map<UserWallet?, UiState<UserWallet>> { wallet ->
            if (wallet != null) UiState.Success(wallet) else UiState.Loading
        }
        .catch { error ->
            val fsErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            val root = fsErr ?: error
            Log.w(TAG, "Error observing wallet", root)
            emit(UiState.Error(root.message ?: "Failed to load USD wallet"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val transactionsState: StateFlow<UiState<List<WalletTransaction>>> =
        repository.observeTransactions(currentUserId)
            .map<List<WalletTransaction>, UiState<List<WalletTransaction>>> { UiState.Success(it) }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                val root = fsErr ?: error
                Log.w(TAG, "Error observing transactions", root)
                emit(UiState.Error(root.message ?: "Failed to load transactions"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val referralsState: StateFlow<UiState<List<ReferralRecord>>> =
        repository.observeReferrals(currentUserId)
            .map<List<ReferralRecord>, UiState<List<ReferralRecord>>> { UiState.Success(it) }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                val root = fsErr ?: error
                Log.w(TAG, "Error observing referrals", root)
                emit(UiState.Error(root.message ?: "Failed to load referrals"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val withdrawalsState: StateFlow<UiState<List<WithdrawalRequest>>> =
        repository.observeWithdrawals(currentUserId)
            .map<List<WithdrawalRequest>, UiState<List<WithdrawalRequest>>> { UiState.Success(it) }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                val root = fsErr ?: error
                Log.w(TAG, "Error observing withdrawals", root)
                emit(UiState.Error(root.message ?: "Failed to load withdrawals"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val adminWithdrawalsState: StateFlow<UiState<List<WithdrawalRequest>>> =
        if (isAdminUser) {
            repository.observeAllWithdrawalsForAdmin(currentUserId)
                .map<List<WithdrawalRequest>, UiState<List<WithdrawalRequest>>> { UiState.Success(it) }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    emit(UiState.Error((fsErr ?: error).message ?: "Failed to load admin queue"))
                }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                    initialValue = UiState.Loading
                )
        } else {
            MutableStateFlow(UiState.Success(emptyList()))
        }

    val partnerOffers: List<PartnerOffer> = listOf(
        PartnerOffer(
            id = "offer_security_verify",
            title = "Complete Security Shield Check",
            subtitle = "Verify your single-device lock & active USD wallet rules",
            rewardCents = 25L,
            badge = "INSTANT",
            steps = listOf(
                "Review the 6 Hoo Birrii anti-abuse Seera rules",
                "Confirm single-device lock integrity",
                "Claim +$0.25 USD into your wallet"
            )
        ),
        PartnerOffer(
            id = "offer_fintech_survey",
            title = "Payout Preference Survey",
            subtitle = "Tell us your preferred global USD payout corridor",
            rewardCents = 20L,
            badge = "VERIFIED",
            steps = listOf(
                "Select your primary payout currency method",
                "Verify minimum $5.00 payout expectations",
                "Claim +$0.20 USD reward"
            )
        ),
        PartnerOffer(
            id = "offer_ad_sustainability",
            title = "Ad-Share Sustainability Brief",
            subtitle = "Learn how Hoo Birrii shares AdMob revenue sustainably",
            rewardCents = 15L,
            badge = "PARTNER",
            steps = listOf(
                "Review how daily caps ($2.00/day) protect payouts",
                "Understand why VPNs & emulators are blocked",
                "Claim +$0.15 USD reward"
            )
        ),
        PartnerOffer(
            id = "offer_referral_ambassador",
            title = "Ambassador Starter Mission",
            subtitle = "Review 2-tier referral rewards ($0.50 L1 / $0.10 L2)",
            rewardCents = 35L,
            badge = "HOT",
            steps = listOf(
                "Generate your unique HB-XXXXXX referral link",
                "Review WhatsApp & Telegram sharing guidelines",
                "Claim +$0.35 USD starter bonus"
            )
        )
    )

    init {
        provisionAndSync()
    }

    private fun provisionAndSync() {
        viewModelScope.launch {
            val preferredName = onboardingPrefs.pendingDisplayName.firstOrNull()
            val pendingCode = onboardingPrefs.pendingReferralCode.firstOrNull()
            val effectiveName = preferredName?.takeIf { it.isNotBlank() } ?: userDisplayName

            val result = repository.ensureWalletProvisioned(
                uid = currentUserId,
                displayName = effectiveName,
                email = userEmail,
                photoUrl = userPhotoUrl,
                deviceHash = _securityStatus.value.deviceHash
            )
            result.onSuccess { wallet ->
                if (!pendingCode.isNullOrBlank() && wallet.referredByUid == null) {
                    val applied = repository.applyReferralCode(wallet, pendingCode)
                    applied.onSuccess { delta ->
                        _events.tryEmit("Referral $pendingCode applied! +${formatUsd(delta)} Welcome Bonus credited.")
                    }.onFailure {
                        // Fall back to standard $0.10 welcome bonus if code was invalid
                        repository.claimStandardWelcomeBonus(wallet).onSuccess { bonus ->
                            if (bonus > 0L) {
                                _events.tryEmit("Welcome to Hoo Birrii! +${formatUsd(bonus)} starter bonus credited.")
                            }
                        }
                    }
                } else if (wallet.welcomeBonusCents == 0L) {
                    repository.claimStandardWelcomeBonus(wallet).onSuccess { bonus ->
                        if (bonus > 0L) {
                            _events.tryEmit("Welcome to Hoo Birrii! +${formatUsd(bonus)} starter bonus credited.")
                        }
                    }
                }
                onboardingPrefs.clearPendingSignUpInfo()
            }.onFailure { e ->
                _events.tryEmit(e.message ?: "Wallet setup encountered an error")
            }
        }

        // Automatically claim any newly verified L1 / L2 referral bonuses into user's own wallet
        viewModelScope.launch {
            referralsState.collect { refState ->
                val wallet = (walletState.value as? UiState.Success)?.data ?: return@collect
                if (refState is UiState.Success) {
                    refState.data.forEach { referral ->
                        val canClaimL1 = referral.referrerUid == currentUserId && !referral.l1Claimed
                        val canClaimL2 = referral.level2ReferrerUid == currentUserId && !referral.l2Claimed
                        if (canClaimL1 || canClaimL2) {
                            repository.claimPendingReferralBonus(wallet, referral)
                                .onSuccess {
                                    val amt = if (canClaimL1) "$0.50" else "$0.10"
                                    _events.tryEmit("Referral bonus +$amt credited for ${referral.referredName}!")
                                }
                        }
                    }
                }
            }
        }
    }

    fun updateSecurityStatus(status: SecurityStatus) {
        _securityStatus.value = status
    }

    fun todayUtcDate(): String = repository.currentUtcDateString()

    private fun checkSecurityGate(wallet: UserWallet): String? {
        if (!wallet.activeAccount()) {
            return wallet.banReason ?: "Account banned due to Seera rule violation."
        }
        return _securityStatus.value.blockReason
    }

    fun claimDailyCheckIn(activity: Activity?, wallet: UserWallet) {
        checkSecurityGate(wallet)?.let { _events.tryEmit(it); return }
        viewModelScope.launch {
            _isBusy.value = true
            repository.claimEarning(
                wallet = wallet,
                txType = TxType.DAILY_CHECKIN,
                title = "Daily Check-in (Day ${wallet.checkInStreak + 1})",
                rewardCents = AppConstants.DAILY_CHECKIN_CENTS,
                isDailyCheckIn = true
            ).onSuccess {
                _events.tryEmit("Daily Check-in claimed! +${formatUsd(AppConstants.DAILY_CHECKIN_CENTS)} USD")
                if (activity != null) AdMobManager.showInterstitialIfReady(activity)
            }.onFailure {
                _events.tryEmit(it.message ?: "Daily check-in failed")
            }
            _isBusy.value = false
        }
    }

    fun watchRewardedAd(activity: Activity?, wallet: UserWallet) {
        checkSecurityGate(wallet)?.let { _events.tryEmit(it); return }
        val today = todayUtcDate()
        if (wallet.effectiveTodayEarnedCents(today) + AppConstants.REWARDED_AD_CENTS > AppConstants.DAILY_EARN_LIMIT_CENTS) {
            _events.tryEmit("Daily earning limit (${formatUsd(AppConstants.DAILY_EARN_LIMIT_CENTS)}) reached!")
            return
        }
        if (activity == null) {
            _events.tryEmit("Unable to launch ad without an active screen.")
            return
        }

        _isBusy.value = true
        AdMobManager.showRewardedAd(
            activity = activity,
            onEarnedFullReward = {
                viewModelScope.launch {
                    repository.claimEarning(
                        wallet = wallet,
                        txType = TxType.REWARDED_AD,
                        title = "Watched Full Rewarded Ad",
                        rewardCents = AppConstants.REWARDED_AD_CENTS
                    ).onSuccess {
                        _events.tryEmit("Full ad watched! +${formatUsd(AppConstants.REWARDED_AD_CENTS)} USD credited.")
                    }.onFailure {
                        _events.tryEmit(it.message ?: "Unable to credit ad reward.")
                    }
                    _isBusy.value = false
                }
            },
            onDismissedWithoutReward = {
                _isBusy.value = false
                _events.tryEmit("Watch the full ad until completion to earn +$0.05 USD.")
            },
            onAdUnavailable = { msg ->
                _isBusy.value = false
                _events.tryEmit(msg)
            }
        )
    }

    fun claimSpinReward(activity: Activity?, wallet: UserWallet, rewardCents: Long) {
        checkSecurityGate(wallet)?.let { _events.tryEmit(it); return }
        viewModelScope.launch {
            _isBusy.value = true
            repository.claimEarning(
                wallet = wallet,
                txType = TxType.SPIN_WHEEL,
                title = "Spin & Win Wheel Prize",
                rewardCents = rewardCents,
                isSpinWheel = true
            ).onSuccess {
                _events.tryEmit("Spin Winner! +${formatUsd(rewardCents)} USD added to wallet.")
                if (activity != null) AdMobManager.showInterstitialIfReady(activity)
            }.onFailure {
                _events.tryEmit(it.message ?: "Spin reward claim failed")
            }
            _isBusy.value = false
        }
    }

    fun completeOffer(activity: Activity?, wallet: UserWallet, offer: PartnerOffer) {
        checkSecurityGate(wallet)?.let { _events.tryEmit(it); return }
        viewModelScope.launch {
            _isBusy.value = true
            repository.claimEarning(
                wallet = wallet,
                txType = TxType.OFFER,
                title = offer.title,
                rewardCents = offer.rewardCents,
                offerId = offer.id
            ).onSuccess {
                _events.tryEmit("Offer completed! +${formatUsd(offer.rewardCents)} USD credited.")
                if (activity != null) AdMobManager.showInterstitialIfReady(activity)
            }.onFailure {
                _events.tryEmit(it.message ?: "Unable to complete offer")
            }
            _isBusy.value = false
        }
    }

    fun applyReferralCode(wallet: UserWallet, code: String) {
        checkSecurityGate(wallet)?.let { _events.tryEmit(it); return }
        viewModelScope.launch {
            _isBusy.value = true
            repository.applyReferralCode(wallet, code)
                .onSuccess { delta ->
                    _events.tryEmit("Referral applied! +${formatUsd(delta)} welcome bonus credited ($0.20 total).")
                }
                .onFailure {
                    _events.tryEmit(it.message ?: "Invalid referral code")
                }
            _isBusy.value = false
        }
    }

    fun submitWithdrawal(
        wallet: UserWallet,
        fullName: String,
        method: WithdrawMethod,
        accountDetails: String,
        amountUsdText: String
    ) {
        checkSecurityGate(wallet)?.let { _events.tryEmit(it); return }
        val parsedUsd = amountUsdText.trim().replace("$", "").toDoubleOrNull()
        if (parsedUsd == null || parsedUsd <= 0.0) {
            _events.tryEmit("Enter a valid USD amount (minimum $5.00).")
            return
        }
        val cents = kotlin.math.round(parsedUsd * 100.0).toLong()
        viewModelScope.launch {
            _isBusy.value = true
            repository.submitWithdrawal(
                wallet = wallet,
                fullName = fullName,
                method = method,
                accountDetails = accountDetails,
                amountCents = cents
            ).onSuccess {
                _events.tryEmit("Withdrawal request submitted (${formatUsd(cents)}). Processing time: 24–72 hours.")
            }.onFailure {
                _events.tryEmit(it.message ?: "Withdrawal submission failed")
            }
            _isBusy.value = false
        }
    }

    fun adminReviewWithdrawal(withdrawal: WithdrawalRequest, approve: Boolean, note: String) {
        if (!isAdminUser) {
            _events.tryEmit("Admin permissions required.")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            repository.adminReviewWithdrawal(withdrawal, approve, note)
                .onSuccess {
                    val label = if (approve) "approved" else "rejected & refunded"
                    _events.tryEmit("Withdrawal $label successfully.")
                }
                .onFailure {
                    _events.tryEmit(it.message ?: "Admin action failed")
                }
            _isBusy.value = false
        }
    }

    private companion object {
        const val TAG = "MainViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
