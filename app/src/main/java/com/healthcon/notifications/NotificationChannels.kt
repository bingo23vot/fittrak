package com.healthcon.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import androidx.core.content.getSystemService

/**
 * Notification channels (Android 8+). Created once at app launch; idempotent.
 */
object NotificationChannels {
    const val ID_MORNING = "reminder_morning"
    const val ID_EVENING = "reminder_evening"
    const val ID_DEFICIENCY = "reminder_deficiency"
    const val ID_MEAL = "reminder_meal"

    fun ensureCreated(context: Context) {
        val nm = context.getSystemService<NotificationManager>() ?: return
        val channels = listOf(
            NotificationChannel(ID_MORNING, "Morning summary", NotificationManager.IMPORTANCE_DEFAULT),
            NotificationChannel(ID_EVENING, "Evening reminder", NotificationManager.IMPORTANCE_DEFAULT),
            NotificationChannel(ID_DEFICIENCY, "Deficiency report", NotificationManager.IMPORTANCE_DEFAULT),
            NotificationChannel(ID_MEAL, "Meal reminders", NotificationManager.IMPORTANCE_LOW),
        )
        nm.createNotificationChannels(channels)
    }
}
