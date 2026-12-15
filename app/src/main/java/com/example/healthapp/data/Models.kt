package com.example.healthapp.data

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

enum class UserRole { ELDER, FAMILY }

/** 一種藥品（由家人建立，存在 elders/{elderId}/medications） */
data class Medication(
    val id: String = "",
    val name: String = "",
    val dosage: String = "",          // 每次劑量，例如「1 顆」
    val note: String = "",            // 叮嚀，例如「飯後吃」
    val times: List<String> = emptyList(), // 每天提醒時間，例如 ["08:00", "18:00"]
    val active: Boolean = true,
    val createdAt: Long = 0L,
    val aiSummary: String = "",       // AI 產生的白話用藥說明（家人確認後儲存）
) {
    /** 給長輩看／聽的一句話描述 */
    fun describe(): String = buildString {
        append(name)
        if (dosage.isNotBlank()) append(" ").append(dosage)
        if (note.isNotBlank()) append("（").append(note).append("）")
    }
}

/** 一筆服藥紀錄（elders/{elderId}/logs），文件 ID 固定為 日期_時間_藥品ID，重複打卡不會重複記錄 */
data class DoseLog(
    val date: String = "",
    val time: String = "",
    val medId: String = "",
    val medName: String = "",
    val status: String = STATUS_TAKEN,
    val takenAt: Long = 0L,
) {
    companion object {
        const val STATUS_TAKEN = "TAKEN"
        fun docId(date: String, time: String, medId: String) = "${date}_${time.replace(":", "")}_$medId"
    }
}

/** 長輩的基本資料（elders/{elderId}） */
data class ElderProfile(
    val name: String = "",
    val streakDays: Int = 0,
    val lastFullDay: String = "",
    // 家人可遠端調整長輩手機的畫面
    val fontScale: Float = 1.0f,
    val showAppointments: Boolean = true,
    val showHealth: Boolean = true,
) {
    /** 連續天數：若中間斷了一天以上就歸零 */
    fun effectiveStreak(today: LocalDate = LocalDate.now()): Int =
        if (lastFullDay == today.toString() || lastFullDay == today.minusDays(1).toString()) streakDays else 0

    fun displayName(fallback: String = "長輩"): String = name.ifBlank { fallback }
}

/** 家人傳給長輩的鼓勵（elders/{elderId}/cheers） */
data class Cheer(
    val id: String = "",
    val fromName: String = "",
    val sticker: String = "",
    val message: String = "",
    val createdAt: Long = 0L,
)

data class Member(val uid: String = "", val name: String = "", val joinedAt: Long = 0L)

data class Sticker(val key: String, val emoji: String, val text: String)

object Stickers {
    val all = listOf(
        Sticker("LIKE", "👍", "讚喔！"),
        Sticker("FLOWER", "🌸", "送您花"),
        Sticker("STRONG", "💪", "加油！"),
        Sticker("LOVE", "❤️", "愛您喔"),
    )
    fun find(key: String): Sticker = all.firstOrNull { it.key == key } ?: all.first()
}

/** 回診／領藥（elders/{elderId}/appointments） */
data class Appointment(
    val id: String = "",
    val type: String = TYPE_HOSPITAL,
    val title: String = "",       // 例：台大醫院 心臟內科／社區藥局
    val doctor: String = "",      // 例：林醫師
    val location: String = "",    // 例：第一門診大樓 3 樓 21 診
    val date: String = "",        // 2026-12-20
    val time: String = "",        // 09:30
    val notes: String = "",       // 例：帶健保卡、慢性處方箋
) {
    val isRefill: Boolean get() = type == TYPE_REFILL
    val typeLabel: String get() = if (isRefill) "領藥" else "看醫生"
    val emoji: String get() = if (isRefill) "💊" else "🏥"

    fun dateTime(): LocalDateTime? = runCatching {
        LocalDateTime.of(LocalDate.parse(date), LocalTime.parse(time))
    }.getOrNull()

    companion object {
        const val TYPE_HOSPITAL = "HOSPITAL_VISIT"
        const val TYPE_REFILL = "REFILL_MEDICINE"
    }
}
