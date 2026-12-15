package com.example.healthapp.data

import android.content.Context
import androidx.core.content.edit
import org.json.JSONArray
import org.json.JSONObject

/** 鬧鐘排程的本地備份（手機重開機時要靠它重新設定鬧鐘） */
data class ScheduledSlot(
    val time: String,
    val medIds: List<String>,
    val medNames: List<String>,
    val details: List<String>,
)

/** 回診提醒鬧鐘的本地備份 */
data class ApptAlarm(val key: String, val triggerAt: Long, val title: String, val text: String) {
    val requestCode: Int get() = 50_000 + (key.hashCode() and 0x7FFF)
}

/** 存在手機裡的小資料：身分、配對對象、鬧鐘排程、已通知過的事件 */
class LocalStore(context: Context) {
    private val p = context.applicationContext.getSharedPreferences("health_prefs", Context.MODE_PRIVATE)

    var role: UserRole?
        get() = p.getString("role", null)?.let { runCatching { UserRole.valueOf(it) }.getOrNull() }
        set(v) = p.edit { putString("role", v?.name) }

    var elderId: String?
        get() = p.getString("elderId", null)
        set(v) = p.edit { putString("elderId", v) }

    var myName: String
        get() = p.getString("myName", "") ?: ""
        set(v) = p.edit { putString("myName", v) }

    var elderPairingDone: Boolean
        get() = p.getBoolean("elderPairingDone", false)
        set(v) = p.edit { putBoolean("elderPairingDone", v) }

    var fontScale: Float
        get() = p.getFloat("fontScale", 1.0f)
        set(v) = p.edit { putFloat("fontScale", v) }

    /** 長輩端：最後一則已顯示／已通知的鼓勵時間 */
    var lastCheerSeen: Long
        get() = p.getLong("lastCheerSeen", 0L)
        set(v) = p.edit { putLong("lastCheerSeen", v) }

    var scheduledCodes: Set<String>
        get() = p.getStringSet("scheduledCodes", emptySet()) ?: emptySet()
        set(v) = p.edit { putStringSet("scheduledCodes", v) }

    var schedule: List<ScheduledSlot>
        get() {
            val raw = p.getString("schedule", null) ?: return emptyList()
            return runCatching {
                val arr = JSONArray(raw)
                (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    ScheduledSlot(
                        time = o.getString("time"),
                        medIds = o.getJSONArray("medIds").toStrings(),
                        medNames = o.getJSONArray("medNames").toStrings(),
                        details = o.getJSONArray("details").toStrings(),
                    )
                }
            }.getOrDefault(emptyList())
        }
        set(v) {
            val arr = JSONArray()
            v.forEach { s ->
                arr.put(JSONObject().apply {
                    put("time", s.time)
                    put("medIds", JSONArray(s.medIds))
                    put("medNames", JSONArray(s.medNames))
                    put("details", JSONArray(s.details))
                })
            }
            p.edit { putString("schedule", arr.toString()) }
        }

    var apptAlarms: List<ApptAlarm>
        get() {
            val raw = p.getString("apptAlarms", null) ?: return emptyList()
            return runCatching {
                val arr = JSONArray(raw)
                (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    ApptAlarm(o.getString("key"), o.getLong("at"), o.getString("title"), o.getString("text"))
                }
            }.getOrDefault(emptyList())
        }
        set(v) {
            val arr = JSONArray()
            v.forEach { a -> arr.put(JSONObject().put("key", a.key).put("at", a.triggerAt).put("title", a.title).put("text", a.text)) }
            p.edit { putString("apptAlarms", arr.toString()) }
        }

    /** 避免同一件事重複通知；只保留今天的紀錄 */
    fun wasNotified(key: String): Boolean = key in (p.getStringSet("notified", emptySet()) ?: emptySet())

    fun markNotified(key: String, today: String) {
        val kept = (p.getStringSet("notified", emptySet()) ?: emptySet()).filter { it.contains(today) }.toMutableSet()
        kept += key
        p.edit { putStringSet("notified", kept) }
    }

    fun clear() = p.edit { clear() }

    private fun JSONArray.toStrings(): List<String> = (0 until length()).map { getString(it) }
}
