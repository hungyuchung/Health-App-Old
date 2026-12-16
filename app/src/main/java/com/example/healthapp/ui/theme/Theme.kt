package com.example.healthapp.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.sp
import com.example.healthapp.R

/**
 * 黏土風配色：暖奶油底色＋飽和但柔和的黏土色塊。
 * 文字一律用深色（Ink），確保長輩看得清楚（對比度 > 7:1）。
 */
object Clay {
    val Cream = Color(0xFFF6EEE3)
    val Surface = Color(0xFFFFF9F2)
    val Ink = Color(0xFF2D2A26)
    val InkSoft = Color(0xFF5F574F)

    val Green = Color(0xFF2E8B57)
    val GreenSoft = Color(0xFFCDEBD7)
    val GreenInk = Color(0xFF1B5A37)

    val Coral = Color(0xFFE5674C)
    val CoralSoft = Color(0xFFFCD8CD)
    val CoralInk = Color(0xFF93301C)

    val Butter = Color(0xFFFFE3A0)
    val ButterInk = Color(0xFF6E5000)

    val Sky = Color(0xFFCFE5F6)
    val SkyInk = Color(0xFF1E5B87)

    val Lavender = Color(0xFFE6DCFA)
    val LavenderInk = Color(0xFF55399A)

    val Peach = Color(0xFFFFD9C2)

    // 早安康品牌色：晨光橘
    val Sun = Color(0xFFF59A3C)
    val SunSoft = Color(0xFFFFE6C7)
    val SunInk = Color(0xFF9A4E08)
    val Disabled = Color(0xFFD9D2C9)
}

val Huninn = FontFamily(Font(R.font.jf_openhuninn, FontWeight.Normal))

/** 早安圖用的明體：思源宋體 Black（Noto Serif TC，SIL OFL），只保留常用字；罕用字會自動改用系統字型 */
val SerifBlack = FontFamily(Font(R.font.noto_serif_tc_black, FontWeight.Black))

private fun TextStyle.h(size: Int, weight: FontWeight = FontWeight.Normal) =
    copy(fontFamily = Huninn, fontSize = size.sp, lineHeight = (size * 1.35f).sp, fontWeight = weight)

/** 字級整體放大：長輩最常看的內文是 22sp */
private val ElderTypography = Typography().run {
    copy(
        displayLarge = displayLarge.h(48),
        displayMedium = displayMedium.h(40),
        displaySmall = displaySmall.h(34),
        headlineLarge = headlineLarge.h(32),
        headlineMedium = headlineMedium.h(28),
        headlineSmall = headlineSmall.h(26),
        titleLarge = titleLarge.h(24),
        titleMedium = titleMedium.h(22),
        titleSmall = titleSmall.h(20),
        bodyLarge = bodyLarge.h(22),
        bodyMedium = bodyMedium.h(20),
        bodySmall = bodySmall.h(18),
        labelLarge = labelLarge.h(20),
        labelMedium = labelMedium.h(18),
        labelSmall = labelSmall.h(16),
    )
}

private val ClayColors = lightColorScheme(
    primary = Clay.Green,
    onPrimary = Color.White,
    secondary = Clay.Coral,
    onSecondary = Color.White,
    background = Clay.Cream,
    onBackground = Clay.Ink,
    surface = Clay.Surface,
    onSurface = Clay.Ink,
    surfaceVariant = Clay.Surface,
    onSurfaceVariant = Clay.InkSoft,
    outline = Color(0xFFB9AFA4),
    error = Clay.CoralInk,
)

/** fontScale：長輩可在設定中調整（1.0 = 大、1.2 = 特大） */
@Composable
fun HealthTheme(fontScale: Float = 1f, content: @Composable () -> Unit) {
    val density = LocalDensity.current
    CompositionLocalProvider(
        LocalDensity provides Density(density.density, density.fontScale * fontScale)
    ) {
        MaterialTheme(colorScheme = ClayColors, typography = ElderTypography, content = content)
    }
}
