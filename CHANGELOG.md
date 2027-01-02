# Changelog

## v0.2.21
- Dodano wbudowany czytnik kodów QR przy podłączaniu do serwera (`Skanuj kod QR` w polu tokenu/linku).
- Dodano generowanie kodu QR w oknie „Zaproszenie utworzone”, aby domownik mógł zeskanować zaproszenie bezpośrednio z ekranu.

## v0.2.20
- Dodano nowy motyw „Kartka papieru” stylizowany na kremowy notes w linie z niebieskim atramentem i marginesem.

## v0.2.19
- Wyświetlanie w pasku statusu „Na żywo • online: <imiona>” dla domowników aktualnie aktywnych w aplikacji (na podstawie obecności WebSocket / sync serwera).

## v0.2.18
- Zastąpiono kółko z inicjałem czytelną pigułką z imieniem autora przy produktach (wyświetlaną również dla Twoich własnych pozycji w trybie serwera).

## v0.2.17
- Zwijane kategorie w Ustawieniach (akordeon z krótkim podsumowaniem w nagłówku) dla większej przejrzystości ekranu.
- Przeglądanie najnowszych przepisów po kliknięciu wybranego źródła (`AniaGotuje`, `Jadłonomia`, `Kwestia Smaku`, `Rozkoszny`) przy pustym polu wyszukiwania.

## v0.2.16
- Obsługa klikalnych linków zaproszeń (`https://<serwer>/invite?token=...`, `http://.../invite?token=...`, `shoplist://invite?...`) oraz zaszywanie adresu serwera w zaproszeniu (opcja w oknie tworzenia zaproszenia + przycisk „Wyślij”).
- Prowadzenie użytkownika do ustawień Androida („Otwieraj obsługiwane linki”) podczas konfiguracji własnej instancji serwera (self-hosted) oraz skrót w Ustawieniach.
- Usunięto przycisk „Wszyscy” z paska filtrowania autorów — ponowne dotknięcie aktywnego filtra przywraca widok wszystkich produktów.

## v0.2.15
- Naprawiono błąd czyszczenia produktów podczas zmiany nazwy lub przypinania listy (zastąpienie `REPLACE` przez `@Upsert` w `ShoppingListDao`, aby nie wywoływać `ON DELETE CASCADE`, oraz priorytetowe wysyłanie `list_upsert` przed `item_upsert` w `OutboxDao`).
- Dodano pasek szybkiego filtrowania produktów według autora (`Wszyscy`, `Inni`, poszczególni domownicy, `Moje`) oraz sortowanie `Wg osoby`, a także filtrowanie po kliknięciu awatara przy produkcie.

## v0.2.14
- Naprawiono wbudowany in-app updater (wybiera najnowsze wydanie posiadające załącznik `.apk` zamiast odsyłać do przeglądarki przy pustych release'ach oraz poprawiono workflow `.github/workflows/release.yml` pod `ubuntu-latest`).

## v0.2.13
- Poprawiono efekt zaznaczenia (ripple) przy dotknięciu i długim przytrzymaniu pozycji, aby obejmował cały kafelek produktu zamiast samej kolumny tekstu.
- Wzmocniono parser `jadlonomia.com` tak, aby zbierał wszystkie kolejne akapity i listy po nagłówku „Przygotowanie”.

## v0.2.12
- Długie przytrzymanie (`long tap`) pozycji na liście otwiera okno przenoszenia produktu na inną istniejącą listę albo utworzenia nowej listy i natychmiastowego przeniesienia.

## v0.2.11
- Dodano 4 nowe dźwięki akcji na liście (`Klik`, `Gwizd`, `Pop`, `Akord` obok dotychczasowego `Dzwonka`) oraz możliwość ich wyboru z podglądem w **Ustawieniach → Powiadomienia i FCM**.

## v0.2.10
- Dodano przycisk `×` przy podpowiedziach częstych zakupów, umożliwiający usunięcie pojedynczej propozycji bez czyszczenia całej historii.
- Zaktualizowano odnośniki do repozytorium projektu na `github.com`.

## v0.2.9
- Odświeżony ekran główny listy zakupów: usunięcie ikon ołówka i kosza z wierszy, obszar dotyku kółka 48dp, okrągły awatar 30dp tylko dla pozycji innych użytkowników oraz uproszczony górny pasek (Przepisy + Więcej).

## v0.2.8
- Wbudowany in-app updater (pobieranie pliku APK bezpośrednio w aplikacji z paskiem postępu oraz automatyczne uruchomienie instalatora Androida przez `FileProvider`).

## v0.2.7
- Sekcja „Źródła przepisów” w Ustawieniach pozwalająca wyłączyć wybrane serwisy w wyszukiwarce przepisów.

## v0.2.6
- Poprawka parsera `jadlonomia.com` dla przepisów bez jawnego nagłówka „Składniki:” (rozpoczynających się po „Czas przygotowania” / `<hr>`).

## v0.2.5
- Zapamiętywanie kolejności odznaczania w sklepie i automatyczne sortowanie listy według trasy zakupów (z przełącznikiem i resetem w Ustawieniach).
- Gesty na liście: kółko lub przesunięcie w prawo oznacza „kupione”, przesunięcie w lewo usuwa z opcją cofnięcia, a dotknięcie nazwy otwiera edycję.
- Mały kolorowy awatar z inicjałami wyświetlany wyłącznie przy pozycjach dodanych przez innych użytkowników.
- Jedno pole szybkiego dodawania z automatycznym wydzielaniem ilości (np. „2 butle wody”) oraz podpowiedziami częstych zakupów.

## v0.2.4
- Zawężenie wyszukiwarki `rozkoszny.pl` wyłącznie do polskich kategorii z przepisami (bez recenzji restauracji i artykułów).

## v0.2.3
- Dedykowany parser wieloczęściowych przepisów z `aniagotuje.pl` (wszystkie sekcje `.post-ingredients-group`, bez duplikatów linków „zobacz”) oraz pierwszeństwo `#RecipeCard` dla `jadlonomia.com`.

## v0.2.2
- Domyślne zachowywanie i automatyczne wysyłanie lokalnie utworzonych list oraz produktów po połączeniu z serwerem.

## v0.2.1
- Przycisk „Strona” w podglądzie przepisu otwierający oryginalną stronę przepisu w przeglądarce.
- Poprawka parsera `rozkoszny.pl` (pomijanie wstępu `has-drop-cap`, wymiarów formy w `<em>` i sekcji `Rady/porady`).

## v0.2.0
- Podpowiedzi przepisów wyświetlane na żywo w trakcie wpisywania nazwy w wyszukiwarce (z przyciskiem szybkiego czyszczenia pola).

## v0.1.11
- Unikalne, wyraźne kolory nicków innych użytkowników na liście zakupów (bez kolizji z Twoim kolorem oraz między domownikami).

## v0.1.10
- Systemowy przycisk „Wstecz” zamyka ekrany podrzędne zamiast wychodzić do ekranu głównego systemu.
- Ekran listy zakupów pozostaje na górze po odhaczeniu pozycji.
- Odznaczanie produktów działa wyłącznie przez tapnięcie kółeczka lub przesunięcie w bok.

## v0.1.9
- Drobne poprawki.

## v0.1.8
- Osobne suwaki rozmiaru nazwy produktu oraz ilości na liście (skok co 1 pt).
- Nick autora wyrównany do prawej w linii ilości oraz wyróżnienie Twojego nicku kolorem motywu.
- Podpisane wydania release APK (`shoplist-v0.1.8.apk` bez `-debug`).

## v0.1.7
- Automatyczne sprawdzanie aktualizacji z GitHub Releases co 4 godziny (z możliwością wyłączenia lub ręcznego sprawdzenia w Ustawieniach).
- Powiadomienie i okno w aplikacji z opisem zmian oraz bezpośrednim otwarciem pobrania z GitHuba.

## v0.1.6
- Suwak rozmiaru fontu w Ustawieniach (12–24 pt, regulacja co 1 pt) z podglądem na żywo.
- Obsługa przepisów z `kwestiasmaku.com` oraz `rozkoszny.pl` (wyszukiwanie, podgląd i import składników).

## v0.1.5
- Możliwość przypinania list, aby nie były automatycznie usuwane.
- Stałe położenie głównej listy „Zakupy” oraz przycisku „+ Nowa” zaraz za nią.
- Automatyczne usuwanie pustych i w pełni wykreślonych list w trybie lokalnym.

## v0.1.4
- Skrócono domyślny czas wygasania pustych i całkowicie wykreślonych list z 3 godzin do 1 godziny (w trybie lokalnym oraz jako domyślny `EXPIRED_LIST_TTL=1h` w `docker-compose.yml` i serwerze v0.0.4, sprawdzane co 5 minut).

## v0.1.3
- Ekran „Licencja GPLv3 i biblioteki” w Ustawieniach ze spisem narzędzi, bibliotek oraz pełnym opisem i tekstem licencji GNU GPLv3.
- Dokumentacja licencyjna projektu (`LICENSE` GPLv3, `THIRD_PARTY_NOTICES.md` i sekcja w `README.md`).

## v0.1.2
- Powiadomienia o zmianach innych domowników uruchamiane lokalnie po wykryciu różnic podczas synchronizacji.
- Okresowa synchronizacja w tle oraz grupowanie zmian.

## v0.1.1
- Kreator własnego motywu w Ustawieniach — wybierz własne kolory z podglądem na żywo.
- Krótkie podsumowanie nowości wyświetlane przy pierwszym uruchomieniu nowej wersji.

## v0.0.9
- Ukończone listy zakupów przekreślają się i przesuwają na prawą stronę paska.
- Stała domyślna lista „Zakupy” oraz automatyczne czyszczenie pustych i wykreślonych list po 3 godzinach.
- Możliwość tworzenia list prywatnych, widocznych wyłącznie dla twórcy.
- Wybór listy lub utworzenie nowej z nazwy przepisu oraz scalanie nakładających się składników.
- Szybkie odhaczanie produktów gestem przesunięcia w lewo lub w prawo oraz odświeżanie listy na bieżąco podczas zakupów.

## v0.0.6
- Czytelniejsze i większe czcionki produktów oraz ilości na liście zakupów.
- Zdjęcia dań przy wyszukiwaniu przepisów i wyraźne rozróżnienie kolorystyczne źródeł (AniaGotuje, Jadłonomia).
- Płynne animacje dodawania, wykreślania i masowego importu składników z przepisów.
- Krótki sygnał dźwiękowy lub wibracja przy dodawaniu i odhaczaniu produktów.
- Wybór trybu powiadomień (cichy, wibracja, dźwięk) oraz odnośnik do historii zmian w Ustawieniach.
- Uproszczony pasek statusu listy bez technicznego numeru wersji.

## v0.0.5
- Wyszukiwarka przepisów z AniaGotuje i Jadłonomia wraz z importem składników na listę.
- Przeliczanie porcji i obsługa udostępniania linków bezpośrednio z przeglądarki.

## v0.0.4
- Ekran Ustawień z możliwością swobodnej zmiany trybu lokalnego na tryb z własnym serwerem.

## v0.0.3
- Powiadomienia o zmianach na wspólnych listach i ich grupowanie.

## v0.0.2
- Cztery motywy kolorystyczne aplikacji: Ciemny, Jasny, AMOLED oraz Wysoki kontrast.

## v0.0.1
- Pierwsza wersja aplikacji z trybem lokalnym oraz synchronizacją z własnym serwerem.
