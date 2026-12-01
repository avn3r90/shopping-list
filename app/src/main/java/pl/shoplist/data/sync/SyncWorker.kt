package pl.shoplist.data.sync

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import pl.shoplist.ShopListApp
import pl.shoplist.data.local.AppMode
import pl.shoplist.data.local.SessionPreferences
import java.util.concurrent.TimeUnit

class SyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val container = (applicationContext as ShopListApp).container
        if (container.sessionPreferences.state.value.appMode != AppMode.SERVER) {
            return Result.success()
        }
        return when (container.syncEngine.syncNow()) {
            is SyncResult.Success -> Result.success()
            is SyncResult.RetryableFailure -> Result.retry()
            is SyncResult.PermanentFailure -> Result.failure()
        }
    }

    companion object {
        const val UNIQUE_WORK_NAME = "shoplist_background_sync"
    }
}

class SyncScheduler(
    context: Context,
    private val sessionPreferences: SessionPreferences,
    private val syncEngine: SyncEngine
) {
    private val appContext = context.applicationContext
    private val workManager: WorkManager? by lazy {
        runCatching { WorkManager.getInstance(appContext) }.getOrNull()
    }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var debounceJob: Job? = null
    private var foregroundPollingJob: Job? = null

    @Volatile
    private var isForeground = false

    fun onForeground() {
        isForeground = true
        if (sessionPreferences.state.value.appMode == AppMode.SERVER) {
            triggerImmediateSync()
        }
        if (foregroundPollingJob?.isActive == true) return
        foregroundPollingJob = scope.launch {
            while (isActive && isForeground) {
                delay(FOREGROUND_POLL_INTERVAL_MS)
                if (!isForeground) break
                val cfg = sessionPreferences.state.value
                if (cfg.appMode == AppMode.SERVER && !cfg.tokenRevoked && !cfg.deviceToken.isNullOrBlank()) {
                    syncEngine.syncNow(silent = true)
                }
            }
        }
    }

    fun onBackground() {
        isForeground = false
        foregroundPollingJob?.cancel()
        foregroundPollingJob = null
    }

    fun scheduleDebouncedSync(delayMs: Long = 350L) {
        if (sessionPreferences.state.value.appMode != AppMode.SERVER) return
        debounceJob?.cancel()
        debounceJob = scope.launch {
            delay(delayMs)
            val result = syncEngine.syncNow(silent = true)
            if (result is SyncResult.RetryableFailure) {
                enqueueWorkManagerSync()
            }
        }
    }

    fun triggerImmediateSync() {
        if (sessionPreferences.state.value.appMode != AppMode.SERVER) return
        scope.launch {
            val result = syncEngine.syncNow(silent = false)
            if (result is SyncResult.RetryableFailure) {
                enqueueWorkManagerSync()
            }
        }
    }

    fun enqueueWorkManagerSync() {
        if (sessionPreferences.state.value.appMode != AppMode.SERVER) return
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val request = OneTimeWorkRequestBuilder<SyncWorker>()
            .setConstraints(constraints)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 10, TimeUnit.SECONDS)
            .build()

        workManager?.enqueueUniqueWork(
            SyncWorker.UNIQUE_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    fun ensurePeriodicBackgroundSync() {
        if (sessionPreferences.state.value.appMode != AppMode.SERVER) return
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val periodic = PeriodicWorkRequestBuilder<SyncWorker>(15, TimeUnit.MINUTES)
            .setConstraints(constraints)
            .build()

        workManager?.enqueueUniquePeriodicWork(
            UNIQUE_PERIODIC_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            periodic
        )
    }

    fun cancelPeriodicBackgroundSync() {
        workManager?.cancelUniqueWork(UNIQUE_PERIODIC_WORK_NAME)
    }

    companion object {
        private const val FOREGROUND_POLL_INTERVAL_MS = 3_000L
        private const val UNIQUE_PERIODIC_WORK_NAME = "shoplist_periodic_background_sync"
    }
}
