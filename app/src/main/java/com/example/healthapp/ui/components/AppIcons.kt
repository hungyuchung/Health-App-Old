package com.example.healthapp.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Assignment
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Elderly
import androidx.compose.material.icons.rounded.Emergency
import androidx.compose.material.icons.rounded.FamilyRestroom
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LocalFlorist
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.SentimentDissatisfied
import androidx.compose.material.icons.rounded.SentimentSatisfied
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Vaccines
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.healthapp.ui.theme.Clay

/**
 * 全 App 統一的圖示：Material 圓角粗線條風格。
 * Emoji 只保留在有表情的地方（鼓勵貼圖、小樹、早安圖）。
 */
object AppIcons {
    val Speaker = Icons.AutoMirrored.Rounded.VolumeUp
    val Settings = Icons.Rounded.Settings
    val Pill = Icons.Rounded.Medication
    val Hospital = Icons.Rounded.LocalHospital
    val Book = Icons.AutoMirrored.Rounded.MenuBook
    val Alarm = Icons.Rounded.Alarm
    val Check = Icons.Rounded.CheckCircle
    val Clipboard = Icons.AutoMirrored.Rounded.Assignment
    val Smile = Icons.Rounded.SentimentSatisfied
    val Sad = Icons.Rounded.SentimentDissatisfied
    val Note = Icons.Rounded.EditNote
    val Phone = Icons.Rounded.Call
    val Web = Icons.Rounded.Language
    val Edit = Icons.Rounded.Edit
    val Calendar = Icons.Rounded.CalendarMonth
    val Save = Icons.Rounded.Save
    val Home = Icons.Rounded.Home
    val Warning = Icons.Rounded.Warning
    val Camera = Icons.Rounded.PhotoCamera
    val Gallery = Icons.Rounded.PhotoLibrary
    val Sparkle = Icons.Rounded.AutoAwesome
    val Close = Icons.Rounded.Close
    val Refresh = Icons.Rounded.Refresh
    val Elder = Icons.Rounded.Elderly
    val Family = Icons.Rounded.FamilyRestroom
    val Next = Icons.AutoMirrored.Rounded.ArrowForward
    val Link = Icons.Rounded.Link
    val Heart = Icons.Rounded.Favorite
    val Emergency = Icons.Rounded.Emergency
    val Sun = Icons.Rounded.WbSunny
    val Flower = Icons.Rounded.LocalFlorist
    val Share = Icons.Rounded.Share
    val Lock = Icons.Rounded.Lock
    val PlayAd = Icons.Rounded.PlayCircle

    fun topic(id: String): ImageVector = when (id) {
        "med" -> Pill
        "bp" -> Icons.Rounded.MonitorHeart
        "fall" -> Icons.AutoMirrored.Rounded.DirectionsWalk
        "food" -> Icons.Rounded.Restaurant
        "memory" -> Icons.Rounded.Psychology
        "vaccine" -> Icons.Rounded.Vaccines
        else -> Book
    }

    fun helpLine(number: String): ImageVector = when (number) {
        "119" -> Emergency
        "1966" -> Elder
        else -> Heart
    }
}

/** 圓形黏土底座＋圖示（顏色幫長輩分辨功能：綠＝吃藥、藍＝看醫生…） */
@Composable
fun ClayIcon(
    icon: ImageVector,
    tint: Color,
    background: Color,
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    elevation: Dp = 4.dp,
) {
    Box(
        modifier.size(size).clay(background, cornerRadius = size / 2, elevation = elevation),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(size * 0.56f))
    }
}

/** 文字旁邊的小圖示 */
@Composable
fun InlineIcon(icon: ImageVector, tint: Color = Clay.Ink, size: Dp = 28.dp, modifier: Modifier = Modifier) {
    Icon(icon, contentDescription = null, tint = tint, modifier = modifier.size(size))
}

/** 圖示＋標題文字（取代原本放在字前面的 emoji） */
@Composable
fun IconText(
    icon: ImageVector,
    text: String,
    style: androidx.compose.ui.text.TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    fontWeight: androidx.compose.ui.text.font.FontWeight? = androidx.compose.ui.text.font.FontWeight.Bold,
    iconTint: Color = color,
) {
    androidx.compose.foundation.layout.Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        val h = with(androidx.compose.ui.platform.LocalDensity.current) { style.fontSize.toDp() }
        Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(h * 1.25f))
        androidx.compose.foundation.layout.Spacer(Modifier.size(8.dp))
        androidx.compose.material3.Text(text, style = style, fontWeight = fontWeight, color = color)
    }
}
