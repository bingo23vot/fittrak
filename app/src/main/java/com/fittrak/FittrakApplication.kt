package com.fittrak

import android.app.Application
import com.fittrak.data.seed.SeedLoader
import com.fittrak.notifications.NotificationChannels
import com.fittrak.notifications.ReminderScheduler
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class FittrakApplication : Application() {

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
