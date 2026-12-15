package com.example.healthapp.ui.family

import com.example.healthapp.ui.components.AppIcons
import com.example.healthapp.ui.components.IconText
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.healthapp.data.Appointment
import com.example.healthapp.ui.components.ClayButton
import com.example.healthapp.ui.components.ClayCard
import com.example.healthapp.ui.components.SectionTitle
import com.example.healthapp.ui.components.chineseDate
import com.example.healthapp.ui.elder.AppointmentCard
import com.example.healthapp.ui.onboarding.ClayField
import com.example.healthapp.ui.theme.Clay
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@Composable
fun AppointmentListContent(ui: FamilyUi, onEdit: (String) -> Unit) {
    val today = ui.now.toLocalDate()
    val (upcoming, past) = ui.appointments.partition { a ->
        runCatching { !LocalDate.parse(a.date).isBefore(today) }.getOrDefault(true)
    }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Text("${ui.profile.displayName()} 的回診／領藥", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = Clay.Ink)
            Text("前一天晚上 7 點、當天 2 小時前，長輩手機會提醒", style = MaterialTheme.typography.bodyMedium, color = Clay.InkSoft)
        }
        item { ClayButton("＋ 新增回診或領藥", onClick = { onEdit("") }, modifier = Modifier.fillMaxWidth()) }
        if (upcoming.isEmpty()) {
            item { Text("目前沒有預約。", style = MaterialTheme.typography.bodyLarge, color = Clay.InkSoft) }
        }
        items(upcoming, key = { it.id }) { a ->
            AppointmentCard(a, today, onSpeak = { onEdit(a.id) }, highlight = a == upcoming.first()) {
                IconText(AppIcons.Edit, "按一下編輯", MaterialTheme.typography.bodySmall, Clay.InkSoft, fontWeight = null)
            }
        }
        if (past.isNotEmpty()) {
            item { SectionTitle("已經過去的") }
            items(past.reversed().take(10), key = { "p_" + it.id }) { a ->
                ClayCard(color = Clay.Disabled, elevation = 3.dp, onClick = { onEdit(a.id) }, modifier = Modifier.fillMaxWidth()) {
                    Text("${a.emoji} ${a.date}  ${a.time}", style = MaterialTheme.typography.titleMedium, color = Clay.InkSoft)
                    Text(a.title, style = MaterialTheme.typography.bodyLarge, color = Clay.InkSoft)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppointmentEditScreen(vm: FamilyViewModel, apptId: String, onDone: () -> Unit) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val original = remember(apptId, ui.appointments.isNotEmpty()) { ui.appointments.firstOrNull { it.id == apptId } }
    var type by remember(original) { mutableStateOf(original?.type ?: Appointment.TYPE_HOSPITAL) }
    var title by remember(original) { mutableStateOf(original?.title.orEmpty()) }
    var doctor by remember(original) { mutableStateOf(original?.doctor.orEmpty()) }
    var location by remember(original) { mutableStateOf(original?.location.orEmpty()) }
    var date by remember(original) { mutableStateOf(original?.date?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: LocalDate.now().plusDays(7)) }
    var time by remember(original) { mutableStateOf(original?.time ?: "09:00") }
    var notes by remember(original) { mutableStateOf(original?.notes ?: "健保卡") }
    var pickDate by remember { mutableStateOf(false) }
    var pickTime by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        TextButton(onClick = onDone) { Text("← 返回", style = MaterialTheme.typography.bodyLarge, color = Clay.InkSoft) }
        Text(if (original == null) "新增回診／領藥" else "編輯回診／領藥", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = Clay.Ink)

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            listOf(Appointment.TYPE_HOSPITAL to "看醫生", Appointment.TYPE_REFILL to "領藥").forEach { (t, label) ->
                val on = type == t
                ClayButton(label, onClick = { type = t }, minHeight = 60.dp, textStyle = MaterialTheme.typography.titleMedium,
                    color = if (on) Clay.Green else Clay.Cream, contentColor = if (on) Color.White else Clay.Ink,
                    modifier = Modifier.weight(1f))
            }
        }

        ClayCard(Modifier.fillMaxWidth()) {
            Text("什麼時候？", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Clay.Ink)
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ClayButton(chineseDate(date), icon = AppIcons.Calendar, onClick = { pickDate = true }, minHeight = 56.dp,
                    textStyle = MaterialTheme.typography.titleSmall, color = Clay.Butter, contentColor = Clay.ButterInk,
                    modifier = Modifier.weight(1.6f))
                ClayButton("⏰ $time", onClick = { pickTime = true }, minHeight = 56.dp,
                    textStyle = MaterialTheme.typography.titleSmall, color = Clay.Butter, contentColor = Clay.ButterInk,
                    modifier = Modifier.weight(1f))
            }
        }

        ClayCard(Modifier.fillMaxWidth()) {
            ClayField(
                if (type == Appointment.TYPE_REFILL) "哪裡領藥" else "醫院與科別", title, { title = it },
                placeholder = if (type == Appointment.TYPE_REFILL) "例如：社區藥局" else "例如：台大醫院 心臟內科",
            )
            Spacer(Modifier.height(12.dp))
            if (type == Appointment.TYPE_HOSPITAL) {
                ClayField("醫師", doctor, { doctor = it }, placeholder = "可不填")
                Spacer(Modifier.height(12.dp))
            }
            ClayField("地點、診間", location, { location = it }, placeholder = "可不填")
            Spacer(Modifier.height(12.dp))
            ClayField("記得帶什麼", notes, { notes = it }, singleLine = false, placeholder = "例如：健保卡、慢性處方箋")
        }

        ClayButton(
            "儲存", icon = AppIcons.Save, enabled = title.isNotBlank(), modifier = Modifier.fillMaxWidth(),
            onClick = {
                vm.saveAppointment(
                    (original ?: Appointment()).copy(
                        type = type, title = title, doctor = if (type == Appointment.TYPE_HOSPITAL) doctor else "",
                        location = location, date = date.toString(), time = time, notes = notes,
                    )
                )
                onDone()
            },
        )
        if (original != null) {
            TextButton(onClick = { confirmDelete = true }, modifier = Modifier.fillMaxWidth()) {
                Text("刪除這筆", style = MaterialTheme.typography.titleMedium, color = Clay.CoralInk)
            }
        }
        Spacer(Modifier.height(24.dp))
    }

    if (pickDate) {
        val state = rememberDatePickerState(initialSelectedDateMillis = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli())
        DatePickerDialog(
            onDismissRequest = { pickDate = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { date = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate() }
                    pickDate = false
                }) { Text("確定", style = MaterialTheme.typography.titleMedium, color = Clay.GreenInk) }
            },
            dismissButton = { TextButton(onClick = { pickDate = false }) { Text("取消", style = MaterialTheme.typography.titleMedium) } },
        ) { DatePicker(state = state, showModeToggle = false) }
    }
    if (pickTime) {
        TimePickerDialog(onDismiss = { pickTime = false }, onPicked = { time = it; pickTime = false }, initial = time)
    }
    if (confirmDelete && original != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            containerColor = Clay.Surface,
            title = { Text("刪除這筆預約？", style = MaterialTheme.typography.titleLarge) },
            confirmButton = {
                TextButton(onClick = { vm.deleteAppointment(original.id); confirmDelete = false; onDone() }) {
                    Text("刪除", color = Clay.CoralInk, style = MaterialTheme.typography.titleMedium)
                }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("取消", style = MaterialTheme.typography.titleMedium) } },
        )
    }
}
