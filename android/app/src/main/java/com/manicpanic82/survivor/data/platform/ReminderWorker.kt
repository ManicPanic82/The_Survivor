package com.manicpanic82.survivor.data.platform

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.manicpanic82.survivor.domain.training.ReminderLogic
import java.time.ZoneId
import java.util.concurrent.TimeUnit

/**
 * Opt-in daily readiness reminder (ROADMAP Phase 11). Compile-verified only this
 * stage — no device/emulator validation. Only ever scheduled after the user turns
 * reminders on (and, on API 33+, grants POST_NOTIFICATIONS just-in-time).
 */
class ReminderWorker(appContext: Context, params: WorkerParameters) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        // API 33+: never post without the opt-in notification permission.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(applicationContext, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return Result.success()
        }
        ensureChannel(applicationContext)
        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("The Survivor")
            .setContentText("Check your readiness and packs today")
            .setAutoCancel(true)
            .build()
        runCatching { NotificationManagerCompat.from(applicationContext).notify(NOTIFICATION_ID, notification) }
        return Result.success()
    }

    companion object {
        const val CHANNEL_ID = "preparedness_reminders"
        const val UNIQUE_WORK_NAME = "preparedness_reminders_daily"
        const val NOTIFICATION_ID = 1001

        fun ensureChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Preparedness reminders",
                    NotificationManager.IMPORTANCE_DEFAULT,
                ).apply { description = "Opt-in daily readiness reminder" }
                manager?.createNotificationChannel(channel)
            }
        }
    }
}

/** Schedules/cancels the unique daily reminder work. Initial delay targets next 09:00 local. */
object ReminderScheduler {
    fun schedule(context: Context, nowEpochMs: Long = System.currentTimeMillis()) {
        ReminderWorker.ensureChannel(context)
        val delayMs = ReminderLogic.initialDelayMs(nowEpochMs, ZoneId.systemDefault())
        val request = PeriodicWorkRequestBuilder<ReminderWorker>(1, TimeUnit.DAYS)
            .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
            .build()
        WorkManager.getInstance(context.applicationContext)
            .enqueueUniquePeriodicWork(ReminderWorker.UNIQUE_WORK_NAME, ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE, request)
    }

    fun cancel(context: Context) {
        WorkManager.getInstance(context.applicationContext)
            .cancelUniqueWork(ReminderWorker.UNIQUE_WORK_NAME)
    }
}
