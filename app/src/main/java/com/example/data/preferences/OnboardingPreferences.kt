package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "hoo_birrii_prefs")

class OnboardingPreferences(private val context: Context) {
    private val keyOnboardingDone = booleanPreferencesKey("onboarding_done")
    private val keyPendingReferralCode = stringPreferencesKey("pending_referral_code")
    private val keyPendingDisplayName = stringPreferencesKey("pending_display_name")

    val onboardingCompleted: Flow<Boolean> = context.dataStore.data
        .map { prefs -> prefs[keyOnboardingDone] ?: false }

    val pendingReferralCode: Flow<String?> = context.dataStore.data
        .map { prefs -> prefs[keyPendingReferralCode] }

    val pendingDisplayName: Flow<String?> = context.dataStore.data
        .map { prefs -> prefs[keyPendingDisplayName] }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[keyOnboardingDone] = completed
        }
    }

    suspend fun savePendingSignUpInfo(displayName: String?, referralCode: String?) {
        context.dataStore.edit { prefs ->
            if (displayName.isNullOrBlank()) {
                prefs.remove(keyPendingDisplayName)
            } else {
                prefs[keyPendingDisplayName] = displayName.trim().take(80)
            }
            if (referralCode.isNullOrBlank()) {
                prefs.remove(keyPendingReferralCode)
            } else {
                prefs[keyPendingReferralCode] = referralCode.trim().uppercase()
            }
        }
    }

    suspend fun clearPendingSignUpInfo() {
        context.dataStore.edit { prefs ->
            prefs.remove(keyPendingDisplayName)
            prefs.remove(keyPendingReferralCode)
        }
    }
}
