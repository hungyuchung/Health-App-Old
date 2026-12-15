package com.example.healthapp.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.healthapp.MainActivity
import com.example.healthapp.data.ApptAlarm
import com.example.healthapp.data.Appointment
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
    const val ACTION_APPT = "com.example.healthapp.action.APPOINTMENT"
    const val EXTRA_TIME = "time"
    const val EXTRA_TITLE = "title"
    const val EXTRA_TEXT = "text"
    const val EXTRA_KEY = "key"

    /** 回診前一天幾點提醒 */
    const val APPT_EVE_HOUR = 19
    /** 回診當天提前幾小時提醒 */
    const val APPT_BEFORE_HOURS = 2L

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

    /** 回診清單有變動時呼叫：前一天晚上 7 點、當天 2 小時前各提醒一次 */
    fun syncAppointments(context: Context, appts: List<Appointment>, now: LocalDateTime = LocalDateTime.now()) {
        val alarms = appts.flatMap { a ->
            val dt = a.dateTime() ?: return@flatMap emptyList()
            val where = listOf(a.title, a.location).filter { it.isNotBlank() }.joinToString("，")
            val bring = if (a.notes.isNotBlank()) "。記得：${a.notes}" else ""
            val eve = LocalDateTime.of(dt.toLocalDate().minusDays(1), LocalTime.of(APPT_EVE_HOUR, 0))
            val soon = dt.minusHours(APPT_BEFORE_HOURS)
            listOfNotNull(
                ApptAlarm("${a.id}_eve", millis(eve), "明天要去${a.typeLabel}", "${clock(a.time)}　$where$bring")
                    .takeIf { eve.isAfter(now) },
                ApptAlarm("${a.id}_soon", millis(soon), "等一下要去${a.typeLabel}（${a.time}）", "$where$bring")
                    .takeIf { soon.isAfter(now) },
            )
        }
        val store = LocalStore(context)
        cancelAppointmentAlarms(context)
        store.apptAlarms = alarms
        rescheduleAppointmentAlarms(context)
    }

    /** 依本地備份重新設定回診鬧鐘（開機後也會呼叫） */
    fun rescheduleAppointmentAlarms(context: Context) {
        val now = System.currentTimeMillis()
        LocalStore(context).apptAlarms.filter { it.triggerAt > now }.forEach { a ->
            val am = context.getSystemService(AlarmManager::class.java)
            val pi = apptPendingIntent(context, a)
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, a.triggerAt, pi)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, a.triggerAt, pi)
            }
        }
    }

    private fun cancelAppointmentAlarms(context: Context) {
        val am = context.getSystemService(AlarmManager::class.java)
        LocalStore(context).apptAlarms.forEach { am.cancel(apptPendingIntent(context, it)) }
    }

    private fun apptPendingIntent(context: Context, a: ApptAlarm): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).setAction(ACTION_APPT)
            .putExtra(EXTRA_KEY, a.key).putExtra(EXTRA_TITLE, a.title).putExtra(EXTRA_TEXT, a.text)
        return PendingIntent.getBroadcast(
            context, a.requestCode, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun millis(t: LocalDateTime) = t.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    private fun clock(time: String): String = runCatching {
        val (h, m) = time.split(":").map { it.toInt() }
        val period = when (h) { in 0..10 -> "早上"; in 11..12 -> "中午"; in 13..17 -> "下午"; else -> "晚上" }
        val h12 = if (h > 12) h - 12 else h
        if (m == 0) "$period $h12 點" else "$period $h12 點 $m 分"
    }.getOrDefault(time)

    fun cancelAll(context: Context, keepSchedule: Boolean = false) {
        val store = LocalStore(context)
        val am = context.getSystemService(AlarmManager::class.java)
        store.scheduledCodes.forEach { time ->
            am.cancel(pendingIntent(context, time, ACTION_REMIND))
            am.cancel(pendingIntent(context, time, ACTION_FOLLOW_UP))
        }
        store.scheduledCodes = emptySet()
        if (!keepSchedule) {
            store.schedule = emptyList()
            cancelAppointmentAlarms(context)
            store.apptAlarms = emptyList()
        }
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
