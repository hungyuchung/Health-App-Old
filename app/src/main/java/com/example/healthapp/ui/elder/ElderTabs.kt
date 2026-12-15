package com.example.healthapp.ui.elder

import com.example.healthapp.ui.components.AppIcons
import com.example.healthapp.ui.components.ClayIcon
import com.example.healthapp.ui.components.IconText
import com.example.healthapp.ui.components.InlineIcon
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.Color
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.healthapp.data.Appointment
import com.example.healthapp.data.HealthContent
import com.example.healthapp.data.HealthTopic
import com.example.healthapp.ui.components.ClayButton
import com.example.healthapp.ui.components.ClayCard
import com.example.healthapp.ui.components.ClayChip
import com.example.healthapp.ui.components.ClayRoundButton
import com.example.healthapp.ui.components.SectionTitle
import com.example.healthapp.ui.components.chineseDate
import com.example.healthapp.ui.components.clay
import com.example.healthapp.ui.components.spokenTime
import com.example.healthapp.ui.theme.Clay
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

enum class ElderTab(val icon: ImageVector, val label: String) {
    MEDS(AppIcons.Pill, "吃藥"),
    CARDS(AppIcons.Sun, "早安圖"),
    APPOINTMENTS(AppIcons.Hospital, "看醫生"),
    HEALTH(AppIcons.Book, "健康"),
}

/** 長輩端外框：上方內容＋下方超大分頁按鈕（家人可遠端關掉不需要的分頁） */
@Composable
fun ElderAppContent(
    ui: ElderUi,
    onSpeak: (String) -> Unit,
    initialTab: ElderTab = ElderTab.MEDS,
    cardsTab: @Composable () -> Unit = {},
    medsTab: @Composable () -> Unit,
) {
    val tabs = buildList {
        add(ElderTab.MEDS)
        add(ElderTab.CARDS)
        if (ui.profile.showAppointments) add(ElderTab.APPOINTMENTS)
        if (ui.profile.showHealth) add(ElderTab.HEALTH)
    }
    var chosen by rememberSaveable { mutableStateOf(initialTab) }
    // 家人關掉某個分頁時，自動回到「吃藥」
    val tab = if (chosen in tabs) chosen else ElderTab.MEDS
    val context = LocalContext.current

    Column(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f)) {
            when (tab) {
                ElderTab.MEDS -> medsTab()
                ElderTab.CARDS -> cardsTab()
                ElderTab.APPOINTMENTS -> ElderAppointmentsContent(ui.appointments, ui.now, onSpeak)
                ElderTab.HEALTH -> HealthTabContent(
                    showHelpLines = ui.profile.showHelpLines,
                    onSpeak = onSpeak,
                    onOpenUrl = { openUrl(context, it) },
                    onDial = { dial(context, it) },
                )
            }
        }
        if (tabs.size > 1) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                tabs.forEach { t ->
                    val selected = t == tab
                    ClayCard(
                        color = if (selected) Clay.GreenSoft else Clay.Surface,
                        elevation = if (selected) 2.dp else 6.dp,
                        cornerRadius = 22.dp,
                        contentPadding = PaddingValues(vertical = 8.dp),
                        onClick = { chosen = t },
                        modifier = Modifier.weight(1f),
                    ) {
                        InlineIcon(t.icon, tint = if (selected) Clay.GreenInk else Clay.InkSoft, size = 34.dp, modifier = Modifier.align(Alignment.CenterHorizontally))
                        Text(
                            t.label, style = MaterialTheme.typography.titleSmall,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                            color = if (selected) Clay.GreenInk else Clay.InkSoft,
                            modifier = Modifier.align(Alignment.CenterHorizontally),
                        )
                    }
                }
            }
        }
    }
}

/** 「還有幾天」 */
fun countdownText(date: LocalDate, today: LocalDate): String {
    val days = ChronoUnit.DAYS.between(today, date)
    return when {
        days == 0L -> "今天"
        days == 1L -> "明天"
        days == 2L -> "後天"
        days > 2 -> "還有 $days 天"
        else -> "已過"
    }
}

fun appointmentSpeech(a: Appointment, today: LocalDate): String {
    val d = LocalDate.parse(a.date)
    return buildString {
        append("${countdownText(d, today)}，${d.monthValue}月${d.dayOfMonth}日，${spokenTime(a.time)}，要去${a.typeLabel}。")
        append(a.title)
        if (a.doctor.isNotBlank()) append("，${a.doctor}")
        if (a.location.isNotBlank()) append("，地點在${a.location}")
        append("。")
        if (a.notes.isNotBlank()) append("記得：${a.notes}。")
    }
}

@Composable
fun ElderAppointmentsContent(all: List<Appointment>, now: LocalDateTime, onSpeak: (String) -> Unit) {
    val today = now.toLocalDate()
    val upcoming = all.filter { a -> a.dateTime()?.let { !it.toLocalDate().isBefore(today) } == true }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("看醫生、領藥", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold, color = Clay.Ink)
                    Text("今天是 ${chineseDate(today)}", style = MaterialTheme.typography.titleMedium, color = Clay.InkSoft)
                }
                ClayRoundButton(AppIcons.Speaker, "唸給我聽", onClick = {
                    onSpeak(
                        upcoming.firstOrNull()?.let { "下一次：" + appointmentSpeech(it, today) }
                            ?: "最近沒有要看醫生或領藥。"
                    )
                })
            }
        }
        if (upcoming.isEmpty()) {
            item {
                ClayCard(color = Clay.GreenSoft, modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(24.dp)) {
                    IconText(AppIcons.Smile, "最近沒有要看醫生", MaterialTheme.typography.headlineSmall, Clay.GreenInk)
                    Spacer(Modifier.height(8.dp))
                    Text("家人幫您加上預約後，前一天晚上和當天都會提醒您。", style = MaterialTheme.typography.bodyLarge, color = Clay.Ink)
                }
            }
        }
        items(upcoming, key = { it.id }) { a -> AppointmentCard(a, today, onSpeak, highlight = a == upcoming.first()) }
    }
}

@Composable
fun AppointmentCard(a: Appointment, today: LocalDate, onSpeak: (String) -> Unit, highlight: Boolean, trailing: (@Composable () -> Unit)? = null) {
    val d = runCatching { LocalDate.parse(a.date) }.getOrNull() ?: return
    val countdown = countdownText(d, today)
    val soon = ChronoUnit.DAYS.between(today, d) <= 1
    ClayCard(
        color = when {
            highlight && soon -> Clay.Butter
            a.isRefill -> Clay.Sky
            else -> Clay.Surface
        },
        modifier = Modifier.fillMaxWidth(),
        onClick = { onSpeak(appointmentSpeech(a, today)) },
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ClayChip(countdown, if (soon) Clay.Coral else Clay.Cream, if (soon) androidx.compose.ui.graphics.Color.White else Clay.Ink)
            Spacer(Modifier.weight(1f))
            IconText(if (a.isRefill) AppIcons.Pill else AppIcons.Hospital, a.typeLabel, MaterialTheme.typography.titleMedium, Clay.InkSoft, fontWeight = null)
        }
        Spacer(Modifier.height(10.dp))
        Text(chineseDate(d), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = Clay.Ink)
        Text(spokenTime(a.time), style = MaterialTheme.typography.titleLarge, color = Clay.Ink)
        Spacer(Modifier.height(12.dp))
        Text(a.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = Clay.Ink)
        val sub = listOf(a.doctor, a.location).filter { it.isNotBlank() }.joinToString("・")
        if (sub.isNotBlank()) Text(sub, style = MaterialTheme.typography.bodyLarge, color = Clay.InkSoft)
        if (a.notes.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            Box(Modifier.fillMaxWidth().clay(Clay.Peach, cornerRadius = 16.dp, elevation = 2.dp).padding(12.dp)) {
                Row {
                    InlineIcon(AppIcons.Note, tint = Clay.CoralInk, size = 26.dp)
                    Spacer(Modifier.width(6.dp))
                    Text("記得：${a.notes}", style = MaterialTheme.typography.bodyLarge, color = Clay.Ink)
                }
            }
        }
        trailing?.let {
            Spacer(Modifier.height(10.dp))
            it()
        }
    }
}

@Composable
fun HealthTabContent(
    onSpeak: (String) -> Unit,
    onOpenUrl: (String) -> Unit,
    onDial: (String) -> Unit,
    showHelpLines: Boolean = true,
    initiallyOpen: String? = null,
) {
    var open by remember { mutableStateOf(initiallyOpen) }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Text("健康小知識", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold, color = Clay.Ink)
            Text("按一下打開，可以用聽的", style = MaterialTheme.typography.titleMedium, color = Clay.InkSoft)
        }
        items(HealthContent.topics, key = { it.id }) { t ->
            TopicCard(t, expanded = open == t.id, onToggle = { open = if (open == t.id) null else t.id }, onSpeak = onSpeak, onOpenUrl = onOpenUrl)
        }
        if (showHelpLines) item { SectionTitle("需要幫忙時，按一下就能打電話") }
        items(if (showHelpLines) HealthContent.helpLines else emptyList(), key = { it.number }) { h ->
            ClayCard(color = if (h.number == "119") Clay.CoralSoft else Clay.Surface, onClick = { onDial(h.number) }, modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ClayIcon(AppIcons.helpLine(h.number), if (h.number == "119") Color.White else Clay.GreenInk, if (h.number == "119") Clay.Coral else Clay.GreenSoft)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text("${h.number}　${h.title}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Clay.Ink)
                        Text(h.subtitle, style = MaterialTheme.typography.bodyMedium, color = Clay.InkSoft)
                    }
                    Spacer(Modifier.width(8.dp))
                    ClayIcon(AppIcons.Phone, Clay.GreenInk, Clay.Surface, size = 48.dp, elevation = 3.dp)
                }
            }
        }
        item {
            Text(HealthContent.DISCLAIMER, style = MaterialTheme.typography.bodySmall, color = Clay.InkSoft, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(8.dp))
        }
    }
}

@Composable
private fun TopicCard(t: HealthTopic, expanded: Boolean, onToggle: () -> Unit, onSpeak: (String) -> Unit, onOpenUrl: (String) -> Unit) {
    ClayCard(color = if (expanded) Clay.GreenSoft else Clay.Surface, onClick = onToggle, modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ClayIcon(AppIcons.topic(t.id), Clay.GreenInk, if (expanded) Clay.Surface else Clay.GreenSoft)
            Spacer(Modifier.width(14.dp))
            Text(t.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = Clay.Ink, modifier = Modifier.weight(1f))
            Text(if (expanded) "▲" else "▼", style = MaterialTheme.typography.titleLarge, color = Clay.InkSoft)
        }
        AnimatedVisibility(expanded) {
            Column {
                Spacer(Modifier.height(12.dp))
                t.points.forEach { p ->
                    Row(Modifier.padding(vertical = 4.dp)) {
                        Text("・", style = MaterialTheme.typography.bodyLarge, color = Clay.GreenInk)
                        Text(p, style = MaterialTheme.typography.bodyLarge, color = Clay.Ink)
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ClayButton("聽", icon = AppIcons.Speaker, onClick = { onSpeak(t.title + "。" + t.points.joinToString("。")) },
                        color = Clay.Butter, contentColor = Clay.ButterInk, minHeight = 60.dp,
                        textStyle = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    ClayButton("網站", icon = AppIcons.Web, onClick = { onOpenUrl(t.sourceUrl) },
                        color = Clay.Surface, contentColor = Clay.SkyInk, minHeight = 60.dp,
                        textStyle = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                }
                Spacer(Modifier.height(6.dp))
                Text("資料來源：${t.sourceName}", style = MaterialTheme.typography.bodySmall, color = Clay.InkSoft)
            }
        }
    }
}

fun openUrl(context: Context, url: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: ActivityNotFoundException) {
    }
}

/** 只開啟撥號畫面（不直接撥出），不需要電話權限 */
fun dial(context: Context, number: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: ActivityNotFoundException) {
    }
}
