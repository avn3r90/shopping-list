# Wspólne Listy Zakupów (`shopping-list`)

Offline-first aplikacja na Androida oraz samohostowany serwer synchronizacji według kontraktu [API.md](./API.md).

## Struktura repozytorium

- `android/` — klient Android (Kotlin, Jetpack Compose, Material 3 z kreatorem motywów, Room, OkHttp/Retrofit, WorkManager, FCM)
- `server/` — samohostowany serwer (Go, SQLite, WebSocket)
- `API.md` — kontrakt REST / WebSocket / FCM
- `CHANGELOG.md` — historia zmian kolejnych wydań
- `LICENSE` — pełny tekst licencji GNU GPL v3.0
- `THIRD_PARTY_NOTICES.md` — spis narzędzi, bibliotek i ich licencji

## Licencja (GNU GPLv3)

Projekt jest wolnym oprogramowaniem udostępnianym na licencji **GNU General Public License v3.0 (GPLv3)** — zobacz [LICENSE](./LICENSE):
- Możesz używać, analizować, modyfikować i rozpowszechniać kod oraz binarki w dowolnym celu.
- Wszelkie rozpowszechniane modyfikacje lub prace pochodne muszą być udostępniane na tej samej licencji GPLv3 wraz z pełnym kodem źródłowym i informacją o wprowadzonych zmianach.
- Oprogramowanie dostarczane jest bez jakiejkolwiek gwarancji („tak jak jest”).

Szczegółowy spis wykorzystanych bibliotek i narzędzi wraz z wersjami i licencjami znajduje się w [THIRD_PARTY_NOTICES.md](./THIRD_PARTY_NOTICES.md) oraz w samej aplikacji w **Ustawienia → Licencja GPLv3 i biblioteki**.

## Wersjonowanie projektu

- Każde wydanie aplikacji Android posiada tag `vX.Y.Z` oraz załączony plik APK w sekcji **Releases** na `git.ez`.
- Gotowe statyczne binarki serwera dla Linux (`amd64`, `arm64`, `armv7` — w tym Raspberry Pi Zero 2) znajdują się bezpośrednio w `server/` oraz w domyślnym `server/Dockerfile` (`alpine:3.21`).

## Kompilacja lokalna i testy Androida

```bash
cd android
./gradlew testDebugUnitTest assembleDebug
```

Plik APK: `android/app/build/outputs/apk/debug/app-debug.apk`.
