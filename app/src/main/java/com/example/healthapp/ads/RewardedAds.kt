package com.example.healthapp.ads

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.RequestConfiguration
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback

/**
 * 獎勵廣告（AdMob Rewarded Ad）。
 *
 * 早安康只在這一個地方放廣告：長輩「自己選擇」要看廣告換花。
 * - 不放橫幅、不放插頁式廣告，家人端完全沒有廣告
 * - 按下按鈕、確認之後才會去載入廣告（平常不會偷偷載入）
 * - 只接受「普遍級（G）」的廣告內容
 * - 目前用的是 Google 官方「測試用」廣告單元 ID，正式上架前再換成自己的
 */
object RewardedAds {
    /** Google 官方測試用的獎勵廣告單元 ID（https://developers.google.com/admob/android/test-ads） */
    private const val AD_UNIT_ID = "ca-app-pub-3940256099942544/5224354917"
    private const val TAG = "RewardedAds"

    @Volatile private var initialized = false

    private fun init(context: Context) {
        if (initialized) return
        initialized = true
        MobileAds.setRequestConfiguration(
            RequestConfiguration.Builder()
                .setMaxAdContentRating(RequestConfiguration.MAX_AD_CONTENT_RATING_G)
                .build()
        )
        // 官方建議在背景執行緒初始化，避免卡住畫面
        Thread { MobileAds.initialize(context.applicationContext) {} }.start()
    }

    /** 載入一則獎勵廣告 */
    fun load(context: Context, onLoaded: (RewardedAd) -> Unit, onFailed: (String) -> Unit) {
        init(context)
        RewardedAd.load(
            context,
            AD_UNIT_ID,
            AdRequest.Builder().build(),
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) = onLoaded(ad)
                override fun onAdFailedToLoad(error: LoadAdError) {
                    Log.w(TAG, "獎勵廣告載入失敗：${error.code} ${error.message}")
                    onFailed(error.message)
                }
            },
        )
    }

    /**
     * 播放廣告。onClosed(rewarded)：廣告關掉時呼叫，rewarded = 有沒有看完、拿到獎勵。
     * 中途關掉也沒關係，只是這次沒有花，不會扣任何東西。
     */
    fun show(activity: Activity, ad: RewardedAd, onClosed: (rewarded: Boolean) -> Unit) {
        var rewarded = false
        var done = false
        fun finish() { if (!done) { done = true; onClosed(rewarded) } }
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() = finish()
            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                Log.w(TAG, "獎勵廣告播放失敗：${error.message}")
                finish()
            }
        }
        ad.show(activity) { rewarded = true }
    }
}

/** 從 Compose 的 Context 找到目前的 Activity（播放全螢幕廣告需要） */
tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
