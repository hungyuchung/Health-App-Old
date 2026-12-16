package com.example.healthapp.ui

import com.example.healthapp.data.CardBackground
import com.example.healthapp.data.CardTexts
import com.example.healthapp.data.CardStyle
import com.example.healthapp.data.MorningCard
import com.example.healthapp.ui.cards.ElderCardsContent
import com.example.healthapp.ui.cards.MorningCardArt
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.example.healthapp.data.Appointment
import com.example.healthapp.data.Cheer
import com.example.healthapp.data.DoseLog
import com.example.healthapp.data.ElderProfile
import com.example.healthapp.data.Medication
import com.example.healthapp.data.Member
import com.example.healthapp.data.buildSlots
import com.example.healthapp.ui.elder.ElderAppContent
import com.example.healthapp.ui.elder.ElderHomeContent
import com.example.healthapp.ui.elder.ElderTab
import com.example.healthapp.ui.family.AppointmentListContent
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
    val profile = ElderProfile(name = "媽媽", streakDays = 5, lastFullDay = now.toLocalDate().minusDays(1).toString(),
        flowers = 12, cardsMade = 6)
    val card = MorningCard("k1", CardBackground.SUNRISE.key, "早安！平安喜樂", "🌸", now.toLocalDate().toString())
    val appointments = listOf(
        Appointment("a1", Appointment.TYPE_HOSPITAL, "台大醫院 心臟內科", "林醫師", "第一門診大樓 3 樓 21 診",
            now.toLocalDate().plusDays(1).toString(), "09:30", "健保卡、上次的檢查報告"),
        Appointment("a2", Appointment.TYPE_REFILL, "社區藥局 領慢性處方箋", "", "家附近的大樹藥局",
            now.toLocalDate().plusDays(12).toString(), "15:00", "慢性處方箋、健保卡"),
    )
    val cheer = Cheer("c1", "小明", "FLOWER", "天氣冷記得穿外套", System.currentTimeMillis())

    fun elderUi(now: LocalDateTime = this.now, logs: List<DoseLog> = emptyList(), cheer: Cheer? = null) = ElderUi(
        loaded = true, profileLoaded = true, profile = profile,
        meds = meds.map { if (it.id == "m1") it.copy(aiSummary = "這是控制血壓的藥，每天都要吃，就算量起來正常也不要自己停藥喔。") else it },
        slots = buildSlots(meds, logs, now.toLocalTime()), newCheer = cheer, now = now, appointments = appointments,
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
            members = listOf(Member("u1", "小明")), now = at, appointments = appointments, latestCard = card,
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

@Preview(name = "長輩-看醫生分頁", widthDp = 400, heightDp = 1100)
@Composable
fun PreviewElderAppointments() = Frame {
    val ui = SampleData.elderUi()
    ElderAppContent(ui, {}, initialTab = ElderTab.APPOINTMENTS) { }
}

@Preview(name = "長輩-健康知識分頁", widthDp = 400, heightDp = 1700)
@Composable
fun PreviewElderHealth() = Frame {
    ElderAppContent(SampleData.elderUi(), {}, initialTab = ElderTab.HEALTH) { }
}

@Preview(name = "家人-回診清單", widthDp = 400, heightDp = 1100)
@Composable
fun PreviewFamilyAppointments() = Frame { AppointmentListContent(SampleData.familyUi(), {}) }

@Preview(name = "長輩首頁-吃完了", widthDp = 400, heightDp = 1200)
@Composable
fun PreviewElderDone() = Frame {
    val t = SampleData.today
    val logs = listOf(DoseLog(t, "08:00", "m1"), DoseLog(t, "08:00", "m2"))
    ElderHomeContent(SampleData.elderUi(LocalDateTime.of(2026, 12, 13, 9, 30), logs), 1f, {}, {}, {}, {}, {}, {}, initialCelebrate = true)
}

@Preview(name = "家人首頁", widthDp = 400, heightDp = 1500)
@Composable
fun PreviewFamilyHome() = Frame { FamilyHomeContent(SampleData.familyUi(), { _, _ -> }, {}, {}, {}, {}) }

@Preview(name = "藥品清單", widthDp = 400, heightDp = 1000)
@Composable
fun PreviewMedList() = Frame { MedicationListContent(SampleData.familyUi(), {}) }

@Preview(name = "長輩-早安圖分頁", widthDp = 400, heightDp = 2300)
@Composable
fun PreviewElderCards() = Frame {
    val ui = SampleData.elderUi()
    ElderAppContent(ui, {}, initialTab = ElderTab.CARDS, cardsTab = {
        ElderCardsContent(ui.profile, ui.now.toLocalDate(), null, null, {}, {}, {}, { _, _ -> })
    }) { }
}

@Preview(name = "早安圖背景一覽", widthDp = 400, heightDp = 620)
@Composable
fun PreviewCardGallery() = Frame {
    val g = CardTexts.greetings
    Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        CardBackground.drawn.chunked(3).forEachIndexed { r, row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEachIndexed { i, bg ->
                    val k = r * 3 + i
                    MorningCardArt(
                        MorningCard(background = bg.key, greeting = g[k % g.size], sticker = CardTexts.stickers[(k % 7) + 1]),
                        Modifier.weight(1f).clip(RoundedCornerShape(12.dp)), dateText = "12月15日 星期二",
                    )
                }
            }
        }
    }
}

@Preview(name = "早安圖-進階模式", widthDp = 400, heightDp = 1500)
@Composable
fun PreviewCardAdvanced() = Frame {
    ElderCardsContent(SampleData.profile, SampleData.now.toLocalDate(), null, null, {}, {}, {}, { _, _ -> }, initialAdvanced = true)
}

@Preview(name = "早安圖-文字樣式", widthDp = 400, heightDp = 620)
@Composable
fun PreviewCardStyles() = Frame {
    val samples = listOf(
        MorningCard(background = "sunrise", greeting = "早安！平安喜樂", sticker = "🌸", font = CardStyle.FONT_SERIF, color = "rainbow"),
        MorningCard(background = "festive", greeting = "身體健康 萬事如意", sticker = "", font = CardStyle.FONT_SERIF, color = "goldgrad", size = "L", position = "middle"),
        MorningCard(background = "sky", greeting = "早安 孫子們 阿嬤想你們", sticker = "❤️", font = CardStyle.FONT_SANS, color = "red", position = "bottom"),
        MorningCard(background = "night", greeting = "晚安 祝你好夢", sticker = "🌙", font = CardStyle.FONT_HUNINN, color = "white", size = "S"),
        MorningCard(background = "lotus", greeting = "謝謝你的關心", sticker = "🍵", font = CardStyle.FONT_SERIF, color = "purple", size = "L"),
        MorningCard(background = "blossom", greeting = "天天開心 笑口常開", sticker = "🌻", font = CardStyle.FONT_SANS, color = "rainbow", size = "L", position = "middle"),
    )
    Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        samples.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { MorningCardArt(it, Modifier.weight(1f).clip(RoundedCornerShape(12.dp)), dateText = "12月16日 星期三") }
            }
        }
    }
}
