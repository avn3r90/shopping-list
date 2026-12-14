package pl.shoplist.data.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import pl.shoplist.BuildConfig
import pl.shoplist.ShopListApp
import pl.shoplist.data.local.SessionPreferences
import pl.shoplist.notifications.NotificationHelper
import java.io.File
import java.io.FileOutputStream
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

sealed interface UpdateDownloadState {
    data object Idle : UpdateDownloadState
    data class Downloading(val progressPercent: Int?) : UpdateDownloadState
    data class ReadyToInstall(val apkFile: File, val versionName: String) : UpdateDownloadState
    data class Error(val message: String) : UpdateDownloadState
}

object GitHubReleaseParser {
    private const val GITHUB_REASES_LIST_URL =
        "https://api.github.com/repos/avn3r90/shopping-list/releases?per_page=10"
    private const val GITHUB_RELEASES_LATEST_URL =
        "https://api.github.com/repos/avn3r90/shopping-list/releases/latest"

    fun latestReleaseApiUrl(): String = GITHUB_RELEASES_LATEST_URL
    fun releasesListApiUrl(): String = GITHUB_REASES_LIST_URL

    fun parseLatestRelease(
        json: String,
        currentVersion: String
    ): AvailableAppUpdate? {
        val root = runCatching { JsonParser.parseString(json).asJsonObject }.getOrNull() ?: return null
        return parseReleaseObject(root, currentVersion)
    }

    fun parseReleasesList(
        json: String,
        currentVersion: String
    ): AvailableAppUpdate? {
        val arr = runCatching { JsonParser.parseString(json).asJsonArray }.getOrNull() ?: return null
        val candidates = arr.mapNotNull { el ->
            if (!el.isJsonObject) null else parseReleaseObject(el.asJsonObject, currentVersion)
        }
        if (candidates.isEmpty()) return null
        val withApk = candidates.filter { it.downloadUrl.lowercase(Locale.ROOT).endsWith(".apk") }
        val pool = withApk.ifEmpty { candidates }
        return pool.maxWithOrNull { a, b ->
            compareVersions(a.versionName, b.versionName)
        }
    }

    private fun parseReleaseObject(
        root: JsonObject,
        currentVersion: String
    ): AvailableAppUpdate? {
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

    private fun compareVersions(a: String, b: String): Int {
        val partsA = parseVersionParts(a)
        val partsB = parseVersionParts(b)
        val maxLen = maxOf(partsA.size, partsB.size)
        for (i in 0 until maxLen) {
            val va = partsA.getOrElse(i) { 0 }
            val vb = partsB.getOrElse(i) { 0 }
            if (va != vb) return va.compareTo(vb)
        }
        return 0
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
            .url(GitHubReleaseParser.releasesListApiUrl())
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

        val update = GitHubReleaseParser.parseReleasesList(body, currentVersion)
            ?: GitHubReleaseParser.parseLatestRelease(body, currentVersion)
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

    suspend fun downloadApk(
        url: String,
        versionName: String,
        onProgress: (Int?) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        if (!GitHubReleaseParser.isTrustedGitHubUrl(url)) {
            return@withContext Result.failure(IllegalArgumentException("Nieobsługiwany adres aktualizacji"))
        }
        val updatesDir = File(appContext.cacheDir, "updates").apply { mkdirs() }
        updatesDir.listFiles()?.forEach { old ->
            runCatching { old.delete() }
        }
        val safeVersion = versionName.replace(Regex("[^0-9A-Za-z._-]"), "_")
        val partFile = File(updatesDir, "shoplist-v$safeVersion.apk.part")
        val targetFile = File(updatesDir, "shoplist-v$safeVersion.apk")

        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "ShopListAndroid/${BuildConfig.VERSION_NAME}")
            .build()

        runCatching {
            onProgress(null)
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    error("Błąd pobierania pliku (HTTP ${resp.code})")
                }
                val finalUrl = resp.request.url.toString()
                if (!GitHubReleaseParser.isTrustedGitHubUrl(finalUrl)) {
                    error("Niebezpieczne przekierowanie pobierania")
                }
                val body = resp.body ?: error("Pusta odpowiedź serwera")
                val totalBytes = body.contentLength()
                var downloaded = 0L
                var lastPct = -1

                body.byteStream().use { input ->
                    FileOutputStream(partFile).use { output ->
                        val buffer = ByteArray(8192)
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            if (totalBytes > 0L) {
                                val pct = ((downloaded * 100L) / totalBytes).toInt().coerceIn(0, 100)
                                if (pct != lastPct) {
                                    lastPct = pct
                                    onProgress(pct)
                                }
                            }
                        }
                    }
                }
            }
            if (targetFile.exists()) targetFile.delete()
            if (!partFile.renameTo(targetFile)) {
                partFile.copyTo(targetFile, overwrite = true)
                partFile.delete()
            }
            targetFile
        }.onFailure {
            runCatching { partFile.delete() }
        }
    }

    fun canRequestPackageInstalls(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            appContext.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun createUnknownSourcesSettingsIntent(): Intent {
        return Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${appContext.packageName}")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    fun createInstallIntent(apkFile: File): Intent {
        val uri = FileProvider.getUriForFile(
            appContext,
            "${appContext.packageName}.fileprovider",
            apkFile
        )
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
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
