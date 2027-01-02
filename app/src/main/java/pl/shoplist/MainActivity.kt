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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import pl.shoplist.core.InviteLinkParser
import pl.shoplist.core.LinkHandlingHelper
import pl.shoplist.data.local.AppMode
import pl.shoplist.data.recipes.RecipeUrlValidator
import pl.shoplist.data.update.GitHubReleaseParser
import pl.shoplist.data.update.UpdateCheckResult
import pl.shoplist.data.update.UpdateDownloadState
import java.io.File
import java.util.Locale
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
                var updateDownloadState by androidx.compose.runtime.remember {
                    mutableStateOf<UpdateDownloadState>(UpdateDownloadState.Idle)
                }

                fun launchApkInstall(apkFile: File) {
                    if (container.appUpdateChecker.canRequestPackageInstalls()) {
                        runCatching {
                            startActivity(container.appUpdateChecker.createInstallIntent(apkFile))
                        }
                    } else {
                        android.widget.Toast.makeText(
                            this@MainActivity,
                            "Włącz „Zezwól z tego źródła” i wróć, aby zainstalować aktualizację",
                            android.widget.Toast.LENGTH_LONG
                        ).show()
                        runCatching {
                            startActivity(container.appUpdateChecker.createUnknownSourcesSettingsIntent())
                        }
                    }
                }

                fun startInAppUpdate(versionName: String, url: String) {
                    if (!url.lowercase(Locale.ROOT).endsWith(".apk")) {
                        openTrustedUpdateUrl(url)
                        return
                    }
                    if (updateDownloadState is UpdateDownloadState.Downloading) return
                    updateDownloadState = UpdateDownloadState.Downloading(null)
                    updateScope.launch {
                        val result = container.appUpdateChecker.downloadApk(
                            url = url,
                            versionName = versionName,
                            onProgress = { pct ->
                                updateDownloadState = UpdateDownloadState.Downloading(pct)
                            }
                        )
                        result.onSuccess { file ->
                            updateDownloadState = UpdateDownloadState.ReadyToInstall(file, versionName)
                            launchApkInstall(file)
                        }.onFailure { err ->
                            updateDownloadState = UpdateDownloadState.Error(
                                err.localizedMessage ?: "Błąd pobierania aktualizacji"
                            )
                        }
                    }
                }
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
                            onSetNotificationSound = { sound ->
                                listsViewModel.setNotificationSound(sound)
                                container.soundPlayer.playPreview(sound)
                            },
                            onOpenThemeCreator = { showThemeCreatorScreen = true },
                            onOpenAboutAndLicenses = { showAboutLicensesScreen = true },
                            isCheckingUpdates = isCheckingUpdates,
                            updateCheckStatusMessage = updateCheckStatusMessage,
                            updateDownloadState = updateDownloadState,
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
                            onDownloadUpdate = { ver, url -> startInAppUpdate(ver, url) },
                            onInstallReadyApk = { file -> launchApkInstall(file) },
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
                            val lifecycleOwner = LocalLifecycleOwner.current
                            var linkHandlingEnabled by remember {
                                mutableStateOf(LinkHandlingHelper.isLinkHandlingEnabled(this@MainActivity))
                            }
                            DisposableEffect(lifecycleOwner) {
                                val observer = LifecycleEventObserver { _, event ->
                                    if (event == Lifecycle.Event.ON_RESUME) {
                                        linkHandlingEnabled = LinkHandlingHelper.isLinkHandlingEnabled(this@MainActivity)
                                    }
                                }
                                lifecycleOwner.lifecycle.addObserver(observer)
                                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
                            }

                            val shouldPromptLinkHandling = session.appMode == AppMode.SERVER &&
                                LinkHandlingHelper.requiresManualLinkHandlingSetup() &&
                                !linkHandlingEnabled &&
                                !session.linkHandlingPromptDismissed

                            val pendingVersion = session.availableUpdateVersion
                            val pendingUrl = session.availableUpdateUrl
                            if (shouldPromptLinkHandling) {
                                AlertDialog(
                                    onDismissRequest = {},
                                    title = { Text("Włącz obsługę linków zaproszeń") },
                                    text = {
                                        Text(
                                            "Korzystasz z własnego serwera (self-hosted). Aby klikalne linki zaproszeń otwierały się bezpośrednio w aplikacji, przejdź do ustawień i włącz „Otwieraj obsługiwane linki”."
                                        )
                                    },
                                    confirmButton = {
                                        TextButton(
                                            onClick = {
                                                runCatching {
                                                    startActivity(
                                                        LinkHandlingHelper.createOpenByDefaultSettingsIntent(this@MainActivity)
                                                    )
                                                }
                                            }
                                        ) {
                                            Text("Otwórz ustawienia")
                                        }
                                    },
                                    dismissButton = {
                                        TextButton(
                                            onClick = {
                                                container.sessionPreferences.setLinkHandlingPromptDismissed(true)
                                            }
                                        ) {
                                            Text("Pomiń")
                                        }
                                    }
                                )
                            } else if (!pendingVersion.isNullOrBlank() &&
                                !pendingUrl.isNullOrBlank() &&
                                GitHubReleaseParser.isNewerVersion(pendingVersion, BuildConfig.VERSION_NAME) &&
                                pendingVersion != session.dismissedUpdateVersion
                            ) {
                                val notes = session.availableUpdateNotes?.takeIf { it.isNotBlank() }
                                val dlState = updateDownloadState
                                AlertDialog(
                                    onDismissRequest = {
                                        if (dlState !is UpdateDownloadState.Downloading) {
                                            container.sessionPreferences.dismissAvailableUpdate(pendingVersion)
                                        }
                                    },
                                    title = { Text("Dostępna nowa wersja v$pendingVersion") },
                                    text = {
                                        Column {
                                            Text(
                                                text = if (notes != null) {
                                                    "Aktualnie używasz v${BuildConfig.VERSION_NAME}.\n\n$notes"
                                                } else {
                                                    "Aktualnie używasz v${BuildConfig.VERSION_NAME}. Możesz pobrać i zainstalować aktualizację bezpośrednio w aplikacji."
                                                }
                                            )
                                            if (dlState is UpdateDownloadState.Downloading) {
                                                Spacer(modifier = Modifier.height(12.dp))
                                                val pct = dlState.progressPercent
                                                if (pct != null) {
                                                    LinearProgressIndicator(
                                                        progress = { pct / 100f },
                                                        modifier = Modifier.fillMaxWidth()
                                                    )
                                                    Spacer(modifier = Modifier.height(4.dp))
                                                    Text("Pobieranie: $pct%")
                                                } else {
                                                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                                                    Spacer(modifier = Modifier.height(4.dp))
                                                    Text("Pobieranie...")
                                                }
                                            } else if (dlState is UpdateDownloadState.Error) {
                                                Spacer(modifier = Modifier.height(8.dp))
                                                Text(dlState.message)
                                            }
                                        }
                                    },
                                    confirmButton = {
                                        when (dlState) {
                                            is UpdateDownloadState.Downloading -> {
                                                TextButton(onClick = {}, enabled = false) {
                                                    Text("Pobieranie...")
                                                }
                                            }
                                            is UpdateDownloadState.ReadyToInstall -> {
                                                TextButton(onClick = { launchApkInstall(dlState.apkFile) }) {
                                                    Text("Zainstaluj")
                                                }
                                            }
                                            else -> {
                                                val isDirectApk = pendingUrl.lowercase(Locale.ROOT).endsWith(".apk")
                                                TextButton(onClick = {
                                                    startInAppUpdate(pendingVersion, pendingUrl)
                                                }) {
                                                    Text(if (isDirectApk) "Pobierz i zainstaluj" else "Otwórz na GitHubie")
                                                }
                                            }
                                        }
                                    },
                                    dismissButton = {
                                        if (dlState !is UpdateDownloadState.Downloading) {
                                            TextButton(onClick = {
                                                container.sessionPreferences.dismissAvailableUpdate(pendingVersion)
                                            }) {
                                                Text("Później")
                                            }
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
        val parsed = InviteLinkParser.parse(data.toString())
        val isInviteUri = (data.scheme == "shoplist" && data.host == "invite") ||
            ((data.scheme == "http" || data.scheme == "https") &&
                data.path.orEmpty().startsWith("/invite") &&
                parsed.token.isNotBlank())
        if (isInviteUri && parsed.token.isNotBlank()) {
            pendingInviteToken = data.toString()
            showServerAuthOverlay = true
        }
    }
}
