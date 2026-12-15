package com.example.healthapp.reminder

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.healthapp.data.LocalStore
import com.example.healthapp.data.Repo
import com.example.healthapp.data.SlotStatus
import com.example.healthapp.data.Stickers
import com.example.healthapp.data.UserRole
import com.example.healthapp.data.buildSlots
import java.time.LocalDate
import java.util.concurrent.TimeUnit

/**
 * 每 15 分鐘在背景執行一次（不需要另外架伺服器）：
 *  - 長輩手機：同步家人改過的藥品並重設鬧鐘、通知新的鼓勵
 *  - 家人手機：長輩吃藥了就通知；超過時間沒吃也通知；長輩做了早安圖也通知
 */
class SyncWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val ctx = applicationContext
        val store = LocalStore(ctx)
        val elderId = store.elderId ?: return Result.success()
        return try {
            Repo.ensureSignedIn()
            when (store.role) {
                UserRole.ELDER -> elderWork(ctx, store, elderId)
                UserRole.FAMILY -> familyWork(ctx, store, elderId)
                null -> Unit
            }
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }

    private suspend fun elderWork(ctx: Context, store: LocalStore, elderId: String) {
        ReminderScheduler.sync(ctx, Repo.getMeds(elderId))
        ReminderScheduler.syncAppointments(ctx, Repo.getAppointments(elderId))
        val newest = Repo.getCheers(elderId).firstOrNull() ?: return
        if (newest.createdAt > store.lastCheerSeen) {
            store.lastCheerSeen = newest.createdAt
            val s = Stickers.find(newest.sticker)
            val text = listOf(s.emoji + " " + s.text, newest.message).filter { it.isNotBlank() }.joinToString("  ")
            Notifications.showCheer(ctx, "${newest.fromName.ifBlank { "家人" }} 傳給您", text)
        }
    }

    private suspend fun familyWork(ctx: Context, store: LocalStore, elderId: String) {
        val today = LocalDate.now().toString()
        val name = Repo.getProfile(elderId).displayName()
        // 長輩今天做了新的早安圖
        Repo.getLatestCard(elderId)?.takeIf { it.date == today }?.let { card ->
            val key = "card_${today}_${card.id}"
            if (!store.wasNotified(key)) {
                store.markNotified(key, today)
                Notifications.showFamily(ctx, 2999, "$name 傳來一張早安圖 ${card.sticker}", "「${card.greeting}」打開 App 看看，按個讚吧！")
            }
        }
        val slots = buildSlots(Repo.getMeds(elderId), Repo.getLogs(elderId, today))
        slots.forEach { slot ->
            val id = 2000 + slot.time.replace(":", "").toInt()
            when (slot.status) {
                SlotStatus.DONE -> {
                    val key = "done_${today}_${slot.time}"
                    if (!store.wasNotified(key)) {
                        store.markNotified(key, today)
                        Notifications.showFamily(ctx, id, "$name 已經吃藥了 ✔", "${slot.time} 的藥已服用")
                    }
                }
                SlotStatus.MISSED -> {
                    val key = "miss_${today}_${slot.time}"
                    if (!store.wasNotified(key)) {
                        store.markNotified(key, today)
                        Notifications.showFamily(
                            ctx, id, "$name 還沒吃 ${slot.time} 的藥",
                            "已經超過時間了，要不要打個電話關心一下？",
                        )
                    }
                }
                else -> Unit
            }
        }
    }

    companion object {
        private const val NAME = "health_sync"

        fun schedule(context: Context) {
            val req = PeriodicWorkRequestBuilder<SyncWorker>(15, TimeUnit.MINUTES)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(NAME, ExistingPeriodicWorkPolicy.KEEP, req)
        }

        fun cancel(context: Context) = WorkManager.getInstance(context).cancelUniqueWork(NAME)
    }
}
