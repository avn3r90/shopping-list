# Wspólne Listy Zakupów (`shopping-list`)

Offline-first aplikacja na Androida oraz samohostowany serwer synchronizacji według kontraktu [API.md](./API.md).

## Struktura repozytorium

- `android/` — klient Android (Kotlin, Jetpack Compose, Material 3 ciemny motyw, Room, OkHttp/Retrofit, WorkManager, FCM)
- `server/` — samohostowany serwer (Go)
- `API.md` — kontrakt REST / WebSocket / FCM

## Wersjonowanie projektu

- Aktualna wersja: `0.0.2` (`versionCode = 2` w Androidzie, `Version = 0.0.2` w serwerze).
- Co 3–4 zmiany w aplikacji podbijamy wersję o `0.0.1` (np. `0.0.1` → `0.0.2`).
- Każde wydanie posiada tag `vX.Y.Z` oraz załączony plik APK w sekcji **Releases** na `git.ez`.
- Gotowe statyczne binarki serwera dla Linux (`amd64`, `arm64`, `armv7` — w tym Raspberry Pi Zero 2) znajdują się bezpośrednio w `server/` oraz w domyślnym `server/Dockerfile` (`alpine:3.21`).

## Kompilacja lokalna i testy Androida

```bash
cd android
./gradlew testDebugUnitTest assembleDebug
```

Plik APK: `android/app/build/outputs/apk/debug/app-debug.apk`.
