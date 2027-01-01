package app.ayzal

import android.app.Application
import android.util.Log
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import app.ayzal.provider.manager.AyzalContainer
import java.util.concurrent.TimeUnit

/**
 * Process-wide application object. Owns the single [AyzalContainer] dependency graph and
 * schedules the daily background provider update check.
 */
class AyzalApplication : Application() {

    lateinit var container: AyzalContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AyzalContainer(this, BuildConfig.TMDB_API_KEY)
        scheduleProviderUpdates()
    }

    private fun scheduleProviderUpdates() {
        runCatching {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val request = PeriodicWorkRequestBuilder<ProviderUpdateWorker>(24, TimeUnit.HOURS)
                .setConstraints(constraints)
                .build()
            WorkManager.getInstance(this).enqueueUniquePeriodicWork(
                ProviderUpdateWorker.UNIQUE_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request,
            )
        }.onFailure { Log.w(TAG, "Could not schedule provider update check: ${it.message}") }
    }

    private companion object {
        const val TAG = "AyzalApplication"
    }
}

/**
 * Daily background job: refreshes add-on manifests and CloudStream repository indexes so the
 * Provider Manager can show available updates. It never installs updates without the user.
 */
class ProviderUpdateWorker(
    appContext: android.content.Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? AyzalApplication ?: return Result.success()
        return try {
            app.container.bootstrap()
            val summary = app.container.providerManager.checkUpdates()
            app.container.catalogEngine.invalidateCache()
            Result.success(
                workDataOf(
                    "checked" to summary.checked,
                    "updates_available" to summary.updatesAvailable,
                ),
            )
        } catch (t: Throwable) {
            Log.w("ProviderUpdateWorker", "Update check failed: ${t.message}")
            if (runAttemptCount < 2) Result.retry() else Result.failure()
        }
    }

    companion object {
        const val UNIQUE_NAME = "ayzal-provider-updates"
    }
}
