package com.autoquizdz.app.ads

import android.app.Activity
import android.app.Application
import android.content.Context
import android.os.Bundle
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import com.autoquizdz.app.BuildConfig
import com.google.android.gms.ads.*
import com.google.android.gms.ads.appopen.AppOpenAd
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import java.util.Date
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Centralized Google Mobile Ads + UMP Consent manager implementing:
 * - Banner Ads
 * - Frequency-capped Interstitial Ads (never during active quiz/exam/simulator)
 * - Voluntary Rewarded Ads (grants reward strictly after SDK completion callback)
 * - App Open Ads (4-hour expiration, suppressed during onboarding, active exam, simulator, or after interstitial)
 */
class AdManager(private val application: Application) :
    Application.ActivityLifecycleCallbacks,
    DefaultLifecycleObserver {

    companion object {
        // Exact supplied production IDs (also wired in release BuildConfig; debug uses Google official test IDs)
        const val SUPPLIED_APP_ID = "ca-app-pub-7333057565331280~6709635034"
        const val SUPPLIED_BANNER_UNIT_ID = "ca-app-pub-7333057565331280/9885307761"
        const val SUPPLIED_INTERSTITIAL_UNIT_ID = "ca-app-pub-7333057565331280/8649402661"
        const val SUPPLIED_REWARDED_UNIT_ID = "ca-app-pub-7333057565331280/5905700152"
        const val SUPPLIED_APP_OPEN_UNIT_ID = "ca-app-pub-7333057565331280/5995319164"

        private const val INTERSTITIAL_COOLDOWN_MS = 180_000L // 3 minutes minimum frequency cap
        private const val APP_OPEN_COOLDOWN_MS = 120_000L
        private const val APP_OPEN_EXPIRY_MS = 4L * 3600L * 1000L // 4 hours per Google spec
    }

    private val isMobileAdsInitialized = AtomicBoolean(false)
    @Volatile
    var canRequestAds: Boolean = false
        private set

    // Protected screen flags: block App Open & Interstitial ads during critical interactions
    @Volatile
    var isOnboardingActive: Boolean = false
    @Volatile
    var isExamOrQuizActive: Boolean = false
    @Volatile
    var isSimulatorActive: Boolean = false

    private var currentActivity: Activity? = null

    private var interstitialAd: InterstitialAd? = null
    private var isLoadingInterstitial = false
    private var lastInterstitialShownAt = 0L
    private var transitionCounter = 0

    private var rewardedAd: RewardedAd? = null
    private var isLoadingRewarded = false

    private var appOpenAd: AppOpenAd? = null
    private var isLoadingAppOpen = false
    private var isShowingFullScreenAd = false
    private var appOpenLoadedAt = 0L
    private var lastAppOpenShownAt = 0L

    fun registerLifecycleHooks() {
        application.registerActivityLifecycleCallbacks(this)
        ProcessLifecycleOwner.get().lifecycle.addObserver(this)
    }

    /**
     * Gather UMP consent if required, then initialize Google Mobile Ads SDK once.
     */
    fun gatherConsentAndInitialize(activity: Activity) {
        try {
            val params = ConsentRequestParameters.Builder()
                .setTagForUnderAgeOfConsent(false)
                .build()
            val consentInfo = UserMessagingPlatform.getConsentInformation(activity)
            consentInfo.requestConsentInfoUpdate(
                activity,
                params,
                {
                    UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) {
                        if (consentInfo.canRequestAds()) {
                            initializeMobileAdsSdk()
                        }
                    }
                },
                {
                    // Offline or UMP unreachable: initialize only if previous consent allows or non-restricted
                    if (consentInfo.canRequestAds() ||
                        consentInfo.consentStatus == ConsentInformation.ConsentStatus.NOT_REQUIRED
                    ) {
                        initializeMobileAdsSdk()
                    }
                }
            )
            if (consentInfo.canRequestAds()) {
                initializeMobileAdsSdk()
            }
        } catch (_: Throwable) {
            // Never crash or block offline learning if Play Services / UMP is unavailable on device
        }
    }

    private fun initializeMobileAdsSdk() {
        canRequestAds = true
        if (isMobileAdsInitialized.compareAndSet(false, true)) {
            try {
                MobileAds.initialize(application) {
                    preloadInterstitial()
                    preloadRewarded()
                    preloadAppOpen()
                }
            } catch (_: Throwable) {
                // Keep app 100% functional if SDK init fails
            }
        }
    }

    // --- Interstitial Ads ---
    fun preloadInterstitial() {
        if (!canRequestAds || isLoadingInterstitial || interstitialAd != null) return
        isLoadingInterstitial = true
        try {
            InterstitialAd.load(
                application,
                BuildConfig.ADMOB_INTERSTITIAL_ID,
                AdRequest.Builder().build(),
                object : InterstitialAdLoadCallback() {
                    override fun onAdLoaded(ad: InterstitialAd) {
                        interstitialAd = ad
                        isLoadingInterstitial = false
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        interstitialAd = null
                        isLoadingInterstitial = false
                    }
                }
            )
        } catch (_: Throwable) {
            isLoadingInterstitial = false
        }
    }

    /**
     * Called ONLY at natural transitions (after finishing a quiz, exam, or lesson).
     * Never shows during active questions, exams, onboarding, or the driving simulator.
     */
    fun maybeShowInterstitialAtTransition(activity: Activity?, onContinue: () -> Unit = {}) {
        transitionCounter++
        val now = System.currentTimeMillis()
        val blockedByScreen = isOnboardingActive || isExamOrQuizActive || isSimulatorActive
        val withinCooldown = (now - lastInterstitialShownAt) < INTERSTITIAL_COOLDOWN_MS
        val ad = interstitialAd

        if (activity == null || !canRequestAds || blockedByScreen || isShowingFullScreenAd ||
            withinCooldown || transitionCounter < 2 || ad == null
        ) {
            if (canRequestAds && ad == null) preloadInterstitial()
            onContinue()
            return
        }

        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdShowedFullScreenContent() {
                isShowingFullScreenAd = true
                lastInterstitialShownAt = System.currentTimeMillis()
            }

            override fun onAdDismissedFullScreenContent() {
                isShowingFullScreenAd = false
                interstitialAd = null
                preloadInterstitial()
                onContinue()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                isShowingFullScreenAd = false
                interstitialAd = null
                preloadInterstitial()
                onContinue()
            }
        }
        interstitialAd = null
        ad.show(activity)
    }

    // --- Rewarded Ads ---
    fun preloadRewarded() {
        if (!canRequestAds || isLoadingRewarded || rewardedAd != null) return
        isLoadingRewarded = true
        try {
            RewardedAd.load(
                application,
                BuildConfig.ADMOB_REWARDED_ID,
                AdRequest.Builder().build(),
                object : RewardedAdLoadCallback() {
                    override fun onAdLoaded(ad: RewardedAd) {
                        rewardedAd = ad
                        isLoadingRewarded = false
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        rewardedAd = null
                        isLoadingRewarded = false
                    }
                }
            )
        } catch (_: Throwable) {
            isLoadingRewarded = false
        }
    }

    fun isRewardedAdReady(): Boolean = canRequestAds && rewardedAd != null

    fun showVoluntaryRewardedAd(
        activity: Activity?,
        onRewardEarned: () -> Unit,
        onUnavailable: () -> Unit,
    ) {
        val ad = rewardedAd
        if (activity == null || !canRequestAds || ad == null || isShowingFullScreenAd) {
            preloadRewarded()
            onUnavailable()
            return
        }
        var rewardGrantedBySdk = false
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdShowedFullScreenContent() {
                isShowingFullScreenAd = true
            }

            override fun onAdDismissedFullScreenContent() {
                isShowingFullScreenAd = false
                rewardedAd = null
                preloadRewarded()
                if (rewardGrantedBySdk) {
                    onRewardEarned()
                }
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                isShowingFullScreenAd = false
                rewardedAd = null
                preloadRewarded()
                onUnavailable()
            }
        }
        rewardedAd = null
        ad.show(activity) {
            // Reward confirmed by Google Mobile Ads SDK callback
            rewardGrantedBySdk = true
        }
    }

    // --- App Open Ads ---
    fun preloadAppOpen() {
        if (!canRequestAds || isLoadingAppOpen || isAppOpenAdValid()) return
        isLoadingAppOpen = true
        try {
            AppOpenAd.load(
                application,
                BuildConfig.ADMOB_APP_OPEN_ID,
                AdRequest.Builder().build(),
                object : AppOpenAd.AppOpenAdLoadCallback() {
                    override fun onAdLoaded(ad: AppOpenAd) {
                        appOpenAd = ad
                        appOpenLoadedAt = Date().time
                        isLoadingAppOpen = false
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        appOpenAd = null
                        isLoadingAppOpen = false
                    }
                }
            )
        } catch (_: Throwable) {
            isLoadingAppOpen = false
        }
    }

    private fun isAppOpenAdValid(): Boolean {
        val ad = appOpenAd ?: return false
        val age = Date().time - appOpenLoadedAt
        return age in 0 until APP_OPEN_EXPIRY_MS && ad != null
    }

    override fun onStart(owner: LifecycleOwner) {
        // Triggered when app returns from background to foreground
        val act = currentActivity ?: return
        val now = System.currentTimeMillis()
        val justShowedInterstitial = (now - lastInterstitialShownAt) < 45_000L
        val withinCooldown = (now - lastAppOpenShownAt) < APP_OPEN_COOLDOWN_MS
        val blockedByScreen = isOnboardingActive || isExamOrQuizActive || isSimulatorActive

        if (!canRequestAds || blockedByScreen || isShowingFullScreenAd ||
            justShowedInterstitial || withinCooldown
        ) {
            return
        }

        if (!isAppOpenAdValid()) {
            appOpenAd = null
            preloadAppOpen()
            return
        }

        val ad = appOpenAd ?: return
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdShowedFullScreenContent() {
                isShowingFullScreenAd = true
                lastAppOpenShownAt = System.currentTimeMillis()
            }

            override fun onAdDismissedFullScreenContent() {
                isShowingFullScreenAd = false
                appOpenAd = null
                preloadAppOpen()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                isShowingFullScreenAd = false
                appOpenAd = null
                preloadAppOpen()
            }
        }
        appOpenAd = null
        ad.show(act)
    }

    // --- ActivityLifecycleCallbacks ---
    override fun onActivityStarted(activity: Activity) {
        if (!isShowingFullScreenAd) currentActivity = activity
    }

    override fun onActivityResumed(activity: Activity) {
        currentActivity = activity
    }

    override fun onActivityDestroyed(activity: Activity) {
        if (currentActivity === activity) currentActivity = null
    }

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {}
    override fun onActivityPaused(activity: Activity) {}
    override fun onActivityStopped(activity: Activity) {}
    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) {}
}

/**
 * Safe, policy-compliant Banner Ad composable placed away from interactive buttons/navigation.
 * Collapses cleanly when offline or before consent so it never blocks or crashes the UI.
 */
@Composable
fun AdMobBannerSlot(
    canRequestAds: Boolean,
    modifier: Modifier = Modifier,
) {
    if (!canRequestAds) return
    val context = LocalContext.current
    val adView = remember(context) {
        try {
            AdView(context).apply {
                setAdSize(AdSize.BANNER)
                adUnitId = BuildConfig.ADMOB_BANNER_ID
                loadAd(AdRequest.Builder().build())
            }
        } catch (_: Throwable) {
            null
        }
    }
    if (adView == null) return

    DisposableEffect(adView) {
        onDispose {
            try {
                adView.destroy()
            } catch (_: Throwable) {
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        AndroidView(factory = { adView })
    }
}
