package com.iankaranja.loop

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.iankaranja.loop.reminder.MissedDoseWorker
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class LoopApplication : Application(), Configuration.Provider {

    @Inject lateinit var workerFactory: HiltWorkerFactory

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createChannels(this)
        MissedDoseWorker.schedule(this)
    }

    // WorkManager auto-detects Configuration.Provider on the Application
    // class and uses this instead of its own default config -- no manifest
    // change needed, unlike some other WorkManager customizations.
    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()
}
