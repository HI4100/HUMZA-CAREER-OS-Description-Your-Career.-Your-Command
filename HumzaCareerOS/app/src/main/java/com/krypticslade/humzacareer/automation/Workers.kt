package com.krypticslade.humzacareer.automation

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.Constraints
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import com.krypticslade.humzacareer.R
import com.krypticslade.humzacareer.data.CareerDatabase
import com.krypticslade.humzacareer.data.GlobalJobSourceClient
import com.krypticslade.humzacareer.data.HcoAccountRepository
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
        val workspaceManager = com.krypticslade.humzacareer.data.WorkspaceManager(applicationContext)
        workspaceManager.list().forEachIndexed { index, workspace ->
            val database = CareerDatabase(applicationContext, workspace.id)
            val todayDate = LocalDate.now()
            val deadlineHorizon = todayDate.plusDays(3)
            val upcomingInterviews = database.upcomingInterviews(
                System.currentTimeMillis() + TimeUnit.HOURS.toMillis(24)
            )
            val dueFollowUps = database.dueFollowUps(todayDate.toString())
            val upcomingDeadlines = database.getAll().filter { opportunity ->
                val deadline = runCatching { LocalDate.parse(opportunity.deadline) }.getOrNull()
                deadline != null && !deadline.isBefore(todayDate) && !deadline.isAfter(deadlineHorizon)
            }
            if (dueFollowUps.isNotEmpty() || upcomingDeadlines.isNotEmpty() || upcomingInterviews.isNotEmpty()) {
                val reminders = buildList {
                    if (dueFollowUps.isNotEmpty()) add(dueFollowUps.size.toString() + " application follow-up(s) due")
                    if (upcomingDeadlines.isNotEmpty()) add(upcomingDeadlines.size.toString() + " job deadline(s) within three days")
                    if (upcomingInterviews.isNotEmpty()) add(upcomingInterviews.size.toString() + " interview(s) in the next 24 hours")
                }.joinToString(" · ")
                NotificationHelper.show(
                    applicationContext,
                    "Career reminder · workspace " + (index + 1),
                    reminders
                )
            }
        }
        Result.success()
    } catch (_: Exception) {
        Result.retry()
    }
}

class GlobalJobsWorker(context: Context, params: WorkerParameters) : Worker(context, params) {
    override fun doWork(): Result = try {
        val workspaces = com.krypticslade.humzacareer.data.WorkspaceManager(applicationContext).list()
        val added = workspaces.sumOf { workspace ->
            GlobalJobSourceClient.syncConfiguredSources(applicationContext, workspace.id)
        }
        if (added > 0) {
            NotificationHelper.show(
                applicationContext,
                "New public jobs discovered",
                added.toString() + " new listing(s) were added across your HCO workspaces."
            )
        }
        Result.success()
    } catch (_: Exception) {
        Result.retry()
    }
}

class CareerCloudSyncWorker(context: Context, params: WorkerParameters) : Worker(context, params) {
    override fun doWork(): Result = try {
        val workspaces = com.krypticslade.humzacareer.data.WorkspaceManager(applicationContext).list()
        val reports = workspaces.mapNotNull { workspace ->
            val repository = HcoAccountRepository(applicationContext, workspace.id)
            if (!repository.isConfigured || repository.accountEmail().isNullOrBlank()) {
                null
            } else {
                repository.sync(CareerDatabase(applicationContext, workspace.id))
            }
        }
        val received = reports.sumOf { it.applicationsPulled + it.interviewsPulled }
        if (received > 0) {
            NotificationHelper.show(
                applicationContext,
                "HCO workspaces synced",
                received.toString() + " updated application/interview record(s) received."
            )
        }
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
        val network = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
        val globalJobs = PeriodicWorkRequestBuilder<GlobalJobsWorker>(12, TimeUnit.HOURS)
            .setConstraints(network)
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            "hco_global_public_job_discovery",
            ExistingPeriodicWorkPolicy.UPDATE,
            globalJobs
        )
        val cloudSync = PeriodicWorkRequestBuilder<CareerCloudSyncWorker>(12, TimeUnit.HOURS)
            .setConstraints(network)
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            "hco_account_cloud_sync",
            ExistingPeriodicWorkPolicy.UPDATE,
            cloudSync
        )
    }
}
