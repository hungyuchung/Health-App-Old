package com.example.healthapp

import android.content.Context
import com.google.firebase.Firebase
import com.google.firebase.appcheck.appCheck
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory

/** 正式版（上架 Google Play）：使用 Play Integrity 驗證。 */
object AppCheckSetup {
    const val IS_DEBUG_BUILD = false

    fun install(context: Context) {
        runCatching { Firebase.appCheck.installAppCheckProviderFactory(PlayIntegrityAppCheckProviderFactory.getInstance()) }
    }

    fun debugToken(context: Context): String? = null
}
