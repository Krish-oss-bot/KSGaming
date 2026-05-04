package com.krishna.ksgaming

import android.app.Activity
import android.app.Application
import android.os.Bundle
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.appopen.AppOpenAd

class MyApplication : Application(), Application.ActivityLifecycleCallbacks, DefaultLifecycleObserver {

    private lateinit var appOpenAdManager: AppOpenAdManager
    private var currentActivity: Activity? = null

    override fun onCreate() {
        super<Application>.onCreate()

        MobileAds.initialize(this)
        registerActivityLifecycleCallbacks(this)
        ProcessLifecycleOwner.get().lifecycle.addObserver(this)

        appOpenAdManager = AppOpenAdManager()
        appOpenAdManager.loadAd(this)
    }

    override fun onStart(owner: LifecycleOwner) {
        val activity = currentActivity ?: return
        if (activity is MainActivity) {
            appOpenAdManager.loadAd(this)
            return
        }
        appOpenAdManager.showAdIfAvailable(activity)
    }

    override fun onActivityStarted(activity: Activity) {
        if (!appOpenAdManager.isShowingAd) currentActivity = activity
    }

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
    override fun onActivityResumed(activity: Activity) = Unit
    override fun onActivityPaused(activity: Activity) = Unit
    override fun onActivityStopped(activity: Activity) = Unit
    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
    override fun onActivityDestroyed(activity: Activity) = Unit

    private inner class AppOpenAdManager {
        private val prefs by lazy { getSharedPreferences("tod_prefs", MODE_PRIVATE) }

        private var appOpenAd: AppOpenAd? = null
        private var isLoadingAd = false
        var isShowingAd = false
            private set
        private var loadTime = 0L

        fun loadAd(application: Application) {
            if (isLoadingAd || isAdAvailable()) return

            isLoadingAd = true
            AppOpenAd.load(
                application,
                getString(R.string.admob_app_open_unit_id),
                AdRequest.Builder().build(),
                object : AppOpenAd.AppOpenAdLoadCallback() {
                    override fun onAdLoaded(ad: AppOpenAd) {
                        appOpenAd = ad
                        isLoadingAd = false
                        loadTime = System.currentTimeMillis()
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        isLoadingAd = false
                    }
                }
            )
        }

        fun showAdIfAvailable(activity: Activity) {
            val foregroundCount = prefs.getInt(PREF_FOREGROUND_COUNT, 0) + 1
            prefs.edit().putInt(PREF_FOREGROUND_COUNT, foregroundCount).apply()

            if (foregroundCount < MIN_FOREGROUNDS_BEFORE_APP_OPEN_AD) {
                loadAd(this@MyApplication)
                return
            }

            val ad = appOpenAd
            if (isShowingAd || ad == null || !isAdAvailable()) {
                loadAd(this@MyApplication)
                return
            }

            ad.fullScreenContentCallback = object : FullScreenContentCallback() {
                override fun onAdDismissedFullScreenContent() {
                    appOpenAd = null
                    isShowingAd = false
                    loadAd(this@MyApplication)
                }

                override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                    appOpenAd = null
                    isShowingAd = false
                    loadAd(this@MyApplication)
                }
            }

            isShowingAd = true
            ad.show(activity)
        }

        private fun isAdAvailable(): Boolean {
            val maxAgeMs = 4 * 60 * 60 * 1000L
            return appOpenAd != null && System.currentTimeMillis() - loadTime < maxAgeMs
        }
    }

    companion object {
        private const val PREF_FOREGROUND_COUNT = "foreground_count"
        private const val MIN_FOREGROUNDS_BEFORE_APP_OPEN_AD = 3
    }
}
