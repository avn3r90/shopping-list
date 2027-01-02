package pl.shoplist.data.sync

import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import pl.shoplist.data.local.AppMode
import pl.shoplist.data.local.SessionPreferences
import pl.shoplist.data.remote.ApiClientFactory
import pl.shoplist.data.remote.dto.WsSyncAvailableMessage
import kotlin.math.min

enum class WsConnectionState {
    DISCONNECTED,
    CONNECTING,
    CONNECTED
}

class WebSocketSyncManager(
    private val sessionPreferences: SessionPreferences,
    private val apiClientFactory: ApiClientFactory,
    private val syncEngine: SyncEngine
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val gson = apiClientFactory.gson

    private val _connectionState = MutableStateFlow(WsConnectionState.DISCONNECTED)
    val connectionState: StateFlow<WsConnectionState> = _connectionState.asStateFlow()

    private val _onlineUserIds = MutableStateFlow<Set<String>>(emptySet())
    val onlineUserIds: StateFlow<Set<String>> = _onlineUserIds.asStateFlow()

    @Volatile
    private var isForeground = false

    @Volatile
    private var activeSocket: WebSocket? = null

    private var reconnectJob: Job? = null
    private var backoffSeconds = 1L

    fun onForeground() {
        isForeground = true
        ensureConnectedOrDisconnect()
    }

    fun onBackground() {
        isForeground = false
        disconnect()
    }

    fun onSessionChanged() {
        if (isForeground) {
            disconnect()
            ensureConnectedOrDisconnect()
        } else {
            disconnect()
        }
    }

    private fun ensureConnectedOrDisconnect() {
        val cfg = sessionPreferences.state.value
        if (!isForeground || cfg.appMode != AppMode.SERVER || cfg.deviceToken.isNullOrBlank() || cfg.tokenRevoked) {
            disconnect()
            return
        }
        if (activeSocket != null) return

        reconnectJob?.cancel()
        connectInternal(cfg.serverUrl, cfg.deviceToken)
    }

    private fun connectInternal(serverUrl: String, deviceToken: String) {
        val wsUrl = buildWsUrl(serverUrl)
        _connectionState.value = WsConnectionState.CONNECTING

        val request = Request.Builder()
            .url(wsUrl)
            .header("Authorization", "Bearer $deviceToken")
            .build()

        activeSocket = apiClientFactory.okHttpClient.newWebSocket(
            request,
            object : WebSocketListener() {
                override fun onOpen(webSocket: WebSocket, response: Response) {
                    backoffSeconds = 1L
                    _connectionState.value = WsConnectionState.CONNECTED
                    scope.launch {
                        syncEngine.syncNow()
                    }
                }

                override fun onMessage(webSocket: WebSocket, text: String) {
                    val msg = runCatching {
                        gson.fromJson(text, WsSyncAvailableMessage::class.java)
                    }.getOrNull() ?: return

                    if (msg.onlineUserIds != null) {
                        _onlineUserIds.value = msg.onlineUserIds.toSet()
                    }
                    if (msg.type == "sync_available") {
                        val myDev = sessionPreferences.state.value.deviceId
                        val onlyMine = msg.originDeviceIds.size == 1 && msg.originDeviceIds.first() == myDev
                        if (!onlyMine) {
                            scope.launch {
                                syncEngine.syncNow(silent = true)
                            }
                        }
                    }
                }

                override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                    Log.d("WebSocketSyncManager", "WS failure: ${t.message}, code=${response?.code}")
                    if (activeSocket === webSocket) {
                        activeSocket = null
                    }
                    _connectionState.value = WsConnectionState.DISCONNECTED
                    _onlineUserIds.value = emptySet()
                    if (response?.code == 401) {
                        sessionPreferences.markTokenRevoked()
                        syncEngine.refreshStatusForMode()
                        return
                    }
                    scheduleReconnect()
                }

                override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                    if (activeSocket === webSocket) {
                        activeSocket = null
                    }
                    _connectionState.value = WsConnectionState.DISCONNECTED
                    _onlineUserIds.value = emptySet()
                    if (isForeground) {
                        scheduleReconnect()
                    }
                }
            }
        )
    }

    private fun scheduleReconnect() {
        if (!isForeground) return
        val cfg = sessionPreferences.state.value
        if (cfg.appMode != AppMode.SERVER || cfg.deviceToken.isNullOrBlank() || cfg.tokenRevoked) return

        reconnectJob?.cancel()
        val delaySecs = backoffSeconds
        backoffSeconds = min(backoffSeconds * 2, 15L)

        reconnectJob = scope.launch {
            delay(delaySecs * 1000L)
            if (isForeground && activeSocket == null) {
                ensureConnectedOrDisconnect()
            }
        }
    }

    fun disconnect() {
        reconnectJob?.cancel()
        reconnectJob = null
        activeSocket?.close(1000, "client_paused")
        activeSocket = null
        _connectionState.value = WsConnectionState.DISCONNECTED
        _onlineUserIds.value = emptySet()
        backoffSeconds = 1L
    }

    companion object {
        fun buildWsUrl(serverUrl: String): String {
            val clean = SessionPreferences.normalizeServerUrl(serverUrl)
            val wsBase = when {
                clean.startsWith("https://", ignoreCase = true) -> "wss://" + clean.removePrefix("https://")
                clean.startsWith("http://", ignoreCase = true) -> "ws://" + clean.removePrefix("http://")
                else -> "wss://$clean"
            }
            return "$wsBase/api/v1/ws"
        }
    }
}
