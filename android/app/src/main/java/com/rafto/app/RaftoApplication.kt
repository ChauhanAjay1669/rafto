package com.rafto.app

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import dagger.hilt.android.HiltAndroidApp
import org.osmdroid.config.Configuration as OsmConfiguration
import javax.inject.Inject

@HiltAndroidApp
class RaftoApplication : Application(), Configuration.Provider {

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    override fun onCreate() {
        super.onCreate()
        OsmConfiguration.getInstance().userAgentValue = packageName
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)
            val reminders = NotificationChannel(
                CHANNEL_REMINDERS,
                "Rafto Business Reminders",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "EMI due dates, document expiry, vehicle service, and trip reminders"
            }
            val gps = NotificationChannel(
                CHANNEL_GPS,
                "Rafto Trip GPS Tracking",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Visible indicator while an authorized trip GPS tracking is active"
            }
            manager.createNotificationChannel(reminders)
            manager.createNotificationChannel(gps)
        }
    }

    companion object {
        const val CHANNEL_REMINDERS = "rafto_reminders"
        const val CHANNEL_GPS = "rafto_gps"
    }
}
