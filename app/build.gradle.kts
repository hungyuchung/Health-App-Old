plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.google.services)
}

android {
    namespace = "com.example.healthapp"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.healthapp"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"
        // 只打包實體手機用的 CPU 架構（去掉模擬器用的 x86），APK 小很多、安裝更快
        ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a") }
    }

    buildTypes {
        release {
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.work.runtime.ktx)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    debugImplementation(libs.androidx.compose.ui.tooling)

    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    implementation(libs.firebase.firestore)
    implementation(libs.firebase.ai)                     // Gemini（透過 Firebase AI Logic，App 內不放 API 金鑰）
    // App Check：AI Logic 需要。測試版用「偵錯權杖」，正式版用 Play Integrity（見 src/debug 與 src/release）
    implementation(libs.firebase.appcheck)
    debugImplementation(libs.firebase.appcheck.debug)
    releaseImplementation(libs.firebase.appcheck.playintegrity)
    implementation(libs.mlkit.text.recognition.chinese)  // 藥袋中文文字辨識（離線）
    implementation(libs.kotlinx.coroutines.play.services)
    implementation(libs.play.services.ads)               // AdMob：只用在「取得更多花朵」的獎勵廣告

    testImplementation(libs.junit)
}
