package pl.shoplist.ui.settings

data class LicenseHighlight(
    val title: String,
    val description: String
)

data class LibraryEntry(
    val name: String,
    val version: String,
    val purpose: String,
    val license: String
)

data class LibraryGroup(
    val title: String,
    val items: List<LibraryEntry>
)

object AppAboutInfo {

    const val LICENSE_NAME = "GNU General Public License v3.0 (GPLv3)"
    const val LICENSE_SHORT_TAGLINE =
        "Wolne oprogramowanie typu copyleft — możesz używać, analizować, zmieniać i udostępniać dalej na tych samych zasadach."

    val licenseHighlights: List<LicenseHighlight> = listOf(
        LicenseHighlight(
            title = "1. Cztery podstawowe wolności",
            description = "Masz pełne prawo uruchamiać aplikację w dowolnym celu, przeglądać i analizować kod źródłowy, modyfikować go oraz rozpowszechniać kopie oryginału lub własnych zmian."
        ),
        LicenseHighlight(
            title = "2. Zasada Copyleft (udostępnianie zmian)",
            description = "Jeśli rozpowszechniasz zmodyfikowaną wersję aplikacji lub pakiet APK zbudowany na bazie tego kodu, musisz udostępnić odbiorcom kod źródłowy swojej wersji na tej samej licencji GPLv3 i wyraźnie oznaczyć wprowadzone zmiany."
        ),
        LicenseHighlight(
            title = "3. Zachowanie noty prawnej",
            description = "Każda kopia kodu lub aplikacji musi zachować oryginalne informacje o prawach autorskich, treść licencji GPLv3 oraz informacje o licencjach użytych bibliotek."
        ),
        LicenseHighlight(
            title = "4. Brak gwarancji",
            description = "Oprogramowanie udostępniane jest „tak jak jest” (AS IS), bez jakiejkolwiek gwarancji przydatności czy bezawaryjności — autorzy nie ponoszą odpowiedzialności za ewentualne szkody wynikające z jego użycia."
        ),
        LicenseHighlight(
            title = "5. Zgodność z bibliotekami zewnętrznymi",
            description = "Zastosowane biblioteki (m.in. na licencjach Apache-2.0, MIT, BSD-3-Clause, ISC) są w pełni kompatybilne z publikacją aplikacji na licencji GPLv3."
        )
    )

    val libraryGroups: List<LibraryGroup> = listOf(
        LibraryGroup(
            title = "Narzędzia budowania i środowisko",
            items = listOf(
                LibraryEntry("Android SDK", "API 26–34", "Środowisko docelowe i interfejsy systemu Android", "Apache-2.0 / SDK"),
                LibraryEntry("Kotlin", "1.9.24", "Główny język programowania aplikacji", "Apache-2.0"),
                LibraryEntry("Java JDK", "17", "Kompilacja kodu JVM", "GPLv2 w/ CPE"),
                LibraryEntry("Gradle & AGP", "8.7 / 8.4.1", "Budowanie pakietu APK i zasobów", "Apache-2.0"),
                LibraryEntry("KSP (Kotlin Symbol Processing)", "1.9.24-1.0.20", "Generowanie kodu dla bazy Room w kompilacji", "Apache-2.0"),
                LibraryEntry("Google Services Gradle Plugin", "4.4.2", "Opcjonalna obsługa konfiguracji Firebase FCM", "Apache-2.0"),
                LibraryEntry("Gitea / Forgejo Actions", "checkout@v4, setup-java@v4", "Automatyczne testy i budowanie APK przy wydaniach", "MIT")
            )
        ),
        LibraryGroup(
            title = "Interfejs i architektura (AndroidX / Jetpack)",
            items = listOf(
                LibraryEntry("Jetpack Compose BOM", "2024.05.00", "Deklaratywny interfejs UI, animacje i podgląd", "Apache-2.0"),
                LibraryEntry("Material Design 3 & Icons Extended", "BOM 2024.05.00", "Komponenty Material 3, gesty przesunięcia i ikony", "Apache-2.0"),
                LibraryEntry("AndroidX Core KTX", "1.13.1", "Rozszerzenia API Androida i powiadomienia", "Apache-2.0"),
                LibraryEntry("AndroidX Activity Compose", "1.9.0", "Integracja ekranów Compose i przycisku Wstecz", "Apache-2.0"),
                LibraryEntry("AndroidX Lifecycle", "2.8.0", "ViewModel, cykl życia i wykrywanie tła/ekranu", "Apache-2.0"),
                LibraryEntry("Kotlinx Coroutines Android", "1.8.0", "Asynchroniczność, strumienie Flow i polling", "Apache-2.0")
            )
        ),
        LibraryGroup(
            title = "Baza danych, sieć, przepisy i tło",
            items = listOf(
                LibraryEntry("AndroidX Room", "2.6.1", "Lokalna baza SQLite offline-first, outbox i migracje", "Apache-2.0"),
                LibraryEntry("AndroidX WorkManager", "2.9.0", "Okresowa synchronizacja w tle i ponawianie przy braku sieci", "Apache-2.0"),
                LibraryEntry("OkHttp & Logging Interceptor", "4.12.0", "Połączenia HTTP oraz WebSocket (/api/v1/ws)", "Apache-2.0"),
                LibraryEntry("Retrofit & Converter Gson", "2.11.0", "Klient REST API serwera", "Apache-2.0"),
                LibraryEntry("Google Gson", "2.10.1", "Serializacja i parsowanie danych JSON", "Apache-2.0"),
                LibraryEntry("Coil Compose", "2.6.0", "Ładowanie i cache miniatur zdjęć przepisów", "Apache-2.0"),
                LibraryEntry("jsoup", "1.17.2", "Lokalne wyszukiwanie i parsowanie przepisów (AniaGotuje, Jadłonomia)", "MIT"),
                LibraryEntry("Firebase Cloud Messaging", "24.0.0", "Opcjonalne odbieranie push FCM", "Apache-2.0")
            )
        ),
        LibraryGroup(
            title = "Testy automatyczne",
            items = listOf(
                LibraryEntry("JUnit 4", "4.13.2", "Testy jednostkowe logiki synchronizacji, przepisów i motywów", "EPL-1.0"),
                LibraryEntry("Kotlinx Coroutines Test", "1.8.0", "Testowanie kodu współbieżnego", "Apache-2.0"),
                LibraryEntry("OkHttp MockWebServer", "4.12.0", "Testy integracyjne warstwy sieciowej", "Apache-2.0")
            )
        ),
        LibraryGroup(
            title = "Część serwerowa i infrastruktura (Go / Docker)",
            items = listOf(
                LibraryEntry("Go", "1.27.3", "Język i serwer HTTP/WebSocket", "BSD-3-Clause"),
                LibraryEntry("modernc.org/sqlite", "v1.63.0", "Wbudowana baza SQLite bez zależności C", "BSD-3-Clause"),
                LibraryEntry("coder/websocket", "v1.8.15", "Powiadomienia WebSocket w czasie rzeczywistym", "ISC"),
                LibraryEntry("PuerkitoBio/goquery", "v1.14.0", "Parsowanie stron przepisów po stronie serwera", "BSD-3-Clause"),
                LibraryEntry("firebase.google.com/go/v4", "v4.23.0", "Wysyłanie powiadomień push FCM", "Apache-2.0"),
                LibraryEntry("Caddy Reverse Proxy", "2.9-alpine", "Automatyczny HTTPS (TLS) i bezpieczne reverse proxy", "Apache-2.0"),
                LibraryEntry("Docker & Alpine Linux", "3.21", "Konteneryzacja serwera m.in. dla Raspberry Pi Zero 2", "Apache-2.0 / MIT")
            )
        )
    )
}
