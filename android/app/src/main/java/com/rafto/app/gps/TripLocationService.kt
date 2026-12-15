package com.rafto.app.gps

import android.Manifest
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.IBinder
import android.os.Looper
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import com.google.android.gms.location.*
import com.rafto.app.RaftoApplication
import com.rafto.app.data.local.entity.GpsPointEntity
import com.rafto.app.data.preferences.SecureSessionManager
import com.rafto.app.data.remote.GpsPointDto
import com.rafto.app.data.remote.SupabaseClient
import com.rafto.app.data.repository.RaftoRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Modular foreground location service for active trips.
 * Displays a persistent visible notification and stops immediately on STOP action or trip completion.
 */
@AndroidEntryPoint
class TripLocationService : Service() {

    @Inject lateinit var repository: RaftoRepository
    @Inject lateinit var sessionManager: SecureSessionManager
    @Inject lateinit var supabaseClient: SupabaseClient

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var fusedClient: FusedLocationProviderClient
    private var tripId: String = ""
    private var vehicleId: String = ""

    private val locationCallback = object : LocationCallback() {
        override fun onLocationResult(result: LocationResult) {
            val loc = result.lastLocation ?: return
            if (tripId.isBlank()) return
            serviceScope.launch {
                repository.saveGpsPoint(
                    GpsPointEntity(
                        tripId = tripId,
                        vehicleId = vehicleId,
                        latitude = loc.latitude,
                        longitude = loc.longitude,
                        speedMps = loc.speed,
                        recordedAt = System.currentTimeMillis()
                    )
                )
                val sess = sessionManager.session.value
                if (sess.accessToken.isNotBlank()) {
                    supabaseClient.pushGpsPoint(
                        sess.accessToken,
                        GpsPointDto(
                            organization_id = sess.organizationId,
                            trip_id = tripId,
                            vehicle_id = vehicleId,
                            driver_id = sess.assignedDriverId,
                            latitude = loc.latitude,
                            longitude = loc.longitude,
                            speed_mps = loc.speed
                        )
                    )
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        fusedClient = LocationServices.getFusedLocationProviderClient(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }

        tripId = intent?.getStringExtra(EXTRA_TRIP_ID).orEmpty()
        vehicleId = intent?.getStringExtra(EXTRA_VEHICLE_ID).orEmpty()

        val stopIntent = Intent(this, TripLocationService::class.java).apply { action = ACTION_STOP }
        val stopPending = PendingIntent.getService(
            this, 0, stopIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, RaftoApplication.CHANNEL_GPS)
            .setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .setContentTitle("Rafto: Trip GPS Tracking Active")
            .setContentText("Recording route for trip $tripId")
            .setOngoing(true)
            .addAction(android.R.drawable.ic_media_pause, "Stop Tracking", stopPending)
            .build()

        startForeground(NOTIFICATION_ID, notification)
        startLocationUpdates()
        return START_STICKY
    }

    private fun startLocationUpdates() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
            != PackageManager.PERMISSION_GRANTED
        ) {
            stopSelf()
            return
        }
        val req = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 15_000L)
            .setMinUpdateIntervalMillis(10_000L)
            .build()
        fusedClient.requestLocationUpdates(req, locationCallback, Looper.getMainLooper())
    }

    override fun onDestroy() {
        fusedClient.removeLocationUpdates(locationCallback)
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_START = "com.rafto.app.gps.START"
        const val ACTION_STOP = "com.rafto.app.gps.STOP"
        const val EXTRA_TRIP_ID = "trip_id"
        const val EXTRA_VEHICLE_ID = "vehicle_id"
        private const val NOTIFICATION_ID = 4041

        fun start(context: Context, tripId: String, vehicleId: String) {
            val intent = Intent(context, TripLocationService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_TRIP_ID, tripId)
                putExtra(EXTRA_VEHICLE_ID, vehicleId)
            }
            context.startForegroundService(intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, TripLocationService::class.java).apply { action = ACTION_STOP }
            context.startService(intent)
        }
    }
}
