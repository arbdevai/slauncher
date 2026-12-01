package com.arbdevai.slauncher.feature.updater

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.arbdevai.slauncher.MainActivity
import com.arbdevai.slauncher.R

/**
 * Cek update berkala (24 jam) di background. Bila update tersedia,
 * tampilkan satu notifikasi yang membuka aplikasi. Bila izin
 * POST_NOTIFICATIONS belum diberikan, notifikasi diam-diam tidak muncul
 * (degradasi yang diterima); cek manual di Settings tetap jalan.
 * Worker mandiri (tanpa Hilt) agar tidak butuh HiltWorkerFactory.
 */
class UpdateCheckWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        return try {
            val checker = UpdateChecker.createDefault()
            when (val result = checker.checkForUpdate()) {
                is UpdateCheckResult.Available -> {
                    showUpdateNotification(result.versionName)
                    Result.success()
                }
                is UpdateCheckResult.UpToDate -> Result.success()
            }
        } catch (_: Exception) {
            Result.retry()
        }
    }

    private fun showUpdateNotification(versionName: String) {
        if (ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val notificationManager = applicationContext.getSystemService(
            Context.NOTIFICATION_SERVICE
        ) as NotificationManager
        val channel = NotificationChannel(
            UPDATE_CHANNEL_ID,
            "Pembaruan",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Memberi tahu bila versi baru Slauncher tersedia."
        }
        notificationManager.createNotificationChannel(channel)

        val openIntent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            applicationContext,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(applicationContext, UPDATE_CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Pembaruan Slauncher tersedia")
            .setContentText(
                "Versi $versionName sudah tersedia. Buka Pengaturan untuk mengunduh."
            )
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()
        notificationManager.notify(UPDATE_NOTIFICATION_ID, notification)
    }

    companion object {
        const val UPDATE_CHANNEL_ID = "slauncher_updates"
        const val UPDATE_NOTIFICATION_ID = 1001
    }
}
