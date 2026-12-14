package dev.nonato.claudelimits

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit

class UsageWorker(context: Context, params: WorkerParameters) : Worker(context, params) {

    override fun doWork(): Result {
        val context = applicationContext
        if (!Prefs.isConnected(context)) return Result.success()

        return try {
            val usage = UsageApi.fetch(context)
            Prefs.saveUsage(context, usage)
            ClaudeLimitWidget.updateAll(context)
            Result.success()
        } catch (e: NotConnectedException) {
            ClaudeLimitWidget.updateAll(context)
            Result.success()
        } catch (e: AuthException) {
            Prefs.setError(context, Prefs.ERROR_AUTH)
            ClaudeLimitWidget.updateAll(context)
            Result.failure()
        } catch (e: RateLimitException) {
            // The endpoint rate limits aggressively; don't retry, wait for the next cycle.
            Prefs.setError(context, Prefs.ERROR_RATE_LIMIT)
            ClaudeLimitWidget.updateAll(context)
            Result.success()
        } catch (e: Exception) {
            Prefs.setError(context, Prefs.ERROR_NETWORK)
            ClaudeLimitWidget.updateAll(context)
            if (runAttemptCount < 2) Result.retry() else Result.failure()
        }
    }

    companion object {
        private const val PERIODIC_WORK = "claude-usage-periodic"
        private const val ONE_TIME_WORK = "claude-usage-now"

        private val networkConstraint =
            Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

        fun fetchNow(context: Context) {
            val request = OneTimeWorkRequestBuilder<UsageWorker>()
                .setConstraints(networkConstraint)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
                .build()
            WorkManager.getInstance(context)
                .enqueueUniqueWork(ONE_TIME_WORK, ExistingWorkPolicy.REPLACE, request)
        }

        fun schedulePeriodic(context: Context) {
            val request = PeriodicWorkRequestBuilder<UsageWorker>(30, TimeUnit.MINUTES)
                .setConstraints(networkConstraint)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 5, TimeUnit.MINUTES)
                .build()
            WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork(PERIODIC_WORK, ExistingPeriodicWorkPolicy.KEEP, request)
        }

        fun cancelPeriodic(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(PERIODIC_WORK)
        }
    }
}
