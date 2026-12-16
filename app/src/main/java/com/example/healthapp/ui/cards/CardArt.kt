package com.example.healthapp.ui.cards

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.healthapp.data.CardBackground
import com.example.healthapp.data.CardStyle
import com.example.healthapp.ui.theme.SerifBlack
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontFamily
import com.example.healthapp.data.MorningCard
import com.example.healthapp.ui.theme.Huninn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.cos
import kotlin.math.sin

/** 每種背景搭配的字色（亮底用紅字白邊，暗底用金字深邊，就是長輩圖的經典配色） */
private data class Ink(val fill: Color, val stroke: Color, val date: Color)

private fun inkFor(bg: CardBackground) = when (bg) {
    CardBackground.SUNRISE -> Ink(Color(0xFFD62828), Color.White, Color(0xFF7A3B00))
    CardBackground.SKY -> Ink(Color(0xFF1D4ED8), Color.White, Color(0xFF1E3A5F))
    CardBackground.BLOSSOM -> Ink(Color(0xFFD6336C), Color.White, Color(0xFF7A2E4A))
    CardBackground.LOTUS -> Ink(Color(0xFFC2185B), Color.White, Color(0xFF145A4A))
    CardBackground.NIGHT -> Ink(Color(0xFFFFD54F), Color(0xFF1A2350), Color(0xFFFFF3C4))
    CardBackground.FESTIVE -> Ink(Color(0xFFFFE082), Color(0xFF8B0000), Color(0xFFFFF3C4))
    CardBackground.PHOTO -> Ink(Color(0xFFFFEB3B), Color(0xFF3A2A00), Color.White)
}

/**
 * 一張正方形早安圖。全部用 Canvas 畫，不需要任何圖片素材；
 * 家人手機收到的只是參數，會重新畫出一模一樣的圖。
 */
@Composable
fun MorningCardArt(card: MorningCard, modifier: Modifier = Modifier, photo: ImageBitmap? = null, dateText: String = card.date) {
    val bg = CardBackground.of(card.background).let { if (it == CardBackground.PHOTO && photo == null) CardBackground.SUNRISE else it }
    val ink = inkFor(bg)
    BoxWithConstraints(modifier.aspectRatio(1f)) {
        val w = maxWidth
        val density = LocalDensity.current
        // 字的大小跟著圖片大小走，不受手機字體設定影響（分享出去的圖才一致）
        fun sp(fraction: Float) = with(density) { (w * fraction).toSp() }

        if (bg == CardBackground.PHOTO && photo != null) {
            Image(photo, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0x66000000), Color.Transparent, Color(0x55000000)))))
        } else {
            Canvas(Modifier.fillMaxSize()) { drawBackground(bg) }
        }

        // 問候語：一個詞一行，粗體描邊字
        val lines = card.greeting.replace("！", "！ ").split(" ", "\n").filter { it.isNotBlank() }
        val paint = paintFor(card.color, ink)
        val scale = when (card.size) { "S" -> 0.8f; "L" -> 1.22f; else -> 1f }
        val family = when (card.font) {
            CardStyle.FONT_SERIF -> SerifBlack
            CardStyle.FONT_SANS -> FontFamily.SansSerif
            else -> Huninn
        }
        val (align, pad) = when (card.position) {
            "middle" -> Alignment.Center to PaddingValues(0.dp)
            "bottom" -> Alignment.BottomCenter to PaddingValues(bottom = w * 0.17f)
            else -> Alignment.TopCenter to PaddingValues(top = w * 0.07f)
        }
        Column(Modifier.fillMaxWidth().align(align).padding(pad).padding(horizontal = w * 0.04f), horizontalAlignment = Alignment.CenterHorizontally) {
            lines.forEachIndexed { i, line ->
                // 第一行最大；字多時自動縮小（每個字約佔 1 個字寬，整行不超過圖片寬的 92%）
                val base = (if (i == 0) 0.16f else 0.115f) * scale
                val size = minOf(base, 0.92f / maxOf(line.length, 1))
                OutlinedText(line, sp(size), paint, w * 0.018f, family)
            }
        }
        // 日期
        Text(
            dateText,
            style = TextStyle(fontFamily = Huninn, fontSize = sp(0.055f), color = ink.date, fontWeight = FontWeight.Bold,
                shadow = Shadow(Color(0x55FFFFFF), Offset(0f, 2f), 4f)),
            modifier = Modifier.align(Alignment.BottomStart).padding(start = w * 0.05f, bottom = w * 0.045f)
                .background(Color(0x55FFFFFF), RoundedCornerShape(w * 0.03f)).padding(horizontal = w * 0.025f, vertical = w * 0.008f),
        )
        // 貼圖
        if (card.sticker.isNotBlank()) {
            // 文字放下面時，貼圖改到右上角，避免蓋到字
            val corner = if (card.position == "bottom") Modifier.align(Alignment.TopEnd).padding(end = w * 0.05f, top = w * 0.05f)
                else Modifier.align(Alignment.BottomEnd).padding(end = w * 0.05f, bottom = w * 0.06f)
            Text(card.sticker, fontSize = sp(0.17f), modifier = corner)
        }
        Text(
            "早安康", style = TextStyle(fontFamily = Huninn, fontSize = sp(0.032f), color = Color(0x99FFFFFF)),
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = w * 0.015f),
        )
    }
}

/** 字的填色（純色或漸層）＋描邊色 */
private class TextPaint(val fill: Color? = null, val brush: Brush? = null, val stroke: Color)

private val Rainbow = listOf(Color(0xFFE53935), Color(0xFFFF9800), Color(0xFFFDD835), Color(0xFF43A047), Color(0xFF1E88E5), Color(0xFF8E24AA))
private val GoldGrad = listOf(Color(0xFFFFF59D), Color(0xFFFFC107), Color(0xFFB8860B), Color(0xFFFFD54F))

/** 進階模式選色用的樣本（給編輯器畫小圓點） */
fun swatchBrush(key: String): Brush = when (key) {
    "rainbow" -> Brush.sweepGradient(Rainbow + Rainbow.first())
    "goldgrad" -> Brush.linearGradient(GoldGrad)
    "auto" -> Brush.linearGradient(listOf(Color(0xFFD62828), Color(0xFF1D4ED8)))
    else -> SolidColor(solid(key) ?: Color.Black)
}

private fun solid(key: String): Color? = when (key) {
    "red" -> Color(0xFFD62828)
    "gold" -> Color(0xFFFFC928)
    "white" -> Color.White
    "blue" -> Color(0xFF1D4ED8)
    "green" -> Color(0xFF2E9E44)
    "purple" -> Color(0xFF8E24AA)
    else -> null
}

private fun paintFor(key: String, ink: Ink): TextPaint {
    val dark = Color(0xFF4A2300)
    return when (key) {
        "rainbow" -> TextPaint(brush = Brush.linearGradient(Rainbow), stroke = Color.White)
        "goldgrad" -> TextPaint(brush = Brush.verticalGradient(GoldGrad), stroke = Color(0xFF8B0000))
        "gold", "white" -> TextPaint(fill = solid(key), stroke = dark)
        "auto" -> TextPaint(fill = ink.fill, stroke = ink.stroke)
        else -> TextPaint(fill = solid(key) ?: ink.fill, stroke = Color.White)
    }
}

@Composable
private fun OutlinedText(text: String, size: androidx.compose.ui.unit.TextUnit, paint: TextPaint, strokeWidth: Dp, family: FontFamily) {
    val px = with(LocalDensity.current) { strokeWidth.toPx() }
    val base = TextStyle(fontFamily = family, fontSize = size, fontWeight = FontWeight.Black, textAlign = TextAlign.Center, lineHeight = size * 1.15f)
    Box {
        Text(text, style = base.copy(color = paint.stroke, drawStyle = Stroke(width = px * 2, join = androidx.compose.ui.graphics.StrokeJoin.Round)))
        val fillStyle = if (paint.brush != null) base.copy(brush = paint.brush) else base.copy(color = paint.fill ?: Color.Red)
        Text(text, style = fillStyle.copy(shadow = Shadow(Color(0x40000000), Offset(0f, px), px)))
    }
}

// ---------------- 背景 ----------------

private fun DrawScope.drawBackground(bg: CardBackground) {
    val w = size.width
    val h = size.height
    when (bg) {
        CardBackground.SUNRISE -> {
            drawRect(Brush.verticalGradient(listOf(Color(0xFFFF9E6B), Color(0xFFFFC98A), Color(0xFFFFF0D2))))
            drawCircle(Brush.radialGradient(listOf(Color(0x99FFFFFF), Color.Transparent), Offset(w * .5f, h * .66f), w * .42f), w * .42f, Offset(w * .5f, h * .66f))
            drawCircle(Color(0xFFFF7A2F), w * .17f, Offset(w * .5f, h * .66f))
            sunRays(Offset(w * .5f, h * .66f), w * .22f, w * .32f, Color(0x55FFFFFF))
            hill(0.70f, 0.82f, Color(0xFF8BCB6B))
            hill(0.80f, 0.90f, Color(0xFF5DAE4E))
        }
        CardBackground.SKY -> {
            drawRect(Brush.verticalGradient(listOf(Color(0xFF6EC1F0), Color(0xFFBFE7FF), Color(0xFFEFFAFF))))
            cloud(Offset(w * .22f, h * .58f), w * .09f)
            cloud(Offset(w * .74f, h * .50f), w * .11f)
            cloud(Offset(w * .55f, h * .72f), w * .07f)
            hill(0.84f, 0.92f, Color(0xFF7CCB72))
        }
        CardBackground.BLOSSOM -> {
            drawRect(Brush.verticalGradient(listOf(Color(0xFFFFE0EA), Color(0xFFFFF5E8))))
            val spots = listOf(.10f to .55f, .28f to .78f, .85f to .60f, .70f to .86f, .48f to .92f, .92f to .90f, .08f to .92f, .62f to .62f)
            spots.forEachIndexed { i, (x, y) ->
                flower(Offset(w * x, h * y), w * (0.045f + (i % 3) * 0.015f),
                    listOf(Color(0xFFFF8FB1), Color(0xFFFFB3C7), Color(0xFFFFD166), Color(0xFFF7A8D8))[i % 4])
            }
        }
        CardBackground.LOTUS -> {
            drawRect(Brush.verticalGradient(listOf(Color(0xFFDDF4EC), Color(0xFF9FDCCB), Color(0xFF6FC2B0))))
            listOf(.18f to .80f, .80f to .74f, .55f to .93f, .35f to .64f).forEach { (x, y) ->
                drawOval(Color(0xFF3E9B5F), Offset(w * x - w * .12f, h * y - w * .04f), Size(w * .24f, w * .08f))
            }
            lotus(Offset(w * .22f, h * .76f), w * .06f)
            lotus(Offset(w * .80f, h * .70f), w * .075f)
        }
        CardBackground.NIGHT -> {
            drawRect(Brush.verticalGradient(listOf(Color(0xFF16204D), Color(0xFF2F3E80), Color(0xFF5A5FA8))))
            val stars = listOf(.1f to .1f, .85f to .12f, .7f to .3f, .15f to .45f, .92f to .5f, .4f to .55f, .6f to .78f, .25f to .88f, .05f to .7f, .8f to .9f)
            stars.forEachIndexed { i, (x, y) -> drawCircle(Color(0xFFFFF6C8), w * (0.006f + (i % 3) * 0.004f), Offset(w * x, h * y)) }
            drawCircle(Color(0xFFFFF1B8), w * .12f, Offset(w * .72f, h * .66f))
            drawCircle(Color(0xFF3A4A8E), w * .11f, Offset(w * .77f, h * .62f))
        }
        CardBackground.FESTIVE -> {
            drawRect(Brush.verticalGradient(listOf(Color(0xFFC81D25), Color(0xFFE63946), Color(0xFFF4A261))))
            listOf(.14f, .86f).forEach { x ->
                drawLine(Color(0xFFFFD166), Offset(w * x, 0f), Offset(w * x, h * .55f), strokeWidth = w * .006f)
                drawOval(Color(0xFFFFB703), Offset(w * x - w * .07f, h * .55f), Size(w * .14f, w * .12f))
                drawOval(Color(0xFFE85D04), Offset(w * x - w * .055f, h * .565f), Size(w * .11f, w * .09f))
            }
            val dots = listOf(.3f to .6f, .5f to .7f, .7f to .62f, .4f to .85f, .62f to .9f, .2f to .78f, .82f to .8f)
            dots.forEachIndexed { i, (x, y) -> drawCircle(if (i % 2 == 0) Color(0xFFFFD166) else Color(0xFFFFF3C4), w * .012f, Offset(w * x, h * y)) }
        }
        CardBackground.PHOTO -> drawRect(Color(0xFFFFE6C7))
    }
}

private fun DrawScope.hill(top: Float, base: Float, color: Color) {
    val w = size.width
    val h = size.height
    val p = Path().apply {
        moveTo(0f, h * base)
        cubicTo(w * .25f, h * top, w * .55f, h * top, w * .75f, h * (top + base) / 2)
        cubicTo(w * .88f, h * base * .98f, w, h * top, w, h * top)
        lineTo(w, h); lineTo(0f, h); close()
    }
    drawPath(p, color)
}

private fun DrawScope.cloud(c: Offset, r: Float) {
    val white = Color(0xF2FFFFFF)
    drawCircle(white, r, c)
    drawCircle(white, r * .8f, c + Offset(-r * 1.1f, r * .25f))
    drawCircle(white, r * .85f, c + Offset(r * 1.1f, r * .2f))
    drawOval(white, Offset(c.x - r * 1.9f, c.y), Size(r * 3.8f, r * 1.0f))
}

private fun DrawScope.flower(c: Offset, r: Float, petal: Color) {
    for (i in 0 until 5) {
        val a = Math.toRadians(i * 72.0 - 90)
        drawCircle(petal, r * .62f, c + Offset((cos(a) * r * .7f).toFloat(), (sin(a) * r * .7f).toFloat()))
    }
    drawCircle(Color(0xFFFFE08A), r * .45f, c)
}

private fun DrawScope.lotus(c: Offset, r: Float) {
    listOf(-50f, -25f, 0f, 25f, 50f).forEach { deg ->
        rotate(deg, pivot = c) {
            drawOval(if (deg == 0f) Color(0xFFFF8FB1) else Color(0xFFFFB3C7), Offset(c.x - r * .35f, c.y - r * 1.4f), Size(r * .7f, r * 1.5f))
        }
    }
}

private fun DrawScope.sunRays(c: Offset, from: Float, to: Float, color: Color) {
    for (i in 0 until 12) {
        val a = Math.toRadians(i * 30.0)
        val dx = cos(a).toFloat()
        val dy = sin(a).toFloat()
        drawLine(color, c + Offset(dx * from, dy * from), c + Offset(dx * to, dy * to), strokeWidth = size.width * .012f)
    }
}

// ---------------- 分享 ----------------

/**
 * 早安圖檔案：每張做好的圖都在長輩手機裡留一份（App 內「我做過的早安圖」用，最多 30 張），
 * 並另存一份到相簿「Pictures/早安康」。
 */
object CardFiles {
    private const val KEEP = 30

    private fun dir(context: Context) = File(context.filesDir, "cards").apply { mkdirs() }

    suspend fun save(context: Context, id: String, image: ImageBitmap): File = withContext(Dispatchers.IO) {
        val file = File(dir(context), "$id.jpg")
        FileOutputStream(file).use { toShareBitmap(image).compress(Bitmap.CompressFormat.JPEG, 95, it) }
        list(context).drop(KEEP).forEach { it.delete() }
        file
    }

    fun list(context: Context): List<File> =
        dir(context).listFiles { f -> f.name.endsWith(".jpg") }.orEmpty().sortedByDescending { it.lastModified() }

    /** 存到相簿（Android 10 以上不需要權限）；成功回傳 true */
    suspend fun saveToGallery(context: Context, file: File): Boolean = withContext(Dispatchers.IO) {
        if (android.os.Build.VERSION.SDK_INT < 29) return@withContext false
        runCatching {
            val resolver = context.contentResolver
            val values = android.content.ContentValues().apply {
                put(android.provider.MediaStore.Images.Media.DISPLAY_NAME, "早安圖_${file.nameWithoutExtension}.jpg")
                put(android.provider.MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                put(android.provider.MediaStore.Images.Media.RELATIVE_PATH, "Pictures/早安康")
                put(android.provider.MediaStore.Images.Media.IS_PENDING, 1)
            }
            val uri = resolver.insert(android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return@runCatching false
            resolver.openOutputStream(uri)?.use { out -> file.inputStream().use { it.copyTo(out) } }
            values.clear()
            values.put(android.provider.MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            true
        }.getOrDefault(false)
    }

    /** 打開分享選單（可以選 LINE 傳給親友） */
    fun share(context: Context, file: File) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "image/jpeg"
            putExtra(Intent.EXTRA_STREAM, uri)
            // 有些 App（例如 LINE）要靠 ClipData 才拿得到讀取權限
            clipData = android.content.ClipData.newRawUri("早安圖", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(send, "分享早安圖").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(chooser)
    }

    /** 縮圖（清單用） */
    suspend fun thumbnail(file: File): ImageBitmap? = withContext(Dispatchers.IO) {
        runCatching { BitmapFactory.decodeFile(file.path, BitmapFactory.Options().apply { inSampleSize = 4 })?.asImageBitmap() }.getOrNull()
    }

    suspend fun full(file: File): ImageBitmap? = withContext(Dispatchers.IO) {
        runCatching { BitmapFactory.decodeFile(file.path)?.asImageBitmap() }.getOrNull()
    }
}

/**
 * 轉成一般的 ARGB 圖片並鋪白底：畫面擷取出來可能是「硬體圖片」或帶透明，
 * 直接存檔在部分手機會變成空白，JPEG 也不支援透明。
 */
fun toShareBitmap(image: ImageBitmap): Bitmap {
    val src = image.asAndroidBitmap().let {
        if (it.config == Bitmap.Config.HARDWARE) it.copy(Bitmap.Config.ARGB_8888, false) else it
    }
    val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
    android.graphics.Canvas(out).apply {
        drawColor(android.graphics.Color.WHITE)
        drawBitmap(src, 0f, 0f, null)
    }
    return out
}

/** 讀相簿照片（縮小到約 1200px，避免記憶體不夠） */
suspend fun loadPhoto(context: Context, uri: Uri): Bitmap? = withContext(Dispatchers.IO) {
    runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= 1200) sample *= 2
        val bmp = context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
        } ?: return@runCatching null
        // 手機直拍的照片要依 EXIF 轉正
        val degrees = context.contentResolver.openInputStream(uri)?.use {
            when (android.media.ExifInterface(it).getAttributeInt(android.media.ExifInterface.TAG_ORIENTATION, 1)) {
                android.media.ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                android.media.ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                android.media.ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
        } ?: 0f
        if (degrees == 0f) bmp
        else Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, android.graphics.Matrix().apply { postRotate(degrees) }, true)
    }.getOrNull()
}
