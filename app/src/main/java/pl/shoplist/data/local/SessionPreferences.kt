package pl.shoplist.data.local

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import pl.shoplist.data.recipes.RecipeSite
import pl.shoplist.notifications.NotificationMode
import pl.shoplist.notifications.NotificationSound
import pl.shoplist.ui.theme.AppTheme
import pl.shoplist.ui.theme.CustomThemeColors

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
    val notificationMode: NotificationMode = NotificationMode.SOUND,
    val notificationSound: NotificationSound = NotificationSound.DING,
    val customThemeColors: CustomThemeColors = CustomThemeColors(),
    val fontSizePt: Int = DEFAULT_FONT_SIZE_PT,
    val itemFontSizePt: Int = DEFAULT_ITEM_FONT_SIZE_PT,
    val quantityFontSizePt: Int = DEFAULT_QUANTITY_FONT_SIZE_PT,
    val lastSeenVersionCode: Int = 0,
    val autoUpdateCheckEnabled: Boolean = true,
    val availableUpdateVersion: String? = null,
    val availableUpdateUrl: String? = null,
    val availableUpdateNotes: String? = null,
    val dismissedUpdateVersion: String? = null,
    val lastNotifiedUpdateVersion: String? = null,
    val lastUpdateCheckAtMillis: Long = 0L,
    val smartStoreSortEnabled: Boolean = true,
    val enabledRecipeSites: Set<RecipeSite> = RecipeSite.entries.toSet(),
    val linkHandlingPromptDismissed: Boolean = false
) {
    val isAuthenticated: Boolean
        get() = appMode == AppMode.SERVER && !deviceToken.isNullOrBlank() && !tokenRevoked

    val isLocalOnly: Boolean
        get() = appMode == AppMode.LOCAL_ONLY

    companion object {
        const val DEFAULT_SERVER_URL = "http://10.0.2.2:8080"
        const val LOCAL_USER_ID = "00000000-0000-4000-8000-000000000001"
        const val LOCAL_DEVICE_ID = "00000000-0000-4000-8000-000000000002"
        const val MIN_FONT_SIZE_PT = 12
        const val MAX_FONT_SIZE_PT = 24
        const val DEFAULT_FONT_SIZE_PT = 16
        const val MIN_ITEM_FONT_SIZE_PT = 14
        const val MAX_ITEM_FONT_SIZE_PT = 28
        const val DEFAULT_ITEM_FONT_SIZE_PT = 19
        const val MIN_QUANTITY_FONT_SIZE_PT = 11
        const val MAX_QUANTITY_FONT_SIZE_PT = 22
        const val DEFAULT_QUANTITY_FONT_SIZE_PT = 15

        fun clampFontSizePt(pt: Int): Int = pt.coerceIn(MIN_FONT_SIZE_PT, MAX_FONT_SIZE_PT)
        fun clampItemFontSizePt(pt: Int): Int = pt.coerceIn(MIN_ITEM_FONT_SIZE_PT, MAX_ITEM_FONT_SIZE_PT)
        fun clampQuantityFontSizePt(pt: Int): Int = pt.coerceIn(MIN_QUANTITY_FONT_SIZE_PT, MAX_QUANTITY_FONT_SIZE_PT)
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
        val rawSound = prefs.getString(KEY_NOTIFICATION_SOUND, NotificationSound.DING.name)
        val notifSound = runCatching { NotificationSound.valueOf(rawSound ?: NotificationSound.DING.name) }
            .getOrDefault(NotificationSound.DING)
        val defaults = CustomThemeColors()
        val customTheme = CustomThemeColors(
            backgroundArgb = prefs.getLong(KEY_CUSTOM_BG, defaults.backgroundArgb),
            surfaceArgb = prefs.getLong(KEY_CUSTOM_SURFACE, defaults.surfaceArgb),
            primaryArgb = prefs.getLong(KEY_CUSTOM_PRIMARY, defaults.primaryArgb),
            textArgb = prefs.getLong(KEY_CUSTOM_TEXT, defaults.textArgb),
            secondaryArgb = prefs.getLong(KEY_CUSTOM_SECONDARY, defaults.secondaryArgb)
        )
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
            notificationMode = notifMode,
            notificationSound = notifSound,
            customThemeColors = customTheme,
            fontSizePt = SessionConfig.clampFontSizePt(
                prefs.getInt(KEY_FONT_SIZE_PT, SessionConfig.DEFAULT_FONT_SIZE_PT)
            ),
            itemFontSizePt = SessionConfig.clampItemFontSizePt(
                prefs.getInt(KEY_ITEM_FONT_SIZE_PT, SessionConfig.DEFAULT_ITEM_FONT_SIZE_PT)
            ),
            quantityFontSizePt = SessionConfig.clampQuantityFontSizePt(
                prefs.getInt(KEY_QUANTITY_FONT_SIZE_PT, SessionConfig.DEFAULT_QUANTITY_FONT_SIZE_PT)
            ),
            lastSeenVersionCode = prefs.getInt(KEY_LAST_SEEN_VERSION_CODE, 0),
            autoUpdateCheckEnabled = prefs.getBoolean(KEY_AUTO_UPDATE_CHECK_ENABLED, true),
            availableUpdateVersion = prefs.getString(KEY_AVAILABLE_UPDATE_VERSION, null),
            availableUpdateUrl = prefs.getString(KEY_AVAILABLE_UPDATE_URL, null),
            availableUpdateNotes = prefs.getString(KEY_AVAILABLE_UPDATE_NOTES, null),
            dismissedUpdateVersion = prefs.getString(KEY_DISMISSED_UPDATE_VERSION, null),
            lastNotifiedUpdateVersion = prefs.getString(KEY_LAST_NOTIFIED_UPDATE_VERSION, null),
            lastUpdateCheckAtMillis = prefs.getLong(KEY_LAST_UPDATE_CHECK_AT_MILLIS, 0L),
            smartStoreSortEnabled = prefs.getBoolean(KEY_SMART_STORE_SORT_ENABLED, true),
            enabledRecipeSites = parseEnabledRecipeSites(prefs.getString(KEY_ENABLED_RECIPE_SITES, null)),
            linkHandlingPromptDismissed = prefs.getBoolean(KEY_LINK_HANDLING_PROMPT_DISMISSED, false)
        )
    }

    private fun parseEnabledRecipeSites(raw: String?): Set<RecipeSite> {
        if (raw == null) return RecipeSite.entries.toSet()
        val parsed = raw.split(',')
            .mapNotNull { token -> runCatching { RecipeSite.valueOf(token.trim()) }.getOrNull() }
            .toSet()
        return parsed.ifEmpty { RecipeSite.entries.toSet() }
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

    fun setNotificationSound(sound: NotificationSound) {
        prefs.edit().putString(KEY_NOTIFICATION_SOUND, sound.name).apply()
        _state.value = _state.value.copy(notificationSound = sound)
    }

    fun setAppTheme(theme: AppTheme) {
        prefs.edit().putString(KEY_APP_THEME, theme.name).apply()
        _state.value = _state.value.copy(appTheme = theme)
    }

    fun setFontSizePt(fontSizePt: Int) {
        val clamped = SessionConfig.clampFontSizePt(fontSizePt)
        prefs.edit().putInt(KEY_FONT_SIZE_PT, clamped).apply()
        _state.value = _state.value.copy(fontSizePt = clamped)
    }

    fun setItemFontSizePt(fontSizePt: Int) {
        val clamped = SessionConfig.clampItemFontSizePt(fontSizePt)
        prefs.edit().putInt(KEY_ITEM_FONT_SIZE_PT, clamped).apply()
        _state.value = _state.value.copy(itemFontSizePt = clamped)
    }

    fun setQuantityFontSizePt(fontSizePt: Int) {
        val clamped = SessionConfig.clampQuantityFontSizePt(fontSizePt)
        prefs.edit().putInt(KEY_QUANTITY_FONT_SIZE_PT, clamped).apply()
        _state.value = _state.value.copy(quantityFontSizePt = clamped)
    }

    fun setCustomThemeColors(colors: CustomThemeColors, selectCustomTheme: Boolean = true) {
        val editor = prefs.edit()
            .putLong(KEY_CUSTOM_BG, colors.backgroundArgb)
            .putLong(KEY_CUSTOM_SURFACE, colors.surfaceArgb)
            .putLong(KEY_CUSTOM_PRIMARY, colors.primaryArgb)
            .putLong(KEY_CUSTOM_TEXT, colors.textArgb)
            .putLong(KEY_CUSTOM_SECONDARY, colors.secondaryArgb)
        if (selectCustomTheme) {
            editor.putString(KEY_APP_THEME, AppTheme.CUSTOM.name)
        }
        editor.apply()
        _state.value = _state.value.copy(
            customThemeColors = colors,
            appTheme = if (selectCustomTheme) AppTheme.CUSTOM else _state.value.appTheme
        )
    }

    fun markVersionSeen(versionCode: Int) {
        prefs.edit().putInt(KEY_LAST_SEEN_VERSION_CODE, versionCode).apply()
        _state.value = _state.value.copy(lastSeenVersionCode = versionCode)
    }

    fun setAutoUpdateCheckEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_UPDATE_CHECK_ENABLED, enabled).apply()
        _state.value = _state.value.copy(autoUpdateCheckEnabled = enabled)
    }

    fun setSmartStoreSortEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SMART_STORE_SORT_ENABLED, enabled).apply()
        _state.value = _state.value.copy(smartStoreSortEnabled = enabled)
    }

    fun setRecipeSiteEnabled(site: RecipeSite, enabled: Boolean) {
        val current = _state.value.enabledRecipeSites
        val next = if (enabled) {
            current + site
        } else {
            val remaining = current - site
            if (remaining.isEmpty()) return else remaining
        }
        prefs.edit().putString(KEY_ENABLED_RECIPE_SITES, next.joinToString(",") { it.name }).apply()
        _state.value = _state.value.copy(enabledRecipeSites = next)
    }

    fun recordUpdateCheckTimestamp(timestampMillis: Long) {
        prefs.edit().putLong(KEY_LAST_UPDATE_CHECK_AT_MILLIS, timestampMillis).apply()
        _state.value = _state.value.copy(lastUpdateCheckAtMillis = timestampMillis)
    }

    fun saveAvailableUpdate(
        version: String,
        url: String,
        notes: String,
        markNotified: Boolean
    ) {
        val editor = prefs.edit()
            .putString(KEY_AVAILABLE_UPDATE_VERSION, version)
            .putString(KEY_AVAILABLE_UPDATE_URL, url)
            .putString(KEY_AVAILABLE_UPDATE_NOTES, notes)
        val newNotified = if (markNotified) {
            editor.putString(KEY_LAST_NOTIFIED_UPDATE_VERSION, version)
            version
        } else {
            _state.value.lastNotifiedUpdateVersion
        }
        editor.apply()
        _state.value = _state.value.copy(
            availableUpdateVersion = version,
            availableUpdateUrl = url,
            availableUpdateNotes = notes,
            lastNotifiedUpdateVersion = newNotified
        )
    }

    fun clearAvailableUpdate() {
        prefs.edit()
            .remove(KEY_AVAILABLE_UPDATE_VERSION)
            .remove(KEY_AVAILABLE_UPDATE_URL)
            .remove(KEY_AVAILABLE_UPDATE_NOTES)
            .apply()
        _state.value = _state.value.copy(
            availableUpdateVersion = null,
            availableUpdateUrl = null,
            availableUpdateNotes = null
        )
    }

    fun dismissAvailableUpdate(version: String) {
        prefs.edit().putString(KEY_DISMISSED_UPDATE_VERSION, version).apply()
        _state.value = _state.value.copy(dismissedUpdateVersion = version)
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

    fun setLinkHandlingPromptDismissed(dismissed: Boolean) {
        prefs.edit().putBoolean(KEY_LINK_HANDLING_PROMPT_DISMISSED, dismissed).apply()
        _state.value = _state.value.copy(linkHandlingPromptDismissed = dismissed)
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
        private const val KEY_NOTIFICATION_SOUND = "notification_sound"
        private const val KEY_CUSTOM_BG = "custom_theme_bg"
        private const val KEY_CUSTOM_SURFACE = "custom_theme_surface"
        private const val KEY_CUSTOM_PRIMARY = "custom_theme_primary"
        private const val KEY_CUSTOM_TEXT = "custom_theme_text"
        private const val KEY_CUSTOM_SECONDARY = "custom_theme_secondary"
        private const val KEY_FONT_SIZE_PT = "font_size_pt"
        private const val KEY_ITEM_FONT_SIZE_PT = "item_font_size_pt"
        private const val KEY_QUANTITY_FONT_SIZE_PT = "quantity_font_size_pt"
        private const val KEY_LAST_SEEN_VERSION_CODE = "last_seen_version_code"
        private const val KEY_AUTO_UPDATE_CHECK_ENABLED = "auto_update_check_enabled"
        private const val KEY_AVAILABLE_UPDATE_VERSION = "available_update_version"
        private const val KEY_AVAILABLE_UPDATE_URL = "available_update_url"
        private const val KEY_AVAILABLE_UPDATE_NOTES = "available_update_notes"
        private const val KEY_DISMISSED_UPDATE_VERSION = "dismissed_update_version"
        private const val KEY_LAST_NOTIFIED_UPDATE_VERSION = "last_notified_update_version"
        private const val KEY_LAST_UPDATE_CHECK_AT_MILLIS = "last_update_check_at_millis"
        private const val KEY_SMART_STORE_SORT_ENABLED = "smart_store_sort_enabled"
        private const val KEY_ENABLED_RECIPE_SITES = "enabled_recipe_sites"
        private const val KEY_LINK_HANDLING_PROMPT_DISMISSED = "link_handling_prompt_dismissed"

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
