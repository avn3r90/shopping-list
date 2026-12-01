package pl.shoplist.data.update

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import pl.shoplist.BuildConfig
import pl.shoplist.ShopListApp
import pl.shoplist.data.local.SessionPreferences
import pl.shoplist.notifications.NotificationHelper
import java.net.URI
import java.util.Locale
import java.util.concurrent.TimeUnit

data class AvailableAppUpdate(
    val versionName: String,
    val downloadUrl: String,
    val releasePageUrl: String,
    val releaseNotes: String
)

sealed interface UpdateCheckResult {
    data class UpdateAvailable(val update: AvailableAppUpdate) : UpdateCheckResult
    data object UpToDate : UpdateCheckResult
    data class Error(val message: String) : UpdateCheckResult
}

object GitHubReleaseParser {
    private const val GITHUB_RELEASES_LATEST_URL =
        "https://api.github.com/repos/avn3r90/shopping-list/releases/latest"

    fun latestReleaseApiUrl(): String = GITHUB_RELEASES_LATEST_URL

    fun parseLatestRelease(
        json: String,
        currentVersion: String
    ): AvailableAppUpdate? {
        val root = runCatching { JsonParser.parseString(json).asJsonObject }.getOrNull() ?: return null
        if (root.get("draft")?.asBoolean == true || root.get("prerelease")?.asBoolean == true) {
            return null
        }
        val tagName = root.get("tag_name")?.asString?.trim().orEmpty()
        val remoteVersion = normalizeVersion(tagName)
        if (remoteVersion.isEmpty() || !isNewerVersion(remoteVersion, currentVersion)) {
            return null
        }

        val htmlUrl = root.get("html_url")?.asString?.trim().orEmpty()
        val apkAssetUrl = root.getAsJsonArray("assets")
            ?.firstOrNull { el ->
                val obj = el.asJsonObject
                val name = obj.get("name")?.asString?.lowercase(Locale.ROOT).orEmpty()
                val url = obj.get("browser_download_url")?.asString.orEmpty()
                name.endsWith(".apk") && isTrustedGitHubUrl(url)
            }
            ?.asJsonObject
            ?.get("browser_download_url")
            ?.asString
            ?.trim()

        val targetUrl = apkAssetUrl ?: htmlUrl.takeIf { isTrustedGitHubUrl(it) } ?: return null
        val releasePageUrl = htmlUrl.takeIf { isTrustedGitHubUrl(it) } ?: targetUrl
        val notes = root.get("body")?.asString?.trim().orEmpty()

        return AvailableAppUpdate(
            versionName = remoteVersion,
            downloadUrl = targetUrl,
            releasePageUrl = releasePageUrl,
            releaseNotes = notes
        )
    }

    fun normalizeVersion(raw: String): String {
        return raw.trim()
            .removePrefix("v")
            .removePrefix("V")
            .substringBefore('-')
            .substringBefore('+')
            .trim()
    }

    fun isNewerVersion(remoteVersion: String, currentVersion: String): Boolean {
        val remoteParts = parseVersionParts(remoteVersion)
        val currentParts = parseVersionParts(currentVersion)
        if (remoteParts.isEmpty() || currentParts.isEmpty()) return false
        val maxLen = maxOf(remoteParts.size, currentParts.size)
        for (i in 0 until maxLen) {
            val r = remoteParts.getOrElse(i) { 0 }
            val c = currentParts.getOrElse(i) { 0 }
            if (r != c) return r > c
        }
        return false
    }

    fun isTrustedGitHubUrl(rawUrl: String): Boolean {
        val uri = runCatching { URI(rawUrl.trim()) }.getOrNull() ?: return false
        if (!uri.scheme.equals("https", ignoreCase = true)) return false
        val host = uri.host?.lowercase(Locale.ROOT) ?: return false
        return host == "github.com" ||
            host == "api.github.com" ||
            host.endsWith(".githubusercontent.com")
    }

    private fun parseVersionParts(raw: String): List<Int> {
        val normalized = normalizeVersion(raw)
        if (normalized.isEmpty()) return emptyList()
        return normalized.split('.').mapNotNull { part ->
            part.takeWhile { it.isDigit() }.toIntOrNull()
        }
    }
}

class AppUpdateChecker(
    private val appContext: Context,
    private val sessionPreferences: SessionPreferences,
    private val notificationHelper: NotificationHelper
) {
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val workManager: WorkManager? by lazy {
        runCatching { WorkManager.getInstance(appContext) }.getOrNull()
    }

    fun ensurePeriodicUpdateCheck() {
        val wm = workManager ?: return
        if (!sessionPreferences.state.value.autoUpdateCheckEnabled) {
            wm.cancelUniqueWork(UNIQUE_UPDATE_WORK)
            return
        }
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = PeriodicWorkRequestBuilder<UpdateCheckWorker>(4, TimeUnit.HOURS)
            .setConstraints(constraints)
            .build()
        wm.enqueueUniquePeriodicWork(
            UNIQUE_UPDATE_WORK,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }

    fun setAutoUpdateCheckEnabled(enabled: Boolean) {
        sessionPreferences.setAutoUpdateCheckEnabled(enabled)
        if (enabled) {
            ensurePeriodicUpdateCheck()
        } else {
            workManager?.cancelUniqueWork(UNIQUE_UPDATE_WORK)
        }
    }

    suspend fun checkForUpdates(notifyUser: Boolean): UpdateCheckResult = withContext(Dispatchers.IO) {
        val currentVersion = BuildConfig.VERSION_NAME
        val existingAvailable = sessionPreferences.state.value.availableUpdateVersion
        if (existingAvailable != null && !GitHubReleaseParser.isNewerVersion(existingAvailable, currentVersion)) {
            sessionPreferences.clearAvailableUpdate()
        }

        val req = Request.Builder()
            .url(GitHubReleaseParser.latestReleaseApiUrl())
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "ShopListAndroid/${BuildConfig.VERSION_NAME}")
            .build()

        val body = try {
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@withContext UpdateCheckResult.Error("Błąd sprawdzania aktualizacji (HTTP ${resp.code})")
                }
                resp.body?.string().orEmpty()
            }
        } catch (t: Throwable) {
            return@withContext UpdateCheckResult.Error("Nie udało się połączyć z GitHubem")
        }

        val now = System.currentTimeMillis()
        sessionPreferences.recordUpdateCheckTimestamp(now)

        val update = GitHubReleaseParser.parseLatestRelease(body, currentVersion)
        if (update == null) {
            sessionPreferences.clearAvailableUpdate()
            return@withContext UpdateCheckResult.UpToDate
        }

        val alreadyNotified = sessionPreferences.state.value.lastNotifiedUpdateVersion == update.versionName
        val shouldNotify = notifyUser && !alreadyNotified
        sessionPreferences.saveAvailableUpdate(
            version = update.versionName,
            url = update.downloadUrl,
            notes = update.releaseNotes,
            markNotified = shouldNotify
        )
        if (shouldNotify) {
            notificationHelper.notifyAppUpdateAvailable(update.versionName)
        }

        UpdateCheckResult.UpdateAvailable(update)
    }

    companion object {
        private const val UNIQUE_UPDATE_WORK = "shoplist_github_update_check"
    }
}

class UpdateCheckWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext as? ShopListApp ?: return Result.success()
        if (!app.container.sessionPreferences.state.value.autoUpdateCheckEnabled) {
            return Result.success()
        }
        app.container.appUpdateChecker.checkForUpdates(notifyUser = true)
        return Result.success()
    }
}
