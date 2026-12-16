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
import com.example.healthapp.data.CardBackground
import com.example.healthapp.data.CardTexts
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
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val layer = rememberGraphicsLayer()
    var photo by remember { mutableStateOf<ImageBitmap?>(null) }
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
        onShare = { card, cost ->
            scope.launch {
                val image = layer.toImageBitmap()
                onSave(card, cost)
                runCatching { shareCard(context, image) }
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
) {
    var bgKey by rememberSaveable { mutableStateOf(CardBackground.SUNRISE.key) }
    var greeting by rememberSaveable { mutableStateOf(CardTexts.greetings.first()) }
    var sticker by rememberSaveable { mutableStateOf("🌸") }
    var askUnlock by remember { mutableStateOf<CardBackground?>(null) }
    var shared by remember { mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(bgKey, greeting, sticker) { shared = false }

    val card = MorningCard(background = bgKey, greeting = greeting, sticker = sticker, date = today.toString())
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
            ClayCard(color = if (shared) Clay.GreenSoft else Clay.SunSoft, modifier = Modifier.fillMaxWidth()) {
                Text(
                    when {
                        shared -> "已經傳給家人看了！也可以再分享到 LINE"
                        free -> "今天第 1 張免費"
                        canMake -> "今天已經做過了，再做一張要用 ${cost} 朵花"
                        else -> "花不夠了（要 ${cost} 朵）。按時吃藥就會得到花喔！"
                    },
                    style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                    color = if (shared) Clay.GreenInk else Clay.SunInk,
                )
                Spacer(Modifier.height(12.dp))
                ClayButton(
                    "做好了，分享出去", icon = AppIcons.Share, enabled = canMake,
                    onClick = { shared = true; onShare(card, cost) },
                    color = Clay.Sun, contentColor = Color.White, minHeight = 80.dp,
                    textStyle = MaterialTheme.typography.headlineSmall, modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        item { HowToEarn() }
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
