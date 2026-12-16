package com.example.healthapp.scan

import com.example.healthapp.data.Medication
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

class AiException(message: String) : Exception(message)

/**
 * Gemini 小幫手（透過 Firebase AI Logic 呼叫，App 裡不需要放 API 金鑰）。
 * 需先在 Firebase Console 啟用「AI Logic」並選擇 Gemini Developer API（免費方案即可）。
 */
object AiHelper {
    /** 把錯誤翻成看得懂的說明，並附上原始訊息（方便回報） */
    fun explain(e: Throwable): String {
        val raw = "${e::class.simpleName}: ${e.message.orEmpty()} ${e.cause?.message.orEmpty()}".trim()
        val m = raw.lowercase()
        val hint = when {
            "timeout" in m || "timed out" in m -> "AI 回應太慢（逾時），請再試一次"
            "app check" in m || "appcheck" in m || "attestation" in m -> "App Check 驗證沒通過：請把「設定」裡的 AI 偵錯權杖貼到 Firebase Console → App Check → 管理偵錯權杖（README 有步驟）"
            "quota" in m || "429" in m || "resource_exhausted" in m || "rate limit" in m -> "AI 免費額度暫時用完了，請過幾分鐘再試"
            "api key" in m || "api_key" in m -> "Firebase 設定檔的 API 金鑰無法使用 Gemini，請確認 AI Logic 已啟用 Gemini Developer API"
            "has not been used" in m || "service_disabled" in m || "disabled" in m || "permission_denied" in m || "403" in m ->
                "Firebase 專案還沒啟用 AI Logic 需要的 API（請到 Console → AI Logic 重新按「開始使用」）"
            "no longer available" in m || "not found" in m || "404" in m -> "AI 模型名稱已停用，需要更新 AiHelper.MODEL"
            "unable to resolve host" in m || "network" in m || "connect" in m -> "連不上網路，請確認網路後再試"
            else -> "AI 暫時無法使用"
        }
        return "$hint\n（錯誤訊息：$raw）"
    }

    /** 若 Google 更新模型名稱導致錯誤，改這裡即可 */
    const val MODEL = "gemini-3.5-flash-lite"

    private val textModel by lazy {
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(MODEL)
    }
    private val jsonModel by lazy {
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            MODEL,
            generationConfig = generationConfig { responseMimeType = "application/json" },
        )
    }

    /** 把藥袋 OCR 文字整理成欄位；失敗時回傳 null（改用規則式解析） */
    suspend fun extractFromDrugBag(ocrText: String): MedDraft? = runCatching {
        val prompt = """
            以下是台灣藥袋經過文字辨識（OCR）的內容，可能有錯字、英文、或多餘的符號（例如 |、L、條碼數字）。
            請找出「一種」主要藥品的資訊，只輸出 JSON：
            {"name":"藥名","dosage":"每次份量","note":"服用叮嚀","timesPerDay":每天幾次的整數,"bedtime":是否睡前吃的布林值}
            規則：
            - name：去掉 OCR 雜訊與無關符號；有中文商品名就用「中文名（英文名 劑量）」，例如「普拿疼（Panadol 500mg）」，只有英文就保留英文。
            - dosage：用繁體中文，例如「1 顆」「半顆」「10 毫升」。
            - note：一律翻成簡短的繁體中文，例如 Before Bed → 睡前吃、After meals → 飯後吃、Before meals → 飯前吃。
            - 找不到的欄位用空字串或 0，不要猜測劑量或次數。
            ---
            $ocrText
        """.trimIndent()
        val raw = withTimeout(20_000) { jsonModel.generateContent(prompt).text }.orEmpty()
        val o = JSONObject(raw.substringAfter("{", "").let { "{$it" }.substringBeforeLast("}") + "}")
        MedDraft(
            name = o.optString("name").trim(),
            dosage = o.optString("dosage").trim(),
            note = o.optString("note").trim(),
            times = DrugBagParser.timesFor(o.optInt("timesPerDay", 0), o.optBoolean("bedtime", false)),
        ).takeIf { it.name.isNotBlank() }
    }.onFailure { android.util.Log.w("AiHelper", "藥袋 AI 整理失敗：" + explain(it)) }.getOrNull()

    /** 產生給長輩看的白話說明（家人確認後才會存檔） */
    suspend fun plainSummary(med: Medication): String {
        val prompt = """
            你是親切的台灣藥師，要向長輩說明一個藥。
            藥名可能是英文商品名，或夾雜拍照辨識的雜訊（例如「Panadol Capsules | L」），請先辨認出是哪一種常見藥品
            （例如 Panadol 是普拿疼，主成分乙醯胺酚，用來止痛退燒）。
            請用長輩聽得懂的口語繁體中文，在 60 個字以內說明：
            1. 這個藥大概是做什麼用的　2. 一個最重要的注意事項。
            只有在完全認不出是什麼藥時，才回答「這個藥的用途請問醫師或藥師喔」。
            不要做診斷，也不要建議改變劑量。不要使用條列符號、英文或表情符號。只輸出說明本身。
            藥名：${med.name}；每次：${med.dosage}；叮嚀：${med.note}
        """.trimIndent()
        return try {
            withTimeout(30_000) { textModel.generateContent(prompt).text }?.trim()?.takeIf { it.isNotBlank() }
                ?: throw AiException("AI 沒有回應，請再試一次")
        } catch (e: AiException) {
            throw e
        } catch (e: Exception) {
            throw AiException(explain(e))
        }
    }
}
