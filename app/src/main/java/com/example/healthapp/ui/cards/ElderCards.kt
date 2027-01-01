package com.example.healthapp.ui.cards

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.healthapp.ads.RewardedAds
import com.example.healthapp.ads.findActivity
import com.example.healthapp.data.CardBackground
import com.example.healthapp.data.CardTexts
import com.example.healthapp.data.CardStyle
import com.example.healthapp.ui.theme.Huninn
import com.example.healthapp.ui.theme.SerifBlack
import java.io.File
import com.example.healthapp.data.ElderProfile
import com.example.healthapp.data.FlowerRules
import com.example.healthapp.data.MorningCard
import com.example.healthapp.ui.components.AppIcons
import com.example.healthapp.ui.components.ClayButton
import com.example.healthapp.ui.components.ClayCard
import com.example.healthapp.ui.components.ClayChip
import com.example.healthapp.ui.components.IconText
import com.example.healthapp.ui.components.InlineIcon
import com.example.healthapp.ui.components.chineseDate
import com.example.healthapp.ui.components.clay
import com.example.healthapp.ui.theme.Clay
import kotlinx.coroutines.launch
import java.time.LocalDate

/** 長輩的早安圖分頁：選背景 → 選一句話 → 加貼圖 → 分享（今天第一張免費，之後用花） */
@Composable
fun ElderCardsScreen(
    profile: ElderProfile,
    today: LocalDate,
    onSpeak: (String) -> Unit,
    onSave: (MorningCard, Int) -> Unit,
    onUnlock: (CardBackground) -> Unit,
    onAdReward: () -> Unit = {},
) {
    val context = LocalContext.current
    var adPhase by remember { mutableStateOf<AdPhase>(AdPhase.Idle) }
    // 載入太久（網路不穩）就放棄，不讓長輩一直等
    androidx.compose.runtime.LaunchedEffect(adPhase) {
        if (adPhase == AdPhase.Loading) {
            kotlinx.coroutines.delay(15_000)
            if (adPhase == AdPhase.Loading) adPhase = AdPhase.Result("廣告現在載不出來（可能是網路不穩），等一下再試試看。", false)
        }
    }
    val scope = rememberCoroutineScope()
    val layer = rememberGraphicsLayer()
    var photo by remember { mutableStateOf<ImageBitmap?>(null) }
    var history by remember { mutableStateOf(CardFiles.list(context)) }
    var result by remember { mutableStateOf<String?>(null) }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch { photo = loadPhoto(context, uri)?.asImageBitmap() }
    }
    ElderCardsContent(
        profile = profile,
        today = today,
        photo = photo,
        layer = layer,
        onSpeak = onSpeak,
        onPickPhoto = { pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
        onUnlock = onUnlock,
        history = history,
        result = result,
        onReshare = { file -> runCatching { CardFiles.share(context, file) } },
        adPhase = adPhase,
        onAdPhaseDone = { adPhase = AdPhase.Idle },
        onWatchAd = {
            adPhase = AdPhase.Loading
            RewardedAds.load(
                context,
                onLoaded = { ad ->
                    val activity = context.findActivity()
                    if (adPhase != AdPhase.Loading || activity == null) return@load  // 已經按了取消
                    adPhase = AdPhase.Idle
                    RewardedAds.show(activity, ad) { rewarded ->
                        if (rewarded) onAdReward()
                        adPhase = if (rewarded) AdPhase.Result("謝謝您看完！得到 ${FlowerRules.AD_REWARD} 朵花，可以拿去做早安圖囉。", true)
                        else AdPhase.Result("這次沒有看完，所以沒有花。\n沒關係，按時吃藥也會得到花！", false)
                    }
                },
                onFailed = {
                    if (adPhase == AdPhase.Loading) adPhase = AdPhase.Result("廣告現在載不出來（可能是網路不穩），等一下再試試看。", false)
                },
            )
        },
        onShare = { card, cost ->
            scope.launch {
                result = null
                // 做好的圖：存一份在手機（可再分享）→ 存到相簿 → 存雲端給家人看（扣花）→ 打開分享選單
                val id = "c" + System.currentTimeMillis()
                val file = runCatching { CardFiles.save(context, id, layer.toImageBitmap()) }.getOrNull()
                if (file == null) {
                    result = "圖片做不出來，請再按一次（不會扣花）"
                    return@launch
                }
                val inGallery = CardFiles.saveToGallery(context, file)
                onSave(card.copy(id = id), cost)
                history = CardFiles.list(context)
                result = if (inGallery) "已經存到相簿「早安康」，也傳給家人看了！" else "已經傳給家人看了！"
                runCatching { CardFiles.share(context, file) }
            }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ElderCardsContent(
    profile: ElderProfile,
    today: LocalDate,
    photo: ImageBitmap?,
    layer: GraphicsLayer?,
    onSpeak: (String) -> Unit,
    onPickPhoto: () -> Unit,
    onUnlock: (CardBackground) -> Unit,
    onShare: (MorningCard, Int) -> Unit,
    history: List<File> = emptyList(),
    result: String? = null,
    onReshare: (File) -> Unit = {},
    initialAdvanced: Boolean = false,
    adPhase: AdPhase = AdPhase.Idle,
    onWatchAd: () -> Unit = {},
    onAdPhaseDone: () -> Unit = {},
) {
    var askAd by remember { mutableStateOf(false) }
    var bgKey by rememberSaveable { mutableStateOf(CardBackground.SUNRISE.key) }
    var greeting by rememberSaveable { mutableStateOf(CardTexts.greetings.first()) }
    var sticker by rememberSaveable { mutableStateOf("🌸") }
    var font by rememberSaveable { mutableStateOf(CardStyle.FONT_HUNINN) }
    var color by rememberSaveable { mutableStateOf("auto") }
    var size by rememberSaveable { mutableStateOf("M") }
    var position by rememberSaveable { mutableStateOf("top") }
    var showAdvanced by rememberSaveable { mutableStateOf(initialAdvanced) }
    var writing by remember { mutableStateOf(false) }
    var viewing by remember { mutableStateOf<File?>(null) }
    var askUnlock by remember { mutableStateOf<CardBackground?>(null) }
    var shared by remember { mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(bgKey, greeting, sticker, font, color, size, position) { shared = false }

    val card = MorningCard(
        background = bgKey, greeting = greeting, sticker = sticker, date = today.toString(),
        font = font, color = color, size = size, position = position,
    )
    val free = profile.hasFreeCard(today)
    val cost = if (free) 0 else FlowerRules.EXTRA_CARD
    val canMake = free || profile.flowers >= cost

    // 分享用的原尺寸圖（1080×1080）隱形地一直畫著：
    // 不會因為往下捲到分享按鈕、預覽被清單回收而變成空白
    if (layer != null) {
        ShareRenderTarget(layer) { MorningCardArt(card, Modifier.fillMaxSize(), photo = photo, dateText = chineseDate(today)) }
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("做一張早安圖", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold, color = Clay.Ink)
                    Text("傳給家人和朋友", style = MaterialTheme.typography.titleMedium, color = Clay.InkSoft)
                }
                FlowerBadge(profile.flowers)
            }
        }
        item {
            val art = Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
            Box(Modifier.fillMaxWidth().clay(Clay.Surface, cornerRadius = 28.dp, elevation = 6.dp).padding(8.dp)) {
                MorningCardArt(card, art, photo = photo, dateText = chineseDate(today))
            }
        }

        item { StepTitle("1", "選背景") }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(vertical = 6.dp)) {
                items(CardBackground.entries.toList(), key = { it.key }) { bg ->
                    BackgroundThumb(
                        bg = bg,
                        selected = bg.key == bgKey,
                        locked = !profile.isUnlocked(bg),
                        photo = photo,
                        onClick = {
                            when {
                                !profile.isUnlocked(bg) -> askUnlock = bg
                                bg == CardBackground.PHOTO -> { bgKey = bg.key; onPickPhoto() }
                                else -> bgKey = bg.key
                            }
                        },
                    )
                }
            }
        }

        item { StepTitle("2", "選一句話") }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val custom = greeting !in CardTexts.greetings
                ClayButton(
                    if (custom) greeting else "自己寫一句…", icon = AppIcons.Edit, onClick = { writing = true },
                    color = if (custom) Clay.Sun else Clay.Sky,
                    contentColor = if (custom) Color.White else Clay.SkyInk,
                    minHeight = 60.dp, textStyle = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.fillMaxWidth(),
                )
                CardTexts.greetings.forEach { g ->
                    val sel = g == greeting
                    ClayButton(
                        g, onClick = { greeting = g; onSpeak(g) },
                        color = if (sel) Clay.Sun else Clay.Surface,
                        contentColor = if (sel) Color.White else Clay.Ink,
                        minHeight = 60.dp, textStyle = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        item { StepTitle("3", "加一個小圖") }
        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                CardTexts.stickers.forEach { s ->
                    val sel = s == sticker
                    Box(
                        Modifier.size(64.dp).clay(if (sel) Clay.SunSoft else Clay.Surface, cornerRadius = 32.dp, elevation = if (sel) 2.dp else 5.dp)
                            .let { if (sel) it.border(3.dp, Clay.Sun, RoundedCornerShape(32.dp)) else it }
                            .clip(RoundedCornerShape(32.dp)).clickable { sticker = s },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (s.isBlank()) Text("不要", style = MaterialTheme.typography.titleSmall, color = Clay.InkSoft)
                        else Text(s, style = MaterialTheme.typography.headlineMedium)
                    }
                }
            }
        }

        item {
            AdvancedStyle(
                expanded = showAdvanced, onToggle = { showAdvanced = !showAdvanced },
                font = font, onFont = { font = it },
                color = color, onColor = { color = it },
                size = size, onSize = { size = it },
                position = position, onPosition = { position = it },
                onReset = { font = CardStyle.FONT_HUNINN; color = "auto"; size = "M"; position = "top" },
            )
        }

        item {
            ClayCard(color = if (shared) Clay.GreenSoft else Clay.SunSoft, modifier = Modifier.fillMaxWidth()) {
                Text(
                    when {
                        shared -> result ?: "做好了！正在存到相簿…"
                        free -> "今天第 1 張免費（會存到相簿，也會傳給家人）"
                        canMake -> "今天已經做過了，再做一張新的要用 ${cost} 朵花\n（下面做過的圖可以免費再分享）"
                        else -> "花不夠了（要 ${cost} 朵）。按時吃藥就會得到花喔！\n（也可以在下面看廣告拿花）"
                    },
                    style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                    color = if (shared) Clay.GreenInk else Clay.SunInk,
                )
                Spacer(Modifier.height(12.dp))
                ClayButton(
                    "完成並分享", icon = AppIcons.Share, enabled = canMake && !shared,
                    onClick = { shared = true; onShare(card, cost) },
                    color = Clay.Sun, contentColor = Color.White, minHeight = 80.dp,
                    textStyle = MaterialTheme.typography.headlineSmall, modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        item {
            MoreFlowersCard(
                adsLeft = profile.adsLeft(today),
                busy = adPhase == AdPhase.Loading,
                onClick = { askAd = true },
            )
        }
        if (history.isNotEmpty()) {
            item { StepTitle("✓", "我做過的早安圖") }
            item { Text("按一下可以再看、再分享（不用花）", style = MaterialTheme.typography.titleMedium, color = Clay.InkSoft) }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(vertical = 6.dp)) {
                    items(history, key = { it.name }) { f -> HistoryThumb(f, onClick = { viewing = f }) }
                }
            }
        }
        item { HowToEarn() }
    }

    if (askAd) AdConfirmDialog(onConfirm = { askAd = false; onWatchAd() }, onDismiss = { askAd = false })
    AdPhaseDialog(adPhase, onCancel = onAdPhaseDone, onDone = onAdPhaseDone)

    if (writing) {
        WriteGreetingDialog(
            initial = if (greeting in CardTexts.greetings) "" else greeting,
            onDone = { text -> if (text.isNotBlank()) { greeting = text; onSpeak(text) }; writing = false },
            onDismiss = { writing = false },
        )
    }

    viewing?.let { f ->
        var big by remember(f) { mutableStateOf<ImageBitmap?>(null) }
        androidx.compose.runtime.LaunchedEffect(f) { big = CardFiles.full(f) }
        AlertDialog(
            onDismissRequest = { viewing = null },
            text = {
                big?.let { androidx.compose.foundation.Image(it, contentDescription = "早安圖", modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))) }
                    ?: Text("讀取中…", style = MaterialTheme.typography.titleMedium)
            },
            confirmButton = {
                TextButton(onClick = { onReshare(f); viewing = null }) {
                    Text("再分享", style = MaterialTheme.typography.titleLarge, color = Clay.SunInk)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewing = null }) { Text("關閉", style = MaterialTheme.typography.titleLarge) }
            },
        )
    }

    askUnlock?.let { bg ->
        val enough = profile.flowers >= bg.price
        AlertDialog(
            onDismissRequest = { askUnlock = null },
            title = { Text("解鎖「${bg.label}」背景", style = MaterialTheme.typography.headlineSmall) },
            text = {
                Text(
                    if (enough) "要用 ${bg.price} 朵花解鎖嗎？解鎖後可以一直用。\n您現在有 ${profile.flowers} 朵花。"
                    else "需要 ${bg.price} 朵花，您現在有 ${profile.flowers} 朵。\n按時吃藥就會得到花喔！",
                    style = MaterialTheme.typography.bodyLarge,
                )
            },
            confirmButton = {
                if (enough) TextButton(onClick = { onUnlock(bg); bgKey = bg.key; askUnlock = null }) {
                    Text("解鎖", style = MaterialTheme.typography.titleLarge, color = Clay.SunInk)
                }
            },
            dismissButton = {
                TextButton(onClick = { askUnlock = null }) { Text(if (enough) "先不要" else "知道了", style = MaterialTheme.typography.titleLarge) }
            },
        )
    }
}

/** 分享圖的像素大小（LINE 等通訊軟體常見的正方形尺寸） */
const val SHARE_SIZE_PX = 1080

/** 把內容以固定像素大小「隱形地」畫出來，同時錄進 layer，之後可轉成圖片 */
@Composable
fun ShareRenderTarget(layer: GraphicsLayer, content: @Composable () -> Unit) {
    Box(
        Modifier
            // 幾乎不佔版面（1px；大小 0 的元件系統會直接跳過不畫）
            .layout { measurable, _ ->
                val p = measurable.measure(Constraints.fixed(SHARE_SIZE_PX, SHARE_SIZE_PX))
                layout(1, 1) { p.place(0, 0) }
            }
            // 只「錄」進 layer、不畫到螢幕上，所以看不見
            .drawWithContent {
                layer.record { this@drawWithContent.drawContent() }
            },
    ) { content() }
}

@Composable
fun FlowerBadge(flowers: Int, modifier: Modifier = Modifier) {
    Row(
        modifier.clay(Clay.Surface, cornerRadius = 28.dp, elevation = 4.dp).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("🌸", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.width(6.dp))
        Text("$flowers", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = Clay.CoralInk)
        Text(" 朵", style = MaterialTheme.typography.titleSmall, color = Clay.InkSoft)
    }
}

@Composable
private fun HistoryThumb(file: File, onClick: () -> Unit) {
    var img by remember(file) { mutableStateOf<ImageBitmap?>(null) }
    androidx.compose.runtime.LaunchedEffect(file) { img = CardFiles.thumbnail(file) }
    Box(
        Modifier.size(120.dp).clay(Clay.Surface, cornerRadius = 18.dp, elevation = 4.dp).clip(RoundedCornerShape(18.dp)).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        img?.let { androidx.compose.foundation.Image(it, contentDescription = "做過的早安圖", modifier = Modifier.fillMaxSize()) }
    }
}

@Composable
private fun WriteGreetingDialog(initial: String, onDone: (String) -> Unit, onDismiss: () -> Unit) {
    var text by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("自己寫一句話", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column {
                androidx.compose.material3.OutlinedTextField(
                    value = text,
                    onValueChange = { text = it.take(CardTexts.MAX_CUSTOM_LENGTH) },
                    textStyle = MaterialTheme.typography.headlineSmall,
                    placeholder = { Text("例如：早安 孫子們", style = MaterialTheme.typography.titleLarge) },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                Text("空一格就會換行。不想打字，可以按鍵盤上的麥克風用說的。", style = MaterialTheme.typography.bodyMedium, color = Clay.InkSoft)
            }
        },
        confirmButton = {
            TextButton(onClick = { onDone(text.trim()) }) { Text("好了", style = MaterialTheme.typography.titleLarge, color = Clay.SunInk) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消", style = MaterialTheme.typography.titleLarge) } },
    )
}

/** 進階：字體、顏色、大小、位置（預設收起來，長輩不想調整就不用看） */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdvancedStyle(
    expanded: Boolean, onToggle: () -> Unit,
    font: String, onFont: (String) -> Unit,
    color: String, onColor: (String) -> Unit,
    size: String, onSize: (String) -> Unit,
    position: String, onPosition: (String) -> Unit,
    onReset: () -> Unit,
) {
    ClayCard(color = if (expanded) Clay.Lavender else Clay.Surface, onClick = onToggle, modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconText(AppIcons.Sparkle, "進階：調整文字", MaterialTheme.typography.titleLarge, Clay.LavenderInk, modifier = Modifier.weight(1f))
            Text(if (expanded) "▲" else "▼", style = MaterialTheme.typography.titleLarge, color = Clay.InkSoft)
        }
        if (!expanded) {
            Text("字體、顏色、大小、位置", style = MaterialTheme.typography.bodyMedium, color = Clay.InkSoft)
            return@ClayCard
        }
        Spacer(Modifier.height(12.dp))
        OptionLabel("字體")
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            CardStyle.fonts.forEach { (key, label) ->
                val family = when (key) {
                    CardStyle.FONT_SERIF -> SerifBlack
                    CardStyle.FONT_SANS -> androidx.compose.ui.text.font.FontFamily.SansSerif
                    else -> Huninn
                }
                OptionButton(label, key == font, { onFont(key) }, Modifier.weight(1f),
                    MaterialTheme.typography.titleLarge.copy(fontFamily = family, fontWeight = FontWeight.Black))
            }
        }
        Spacer(Modifier.height(14.dp))
        OptionLabel("顏色")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            CardStyle.colors.forEach { key ->
                val sel = key == color
                Box(
                    Modifier.size(56.dp).clip(RoundedCornerShape(28.dp)).background(swatchBrush(key))
                        .border(if (sel) 4.dp else 2.dp, if (sel) Clay.Ink else Color(0x33000000), RoundedCornerShape(28.dp))
                        .clickable { onColor(key) },
                    contentAlignment = Alignment.Center,
                ) {
                    if (key == "auto") Text("自動", style = MaterialTheme.typography.labelLarge, color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        OptionLabel("大小")
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            CardStyle.sizes.forEach { (key, label) -> OptionButton(label, key == size, { onSize(key) }, Modifier.weight(1f)) }
        }
        Spacer(Modifier.height(14.dp))
        OptionLabel("位置")
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            CardStyle.positions.forEach { (key, label) -> OptionButton(label, key == position, { onPosition(key) }, Modifier.weight(1f)) }
        }
        Spacer(Modifier.height(14.dp))
        TextButton(onClick = onReset) { Text("恢復原本的樣子", style = MaterialTheme.typography.titleMedium, color = Clay.LavenderInk) }
    }
}

@Composable
private fun OptionLabel(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Clay.Ink, modifier = Modifier.padding(bottom = 6.dp))
}

@Composable
private fun OptionButton(
    label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier,
    style: androidx.compose.ui.text.TextStyle = MaterialTheme.typography.titleMedium,
) {
    ClayButton(
        label, onClick = onClick,
        color = if (selected) Clay.LavenderInk else Clay.Surface,
        contentColor = if (selected) Color.White else Clay.Ink,
        minHeight = 52.dp, textStyle = style, modifier = modifier,
    )
}

@Composable
private fun StepTitle(n: String, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(40.dp).clay(Clay.Sun, cornerRadius = 20.dp, elevation = 3.dp), contentAlignment = Alignment.Center) {
            Text(n, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color.White)
        }
        Spacer(Modifier.width(12.dp))
        Text(text, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = Clay.Ink)
    }
}

@Composable
private fun BackgroundThumb(bg: CardBackground, selected: Boolean, locked: Boolean, photo: ImageBitmap?, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(104.dp)) {
        Box(
            Modifier.size(100.dp).clip(RoundedCornerShape(20.dp))
                .let { if (selected) it.border(4.dp, Clay.Sun, RoundedCornerShape(20.dp)) else it }
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            if (bg == CardBackground.PHOTO && photo == null) {
                Box(Modifier.fillMaxSize().background(Clay.SunSoft), contentAlignment = Alignment.Center) {
                    InlineIcon(AppIcons.Gallery, tint = Clay.SunInk, size = 44.dp)
                }
            } else {
                MorningCardArt(MorningCard(background = bg.key, greeting = "", sticker = "", date = ""), Modifier.fillMaxSize(), photo = photo, dateText = "")
            }
            if (locked) {
                Box(Modifier.fillMaxSize().background(Color(0x99000000)), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        InlineIcon(AppIcons.Lock, tint = Color.White, size = 30.dp)
                        Text("🌸 ${bg.price}", style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        Text(bg.label, style = MaterialTheme.typography.titleSmall, color = if (selected) Clay.SunInk else Clay.InkSoft, textAlign = TextAlign.Center)
    }
}

@Composable
private fun HowToEarn() {
    ClayCard(color = Clay.Surface, modifier = Modifier.fillMaxWidth()) {
        IconText(AppIcons.Flower, "怎麼得到花？", MaterialTheme.typography.titleLarge, Clay.CoralInk)
        Spacer(Modifier.height(8.dp))
        listOf(
            "按時吃藥（前後 30 分鐘內）" to "+${FlowerRules.ON_TIME}",
            "一天的藥全部吃完" to "+${FlowerRules.FULL_DAY}",
            "連續 7 天都吃完" to "+${FlowerRules.STREAK_7}",
            "看一段廣告（每天最多 ${FlowerRules.AD_DAILY_MAX} 次）" to "+${FlowerRules.AD_REWARD}",
        ).forEach { (what, n) ->
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(what, style = MaterialTheme.typography.bodyLarge, color = Clay.Ink, modifier = Modifier.weight(1f))
                ClayChip("🌸 $n", Clay.CoralSoft, Clay.CoralInk)
            }
        }
        Spacer(Modifier.height(4.dp))
        Text("晚一點吃也沒關係，花不會被扣掉。", style = MaterialTheme.typography.bodyMedium, color = Clay.InkSoft)
    }
}
