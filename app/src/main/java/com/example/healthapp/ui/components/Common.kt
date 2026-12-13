package com.example.healthapp.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.healthapp.data.DoseSlot
import com.example.healthapp.data.SlotStatus
import com.example.healthapp.ui.theme.Clay
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.util.Date
import java.util.Locale

/** Android 13 以上要先允許通知，鬧鐘才會跳出來 */
@Composable
fun RequestNotificationPermission() {
    if (Build.VERSION.SDK_INT < 33) return
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}

fun chineseDate(d: LocalDate = LocalDate.now()): String {
    val w = "一二三四五六日"[d.dayOfWeek.value - 1]
    return "${d.monthValue}月${d.dayOfMonth}日 星期$w"
}

/** 08:00 → 早上 8 點；13:30 → 下午 1 點 30 分（給語音與大字顯示用） */
fun spokenTime(time: String): String {
    val (h, m) = time.split(":").map { it.toInt() }
    val period = when (h) {
        in 0..4 -> "凌晨"
        in 5..10 -> "早上"
        in 11..12 -> "中午"
        in 13..17 -> "下午"
        else -> "晚上"
    }
    val h12 = if (h > 12) h - 12 else h
    return if (m == 0) "$period $h12 點" else "$period $h12 點 $m 分"
}

fun clockText(millis: Long): String = SimpleDateFormat("HH:mm", Locale.TAIWAN).format(Date(millis))

fun plantFor(streak: Int): Pair<String, String> = when {
    streak >= 14 -> "🌳" to "已經長成大樹了！"
    streak >= 7 -> "🪴" to "再 ${14 - streak} 天就會長成大樹"
    streak >= 3 -> "🌿" to "再 ${7 - streak} 天會長得更茂盛"
    else -> "🌱" to "連續 3 天按時吃藥，小樹就會長大"
}

/** 一個吃藥時段的列（長輩與家人共用） */
@Composable
fun SlotRow(slot: DoseSlot, modifier: Modifier = Modifier, trailing: @Composable (() -> Unit)? = null) {
    val (bg, chipText, chipBg, chipFg) = when (slot.status) {
        SlotStatus.DONE -> Quad(Clay.Surface, "✔ 已吃", Clay.GreenSoft, Clay.GreenInk)
        SlotStatus.DUE -> Quad(Clay.Butter, "⏰ 現在", Clay.Surface, Clay.ButterInk)
        SlotStatus.MISSED -> Quad(Clay.CoralSoft, "還沒吃", Clay.Surface, Clay.CoralInk)
        SlotStatus.UPCOMING -> Quad(Clay.Surface, "還沒到", Clay.Cream, Clay.InkSoft)
    }
    ClayCard(modifier = modifier.fillMaxWidth(), color = bg, elevation = 6.dp, cornerRadius = 24.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(slot.time, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = Clay.Ink)
                Text(
                    slot.meds.joinToString("、") { it.name },
                    style = MaterialTheme.typography.bodyLarge,
                    color = Clay.InkSoft,
                )
                if (slot.status == SlotStatus.DONE && slot.takenAt != null) {
                    Text("${clockText(slot.takenAt)} 吃的", style = MaterialTheme.typography.bodySmall, color = Clay.GreenInk)
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ClayChip(chipText, chipBg, chipFg)
                trailing?.invoke()
            }
        }
    }
}

private data class Quad(val a: androidx.compose.ui.graphics.Color, val b: String, val c: androidx.compose.ui.graphics.Color, val d: androidx.compose.ui.graphics.Color)
