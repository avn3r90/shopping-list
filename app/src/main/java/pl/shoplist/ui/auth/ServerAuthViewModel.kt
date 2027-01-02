package pl.shoplist.ui.auth

import android.os.Build
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pl.shoplist.core.InviteLinkParser
import pl.shoplist.data.local.AppMode
import pl.shoplist.data.local.SessionPreferences
import pl.shoplist.data.remote.ApiException
import pl.shoplist.data.remote.AuthRepository
import pl.shoplist.data.repository.ShoppingRepository
import pl.shoplist.data.sync.SyncEngine
import pl.shoplist.data.sync.WebSocketSyncManager

data class ServerAuthUiState(
    val serverUrl: String = "",
    val inviteInput: String = "",
    val displayName: String = "",
    val deviceName: String = defaultDeviceName(),
    val keepLocalLists: Boolean = true,
    val hasExistingLocalData: Boolean = false,
    val healthCheckMessage: String? = null,
    val healthCheckSuccess: Boolean = false,
    val isCheckingHealth: Boolean = false,
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null
) {
    companion object {
        fun defaultDeviceName(): String {
            val raw = "${Build.MANUFACTURER} ${Build.MODEL}".trim()
            return raw.replaceFirstChar { it.uppercase() }.take(64).ifEmpty { "Android" }
        }
    }
}

class ServerAuthViewModel(
    private val sessionPreferences: SessionPreferences,
    private val authRepository: AuthRepository,
    private val shoppingRepository: ShoppingRepository,
    private val syncEngine: SyncEngine,
    private val webSocketSyncManager: WebSocketSyncManager,
    initialInviteToken: String? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        ServerAuthUiState(
            serverUrl = sessionPreferences.state.value.serverUrl,
            inviteInput = initialInviteToken.orEmpty(),
            hasExistingLocalData = sessionPreferences.state.value.appMode == AppMode.LOCAL_ONLY
        )
    )
    val uiState: StateFlow<ServerAuthUiState> = _uiState.asStateFlow()

    fun refreshContext() {
        val cfg = sessionPreferences.state.value
        _uiState.update {
            it.copy(
                serverUrl = if (it.serverUrl.isBlank()) cfg.serverUrl else it.serverUrl,
                hasExistingLocalData = cfg.appMode == AppMode.LOCAL_ONLY
            )
        }
    }

    fun setInviteTokenFromDeepLink(rawInvite: String) {
        val parsed = InviteLinkParser.parse(rawInvite)
        if (parsed.token.isNotBlank()) {
            _uiState.update {
                it.copy(
                    serverUrl = parsed.serverUrl ?: it.serverUrl,
                    inviteInput = parsed.token,
                    healthCheckMessage = null,
                    healthCheckSuccess = false,
                    errorMessage = null
                )
            }
        }
    }

    fun onServerUrlChange(value: String) {
        _uiState.update {
            it.copy(
                serverUrl = value,
                healthCheckMessage = null,
                healthCheckSuccess = false,
                errorMessage = null
            )
        }
    }

    fun onInviteInputChange(value: String) {
        val parsed = InviteLinkParser.parse(value)
        _uiState.update {
            it.copy(
                serverUrl = parsed.serverUrl ?: it.serverUrl,
                inviteInput = value,
                errorMessage = null
            )
        }
    }

    fun onDisplayNameChange(value: String) {
        _uiState.update { it.copy(displayName = value, errorMessage = null) }
    }

    fun onDeviceNameChange(value: String) {
        _uiState.update { it.copy(deviceName = value, errorMessage = null) }
    }

    fun onKeepLocalListsChange(keep: Boolean) {
        _uiState.update { it.copy(keepLocalLists = keep) }
    }

    fun testHealth() {
        val url = _uiState.value.serverUrl.trim()
        if (url.isEmpty()) {
            _uiState.update {
                it.copy(healthCheckMessage = "Podaj adres serwera", healthCheckSuccess = false)
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isCheckingHealth = true, healthCheckMessage = null, errorMessage = null) }
            try {
                val health = authRepository.checkHealth(url)
                _uiState.update {
                    it.copy(
                        isCheckingHealth = false,
                        healthCheckSuccess = true,
                        healthCheckMessage = "Połączono z serwerem (API ${health.apiVersion}, status: ${health.status})"
                    )
                }
            } catch (e: ApiException) {
                _uiState.update {
                    it.copy(
                        isCheckingHealth = false,
                        healthCheckSuccess = false,
                        healthCheckMessage = "Błąd serwera: ${e.message}"
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isCheckingHealth = false,
                        healthCheckSuccess = false,
                        healthCheckMessage = "Nie można połączyć z serwerem: ${e.localizedMessage ?: "błąd sieci"}"
                    )
                }
            }
        }
    }

    fun redeemAndConnect(onSuccess: () -> Unit) {
        val current = _uiState.value
        val url = current.serverUrl.trim()
        val token = InviteLinkParser.extractToken(current.inviteInput)
        if (url.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Podaj adres serwera") }
            return
        }
        if (token.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Podaj token lub link zaproszenia") }
            return
        }
        if (current.deviceName.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Podaj nazwę urządzenia") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null) }
            try {
                val keepLocal = current.hasExistingLocalData && current.keepLocalLists
                if (keepLocal) {
                    shoppingRepository.enqueueLocalDataForServerPush()
                } else {
                    shoppingRepository.clearAllLocalData()
                }

                authRepository.redeemInvite(
                    serverUrl = url,
                    rawInviteOrUri = token,
                    displayName = current.displayName,
                    deviceName = current.deviceName
                )
                if (keepLocal) {
                    shoppingRepository.enqueueLocalDataForServerPush()
                }
                syncEngine.refreshStatusForMode()
                syncEngine.syncNow()
                webSocketSyncManager.onSessionChanged()
                _uiState.update { it.copy(isSubmitting = false) }
                onSuccess()
            } catch (e: ApiException) {
                _uiState.update {
                    it.copy(isSubmitting = false, errorMessage = "${e.message} (${e.errorCode})")
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        errorMessage = "Błąd połączenia: ${e.localizedMessage ?: "nieznany błąd"}"
                    )
                }
            }
        }
    }

    class Factory(
        private val sessionPreferences: SessionPreferences,
        private val authRepository: AuthRepository,
        private val shoppingRepository: ShoppingRepository,
        private val syncEngine: SyncEngine,
        private val webSocketSyncManager: WebSocketSyncManager,
        private val initialInviteToken: String? = null
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ServerAuthViewModel(
                sessionPreferences = sessionPreferences,
                authRepository = authRepository,
                shoppingRepository = shoppingRepository,
                syncEngine = syncEngine,
                webSocketSyncManager = webSocketSyncManager,
                initialInviteToken = initialInviteToken
            ) as T
        }
    }
}
