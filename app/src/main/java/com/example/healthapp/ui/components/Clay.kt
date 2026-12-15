package com.example.healthapp.ui.components

import android.graphics.Paint
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.healthapp.ui.theme.Clay

/**
 * 黏土質感：
 *  1. 右下方柔和的彩色陰影（像黏土放在桌上）
 *  2. 左上方白色反光
 *  3. 本體上亮下暗的漸層＋頂部內側高光，看起來圓潤有厚度
 */
fun Modifier.clay(
    color: Color,
    cornerRadius: Dp = 28.dp,
    elevation: Dp = 10.dp,
): Modifier = drawBehind {
    val r = cornerRadius.toPx()
    val e = elevation.toPx()
    val canvas = drawContext.canvas.nativeCanvas
    if (e > 0f) {
        val shadow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color.toArgb()
            setShadowLayer(e * 1.4f, e * 0.25f, e * 0.75f, lerp(color, Color(0xFF5A3E2B), 0.55f).copy(alpha = 0.40f).toArgb())
        }
        canvas.drawRoundRect(0f, 0f, size.width, size.height, r, r, shadow)
        val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color.toArgb()
            setShadowLayer(e * 1.0f, -e * 0.35f, -e * 0.35f, Color.White.copy(alpha = 0.85f).toArgb())
        }
        canvas.drawRoundRect(0f, 0f, size.width, size.height, r, r, glow)
    }
    drawRoundRect(
        brush = Brush.verticalGradient(
            listOf(lerp(color, Color.White, 0.28f), color, lerp(color, Color.Black, 0.05f))
        ),
        cornerRadius = CornerRadius(r),
    )
    val inset = 2.dp.toPx()
    drawRoundRect(
        brush = Brush.verticalGradient(
            0f to Color.White.copy(alpha = 0.65f),
            0.45f to Color.White.copy(alpha = 0f),
        ),
        topLeft = Offset(inset, inset),
        size = Size(size.width - inset * 2, size.height - inset * 2),
        cornerRadius = CornerRadius(r - inset),
        style = Stroke(width = 2.5.dp.toPx()),
    )
}

@Composable
fun ClayCard(
    modifier: Modifier = Modifier,
    color: Color = Clay.Surface,
    cornerRadius: Dp = 28.dp,
    elevation: Dp = 10.dp,
    contentPadding: PaddingValues = PaddingValues(20.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.98f else 1f, label = "cardPress")
    Column(
        modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clay(color, cornerRadius, if (pressed) elevation / 3 else elevation)
            .clip(RoundedCornerShape(cornerRadius))
            .then(
                if (onClick != null) Modifier.clickable(interaction, indication = null, role = Role.Button, onClick = onClick)
                else Modifier
            )
            .padding(contentPadding),
        content = content,
    )
}

/** 大顆、按下去會「壓扁」的黏土按鈕，最小高度 72dp */
@Composable
fun ClayButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = Clay.Green,
    contentColor: Color = Color.White,
    emoji: String? = null,
    enabled: Boolean = true,
    minHeight: Dp = 72.dp,
    textStyle: TextStyle = MaterialTheme.typography.titleLarge,
    icon: ImageVector? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.95f else 1f, label = "btnPress")
    val bg = if (enabled) color else Clay.Disabled
    val fg = if (enabled) contentColor else Clay.InkSoft
    Box(
        modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .heightIn(min = minHeight)
            .clay(bg, cornerRadius = 24.dp, elevation = if (pressed || !enabled) 2.dp else 8.dp)
            .clip(RoundedCornerShape(24.dp))
            .clickable(interaction, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(if (minHeight >= 72.dp) 32.dp else 26.dp))
                Spacer(Modifier.width(10.dp))
            } else if (emoji != null) {
                Text(emoji, style = textStyle)
                Spacer(Modifier.width(10.dp))
            }
            Text(text, style = textStyle, color = fg, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        }
    }
}

/** 圓形黏土按鈕（例如喇叭朗讀） */
@Composable
fun ClayRoundButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = Clay.Butter,
    tint: Color = Clay.ButterInk,
    size: Dp = 68.dp,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.92f else 1f, label = "roundPress")
    Box(
        modifier
            .size(size)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clay(color, cornerRadius = size / 2, elevation = if (pressed) 2.dp else 8.dp)
            .clip(RoundedCornerShape(size / 2))
            .clickable(interaction, indication = null, role = Role.Button, onClickLabel = contentDescription, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(size * 0.5f))
    }
}

/** 小標籤：已吃／還沒到／忘了吃 */
@Composable
fun ClayChip(text: String, color: Color, textColor: Color, modifier: Modifier = Modifier) {
    Box(
        modifier
            .clay(color, cornerRadius = 18.dp, elevation = 3.dp)
            .padding(horizontal = 14.dp, vertical = 6.dp),
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge, color = textColor, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        color = Clay.Ink,
        modifier = modifier.padding(top = 8.dp, bottom = 4.dp, start = 4.dp),
    )
}
