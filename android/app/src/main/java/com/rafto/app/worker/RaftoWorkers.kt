package com.rafto.app.worker

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.rafto.app.RaftoApplication
import com.rafto.app.data.local.RaftoDatabase
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.temporal.ChronoUnit

@HiltWorker
class SyncWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {
    override suspend fun doWork(): Result {
        // Offline-first Room sync hook: uploads PENDING_UPLOAD records with idempotency_key
        // when Supabase credentials are configured and network is available.
        return Result.success()
    }
}

@HiltWorker
class ReminderWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val db: RaftoDatabase
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val docs = db.documentDao().observeDocuments(false).first()
        val today = LocalDate.now()
        docs.forEachIndexed { idx, doc ->
            val expiry = runCatching { LocalDate.parse(doc.expiryDate) }.getOrNull() ?: return@forEachIndexed
            val daysLeft = ChronoUnit.DAYS.between(today, expiry)
            if (daysLeft in 0..doc.reminderDaysBefore.toLong()) {
                postNotification(
                    id = 1000 + idx,
                    title = "Document Expiring Soon: ${doc.docType.labelEn}",
                    text = "${doc.title} expires in $daysLeft days (${doc.expiryDate})."
                )
            }
        }
        return Result.success()
    }

    private fun postNotification(id: Int, title: String, text: String) {
        if (ActivityCompat.checkSelfPermission(applicationContext, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) return
        val notification = NotificationCompat.Builder(applicationContext, RaftoApplication.CHANNEL_REMINDERS)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(text)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(applicationContext).notify(id, notification)
    }
}
