package com.receiptguard

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.receiptguard.notifications.NotificationChannels
import com.receiptguard.notifications.ReminderWork
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

/**
 * Application entry point. ReceiptGuard is local-first: the app boots and works
 * with no account and no network access.
 */
@HiltAndroidApp
class ReceiptGuardApp : Application(), Configuration.Provider {

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    override fun onCreate() {
        super.onCreate()
        NotificationChannels.ensure(this)
        ReminderWork.schedulePeriodic(this)
    }
}
