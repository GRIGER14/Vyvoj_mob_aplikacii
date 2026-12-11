# ReceiptTracker — Moje Výdavky

> Offline-first Android aplikácia, vďaka ktorej máš každý pokladničný blok a miesto nákupu bezpečne uložené v mobile, aby žiadny výdavok nezmizol bez stopy.

*Projekt pre predmet: **Vývoj mobilných aplikácií***

---

## 1. Aký problém riešim? (jednou vetou)

Ľudia strácajú prehľad o svojich drobných každodenných výdavkoch a papierové pokladničné bloky im v peňaženke vyblednú alebo sa stratia práve vtedy, keď ich potrebujú na reklamáciu či vyúčtovanie.

---

## 2. Kto sú moji používatelia?

**Primárny používateľ: študent a mladý profesionál (18 – 35 rokov)**

* Platí kartou alebo mobilom niekoľkokrát denne (káva, obed, potraviny, MHD), no na konci mesiaca nevie, kam peniaze zmizli.
* Nechce ručne prepisovať dlhé položky do zložitých tabuliek, všetko rieši rýchlo cez mobil.
* Potrebuje okamžitý vizuálny prehľad o tom, koľko minul na jedlo, dopravu či zábavu.

**Sekundárny používateľ: zodpovedný spotrebiteľ / rodina**

* Kupuje elektroniku, oblečenie alebo domáce spotrebiče a potrebuje archivovať bločky kvôli 2-ročnej záručnej lehote (SR/EÚ) a prípadnej reklamácii.
* Nechce skladovať obálky s vyblednutým termopapierom.

**Terciárny používateľ: živnostník / freelancer / cestovateľ**

* Zbiera drobné doklady z pracovných obedov, tankovania alebo nákupu materiálu.
* Potrebuje mať pri každom doklade zaznamenané presné miesto nákupu a vedieť ho jednoducho vyexportovať.

**Persóny**

| Persóna | Situácia | Čo potrebuje od ReceiptTracker |
| --- | --- | --- |
| **Jakub, 22, študent** | Kupuje jedlo a kávu každý deň, ku koncu mesiaca mu nezostávajú peniaze | Rýchle zaznamenanie výdavku za pár sekúnd a prehľadný graf rozdelenia výdavkov podľa kategórií |
| **Petra, 30, mama na rodičovskej** | Nakupuje výbavu a elektroniku pre domácnosť, bločky sa jej strácajú | Digitálny archív ostrých fotografií bločkov priamo v mobile s možnosťou priblíženia (zoom) |
| **Tomáš, 34, živnostník** | Tankuje a nakupuje materiál na rôznych miestach, doklady rieši až na konci mesiaca | Automatické uloženie GPS polohy pri nákupe, zobrazenie nákupov na mape a export do PDF/CSV |

**Používateľmi NIE SÚ:** účtovné firmy, veľké korporácie s ERP systémami ani bankové inštitúcie (pozri *Non-goals*).

---

## 3. Ako chcem problém vyriešiť? (MVP)

MVP je **offline-first Android aplikácia pre jedného používateľa** s piatimi prepojenými funkciami. Každá funkcia odpovedá na jednu praktickú otázku pri nákupe alebo správe financií.

| # | Funkcia | Otázka, na ktorú odpovedá | Čo robí MVP |
| --- | --- | --- | --- |
| 1 | **Evidencia výdavkov (CRUD)** | *Koľko a na čo som minul?* | Pridanie, zobrazenie, úprava a bezpečné vymazanie výdavku (suma, názov obchodu, dátum, poznámka, kategória: *Jedlo, Doprava, Bývanie, Zábava, Zdravie, Nákupy, Iné*). Chronologický zoznam s miniatúrami bločkov a filtrovaním podľa kategórie. |
| 2 | **Archivácia bločkov (Camera)** | *Kde mám doklad k nákupu?* | Odfotenie papierového bločku priamo v aplikácii alebo výber z galérie. Optimalizácia obrázka a trvalé uloženie do izolovaného interného úložiska aplikácie. Detailné zobrazenie bločku na celú obrazovku s možnosťou priblíženia (Zoom). |
| 3 | **Rýchle vyčítanie údajov (On-device OCR)** | *Musím to celé prepisovať ručne?* | Lokálna analýza odfoteného bločku priamo v telefóne (Google ML Kit) bez odosielania na internet. Automatická detekcia názvu obchodnej siete (*Lidl, Billa, Tesco, Shell…*) a celkovej sumy (*SPOLU / CELKOM*) s potvrdením jedným klikom a možnosťou manuálnej úpravy. |
| 4 | **Geolokácia a mapa nákupov** | *Kde presne som to kúpil?* | Automatické získanie GPS súradníc v okamihu vytvárania záznamu. Interaktívna mapa (OSMDroid / OpenStreetMap) so špendlíkmi jednotlivých nákupov, filtrovaním a náhľadom detailu po kliknutí. |
| 5 | **Prehľad rozpočtu a export** | *Ako vyzerajú moje výdavky v čase?* | Vizuálna analytika cez animovaný kruhový graf (Donut Chart) rozdelený podľa kategórií s prepínaním obdobia (*Tento mesiac* / *Všetko*). Export záznamov do CSV alebo viacstranového PDF výkazu s náhľadmi bločkov cez systémový ShareSheet. |

**Lokálna inteligencia a práca s hardvérom (Privacy-by-Design):**

* **Spracovanie kamery a súborov:** fotografie sa ukladajú výhradne do privátneho úložiska aplikácie (`app-specific storage`). Pri vymazaní záznamu sa bezpečne odstráni aj fyzický súbor fotky z disku.
* **Lokálne OCR (Google ML Kit):** rozpoznávanie textu prebieha priamo na zariadení, zadarmo a bez internetu. Ak bloček nie je čitateľný alebo používateľ údaje upraví, formulár vždy umožňuje okamžité manuálne zadanie.
* **GPS senzor (`FusedLocationProviderClient`):** energeticky úsporné získanie polohy v momente uloženia nákupu; ak používateľ nepovolí polohu, výdavok sa uloží aj bez súradníc.

**Definition of Done (DoD) pre MVP:** používateľ dokáže na reálnom Android zariadení (napr. Motorola Edge 40) pridať výdavok s fotkou bločku a GPS polohou do 15 sekúnd, zobraziť ho v zozname aj na mape, upraviť alebo zmazať záznam vrátane súboru fotky, skontrolovať mesačný graf a vyexportovať prehľad do PDF/CSV — všetko plne offline.

---

## 4. Čo v MVP nebude (Non-goals) – a prečo

| Non-goal | Prečo nie teraz |
| --- | --- |
| **Napojenie na bankové účty (Open Banking / PSD2)** | Vyžaduje bankové certifikácie, bezpečnostné audity, platené API brány a prísnu reguláciu, čo presahuje rámec semestrálneho projektu. |
| **Cloudový backend a používateľské účty (Firebase / Auth)** | Projekt je postavený na princípe *privacy-by-design* a *offline-first*. Dáta a fotky bločkov ostávajú výhradne v telefóne používateľa bez závislosti na serveri. |
| **Pokročilé trénovanie vlastných AI modelov pre eKasa QR kódy** | Hotový on-device ML Kit pokrýva základné vyčítanie sumy a obchodu; manuálna korekcia trvá 2 sekundy a zaručuje 100 % presnosť údajov. |
| **Zdieľané rodinné rozpočty medzi viacerými zariadeniami** | Vyžadovalo by sieťovú synchronizáciu, správu rolí a riešenie konfliktov dát, čo odvádza pozornosť od práce s hardvérom telefónu. |
| **iOS a webová verzia** | Predmet je zameraný na natívny vývoj pre Android (Kotlin + Jetpack Compose), udržiavanie viacerých platforiem by zdvojnásobilo čas vývoja bez prínosu pre MVP. |

---

## 5. Aké technológie potrebujem?

| Oblasť | Technológia | Prečo |
| --- | --- | --- |
| **Jazyk** | **Kotlin** | Moderný, typovo bezpečný a oficiálne preferovaný jazyk pre natívny vývoj Android aplikácií. |
| **UI Framework** | **Jetpack Compose + Material Design 3** | Deklaratívne a rýchle budovanie moderného rozhrania, vlastný Canvas pre animovaný kruhový graf. |
| **Architektúra** | **MVVM + Repository Pattern** | Jasné oddelenie UI vrstvy, biznis logiky (`ViewModel`, `StateFlow`) a dátovej vrstvy (`Repository`). |
| **Asynchrónnosť** | **Kotlin Coroutines & Flow** | Plynulé vykonávanie databázových operácií, práce so súbormi a GPS bez blokovania hlavného UI vlákna. |
| **Lokálna databáza** | **Room Database (SQLite)** | Typovo bezpečná abstrakcia nad SQLite pre rýchle offline ukladanie transakcií, kategórií a ciest k fotkám. |
| **Navigácia** | **Navigation Compose** | Prehľadné prepínanie medzi obrazovkami (Prehľad výdavkov, Pridanie/Editácia, Mapa, Štatistiky, Detail bločku). |
| **Fotoaparát a súbory** | **CameraX** (alebo `TakePicture` + `FileProvider`) | Spoľahlivé snímanie bločkov priamo v aplikácii a bezpečné ukladanie do interného úložiska. |
| **Strojové učenie (OCR)** | **Google ML Kit Text Recognition** | Bezplatné lokálne (on-device) rozpoznávanie textu z fotografie bločku bez nutnosti internetu. |
| **Geolokácia** | **FusedLocationProviderClient** (Play Services Location) | Presné a energeticky úsporné získanie GPS súradníc pri vytváraní nákupu. |
| **Mapové podklady** | **OSMDroid (OpenStreetMap)** | Interaktívna mapa s markermi nákupov ako open-source riešenie bez nutnosti platobnej karty a API kľúčov. |
| **Obrázky** | **Coil Compose** | Rýchle asynchrónne načítavanie a cachovanie miniatúr a detailov bločkov v Compose. |
| **Export dát** | **Natívny `PdfDocument` + CSV generátor + `ShareSheet**` | Vytvorenie PDF výkazu s fotkami a CSV tabuľky priamo v Androide bez externých platených knižníc. |

**Odhadované prevádzkové náklady pre MVP:** 0 €. Všetky knižnice sú bezplatné / open-source a aplikácia nevyžaduje žiadny platený cloud ani API kľúče.

---

## 6. Iniciatíva, epiky, user stories a akceptačné kritériá

### Iniciatíva

**Umožniť používateľom mať okamžitú kontrolu nad osobnými výdavkami a pokladničnými blokmi priamo v mobile, bez straty súkromia a bez potreby internetu.**
Metrika úspechu pre MVP (overená na testovacom zariadení): používateľ pridá nový nákup vrátane fotky bločku a GPS polohy za menej než 15 sekúnd a úspešnosť automatického rozpoznania celkovej sumy z čitateľného bločku je aspoň 80 %.

### Ako čítať akceptačné kritériá (AC)

Každá user story obsahuje akceptačné kritériá vo formáte *Given / When / Then*. Značka určuje spôsob overenia:

| Značka | Spôsob overenia | Kde beží |
| --- | --- | --- |
| `[unit]` | Unit test (JUnit) pre logiku, validáciu a parsovanie OCR | lokálne / CI |
| `[db]` | Inštrumentovaný test Room databázy | Android emulátor / zariadenie |
| `[build]` | Kompilácia projektu v Android Studio / Gradle | lokálne / CI |
| `[device]` | Manuálne overenie na reálnom Android telefóne (kamera, GPS) | reálne zariadenie pred odovzdaním |

---

### Epik 0 — Základ aplikácie a offline perzistencia

**US-0.1** Ako nový používateľ chcem aplikáciu otvoriť a okamžite začať pridávať výdavky bez registrácie, aby ma neodradilo prihlasovanie.

* **AC-0.1.1** `[device]` Given prvé spustenie aplikácie, when otvorím aplikáciu, then sa zobrazí hlavná obrazovka Prehľad výdavkov (prázdny stav s tlačidlom **Pridať výdavok**) bez prihlasovacej obrazovky.

**US-0.2** Ako používateľ chcem, aby moje údaje a fotky ostali uložené aj po zatvorení aplikácie alebo reštarte telefónu bez pripojenia na internet.

* **AC-0.2.1** `[device]` Given pridané 3 výdavky s fotkami v režime lietadlo, when aplikáciu násilne ukončím a znovu otvorím, then všetky 3 záznamy aj s náhľadmi bločkov ostanú zachované.
* **AC-0.2.2** `[db]` Given uložený záznam v Room databáze, when sa aktualizuje alebo vymaže, then zmena sa okamžite prejaví cez `Flow` v UI bez reštartu obrazovky.

---

### Epik 1 — Správa výdavkov (CRUD) a kategórie

**US-1.1** Ako používateľ chcem pridať nový výdavok so sumou, názvom obchodu, kategóriou, dátumom a poznámkou, aby som mal presný záznam o nákupe.

* **AC-1.1.1** `[unit]` Given nezadaná alebo nulová suma (`0` alebo prázdne pole), when ťuknem na **Uložiť**, then sa zobrazí chyba *"Zadajte platnú sumu"* a záznam sa neuloží.
* **AC-1.1.2** `[unit]` Given suma zadaná s čiarkou `"14,90"`, when uložím formulár, then sa uloží číselná hodnota `14.90`.

**US-1.2** Ako používateľ chcem vidieť chronologický zoznam svojich výdavkov a filtrovať ich podľa kategórie, aby som rýchlo našiel konkrétny nákup.

* **AC-1.2.1** `[device]` Given uložené výdavky v kategóriách *Jedlo* a *Doprava*, when vyberiem filter *Jedlo*, then zoznam zobrazí iba výdavky z kategórie *Jedlo* a prepočíta celkovú zobrazenú sumu.
* **AC-1.2.2** `[device]` Given výdavok bez priradenej fotky bločku, when sa zobrazí v zozname, then namiesto miniatúry fotky zobrazí ikonu priradenej kategórie.

**US-1.3** Ako používateľ chcem existujúci výdavok upraviť alebo vymazať, aby som vedel opraviť chybu alebo odstrániť neaktuálny záznam.

* **AC-1.3.1** `[device]` Given existujúci výdavok, when zmením sumu alebo kategóriu a uložím, then sa aktualizované údaje zobrazia v zozname aj v grafoch.
* **AC-1.3.2** `[device]` Given výdavok s priradenou fotografiou bločku, when ho vymažem a potvrdím dialóg, then sa záznam odstráni z databázy a fyzický súbor fotky sa vymaže z interného úložiska telefónu.

---

### Epik 2 — Fotoaparát a digitálny archív bločkov

**US-2.1** Ako používateľ chcem odfotiť pokladničný blok priamo pri zadávaní výdavku (alebo vybrať fotku z galérie), aby som mal doklad uložený pri transakcii.

* **AC-2.1.1** `[device]` Given udelené povolenie na fotoaparát, when ťuknem na **Odfotiť bloček** a potvrdím snímku, then sa náhľad bločku zobrazí vo formulári a súbor sa uloží do interného úložiska aplikácie.
* **AC-2.1.2** `[device]` Given zamietnuté povolenie na fotoaparát, when ťuknem na **Odfotiť bloček**, then sa zobrazí vysvetlenie s odkazom do Nastavení a aplikácia nespadne.

**US-2.2** Ako používateľ chcem otvoriť uložený bloček na celú obrazovku a priblížiť ho, aby som vedel prečítať drobné položky pri reklamácii.

* **AC-2.2.1** `[device]` Given výdavok s fotkou bločku, when ťuknem na náhľad bločku v detaile výdavku, then sa otvorí celoobrazovkový náhľad s podporou priblíženia gestom dvoch prstov (pinch-to-zoom).

---

### Epik 3 — Lokálne OCR skenovanie bločku (ML Kit)

**US-3.1** Ako používateľ chcem, aby aplikácia po odfotení bločku automaticky rozpoznala sumu a obchod, aby som ich nemusel prepisovať ručne.

* **AC-3.1.1** `[unit]` Given OCR text obsahujúci `"LIDL Slovenská republika ... SPOLU 24,50 EUR"`, when prebehne parsovanie textu, then algoritmus extrahuje obchod `"Lidl"` a sumu `24.50`.
* **AC-3.1.2** `[device]` Given odfotený ostrý bloček na reálnom zariadení, when OCR dokončí analýzu, then ponúkne rozpoznanú sumu a obchod na doplnenie jedným kliknutím.
* **AC-3.1.3** `[device]` Given rozmazaný bloček alebo text bez rozpoznanej sumy, when OCR nenájde hodnotu, then aplikácia nezobrazí pádovú chybu a používateľ zadá sumu manuálne.

---

### Epik 4 — GPS geolokácia a interaktívna mapa nákupov

**US-4.1** Ako používateľ chcem, aby sa pri pridaní výdavku automaticky uložila moja aktuálna poloha, aby som vedel, kde som nakupoval.

* **AC-4.1.1** `[device]` Given zapnuté GPS a udelené povolenie polohy, when otvorím obrazovku pridania výdavku, then aplikácia načíta aktuálnu zemepisnú šírku a dĺžku.
* **AC-4.1.2** `[device]` Given zamietnuté povolenie polohy, when uložím výdavok, then sa výdavok uloží bez GPS súradníc (`null`) a zobrazí sa v textovom zozname.

**US-4.2** Ako používateľ chcem vidieť svoje nákupy ako špendlíky na mape, aby som mal priestorový prehľad o svojich výdavkoch.

* **AC-4.2.1** `[device]` Given 3 výdavky s uloženými GPS súradnicami, when otvorím kartu **Mapa**, then sa na mape (OSMDroid) zobrazia 3 markery; po kliknutí na marker sa zobrazí názov obchodu, suma a kategória.
* **AC-4.2.2** `[device]` Given zvolený filter kategórie na mape, then sa na mape zobrazia iba markery patriace do danej kategórie.

---

### Epik 5 — Štatistiky, grafy a export dát

**US-5.1** Ako používateľ chcem vidieť kruhový graf výdavkov podľa kategórií a prepínať obdobie, aby som pochopil svoje finančné návyky.

* **AC-5.1.1** `[unit]` Given výdavky *Jedlo 60 €* a *Doprava 40 €*, when sa vypočítajú podiely pre graf, then *Jedlo* tvorí `60 %` a *Doprava* `40 %`.
* **AC-5.1.2** `[device]` Given prepínač obdobia (*Tento mesiac* / *Všetko*), when prepnem filter, then sa kruhový graf a celková suma prepočítajú podľa zvoleného obdobia.

**US-5.2** Ako používateľ chcem vyexportovať svoje výdavky do CSV alebo PDF súboru a zdieľať ich, aby som ich mohol odoslať e-mailom alebo uložiť do cloudu.

* **AC-5.2.1** `[unit]` Given zoznam výdavkov so slovenskou diakritikou, when sa vygeneruje CSV súbor, then obsahuje správne oddelené stĺpce (Dátum, Obchod, Kategória, Suma, Poznámka) s UTF-8 kódovaním.
* **AC-5.2.2** `[device]` Given aspoň jeden uložený výdavok, when ťuknem na **Exportovať PDF**, then sa vygeneruje PDF dokument s tabuľkou výdavkov a priloženými fotografiami bločkov a otvorí sa systémový Android ShareSheet.

---

### Plán realizácie (Release plan)

| Krok | Obsah | User Stories |
| --- | --- | --- |
| 1 | Inicializácia Android projektu (Kotlin, Compose, Material 3), navigácia | US-0.1 |
| 2 | Room databáza (Entity, DAO, Repository) a základné CRUD operácie | US-0.2, 1.1 – 1.3 |
| 3 | Integrácia fotoaparátu, ukladanie fotiek do interného úložiska a Detail/Zoom bločku | US-2.1, 2.2 |
| 4 | Lokálne OCR skenovanie cez Google ML Kit a parser sumy/obchodu | US-3.1 |
| 5 | Získavanie GPS polohy (`FusedLocationProviderClient`) a mapa (OSMDroid) | US-4.1, 4.2 |
| 6 | Obrazovka štatistík s animovaným kruhovým grafom (Donut Chart) | US-5.1 |
| 7 | Generovanie CSV a PDF výkazu s fotkami + systémový ShareSheet | US-5.2 |
| 8 | Testovanie na reálnom zariadení (Motorola Edge 40), ladenie UI a finalizácia | všetky (NFR) |
