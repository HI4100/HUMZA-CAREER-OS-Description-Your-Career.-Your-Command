package com.krypticslade.humzacareer.automation

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import com.krypticslade.humzacareer.R
import com.krypticslade.humzacareer.data.CareerDatabase
import java.time.LocalDate
import java.util.concurrent.TimeUnit

class FeedSyncWorker(context: Context, params: WorkerParameters) : Worker(context, params) {
    override fun doWork(): Result = try {
        val workspaceId = com.krypticslade.humzacareer.data.WorkspaceManager(applicationContext).activeId()
        val added = FeedSync.sync(applicationContext, workspaceId)
        if (added > 0) NotificationHelper.show(applicationContext, "New opportunities imported", "$added new item(s) were added from your saved RSS feeds.")
        Result.success()
    } catch (_: Exception) {
        Result.retry()
    }
}

class FollowUpWorker(context: Context, params: WorkerParameters) : Worker(context, params) {
    override fun doWork(): Result = try {
        val today = LocalDate.now().toString()
        val workspaceId = com.krypticslade.humzacareer.data.WorkspaceManager(applicationContext).activeId()
        val due = CareerDatabase(applicationContext, workspaceId).dueFollowUps(today)
        if (due.isNotEmpty()) NotificationHelper.show(
            applicationContext,
            "Career follow-ups due",
            "You have ${due.size} application follow-up(s) to review today."
        )
        Result.success()
    } catch (_: Exception) {
        Result.retry()
    }
}

object NotificationHelper {
    private const val CHANNEL_ID = "career_updates"

    fun show(context: Context, title: String, message: String) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= 26) {
            manager.createNotificationChannel(NotificationChannel(CHANNEL_ID, "Career updates", NotificationManager.IMPORTANCE_DEFAULT))
        }
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setAutoCancel(true)
            .build()
        runCatching { manager.notify((System.currentTimeMillis() % Int.MAX_VALUE).toInt(), notification) }
    }
}

object WorkScheduler {
    fun schedule(context: Context) {
        val feeds = PeriodicWorkRequestBuilder<FeedSyncWorker>(12, TimeUnit.HOURS).build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork("humza_rss_sync", ExistingPeriodicWorkPolicy.UPDATE, feeds)
        val reminders = PeriodicWorkRequestBuilder<FollowUpWorker>(24, TimeUnit.HOURS).build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork("humza_followups", ExistingPeriodicWorkPolicy.UPDATE, reminders)
    }
}
