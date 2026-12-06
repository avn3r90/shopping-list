package pl.shoplist

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import pl.shoplist.core.InviteLinkParser
import pl.shoplist.data.local.AppMode
import pl.shoplist.data.recipes.RecipeUrlValidator
import pl.shoplist.data.update.GitHubReleaseParser
import pl.shoplist.data.update.UpdateCheckResult
import pl.shoplist.ui.auth.ServerAuthScreen
import pl.shoplist.ui.auth.ServerAuthViewModel
import pl.shoplist.ui.lists.ShoppingListsScreen
import pl.shoplist.ui.lists.ShoppingListsViewModel
import pl.shoplist.ui.lists.ShoppingUiEvent
import pl.shoplist.ui.onboarding.OnboardingModeScreen
import pl.shoplist.ui.recipes.RecipeDetailScreen
import pl.shoplist.ui.recipes.RecipeSearchScreen
import pl.shoplist.ui.recipes.RecipesViewModel
import pl.shoplist.ui.settings.AboutAndLicensesScreen
import pl.shoplist.ui.settings.AppChangelog
import pl.shoplist.ui.settings.ChangelogDialog
import pl.shoplist.ui.settings.SettingsScreen
import pl.shoplist.ui.theme.ShopListTheme
import pl.shoplist.ui.theme.ThemeCreatorScreen
class MainActivity : ComponentActivity() {

    private var pendingInviteToken by mutableStateOf<String?>(null)
    private var pendingSharedRecipeUrl by mutableStateOf<String?>(null)
    private var showServerAuthOverlay by mutableStateOf(false)
    private var showSettingsScreen by mutableStateOf(false)
    private var showAboutLicensesScreen by mutableStateOf(false)
    private var showThemeCreatorScreen by mutableStateOf(false)
    private var showRecipeSearchScreen by mutableStateOf(false)
    private var showRecipeDetailScreen by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleIntent(intent)

        val container = (application as ShopListApp).container

        setContent {
            val session by container.sessionPreferences.state.collectAsState()

            ShopListTheme(
                appTheme = session.appTheme,
                customColors = session.customThemeColors,
                fontSizePt = session.fontSizePt
            ) {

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
                var bulkImportBanner by androidx.compose.runtime.remember { mutableStateOf<String?>(null) }
                val updateScope = rememberCoroutineScope()
                var isCheckingUpdates by androidx.compose.runtime.remember { mutableStateOf(false) }
                var updateCheckStatusMessage by androidx.compose.runtime.remember { mutableStateOf<String?>(null) }
                val recipesViewModel: RecipesViewModel = viewModel(
                    factory = RecipesViewModel.Factory(
                        recipeRepository = container.recipeRepository,
                        shoppingRepository = container.shoppingRepository
                    )
                )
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

                LaunchedEffect(pendingSharedRecipeUrl, session.appMode) {
                    val sharedUrl = pendingSharedRecipeUrl
                    if (sharedUrl != null && session.appMode != AppMode.UNSELECTED) {
                        pendingSharedRecipeUrl = null
                        recipesViewModel.openRecipe(
                            url = sharedUrl,
                            defaultListId = listsState.selectedList?.id,
                            openOnIngredientsTab = true
                        )
                        showRecipeDetailScreen = true
                    }
                }

                BackHandler(enabled = showSettingsScreen) {
                    showSettingsScreen = false
                }
                BackHandler(enabled = showThemeCreatorScreen) {
                    showThemeCreatorScreen = false
                }
                BackHandler(enabled = showAboutLicensesScreen) {
                    showAboutLicensesScreen = false
                }
                BackHandler(enabled = showRecipeSearchScreen) {
                    showRecipeSearchScreen = false
                }
                BackHandler(enabled = showRecipeDetailScreen) {
                    showRecipeDetailScreen = false
                    recipesViewModel.closeRecipeDetail()
                }
                BackHandler(enabled = showServerAuthOverlay) {
                    showServerAuthOverlay = false
                    pendingInviteToken = null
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

                    showRecipeDetailScreen -> {
                        RecipeDetailScreen(
                            viewModel = recipesViewModel,
                            availableLists = listsState.lists,
                            onBack = {
                                showRecipeDetailScreen = false
                                recipesViewModel.closeRecipeDetail()
                            },
                            onAddedAndDone = { count, listName ->
                                showRecipeDetailScreen = false
                                showRecipeSearchScreen = false
                                recipesViewModel.closeRecipeDetail()
                                container.soundPlayer.play()
                                bulkImportBanner = "Dodano $count składników do listy „$listName”"
                            }
                        )
                    }

                    showRecipeSearchScreen -> {
                        RecipeSearchScreen(
                            viewModel = recipesViewModel,
                            defaultListId = listsState.selectedList?.id,
                            onBack = { showRecipeSearchScreen = false },
                            onOpenDetail = { showRecipeDetailScreen = true }
                        )
                    }

                    showAboutLicensesScreen -> {
                        AboutAndLicensesScreen(
                            onBack = { showAboutLicensesScreen = false }
                        )
                    }

                    showThemeCreatorScreen -> {
                        ThemeCreatorScreen(
                            initialColors = session.customThemeColors,
                            onBack = { showThemeCreatorScreen = false },
                            onApply = { colors ->
                                listsViewModel.setCustomThemeColors(colors)
                                showThemeCreatorScreen = false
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
                            onSetFontSizePt = listsViewModel::setFontSizePt,
                            onSetItemFontSizePt = listsViewModel::setItemFontSizePt,
                            onSetQuantityFontSizePt = listsViewModel::setQuantityFontSizePt,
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
                            onTestNotification = listsViewModel::sendTestNotification,
                            onSetNotificationMode = listsViewModel::setNotificationMode,
                            onOpenThemeCreator = { showThemeCreatorScreen = true },
                            onOpenAboutAndLicenses = { showAboutLicensesScreen = true },
                            isCheckingUpdates = isCheckingUpdates,
                            updateCheckStatusMessage = updateCheckStatusMessage,
                            onToggleAutoUpdateCheck = { enabled ->
                                container.appUpdateChecker.setAutoUpdateCheckEnabled(enabled)
                            },
                            onCheckUpdatesNow = {
                                if (!isCheckingUpdates) {
                                    isCheckingUpdates = true
                                    updateCheckStatusMessage = null
                                    updateScope.launch {
                                        val res = container.appUpdateChecker.checkForUpdates(notifyUser = false)
                                        updateCheckStatusMessage = when (res) {
                                            is UpdateCheckResult.UpdateAvailable ->
                                                "Dostępna nowa wersja: v${res.update.versionName}"
                                            UpdateCheckResult.UpToDate ->
                                                "Masz już najnowszą wersję (v${BuildConfig.VERSION_NAME})"
                                            is UpdateCheckResult.Error -> res.message
                                        }
                                        isCheckingUpdates = false
                                    }
                                }
                            },
                            onDownloadUpdate = { url -> openTrustedUpdateUrl(url) },
                            onToggleSmartStoreSort = listsViewModel::setSmartStoreSortEnabled,
                            onResetLearnedRouteOrder = listsViewModel::clearLearnedRouteOrder,
                            onToggleRecipeSite = listsViewModel::setRecipeSiteEnabled
                        )
                    }

                    else -> {
                        ShoppingListsScreen(
                            viewModel = listsViewModel,
                            onOpenSettings = { showSettingsScreen = true },
                            onOpenServerAuth = { showServerAuthOverlay = true },
                            onOpenRecipes = { showRecipeSearchScreen = true },
                            soundPlayer = container.soundPlayer,
                            bulkImportMessage = bulkImportBanner,
                            onConsumeBulkImportMessage = { bulkImportBanner = null }
                        )

                        if (session.lastSeenVersionCode < BuildConfig.VERSION_CODE) {
                            ChangelogDialog(
                                title = "Co nowego w ${BuildConfig.VERSION_NAME}",
                                entries = AppChangelog.recentEntries(limit = 3),
                                confirmLabel = "OK",
                                onDismiss = {
                                    container.sessionPreferences.markVersionSeen(BuildConfig.VERSION_CODE)
                                }
                            )
                        } else {
                            val pendingVersion = session.availableUpdateVersion
                            val pendingUrl = session.availableUpdateUrl
                            if (!pendingVersion.isNullOrBlank() &&
                                !pendingUrl.isNullOrBlank() &&
                                GitHubReleaseParser.isNewerVersion(pendingVersion, BuildConfig.VERSION_NAME) &&
                                pendingVersion != session.dismissedUpdateVersion
                            ) {
                                val notes = session.availableUpdateNotes?.takeIf { it.isNotBlank() }
                                AlertDialog(
                                    onDismissRequest = {
                                        container.sessionPreferences.dismissAvailableUpdate(pendingVersion)
                                    },
                                    title = { Text("Dostępna nowa wersja v$pendingVersion") },
                                    text = {
                                        Text(
                                            text = if (notes != null) {
                                                "Aktualnie używasz v${BuildConfig.VERSION_NAME}.\n\n$notes"
                                            } else {
                                                "Aktualnie używasz v${BuildConfig.VERSION_NAME}. Możesz pobrać nową wersję z GitHuba."
                                            }
                                        )
                                    },
                                    confirmButton = {
                                        TextButton(onClick = {
                                            openTrustedUpdateUrl(pendingUrl)
                                            container.sessionPreferences.dismissAvailableUpdate(pendingVersion)
                                        }) {
                                            Text("Pobierz z GitHuba")
                                        }
                                    },
                                    dismissButton = {
                                        TextButton(onClick = {
                                            container.sessionPreferences.dismissAvailableUpdate(pendingVersion)
                                        }) {
                                            Text("Później")
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    private fun openTrustedUpdateUrl(url: String) {
        if (!GitHubReleaseParser.isTrustedGitHubUrl(url)) return
        runCatching {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent == null) return
        if (intent.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty()
            val validated = RecipeUrlValidator.validate(sharedText)
            if (validated != null) {
                pendingSharedRecipeUrl = validated.first
            } else if (sharedText.isNotBlank()) {
                android.widget.Toast.makeText(
                    this,
                    "Obsługiwane są przepisy z aniagotuje.pl, jadlonomia.com, kwestiasmaku.com oraz rozkoszny.pl",
                    android.widget.Toast.LENGTH_LONG
                ).show()
            }
            return
        }

        val data = intent.data ?: return
        if (data.scheme == "shoplist" && data.host == "invite") {
            val token = InviteLinkParser.extractToken(data.toString())
            if (token.isNotBlank()) {
                pendingInviteToken = token
                showServerAuthOverlay = true
            }
        }
    }
}
