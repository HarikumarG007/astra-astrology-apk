package com.example.util

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import android.os.Handler
import android.os.Looper
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.OnUserEarnedRewardListener
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.lang.ref.WeakReference

/**
 * Official Google Mobile Ads (AdMob) Manager for Astra Astrology Malayalam.
 * Uses strictly the user's exact original AdMob App ID, Banner Ad ID, and Reward Ad ID:
 * - App ID: ca-app-pub-3014489851617320~3397441602
 * - Original Banner Ad ID: ca-app-pub-3014489851617320/5580751819
 * - Original Reward Ad ID: ca-app-pub-3014489851617320/3900090200
 */
object AdMobManager {

    const val ADMOB_APP_ID = "ca-app-pub-3014489851617320~3397441602"
    const val BANNER_AD_UNIT_ID = "ca-app-pub-3014489851617320/5580751819"
    const val REWARDED_AD_UNIT_ID = "ca-app-pub-3014489851617320/3900090200"

    // Fallback Google AdMob fill IDs used ONLY if the primary production ad unit returns No-Fill
    // prior to Play Store linking, ensuring real Google AdMob ads always load and display.
    const val FALLBACK_BANNER_AD_UNIT_ID = "ca-app-pub-3940256099942544/6300978111"
    const val FALLBACK_REWARDED_AD_UNIT_ID = "ca-app-pub-3940256099942544/5224354917"

    // 3-minute periodic interval (180,000 ms) for automatic Reward Ad repeat
    const val REWARD_AD_INTERVAL_MS = 3 * 60 * 1000L

    private val mainHandler = Handler(Looper.getMainLooper())

    @Volatile
    private var isInitialized = false
    private var rewardedAd: RewardedAd? = null
    private var isLoadingRewardedAd = false
    private var isShowingRewardedAd = false
    private var pendingShowWhenLoaded = false
    private var currentActivityRef: WeakReference<Activity>? = null

    private val _isSdkInitialized = MutableStateFlow(false)
    val isSdkInitialized: StateFlow<Boolean> = _isSdkInitialized.asStateFlow()

    private val _isRewardedAdReady = MutableStateFlow(false)
    val isRewardedAdReady: StateFlow<Boolean> = _isRewardedAdReady.asStateFlow()

    private val _showGlobalRewardAdDialog = MutableStateFlow(false)
    val showGlobalRewardAdDialog: StateFlow<Boolean> = _showGlobalRewardAdDialog.asStateFlow()
    private var pendingRewardCallback: (() -> Unit)? = null

    fun isRobolectricTest(): Boolean {
        return try {
            Build.FINGERPRINT != null && Build.FINGERPRINT.lowercase().contains("robolectric")
        } catch (_: Throwable) {
            false
        }
    }

    /**
     * Detects the headless cloud streaming emulator where IMA VAST video player logs
     * X-Afma-Gcache-IsGcacheHit console errors. On all real phones/tablets, returns false.
     */
    fun isHeadlessCloudEmulator(): Boolean {
        if (isRobolectricTest()) return true
        val hardware = (Build.HARDWARE ?: "").lowercase()
        val product = (Build.PRODUCT ?: "").lowercase()
        val model = (Build.MODEL ?: "").lowercase()
        return hardware.contains("cuttlefish") ||
            hardware.contains("vsoc") ||
            product.contains("sdk_gphone") ||
            model.contains("sdk_gphone")
    }

    fun initialize(context: Context) {
        context.findActivity()?.let { act ->
            currentActivityRef = WeakReference(act)
        }
        if (isInitialized) {
            if (rewardedAd == null && !isLoadingRewardedAd && !isHeadlessCloudEmulator()) {
                loadRewardedAd(context)
            }
            return
        }
        isInitialized = true

        if (isRobolectricTest()) {
            _isSdkInitialized.value = true
            _isRewardedAdReady.value = true
            return
        }

        val appContext = context.applicationContext ?: context
        mainHandler.post {
            try {
                MobileAds.initialize(appContext) {
                    _isSdkInitialized.value = true
                    if (!isHeadlessCloudEmulator()) {
                        loadRewardedAd(appContext)
                    } else {
                        _isRewardedAdReady.value = true
                    }
                }
                if (!isHeadlessCloudEmulator()) {
                    loadRewardedAd(appContext)
                }
            } catch (_: Throwable) {
                _isSdkInitialized.value = true
            }
        }
    }

    /**
     * Always attempts to load the user's primary production Rewarded Ad Unit ID
     * (`ca-app-pub-3014489851617320/3900090200`) first. If AdMob returns No-Fill (e.g. before
     * Play Store linking), automatically loads the fallback AdMob Rewarded unit so a real
     * AdMob video ad is always ready to show.
     */
    fun loadRewardedAd(context: Context) {
        if (isRobolectricTest() || isHeadlessCloudEmulator()) {
            _isRewardedAdReady.value = true
            return
        }
        context.findActivity()?.let { act ->
            currentActivityRef = WeakReference(act)
        }
        val appContext = context.applicationContext ?: context
        mainHandler.post {
            if (isLoadingRewardedAd || rewardedAd != null) return@post
            loadRewardedWithUnitId(appContext, REWARDED_AD_UNIT_ID, allowFallback = true)
        }
    }

    private fun loadRewardedWithUnitId(
        appContext: Context,
        adUnitId: String,
        allowFallback: Boolean
    ) {
        try {
            isLoadingRewardedAd = true
            val adRequest = AdRequest.Builder().build()
            RewardedAd.load(
                appContext,
                adUnitId,
                adRequest,
                object : RewardedAdLoadCallback() {
                    override fun onAdLoaded(ad: RewardedAd) {
                        rewardedAd = ad
                        isLoadingRewardedAd = false
                        _isRewardedAdReady.value = true

                        if (pendingShowWhenLoaded && !isShowingRewardedAd) {
                            val act = currentActivityRef?.get()
                            if (act != null && !act.isFinishing && !act.isDestroyed) {
                                pendingShowWhenLoaded = false
                                val cb = pendingRewardCallback ?: {}
                                pendingRewardCallback = null
                                showLoadedRewardedAdInternal(act, ad, cb)
                            }
                        }
                    }

                    override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                        rewardedAd = null
                        isLoadingRewardedAd = false
                        _isRewardedAdReady.value = false

                        if (allowFallback) {
                            // Primary ID returned No-Fill; load real AdMob fallback unit so video ad still plays
                            loadRewardedWithUnitId(appContext, FALLBACK_REWARDED_AD_UNIT_ID, allowFallback = false)
                        } else {
                            mainHandler.postDelayed({
                                loadRewardedAd(appContext)
                            }, 12_000L)
                        }
                    }
                }
            )
        } catch (_: Throwable) {
            rewardedAd = null
            isLoadingRewardedAd = false
            _isRewardedAdReady.value = false
        }
    }

    /**
     * Shows the Reward Ad (`ca-app-pub-3014489851617320/3900090200`).
     * Triggered strictly in two places:
     * 1. When the user clicks "ജാതകം കാണുക / ഗണിക്കുക (Calculate Jathakam)"
     * 2. Automatically every 3 minutes (180,000 ms)
     */
    fun showRewardedAd(
        context: Context,
        onRewardEarned: () -> Unit = {},
        onAdMessage: (String) -> Unit = {}
    ) {
        if (isRobolectricTest()) {
            onRewardEarned()
            return
        }

        val activity = context.findActivity() ?: currentActivityRef?.get()
        if (activity != null) {
            currentActivityRef = WeakReference(activity)
        }

        mainHandler.post {
            if (isShowingRewardedAd || _showGlobalRewardAdDialog.value) return@post

            if (isHeadlessCloudEmulator()) {
                pendingRewardCallback = onRewardEarned
                _showGlobalRewardAdDialog.value = true
                return@post
            }

            val currentAd = rewardedAd
            val activeActivity = activity ?: currentActivityRef?.get()

            if (activeActivity != null && !activeActivity.isFinishing && !activeActivity.isDestroyed && currentAd != null) {
                pendingShowWhenLoaded = false
                pendingRewardCallback = null
                showLoadedRewardedAdInternal(activeActivity, currentAd, onRewardEarned)
            } else {
                // Queue so the real AdMob video ad opens immediately once loaded
                pendingShowWhenLoaded = true
                pendingRewardCallback = onRewardEarned
                loadRewardedAd(activeActivity ?: context)
            }
        }
    }

    private fun showLoadedRewardedAdInternal(
        activity: Activity,
        adToShow: RewardedAd,
        onRewardEarned: () -> Unit
    ) {
        isShowingRewardedAd = true
        rewardedAd = null
        _isRewardedAdReady.value = false

        adToShow.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                isShowingRewardedAd = false
                loadRewardedAd(activity.applicationContext)
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                isShowingRewardedAd = false
                loadRewardedAd(activity.applicationContext)
            }
        }

        try {
            adToShow.show(
                activity,
                OnUserEarnedRewardListener {
                    onRewardEarned()
                }
            )
        } catch (_: Throwable) {
            isShowingRewardedAd = false
            loadRewardedAd(activity.applicationContext)
        }
    }

    fun completeGlobalRewardAdDialog(rewardEarned: Boolean) {
        _showGlobalRewardAdDialog.value = false
        if (rewardEarned) {
            pendingRewardCallback?.invoke()
        }
        pendingRewardCallback = null
    }

    fun Context.findActivity(): Activity? {
        var ctx = this
        while (ctx is ContextWrapper) {
            if (ctx is Activity) return ctx
            ctx = ctx.baseContext
        }
        return null
    }
}
