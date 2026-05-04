package com.krishna.ksgaming

import android.app.Activity
import android.content.Context
import android.view.ViewGroup
import android.widget.FrameLayout
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback

object BannerAds {
    fun loadInto(activity: Activity, container: FrameLayout): AdView {
        val adView = AdView(activity).apply {
            adUnitId = activity.getString(R.string.admob_banner_unit_id)
        }

        container.removeAllViews()
        container.addView(
            adView,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )

        container.post {
            adView.setAdSize(adaptiveSize(activity, container))
            adView.loadAd(AdRequest.Builder().build())
        }

        return adView
    }

    private fun adaptiveSize(context: Context, container: FrameLayout): AdSize {
        val density = context.resources.displayMetrics.density
        val widthPx = if (container.width > 0) {
            container.width
        } else {
            context.resources.displayMetrics.widthPixels
        }
        val adWidth = (widthPx / density).toInt()
        return AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(context, adWidth)
    }
}

object InterstitialAds {
    private const val MIN_GAME_STARTS_BETWEEN_ADS = 3
    private const val MIN_INTERVAL_MS = 2 * 60 * 1000L

    private var interstitialAd: InterstitialAd? = null
    private var isLoading = false
    private var gameStartsSinceLastAd = 0
    private var lastShownAt = 0L

    fun preload(context: Context) {
        if (isLoading || interstitialAd != null) return

        isLoading = true
        InterstitialAd.load(
            context.applicationContext,
            context.getString(R.string.admob_interstitial_unit_id),
            AdRequest.Builder().build(),
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) {
                    interstitialAd = ad
                    isLoading = false
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    interstitialAd = null
                    isLoading = false
                }
            }
        )
    }

    fun showBeforeGameIfReady(activity: Activity, onContinue: () -> Unit) {
        gameStartsSinceLastAd++

        val now = System.currentTimeMillis()
        val ad = interstitialAd
        val canShow = ad != null &&
            gameStartsSinceLastAd >= MIN_GAME_STARTS_BETWEEN_ADS &&
            now - lastShownAt >= MIN_INTERVAL_MS

        if (!canShow) {
            preload(activity)
            onContinue()
            return
        }

        interstitialAd = null
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                preload(activity)
                onContinue()
            }

            override fun onAdFailedToShowFullScreenContent(adError: com.google.android.gms.ads.AdError) {
                preload(activity)
                onContinue()
            }

            override fun onAdShowedFullScreenContent() {
                gameStartsSinceLastAd = 0
                lastShownAt = System.currentTimeMillis()
            }
        }
        ad.show(activity)
    }
}
