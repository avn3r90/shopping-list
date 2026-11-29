# Narzędzia, biblioteki i licencje zewnętrzne

Projekt **Wspólne Listy Zakupów (`shopping-list`)** jest udostępniany na licencji **GNU General Public License v3.0 (GPLv3)** — pełny tekst znajduje się w pliku [LICENSE](./LICENSE).

Poniżej znajduje się spis narzędzi oraz bibliotek wykorzystanych do stworzenia aplikacji Android i części serwerowej.

---

## 1. Aplikacja Android (`android/`)

### Narzędzia i środowisko budowania
| Nazwa | Wersja | Rola w projekcie | Licencja |
|---|---|---|---|
| Android SDK | API 26–34 (`compileSdk 34`, `targetSdk 34`) | Platforma docelowa i API systemu Android | Apache-2.0 / Android SDK |
| Kotlin | `1.9.24` | Język programowania aplikacji Android | Apache-2.0 |
| Java JDK | `17` | Kompilacja bajtkodu JVM | GPLv2 w/ CPE |
| Gradle | `8.7` | System budowania projektu | Apache-2.0 |
| Android Gradle Plugin (AGP) | `8.4.1` | Budowanie pakietu APK i zasobów | Apache-2.0 |
| KSP (Kotlin Symbol Processing) | `1.9.24-1.0.20` | Generowanie kodu dla bazy Room w czasie kompilacji | Apache-2.0 |
| Google Services Gradle Plugin | `4.4.2` | Opcjonalna konfiguracja `google-services.json` dla FCM | Apache-2.0 |

### Interfejs użytkownika i architektura (Jetpack)
| Biblioteka | Wersja | Rola w projekcie | Licencja |
|---|---|---|---|
| Jetpack Compose BOM (`ui`, `ui-graphics`, `ui-tooling-preview`) | `2024.05.00` | Deklaratywny interfejs użytkownika i animacje | Apache-2.0 |
| Material Design 3 (`material3`, `material-icons-extended`) | wg BOM `2024.05.00` | Komponenty Material 3, gesty, dialogi i ikony | Apache-2.0 |
| AndroidX Core KTX | `1.13.1` | Rozszerzenia Kotlinowe dla API Androida i powiadomień | Apache-2.0 |
| AndroidX Activity Compose | `1.9.0` | Integracja Compose z `ComponentActivity` i obsługą przycisku Wstecz | Apache-2.0 |
| AndroidX Lifecycle (`runtime-ktx`, `viewmodel-compose`, `process`) | `2.8.0` | `ViewModel`, stany cyklu życia i wykrywanie tła/pierwszego planu | Apache-2.0 |
| Kotlinx Coroutines Android | `1.8.0` | Asynchroniczność, strumienie `Flow` i zadania cykliczne | Apache-2.0 |

### Dane lokalne, sieć, przepisy i powiadomienia
| Biblioteka | Wersja | Rola w projekcie | Licencja |
|---|---|---|---|
| AndroidX Room (`room-runtime`, `room-ktx`, `room-compiler`) | `2.6.1` | Lokalna baza SQLite offline-first, kolejka outbox i migracje | Apache-2.0 |
| AndroidX WorkManager (`work-runtime-ktx`) | `2.9.0` | Synchronizacja w tle i ponawianie po odzyskaniu sieci | Apache-2.0 |
| OkHttp & Logging Interceptor | `4.12.0` | Klient HTTP oraz połączenia WebSocket (`/api/v1/ws`) | Apache-2.0 |
| Retrofit & Converter Gson | `2.11.0` | Deklaratywny klient REST API serwera | Apache-2.0 |
| Google Gson | `2.10.1` | Serializacja i deserializacja JSON | Apache-2.0 |
| Coil Compose | `2.6.0` | Asynchroniczne ładowanie miniatur zdjęć przepisów | Apache-2.0 |
| jsoup | `1.17.2` | Lokalne pobieranie i parsowanie przepisów (`aniagotuje.pl`, `jadlonomia.com`) | MIT |
| Firebase Cloud Messaging (`firebase-messaging`) | `24.0.0` | Opcjonalna obsługa push FCM (gdy obecny jest `google-services.json`) | Apache-2.0 |

### Testy automatyczne
| Biblioteka | Wersja | Rola w projekcie | Licencja |
|---|---|---|---|
| JUnit 4 | `4.13.2` | Testy jednostkowe logiki biznesowej i parserów | EPL-1.0 |
| Kotlinx Coroutines Test | `1.8.0` | Testowanie kodu asynchronicznego | Apache-2.0 |
| OkHttp MockWebServer | `4.12.0` | Testy integracyjne klienta HTTP | Apache-2.0 |

---

## 2. Samohostowany serwer (`server/`)

| Narzędzie / Biblioteka | Wersja | Rola w projekcie | Licencja |
|---|---|---|---|
| Go | `1.27.3` | Środowisko i biblioteka standardowa serwera HTTP/WebSocket | BSD-3-Clause |
| `modernc.org/sqlite` | `v1.63.0` | Czysto go-owa baza SQLite bez zależności C (CGO-free) | BSD-3-Clause |
| `github.com/coder/websocket` | `v1.8.15` | Obsługa połączeń WebSocket w czasie rzeczywistym | ISC |
| `github.com/PuerkitoBio/goquery` | `v1.14.0` | Parsowanie HTML po stronie serwera | BSD-3-Clause |
| `firebase.google.com/go/v4` | `v4.23.0` | Wysyłanie powiadomień push FCM po stronie serwera | Apache-2.0 |
| `google.golang.org/api` | `v0.311.0` | Klient autoryzacji dla Firebase Admin SDK | Apache-2.0 |
| Caddy Reverse Proxy | `2.9-alpine` | Automatyczny TLS (HTTPS) i reverse proxy przed API | Apache-2.0 |
| Docker & Alpine Linux | `3.21` | Konteneryzacja serwera (m.in. ARM64 / ARMv7 dla Raspberry Pi) | Apache-2.0 / MIT |

---

## 3. Narzędzia CI/CD i repozytorium

| Narzędzie | Wersja | Rola w projekcie | Licencja |
|---|---|---|---|
| Gitea / Forgejo Actions (`checkout`, `setup-java`, `setup-android`, `upload-artifact`) | `v4` / `v3` | Automatyczne testy jednostkowe i budowanie paczek APK | MIT |
