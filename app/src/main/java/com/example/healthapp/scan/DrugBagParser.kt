package com.example.healthapp.scan

/** 從藥袋辨識出的草稿，家人確認後才存檔 */
data class MedDraft(
    val name: String = "",
    val dosage: String = "",
    val note: String = "",
    val times: List<String> = emptyList(),
)

/**
 * 不靠網路的藥袋文字解析（規則式）。
 * 台灣藥袋常見寫法：「藥名：脈優錠 5mg」「每日 2 次」「每次 1 粒」「飯後」「睡前」、或 BID／TID 等縮寫。
 * 有網路時會優先用 Gemini 解析，這裡是備援。
 */
object DrugBagParser {
    private val chineseDigits = mapOf('一' to 1, '二' to 2, '兩' to 2, '三' to 3, '四' to 4)

    fun normalize(text: String): String = buildString {
        text.forEach { c ->
            append(
                when (c) {
                    in '０'..'９' -> '0' + (c - '０')
                    '：' -> ':'
                    '　' -> ' '
                    else -> c
                }
            )
        }
    }

    fun parse(raw: String): MedDraft {
        val text = normalize(raw)
        val lines = text.lines().map { it.trim() }.filter { it.isNotBlank() }

        val name = lines.firstNotNullOfOrNull { line ->
            Regex("^(藥名|品名|藥品名稱|商品名|中文名)\\s*:?\\s*(.+)$").find(line)?.groupValues?.get(2)?.trim()
        } ?: lines.firstOrNull { line ->
            Regex("(?i)(\\d+\\s*(mg|mcg|毫克|公絲))|\\b(tab|tablet|cap|capsule)s?\\b|[錠膠囊]").containsMatchIn(line) &&
                !line.contains("每") && !line.contains("次")
        }.orEmpty()

        val dosage = Regex("每次\\s*([0-9.]+|[一二兩三四半]+)\\s*(顆|粒|錠|片|包|匙|cc|CC|c\\.c\\.|ml|mL|毫升)")
            .find(text)?.let { "${it.groupValues[1]} ${it.groupValues[2]}" }.orEmpty()

        val notes = listOf("飯前", "飯後", "隨餐", "空腹", "睡前").filter { text.contains(it) }
        val note = if (notes.isEmpty()) "" else notes.joinToString("、") + "吃"

        val timesPerDay = Regex("(每日|每天|一天|一日)\\s*([1-4一二兩三四])\\s*次").find(text)?.groupValues?.get(2)?.let { d ->
            d.toIntOrNull() ?: chineseDigits[d.first()]
        } ?: when {
            Regex("(?i)\\bQID\\b").containsMatchIn(text) -> 4
            Regex("(?i)\\bTID\\b").containsMatchIn(text) -> 3
            Regex("(?i)\\bBID\\b").containsMatchIn(text) -> 2
            Regex("(?i)\\bQD\\b").containsMatchIn(text) -> 1
            else -> 0
        }
        val bedtime = text.contains("睡前") || Regex("(?i)\\bHS\\b").containsMatchIn(text)

        return MedDraft(name = name.take(40), dosage = dosage, note = note, times = timesFor(timesPerDay, bedtime))
    }

    /** 每天幾次 → 建議的提醒時間（家人可再調整） */
    fun timesFor(timesPerDay: Int, bedtime: Boolean): List<String> {
        val base = when (timesPerDay) {
            1 -> listOf("08:00")
            2 -> listOf("08:00", "18:00")
            3 -> listOf("08:00", "12:00", "18:00")
            4 -> listOf("08:00", "12:00", "18:00", "21:00")
            else -> emptyList()
        }
        return when {
            bedtime && timesPerDay <= 1 -> listOf("21:00")
            bedtime -> (base + "21:00").distinct().sorted()
            else -> base
        }
    }
}
