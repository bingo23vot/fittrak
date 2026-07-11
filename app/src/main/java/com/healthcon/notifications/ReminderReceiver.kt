package com.healthcon.notifications

import android.Manifest
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.core.content.getSystemService
import com.healthcon.MainActivity
import com.healthcon.R
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/**
 * Receives AlarmManager triggers and posts the appropriate notification (FR-7.x).
 * After firing, reschedules the next day's alarm.
 */
@AndroidEntryPoint
class ReminderReceiver : BroadcastReceiver() {

    @Inject lateinit var scheduler: ReminderScheduler

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ReminderScheduler.ACTION_FIRE) return
        val kindName = intent.getStringExtra(ReminderScheduler.EXTRA_KIND) ?: return
        val kind = runCatching { ReminderScheduler.Kind.valueOf(kindName) }.getOrNull() ?: return

        post(context, kind)

        // Re-arm for tomorrow.
        val time = when (kind) {
            ReminderScheduler.Kind.Morning -> java.time.LocalTime.of(7, 0)
            ReminderScheduler.Kind.Evening -> java.time.LocalTime.of(20, 0)
            ReminderScheduler.Kind.Deficiency -> java.time.LocalTime.of(21, 0)
        }
        scheduler.scheduleDaily(kind, time)
    }

    private fun post(context: Context, kind: ReminderScheduler.Kind) {
        if (ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) != PackageManager.PERMISSION_GRANTED && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU
        ) return

        val nm = context.getSystemService<NotificationManager>() ?: return

        val (channelId, title, text) = when (kind) {
            ReminderScheduler.Kind.Morning -> Triple(
                NotificationChannels.ID_MORNING,
                "Good morning",
                "Plan your meals and check your goals for today.",
            )

            ReminderScheduler.Kind.Evening -> Triple(
                NotificationChannels.ID_EVENING,
                "Time to log",
                "Update today's food and exercise before bed.",
            )

            ReminderScheduler.Kind.Deficiency -> Triple(
                NotificationChannels.ID_DEFICIENCY,
                "End-of-day report",
                "See which nutrients fell short today and suggested foods.",
            )
        }

        val contentIntent = PendingIntent.getActivity(
            context,
            kind.requestCode,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notif = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(text)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()

        nm.notify(kind.requestCode, notif)
    }
}
