package com.example.healthapp.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.example.healthapp.data.Cheer
import com.example.healthapp.data.DoseLog
import com.example.healthapp.data.ElderProfile
import com.example.healthapp.data.Medication
import com.example.healthapp.data.Member
import com.example.healthapp.data.buildSlots
import com.example.healthapp.ui.elder.ElderHomeContent
import com.example.healthapp.ui.elder.ElderUi
import com.example.healthapp.ui.family.FamilyHomeContent
import com.example.healthapp.ui.family.FamilyUi
import com.example.healthapp.ui.family.MedicationListContent
import com.example.healthapp.ui.onboarding.WelcomeScreen
import com.example.healthapp.ui.theme.Clay
import com.example.healthapp.ui.theme.HealthTheme
import java.time.LocalDateTime

/** 預覽用的假資料（只給 Android Studio 的 Preview 使用，不會出現在正式 App） */
object SampleData {
    val now: LocalDateTime = LocalDateTime.of(2026, 12, 13, 8, 10)
    val today = now.toLocalDate().toString()
    val meds = listOf(
        Medication("m1", "降血壓藥", "1 顆", "飯後吃", listOf("08:00", "18:00"), createdAt = 1),
        Medication("m2", "維他命 B", "1 顆", "", listOf("08:00"), createdAt = 2),
        Medication("m3", "降血糖藥", "半顆", "飯前 30 分鐘", listOf("12:00"), createdAt = 3),
    )
    val profile = ElderProfile(name = "媽媽", streakDays = 5, lastFullDay = now.toLocalDate().minusDays(1).toString())
    val cheer = Cheer("c1", "小明", "FLOWER", "天氣冷記得穿外套", System.currentTimeMillis())

    fun elderUi(now: LocalDateTime = this.now, logs: List<DoseLog> = emptyList(), cheer: Cheer? = null) = ElderUi(
        loaded = true, profile = profile, meds = meds,
        slots = buildSlots(meds, logs, now.toLocalTime()), newCheer = cheer, now = now,
    )

    fun familyUi(): FamilyUi {
        val at = LocalDateTime.of(2026, 12, 13, 12, 50)
        val logs = listOf(
            DoseLog(today, "08:00", "m1", "降血壓藥", takenAt = 1_700_000_000_000),
            DoseLog(today, "08:00", "m2", "維他命 B", takenAt = 1_700_000_000_000),
        )
        return FamilyUi(
            loaded = true, profile = profile, meds = meds,
            slots = buildSlots(meds, logs, at.toLocalTime()),
            members = listOf(Member("u1", "小明")), now = at,
        )
    }
}

@Composable
private fun Frame(content: @Composable () -> Unit) = HealthTheme {
    Box(Modifier.fillMaxSize().background(Clay.Cream)) { content() }
}

@Preview(name = "歡迎", widthDp = 400, heightDp = 860)
@Composable
fun PreviewWelcome() = Frame { WelcomeScreen({}, {}) }

@Preview(name = "長輩首頁-該吃藥", widthDp = 400, heightDp = 1400)
@Composable
fun PreviewElderDue() = Frame {
    ElderHomeContent(SampleData.elderUi(cheer = SampleData.cheer), 1f, {}, {}, {}, {}, {}, {})
}

@Preview(name = "長輩首頁-吃完了", widthDp = 400, heightDp = 1200)
@Composable
fun PreviewElderDone() = Frame {
    val t = SampleData.today
    val logs = listOf(DoseLog(t, "08:00", "m1"), DoseLog(t, "08:00", "m2"))
    ElderHomeContent(SampleData.elderUi(LocalDateTime.of(2026, 12, 13, 9, 30), logs), 1f, {}, {}, {}, {}, {}, {}, initialCelebrate = true)
}

@Preview(name = "家人首頁", widthDp = 400, heightDp = 1500)
@Composable
fun PreviewFamilyHome() = Frame { FamilyHomeContent(SampleData.familyUi(), { _, _ -> }, {}, {}, {}) }

@Preview(name = "藥品清單", widthDp = 400, heightDp = 1000)
@Composable
fun PreviewMedList() = Frame { MedicationListContent(SampleData.familyUi(), {}, {}) }
