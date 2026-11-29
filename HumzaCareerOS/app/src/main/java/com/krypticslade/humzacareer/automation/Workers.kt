package com.krypticslade.humzacareer.automation

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.app.PendingIntent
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
import com.krypticslade.humzacareer.MainActivity
import com.krypticslade.humzacareer.data.CareerDatabase
import com.krypticslade.humzacareer.data.GlobalJobSourceClient
import com.krypticslade.humzacareer.data.HcoAccountRepository
import java.time.LocalDate
import java.util.concurrent.TimeUnit

class FeedSyncWorker(context: Context, params: WorkerParameters) : Worker(context, params) {
    override fun doWork(): Result = try {
        val workspaceId = com.krypticslade.humzacareer.data.WorkspaceManager(applicationContext).activeId()
        val added = FeedSync.sync(applicationContext, workspaceId)
        if (added > 0) NotificationHelper.show(applicationContext, "New opportunities imported", "$added new item(s) were added from your saved RSS feeds. Tap to review in Discover.", MainActivity.TAB_DISCOVER, 4201)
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
                    reminders,
                    MainActivity.TAB_PIPELINE,
                    4202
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
        val workspaceManager = com.krypticslade.humzacareer.data.WorkspaceManager(applicationContext)
        // Wait until the candidate has saved a role or skills; no broad first-run imports.
        val readyWorkspaces = workspaceManager.list().filter { workspace ->
            val prefs = applicationContext.getSharedPreferences(
                workspaceManager.preferencesName(workspace.id), Context.MODE_PRIVATE
            )
            val configuredProfile = prefs.getString("profile_roles", "").orEmpty().isNotBlank() ||
                prefs.getString("profile_skills", "").orEmpty().isNotBlank()
            prefs.getBoolean("onboarding_complete", false) &&
                prefs.getBoolean("global_job_discovery_enabled", true) &&
                configuredProfile
        }
        val added = readyWorkspaces.sumOf { workspace ->
            GlobalJobSourceClient.syncConfiguredSources(applicationContext, workspace.id)
        }
        if (added > 0) {
            NotificationHelper.show(
                applicationContext,
                "New public jobs ready",
                "$added listing entries imported for ${readyWorkspaces.size} completed workspace(s). Existing listings are skipped in each workspace. Tap to review in Discover.",
                MainActivity.TAB_DISCOVER,
                4203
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
                received.toString() + " updated application/interview record(s) received. Tap to review your pipeline.",
                MainActivity.TAB_PIPELINE,
                4204
            )
        }
        Result.success()
    } catch (_: Exception) {
        Result.retry()
    }
}

object NotificationHelper {
    private const val CHANNEL_ID = "career_updates"

    fun show(
        context: Context,
        title: String,
        message: String,
        destinationTab: String,
        notificationId: Int
    ) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= 26) {
            manager.createNotificationChannel(NotificationChannel(CHANNEL_ID, "Career updates", NotificationManager.IMPORTANCE_DEFAULT))
        }
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(MainActivity.EXTRA_OPEN_TAB, destinationTab)
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            notificationId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_hco)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .build()
        manager.notify(notificationId, notification)
    }
}

object WorkScheduler {
    fun schedule(context: Context) {
        val feeds = PeriodicWorkRequestBuilder<FeedSyncWorker>(12, TimeUnit.HOURS)
            .setInitialDelay(12, TimeUnit.HOURS)
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork("humza_rss_sync", ExistingPeriodicWorkPolicy.UPDATE, feeds)
        val reminders = PeriodicWorkRequestBuilder<FollowUpWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(24, TimeUnit.HOURS)
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork("humza_followups", ExistingPeriodicWorkPolicy.UPDATE, reminders)
        val network = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
        val globalJobs = PeriodicWorkRequestBuilder<GlobalJobsWorker>(12, TimeUnit.HOURS)
            .setInitialDelay(12, TimeUnit.HOURS)
            .setConstraints(network)
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            "hco_global_public_job_discovery",
            ExistingPeriodicWorkPolicy.UPDATE,
            globalJobs
        )
        val cloudSync = PeriodicWorkRequestBuilder<CareerCloudSyncWorker>(12, TimeUnit.HOURS)
            .setInitialDelay(12, TimeUnit.HOURS)
            .setConstraints(network)
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            "hco_account_cloud_sync",
            ExistingPeriodicWorkPolicy.UPDATE,
            cloudSync
        )
    }
}
