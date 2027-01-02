package pl.shoplist.ui.settings

data class ChangelogEntry(
    val version: String,
    val notes: String
)

object AppChangelog {
    val entries: List<ChangelogEntry> = listOf(
        ChangelogEntry(
            version = "v0.2.21",
            notes = "• Wbudowany skaner kodów QR przy podłączaniu do serwera.\n" +
                "• Wyświetlanie gotowego kodu QR w oknie tworzenia zaproszenia dla domownika."
        ),
        ChangelogEntry(
            version = "v0.2.20",
            notes = "• Nowy motyw „Kartka papieru” — kremowy notes w linie z niebieskim atramentem i czerwonym marginesem."
        ),
        ChangelogEntry(
            version = "v0.2.19",
            notes = "• W pasku statusu przy „Na żywo” pokazywane są imiona domowników aktualnie obecnych w aplikacji."
        ),
        ChangelogEntry(
            version = "v0.2.18",
            notes = "• Czytelna pigułka z pełnym imieniem autora przy produktach (również dla Twoich własnych pozycji)."
        ),
        ChangelogEntry(
            version = "v0.2.17",
            notes = "• Zwijane kategorie w Ustawieniach — kliknij wybraną sekcję, aby ją rozwinąć.\n" +
                "• Kliknięcie wybranego serwisu w wyszukiwarce przepisów (np. AniaGotuje) od razu pokazuje najnowsze przepisy."
        ),
        ChangelogEntry(
            version = "v0.2.16",
            notes = "• Klikalne linki zaproszeń z opcjonalnym zaszyciem adresu serwera oraz przycisk szybkiego udostępniania.\n" +
                "• Podpowiedź i przejście do ustawień obsługi łączy w Androidzie przy trybie własnego serwera.\n" +
                "• Usunięto przycisk „Wszyscy” z paska filtrowania — odklikanie aktywnego filtra pokazuje wszystkie pozycje."
        ),
        ChangelogEntry(
            version = "v0.2.15",
            notes = "• Naprawiono błąd czyszczenia produktów przy zmianie nazwy listy (również prywatnej).\n" +
                "• Dodano szybkie filtrowanie produktów według osoby, która je dodała (Wszyscy, Inni, wybrany domownik, Moje) oraz sortowanie „Wg osoby”."
        ),
        ChangelogEntry(
            version = "v0.2.14",
            notes = "• Poprawka wbudowanego aktualizatora (wybór najnowszego wydania z plikiem APK i poprawiony workflow budowania na GitHub Actions)."
        ),
        ChangelogEntry(
            version = "v0.2.13",
            notes = "• Pełne podświetlenie całego kafelka pozycji przy dotknięciu i długim przytrzymaniu.\n" +
                "• Wzmocnione pobieranie kroków przygotowania dla przepisów z Jadłonomii."
        ),
        ChangelogEntry(
            version = "v0.2.12",
            notes = "• Długie przytrzymanie pozycji na liście pozwala przenieść ją na inną listę lub utworzyć nową listę i od razu ją tam przenieść."
        ),
        ChangelogEntry(
            version = "v0.2.11",
            notes = "• Wybór dźwięku listy w Ustawieniach (Dzwonek, Klik, Gwizd, Pop, Akord) z natychmiastowym podglądem po dotknięciu."
        ),
        ChangelogEntry(
            version = "v0.2.10",
            notes = "• Przycisk × na podpowiedziach częstych zakupów pozwalający usunąć pojedynczą propozycję bez czyszczenia całej historii.\n" +
                "• Zaktualizowane odnośniki do repozytorium na GitHubie."
        ),
        ChangelogEntry(
            version = "v0.2.9",
            notes = "• Odświeżony ekran listy: brak ikon ołówka i kosza w wierszach (dotknięcie nazwy otwiera edycję, kółko 48dp).\n" +
                "• Okrągły awatar 30dp z inicjałem tylko przy pozycjach innych domowników.\n" +
                "• Uproszczony górny pasek z ikonami Przepisów i menu Więcej."
        ),
        ChangelogEntry(
            version = "v0.2.8",
            notes = "• Wbudowany aktualizator (in-app updater) — pobieranie z paskiem postępu i uruchamianie instalacji bezpośrednio z aplikacji."
        ),
        ChangelogEntry(
            version = "v0.2.7",
            notes = "• Możliwość włączania i wyłączania wybranych źródeł przepisów w Ustawieniach."
        ),
        ChangelogEntry(
            version = "v0.2.6",
            notes = "• Poprawka pobierania przepisów z Jadłonomii bez nagłówka „Składniki:” (np. Fasolka po meksykańsku)."
        ),
        ChangelogEntry(
            version = "v0.2.5",
            notes = "• Zapamiętywanie kolejności odznaczania w sklepie i automatyczne sortowanie listy według trasy.\n" +
                "• Nowe gesty: przesunięcie w prawo = kupione, w lewo = usuń z cofnięciem, dotknięcie nazwy = edycja.\n" +
                "• Mały kolorowy awatar z inicjałami wyłącznie przy produktach innych osób.\n" +
                "• Jedno pole dodawania z automatycznym wydzielaniem ilości i podpowiedziami częstych zakupów."
        ),
        ChangelogEntry(
            version = "v0.2.4",
            notes = "• Filtrowanie wyników wyszukiwania na rozkoszny.pl wyłącznie do kategorii z przepisami (bez recenzji restauracji i wpisów podróżniczych)."
        ),
        ChangelogEntry(
            version = "v0.2.3",
            notes = "• Pełne pobieranie wieloczęściowych przepisów z AniaGotuje (wszystkie grupy składników) oraz Jadłonomii."
        ),
        ChangelogEntry(
            version = "v0.2.2",
            notes = "• Domyślne zachowywanie i wysyłanie lokalnych list oraz produktów po połączeniu z serwerem."
        ),
        ChangelogEntry(
            version = "v0.2.1",
            notes = "• Przycisk „Strona” w podglądzie przepisu otwierający oryginalną stronę w przeglądarce.\n" +
                "• Poprawka parsera rozkoszny.pl (pomijanie wstępu, wymiarów formy i sekcji Rady/porady)."
        ),
        ChangelogEntry(
            version = "v0.2.0",
            notes = "• Podpowiedzi przepisów pojawiające się na żywo w trakcie wpisywania nazwy w wyszukiwarce."
        ),
        ChangelogEntry(
            version = "v0.1.11",
            notes = "• Wyraźne, unikalne kolory nicków wszystkich domowników na liście zakupów (bez powtórzeń z Twoim kolorem)."
        ),
        ChangelogEntry(
            version = "v0.1.10",
            notes = "• Systemowy przycisk „Wstecz” zamyka podstrony zamiast wychodzić z aplikacji.\n" +
                "• Ekran listy pozostaje na górze po odhaczeniu pozycji.\n" +
                "• Odznaczanie produktów działa wyłącznie po tapnięciu w kółeczko lub przesunięciu do boku."
        ),
        ChangelogEntry(
            version = "v0.1.9",
            notes = "• Drobne poprawki interfejsu."
        ),
        ChangelogEntry(
            version = "v0.1.8",
            notes = "• Osobne suwaki rozmiaru nazwy produktu oraz ilości na liście (skok co 1 pt).\n" +
                "• Nick autora wyrównany do prawej w linii ilości oraz wyróżnienie Twojego nicku kolorem motywu.\n" +
                "• Podpisane wydania release APK bez sufiksu -debug."
        ),
        ChangelogEntry(
            version = "v0.1.7",
            notes = "• Automatyczne sprawdzanie aktualizacji z GitHub Releases co 4 godziny oraz ręcznie w Ustawieniach.\n" +
                "• Powiadomienie i okno w aplikacji z opisem zmian i przyciskiem pobrania nowej wersji."
        ),
        ChangelogEntry(
            version = "v0.1.6",
            notes = "• Suwak rozmiaru fontu w Ustawieniach (12–24 pt, regulacja co 1 pt) z podglądem na żywo.\n" +
                "• Dodano obsługę przepisów z kwestiasmaku.com oraz rozkoszny.pl (wyszukiwarka i import składników)."
        ),
        ChangelogEntry(
            version = "v0.1.5",
            notes = "• Możliwość przypięcia dowolnej listy, aby nie znikała automatycznie.\n" +
                "• Główna lista „Zakupy” zawsze pierwsza oraz stałe miejsce przycisku „+ Nowa” zaraz za nią.\n" +
                "• Automatyczne czyszczenie pustych i całkowicie wykreślonych list w trybie lokalnym."
        ),
        ChangelogEntry(
            version = "v0.1.4",
            notes = "• Skrócono czas automatycznego wygasania pustych oraz w pełni wykreślonych list z 3 godzin do 1 godziny."
        ),
        ChangelogEntry(
            version = "v0.1.3",
            notes = "• Ekran „Licencja GPLv3 i biblioteki” w Ustawieniach ze spisem użytych narzędzi, bibliotek oraz opisem i pełnym tekstem licencji GNU GPLv3."
        ),
        ChangelogEntry(
            version = "v0.1.2",
            notes = "• Powiadomienia o zmianach innych domowników działające lokalnie na podstawie synchronizacji (bez potrzeby Google FCM).\n" +
                "• Okresowa synchronizacja w tle oraz grupowanie powiadomień."
        ),
        ChangelogEntry(
            version = "v0.1.1",
            notes = "• Kreator własnego motywu w Ustawieniach — wybierz własne kolory z podglądem na żywo.\n" +
                "• Krótkie podsumowanie nowości wyświetlane przy pierwszym uruchomieniu nowej wersji."
        ),
        ChangelogEntry(
            version = "v0.0.9",
            notes = "• Przekreślanie i odsuwanie na prawo ukończonych list oraz automatyczne wygaszanie starych po 3 godzinach.\n" +
                "• Domyślna lista „Zakupy” i możliwość tworzenia list prywatnych.\n" +
                "• Wybór listy przy dodawaniu przepisu oraz scalanie pasujących składników.\n" +
                "• Odznaczanie produktów gestem przesunięcia oraz szybsze odświeżanie listy podczas zakupów."
        ),
        ChangelogEntry(
            version = "v0.0.6",
            notes = "• Większe i czytelniejsze czcionki produktów oraz ilości na liście.\n" +
                "• Zdjęcia dań przy wyszukiwaniu przepisów oraz wyróżnienie źródeł kolorami.\n" +
                "• Animacje dodawania, wykreślania i importu składników z przepisów.\n" +
                "• Dźwięk i wibracje przy zmianach na liście oraz wybór trybu powiadomień.\n" +
                "• Uproszczony pasek statusu listy i historia zmian w Ustawieniach."
        ),
        ChangelogEntry(
            version = "v0.0.5",
            notes = "• Wyszukiwarka przepisów (AniaGotuje, Jadłonomia) z masowym dodawaniem składników.\n" +
                "• Przelicznik porcji oraz odbieranie linków z innych aplikacji."
        ),
        ChangelogEntry(
            version = "v0.0.4",
            notes = "• Ekran Ustawień z możliwością zmiany trybu lokalnego na serwerowy."
        ),
        ChangelogEntry(
            version = "v0.0.3",
            notes = "• Powiadomienia push o zmianach na listach i ich grupowanie."
        ),
        ChangelogEntry(
            version = "v0.0.2",
            notes = "• Cztery motywy aplikacji: Ciemny, Jasny, AMOLED oraz Wysoki kontrast."
        ),
        ChangelogEntry(
            version = "v0.0.1",
            notes = "• Pierwsza wersja z trybem lokalnym i synchronizacją z własnym serwerem."
        )
    )

    val latest: ChangelogEntry
        get() = entries.first()

    fun recentEntries(limit: Int = 3): List<ChangelogEntry> =
        entries.take(limit)
}
