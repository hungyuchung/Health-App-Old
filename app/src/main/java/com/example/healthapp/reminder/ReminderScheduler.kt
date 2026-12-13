package com.example.healthapp.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.healthapp.MainActivity
import com.example.healthapp.data.LocalStore
import com.example.healthapp.data.Medication
import com.example.healthapp.data.ScheduledSlot
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

/** 在長輩手機上用 AlarmManager 設定每天的吃藥鬧鐘 */
object ReminderScheduler {
    const val ACTION_REMIND = "com.example.healthapp.action.REMIND"
    const val ACTION_FOLLOW_UP = "com.example.healthapp.action.FOLLOW_UP"
    const val EXTRA_TIME = "time"

    /** 時間到了沒按「我吃好了」，幾分鐘後再提醒一次 */
    const val FOLLOW_UP_MIN = 15L

    /** 藥品清單有變動時呼叫：更新本地排程並重設鬧鐘 */
    fun sync(context: Context, meds: List<Medication>) {
        val active = meds.filter { it.active }
        val slots = active.flatMap { it.times }.distinct().sorted().map { time ->
            val ms = active.filter { time in it.times }
            ScheduledSlot(time, ms.map { it.id }, ms.map { it.name }, ms.map { it.describe() })
        }
        LocalStore(context).schedule = slots
        scheduleAll(context)
    }

    /** 依本地排程重設所有鬧鐘（開機、更新 App、改時間後也會呼叫） */
    fun scheduleAll(context: Context) {
        val store = LocalStore(context)
        cancelAll(context, keepSchedule = true)
        val slots = store.schedule
        slots.forEach { schedule(context, it.time, nextTrigger(it.time), ACTION_REMIND) }
        store.scheduledCodes = slots.map { it.time }.toSet()
    }

    fun cancelAll(context: Context, keepSchedule: Boolean = false) {
        val store = LocalStore(context)
        val am = context.getSystemService(AlarmManager::class.java)
        store.scheduledCodes.forEach { time ->
            am.cancel(pendingIntent(context, time, ACTION_REMIND))
            am.cancel(pendingIntent(context, time, ACTION_FOLLOW_UP))
        }
        store.scheduledCodes = emptySet()
        if (!keepSchedule) store.schedule = emptyList()
    }

    fun scheduleNextDay(context: Context, time: String) =
        schedule(context, time, nextTrigger(time), ACTION_REMIND)

    fun scheduleFollowUp(context: Context, time: String) =
        schedule(context, time, System.currentTimeMillis() + FOLLOW_UP_MIN * 60_000, ACTION_FOLLOW_UP)

    fun cancelFollowUp(context: Context, time: String) {
        context.getSystemService(AlarmManager::class.java).cancel(pendingIntent(context, time, ACTION_FOLLOW_UP))
    }

    /** 下一次響鈴時間：今天的時間還沒到就今天，否則明天 */
    fun nextTrigger(time: String, now: LocalDateTime = LocalDateTime.now()): Long {
        val t = LocalTime.parse(time)
        var target = LocalDateTime.of(LocalDate.now(), t)
        if (!target.isAfter(now.plusSeconds(30))) target = target.plusDays(1)
        return target.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    }

    private fun schedule(context: Context, time: String, triggerAt: Long, action: String) {
        val am = context.getSystemService(AlarmManager::class.java)
        val pi = pendingIntent(context, time, action)
        val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()
        when {
            canExact && action == ACTION_REMIND -> {
                // setAlarmClock 最準時，也不會被省電模式延後
                val show = PendingIntent.getActivity(
                    context, 0, Intent(context, MainActivity::class.java),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
                am.setAlarmClock(AlarmManager.AlarmClockInfo(triggerAt, show), pi)
            }
            canExact -> am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
            else -> am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
        }
    }

    private fun pendingIntent(context: Context, time: String, action: String): PendingIntent {
        val code = time.replace(":", "").toInt() + if (action == ACTION_FOLLOW_UP) 10_000 else 0
        val intent = Intent(context, AlarmReceiver::class.java).setAction(action).putExtra(EXTRA_TIME, time)
        return PendingIntent.getBroadcast(
            context, code, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
