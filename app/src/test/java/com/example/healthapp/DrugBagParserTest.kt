package com.example.healthapp

import com.example.healthapp.data.DoseLog
import com.example.healthapp.data.Medication
import com.example.healthapp.data.SlotStatus
import com.example.healthapp.data.buildSlots
import com.example.healthapp.scan.DrugBagParser
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalTime

class DrugBagParserTest {
    @Test
    fun parsesTypicalTaiwanDrugBag() {
        val text = """
            ○○醫院 藥袋
            姓名：王大明
            藥名：脈優錠 5mg
            用法：每日２次 每次１粒 飯後服用
            副作用：頭暈、水腫
        """.trimIndent()
        val d = DrugBagParser.parse(text)
        assertEquals("脈優錠 5mg", d.name)
        assertEquals("1 粒", d.dosage)
        assertEquals("飯後吃", d.note)
        assertEquals(listOf("08:00", "18:00"), d.times)
    }

    @Test
    fun parsesAbbreviationAndBedtime() {
        val d = DrugBagParser.parse("Stilnox 10mg\nHS 每次 半 顆 睡前")
        assertEquals("Stilnox 10mg", d.name)
        assertEquals("半 顆", d.dosage)
        assertEquals(listOf("21:00"), d.times)
    }

    @Test
    fun chineseNumeralFrequency() {
        assertEquals(listOf("08:00", "12:00", "18:00"), DrugBagParser.parse("一天三次 飯前").times)
    }

    @Test
    fun slotStatuses() {
        val meds = listOf(Medication("a", "A", times = listOf("08:00", "12:00", "20:00")))
        val logs = listOf(DoseLog("2026-12-15", "08:00", "a"))
        val slots = buildSlots(meds, logs, LocalTime.of(12, 45))
        assertEquals(listOf(SlotStatus.DONE, SlotStatus.MISSED, SlotStatus.UPCOMING), slots.map { it.status })
        assertEquals(SlotStatus.DUE, buildSlots(meds, emptyList(), LocalTime.of(19, 40))[2].status)
    }
}
