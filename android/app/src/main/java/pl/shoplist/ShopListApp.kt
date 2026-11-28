package pl.shoplist

import android.app.Application
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import pl.shoplist.data.local.AppDatabase
import pl.shoplist.data.local.SessionPreferences
import pl.shoplist.data.repository.RoomShoppingRepository
import pl.shoplist.data.repository.ShoppingRepository

class AppContainer(application: Application) {
    val database: AppDatabase = AppDatabase.create(application)
    val sessionPreferences: SessionPreferences = SessionPreferences(application)
    val shoppingRepository: ShoppingRepository = RoomShoppingRepository(database, sessionPreferences)
}

class ShopListApp : Application() {
    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        appScope.launch {
            container.shoppingRepository.seedMockDataIfEmpty()
        }
    }
}
