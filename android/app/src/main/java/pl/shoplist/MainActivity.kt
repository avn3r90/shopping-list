package pl.shoplist

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import pl.shoplist.core.InviteLinkParser
import pl.shoplist.data.local.AppMode
import pl.shoplist.ui.auth.ServerAuthScreen
import pl.shoplist.ui.auth.ServerAuthViewModel
import pl.shoplist.ui.lists.ShoppingListsScreen
import pl.shoplist.ui.lists.ShoppingListsViewModel
import pl.shoplist.ui.lists.ShoppingUiEvent
import pl.shoplist.ui.onboarding.OnboardingModeScreen
import pl.shoplist.ui.settings.SettingsScreen
import pl.shoplist.ui.theme.ShopListTheme

class MainActivity : ComponentActivity() {

    private var pendingInviteToken by mutableStateOf<String?>(null)
    private var showServerAuthOverlay by mutableStateOf(false)
    private var showSettingsScreen by mutableStateOf(false)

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
                        webSocketSyncManager = container.webSocketSyncManager,
                        fcmTokenManager = container.fcmTokenManager,
                        notificationHelper = container.notificationHelper
                    )
                )

                val notificationPermissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission()
                ) { _ -> }

                LaunchedEffect(session.appMode) {
                    if (session.appMode == AppMode.SERVER && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        val granted = ContextCompat.checkSelfPermission(
                            this@MainActivity,
                            Manifest.permission.POST_NOTIFICATIONS
                        ) == PackageManager.PERMISSION_GRANTED
                        if (!granted) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }
                }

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

                val listsState by listsViewModel.uiState.collectAsState()
                var createdInvite by androidx.compose.runtime.remember {
                    mutableStateOf<pl.shoplist.data.remote.dto.CreateInviteResponse?>(null)
                }

                LaunchedEffect(Unit) {
                    listsViewModel.events.collect { event ->
                        if (event is ShoppingUiEvent.InviteCreated) {
                            createdInvite = event.invite
                        }
                    }
                }

                LaunchedEffect(showServerAuthOverlay) {
                    if (showServerAuthOverlay) {
                        authViewModel.refreshContext()
                    }
                }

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
                                showSettingsScreen = false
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

                    showSettingsScreen -> {
                        SettingsScreen(
                            state = listsState,
                            hasNotificationPermission = listsViewModel.hasNotificationPermission(),
                            isFirebaseConfigured = listsViewModel.isFirebaseConfigured(),
                            createdInvite = createdInvite,
                            onDismissInviteDialog = { createdInvite = null },
                            onBack = { showSettingsScreen = false },
                            onSelectTheme = listsViewModel::setAppTheme,
                            onConnectServer = { showServerAuthOverlay = true },
                            onSwitchToLocal = listsViewModel::switchToLocalOnlyMode,
                            onReopenOnboarding = {
                                showSettingsScreen = false
                                listsViewModel.reopenOnboardingWizard()
                            },
                            onSyncNow = listsViewModel::syncNow,
                            onCreateInvite = listsViewModel::createInvite,
                            onRequestNotificationPermission = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            },
                            onTestNotification = listsViewModel::sendTestNotification
                        )
                    }

                    else -> {
                        ShoppingListsScreen(
                            viewModel = listsViewModel,
                            onOpenSettings = { showSettingsScreen = true },
                            onOpenServerAuth = { showServerAuthOverlay = true }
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
