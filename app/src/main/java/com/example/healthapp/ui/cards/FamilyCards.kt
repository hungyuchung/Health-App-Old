package com.example.healthapp.ui.cards

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.healthapp.data.CardBackground
import com.example.healthapp.data.ElderProfile
import com.example.healthapp.data.MorningCard
import com.example.healthapp.ui.components.AppIcons
import com.example.healthapp.ui.components.ClayButton
import com.example.healthapp.ui.components.ClayCard
import com.example.healthapp.ui.components.IconText
import com.example.healthapp.ui.components.chineseDate
import com.example.healthapp.ui.theme.Clay
import java.time.LocalDate

/** 家人首頁：長輩最新的早安圖＋按讚（按讚會變成一則鼓勵，長輩會看到並聽到） */
@Composable
fun LatestCardSection(name: String, profile: ElderProfile, card: MorningCard?, today: LocalDate, onLike: (MorningCard) -> Unit) {
    ClayCard(color = Clay.SunSoft, modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconText(AppIcons.Sun, "$name 的早安圖", MaterialTheme.typography.titleLarge, Clay.SunInk, modifier = Modifier.weight(1f))
            FlowerBadge(profile.flowers)
        }
        Spacer(Modifier.height(10.dp))
        if (card == null) {
            Text("$name 按時吃藥會得到花，可以用來做早安圖傳給您。", style = MaterialTheme.typography.bodyMedium, color = Clay.Ink)
            return@ClayCard
        }
        val d = runCatching { LocalDate.parse(card.date) }.getOrNull()
        val whenText = when (d) {
            today -> "今天"
            today.minusDays(1) -> "昨天"
            null -> ""
            else -> "${d.monthValue}/${d.dayOfMonth}"
        }
        MorningCardArt(card, Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)), dateText = d?.let { chineseDate(it) } ?: "")
        if (card.background == CardBackground.PHOTO.key) {
            Text("（這張用了長輩自己的照片，照片只在分享的圖裡）", style = MaterialTheme.typography.bodySmall, color = Clay.InkSoft)
        }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("$whenText 做的", style = MaterialTheme.typography.bodyMedium, color = Clay.InkSoft)
                Text("共做了 ${profile.cardsMade} 張", style = MaterialTheme.typography.bodySmall, color = Clay.InkSoft)
            }
            Spacer(Modifier.width(10.dp))
            ClayButton(
                if (card.liked) "已按讚" else "按讚回應", icon = AppIcons.Heart, enabled = !card.liked,
                onClick = { onLike(card) }, color = Clay.Coral, contentColor = Color.White,
                minHeight = 56.dp, textStyle = MaterialTheme.typography.titleMedium,
            )
        }
    }
}
