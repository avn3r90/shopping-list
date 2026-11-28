package pl.shoplist.data.local

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import pl.shoplist.notifications.NotificationMode
import pl.shoplist.ui.theme.AppTheme

enum class AppMode {
    UNSELECTED,
    LOCAL_ONLY,
    SERVER
}

data class SessionConfig(
    val appMode: AppMode = AppMode.UNSELECTED,
    val appTheme: AppTheme = AppTheme.DARK,
    val serverUrl: String = DEFAULT_SERVER_URL,
    val deviceToken: String? = null,
    val userId: String = LOCAL_USER_ID,
    val deviceId: String = LOCAL_DEVICE_ID,
    val displayName: String = "Ja",
    val role: String = "member",
    val activeListId: String? = null,
    val tokenRevoked: Boolean = false,
    val lastFcmToken: String? = null,
    val fcmTokenSynced: Boolean = false,
    val notificationMode: NotificationMode = NotificationMode.SOUND
) {
    val isAuthenticated: Boolean
        get() = appMode == AppMode.SERVER && !deviceToken.isNullOrBlank() && !tokenRevoked

    val isLocalOnly: Boolean
        get() = appMode == AppMode.LOCAL_ONLY

    companion object {
        const val DEFAULT_SERVER_URL = "http://10.0.2.2:8080"
        const val LOCAL_USER_ID = "00000000-0000-4000-8000-000000000001"
        const val LOCAL_DEVICE_ID = "00000000-0000-4000-8000-000000000002"
    }
}

class SessionPreferences(context: Context) {
    private val prefs = context.getSharedPreferences("shoplist_session", Context.MODE_PRIVATE)
    private val _state = MutableStateFlow(load())
    val state: StateFlow<SessionConfig> = _state.asStateFlow()

    private fun load(): SessionConfig {
        val rawMode = prefs.getString(KEY_APP_MODE, AppMode.UNSELECTED.name)
        val mode = runCatching { AppMode.valueOf(rawMode ?: AppMode.UNSELECTED.name) }
            .getOrDefault(AppMode.UNSELECTED)
        val rawTheme = prefs.getString(KEY_APP_THEME, AppTheme.DARK.name)
        val theme = runCatching { AppTheme.valueOf(rawTheme ?: AppTheme.DARK.name) }
            .getOrDefault(AppTheme.DARK)
        val rawMode2 = prefs.getString(KEY_NOTIFICATION_MODE, NotificationMode.SOUND.name)
        val notifMode = runCatching { NotificationMode.valueOf(rawMode2 ?: NotificationMode.SOUND.name) }
            .getOrDefault(NotificationMode.SOUND)
        return SessionConfig(
            appMode = mode,
            appTheme = theme,
            serverUrl = prefs.getString(KEY_SERVER_URL, SessionConfig.DEFAULT_SERVER_URL)
                ?: SessionConfig.DEFAULT_SERVER_URL,
            deviceToken = prefs.getString(KEY_DEVICE_TOKEN, null),
            userId = prefs.getString(KEY_USER_ID, SessionConfig.LOCAL_USER_ID)
                ?: SessionConfig.LOCAL_USER_ID,
            deviceId = prefs.getString(KEY_DEVICE_ID, SessionConfig.LOCAL_DEVICE_ID)
                ?: SessionConfig.LOCAL_DEVICE_ID,
            displayName = prefs.getString(KEY_DISPLAY_NAME, "Ja") ?: "Ja",
            role = prefs.getString(KEY_ROLE, "member") ?: "member",
            activeListId = prefs.getString(KEY_ACTIVE_LIST_ID, null),
            tokenRevoked = prefs.getBoolean(KEY_TOKEN_REVOKED, false),
            lastFcmToken = prefs.getString(KEY_LAST_FCM_TOKEN, null),
            fcmTokenSynced = prefs.getBoolean(KEY_FCM_TOKEN_SYNCED, false),
            notificationMode = notifMode
        )
    }

    fun saveFcmTokenState(token: String?, synced: Boolean) {
        prefs.edit()
            .putString(KEY_LAST_FCM_TOKEN, token)
            .putBoolean(KEY_FCM_TOKEN_SYNCED, synced)
            .apply()
        _state.value = _state.value.copy(lastFcmToken = token, fcmTokenSynced = synced)
    }

    fun setNotificationMode(mode: NotificationMode) {
        prefs.edit().putString(KEY_NOTIFICATION_MODE, mode.name).apply()
        _state.value = _state.value.copy(notificationMode = mode)
    }

    fun setAppTheme(theme: AppTheme) {
        prefs.edit().putString(KEY_APP_THEME, theme.name).apply()
        _state.value = _state.value.copy(appTheme = theme)
    }

    fun selectLocalOnlyMode() {
        prefs.edit()
            .putString(KEY_APP_MODE, AppMode.LOCAL_ONLY.name)
            .remove(KEY_DEVICE_TOKEN)
            .putString(KEY_USER_ID, SessionConfig.LOCAL_USER_ID)
            .putString(KEY_DEVICE_ID, SessionConfig.LOCAL_DEVICE_ID)
            .putString(KEY_DISPLAY_NAME, "Ja")
            .putString(KEY_ROLE, "member")
            .putBoolean(KEY_TOKEN_REVOKED, false)
            .apply()
        _state.value = load()
    }

    fun resetModeToUnselected() {
        prefs.edit()
            .putString(KEY_APP_MODE, AppMode.UNSELECTED.name)
            .apply()
        _state.value = load()
    }

    fun updateServerUrl(url: String) {
        val normalized = normalizeServerUrl(url)
        prefs.edit().putString(KEY_SERVER_URL, normalized).apply()
        _state.value = _state.value.copy(serverUrl = normalized)
    }

    fun setActiveListId(listId: String?) {
        prefs.edit().putString(KEY_ACTIVE_LIST_ID, listId).apply()
        _state.value = _state.value.copy(activeListId = listId)
    }

    fun saveAuthSession(
        serverUrl: String,
        deviceToken: String,
        userId: String,
        deviceId: String,
        displayName: String,
        role: String
    ) {
        val normalized = normalizeServerUrl(serverUrl)
        prefs.edit()
            .putString(KEY_APP_MODE, AppMode.SERVER.name)
            .putString(KEY_SERVER_URL, normalized)
            .putString(KEY_DEVICE_TOKEN, deviceToken)
            .putString(KEY_USER_ID, userId)
            .putString(KEY_DEVICE_ID, deviceId)
            .putString(KEY_DISPLAY_NAME, displayName)
            .putString(KEY_ROLE, role)
            .putBoolean(KEY_TOKEN_REVOKED, false)
            .apply()
        _state.value = load()
    }

    fun markTokenRevoked() {
        prefs.edit()
            .putBoolean(KEY_TOKEN_REVOKED, true)
            .remove(KEY_DEVICE_TOKEN)
            .apply()
        _state.value = load()
    }

    fun clearAuthAndSelectMode(mode: AppMode) {
        prefs.edit()
            .putString(KEY_APP_MODE, mode.name)
            .remove(KEY_DEVICE_TOKEN)
            .putString(KEY_USER_ID, SessionConfig.LOCAL_USER_ID)
            .putString(KEY_DEVICE_ID, SessionConfig.LOCAL_DEVICE_ID)
            .putString(KEY_DISPLAY_NAME, "Ja")
            .putString(KEY_ROLE, "member")
            .putBoolean(KEY_TOKEN_REVOKED, false)
            .apply()
        _state.value = load()
    }

    companion object {
        private const val KEY_APP_MODE = "app_mode"
        private const val KEY_APP_THEME = "app_theme"
        private const val KEY_SERVER_URL = "server_url"
        private const val KEY_DEVICE_TOKEN = "device_token"
        private const val KEY_USER_ID = "user_id"
        private const val KEY_DEVICE_ID = "device_id"
        private const val KEY_DISPLAY_NAME = "display_name"
        private const val KEY_ROLE = "role"
        private const val KEY_ACTIVE_LIST_ID = "active_list_id"
        private const val KEY_TOKEN_REVOKED = "token_revoked"
        private const val KEY_LAST_FCM_TOKEN = "last_fcm_token"
        private const val KEY_FCM_TOKEN_SYNCED = "fcm_token_synced"
        private const val KEY_NOTIFICATION_MODE = "notification_mode"

        fun normalizeServerUrl(raw: String): String {
            val trimmed = raw.trim().trimEnd('/')
            if (trimmed.isEmpty()) return ""
            return if (trimmed.startsWith("http://", ignoreCase = true) ||
                trimmed.startsWith("https://", ignoreCase = true)
            ) {
                trimmed
            } else {
                "https://$trimmed"
            }
        }
    }
}
