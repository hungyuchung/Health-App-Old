package com.example.healthapp.ui.elder

import com.example.healthapp.ui.components.AppIcons
import com.example.healthapp.ui.cards.ElderCardsScreen
import com.example.healthapp.ui.components.ClayIcon
import com.example.healthapp.ui.components.IconText
import android.app.Application
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.healthapp.data.Cheer
import com.example.healthapp.data.DoseSlot
import com.example.healthapp.data.SlotStatus
import com.example.healthapp.data.Stickers
import com.example.healthapp.ui.components.ClayButton
import com.example.healthapp.ui.components.ClayCard
import com.example.healthapp.ui.components.ClayRoundButton
import com.example.healthapp.ui.components.RequestNotificationPermission
import com.example.healthapp.ui.components.SectionTitle
import com.example.healthapp.ui.components.SlotRow
import com.example.healthapp.ui.components.chineseDate
import com.example.healthapp.ui.components.plantFor
import com.example.healthapp.ui.components.rememberSpeaker
import com.example.healthapp.ui.components.spokenTime
import com.example.healthapp.ui.theme.Clay
import kotlinx.coroutines.delay

@Composable
fun ElderHomeScreen(
    elderId: String,
    fontScale: Float,
    onFontScale: (Float) -> Unit,
    onShowPairing: () -> Unit,
    onResetRole: () -> Unit,
) {
    val app = LocalContext.current.applicationContext as Application
    val vm: ElderViewModel = viewModel(key = "elder_$elderId") { ElderViewModel(app, elderId) }
    val ui by vm.ui.collectAsStateWithLifecycle()
    val speaker = rememberSpeaker()
    RequestNotificationPermission()
    // 家人在他的手機改了字體大小 → 套用到這支手機
    LaunchedEffect(ui.profileLoaded, ui.profile.fontScale) {
        if (ui.profileLoaded && kotlin.math.abs(ui.profile.fontScale - fontScale) > 0.01f) onFontScale(ui.profile.fontScale)
    }
    ElderAppContent(
        ui = ui,
        onSpeak = speaker::speak,
        cardsTab = {
            ElderCardsScreen(
                profile = ui.profile,
                today = ui.now.toLocalDate(),
                onSpeak = speaker::speak,
                onSave = vm::saveCard,
                onUnlock = vm::unlock,
                onAdReward = vm::rewardAd,
            )
        },
    ) {
        ElderHomeContent(
            ui = ui,
            fontScale = fontScale,
            onSpeak = speaker::speak,
            onCheckIn = vm::checkIn,
            onDismissCheer = vm::dismissCheer,
            onFontScale = { onFontScale(it); vm.setFontScale(it) },
            onShowPairing = onShowPairing,
            onResetRole = onResetRole,
        )
    }
}

/** 純畫面（不碰資料庫），方便 Android Studio 預覽與截圖測試 */
@Composable
fun ElderHomeContent(
    ui: ElderUi,
    fontScale: Float,
    onSpeak: (String) -> Unit,
    onCheckIn: (DoseSlot) -> Unit,
    onDismissCheer: (Cheer) -> Unit,
    onFontScale: (Float) -> Unit,
    onShowPairing: () -> Unit,
    onResetRole: () -> Unit,
    initialCelebrate: Boolean = false,
) {
    val haptic = LocalHapticFeedback.current
    var celebrate by remember { mutableStateOf(initialCelebrate) }
    var showSettings by remember { mutableStateOf(false) }

    val name = ui.profile.displayName("您")
    val hour = ui.now.hour
    val greeting = when (hour) {
        in 4..10 -> "早安"
        in 11..17 -> "午安"
        else -> "晚安"
    }
    // 目前最該吃的時段：先找「現在」，再找「忘了吃」
    val current = ui.slots.firstOrNull { it.status == SlotStatus.DUE } ?: ui.slots.lastOrNull { it.status == SlotStatus.MISSED }
    val next = ui.slots.firstOrNull { it.status == SlotStatus.UPCOMING }
    val streak = ui.profile.effectiveStreak(ui.now.toLocalDate())

    LaunchedEffect(celebrate) {
        if (celebrate && !initialCelebrate) {
            delay(6_000)
            celebrate = false
        }
    }

    fun summarySpeech(): String = buildString {
        append("$greeting，$name。")
        when {
            current != null -> append("現在要吃${spokenTime(current.time)}的藥：${current.meds.joinToString("，") { it.describe() }}。吃完請按，我吃好了。")
            ui.slots.isEmpty() -> append("家人還沒有幫您設定藥品。")
            next != null -> append("現在沒有要吃的藥。下一次是${spokenTime(next.time)}。")
            else -> append("今天的藥都吃完了，真棒！")
        }
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("$greeting，$name", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold, color = Clay.Ink)
                    Text(chineseDate(ui.now.toLocalDate()), style = MaterialTheme.typography.titleMedium, color = Clay.InkSoft)
                }
                ClayRoundButton(AppIcons.Speaker, "唸給我聽", onClick = { onSpeak(summarySpeech()) })
            }
        }

        ui.newCheer?.let { cheer ->
            item { CheerCard(cheer, onSpeak, onDismiss = { onDismissCheer(cheer) }) }
        }

        item {
            AnimatedVisibility(celebrate) {
                ClayCard(color = Clay.GreenSoft, modifier = Modifier.fillMaxWidth()) {
                    Text("🎉 太棒了！", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = Clay.GreenInk)
                    Text("已經告訴家人您吃藥了", style = MaterialTheme.typography.titleMedium, color = Clay.GreenInk)
                    if (ui.earnedFlowers > 0) {
                        Spacer(Modifier.height(8.dp))
                        Text("得到 🌸 ${ui.earnedFlowers} 朵花，可以拿去做早安圖！", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Clay.CoralInk)
                    }
                }
            }
        }

        item {
            NowCard(
                loaded = ui.loaded,
                current = current,
                next = next,
                hasAny = ui.slots.isNotEmpty(),
                onTaken = { slot ->
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onCheckIn(slot)
                    celebrate = true
                    onSpeak("太棒了！已經幫您記錄，家人也會知道喔。")
                },
            )
        }

        if (ui.slots.isNotEmpty()) {
            item { SectionTitle("今天的藥") }
            items(ui.slots, key = { it.time }) { slot ->
                SlotRow(slot, trailing = if (slot.status == SlotStatus.MISSED && slot != current) {
                    {
                        TextButton(onClick = {
                            onCheckIn(slot)
                            celebrate = true
                        }) { Text("我有吃", style = MaterialTheme.typography.labelLarge, color = Clay.CoralInk) }
                    }
                } else null)
            }
        }

        if (ui.meds.any { it.active }) {
            item { SectionTitle("我的藥（按一下聽說明）") }
            items(ui.meds.filter { it.active }, key = { "med_" + it.id }) { med ->
                ClayCard(
                    color = Clay.Surface, elevation = 6.dp, cornerRadius = 24.dp, modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        onSpeak(buildString {
                            append(med.describe().replace("（", "，").replace("）", ""))
                            append("。每天 ${med.times.joinToString("、") { spokenTime(it) }} 吃。")
                            if (med.aiSummary.isNotBlank()) append(med.aiSummary)
                        })
                    },
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(med.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Clay.Ink)
                            val detail = listOf(med.dosage, med.note).filter { it.isNotBlank() }.joinToString("，")
                            if (detail.isNotBlank()) Text(detail, style = MaterialTheme.typography.bodyLarge, color = Clay.InkSoft)
                        }
                        ClayIcon(AppIcons.Speaker, Clay.ButterInk, Clay.Butter, size = 48.dp, elevation = 3.dp)
                    }
                    if (med.aiSummary.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(med.aiSummary, style = MaterialTheme.typography.bodyMedium, color = Clay.Ink)
                    }
                }
            }
        }

        item {
            val (plant, hint) = plantFor(streak)
            ClayCard(color = Clay.GreenSoft, modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(plant, style = MaterialTheme.typography.displayLarge)
                    Spacer(Modifier.width(16.dp))
                    Column {
                        Text(
                            if (streak > 0) "連續 $streak 天按時吃藥" else "健康小樹",
                            style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Clay.GreenInk,
                        )
                        Text(hint, style = MaterialTheme.typography.bodyMedium, color = Clay.GreenInk)
                    }
                }
            }
        }

        item {
            TextButton(onClick = { showSettings = true }, modifier = Modifier.fillMaxWidth()) {
                IconText(AppIcons.Settings, "設定", MaterialTheme.typography.titleMedium, Clay.InkSoft, fontWeight = null)
            }
        }
    }

    if (showSettings) {
        ElderSettingsDialog(
            fontScale = fontScale,
            onFontScale = onFontScale,
            onShowPairing = { showSettings = false; onShowPairing() },
            onResetRole = { showSettings = false; onResetRole() },
            onDismiss = { showSettings = false },
        )
    }
}

@Composable
private fun NowCard(loaded: Boolean, current: DoseSlot?, next: DoseSlot?, hasAny: Boolean, onTaken: (DoseSlot) -> Unit) {
    when {
        !loaded -> ClayCard(Modifier.fillMaxWidth()) {
            Text("讀取中…", style = MaterialTheme.typography.titleLarge, color = Clay.InkSoft)
        }
        current != null -> {
            val late = current.status == SlotStatus.MISSED
            ClayCard(color = if (late) Clay.CoralSoft else Clay.Butter, modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(24.dp)) {
                IconText(
                    if (late) AppIcons.Alarm else AppIcons.Pill,
                    if (late) "${current.time} 的藥還沒吃喔" else "現在該吃藥了",
                    MaterialTheme.typography.headlineSmall,
                    if (late) Clay.CoralInk else Clay.ButterInk,
                )
                Spacer(Modifier.height(4.dp))
                Text(spokenTime(current.time), style = MaterialTheme.typography.titleMedium, color = Clay.InkSoft)
                Spacer(Modifier.height(16.dp))
                current.meds.filter { it.id !in current.takenMedIds }.forEach { med ->
                    Text("・${med.name}", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = Clay.Ink)
                    val detail = listOf(med.dosage, med.note).filter { it.isNotBlank() }.joinToString("，")
                    if (detail.isNotBlank()) {
                        Text("   $detail", style = MaterialTheme.typography.titleMedium, color = Clay.InkSoft)
                    }
                    Spacer(Modifier.height(8.dp))
                }
                Spacer(Modifier.height(12.dp))
                ClayButton(
                    text = "我吃好了",
                    icon = AppIcons.Check,
                    onClick = { onTaken(current) },
                    minHeight = 88.dp,
                    textStyle = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        !hasAny -> ClayCard(color = Clay.Sky, modifier = Modifier.fillMaxWidth()) {
            IconText(AppIcons.Clipboard, "還沒有設定藥品", MaterialTheme.typography.headlineSmall, Clay.SkyInk)
            Spacer(Modifier.height(8.dp))
            Text("請家人在他的手機上幫您新增藥品，時間到了這支手機就會提醒您。", style = MaterialTheme.typography.bodyLarge, color = Clay.Ink)
        }
        else -> ClayCard(color = Clay.GreenSoft, modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(24.dp)) {
            IconText(
                if (next != null) AppIcons.Smile else AppIcons.Check,
                if (next != null) "現在不用吃藥" else "今天的藥都吃完了！",
                MaterialTheme.typography.headlineSmall, Clay.GreenInk,
            )
            if (next != null) {
                Spacer(Modifier.height(8.dp))
                Text("下一次：${spokenTime(next.time)}", style = MaterialTheme.typography.titleLarge, color = Clay.Ink)
                Text("時間到了手機會響，提醒您", style = MaterialTheme.typography.bodyMedium, color = Clay.InkSoft)
            }
        }
    }
}

@Composable
private fun CheerCard(cheer: Cheer, onSpeak: (String) -> Unit, onDismiss: () -> Unit) {
    val sticker = Stickers.find(cheer.sticker)
    val from = cheer.fromName.ifBlank { "家人" }
    LaunchedEffect(cheer.id) {
        onSpeak("$from 傳給您：${sticker.text}。${cheer.message}")
    }
    ClayCard(color = Clay.Lavender, modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(sticker.emoji, style = MaterialTheme.typography.displayMedium)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text("$from 傳給您", style = MaterialTheme.typography.titleMedium, color = Clay.LavenderInk)
                Text(sticker.text, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = Clay.Ink)
                if (cheer.message.isNotBlank()) {
                    Text("「${cheer.message}」", style = MaterialTheme.typography.bodyLarge, color = Clay.Ink)
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ClayButton("再聽", icon = AppIcons.Speaker, onClick = { onSpeak("$from 傳給您：${sticker.text}。${cheer.message}") },
                color = Clay.Surface, contentColor = Clay.LavenderInk, minHeight = 60.dp,
                textStyle = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            ClayButton("知道了", onClick = onDismiss, color = Clay.LavenderInk, minHeight = 60.dp,
                textStyle = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun ElderSettingsDialog(
    fontScale: Float,
    onFontScale: (Float) -> Unit,
    onShowPairing: () -> Unit,
    onResetRole: () -> Unit,
    onDismiss: () -> Unit,
) {
    var confirmReset by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Clay.Surface,
        title = { Text("設定", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("字的大小", style = MaterialTheme.typography.titleMedium, color = Clay.InkSoft)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    listOf(1.0f to "大", 1.2f to "特大").forEach { (scale, label) ->
                        val selected = kotlin.math.abs(fontScale - scale) < 0.01f
                        ClayButton(
                            label, onClick = { onFontScale(scale) },
                            color = if (selected) Clay.Green else Clay.Cream,
                            contentColor = if (selected) androidx.compose.ui.graphics.Color.White else Clay.Ink,
                            minHeight = 60.dp, modifier = Modifier.weight(1f),
                        )
                    }
                }
                ClayButton("顯示配對號碼", icon = AppIcons.Link, onClick = onShowPairing, color = Clay.Sky, contentColor = Clay.SkyInk,
                    minHeight = 60.dp, textStyle = MaterialTheme.typography.titleMedium, modifier = Modifier.fillMaxWidth())
                if (!confirmReset) {
                    TextButton(onClick = { confirmReset = true }) {
                        Text("切換身分（給家人操作）", style = MaterialTheme.typography.bodyMedium, color = Clay.InkSoft)
                    }
                } else {
                    Text("確定要切換嗎？這支手機將不再提醒吃藥。", style = MaterialTheme.typography.bodyMedium, color = Clay.CoralInk, textAlign = TextAlign.Start)
                    ClayButton("確定切換", onClick = onResetRole, color = Clay.Coral, minHeight = 56.dp,
                        textStyle = MaterialTheme.typography.titleMedium, modifier = Modifier.fillMaxWidth())
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("關閉", style = MaterialTheme.typography.titleMedium, color = Clay.GreenInk) }
        },
    )
}
