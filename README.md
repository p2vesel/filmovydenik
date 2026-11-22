# Filmový deník

Jednoduchá Android aplikace pro evidenci zhlédnutých filmů.

## Funkcionalita

- Přidání filmu s názvem a datem zhlédnutí.
- Vyhledání názvu filmu přes TMDB API.
- Přehled uložených záznamů.
- Volitelné připojení aktuální polohy k záznamu; souřadnice se zobrazují u filmu a lze je otevřít v Mapách.
- Záznamy se ukládají lokálně a zůstanou dostupné i po opětovném spuštění aplikace.

## Použité technologie

- Kotlin
- Jetpack Compose a Material 3
- Navigation Compose
- ViewModel a Repository
- Room pro lokální ukládání dat

## Kredit

Vyhledávání filmů používá TMDB API (This product uses the TMDB API but is not endorsed or certified by TMDB).

## Spuštění

Otevři projekt v Android Studiu, počkej na synchronizaci Gradle a spusť aplikaci na emulátoru nebo zařízení s Androidem 8.0 (API 26) či novějším.

### Vyhledávání přes TMDB

Pro vyhledávání filmů přidej svůj TMDB API Read Access Token do souboru `local.properties` v kořenové složce projektu:

```properties
TMDB_ACCESS_TOKEN=sem_vloz_svuj_token
```

Potom synchronizuj Gradle. Soubor `local.properties` je v `.gitignore`; skutečný token do Gitu necommituj.

