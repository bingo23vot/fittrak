package com.healthcon

import android.app.Application
import com.healthcon.data.seed.SeedLoader
import com.healthcon.notifications.NotificationChannels
import com.healthcon.notifications.ReminderScheduler
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class HealthconApplication : Application() {

    @Inject lateinit var seedLoader: SeedLoader
    @Inject lateinit var reminderScheduler: ReminderScheduler

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        NotificationChannels.ensureCreated(this)
        // Idempotent — SeedLoader short-circuits when the bundled version is already installed.
        appScope.launch { seedLoader.loadIfNeeded() }
        reminderScheduler.scheduleAll()
    }
}
