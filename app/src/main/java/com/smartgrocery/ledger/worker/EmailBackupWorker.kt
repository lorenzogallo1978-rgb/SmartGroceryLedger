package com.smartgrocery.ledger.worker

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.smartgrocery.ledger.MainActivity
import com.smartgrocery.ledger.R
import com.smartgrocery.ledger.SmartGroceryApp
import com.smartgrocery.ledger.data.preferences.SettingsDataStore
import com.smartgrocery.ledger.util.BackupManager
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

class EmailBackupWorker(
    private val appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val settingsDataStore = SettingsDataStore(appContext)
        val settings = settingsDataStore.settingsFlow.first()

        if (!settings.isDailyBackupEnabled ||
            settings.backupEmail.isBlank() ||
            settings.appPassword.isBlank()
        ) {
            return Result.success()
        }

        val sendResult = BackupManager.sendDatabaseByEmail(
            context = appContext,
            recipientEmail = settings.backupEmail,
            appPassword = settings.appPassword,
            storeName = settings.storeName
        )

        return if (sendResult.isSuccess) {
            val now = System.currentTimeMillis()
            settingsDataStore.updateLastBackupTimestamp(now)
            showBackupNotification(
                title = "تم النسخ الاحتياطي اليومي بنجاح",
                message = "تم إرسال نسخة قاعدة البيانات إلى البريد: ${settings.backupEmail}"
            )
            Result.success()
        } else {
            showBackupNotification(
                title = "تنبيه النسخ الاحتياطي التلقائي",
                message = "تعذر إرسال النسخة الاحتياطية للبريد، سيتم المحاولة لاحقاً عند توفر الاتصال."
            )
            Result.retry()
        }
    }

    private fun showBackupNotification(title: String, message: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val intent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            appContext,
            0,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification = NotificationCompat.Builder(appContext, SmartGroceryApp.BACKUP_CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(appContext).notify(1001, notification)
    }

    companion object {
        private const val UNIQUE_WORK_NAME = "SmartGroceryDailyEmailBackupWork"

        fun scheduleDailyBackup(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val dailyRequest = PeriodicWorkRequestBuilder<EmailBackupWorker>(
                24, TimeUnit.HOURS
            )
                .setConstraints(constraints)
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE_WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                dailyRequest
            )
        }

        fun cancelDailyBackup(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_WORK_NAME)
        }
    }
}
