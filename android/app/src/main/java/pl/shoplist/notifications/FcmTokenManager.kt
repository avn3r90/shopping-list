package pl.shoplist.notifications

import android.content.Context
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import pl.shoplist.data.local.AppMode
import pl.shoplist.data.local.SessionPreferences
import pl.shoplist.data.remote.ApiClientFactory
import pl.shoplist.data.remote.dto.PutFcmTokenRequest
import kotlin.coroutines.resume

class FcmTokenManager(
    private val context: Context,
    private val sessionPreferences: SessionPreferences,
    private val apiClientFactory: ApiClientFactory
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun isFirebaseConfigured(): Boolean {
        val apps = runCatching { FirebaseApp.getApps(context) }.getOrNull()
        if (!apps.isNullOrEmpty()) return true
        return runCatching { FirebaseApp.initializeApp(context) != null }.getOrDefault(false)
    }

    suspend fun getCurrentTokenOrNull(): String? {
        if (!isFirebaseConfigured()) return null
        return suspendCancellableCoroutine { cont ->
            runCatching {
                FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
                    if (cont.isActive) {
                        val token = if (task.isSuccessful) task.result else null
                        cont.resume(token)
                    }
                }
            }.onFailure {
                if (cont.isActive) cont.resume(null)
            }
        }
    }

    fun syncTokenIfNeeded(force: Boolean = false) {
        val cfg = sessionPreferences.state.value
        if (cfg.appMode != AppMode.SERVER || cfg.deviceToken.isNullOrBlank() || cfg.tokenRevoked) return

        scope.launch {
            val token = getCurrentTokenOrNull() ?: return@launch
            if (!force && cfg.fcmTokenSynced && cfg.lastFcmToken == token) return@launch
            uploadToken(token)
        }
    }

    fun onNewToken(token: String) {
        val clean = token.trim()
        if (clean.isEmpty()) return
        sessionPreferences.saveFcmTokenState(clean, synced = false)

        val cfg = sessionPreferences.state.value
        if (cfg.appMode == AppMode.SERVER && !cfg.deviceToken.isNullOrBlank() && !cfg.tokenRevoked) {
            scope.launch {
                uploadToken(clean)
            }
        }
    }

    suspend fun unregisterFromServer() {
        val cfg = sessionPreferences.state.value
        if (cfg.appMode != AppMode.SERVER || cfg.deviceToken.isNullOrBlank()) {
            sessionPreferences.saveFcmTokenState(cfg.lastFcmToken, synced = false)
            return
        }
        runCatching {
            val service = apiClientFactory.serviceFor(cfg.serverUrl)
            service.deleteFcmToken()
        }
        sessionPreferences.saveFcmTokenState(cfg.lastFcmToken, synced = false)
    }

    private suspend fun uploadToken(token: String) {
        runCatching {
            val cfg = sessionPreferences.state.value
            val service = apiClientFactory.serviceFor(cfg.serverUrl)
            apiClientFactory.unwrap(service.putFcmToken(PutFcmTokenRequest(token)))
            sessionPreferences.saveFcmTokenState(token, synced = true)
        }.onFailure { err ->
            Log.d("FcmTokenManager", "Failed to upload FCM token: ${err.message}")
        }
    }
}
