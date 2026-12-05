<!-- header:start -->
<h1 align="center">OpenClipFlow</h1>

<p align="center">
  <a href="https://redzikowski.com/portfolio/openclipflow"><img src="docs/readme/icon.png" alt="OpenClipFlow" width="128" height="128"></a>
</p>

<p align="center">
  <strong>Montaż na telefonie z wieloma ścieżkami, przejściami, napisami i eksportem do 4K.</strong><br>
  <em>Multi-track video editing on your phone with transitions, titles and export up to 4K.</em>
</p>

<p align="center">
  <a href="https://redzikowski.com/portfolio/openclipflow"><img alt="download" src="https://img.shields.io/github/v/release/BlackSingularities/OpenClipFlow?label=download&color=fe7d37&filter=v*"></a>
  <a href="https://buycoffee.to/adamredzikowski"><img alt="support buycoffee.to" src="https://img.shields.io/badge/support-buycoffee.to-ff5f5f"></a>
  <a href="https://paypal.me/AdamRedzikowski"><img alt="support PayPal" src="https://img.shields.io/badge/support-PayPal-0070ba"></a>
  <img alt="Android 10+" src="https://img.shields.io/badge/Android-10%2B-34A853">
</p>

<p align="center">
  <img src="docs/readme/screenshot-1.webp" alt="Edytor z osią czasu i podglądem" width="260">
  <img src="docs/readme/screenshot-2.webp" alt="Lista projektów" width="260">
  <img src="docs/readme/screenshot-3.webp" alt="OpenClipFlow – Oś czasu (Android)" width="260">
</p>
<!-- header:end -->

Edytor wideo na Androida (10+) w Kotlinie i Jetpack Compose, z silnikiem **Media3 Transformer**. Interfejs w stylu [OpenPDF](https://github.com/BlackSingularities/OpenPDF): czarno-biały, z pigułkowymi przyciskami i panelami bocznymi.

## Możliwości

- Wielościeżkowa oś czasu: dowolna liczba ścieżek wideo i audio (audio przyjmują tylko dźwięk) oraz ścieżka napisów.
- Układy ekranu dla kilku ujęć naraz: obok siebie, jedno nad drugim, okienko, ćwiartki; tło kadru: kolor lub rozmyte wideo.
- Nagrywanie lektora z mikrofonu i stop-klatka.
- Przycinanie, rozcinanie, przesuwanie między ścieżkami, przyciąganie, usuwanie z przesunięciem, duplikowanie, znaczniki, cofnij/ponów.
- Prędkość, głośność, wyciszanie, filtry, korekcja kolorów, rozmycie, kadr i obrót, Ken Burns, przejścia.
- Przenikanie między ujęciami (montaż A/B z zapasem materiału) i cięcie pojedynczej ścieżki.
- Napisy z animacjami – rysowane tym samym kodem w podglądzie i w eksporcie.
- Podgląd z efektami GPU (`CompositionPlayer`) i eksport MP4 H.264/H.265 lub M4A do 4K / 60 kl/s.
- Autozapis projektów, plik projektu `.ocf.json`, „Udostępnij do OpenClipFlow” z galerii.
- Aktualizacje z GitHub Releases bezpośrednio w aplikacji.

## Budowanie

```bash
./gradlew testDebugUnitTest :app:assembleRelease
```

Wymagany JDK 17 i Android SDK 36. Wynik: `app/build/outputs/apk/release/app-release.apk`.

### Podpis wydań

APK release jest podpisywany kluczem PKCS12:

- **CI (GitHub Actions)** – z sekretów `SIGNING_KEYSTORE_BASE64`, `SIGNING_STORE_PASSWORD`, `SIGNING_KEY_PASSWORD`, `SIGNING_KEY_ALIAS`; workflow przerywa wydanie, jeśli APK zostałby podpisany kluczem debug.
- **Lokalnie** – z katalogu `~/.openclipflow-signing/` (`release.p12` + `password.txt`).

To ten sam klucz, więc APK z GitHuba i zbudowany lokalnie aktualizują się nawzajem. Bez klucza (np. fork) build używa klucza debug.

## Wydania

Każdy wypchnięty tag `vX.Y.Z` buduje, testuje i publikuje podpisane wydanie na GitHubie. Numer wersji pochodzi z tagu. `1.0.0.57`). Opis wydania jest brany z `CHANGELOG.md`.

## Ograniczenia

- Przenikanie wymaga zapasu materiału przed wejściem następnego albo za wyjściem poprzedniego klipu; gdy go brak, jest skracane (zdjęcia mają zapas nieograniczony).
- Podgląd nakładek i przenikań wymaga kompozytora wielu wejść; na urządzeniach, które go nie obsługują, podgląd pokazuje samą główną ścieżkę, a eksport i tak zawiera nakładki.
- Projekt przechowuje odnośniki do plików (URI). Jeśli dostawca plików odbierze dostęp, trzeba je zaimportować ponownie.

---

**Projekt i wykonanie: [redzikowski.com](https://redzikowski.com)**

<a href="https://buycoffee.to/adamredzikowski" target="_blank"><img src="https://buycoffee.to/static/img/share/share-button-dark--pl.png" style="width: 351px; height: 92px" width="351" height="92" alt="Postaw kawę dla adamredzikowski na buycoffee.to"></a>
<a href="https://paypal.me/AdamRedzikowski" target="_blank"><img src="https://img.shields.io/badge/PayPal-Wesprzyj%20przez%20PayPal-0070ba?style=for-the-badge&logo=paypal&logoColor=white" height="46" alt="Wesprzyj przez PayPal"></a>

## Plakaty

<!-- posters:start -->
<p align="center">
  <img src="docs/posters/android.png" alt="OpenClipFlow – Android" width="460">
</p>

<p align="center"><a href="https://redzikowski.com/portfolio/openclipflow">redzikowski.com/portfolio/openclipflow</a></p>
<!-- posters:end -->
