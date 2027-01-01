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
    val showHelpLines: Boolean = true,
    // 🌸 花朵獎勵：按時吃藥得到花，用來做早安圖、解鎖背景
    val flowers: Int = 0,
    val unlockedBgs: List<String> = emptyList(),
    val lastFreeCardDate: String = "",
    val cardsMade: Int = 0,
    // 看廣告拿花的次數（每天重算）
    val adRewardDate: String = "",
    val adRewardCount: Int = 0,
) {
    /** 今天還可以看幾次廣告拿花 */
    fun adsLeft(today: LocalDate = LocalDate.now()): Int =
        (FlowerRules.AD_DAILY_MAX - if (adRewardDate == today.toString()) adRewardCount else 0).coerceAtLeast(0)

    /** 今天還能免費做一張早安圖嗎？ */
    fun hasFreeCard(today: LocalDate = LocalDate.now()): Boolean = lastFreeCardDate != today.toString()

    fun isUnlocked(bg: CardBackground): Boolean = bg.price == 0 || bg.key in unlockedBgs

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

/** 花朵獎勵規則（集中在這裡，方便在報告中說明） */
object FlowerRules {
    const val ON_TIME = 1          // 每次按時打卡（藥時前後 30 分鐘內）
    const val FULL_DAY = 2         // 一天的藥全部吃完
    const val STREAK_7 = 5         // 每連續 7 天
    const val EXTRA_CARD = 2       // 同一天第二張以後的早安圖
    const val ON_TIME_WINDOW_MIN = 30L
    // 看廣告拿花：刻意比吃藥少，避免「看廣告」取代「按時吃藥」的動機
    const val AD_REWARD = 1        // 看完一段獎勵廣告
    const val AD_DAILY_MAX = 10    // 每天最多 10 次（測試與展示用；正式版建議改回 2）
}

/** 早安圖背景（全部用程式畫出來，不需要圖片素材；price=0 表示免費） */
enum class CardBackground(val key: String, val label: String, val price: Int) {
    SUNRISE("sunrise", "日出", 0),
    SKY("sky", "藍天", 0),
    BLOSSOM("blossom", "小花", 0),
    LOTUS("lotus", "荷花池", 5),
    NIGHT("night", "星空", 5),
    FESTIVE("festive", "喜氣", 8),
    PHOTO("photo", "我的照片", 0);

    companion object {
        fun of(key: String): CardBackground = entries.firstOrNull { it.key == key } ?: SUNRISE
        val drawn get() = entries.filter { it != PHOTO }
    }
}

object CardTexts {
    val greetings = listOf(
        "早安！平安喜樂",
        "早安 今天也要開心",
        "午安 記得多喝水",
        "晚安 祝你好夢",
        "身體健康 萬事如意",
        "天天開心 笑口常開",
        "謝謝你的關心",
        "我很好 不用擔心",
    )
    val stickers = listOf("", "🌸", "🌞", "🍵", "❤️", "🌻", "🌈", "👍")
    const val MAX_CUSTOM_LENGTH = 24
}

/** 進階模式：文字樣式（存成簡短代號，家人手機會畫出一樣的效果） */
object CardStyle {
    // 字體
    const val FONT_HUNINN = "huninn"   // 粉圓（可愛）
    const val FONT_SERIF = "serif"     // 明體（思源宋體 Black，最有長輩圖的味道）
    const val FONT_SANS = "sans"       // 黑體（系統字型，粗）
    val fonts = listOf(FONT_HUNINN to "粉圓", FONT_SERIF to "明體", FONT_SANS to "黑體")

    // 顏色（auto = 依背景自動配色）
    val colors = listOf("auto", "red", "gold", "rainbow", "white", "blue", "green", "purple", "goldgrad")

    // 大小、位置
    val sizes = listOf("S" to "小", "M" to "中", "L" to "大")
    val positions = listOf("top" to "上面", "middle" to "中間", "bottom" to "下面")
}

/** 一張早安圖（elders/{elderId}/cards）。只存參數，家人手機會重新畫出同一張圖 */
data class MorningCard(
    val id: String = "",
    val background: String = CardBackground.SUNRISE.key,
    val greeting: String = CardTexts.greetings.first(),
    val sticker: String = "🌸",
    val date: String = "",
    val createdAt: Long = 0L,
    val liked: Boolean = false,
    val font: String = CardStyle.FONT_HUNINN,
    val color: String = "auto",
    val size: String = "M",
    val position: String = "top",
)
