package pl.shoplist.data.local

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class SessionConfig(
    val serverUrl: String = DEFAULT_SERVER_URL,
    val deviceToken: String? = null,
    val userId: String = MOCK_USER_ID,
    val deviceId: String = MOCK_DEVICE_ID,
    val displayName: String = "Ania",
    val role: String = "member",
    val activeListId: String? = null
) {
    val isAuthenticated: Boolean
        get() = !deviceToken.isNullOrBlank()

    companion object {
        const val DEFAULT_SERVER_URL = "http://10.0.2.2:8080"
        const val MOCK_USER_ID = "22222222-2222-4222-8222-222222222222"
        const val MOCK_DEVICE_ID = "33333333-3333-4333-8333-333333333333"
    }
}

class SessionPreferences(context: Context) {
    private val prefs = context.getSharedPreferences("shoplist_session", Context.MODE_PRIVATE)
    private val _state = MutableStateFlow(load())
    val state: StateFlow<SessionConfig> = _state.asStateFlow()

    private fun load(): SessionConfig = SessionConfig(
        serverUrl = prefs.getString(KEY_SERVER_URL, SessionConfig.DEFAULT_SERVER_URL)
            ?: SessionConfig.DEFAULT_SERVER_URL,
        deviceToken = prefs.getString(KEY_DEVICE_TOKEN, null),
        userId = prefs.getString(KEY_USER_ID, SessionConfig.MOCK_USER_ID)
            ?: SessionConfig.MOCK_USER_ID,
        deviceId = prefs.getString(KEY_DEVICE_ID, SessionConfig.MOCK_DEVICE_ID)
            ?: SessionConfig.MOCK_DEVICE_ID,
        displayName = prefs.getString(KEY_DISPLAY_NAME, "Ania") ?: "Ania",
        role = prefs.getString(KEY_ROLE, "member") ?: "member",
        activeListId = prefs.getString(KEY_ACTIVE_LIST_ID, null)
    )

    fun updateServerUrl(url: String) {
        val normalized = url.trim().trimEnd('/')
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
        val normalized = serverUrl.trim().trimEnd('/')
        prefs.edit()
            .putString(KEY_SERVER_URL, normalized)
            .putString(KEY_DEVICE_TOKEN, deviceToken)
            .putString(KEY_USER_ID, userId)
            .putString(KEY_DEVICE_ID, deviceId)
            .putString(KEY_DISPLAY_NAME, displayName)
            .putString(KEY_ROLE, role)
            .apply()
        _state.value = _state.value.copy(
            serverUrl = normalized,
            deviceToken = deviceToken,
            userId = userId,
            deviceId = deviceId,
            displayName = displayName,
            role = role
        )
    }

    fun clearAuthSession() {
        prefs.edit()
            .remove(KEY_DEVICE_TOKEN)
            .putString(KEY_USER_ID, SessionConfig.MOCK_USER_ID)
            .putString(KEY_DEVICE_ID, SessionConfig.MOCK_DEVICE_ID)
            .putString(KEY_DISPLAY_NAME, "Ania")
            .putString(KEY_ROLE, "member")
            .apply()
        _state.value = load()
    }

    private companion object {
        const val KEY_SERVER_URL = "server_url"
        const val KEY_DEVICE_TOKEN = "device_token"
        const val KEY_USER_ID = "user_id"
        const val KEY_DEVICE_ID = "device_id"
        const val KEY_DISPLAY_NAME = "display_name"
        const val KEY_ROLE = "role"
        const val KEY_ACTIVE_LIST_ID = "active_list_id"
    }
}
