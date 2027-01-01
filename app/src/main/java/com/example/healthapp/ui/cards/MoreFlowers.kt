package com.example.healthapp.ui.cards

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.healthapp.data.FlowerRules
import com.example.healthapp.ui.components.AppIcons
import com.example.healthapp.ui.components.ClayButton
import com.example.healthapp.ui.components.ClayCard
import com.example.healthapp.ui.components.IconText
import com.example.healthapp.ui.theme.Clay

/** 看廣告拿花的進度 */
sealed interface AdPhase {
    data object Idle : AdPhase
    data object Loading : AdPhase
    data class Result(val message: String, val gotFlower: Boolean) : AdPhase
}

/** 「取得更多花朵」卡片：長輩自己選擇要不要看廣告 */
@Composable
fun MoreFlowersCard(adsLeft: Int, busy: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    ClayCard(color = Clay.Surface, modifier = modifier.fillMaxWidth()) {
        IconText(AppIcons.Flower, "取得更多花朵", MaterialTheme.typography.titleLarge, Clay.CoralInk)
        Spacer(Modifier.height(6.dp))
        Text(
            if (adsLeft > 0) "看完一段廣告，得到 🌸 ${FlowerRules.AD_REWARD} 朵花\n（今天還可以看 $adsLeft 次）"
            else "今天看廣告的次數用完了，明天再來。\n按時吃藥也會得到花喔！",
            style = MaterialTheme.typography.bodyLarge, color = Clay.Ink,
        )
        if (adsLeft <= 0) return@ClayCard
        Spacer(Modifier.height(12.dp))
        ClayButton(
            if (busy) "廣告準備中…" else "看廣告拿花",
            icon = AppIcons.PlayAd, enabled = !busy, onClick = onClick,
            color = Clay.Coral, contentColor = Color.White, minHeight = 64.dp,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** 看廣告前先說清楚：多久、怎麼關、不會扣花 */
@Composable
fun AdConfirmDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("要看一段廣告嗎？", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    "看完可以得到 🌸 ${FlowerRules.AD_REWARD} 朵花",
                    "廣告大約 15～30 秒",
                    "看完後，按畫面角落的「✕」就會回到早安康",
                    "中途不想看也可以按「✕」離開，不會扣花",
                    "不用點廣告裡面的東西",
                ).forEach { Text("・$it", style = MaterialTheme.typography.titleMedium, color = Clay.Ink) }
            }
        },
        confirmButton = {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ClayButton("好，看廣告", icon = AppIcons.PlayAd, onClick = onConfirm,
                    color = Clay.Coral, contentColor = Color.White, minHeight = 64.dp, modifier = Modifier.fillMaxWidth())
                ClayButton("先不要", onClick = onDismiss,
                    color = Clay.Surface, contentColor = Clay.Ink, minHeight = 64.dp, modifier = Modifier.fillMaxWidth())
            }
        },
    )
}

/** 載入中／結果 */
@Composable
fun AdPhaseDialog(phase: AdPhase, onCancel: () -> Unit, onDone: () -> Unit) {
    when (phase) {
        AdPhase.Idle -> Unit
        AdPhase.Loading -> AlertDialog(
            onDismissRequest = onCancel,
            text = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(36.dp), color = Clay.Coral)
                    Spacer(Modifier.size(16.dp))
                    Text("廣告準備中，請稍等…", style = MaterialTheme.typography.titleLarge, color = Clay.Ink)
                }
            },
            confirmButton = {
                ClayButton("取消", onClick = onCancel, color = Clay.Surface, contentColor = Clay.Ink,
                    minHeight = 60.dp, modifier = Modifier.fillMaxWidth())
            },
        )
        is AdPhase.Result -> AlertDialog(
            onDismissRequest = onDone,
            title = if (phase.gotFlower) ({ Text("🌸 +${FlowerRules.AD_REWARD}", style = MaterialTheme.typography.displaySmall, color = Clay.CoralInk) }) else null,
            text = { Text(phase.message, style = MaterialTheme.typography.titleLarge, color = Clay.Ink) },
            confirmButton = {
                ClayButton("好", onClick = onDone, color = Clay.Green, contentColor = Color.White,
                    minHeight = 60.dp, modifier = Modifier.fillMaxWidth())
            },
        )
    }
}
