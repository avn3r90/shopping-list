package pl.shoplist.ui.settings

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlin.math.roundToInt
import pl.shoplist.BuildConfig
import pl.shoplist.core.InviteLinkParser
import pl.shoplist.core.LinkHandlingHelper
import pl.shoplist.core.QrCodeHelper
import pl.shoplist.data.local.AppMode
import pl.shoplist.data.local.SessionConfig
import pl.shoplist.data.recipes.RecipeSite
import pl.shoplist.data.remote.dto.CreateInviteResponse
import pl.shoplist.data.sync.SyncStatus
import pl.shoplist.data.sync.WsConnectionState
import pl.shoplist.data.update.GitHubReleaseParser
import pl.shoplist.data.update.UpdateDownloadState
import pl.shoplist.notifications.NotificationMode
import pl.shoplist.notifications.NotificationSound
import pl.shoplist.ui.lists.ShoppingListsUiState
import pl.shoplist.ui.theme.AppTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    state: ShoppingListsUiState,
    hasNotificationPermission: Boolean,
    isFirebaseConfigured: Boolean,
    createdInvite: CreateInviteResponse?,
    onDismissInviteDialog: () -> Unit,
    onBack: () -> Unit,
    onSelectTheme: (AppTheme) -> Unit,
    onSetFontSizePt: (Int) -> Unit = {},
    onSetItemFontSizePt: (Int) -> Unit = {},
    onSetQuantityFontSizePt: (Int) -> Unit = {},
    onConnectServer: () -> Unit,
    onSwitchToLocal: () -> Unit,
    onReopenOnboarding: () -> Unit,
    onSyncNow: () -> Unit,
    onCreateInvite: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onTestNotification: () -> Unit,
    onSetNotificationMode: (NotificationMode) -> Unit = {},
    onSetNotificationSound: (NotificationSound) -> Unit = {},
    onOpenThemeCreator: () -> Unit = {},
    onOpenAboutAndLicenses: () -> Unit = {},
    isCheckingUpdates: Boolean = false,
    updateCheckStatusMessage: String? = null,
    updateDownloadState: UpdateDownloadState = UpdateDownloadState.Idle,
    onToggleAutoUpdateCheck: (Boolean) -> Unit = {},
    onCheckUpdatesNow: () -> Unit = {},
    onDownloadUpdate: (version: String, url: String) -> Unit = { _, _ -> },
    onInstallReadyApk: (java.io.File) -> Unit = {},
    onToggleSmartStoreSort: (Boolean) -> Unit = {},
    onResetLearnedRouteOrder: () -> Unit = {},
    onToggleRecipeSite: (RecipeSite, Boolean) -> Unit = { _, _ -> }
) {
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var showChangelog by remember { mutableStateOf(false) }
    var expandedSection by rememberSaveable { mutableStateOf<String?>(null) }
    fun toggleSection(key: String) {
        expandedSection = if (expandedSection == key) null else key
    }
    var linkHandlingEnabled by remember {
        mutableStateOf(LinkHandlingHelper.isLinkHandlingEnabled(context))
    }
    androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                linkHandlingEnabled = LinkHandlingHelper.isLinkHandlingEnabled(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Wróć"
                        )
                    }
                },
                title = { Text("Ustawienia") }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Tryb pracy i serwer — zawsze na samej górze
            CollapsibleSettingsCard(
                icon = if (state.session.appMode == AppMode.SERVER) {
                    Icons.Default.CloudSync
                } else {
                    Icons.Default.PhoneAndroid
                },
                title = if (state.session.appMode == AppMode.SERVER) {
                    "Tryb pracy: Własny serwer"
                } else {
                    "Tryb pracy: Lokalny (bez serwera)"
                },
                subtitle = if (state.session.appMode == AppMode.SERVER) {
                    "${state.session.displayName} • v${state.lastSyncedVersion}"
                } else {
                    "Dane zapisywane wyłącznie lokalnie"
                },
                expanded = expandedSection == "server",
                onToggle = { toggleSection("server") }
            ) {

                    if (state.session.appMode == AppMode.LOCAL_ONLY) {
                        Text(
                            text = "Wszystkie listy i produkty zapisywane są lokalnie na urządzeniu. Możesz w każdej chwili połączyć się z własnym serwerem.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = onConnectServer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Połącz z własnym serwerem")
                        }
                    } else {
                        Text(
                            text = "Serwer: ${state.session.serverUrl}\nUżytkownik: ${state.session.displayName} (${state.session.role})\nWersja sync: v${state.lastSyncedVersion}\nWebSocket: ${
                                when (state.wsState) {
                                    WsConnectionState.CONNECTED -> "połączono"
                                    WsConnectionState.CONNECTING -> "łączenie..."
                                    WsConnectionState.DISCONNECTED -> "rozłączono"
                                }
                            }",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (state.syncStatus is SyncStatus.Error) {
                            Text(
                                text = "Ostatni błąd: ${state.syncStatus.message}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        Button(
                            onClick = onSyncNow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Synchronizuj teraz")
                        }
                        OutlinedButton(
                            onClick = onCreateInvite,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Utwórz zaproszenie dla domownika")
                        }
                        if (LinkHandlingHelper.requiresManualLinkHandlingSetup()) {
                            OutlinedButton(
                                onClick = {
                                    runCatching {
                                        context.startActivity(
                                            LinkHandlingHelper.createOpenByDefaultSettingsIntent(context)
                                        )
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    if (linkHandlingEnabled) {
                                        "Obsługa linków zaproszeń: Włączona"
                                    } else {
                                        "Włącz obsługę linków zaproszeń"
                                    }
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = onConnectServer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Zmień serwer / zaloguj ponownie")
                        }
                        TextButton(
                            onClick = onSwitchToLocal,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Przełącz na tryb lokalny (bez serwera)")
                        }
                    }

                    TextButton(
                        onClick = onReopenOnboarding,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Default.RestartAlt,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Uruchom kreator startowy ponownie")
                    }
            }

            // 2. Motyw kolorystyczny
            CollapsibleSettingsCard(
                icon = Icons.Default.Palette,
                title = "Motyw i rozmiar tekstu",
                subtitle = "${state.session.appTheme.label} • ${state.session.fontSizePt} pt",
                expanded = expandedSection == "theme",
                onToggle = { toggleSection("theme") }
            ) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(AppTheme.entries) { theme ->
                            FilterChip(
                                selected = theme == state.session.appTheme,
                                onClick = { onSelectTheme(theme) },
                                label = { Text(theme.label) }
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = onOpenThemeCreator,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Otwórz kreator własnego motywu")
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                    FontSizeSliderControl(
                        label = "Rozmiar fontu interfejsu",
                        valuePt = state.session.fontSizePt,
                        minPt = SessionConfig.MIN_FONT_SIZE_PT,
                        maxPt = SessionConfig.MAX_FONT_SIZE_PT,
                        defaultPt = SessionConfig.DEFAULT_FONT_SIZE_PT,
                        previewText = "Tekst w interfejsie",
                        onValueChange = onSetFontSizePt
                    )

                    HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))

                    FontSizeSliderControl(
                        label = "Rozmiar nazwy produktu",
                        valuePt = state.session.itemFontSizePt,
                        minPt = SessionConfig.MIN_ITEM_FONT_SIZE_PT,
                        maxPt = SessionConfig.MAX_ITEM_FONT_SIZE_PT,
                        defaultPt = SessionConfig.DEFAULT_ITEM_FONT_SIZE_PT,
                        previewText = "Mleko owsiane",
                        previewSp = state.session.itemFontSizePt,
                        onValueChange = onSetItemFontSizePt
                    )

                    HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))

                    FontSizeSliderControl(
                        label = "Rozmiar ilości produktu",
                        valuePt = state.session.quantityFontSizePt,
                        minPt = SessionConfig.MIN_QUANTITY_FONT_SIZE_PT,
                        maxPt = SessionConfig.MAX_QUANTITY_FONT_SIZE_PT,
                        defaultPt = SessionConfig.DEFAULT_QUANTITY_FONT_SIZE_PT,
                        previewText = "2 opakowania • 1 l",
                        previewSp = state.session.quantityFontSizePt,
                        onValueChange = onSetQuantityFontSizePt
                    )
            }

            // 3. Powiadomienia i FCM
            CollapsibleSettingsCard(
                icon = Icons.Default.Notifications,
                title = "Powiadomienia i FCM",
                subtitle = "${state.session.notificationMode.label} • ${state.session.notificationSound.label}",
                expanded = expandedSection == "notifications",
                onToggle = { toggleSection("notifications") }
            ) {

                    Text(
                        text = "Tryb powiadomień i sygnałów listy",
                        style = MaterialTheme.typography.labelLarge
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(NotificationMode.entries) { mode ->
                            FilterChip(
                                selected = mode == state.session.notificationMode,
                                onClick = { onSetNotificationMode(mode) },
                                label = { Text(mode.label) }
                            )
                        }
                    }

                    Text(
                        text = "Dźwięk listy (podgląd po dotknięciu)",
                        style = MaterialTheme.typography.labelLarge
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(NotificationSound.entries) { sound ->
                            FilterChip(
                                selected = sound == state.session.notificationSound,
                                onClick = { onSetNotificationSound(sound) },
                                label = { Text(sound.label) }
                            )
                        }
                    }

                    val permLabel = if (hasNotificationPermission) "zgoda nadana" else "brak zgody"
                    val fcmLabel = when {
                        state.session.appMode != AppMode.SERVER -> "aktywne po połączeniu z serwerem"
                        !isFirebaseConfigured -> "brak google-services.json (działają powiadomienia lokalne z synchronizacji)"
                        state.session.fcmTokenSynced -> "token FCM zarejestrowany"
                        else -> "oczekuje na rejestrację tokenu"
                    }
                    Text(
                        text = "Uprawnienia: $permLabel\nPush FCM: $fcmLabel",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (!hasNotificationPermission) {
                        OutlinedButton(
                            onClick = onRequestNotificationPermission,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Włącz uprawnienia powiadomień")
                        }
                    }
                    OutlinedButton(
                        onClick = onTestNotification,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Wyślij testowe powiadomienie")
                    }
            }

            // 4. Aktualizacje aplikacji (GitHub)
            val pendingVerCard = state.session.availableUpdateVersion
            val pendingUrlCard = state.session.availableUpdateUrl
            val hasUpdateCard = !pendingVerCard.isNullOrBlank() &&
                !pendingUrlCard.isNullOrBlank() &&
                GitHubReleaseParser.isNewerVersion(pendingVerCard, BuildConfig.VERSION_NAME)
            CollapsibleSettingsCard(
                icon = Icons.Default.SystemUpdate,
                title = "Aktualizacje aplikacji",
                subtitle = if (hasUpdateCard) {
                    "Dostępna nowa wersja v$pendingVerCard"
                } else {
                    "v${BuildConfig.VERSION_NAME} • ${if (state.session.autoUpdateCheckEnabled) "Auto co 4h" else "Ręcznie"}"
                },
                expanded = expandedSection == "updates",
                onToggle = { toggleSection("updates") }
            ) {

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Sprawdzaj w tle co 4 godziny",
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Text(
                                text = "Powiadamia o nowych wydaniach na GitHubie",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = state.session.autoUpdateCheckEnabled,
                            onCheckedChange = onToggleAutoUpdateCheck
                        )
                    }

                    val pendingVer = state.session.availableUpdateVersion
                    val pendingUrl = state.session.availableUpdateUrl
                    val hasUpdate = !pendingVer.isNullOrBlank() &&
                        !pendingUrl.isNullOrBlank() &&
                        GitHubReleaseParser.isNewerVersion(pendingVer, BuildConfig.VERSION_NAME)

                    if (hasUpdate) {
                        Text(
                            text = "Dostępna nowa wersja: v$pendingVer",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        when (updateDownloadState) {
                            is UpdateDownloadState.Downloading -> {
                                val pct = updateDownloadState.progressPercent
                                if (pct != null) {
                                    LinearProgressIndicator(
                                        progress = { pct / 100f },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Text(
                                        text = "Pobieranie aktualizacji: $pct%",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                                    Text(
                                        text = "Pobieranie aktualizacji...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            is UpdateDownloadState.ReadyToInstall -> {
                                Button(
                                    onClick = { onInstallReadyApk(updateDownloadState.apkFile) },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Zainstaluj v${updateDownloadState.versionName}")
                                }
                            }
                            is UpdateDownloadState.Error -> {
                                Text(
                                    text = updateDownloadState.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.error
                                )
                                Button(
                                    onClick = { onDownloadUpdate(pendingVer!!, pendingUrl!!) },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Spróbuj ponownie (v$pendingVer)")
                                }
                            }
                            UpdateDownloadState.Idle -> {
                                val isDirectApk = pendingUrl?.lowercase(java.util.Locale.ROOT)?.endsWith(".apk") == true
                                Button(
                                    onClick = { onDownloadUpdate(pendingVer!!, pendingUrl!!) },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(if (isDirectApk) "Pobierz i zainstaluj v$pendingVer" else "Otwórz v$pendingVer na GitHubie")
                                }
                            }
                        }
                    } else if (!updateCheckStatusMessage.isNullOrBlank()) {
                        Text(
                            text = updateCheckStatusMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    OutlinedButton(
                        onClick = onCheckUpdatesNow,
                        enabled = !isCheckingUpdates,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (isCheckingUpdates) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Sprawdzanie...")
                        } else {
                            Text("Sprawdź aktualizacje teraz")
                        }
                    }
            }

            // 5. Kolejność w sklepie
            CollapsibleSettingsCard(
                icon = Icons.Default.Route,
                title = "Kolejność w sklepie",
                subtitle = if (state.session.smartStoreSortEnabled) "Włączone" else "Wyłączone",
                expanded = expandedSection == "route",
                onToggle = { toggleSection("route") }
            ) {

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Sortuj według kolejności odznaczania",
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Text(
                                text = "Aplikacja zapamiętuje, w jakiej kolejności wrzucasz produkty do koszyka",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = state.session.smartStoreSortEnabled,
                            onCheckedChange = onToggleSmartStoreSort
                        )
                    }

                    var routeResetConfirmed by remember { mutableStateOf(false) }
                    OutlinedButton(
                        onClick = {
                            onResetLearnedRouteOrder()
                            routeResetConfirmed = true
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            if (routeResetConfirmed) {
                                "Zapamiętana kolejność wyczyszczona"
                            } else {
                                "Resetuj zapamiętaną kolejność"
                            }
                        )
                    }
            }

            // 6. Źródła przepisów
            CollapsibleSettingsCard(
                icon = Icons.AutoMirrored.Filled.MenuBook,
                title = "Źródła przepisów",
                subtitle = "${state.session.enabledRecipeSites.size} z ${RecipeSite.entries.size} aktywne",
                expanded = expandedSection == "recipes",
                onToggle = { toggleSection("recipes") }
            ) {

                    Text(
                        text = "Wybierz serwisy używane w wyszukiwarce przepisów (co najmniej 1 aktywny).",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    val enabledSites = state.session.enabledRecipeSites
                    RecipeSite.entries.forEach { site ->
                        val isEnabled = site in enabledSites
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = site.displayName,
                                    style = MaterialTheme.typography.bodyLarge
                                )
                                Text(
                                    text = site.domain,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = isEnabled,
                                enabled = !isEnabled || enabledSites.size > 1,
                                onCheckedChange = { checked -> onToggleRecipeSite(site, checked) }
                            )
                        }
                    }
            }

            OutlinedButton(
                onClick = onOpenAboutAndLicenses,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Licencja GPLv3 i użyte biblioteki")
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Wersja aplikacji: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                TextButton(onClick = { showChangelog = true }) {
                    Text("Changelog")
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    if (showChangelog) {
        ChangelogDialog(
            title = "Historia zmian (Changelog)",
            entries = AppChangelog.entries,
            confirmLabel = "Zamknij",
            onDismiss = { showChangelog = false }
        )
    }

    createdInvite?.let { invite ->
        var embedServer by remember(invite.inviteToken) { mutableStateOf(true) }
        val serverUrl = state.session.serverUrl
        val exportedToken = remember(invite.inviteToken, serverUrl, embedServer) {
            if (embedServer) {
                InviteLinkParser.encodeTokenWithServer(invite.inviteToken, serverUrl)
            } else {
                invite.inviteToken
            }
        }
        val clickableInviteUrl = remember(invite.inviteToken, serverUrl, embedServer) {
            if (embedServer) {
                InviteLinkParser.buildClickableInviteUrl(invite.inviteToken, serverUrl)
                    ?: InviteLinkParser.buildInviteUri(invite.inviteToken, serverUrl)
            } else {
                invite.inviteUri
            }
        }
        val qrBitmap = remember(clickableInviteUrl) {
            QrCodeHelper.generateQrBitmap(clickableInviteUrl, sizePx = 512)
        }

        AlertDialog(
            onDismissRequest = onDismissInviteDialog,
            title = { Text("Zaproszenie utworzone") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Przekaż kod QR, link lub token zaproszenia kolejnemu domownikowi (jednorazowe użycie, ważne 24h):",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    if (qrBitmap != null) {
                        Surface(
                            color = Color.White,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        ) {
                            Image(
                                bitmap = qrBitmap.asImageBitmap(),
                                contentDescription = "Kod QR zaproszenia",
                                modifier = Modifier
                                    .size(180.dp)
                                    .padding(8.dp)
                            )
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { embedServer = !embedServer },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = embedServer,
                            onCheckedChange = { embedServer = it }
                        )
                        Column {
                            Text(
                                text = "Zaszyj adres serwera w zaproszeniu",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                text = "Druga osoba nie musi wpisywać adresu ręcznie",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = clickableInviteUrl,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { clipboard.setText(AnnotatedString(exportedToken)) }
                        ) {
                            Icon(Icons.Default.ContentCopy, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Token")
                        }
                        OutlinedButton(
                            onClick = { clipboard.setText(AnnotatedString(clickableInviteUrl)) }
                        ) {
                            Icon(Icons.Default.ContentCopy, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Link")
                        }
                        Button(
                            onClick = {
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, clickableInviteUrl)
                                }
                                runCatching {
                                    context.startActivity(Intent.createChooser(shareIntent, "Wyślij zaproszenie"))
                                }
                            }
                        ) {
                            Icon(Icons.Default.Share, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Wyślij")
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = onDismissInviteDialog) {
                    Text("Gotowe")
                }
            }
        )
    }
}

@Composable
private fun CollapsibleSettingsCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggle)
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium
                    )
                    if (!expanded && subtitle.isNotBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (expanded) "Zwiń" else "Rozwiń",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    content = content
                )
            }
        }
    }
}

@Composable
fun ChangelogDialog(
    title: String,
    entries: List<ChangelogEntry>,
    confirmLabel: String = "OK",
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                entries.forEach { entry ->
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = entry.version,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = entry.notes,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(confirmLabel)
            }
        }
    )
}

@Composable
private fun FontSizeSliderControl(
    label: String,
    valuePt: Int,
    minPt: Int,
    maxPt: Int,
    defaultPt: Int,
    previewText: String,
    previewSp: Int? = null,
    onValueChange: (Int) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = if (valuePt == defaultPt) {
                "$label: $valuePt pt (domyślny)"
            } else {
                "$label: $valuePt pt"
            },
            style = MaterialTheme.typography.labelLarge
        )
        if (valuePt != defaultPt) {
            TextButton(onClick = { onValueChange(defaultPt) }) {
                Text("Domyślny")
            }
        }
    }

    Slider(
        value = valuePt.toFloat(),
        onValueChange = { onValueChange(it.roundToInt()) },
        valueRange = minPt.toFloat()..maxPt.toFloat(),
        steps = maxPt - minPt - 1
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "$minPt pt",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = previewText,
            style = if (previewSp != null) {
                MaterialTheme.typography.bodyMedium.copy(
                    fontSize = previewSp.sp,
                    fontWeight = FontWeight.Medium
                )
            } else {
                MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
            }
        )
        Text(
            text = "$maxPt pt",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
