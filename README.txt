W2100 BLE Probe 0.1
===================
Účel: prvý nedestruktívny test HeyPlus W2100.

Čo robí:
- vyžiada Android Bluetooth oprávnenia,
- hľadá zariadenie s názvom "hey+ Watch",
- pripojí sa cez BLE,
- vyhľadá Ryeex službu B167,
- zapne odber notifikácií na AA00/AA01,
- vypisuje surové prijaté dáta.

Čo NEROBÍ:
- nemení párovanie,
- neposiela príkazy do hodiniek,
- nemaže dáta,
- zatiaľ nesynchronizuje spánok/kroky.

Pred testom úplne zavrieť HeyPlus.

Zdroj protokolu:
https://github.com/daniel-pimenta-cc/heyplus-w2100-unbrick

Poznámka: toto je zdrojový Android Studio projekt, nie hotová APK. Na zostavenie je potrebné Android Studio/Android SDK API 36.

GitHub build
------------
Pre automatické vytvorenie APK cez GitHub Actions pozri GITHUB-BUILD.txt.
Workflow je v .github/workflows/build-apk.yml.
