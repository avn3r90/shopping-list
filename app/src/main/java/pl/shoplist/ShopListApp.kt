package pl.shoplist

import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import pl.shoplist.data.local.AppDatabase
import pl.shoplist.data.local.AppMode
import pl.shoplist.data.local.SessionPreferences
import pl.shoplist.data.remote.ApiClientFactory
import pl.shoplist.data.remote.AuthRepository
import pl.shoplist.data.recipes.RecipeRepository
import pl.shoplist.data.repository.RoomShoppingRepository
import pl.shoplist.data.repository.ShoppingRepository
import pl.shoplist.data.sync.SyncEngine
import pl.shoplist.data.sync.SyncScheduler
import pl.shoplist.data.sync.WebSocketSyncManager
import pl.shoplist.data.update.AppUpdateChecker
import pl.shoplist.notifications.FcmTokenManager
import pl.shoplist.notifications.NotificationHelper
import pl.shoplist.notifications.SoundPlayer

class AppContainer(application: Application) {
    val database: AppDatabase by lazy { AppDatabase.create(application) }
    val sessionPreferences: SessionPreferences by lazy { SessionPreferences(application) }
    val apiClientFactory: ApiClientFactory by lazy { ApiClientFactory(sessionPreferences) }
    val recipeRepository: RecipeRepository by lazy {
        RecipeRepository(sessionPreferences, apiClientFactory)
    }
    val notificationHelper: NotificationHelper by lazy {
        NotificationHelper(application, database.memberDao(), sessionPreferences)
    }
    val appUpdateChecker: AppUpdateChecker by lazy {
        AppUpdateChecker(application, sessionPreferences, notificationHelper)
    }
    val soundPlayer: SoundPlayer by lazy { SoundPlayer(application, sessionPreferences) }
    val fcmTokenManager: FcmTokenManager by lazy {
        FcmTokenManager(application, sessionPreferences, apiClientFactory)
    }
    val authRepository: AuthRepository by lazy {
        AuthRepository(
            apiClientFactory = apiClientFactory,
            sessionPreferences = sessionPreferences,
            fcmTokenProvider = { fcmTokenManager.getCurrentTokenOrNull() }
        )
    }
    val syncEngine: SyncEngine by lazy {
        SyncEngine(
            db = database,
            sessionPreferences = sessionPreferences,
            apiClientFactory = apiClientFactory,
            onRemoteChangesDetected = { changes, myDeviceId ->
                notificationHelper.notifyRemoteChanges(changes, myDeviceId)
            }
        )
    }
    val syncScheduler: SyncScheduler by lazy { SyncScheduler(application, sessionPreferences, syncEngine) }
    val webSocketSyncManager: WebSocketSyncManager by lazy {
        WebSocketSyncManager(
            sessionPreferences = sessionPreferences,
            apiClientFactory = apiClientFactory,
            syncEngine = syncEngine
        )
    }
    val shoppingRepository: ShoppingRepository by lazy {
        RoomShoppingRepository(
            db = database,
            sessionPreferences = sessionPreferences,
            onLocalMutationRecorded = { syncScheduler.scheduleDebouncedSync() }
        )
    }
}

class ShopListApp : Application() {
    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        CrashHandler.install(this)
        container = AppContainer(this)
        runCatching { container.notificationHelper.ensureChannel() }
        runCatching { container.appUpdateChecker.ensurePeriodicUpdateCheck() }

        runCatching {
            ProcessLifecycleOwner.get().lifecycle.addObserver(object : DefaultLifecycleObserver {
                override fun onStart(owner: LifecycleOwner) {
                    container.syncScheduler.onForeground()
                    val mode = container.sessionPreferences.state.value.appMode
                    if (mode == AppMode.SERVER) {
                        container.webSocketSyncManager.onForeground()
                        container.fcmTokenManager.syncTokenIfNeeded()
                        container.syncScheduler.ensurePeriodicBackgroundSync()
                    } else if (mode == AppMode.LOCAL_ONLY) {
                        appScope.launch {
                            container.shoppingRepository.cleanupExpiredLocalLists()
                        }
                    }
                }

                override fun onStop(owner: LifecycleOwner) {
                    container.syncScheduler.onBackground()
                    container.webSocketSyncManager.onBackground()
                }
            })
        }

        registerNetworkObserver()

        appScope.launch {
            if (container.sessionPreferences.state.value.appMode == AppMode.LOCAL_ONLY) {
                container.shoppingRepository.cleanupExpiredLocalLists()
            }
        }
    }

    private fun registerNetworkObserver() {
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        runCatching {
            cm.registerNetworkCallback(request, object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    if (container.sessionPreferences.state.value.appMode == AppMode.SERVER) {
                        container.syncScheduler.triggerImmediateSync()
                        container.webSocketSyncManager.onSessionChanged()
                        container.fcmTokenManager.syncTokenIfNeeded()
                    }
                }
            })
        }
    }
}
