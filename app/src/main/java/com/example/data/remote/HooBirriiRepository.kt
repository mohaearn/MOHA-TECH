package com.example.data.remote

import com.example.data.model.AppConstants
import com.example.data.model.ReferralRecord
import com.example.data.model.TxType
import com.example.data.model.UserWallet
import com.example.data.model.WalletTransaction
import com.example.data.model.WithdrawMethod
import com.example.data.model.WithdrawalRequest
import com.example.data.model.formatUsd
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class HooBirriiRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun currentUtcDateString(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("UTC")
        return sdf.format(Date())
    }

    private fun generateReferralCode(uid: String): String {
        val clean = uid.replace(Regex("[^A-Za-z0-9]"), "").uppercase(Locale.US)
        val suffix = (clean + "HOOBIR").take(6)
        return "HB-$suffix"
    }

    suspend fun ensureWalletProvisioned(
        uid: String,
        displayName: String,
        email: String,
        photoUrl: String?,
        deviceHash: String
    ): Result<UserWallet> {
        val userPath = "users/$uid"
        return try {
            val signedUid = requireUserId()
            check(signedUid == uid) { "Signed-in user mismatch." }

            val userRef = db.collection("users").document(uid)
            val existingSnap = userRef.get().await()

            if (existingSnap.exists()) {
                val existingWallet = existingSnap.toObject(
                    UserWallet::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ) ?: error("Unable to read existing wallet.")

                // Verify device lock for existing account as well
                checkAndBindDeviceLock(uid, deviceHash, existingWallet)
                val refreshed = userRef.get().await().toObject(
                    UserWallet::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ) ?: existingWallet
                return Result.success(refreshed)
            }

            val today = currentUtcDateString()
            val refCode = generateReferralCode(uid)
            val safeName = displayName.trim().ifBlank { "Hoo Birrii Member" }.take(80)
            val safeEmail = email.trim().ifBlank { "member@hoobirrii.app" }.take(160)

            val payload = mutableMapOf<String, Any?>(
                "uid" to uid,
                "displayName" to safeName,
                "email" to safeEmail,
                "photoUrl" to photoUrl?.take(600),
                "balanceCents" to 0L,
                "todayEarnedCents" to 0L,
                "totalEarnedCents" to 0L,
                "totalWithdrawnCents" to 0L,
                "lastEarnDate" to today,
                "checkInStreak" to 0L,
                "spinCountToday" to 0L,
                "completedOfferIds" to emptyList<String>(),
                "referralCode" to refCode,
                "level1Count" to 0L,
                "level2Count" to 0L,
                "deviceHash" to deviceHash,
                "accountStatus" to "active",
                "welcomeBonusCents" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            val codeRef = db.collection("referral_codes").document(refCode)
            val codePayload = mapOf(
                "code" to refCode,
                "ownerUid" to uid,
                "ownerName" to safeName,
                "createdAt" to FieldValue.serverTimestamp()
            )

            val batch = db.batch()
            batch.set(userRef, payload)
            batch.set(codeRef, codePayload)
            batch.commit().await()

            val createdWallet = userRef.get().await().toObject(
                UserWallet::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: error("Wallet provisioning failed.")

            checkAndBindDeviceLock(uid, deviceHash, createdWallet)

            val finalWallet = userRef.get().await().toObject(
                UserWallet::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: createdWallet

            Result.success(finalWallet)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, userPath)
            Result.failure(e)
        }
    }

    private suspend fun checkAndBindDeviceLock(
        uid: String,
        deviceHash: String,
        wallet: UserWallet
    ) {
        val lockRef = db.collection("device_locks").document(deviceHash)
        val lockSnap = lockRef.get().await()
        if (!lockSnap.exists()) {
            lockRef.set(
                mapOf(
                    "ownerUid" to uid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            val ownerUid = lockSnap.getString("ownerUid")
            if (ownerUid != null && ownerUid != uid && wallet.accountStatus == "active") {
                db.collection("users").document(uid).update(
                    mapOf(
                        "accountStatus" to "banned",
                        "banReason" to "Rule 1 violation: Multiple accounts detected on this device.",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        }
    }

    fun observeUserWallet(uid: String): Flow<UserWallet?> = flow {
        val signedUid = requireUserId()
        check(signedUid == uid) { "Signed-in user changed." }
        val docRef = db.collection("users").document(uid)
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserWallet::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.GET, docRef.path)
                    }
                    throw error
                }
        )
    }

    fun observeTransactions(uid: String): Flow<List<WalletTransaction>> = flow {
        val signedUid = requireUserId()
        check(signedUid == uid) { "Signed-in user changed." }
        val query = db.collection("transactions").whereEqualTo("userId", uid)
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        WalletTransaction::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, "transactions")
                    }
                    throw error
                }
        )
    }

    fun observeReferrals(uid: String): Flow<List<ReferralRecord>> = flow {
        val signedUid = requireUserId()
        check(signedUid == uid) { "Signed-in user changed." }

        val l1Flow = db.collection("referrals")
            .whereEqualTo("referrerUid", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(
                    ReferralRecord::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }

        val l2Flow = db.collection("referrals")
            .whereEqualTo("level2ReferrerUid", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(
                    ReferralRecord::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }

        emitAll(
            combine(l1Flow, l2Flow) { l1, l2 ->
                (l1 + l2).distinctBy { it.id }
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }.catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == uid) {
                    handleFirestoreError(fsErr ?: error, OperationType.LIST, "referrals")
                }
                throw error
            }
        )
    }

    fun observeWithdrawals(uid: String): Flow<List<WithdrawalRequest>> = flow {
        val signedUid = requireUserId()
        check(signedUid == uid) { "Signed-in user changed." }
        emitAll(
            db.collection("withdrawals")
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        WithdrawalRequest::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, "withdrawals")
                    }
                    throw error
                }
        )
    }

    fun observeAllWithdrawalsForAdmin(uid: String): Flow<List<WithdrawalRequest>> = flow {
        val signedUid = requireUserId()
        check(signedUid == uid) { "Signed-in user changed." }
        emitAll(
            db.collection("withdrawals")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        WithdrawalRequest::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, "withdrawals")
                    }
                    throw error
                }
        )
    }

    suspend fun claimEarning(
        wallet: UserWallet,
        txType: TxType,
        title: String,
        rewardCents: Long,
        isDailyCheckIn: Boolean = false,
        isSpinWheel: Boolean = false,
        offerId: String? = null
    ): Result<Unit> {
        val path = "users/${wallet.uid}"
        return try {
            val uid = requireUserId()
            check(uid == wallet.uid) { "User mismatch." }
            require(wallet.activeAccount()) {
                wallet.banReason ?: "Account is restricted from earning."
            }
            require(rewardCents in 1L..50L) { "Invalid reward amount." }

            val today = currentUtcDateString()
            val todayEarned = wallet.effectiveTodayEarnedCents(today)
            require(todayEarned + rewardCents <= AppConstants.DAILY_EARN_LIMIT_CENTS) {
                "Daily earning limit of ${formatUsd(AppConstants.DAILY_EARN_LIMIT_CENTS)} reached. Come back tomorrow!"
            }

            if (isDailyCheckIn) {
                require(!wallet.hasCheckedInToday(today)) {
                    "You already claimed today's check-in bonus."
                }
            }

            val currentSpins = wallet.effectiveSpinCountToday(today)
            if (isSpinWheel) {
                require(currentSpins < AppConstants.MAX_SPINS_PER_DAY) {
                    "Daily Spin Wheel limit (${AppConstants.MAX_SPINS_PER_DAY}/day) reached."
                }
            }

            if (offerId != null) {
                require(!wallet.completedOfferIds.contains(offerId)) {
                    "You have already completed this task offer."
                }
            }

            val userUpdates = mutableMapOf<String, Any>(
                "balanceCents" to (wallet.balanceCents + rewardCents),
                "todayEarnedCents" to (todayEarned + rewardCents),
                "totalEarnedCents" to (wallet.totalEarnedCents + rewardCents),
                "lastEarnDate" to today,
                "spinCountToday" to if (isSpinWheel) currentSpins + 1L else currentSpins,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isDailyCheckIn) {
                userUpdates["lastCheckInDate"] = today
                userUpdates["checkInStreak"] = wallet.checkInStreak + 1L
            }
            if (offerId != null) {
                userUpdates["completedOfferIds"] = (wallet.completedOfferIds + offerId).takeLast(50)
            }

            val txRef = db.collection("transactions").document()
            val txPayload = mapOf(
                "userId" to uid,
                "type" to txType.raw,
                "title" to title.take(120),
                "amountCents" to rewardCents,
                "credit" to true,
                "status" to "completed",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            val batch = db.batch()
            batch.update(db.collection("users").document(uid), userUpdates)
            batch.set(txRef, txPayload)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun claimStandardWelcomeBonus(wallet: UserWallet): Result<Long> {
        val path = "users/${wallet.uid}"
        return try {
            val uid = requireUserId()
            check(uid == wallet.uid) { "User mismatch." }
            if (!wallet.activeAccount() || wallet.welcomeBonusCents > 0L) {
                return Result.success(0L)
            }
            val bonus = AppConstants.WELCOME_NO_REFERRAL_CENTS
            val txRef = db.collection("transactions").document()
            val txPayload = mapOf(
                "userId" to uid,
                "type" to TxType.WELCOME_BONUS.raw,
                "title" to "Welcome Bonus (New Wallet)",
                "amountCents" to bonus,
                "credit" to true,
                "status" to "completed",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val batch = db.batch()
            batch.update(
                db.collection("users").document(uid),
                mapOf(
                    "welcomeBonusCents" to bonus,
                    "balanceCents" to (wallet.balanceCents + bonus),
                    "totalEarnedCents" to (wallet.totalEarnedCents + bonus),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(txRef, txPayload)
            batch.commit().await()
            Result.success(bonus)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun applyReferralCode(wallet: UserWallet, rawCode: String): Result<Long> {
        val code = rawCode.trim().uppercase(Locale.US)
        val path = "referral_codes/$code"
        return try {
            val uid = requireUserId()
            check(uid == wallet.uid) { "User mismatch." }
            require(wallet.activeAccount()) { "Account restricted." }
            require(wallet.referredByUid == null) { "You have already applied a referral code." }
            require(code.matches(Regex("^[A-Z0-9_-]{4,24}$"))) { "Enter a valid referral code (e.g. HB-XXXXXX)." }
            require(code != wallet.referralCode) { "Self-referral is prohibited (Rule 2)." }

            val codeSnap = db.collection("referral_codes").document(code).get().await()
            require(codeSnap.exists()) { "Referral code '$code' does not exist." }

            val ownerUid = codeSnap.getString("ownerUid")
                ?: error("Invalid referral code record.")
            require(ownerUid != uid) { "Self-referral is prohibited (Rule 2)." }
            val parentReferrerUid = codeSnap.getString("parentReferrerUid")

            val deltaBonus = (AppConstants.WELCOME_WITH_REFERRAL_CENTS - wallet.welcomeBonusCents)
                .coerceAtLeast(0L)

            val referralPayload = mutableMapOf<String, Any?>(
                "referrerUid" to ownerUid,
                "level2ReferrerUid" to parentReferrerUid,
                "referredUid" to uid,
                "referredName" to wallet.displayName.take(80),
                "l1BonusCents" to AppConstants.REFERRAL_L1_CENTS,
                "l2BonusCents" to AppConstants.REFERRAL_L2_CENTS,
                "l1Claimed" to false,
                "l2Claimed" to false,
                "status" to "verified",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            val userUpdates = mutableMapOf<String, Any?>(
                "referredByUid" to ownerUid,
                "level2ReferrerUid" to parentReferrerUid,
                "welcomeBonusCents" to AppConstants.WELCOME_WITH_REFERRAL_CENTS,
                "balanceCents" to (wallet.balanceCents + deltaBonus),
                "totalEarnedCents" to (wallet.totalEarnedCents + deltaBonus),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            val batch = db.batch()
            batch.set(db.collection("referrals").document(uid), referralPayload)
            batch.update(db.collection("users").document(uid), userUpdates)
            batch.update(
                db.collection("referral_codes").document(wallet.referralCode),
                mapOf("parentReferrerUid" to ownerUid)
            )

            if (deltaBonus > 0L) {
                val txRef = db.collection("transactions").document()
                val txPayload = mapOf(
                    "userId" to uid,
                    "type" to TxType.WELCOME_BONUS.raw,
                    "title" to "Referral Welcome Bonus ($code)",
                    "amountCents" to deltaBonus,
                    "credit" to true,
                    "status" to "completed",
                    "referenceId" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                batch.set(txRef, txPayload)
            }

            batch.commit().await()
            Result.success(deltaBonus)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun claimPendingReferralBonus(
        wallet: UserWallet,
        referral: ReferralRecord
    ): Result<Unit> {
        val uid = wallet.uid
        val isL1 = referral.referrerUid == uid && !referral.l1Claimed
        val isL2 = referral.level2ReferrerUid == uid && !referral.l2Claimed
        if (!isL1 && !isL2) return Result.success(Unit)
        if (!wallet.activeAccount()) return Result.success(Unit)

        val refPath = "referrals/${referral.id}"
        return try {
            val signedUid = requireUserId()
            check(signedUid == uid) { "User mismatch." }

            val bonusCents = if (isL1) referral.l1BonusCents else referral.l2BonusCents
            val txType = if (isL1) TxType.REFERRAL_L1 else TxType.REFERRAL_L2
            val title = if (isL1) {
                "Level 1 Referral: ${referral.referredName}"
            } else {
                "Level 2 Referral: ${referral.referredName}"
            }

            val refUpdates = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isL1) refUpdates["l1Claimed"] = true else refUpdates["l2Claimed"] = true

            val userUpdates = mutableMapOf<String, Any>(
                "balanceCents" to (wallet.balanceCents + bonusCents),
                "totalEarnedCents" to (wallet.totalEarnedCents + bonusCents),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isL1) {
                userUpdates["level1Count"] = wallet.level1Count + 1L
            } else {
                userUpdates["level2Count"] = wallet.level2Count + 1L
            }

            val txRef = db.collection("transactions").document()
            val txPayload = mapOf(
                "userId" to uid,
                "type" to txType.raw,
                "title" to title.take(120),
                "amountCents" to bonusCents,
                "credit" to true,
                "status" to "completed",
                "referenceId" to referral.id,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            val batch = db.batch()
            batch.update(db.collection("referrals").document(referral.id), refUpdates)
            batch.update(db.collection("users").document(uid), userUpdates)
            batch.set(txRef, txPayload)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, refPath)
            Result.failure(e)
        }
    }

    suspend fun submitWithdrawal(
        wallet: UserWallet,
        fullName: String,
        method: WithdrawMethod,
        accountDetails: String,
        amountCents: Long
    ): Result<Unit> {
        val path = "withdrawals"
        return try {
            val uid = requireUserId()
            check(uid == wallet.uid) { "User mismatch." }
            require(wallet.activeAccount()) {
                wallet.banReason ?: "Banned accounts cannot withdraw funds."
            }
            val cleanName = fullName.trim()
            val cleanAccount = accountDetails.trim()
            require(cleanName.length in 2..100) { "Enter your full name (2–100 characters)." }
            require(cleanAccount.length in 3..200) { "Enter valid payout account details." }
            require(amountCents >= AppConstants.MIN_WITHDRAW_CENTS) {
                "Minimum withdrawal is ${formatUsd(AppConstants.MIN_WITHDRAW_CENTS)}."
            }
            require(amountCents <= wallet.balanceCents) {
                "Insufficient USD balance (${formatUsd(wallet.balanceCents)})."
            }

            val wdRef = db.collection("withdrawals").document()
            val txRef = db.collection("transactions").document()

            val wdPayload = mapOf(
                "userId" to uid,
                "userEmail" to wallet.email,
                "fullName" to cleanName,
                "method" to method.displayName,
                "accountDetails" to cleanAccount,
                "amountCents" to amountCents,
                "status" to "pending",
                "txId" to txRef.id,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            val txPayload = mapOf(
                "userId" to uid,
                "type" to TxType.WITHDRAWAL.raw,
                "title" to "${method.displayName} Withdrawal",
                "amountCents" to amountCents,
                "credit" to false,
                "status" to "pending",
                "referenceId" to wdRef.id,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            val userUpdates = mapOf(
                "balanceCents" to (wallet.balanceCents - amountCents),
                "totalWithdrawnCents" to (wallet.totalWithdrawnCents + amountCents),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            val batch = db.batch()
            batch.set(wdRef, wdPayload)
            batch.set(txRef, txPayload)
            batch.update(db.collection("users").document(uid), userUpdates)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminReviewWithdrawal(
        withdrawal: WithdrawalRequest,
        approve: Boolean,
        adminNote: String
    ): Result<Unit> {
        val wdPath = "withdrawals/${withdrawal.id}"
        return try {
            requireUserId()
            require(withdrawal.status == "pending") { "Withdrawal already processed." }
            val cleanNote = adminNote.trim().ifBlank {
                if (approve) "Approved by Admin" else "Rejected by Admin"
            }.take(240)

            val wdRef = db.collection("withdrawals").document(withdrawal.id)
            val txRef = db.collection("transactions").document(withdrawal.txId)
            val batch = db.batch()

            batch.update(
                wdRef,
                mapOf(
                    "status" to if (approve) "approved" else "rejected",
                    "adminNote" to cleanNote,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                txRef,
                mapOf(
                    "status" to if (approve) "completed" else "rejected",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            if (!approve) {
                val targetUserRef = db.collection("users").document(withdrawal.userId)
                val targetSnap = targetUserRef.get().await()
                val currentBalance = targetSnap.getLong("balanceCents") ?: 0L
                val currentWithdrawn = targetSnap.getLong("totalWithdrawnCents") ?: 0L
                batch.update(
                    targetUserRef,
                    mapOf(
                        "balanceCents" to (currentBalance + withdrawal.amountCents),
                        "totalWithdrawnCents" to maxOf(0L, currentWithdrawn - withdrawal.amountCents),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                val refundTxRef = db.collection("transactions").document()
                batch.set(
                    refundTxRef,
                    mapOf(
                        "userId" to withdrawal.userId,
                        "type" to TxType.REFUND.raw,
                        "title" to "Withdrawal Refund (${withdrawal.method})",
                        "amountCents" to withdrawal.amountCents,
                        "credit" to true,
                        "status" to "completed",
                        "referenceId" to withdrawal.id,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, wdPath)
            Result.failure(e)
        }
    }
}
