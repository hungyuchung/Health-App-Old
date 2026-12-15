package com.example.healthapp.scan

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.chinese.ChineseTextRecognizerOptions
import kotlinx.coroutines.tasks.await
import java.io.File

/** ML Kit 中文文字辨識（模型內建在 App 裡，不需要網路） */
object DrugBagScanner {
    suspend fun recognize(context: Context, uri: Uri): String {
        val image = InputImage.fromFilePath(context, uri)
        val client = TextRecognition.getClient(ChineseTextRecognizerOptions.Builder().build())
        return try {
            client.process(image).await().text
        } finally {
            client.close()
        }
    }

    /** 給相機存照片用的暫存檔 */
    fun newPhotoUri(context: Context): Uri {
        val dir = File(context.cacheDir, "photos").apply { mkdirs() }
        dir.listFiles()?.forEach { it.delete() }
        val file = File.createTempFile("drugbag_", ".jpg", dir)
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }
}
