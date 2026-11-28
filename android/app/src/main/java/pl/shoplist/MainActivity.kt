package pl.shoplist

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import pl.shoplist.core.InviteLinkParser
import pl.shoplist.data.local.AppMode
import pl.shoplist.ui.auth.ServerAuthScreen
import pl.shoplist.ui.auth.ServerAuthViewModel
import pl.shoplist.ui.lists.ShoppingListsScreen
import pl.shoplist.ui.lists.ShoppingListsViewModel
import pl.shoplist.ui.onboarding.OnboardingModeScreen
import pl.shoplist.ui.theme.ShopListTheme

class MainActivity : ComponentActivity() {

    private var pendingInviteToken by mutableStateOf<String?>(null)
    private var showServerAuthOverlay by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleIntent(intent)

        val container = (application as ShopListApp).container

        setContent {
            val session by container.sessionPreferences.state.collectAsState()

            ShopListTheme(appTheme = session.appTheme) {

                val listsViewModel: ShoppingListsViewModel = viewModel(
                    factory = ShoppingListsViewModel.Factory(
                        repository = container.shoppingRepository,
                        sessionPreferences = container.sessionPreferences,
                        authRepository = container.authRepository,
                        syncEngine = container.syncEngine,
                        syncScheduler = container.syncScheduler,
                        webSocketSyncManager = container.webSocketSyncManager
                    )
                )

                val authViewModel: ServerAuthViewModel = viewModel(
                    factory = ServerAuthViewModel.Factory(
                        sessionPreferences = container.sessionPreferences,
                        authRepository = container.authRepository,
                        shoppingRepository = container.shoppingRepository,
                        syncEngine = container.syncEngine,
                        webSocketSyncManager = container.webSocketSyncManager,
                        initialInviteToken = pendingInviteToken
                    )
                )

                LaunchedEffect(pendingInviteToken) {
                    pendingInviteToken?.let { token ->
                        authViewModel.setInviteTokenFromDeepLink(token)
                        showServerAuthOverlay = true
                    }
                }

                when {
                    showServerAuthOverlay -> {
                        ServerAuthScreen(
                            viewModel = authViewModel,
                            onBack = {
                                showServerAuthOverlay = false
                                pendingInviteToken = null
                            },
                            onConnected = {
                                showServerAuthOverlay = false
                                pendingInviteToken = null
                            }
                        )
                    }

                    session.appMode == AppMode.UNSELECTED -> {
                        OnboardingModeScreen(
                            selectedTheme = session.appTheme,
                            onSelectTheme = { theme ->
                                container.sessionPreferences.setAppTheme(theme)
                            },
                            onChooseLocalOnly = {
                                listsViewModel.chooseLocalOnlyMode()
                            },
                            onChooseServer = {
                                showServerAuthOverlay = true
                            }
                        )
                    }

                    else -> {
                        ShoppingListsScreen(
                            viewModel = listsViewModel,
                            onOpenServerAuth = {
                                showServerAuthOverlay = true
                            }
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        val data = intent?.data ?: return
        if (data.scheme == "shoplist" && data.host == "invite") {
            val token = InviteLinkParser.extractToken(data.toString())
            if (token.isNotBlank()) {
                pendingInviteToken = token
                showServerAuthOverlay = true
            }
        }
    }
}
