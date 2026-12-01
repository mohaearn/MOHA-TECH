package com.example.data.ads

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.NavySurface
import com.example.ui.theme.SoftSlate
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object AdMobManager {
    private const val TAG = "AdMobManager"

    private var initialized = false
    private var rewardedAd: RewardedAd? = null
    private var interstitialAd: InterstitialAd? = null

    private val _isRewardedLoading = MutableStateFlow(false)
    val isRewardedLoading: StateFlow<Boolean> = _isRewardedLoading.asStateFlow()

    private val _isRewardedReady = MutableStateFlow(false)
    val isRewardedReady: StateFlow<Boolean> = _isRewardedReady.asStateFlow()

    fun initialize(context: Context) {
        if (initialized) return
        initialized = true
        try {
            MobileAds.initialize(context.applicationContext) {
                Log.d(TAG, "AdMob SDK initialized")
                preloadRewardedAd(context.applicationContext)
                preloadInterstitialAd(context.applicationContext)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize AdMob SDK", e)
        }
    }

    fun preloadRewardedAd(context: Context) {
        if (rewardedAd != null || _isRewardedLoading.value) return
        _isRewardedLoading.value = true
        val request = AdRequest.Builder().build()
        RewardedAd.load(
            context.applicationContext,
            AdConfig.REWARDED_AD_UNIT_ID,
            request,
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) {
                    rewardedAd = ad
                    _isRewardedLoading.value = false
                    _isRewardedReady.value = true
                    Log.d(TAG, "RewardedAd loaded")
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    rewardedAd = null
                    _isRewardedLoading.value = false
                    _isRewardedReady.value = false
                    Log.w(TAG, "RewardedAd failed to load: ${error.message}")
                }
            }
        )
    }

    fun showRewardedAd(
        activity: Activity,
        onEarnedFullReward: () -> Unit,
        onDismissedWithoutReward: () -> Unit,
        onAdUnavailable: (String) -> Unit
    ) {
        val currentAd = rewardedAd
        if (currentAd != null) {
            presentRewardedAd(
                activity = activity,
                ad = currentAd,
                onEarnedFullReward = onEarnedFullReward,
                onDismissedWithoutReward = onDismissedWithoutReward,
                onAdUnavailable = onAdUnavailable
            )
            return
        }

        // Load on-demand if not preloaded yet
        _isRewardedLoading.value = true
        val request = AdRequest.Builder().build()
        RewardedAd.load(
            activity.applicationContext,
            AdConfig.REWARDED_AD_UNIT_ID,
            request,
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) {
                    _isRewardedLoading.value = false
                    _isRewardedReady.value = true
                    presentRewardedAd(
                        activity = activity,
                        ad = ad,
                        onEarnedFullReward = onEarnedFullReward,
                        onDismissedWithoutReward = onDismissedWithoutReward,
                        onAdUnavailable = onAdUnavailable
                    )
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    _isRewardedLoading.value = false
                    _isRewardedReady.value = false
                    onAdUnavailable("Rewarded ad unavailable right now (${error.message}). Check network and try again.")
                }
            }
        )
    }

    private fun presentRewardedAd(
        activity: Activity,
        ad: RewardedAd,
        onEarnedFullReward: () -> Unit,
        onDismissedWithoutReward: () -> Unit,
        onAdUnavailable: (String) -> Unit
    ) {
        var rewardEarned = false
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                rewardedAd = null
                _isRewardedReady.value = false
                preloadRewardedAd(activity.applicationContext)
                if (!rewardEarned) {
                    onDismissedWithoutReward()
                }
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                rewardedAd = null
                _isRewardedReady.value = false
                preloadRewardedAd(activity.applicationContext)
                onAdUnavailable("Unable to display ad: ${error.message}")
            }
        }

        ad.show(activity) {
            // Only fires when the user watches the full rewarded ad
            rewardEarned = true
            onEarnedFullReward()
        }
    }

    fun preloadInterstitialAd(context: Context) {
        if (interstitialAd != null) return
        val request = AdRequest.Builder().build()
        InterstitialAd.load(
            context.applicationContext,
            AdConfig.INTERSTITIAL_AD_UNIT_ID,
            request,
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) {
                    interstitialAd = ad
                    Log.d(TAG, "InterstitialAd loaded")
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    interstitialAd = null
                    Log.w(TAG, "InterstitialAd failed to load: ${error.message}")
                }
            }
        )
    }

    fun showInterstitialIfReady(activity: Activity, onComplete: () -> Unit = {}) {
        val ad = interstitialAd
        if (ad == null) {
            preloadInterstitialAd(activity.applicationContext)
            onComplete()
            return
        }
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                interstitialAd = null
                preloadInterstitialAd(activity.applicationContext)
                onComplete()
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                interstitialAd = null
                preloadInterstitialAd(activity.applicationContext)
                onComplete()
            }
        }
        ad.show(activity)
    }
}

@Composable
fun AdMobBanner(modifier: Modifier = Modifier) {
    var adLoaded by remember { mutableStateOf(false) }
    var adFailed by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(58.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(NavySurface)
            .border(1.dp, GlassBorder, RoundedCornerShape(14.dp))
            .testTag("home_admob_banner"),
        contentAlignment = Alignment.Center
    ) {
        if (!adLoaded || adFailed) {
            Text(
                text = if (adFailed) "AdMob Banner Slot (Test Mode)" else "Loading AdMob Banner...",
                style = MaterialTheme.typography.labelSmall,
                color = SoftSlate,
                modifier = Modifier.padding(horizontal = 12.dp)
            )
        }

        val adViewHolder = remember { arrayOfNulls<AdView>(1) }
        AndroidView(
            modifier = Modifier.fillMaxWidth(),
            factory = { ctx ->
                AdView(ctx).apply {
                    setAdSize(AdSize.BANNER)
                    adUnitId = AdConfig.BANNER_AD_UNIT_ID
                    adListener = object : AdListener() {
                        override fun onAdLoaded() {
                            adLoaded = true
                            adFailed = false
                        }

                        override fun onAdFailedToLoad(error: LoadAdError) {
                            adFailed = true
                            Log.w("AdMobBanner", "Banner failed: ${error.message}")
                        }
                    }
                    loadAd(AdRequest.Builder().build())
                    adViewHolder[0] = this
                }
            }
        )

        DisposableEffect(Unit) {
            onDispose {
                adViewHolder[0]?.destroy()
            }
        }
    }
}
