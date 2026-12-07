# Wspólne Listy Zakupów — Klient Android (shopping-list)

Offline-first aplikacja na Androida (Kotlin, Jetpack Compose, Material 3, Room, OkHttp/Retrofit, WorkManager, FCM) zgodna z kontraktem [API.md](./API.md).

> Część serwerowa projektu znajduje się w osobnym repozytorium: **https://github.com/avn3r90/shopping-list-server**

## Pobieranie i aktualizacje (Obtainium)

Najnowszą wersję APK możesz pobrać z [GitHub Releases](https://github.com/avn3r90/shopping-list/releases/latest) lub dodać aplikację jednym kliknięciem do **Obtainium**:

[![Add to Obtainium](https://raw.githubusercontent.com/ImranR98/Obtainium/main/assets/graphics/badge_obtainium.png)](https://apps.obtainium.imranr.dev/redirect?r=obtainium://app/%7B%22id%22%3A%22pl.shoplist%22%2C%22url%22%3A%22https%3A%2F%2Fgithub.com%2Favn3r90%2Fshopping-list%22%2C%22author%22%3A%22avn3r90%22%2C%22name%22%3A%22ShopList%22%7D)

## Struktura repozytorium

- `app/` — kod źródłowy klienta Android
- `API.md` — wspólny kontrakt REST / WebSocket / FCM (utrzymywany w zgodzie z `shopping-list-server`)
- `CHANGELOG.md` — historia zmian kolejnych wydań
- `LICENSE` — pełny tekst licencji GNU GPL v3.0
- `THIRD_PARTY_NOTICES.md` — spis narzędzi, bibliotek i ich licencji

## Licencja (GNU GPLv3)

Projekt jest wolnym oprogramowaniem udostępnianym na licencji **GNU General Public License v3.0 (GPLv3)** — zobacz [LICENSE](./LICENSE).
Szczegółowy spis wykorzystanych bibliotek i narzędzi znajduje się w [THIRD_PARTY_NOTICES.md](./THIRD_PARTY_NOTICES.md) oraz w samej aplikacji w **Ustawienia → Licencja GPLv3 i biblioteki**.

## Kompilacja lokalna i testy

```bash
./gradlew testDebugUnitTest assembleRelease
```

Plik APK: `app/build/outputs/apk/release/app-release.apk`.
