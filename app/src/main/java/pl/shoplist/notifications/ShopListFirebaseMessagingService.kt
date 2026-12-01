package pl.shoplist.notifications

import android.util.Log
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import pl.shoplist.ShopListApp
import pl.shoplist.data.local.AppMode
import pl.shoplist.data.sync.SyncResult

class ShopListFirebaseMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        val app = applicationContext as? ShopListApp ?: return
        app.container.fcmTokenManager.onNewToken(token)
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val app = applicationContext as? ShopListApp ?: return
        val container = app.container
        val session = container.sessionPreferences.state.value

        if (session.appMode != AppMode.SERVER || session.deviceToken.isNullOrBlank() || session.tokenRevoked) {
            return
        }

        val msgType = message.data["type"]
        if (msgType != null && msgType != "sync_available") {
            return
        }

        runBlocking<Unit>(Dispatchers.IO) {
            when (val result = container.syncEngine.syncNow(silent = true)) {
                is SyncResult.Success -> Unit
                is SyncResult.RetryableFailure -> {
                    Log.d("ShopListFCM", "Sync retry scheduled after FCM: ${result.message}")
                    container.syncScheduler.enqueueWorkManagerSync()
                }
                is SyncResult.PermanentFailure -> {
                    Log.w("ShopListFCM", "Sync failed permanently after FCM: ${result.message}")
                }
            }
        }
    }
}
