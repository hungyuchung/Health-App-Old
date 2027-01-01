package com.example.healthapp.data

import com.google.android.gms.tasks.Task
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.QuerySnapshot
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.Source
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import java.time.LocalDate
import java.util.Date
import kotlin.random.Random

class PairingException(message: String) : Exception(message)

/**
 * 所有 Firebase 讀寫都集中在這裡。
 *
 * Firestore 結構：
 *  users/{uid}                         身分（ELDER / FAMILY）與連結的長輩
 *  pairing_codes/{6位數}                長輩產生的配對碼（30 分鐘有效）
 *  elders/{elderId}                    長輩資料（名字、連續天數）
 *  elders/{elderId}/members/{uid}      已連結的家人
 *  elders/{elderId}/medications/{id}   藥品
 *  elders/{elderId}/logs/{id}          服藥紀錄
 *  elders/{elderId}/cheers/{id}        家人的鼓勵
 *  elders/{elderId}/appointments/{id}  回診／領藥
 */
object Repo {
    private val auth get() = FirebaseAuth.getInstance()
    private val db get() = FirebaseFirestore.getInstance()

    val uid: String? get() = auth.currentUser?.uid

    private fun elder(elderId: String) = db.collection("elders").document(elderId)
    private fun meds(elderId: String) = elder(elderId).collection("medications")
    private fun logs(elderId: String) = elder(elderId).collection("logs")
    private fun cheers(elderId: String) = elder(elderId).collection("cheers")
    private fun members(elderId: String) = elder(elderId).collection("members")
    private fun appointments(elderId: String) = elder(elderId).collection("appointments")
    private fun cards(elderId: String) = elder(elderId).collection("cards")

    // ---------- 登入與配對 ----------

    /** 匿名登入：長輩不需要任何帳號密碼 */
    suspend fun ensureSignedIn(): String {
        auth.currentUser?.let { return it.uid }
        return auth.signInAnonymously().await().user?.uid ?: error("登入失敗")
    }

    suspend fun setupElder(): String {
        val uid = ensureSignedIn()
        withTimeout(15_000) {
            elder(uid).set(mapOf("createdAt" to System.currentTimeMillis()), SetOptions.merge()).await()
            db.collection("users").document(uid)
                .set(mapOf("role" to UserRole.ELDER.name, "elderId" to uid), SetOptions.merge()).await()
        }
        return uid
    }

    /** 長輩端產生 6 位數配對碼；若剛好跟別人重複（寫入被拒）就換一組 */
    suspend fun createPairingCode(elderId: String): String {
        repeat(6) {
            val code = Random.nextInt(100_000, 1_000_000).toString()
            val data = mapOf(
                "elderId" to elderId,
                "expiresAt" to Timestamp(Date(System.currentTimeMillis() + 30 * 60 * 1000L)),
            )
            try {
                withTimeout(15_000) { db.collection("pairing_codes").document(code).set(data).await() }
                return code
            } catch (e: FirebaseFirestoreException) {
                if (e.code != FirebaseFirestoreException.Code.PERMISSION_DENIED) throw e
            }
        }
        error("無法產生配對碼，請再試一次")
    }

    /** 家人端輸入配對碼，加入長輩的家人名單，回傳長輩 ID */
    suspend fun joinWithCode(code: String, myName: String, elderName: String): String {
        val uid = ensureSignedIn()
        return withTimeout(20_000) {
            val doc = db.collection("pairing_codes").document(code).get(Source.SERVER).await()
            if (!doc.exists()) throw PairingException("找不到這組號碼，請再確認一次")
            val elderId = doc.getString("elderId") ?: throw PairingException("配對碼資料有誤")
            val expiresAt = doc.getTimestamp("expiresAt")
            if (expiresAt == null || expiresAt.toDate().before(Date())) {
                throw PairingException("這組號碼已過期，請在長輩手機按「換一組號碼」")
            }
            members(elderId).document(uid).set(
                mapOf("code" to code, "name" to myName, "joinedAt" to System.currentTimeMillis())
            ).await()
            if (elderName.isNotBlank()) {
                elder(elderId).set(mapOf("name" to elderName), SetOptions.merge()).await()
            }
            db.collection("users").document(uid).set(
                mapOf("role" to UserRole.FAMILY.name, "elderId" to elderId, "name" to myName),
                SetOptions.merge(),
            ).await()
            elderId
        }
    }

    // ---------- 即時資料流 ----------

    fun membersFlow(elderId: String): Flow<List<Member>> = members(elderId).asFlow { snap ->
        snap.documents.map { Member(it.id, it.getString("name").orEmpty(), it.getLong("joinedAt") ?: 0L) }
    }

    fun profileFlow(elderId: String): Flow<ElderProfile> = elder(elderId).asFlow(::toProfile)

    fun medsFlow(elderId: String): Flow<List<Medication>> =
        meds(elderId).orderBy("createdAt").asFlow { snap -> snap.documents.map(::toMedication) }

    fun logsFlow(elderId: String, date: String): Flow<List<DoseLog>> =
        logs(elderId).whereEqualTo("date", date).asFlow { snap -> snap.documents.map(::toLog) }

    fun cheersFlow(elderId: String): Flow<List<Cheer>> =
        cheers(elderId).orderBy("createdAt", Query.Direction.DESCENDING).limit(10)
            .asFlow { snap -> snap.documents.map(::toCheer) }

    fun appointmentsFlow(elderId: String): Flow<List<Appointment>> =
        appointments(elderId).asFlow { snap -> snap.documents.map(::toAppointment).sortedBy { it.date + it.time } }

    // ---------- 一次性讀取（背景工作用） ----------

    suspend fun getAppointments(elderId: String): List<Appointment> =
        appointments(elderId).getBest()?.documents?.map(::toAppointment)?.sortedBy { it.date + it.time } ?: emptyList()

    suspend fun getProfile(elderId: String): ElderProfile = elder(elderId).getBest()?.let(::toProfile) ?: ElderProfile()
    suspend fun getMeds(elderId: String): List<Medication> =
        meds(elderId).orderBy("createdAt").getBest()?.documents?.map(::toMedication) ?: emptyList()
    suspend fun getLogs(elderId: String, date: String): List<DoseLog> =
        logs(elderId).whereEqualTo("date", date).getBest()?.documents?.map(::toLog) ?: emptyList()
    suspend fun getCheers(elderId: String): List<Cheer> =
        cheers(elderId).orderBy("createdAt", Query.Direction.DESCENDING).limit(10)
            .getBest()?.documents?.map(::toCheer) ?: emptyList()

    // ---------- 寫入 ----------

    suspend fun saveMedication(elderId: String, med: Medication) {
        val ref = if (med.id.isBlank()) meds(elderId).document() else meds(elderId).document(med.id)
        ref.set(
            mapOf(
                "name" to med.name.trim(),
                "dosage" to med.dosage.trim(),
                "note" to med.note.trim(),
                "times" to med.times.distinct().sorted(),
                "active" to med.active,
                "createdAt" to (if (med.createdAt > 0) med.createdAt else System.currentTimeMillis()),
                "aiSummary" to med.aiSummary.trim(),
            )
        ).awaitQuick()
    }

    suspend fun deleteMedication(elderId: String, medId: String) {
        meds(elderId).document(medId).delete().awaitQuick()
    }

    suspend fun setElderName(elderId: String, name: String) {
        elder(elderId).set(mapOf("name" to name.trim()), SetOptions.merge()).awaitQuick()
    }

    /** 長輩畫面設定：字體大小、要不要顯示「看醫生」「健康知識」分頁 */
    suspend fun setElderDisplay(
        elderId: String,
        fontScale: Float? = null,
        showAppointments: Boolean? = null,
        showHealth: Boolean? = null,
        showHelpLines: Boolean? = null,
    ) {
        val data = buildMap<String, Any> {
            showHelpLines?.let { put("showHelpLines", it) }
            fontScale?.let { put("fontScale", it.toDouble()) }
            showAppointments?.let { put("showAppointments", it) }
            showHealth?.let { put("showHealth", it) }
        }
        if (data.isNotEmpty()) elder(elderId).set(data, SetOptions.merge()).awaitQuick()
    }

    suspend fun saveAppointment(elderId: String, a: Appointment) {
        val ref = if (a.id.isBlank()) appointments(elderId).document() else appointments(elderId).document(a.id)
        ref.set(
            mapOf(
                "type" to a.type, "title" to a.title.trim(), "doctor" to a.doctor.trim(),
                "location" to a.location.trim(), "date" to a.date, "time" to a.time, "notes" to a.notes.trim(),
            )
        ).awaitQuick()
    }

    suspend fun deleteAppointment(elderId: String, id: String) {
        appointments(elderId).document(id).delete().awaitQuick()
    }

    /** 長輩按「我吃好了」：把這個時段的每一種藥都記成已服用，並更新連續天數 */
    suspend fun checkInSlot(
        elderId: String,
        date: String,
        time: String,
        meds: List<Pair<String, String>>,
        expectedDoses: Int,
    ): Int {
        val already = getLogs(elderId, date).filter { it.time == time }.map { it.medId }.toSet()
        val fresh = meds.filter { it.first !in already }
        val batch = db.batch()
        val now = System.currentTimeMillis()
        meds.forEach { (id, name) ->
            batch.set(
                logs(elderId).document(DoseLog.docId(date, time, id)),
                mapOf(
                    "date" to date, "time" to time, "medId" to id, "medName" to name,
                    "status" to DoseLog.STATUS_TAKEN, "takenAt" to now,
                ),
            )
        }
        batch.commit().awaitQuick()
        // 按時（前後 30 分鐘內）才給花；晚了不給但也不扣
        var earned = if (fresh.isNotEmpty() && isOnTime(date, time)) FlowerRules.ON_TIME else 0
        earned += updateStreak(elderId, date, expectedDoses)
        if (earned > 0) elder(elderId).set(mapOf("flowers" to FieldValue.increment(earned.toLong())), SetOptions.merge()).awaitQuick()
        return earned
    }

    private fun isOnTime(date: String, time: String): Boolean = runCatching {
        val due = java.time.LocalDateTime.of(LocalDate.parse(date), java.time.LocalTime.parse(time))
        kotlin.math.abs(java.time.Duration.between(due, java.time.LocalDateTime.now()).toMinutes()) <= FlowerRules.ON_TIME_WINDOW_MIN
    }.getOrDefault(false)

    suspend fun takenMedIds(elderId: String, date: String, time: String): Set<String> =
        getLogs(elderId, date).filter { it.time == time && it.status == DoseLog.STATUS_TAKEN }.map { it.medId }.toSet()

    /** 一天全部吃完 → 連續天數 +1；回傳這次額外得到的花 */
    private suspend fun updateStreak(elderId: String, date: String, expectedDoses: Int): Int {
        if (expectedDoses <= 0) return 0
        val taken = getLogs(elderId, date).count { it.status == DoseLog.STATUS_TAKEN }
        if (taken < expectedDoses) return 0
        val profile = getProfile(elderId)
        if (profile.lastFullDay == date) return 0
        val yesterday = LocalDate.parse(date).minusDays(1).toString()
        val streak = if (profile.lastFullDay == yesterday) profile.streakDays + 1 else 1
        elder(elderId).set(mapOf("streakDays" to streak, "lastFullDay" to date), SetOptions.merge()).awaitQuick()
        return FlowerRules.FULL_DAY + if (streak % 7 == 0) FlowerRules.STREAK_7 else 0
    }

    // ---------- 早安圖 ----------

    fun cardsFlow(elderId: String): Flow<List<MorningCard>> =
        cards(elderId).orderBy("createdAt", Query.Direction.DESCENDING).limit(20).asFlow { it.documents.map(::toCard) }

    suspend fun getLatestCard(elderId: String): MorningCard? =
        cards(elderId).orderBy("createdAt", Query.Direction.DESCENDING).limit(1).getBest()?.documents?.firstOrNull()?.let(::toCard)

    /** 存一張早安圖；cost = 這張要用掉的花（今天第一張免費） */
    suspend fun saveCard(elderId: String, card: MorningCard, cost: Int) {
        val batch = db.batch()
        val doc = if (card.id.isBlank()) cards(elderId).document() else cards(elderId).document(card.id)
        batch.set(doc, mapOf(
            "background" to card.background, "greeting" to card.greeting, "sticker" to card.sticker,
            "date" to card.date, "createdAt" to System.currentTimeMillis(), "liked" to false,
            "font" to card.font, "color" to card.color, "size" to card.size, "position" to card.position,
        ))
        val update = mutableMapOf<String, Any>("cardsMade" to FieldValue.increment(1))
        if (cost > 0) update["flowers"] = FieldValue.increment(-cost.toLong()) else update["lastFreeCardDate"] = card.date
        batch.set(elder(elderId), update, SetOptions.merge())
        batch.commit().awaitQuick()
    }

    suspend fun unlockBackground(elderId: String, bg: CardBackground) {
        elder(elderId).set(mapOf(
            "unlockedBgs" to FieldValue.arrayUnion(bg.key),
            "flowers" to FieldValue.increment(-bg.price.toLong()),
        ), SetOptions.merge()).awaitQuick()
    }

    /** 看完獎勵廣告：+1 朵花，並記錄今天看了幾次（用交易避免連按重複計算、超過上限） */
    suspend fun rewardAdFlower(elderId: String, today: String): Boolean {
        val ref = elder(elderId)
        return db.runTransaction { tx ->
            val d = tx.get(ref)
            val count = if (d.getString("adRewardDate") == today) (d.getLong("adRewardCount") ?: 0L).toInt() else 0
            if (count >= FlowerRules.AD_DAILY_MAX) return@runTransaction false
            tx.set(ref, mapOf(
                "flowers" to FieldValue.increment(FlowerRules.AD_REWARD.toLong()),
                "adRewardDate" to today,
                "adRewardCount" to count + 1,
            ), SetOptions.merge())
            true
        }.await()
    }

    /** 家人按讚：標記這張圖，並送一則鼓勵給長輩（長輩會看到並聽到） */
    suspend fun likeCard(elderId: String, cardId: String, fromName: String) {
        cards(elderId).document(cardId).update("liked", true).awaitQuick()
        sendCheer(elderId, fromName, "LIKE", "好喜歡您的早安圖！")
    }

    suspend fun sendCheer(elderId: String, fromName: String, sticker: String, message: String) {
        cheers(elderId).document().set(
            mapOf(
                "fromName" to fromName, "sticker" to sticker, "message" to message.trim(),
                "createdAt" to System.currentTimeMillis(), "fromUid" to (uid ?: ""),
            )
        ).awaitQuick()
    }

    // ---------- 轉換 ----------

    private fun toProfile(d: DocumentSnapshot) = ElderProfile(
        name = d.getString("name").orEmpty(),
        streakDays = (d.getLong("streakDays") ?: 0L).toInt(),
        lastFullDay = d.getString("lastFullDay").orEmpty(),
        fontScale = (d.getDouble("fontScale") ?: 1.0).toFloat(),
        showAppointments = d.getBoolean("showAppointments") ?: true,
        showHealth = d.getBoolean("showHealth") ?: true,
        showHelpLines = d.getBoolean("showHelpLines") ?: true,
        flowers = (d.getLong("flowers") ?: 0L).toInt().coerceAtLeast(0),
        unlockedBgs = (d.get("unlockedBgs") as? List<*>)?.filterIsInstance<String>().orEmpty(),
        lastFreeCardDate = d.getString("lastFreeCardDate").orEmpty(),
        cardsMade = (d.getLong("cardsMade") ?: 0L).toInt(),
        adRewardDate = d.getString("adRewardDate").orEmpty(),
        adRewardCount = (d.getLong("adRewardCount") ?: 0L).toInt(),
    )

    private fun toCard(d: DocumentSnapshot) = MorningCard(
        id = d.id,
        background = d.getString("background").orEmpty(),
        greeting = d.getString("greeting").orEmpty(),
        sticker = d.getString("sticker").orEmpty(),
        date = d.getString("date").orEmpty(),
        createdAt = d.getLong("createdAt") ?: 0L,
        liked = d.getBoolean("liked") ?: false,
        font = d.getString("font") ?: CardStyle.FONT_HUNINN,
        color = d.getString("color") ?: "auto",
        size = d.getString("size") ?: "M",
        position = d.getString("position") ?: "top",
    )

    private fun toAppointment(d: DocumentSnapshot) = Appointment(
        id = d.id,
        type = d.getString("type") ?: Appointment.TYPE_HOSPITAL,
        title = d.getString("title").orEmpty(),
        doctor = d.getString("doctor").orEmpty(),
        location = d.getString("location").orEmpty(),
        date = d.getString("date").orEmpty(),
        time = d.getString("time").orEmpty(),
        notes = d.getString("notes").orEmpty(),
    )

    private fun toMedication(d: DocumentSnapshot) = Medication(
        id = d.id,
        name = d.getString("name").orEmpty(),
        dosage = d.getString("dosage").orEmpty(),
        note = d.getString("note").orEmpty(),
        times = (d.get("times") as? List<*>)?.filterIsInstance<String>() ?: emptyList(),
        active = d.getBoolean("active") ?: true,
        createdAt = d.getLong("createdAt") ?: 0L,
        aiSummary = d.getString("aiSummary").orEmpty(),
    )

    private fun toLog(d: DocumentSnapshot) = DoseLog(
        date = d.getString("date").orEmpty(),
        time = d.getString("time").orEmpty(),
        medId = d.getString("medId").orEmpty(),
        medName = d.getString("medName").orEmpty(),
        status = d.getString("status") ?: DoseLog.STATUS_TAKEN,
        takenAt = d.getLong("takenAt") ?: 0L,
    )

    private fun toCheer(d: DocumentSnapshot) = Cheer(
        id = d.id,
        fromName = d.getString("fromName").orEmpty(),
        sticker = d.getString("sticker").orEmpty(),
        message = d.getString("message").orEmpty(),
        createdAt = d.getLong("createdAt") ?: 0L,
    )

    // ---------- 小工具 ----------

    /**
     * 寫入時不無限等待伺服器確認：沒網路時 Firestore 會先存在手機、恢復連線後自動上傳，
     * 畫面也會立刻從本地快取更新，所以等幾秒就繼續。
     */
    private suspend fun <T> Task<T>.awaitQuick(ms: Long = 4_000) {
        withTimeoutOrNull(ms) { await() }
    }

    private suspend fun DocumentReference.getBest(): DocumentSnapshot? =
        withTimeoutOrNull(6_000) { runCatching { get().await() }.getOrNull() }
            ?: runCatching { get(Source.CACHE).await() }.getOrNull()

    private suspend fun Query.getBest(): QuerySnapshot? =
        withTimeoutOrNull(6_000) { runCatching { get().await() }.getOrNull() }
            ?: runCatching { get(Source.CACHE).await() }.getOrNull()

    private fun <T> Query.asFlow(map: (QuerySnapshot) -> T): Flow<T> = callbackFlow {
        val reg = addSnapshotListener { snap, _ -> if (snap != null) trySend(map(snap)) }
        awaitClose { reg.remove() }
    }

    private fun <T> DocumentReference.asFlow(map: (DocumentSnapshot) -> T): Flow<T> = callbackFlow {
        val reg = addSnapshotListener { snap, _ -> if (snap != null) trySend(map(snap)) }
        awaitClose { reg.remove() }
    }
}
