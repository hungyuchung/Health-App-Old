package com.example.healthapp.data

import java.time.LocalTime

enum class SlotStatus { DONE, DUE, MISSED, UPCOMING }

/** 同一個時間要吃的所有藥，合成一個「時段」，長輩只要按一次 */
data class DoseSlot(
    val time: String,
    val meds: List<Medication>,
    val takenMedIds: Set<String>,
    val takenAt: Long?,
    val status: SlotStatus,
)

object DoseRules {
    /** 提醒時間前幾分鐘開始顯示「現在要吃」 */
    const val DUE_BEFORE_MIN = 30
    /** 超過提醒時間幾分鐘還沒吃，算「忘了吃」並通知家人 */
    const val LATE_AFTER_MIN = 30
}

fun minutesOf(time: String): Int {
    val t = LocalTime.parse(time)
    return t.hour * 60 + t.minute
}

fun formatTime(hour: Int, minute: Int): String = "%02d:%02d".format(hour, minute)

fun buildSlots(meds: List<Medication>, logs: List<DoseLog>, now: LocalTime = LocalTime.now()): List<DoseSlot> {
    val active = meds.filter { it.active }
    val nowMin = now.hour * 60 + now.minute
    return active.flatMap { it.times }.distinct().sorted().map { time ->
        val slotMeds = active.filter { time in it.times }
        val taken = logs.filter { it.time == time && it.status == DoseLog.STATUS_TAKEN }
        val takenIds = taken.map { it.medId }.toSet()
        val t = minutesOf(time)
        val status = when {
            slotMeds.all { it.id in takenIds } -> SlotStatus.DONE
            nowMin < t - DoseRules.DUE_BEFORE_MIN -> SlotStatus.UPCOMING
            nowMin <= t + DoseRules.LATE_AFTER_MIN -> SlotStatus.DUE
            else -> SlotStatus.MISSED
        }
        DoseSlot(time, slotMeds, takenIds, taken.maxOfOrNull { it.takenAt }, status)
    }
}

fun expectedDoseCount(meds: List<Medication>): Int = meds.filter { it.active }.sumOf { it.times.distinct().size }
