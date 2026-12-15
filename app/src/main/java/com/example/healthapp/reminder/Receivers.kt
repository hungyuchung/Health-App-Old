package com.example.healthapp.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.healthapp.data.LocalStore
import com.example.healthapp.data.Repo
import com.example.healthapp.data.UserRole
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.time.LocalDate

/** 鬧鐘響了：跳出吃藥通知，並設定明天同一時間與 15 分鐘後的再提醒 */
class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val store = LocalStore(context)
        if (store.role != UserRole.ELDER) return
        if (intent.action == ReminderScheduler.ACTION_APPT) {
            Notifications.showAppointment(
                context,
                intent.getStringExtra(ReminderScheduler.EXTRA_KEY).orEmpty(),
                intent.getStringExtra(ReminderScheduler.EXTRA_TITLE).orEmpty(),
                intent.getStringExtra(ReminderScheduler.EXTRA_TEXT).orEmpty(),
            )
            return
        }
        val time = intent.getStringExtra(ReminderScheduler.EXTRA_TIME) ?: return
        val slot = store.schedule.firstOrNull { it.time == time } ?: return
        val elderId = store.elderId ?: return

        when (intent.action) {
            ReminderScheduler.ACTION_REMIND -> {
                ReminderScheduler.scheduleNextDay(context, time)
                Notifications.showMedReminder(context, slot, followUp = false)
                ReminderScheduler.scheduleFollowUp(context, time)
            }
            ReminderScheduler.ACTION_FOLLOW_UP -> {
                val pending = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val taken = withTimeoutOrNull(7_000) {
                            Repo.takenMedIds(elderId, LocalDate.now().toString(), time)
                        } ?: emptySet()
                        if (!slot.medIds.all { it in taken }) {
                            Notifications.showMedReminder(context, slot, followUp = true)
                        }
                    } catch (_: Exception) {
                    } finally {
                        pending.finish()
                    }
                }
            }
        }
    }
}

/** 通知上的「我吃好了」按鈕：不用打開 App 就能打卡 */
class TakeMedReceiver : BroadcastReceiver() {
    companion object {
        const val ACTION_TAKE = "com.example.healthapp.action.TAKE"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val time = intent.getStringExtra(ReminderScheduler.EXTRA_TIME) ?: return
        val store = LocalStore(context)
        val elderId = store.elderId ?: return
        val schedule = store.schedule
        val slot = schedule.firstOrNull { it.time == time } ?: return
        Notifications.cancelMed(context, time)
        ReminderScheduler.cancelFollowUp(context, time)
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                withTimeoutOrNull(8_000) {
                    Repo.ensureSignedIn()
                    Repo.checkInSlot(
                        elderId = elderId,
                        date = LocalDate.now().toString(),
                        time = time,
                        meds = slot.medIds.zip(slot.medNames),
                        expectedDoses = schedule.sumOf { it.medIds.size },
                    )
                }
            } catch (_: Exception) {
            } finally {
                pending.finish()
            }
        }
    }
}

/** 手機重開機、App 更新或時間被調整後，重新設定鬧鐘 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (LocalStore(context).role == UserRole.ELDER) {
            ReminderScheduler.scheduleAll(context)
            ReminderScheduler.rescheduleAppointmentAlarms(context)
        }
    }
}
