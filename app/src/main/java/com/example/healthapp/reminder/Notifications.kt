package com.example.healthapp.reminder

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.healthapp.MainActivity
import com.example.healthapp.R
import com.example.healthapp.data.ScheduledSlot

object Notifications {
    private const val CH_MED = "med_reminder"
    private const val CH_FAMILY = "family_updates"
    private const val CH_CHEER = "cheers"
    private const val CH_APPT = "appointments"

    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(NotificationManager::class.java)
        val alarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val med = NotificationChannel(CH_MED, "吃藥提醒", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "時間到了提醒長輩吃藥"
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 800, 400, 800, 400, 800)
            lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
            setSound(
                alarmSound,
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build(),
            )
        }
        val family = NotificationChannel(CH_FAMILY, "長輩服藥狀況", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "長輩吃藥了、或超過時間還沒吃"
        }
        val cheer = NotificationChannel(CH_CHEER, "家人的鼓勵", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "家人傳來的貼圖與留言"
        }
        val appt = NotificationChannel(CH_APPT, "回診與領藥提醒", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "看醫生、領藥的前一天與當天提醒"
            enableVibration(true)
        }
        nm.createNotificationChannels(listOf(med, family, cheer, appt))
    }

    fun medNotificationId(time: String) = 1000 + time.replace(":", "").toInt()

    fun showMedReminder(context: Context, slot: ScheduledSlot, followUp: Boolean) {
        val title = if (followUp) "還沒吃 ${slot.time} 的藥喔" else "該吃藥了（${slot.time}）"
        val body = slot.details.joinToString("\n") { "・$it" }
        val takeIntent = Intent(context, TakeMedReceiver::class.java)
            .setAction(TakeMedReceiver.ACTION_TAKE)
            .putExtra(ReminderScheduler.EXTRA_TIME, slot.time)
        val takePi = PendingIntent.getBroadcast(
            context, medNotificationId(slot.time), takeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val n = NotificationCompat.Builder(context, CH_MED)
            .setSmallIcon(R.drawable.ic_stat_pill)
            .setContentTitle(title)
            .setContentText(slot.medNames.joinToString("、"))
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(openAppIntent(context))
            .addAction(0, "我吃好了 ✔", takePi)
            .setAutoCancel(true)
            .build()
        notify(context, medNotificationId(slot.time), n)
    }

    fun cancelMed(context: Context, time: String) {
        NotificationManagerCompat.from(context).cancel(medNotificationId(time))
    }

    fun showFamily(context: Context, id: Int, title: String, text: String) {
        val n = NotificationCompat.Builder(context, CH_FAMILY)
            .setSmallIcon(R.drawable.ic_stat_pill)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(openAppIntent(context))
            .setAutoCancel(true)
            .build()
        notify(context, id, n)
    }

    fun showCheer(context: Context, title: String, text: String) {
        val n = NotificationCompat.Builder(context, CH_CHEER)
            .setSmallIcon(R.drawable.ic_stat_pill)
            .setContentTitle(title)
            .setContentText(text)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(openAppIntent(context))
            .setAutoCancel(true)
            .build()
        notify(context, 3000, n)
    }

    fun showAppointment(context: Context, key: String, title: String, text: String) {
        val n = NotificationCompat.Builder(context, CH_APPT)
            .setSmallIcon(R.drawable.ic_stat_pill)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_EVENT)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(openAppIntent(context))
            .setAutoCancel(true)
            .build()
        notify(context, 4000 + (key.hashCode() and 0x3FF), n)
    }

    private fun openAppIntent(context: Context): PendingIntent = PendingIntent.getActivity(
        context, 0,
        Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private fun notify(context: Context, id: Int, n: android.app.Notification) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        NotificationManagerCompat.from(context).notify(id, n)
    }
}
