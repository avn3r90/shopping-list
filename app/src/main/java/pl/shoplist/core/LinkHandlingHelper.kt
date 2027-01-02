package pl.shoplist.core

import android.content.Context
import android.content.Intent
import android.content.pm.verify.domain.DomainVerificationManager
import android.net.Uri
import android.os.Build
import android.provider.Settings

object LinkHandlingHelper {
    fun requiresManualLinkHandlingSetup(): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    fun isLinkHandlingEnabled(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        return runCatching {
            val manager = context.getSystemService(DomainVerificationManager::class.java)
                ?: return true
            val userState = manager.getDomainVerificationUserState(context.packageName)
                ?: return true
            userState.isLinkHandlingAllowed
        }.getOrDefault(true)
    }

    fun createOpenByDefaultSettingsIntent(context: Context): Intent {
        val action = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Settings.ACTION_APP_OPEN_BY_DEFAULT_SETTINGS
        } else {
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS
        }
        return Intent(action, Uri.parse("package:${context.packageName}"))
    }
}
