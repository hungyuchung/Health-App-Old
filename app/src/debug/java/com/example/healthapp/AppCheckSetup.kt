package com.example.healthapp

import android.content.Context
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.appCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory

/**
 * 測試版（Android Studio 直接安裝）：使用 App Check「偵錯權杖」。
 * 第一次開啟時會產生一組權杖，需要貼到 Firebase Console → App Check → 管理偵錯權杖，AI 功能才能使用。
 * 權杖可以在「家人端 → 設定」裡看到並複製，也會印在 Logcat（搜尋 DebugAppCheckProvider）。
 */
object AppCheckSetup {
    const val IS_DEBUG_BUILD = true

    fun install(context: Context) {
        runCatching {
            Firebase.appCheck.installAppCheckProviderFactory(DebugAppCheckProviderFactory.getInstance())
            // 先要一次權杖，讓偵錯權杖馬上產生（沒註冊前會失敗，沒關係）
            Firebase.appCheck.getAppCheckToken(false).addOnFailureListener {
                Log.i("AppCheckSetup", "App Check 尚未通過（偵錯權杖可能還沒貼到 Console）：${it.message}")
            }
        }
    }

    /** 讀出這支手機的偵錯權杖（App Check 函式庫存在手機裡的那一組） */
    fun debugToken(context: Context): String? = runCatching {
        val key = FirebaseApp.getInstance().persistenceKey
        context.getSharedPreferences("com.google.firebase.appcheck.debug.store.$key", Context.MODE_PRIVATE)
            .getString("com.google.firebase.appcheck.debug.DEBUG_SECRET", null)
    }.getOrNull()
}
