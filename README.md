# Wspólne Listy Zakupów — Klient Android (shopping-list)

Offline-first aplikacja na Androida (Kotlin, Jetpack Compose, Material 3, Room, OkHttp/Retrofit, WorkManager, FCM) zgodna z kontraktem [API.md](./API.md).

> Część serwerowa projektu znajduje się w osobnym repozytorium: **http://git.ez/fi9o/shopping-list-server**

## Struktura repozytorium

- pp/ — kod źródłowy klienta Android
- API.md — wspólny kontrakt REST / WebSocket / FCM (utrzymywany w zgodzie z shopping-list-server)
- CHANGELOG.md — historia zmian kolejnych wydań
- LICENSE — pełny tekst licencji GNU GPL v3.0
- THIRD_PARTY_NOTICES.md — spis narzędzi, bibliotek i ich licencji

## Licencja (GNU GPLv3)

Projekt jest wolnym oprogramowaniem udostępnianym na licencji **GNU General Public License v3.0 (GPLv3)** — zobacz [LICENSE](./LICENSE).
Szczegółowy spis wykorzystanych bibliotek i narzędzi znajduje się w [THIRD_PARTY_NOTICES.md](./THIRD_PARTY_NOTICES.md) oraz w samej aplikacji w **Ustawienia → Licencja GPLv3 i biblioteki**.

## Kompilacja lokalna i testy

`ash
./gradlew testDebugUnitTest assembleDebug
`

Plik APK: pp/build/outputs/apk/debug/app-debug.apk.
