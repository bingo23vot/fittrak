package com.healthcon.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.content.getSystemService
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Schedules daily reminders via AlarmManager (FR-7.x).
 *
 * AlarmManager is preferred over WorkManager here because the spec requires precise local times.
 * Each alarm fires `ReminderReceiver` with an EXTRA_KIND to identify which notification to post.
 */
@Singleton
class ReminderScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    fun scheduleAll() {
        scheduleDaily(Kind.Morning, LocalTime.of(7, 0))
        scheduleDaily(Kind.Evening, LocalTime.of(20, 0))
        scheduleDaily(Kind.Deficiency, LocalTime.of(21, 0))
    }

    fun cancelAll() {
        Kind.entries.forEach { kind ->
            val am = context.getSystemService<AlarmManager>() ?: return
            am.cancel(pendingIntentFor(kind))
        }
    }

    fun scheduleDaily(kind: Kind, time: LocalTime) {
        val am = context.getSystemService<AlarmManager>() ?: return
        val triggerAt = nextOccurrenceMillis(time)
        val pi = pendingIntentFor(kind)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (am.canScheduleExactAlarms()) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
                return
            }
        }
        // Fall back to inexact daily window if exact alarms are not granted.
        am.setRepeating(AlarmManager.RTC_WAKEUP, triggerAt, AlarmManager.INTERVAL_DAY, pi)
    }

    private fun nextOccurrenceMillis(time: LocalTime): Long {
        val zone = ZoneId.systemDefault()
        val now = java.time.ZonedDateTime.now(zone)
        var target = LocalDate.now(zone).atTime(time).atZone(zone)
        if (!target.isAfter(now)) target = target.plusDays(1)
        return target.toInstant().toEpochMilli()
    }

    private fun pendingIntentFor(kind: Kind): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ACTION_FIRE
            putExtra(EXTRA_KIND, kind.name)
        }
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        return PendingIntent.getBroadcast(context, kind.requestCode, intent, flags)
    }

    enum class Kind(val requestCode: Int) {
        Morning(1001), Evening(1002), Deficiency(1003),
    }

    companion object {
        const val ACTION_FIRE = "com.healthcon.action.REMINDER_FIRE"
        const val EXTRA_KIND = "kind"
    }
}
