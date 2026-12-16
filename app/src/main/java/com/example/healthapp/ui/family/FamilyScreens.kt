package com.example.healthapp.ui.family

import com.example.healthapp.ui.components.clay
import com.example.healthapp.AppCheckSetup
import com.example.healthapp.data.MorningCard
import com.example.healthapp.ui.cards.LatestCardSection
import com.example.healthapp.ui.components.AppIcons
import com.example.healthapp.ui.components.ClayIcon
import com.example.healthapp.ui.components.IconText
import com.example.healthapp.ui.components.InlineIcon
import com.example.healthapp.ui.components.ClayRoundButton
import androidx.compose.ui.graphics.vector.ImageVector
import android.app.Application
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.rememberCoroutineScope
import com.example.healthapp.scan.AiHelper
import com.example.healthapp.scan.DrugBagParser
import com.example.healthapp.scan.DrugBagScanner
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.healthapp.data.Medication
import com.example.healthapp.data.SlotStatus
import com.example.healthapp.data.Stickers
import com.example.healthapp.data.formatTime
import com.example.healthapp.ui.components.ClayButton
import com.example.healthapp.ui.components.ClayCard
import com.example.healthapp.ui.components.ClayChip
import com.example.healthapp.ui.components.RequestNotificationPermission
import com.example.healthapp.ui.components.SectionTitle
import com.example.healthapp.ui.components.SlotRow
import com.example.healthapp.ui.components.chineseDate
import com.example.healthapp.ui.components.plantFor
import com.example.healthapp.ui.onboarding.ClayField
import com.example.healthapp.ui.theme.Clay
import kotlinx.coroutines.delay

private enum class FamilyTab(val route: String, val icon: ImageVector, val label: String) {
    HOME("home", AppIcons.Home, "今天"),
    MEDS("meds", AppIcons.Pill, "藥品"),
    APPTS("appts", AppIcons.Hospital, "回診"),
}

/** 家人端：下方三個分頁（今天／藥品／回診），編輯畫面時隱藏分頁列 */
@Composable
fun FamilyApp(elderId: String, onResetRole: () -> Unit) {
    val app = LocalContext.current.applicationContext as Application
    val vm: FamilyViewModel = viewModel(key = "family_$elderId") { FamilyViewModel(app, elderId) }
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    RequestNotificationPermission()

    fun go(tab: FamilyTab) = nav.navigate(tab.route) {
        popUpTo(FamilyTab.HOME.route) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }

    Column(Modifier.fillMaxSize()) {
        NavHost(nav, startDestination = FamilyTab.HOME.route, modifier = Modifier.weight(1f)) {
            composable(FamilyTab.HOME.route) {
                FamilyHomeScreen(vm, onManageMeds = { go(FamilyTab.MEDS) }, onResetRole = onResetRole)
            }
            composable(FamilyTab.MEDS.route) {
                MedicationListScreen(vm, onEdit = { id -> nav.navigate("edit/${id.ifBlank { "new" }}") })
            }
            composable(FamilyTab.APPTS.route) {
                val ui by vm.ui.collectAsStateWithLifecycle()
                AppointmentListContent(ui, onEdit = { id -> nav.navigate("appt/${id.ifBlank { "new" }}") })
            }
            composable("edit/{id}") { e ->
                val id = e.arguments?.getString("id").orEmpty()
                MedicationEditScreen(vm, medId = if (id == "new") "" else id, onDone = { nav.popBackStack() })
            }
            composable("appt/{id}") { e ->
                val id = e.arguments?.getString("id").orEmpty()
                AppointmentEditScreen(vm, apptId = if (id == "new") "" else id, onDone = { nav.popBackStack() })
            }
        }
        if (FamilyTab.entries.any { it.route == route }) {
            NavigationBar(containerColor = Clay.Surface) {
                FamilyTab.entries.forEach { t ->
                    NavigationBarItem(
                        selected = route == t.route,
                        onClick = { go(t) },
                        icon = { InlineIcon(t.icon, tint = if (route == t.route) Clay.GreenInk else Clay.InkSoft) },
                        label = { Text(t.label, style = MaterialTheme.typography.labelLarge) },
                        colors = NavigationBarItemDefaults.colors(
                            indicatorColor = Clay.GreenSoft,
                            selectedTextColor = Clay.GreenInk,
                            unselectedTextColor = Clay.InkSoft,
                        ),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FamilyHomeScreen(vm: FamilyViewModel, onManageMeds: () -> Unit, onResetRole: () -> Unit) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    FamilyHomeContent(
        ui = ui,
        onSendCheer = vm::sendCheer,
        onLikeCard = vm::likeCard,
        onManageMeds = onManageMeds,
        onSetElderName = vm::setElderName,
        onSetElderDisplay = vm::setElderDisplay,
        onResetRole = onResetRole,
    )
}

/** 純畫面（不碰資料庫），方便 Android Studio 預覽與截圖測試 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FamilyHomeContent(
    ui: FamilyUi,
    onSendCheer: (sticker: String, message: String) -> Unit,
    onManageMeds: () -> Unit,
    onSetElderName: (String) -> Unit,
    onSetElderDisplay: (ElderDisplay) -> Unit,
    onResetRole: () -> Unit,
    onLikeCard: (MorningCard) -> Unit = {},
) {
    val name = ui.profile.displayName()
    val done = ui.slots.count { it.status == SlotStatus.DONE }
    val missed = ui.slots.filter { it.status == SlotStatus.MISSED }
    val streak = ui.profile.effectiveStreak(ui.now.toLocalDate())
    var showSettings by remember { mutableStateOf(false) }
    var cheerMessage by remember { mutableStateOf("") }
    var sentText by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(sentText) {
        if (sentText != null) {
            delay(3_000)
            sentText = null
        }
    }

    LazyColumn(
        Modifier.fillMaxSize().imePadding(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("$name 今天的狀況", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = Clay.Ink)
                    Text(chineseDate(ui.now.toLocalDate()), style = MaterialTheme.typography.bodyLarge, color = Clay.InkSoft)
                }
                ClayRoundButton(AppIcons.Settings, "設定", onClick = { showSettings = true }, color = Clay.Surface, tint = Clay.InkSoft, size = 56.dp)
            }
        }

        if (missed.isNotEmpty()) {
            item {
                ClayCard(color = Clay.CoralSoft, modifier = Modifier.fillMaxWidth()) {
                    IconText(AppIcons.Warning, "${missed.joinToString("、") { it.time }} 的藥還沒吃", MaterialTheme.typography.titleLarge, Clay.CoralInk)
                    Text("要不要打個電話關心一下？", style = MaterialTheme.typography.bodyMedium, color = Clay.Ink)
                }
            }
        }

        item {
            ClayCard(color = Clay.Surface, modifier = Modifier.fillMaxWidth()) {
                if (!ui.loaded) {
                    Text("讀取中…", style = MaterialTheme.typography.titleLarge, color = Clay.InkSoft)
                } else if (ui.slots.isEmpty()) {
                    Text("還沒有設定藥品", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Clay.Ink)
                    Text("新增藥品後，時間到了 $name 的手機就會提醒。", style = MaterialTheme.typography.bodyMedium, color = Clay.InkSoft)
                } else {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text("$done", style = MaterialTheme.typography.displayMedium, fontWeight = FontWeight.Bold, color = Clay.GreenInk)
                        Text(" / ${ui.slots.size} 次", style = MaterialTheme.typography.titleLarge, color = Clay.InkSoft, modifier = Modifier.padding(bottom = 8.dp))
                        Spacer(Modifier.weight(1f))
                        val (plant, _) = plantFor(streak)
                        Text("$plant 連續 $streak 天", style = MaterialTheme.typography.titleMedium, color = Clay.GreenInk, modifier = Modifier.padding(bottom = 8.dp))
                    }
                    Text("今天已按時吃藥", style = MaterialTheme.typography.bodyMedium, color = Clay.InkSoft)
                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { if (ui.slots.isEmpty()) 0f else done.toFloat() / ui.slots.size },
                        color = Clay.Green, trackColor = Clay.GreenSoft,
                        modifier = Modifier.fillMaxWidth().height(10.dp),
                    )
                }
                Spacer(Modifier.height(16.dp))
                ClayButton("管理藥品", icon = AppIcons.Pill, onClick = onManageMeds, color = Clay.Green, minHeight = 60.dp,
                    textStyle = MaterialTheme.typography.titleMedium, modifier = Modifier.fillMaxWidth())
            }
        }

        item { LatestCardSection(name, ui.profile, ui.latestCard, ui.now.toLocalDate(), onLikeCard) }

        if (ui.slots.isNotEmpty()) {
            item { SectionTitle("今天的時段") }
            items(ui.slots, key = { it.time }) { SlotRow(it) }
        }

        item { SectionTitle("傳鼓勵給 $name") }
        item {
            ClayCard(color = Clay.Lavender, modifier = Modifier.fillMaxWidth()) {
                Stickers.all.chunked(2).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(vertical = 6.dp)) {
                        row.forEach { s ->
                            ClayButton(
                                s.text, emoji = s.emoji, color = Clay.Surface, contentColor = Clay.LavenderInk, minHeight = 60.dp,
                                textStyle = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f),
                                onClick = {
                                    onSendCheer(s.key, cheerMessage)
                                    cheerMessage = ""
                                    sentText = "已送出 ${s.emoji}，$name 打開 App 時會看到並聽到"
                                },
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                ClayField("想說的話", cheerMessage, { cheerMessage = it }, placeholder = "可不填")
                sentText?.let {
                    Spacer(Modifier.height(8.dp))
                    Text(it, style = MaterialTheme.typography.bodyMedium, color = Clay.LavenderInk)
                }
            }
        }
    }

    if (showSettings) {
        FamilySettingsDialog(
            onSetElderName, onSetElderDisplay, profile = ui.profile, members = ui.members.map { it.name },
            onResetRole = onResetRole, onDismiss = { showSettings = false },
        )
    }
}

@Composable
private fun FamilySettingsDialog(
    onSetElderName: (String) -> Unit,
    onSetElderDisplay: (ElderDisplay) -> Unit,
    profile: com.example.healthapp.data.ElderProfile,
    members: List<String>,
    onResetRole: () -> Unit,
    onDismiss: () -> Unit,
) {
    val currentName = profile.name
    var name by remember { mutableStateOf(currentName) }
    var confirmReset by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Clay.Surface,
        title = { Text("設定", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ClayField("長輩的稱呼", name, { name = it })
                Text("長輩手機的畫面", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Clay.Ink)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("字體", style = MaterialTheme.typography.bodyMedium, color = Clay.InkSoft)
                    listOf(1.0f to "大", 1.2f to "特大").forEach { (scale, label) ->
                        val on = kotlin.math.abs(profile.fontScale - scale) < 0.01f
                        ClayButton(label, onClick = { onSetElderDisplay(ElderDisplay(fontScale = scale)) }, minHeight = 48.dp,
                            textStyle = MaterialTheme.typography.titleSmall,
                            color = if (on) Clay.Green else Clay.Cream, contentColor = if (on) Color.White else Clay.Ink,
                            modifier = Modifier.weight(1f))
                    }
                }
                ToggleRow("顯示「看醫生」分頁", profile.showAppointments) { onSetElderDisplay(ElderDisplay(showAppointments = it)) }
                ToggleRow("顯示「健康知識」分頁", profile.showHealth) { onSetElderDisplay(ElderDisplay(showHealth = it)) }
                if (profile.showHealth) {
                    ToggleRow("　└ 顯示「撥打電話」", profile.showHelpLines) { onSetElderDisplay(ElderDisplay(showHelpLines = it)) }
                }
                Text("已連結的家人：${members.joinToString("、").ifBlank { "—" }}", style = MaterialTheme.typography.bodyMedium, color = Clay.InkSoft)
                AppCheckTokenRow()
                if (!confirmReset) {
                    TextButton(onClick = { confirmReset = true }) {
                        Text("切換身分／重新配對", style = MaterialTheme.typography.bodyMedium, color = Clay.InkSoft)
                    }
                } else {
                    Text("確定要切換嗎？這支手機會回到一開始的畫面。", style = MaterialTheme.typography.bodyMedium, color = Clay.CoralInk)
                    ClayButton("確定切換", onClick = onResetRole, color = Clay.Coral, minHeight = 56.dp,
                        textStyle = MaterialTheme.typography.titleMedium, modifier = Modifier.fillMaxWidth())
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (name.isNotBlank() && name != currentName) onSetElderName(name)
                onDismiss()
            }) { Text("儲存", style = MaterialTheme.typography.titleMedium, color = Clay.GreenInk) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消", style = MaterialTheme.typography.titleMedium, color = Clay.InkSoft) }
        },
    )
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = Clay.Ink, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange, colors = SwitchDefaults.colors(checkedTrackColor = Clay.Green))
    }
}

@Composable
fun MedicationListScreen(vm: FamilyViewModel, onEdit: (String) -> Unit) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    MedicationListContent(ui, onEdit)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MedicationListContent(ui: FamilyUi, onEdit: (String) -> Unit) {
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Text("${ui.profile.displayName()} 的藥品", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = Clay.Ink)
        }
        item {
            ClayButton("＋ 新增藥品", onClick = { onEdit("") }, modifier = Modifier.fillMaxWidth())
        }
        if (ui.loaded && ui.meds.isEmpty()) {
            item { Text("還沒有藥品，按上面的按鈕新增第一個吧！", style = MaterialTheme.typography.bodyLarge, color = Clay.InkSoft) }
        }
        items(ui.meds, key = { it.id }) { med ->
            ClayCard(color = if (med.active) Clay.Surface else Clay.Disabled, onClick = { onEdit(med.id) }, modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ClayIcon(AppIcons.Pill, Clay.GreenInk, Clay.GreenSoft, size = 52.dp, elevation = 3.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(med.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Clay.Ink)
                        val detail = listOf(med.dosage, med.note).filter { it.isNotBlank() }.joinToString("・")
                        if (detail.isNotBlank()) Text(detail, style = MaterialTheme.typography.bodyMedium, color = Clay.InkSoft)
                        if (!med.active) Text("（已暫停提醒）", style = MaterialTheme.typography.bodySmall, color = Clay.InkSoft)
                    }
                    InlineIcon(AppIcons.Edit, tint = Clay.InkSoft)
                }
                Spacer(Modifier.height(10.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    med.times.forEach { ClayChip(it, Clay.Butter, Clay.ButterInk) }
                }
            }
        }
    }
}

private val PresetTimes = listOf("早上" to "08:00", "中午" to "12:00", "晚上" to "18:00", "睡前" to "21:00")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MedicationEditScreen(vm: FamilyViewModel, medId: String, onDone: () -> Unit) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val original = remember(medId, ui.loaded) { ui.meds.firstOrNull { it.id == medId } }
    var name by remember(original) { mutableStateOf(original?.name.orEmpty()) }
    var dosage by remember(original) { mutableStateOf(original?.dosage ?: "1 顆") }
    var note by remember(original) { mutableStateOf(original?.note ?: "飯後吃") }
    var times by remember(original) { mutableStateOf(original?.times?.toSet() ?: setOf("08:00")) }
    var active by remember(original) { mutableStateOf(original?.active ?: true) }
    var aiSummary by remember(original) { mutableStateOf(original?.aiSummary.orEmpty()) }
    var showPicker by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    // ---- 拍藥袋自動填入 ----
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var scanStatus by remember { mutableStateOf<String?>(null) }
    var scanning by remember { mutableStateOf(false) }
    var ocrText by remember { mutableStateOf("") }
    var showOcr by remember { mutableStateOf(false) }
    var photoUri by remember { mutableStateOf<Uri?>(null) }
    var aiBusy by remember { mutableStateOf(false) }
    var aiError by remember { mutableStateOf<String?>(null) }

    val processImage: (Uri) -> Unit = { uri ->
        scanning = true
        scanStatus = "辨識中，請稍等…"
        scope.launch {
            try {
                val text = DrugBagScanner.recognize(context, uri)
                ocrText = text
                if (text.isBlank()) {
                    scanStatus = "看不到文字，請靠近一點、光線亮一點再拍一次"
                } else {
                    val ai = AiHelper.extractFromDrugBag(text)
                    val draft = ai ?: DrugBagParser.parse(text)
                    if (draft.name.isNotBlank()) name = draft.name
                    if (draft.dosage.isNotBlank()) dosage = draft.dosage
                    if (draft.note.isNotBlank()) note = draft.note
                    if (draft.times.isNotEmpty()) times = draft.times.toSet()
                    scanStatus = if (draft.name.isBlank() && draft.times.isEmpty()) {
                        "找不到藥名，請手動輸入（可展開下方看辨識到的文字）"
                    } else {
                        "已自動填入${if (ai != null) "（AI 整理）" else "（內建規則辨識，這次沒有用到 AI）"}，請務必對照藥袋確認是否正確"
                    }
                }
            } catch (e: Exception) {
                scanStatus = "辨識失敗：${e.message}"
            } finally {
                scanning = false
            }
        }
    }
    val takePicture = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (ok) photoUri?.let(processImage)
    }
    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let(processImage)
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        TextButton(onClick = onDone) { Text("← 返回", style = MaterialTheme.typography.bodyLarge, color = Clay.InkSoft) }
        Text(if (original == null) "新增藥品" else "編輯藥品", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = Clay.Ink)

        ClayCard(Modifier.fillMaxWidth(), color = Clay.Sky) {
            IconText(AppIcons.Camera, "拍藥袋，自動填入", MaterialTheme.typography.titleLarge, Clay.SkyInk)
            Text("把藥袋放平、光線充足，拍清楚藥名和用法", style = MaterialTheme.typography.bodySmall, color = Clay.Ink)
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ClayButton("拍照", icon = AppIcons.Camera, enabled = !scanning, minHeight = 56.dp, textStyle = MaterialTheme.typography.titleMedium,
                    color = Clay.SkyInk, modifier = Modifier.weight(1f),
                    onClick = {
                        val uri = DrugBagScanner.newPhotoUri(context)
                        photoUri = uri
                        runCatching { takePicture.launch(uri) }.onFailure { scanStatus = "找不到相機 App" }
                    })
                ClayButton("相簿", icon = AppIcons.Gallery, enabled = !scanning, minHeight = 56.dp, textStyle = MaterialTheme.typography.titleMedium,
                    color = Clay.Surface, contentColor = Clay.SkyInk, modifier = Modifier.weight(1f),
                    onClick = { pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) })
            }
            scanStatus?.let {
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (scanning) {
                        CircularProgressIndicator(color = Clay.SkyInk, modifier = Modifier.size(22.dp), strokeWidth = 3.dp)
                        Spacer(Modifier.width(10.dp))
                    }
                    Text(it, style = MaterialTheme.typography.bodyMedium, color = Clay.Ink)
                }
            }
            if (ocrText.isNotBlank()) {
                TextButton(onClick = { showOcr = !showOcr }) {
                    Text(if (showOcr) "收起辨識文字 ▲" else "看辨識到的文字 ▼", style = MaterialTheme.typography.bodySmall, color = Clay.SkyInk)
                }
                if (showOcr) Text(ocrText, style = MaterialTheme.typography.bodySmall, color = Clay.InkSoft)
            }
        }

        ClayCard(Modifier.fillMaxWidth()) {
            ClayField("藥名", name, { name = it }, singleLine = false, placeholder = "例如：降血壓藥")
            Spacer(Modifier.height(12.dp))
            ClayField("每次吃多少", dosage, { dosage = it }, placeholder = "例如：1 顆")
            Spacer(Modifier.height(12.dp))
            ClayField("叮嚀", note, { note = it }, singleLine = false, placeholder = "例如：飯後吃、配溫開水")
        }

        ClayCard(Modifier.fillMaxWidth(), color = Clay.Lavender) {
            IconText(AppIcons.Sparkle, "長輩看得懂的說明", MaterialTheme.typography.titleLarge, Clay.LavenderInk)
            Spacer(Modifier.height(10.dp))
            ClayField("白話說明", aiSummary, { aiSummary = it }, singleLine = false, placeholder = "例如：這是降血壓的藥，每天都要吃，不要自己停藥")
            Spacer(Modifier.height(10.dp))
            ClayButton(
                if (aiBusy) "AI 撰寫中…" else "用 AI 幫我寫", icon = AppIcons.Sparkle,
                enabled = name.isNotBlank() && !aiBusy, minHeight = 56.dp,
                textStyle = MaterialTheme.typography.titleMedium, color = Clay.LavenderInk, modifier = Modifier.fillMaxWidth(),
                onClick = {
                    aiBusy = true
                    aiError = null
                    scope.launch {
                        try {
                            aiSummary = AiHelper.plainSummary(Medication(name = name, dosage = dosage, note = note))
                        } catch (e: Exception) {
                            aiError = e.message
                        } finally {
                            aiBusy = false
                        }
                    }
                },
            )
            // 可以長按複製錯誤訊息，方便回報問題
            aiError?.let { androidx.compose.foundation.text.selection.SelectionContainer { Text(it, style = MaterialTheme.typography.bodySmall, color = Clay.CoralInk) } }
            Spacer(Modifier.height(6.dp))
            Text("AI 內容僅供參考，請確認無誤後再儲存；用藥問題以醫師、藥師說明為準。", style = MaterialTheme.typography.bodySmall, color = Clay.InkSoft)
        }

        ClayCard(Modifier.fillMaxWidth()) {
            Text("每天幾點吃？", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Clay.Ink)
            Spacer(Modifier.height(12.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                PresetTimes.forEach { (label, t) ->
                    val on = t in times
                    ClayButton(
                        "$label $t", minHeight = 52.dp, textStyle = MaterialTheme.typography.titleSmall,
                        color = if (on) Clay.Green else Clay.Cream, contentColor = if (on) Color.White else Clay.Ink,
                        onClick = { times = if (on) times - t else times + t },
                    )
                }
            }
            val custom = times.filter { t -> PresetTimes.none { it.second == t } }.sorted()
            if (custom.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    custom.forEach { t ->
                        ClayButton("$t ✕", minHeight = 52.dp, textStyle = MaterialTheme.typography.titleSmall,
                            color = Clay.Green, onClick = { times = times - t })
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            TextButton(onClick = { showPicker = true }) {
                Text("＋ 其他時間", style = MaterialTheme.typography.titleMedium, color = Clay.SkyInk)
            }
        }

        if (original != null) {
            ClayCard(Modifier.fillMaxWidth(), color = Clay.Surface) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("提醒中", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Clay.Ink)
                        Text("暫停後不會再響，但保留藥品資料", style = MaterialTheme.typography.bodySmall, color = Clay.InkSoft)
                    }
                    ClayButton(
                        if (active) "提醒中" else "已暫停", minHeight = 52.dp, textStyle = MaterialTheme.typography.titleSmall,
                        color = if (active) Clay.Green else Clay.Disabled, contentColor = if (active) Color.White else Clay.Ink,
                        onClick = { active = !active },
                    )
                }
            }
        }

        ClayButton(
            "儲存", icon = AppIcons.Save,
            enabled = name.isNotBlank() && times.isNotEmpty(),
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                vm.saveMedication(
                    (original ?: Medication()).copy(
                        name = name, dosage = dosage, note = note,
                        times = times.sorted(), active = active, aiSummary = aiSummary,
                    )
                )
                onDone()
            },
        )
        if (original != null) {
            TextButton(onClick = { confirmDelete = true }, modifier = Modifier.fillMaxWidth()) {
                Text("刪除這個藥品", style = MaterialTheme.typography.titleMedium, color = Clay.CoralInk)
            }
        }
        Spacer(Modifier.height(24.dp))
    }

    if (showPicker) {
        TimePickerDialog(onDismiss = { showPicker = false }, onPicked = { times = times + it; showPicker = false })
    }
    if (confirmDelete && original != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            containerColor = Clay.Surface,
            title = { Text("刪除「${original.name}」？", style = MaterialTheme.typography.titleLarge) },
            text = { Text("刪除後長輩的手機不會再提醒這個藥。", style = MaterialTheme.typography.bodyMedium) },
            confirmButton = {
                TextButton(onClick = { vm.deleteMedication(original.id); confirmDelete = false; onDone() }) {
                    Text("刪除", color = Clay.CoralInk, style = MaterialTheme.typography.titleMedium)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("取消", style = MaterialTheme.typography.titleMedium) }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TimePickerDialog(onDismiss: () -> Unit, onPicked: (String) -> Unit, initial: String = "09:00") {
    val (h0, m0) = runCatching { initial.split(":").map { it.toInt() } }.getOrDefault(listOf(9, 0))
    val state = rememberTimePickerState(initialHour = h0, initialMinute = m0, is24Hour = true)
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Clay.Surface,
        title = { Text("選擇時間", style = MaterialTheme.typography.titleLarge) },
        text = {
            TimePicker(
                state = state,
                colors = TimePickerDefaults.colors(
                    clockDialColor = Clay.Cream,
                    selectorColor = Clay.Green,
                    timeSelectorSelectedContainerColor = Clay.GreenSoft,
                    timeSelectorSelectedContentColor = Clay.GreenInk,
                ),
            )
        },
        confirmButton = {
            TextButton(onClick = { onPicked(formatTime(state.hour, state.minute)) }) {
                Text("確定", style = MaterialTheme.typography.titleMedium, color = Clay.GreenInk)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消", style = MaterialTheme.typography.titleMedium) } },
    )
}

/** 測試版才會顯示：這支手機的 App Check 偵錯權杖（要貼到 Firebase Console 才能用 AI） */
@Composable
private fun AppCheckTokenRow() {
    if (!AppCheckSetup.IS_DEBUG_BUILD) return
    val context = LocalContext.current
    val token = remember { AppCheckSetup.debugToken(context) }
    val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().clay(Clay.Lavender, cornerRadius = 16.dp, elevation = 2.dp).padding(12.dp)) {
        Text("AI 偵錯權杖（測試版）", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Clay.LavenderInk)
        if (token == null) {
            Text("還沒產生，請關掉 App 再打開一次", style = MaterialTheme.typography.bodySmall, color = Clay.InkSoft)
        } else {
            androidx.compose.foundation.text.selection.SelectionContainer {
                Text(token, style = MaterialTheme.typography.bodySmall, color = Clay.Ink)
            }
            TextButton(onClick = { clipboard.setText(androidx.compose.ui.text.AnnotatedString(token)); copied = true }) {
                Text(if (copied) "已複製" else "複製", style = MaterialTheme.typography.titleSmall, color = Clay.LavenderInk)
            }
        }
    }
}
