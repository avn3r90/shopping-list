package pl.shoplist.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import pl.shoplist.BuildConfig
import pl.shoplist.data.local.AppMode
import pl.shoplist.data.remote.dto.CreateInviteResponse
import pl.shoplist.data.sync.SyncStatus
import pl.shoplist.data.sync.WsConnectionState
import pl.shoplist.notifications.NotificationMode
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
    onConnectServer: () -> Unit,
    onSwitchToLocal: () -> Unit,
    onReopenOnboarding: () -> Unit,
    onSyncNow: () -> Unit,
    onCreateInvite: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onTestNotification: () -> Unit,
    onSetNotificationMode: (NotificationMode) -> Unit = {}
) {
    val clipboard = LocalClipboardManager.current
    var showChangelog by remember { mutableStateOf(false) }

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
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (state.session.appMode == AppMode.SERVER) {
                                Icons.Default.CloudSync
                            } else {
                                Icons.Default.PhoneAndroid
                            },
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = if (state.session.appMode == AppMode.SERVER) {
                                "Tryb pracy: Własny serwer"
                            } else {
                                "Tryb pracy: Lokalny (bez serwera)"
                            },
                            style = MaterialTheme.typography.titleMedium
                        )
                    }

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
            }

            // 2. Motyw kolorystyczny
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Palette,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Motyw kolorystyczny",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(AppTheme.entries) { theme ->
                            FilterChip(
                                selected = theme == state.session.appTheme,
                                onClick = { onSelectTheme(theme) },
                                label = { Text(theme.label) }
                            )
                        }
                    }
                }
            }

            // 3. Powiadomienia i FCM
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Notifications,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Powiadomienia i FCM",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }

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

                    val permLabel = if (hasNotificationPermission) "zgoda nadana" else "brak zgody"
                    val fcmLabel = when {
                        state.session.appMode != AppMode.SERVER -> "aktywne po połączeniu z serwerem"
                        !isFirebaseConfigured -> "brak google-services.json (działa WebSocket)"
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
        AlertDialog(
            onDismissRequest = { showChangelog = false },
            title = { Text("Historia zmian (Changelog)") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CHANGELOG_ENTRIES.forEach { (version, notes) ->
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = version,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = notes,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showChangelog = false }) {
                    Text("Zamknij")
                }
            }
        )
    }

    createdInvite?.let { invite ->
        AlertDialog(
            onDismissRequest = onDismissInviteDialog,
            title = { Text("Zaproszenie utworzone") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Przekaż token lub link zaproszenia kolejnemu domownikowi (jednorazowe użycie, ważne 24h):",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = invite.inviteToken,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { clipboard.setText(AnnotatedString(invite.inviteToken)) }
                        ) {
                            Icon(Icons.Default.ContentCopy, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Token")
                        }
                        OutlinedButton(
                            onClick = { clipboard.setText(AnnotatedString(invite.inviteUri)) }
                        ) {
                            Icon(Icons.Default.ContentCopy, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Link URI")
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

private val CHANGELOG_ENTRIES: List<Pair<String, String>> = listOf(
    "v0.0.9" to "• Przekreślanie i odsuwanie na prawo ukończonych list oraz automatyczne wygaszanie starych po 3 godzinach.\n" +
        "• Domyślna lista „Zakupy” i możliwość tworzenia list prywatnych.\n" +
        "• Wybór listy przy dodawaniu przepisu oraz scalanie pasujących składników.\n" +
        "• Odznaczanie produktów gestem przesunięcia oraz szybsze odświeżanie listy podczas zakupów.",
    "v0.0.6" to "• Większe i czytelniejsze czcionki produktów oraz ilości na liście.\n" +
        "• Zdjęcia dań przy wyszukiwaniu przepisów oraz wyróżnienie źródeł kolorami.\n" +
        "• Animacje dodawania, wykreślania i importu składników z przepisów.\n" +
        "• Dźwięk i wibracje przy zmianach na liście oraz wybór trybu powiadomień.\n" +
        "• Uproszczony pasek statusu listy i historia zmian w Ustawieniach.",
    "v0.0.5" to "• Wyszukiwarka przepisów (AniaGotuje, Jadłonomia) z masowym dodawaniem składników.\n" +
        "• Przelicznik porcji oraz odbieranie linków z innych aplikacji.",
    "v0.0.4" to "• Ekran Ustawień z możliwością zmiany trybu lokalnego na serwerowy.",
    "v0.0.3" to "• Powiadomienia push o zmianach na listach i ich grupowanie.",
    "v0.0.2" to "• Cztery motywy aplikacji: Ciemny, Jasny, AMOLED oraz Wysoki kontrast.",
    "v0.0.1" to "• Pierwsza wersja z trybem lokalnym i synchronizacją z własnym serwerem."
)
