## [0.1.0] - 2026-12-30

### Toegevoegd
- Bekijk vooraf hoeveel ritten aan je filters voldoen. De rittenlijst toont bijvoorbeeld 6/24.
- Je filters en plek in de lijst blijven bewaard na bewerken of een bezoek aan Statistieken.

### Gewijzigd
- In de vernieuwde rittenlijst staan ritten per dag bij elkaar. Tik op een rit om die te bewerken.
- Ritten over middernacht tonen de aankomstdatum; concepten tonen geen afstand.
- Herinrichting van de ritfilter functionaliteit.

### Opgelost
- Het filtervenster flitst niet meer in beeld wanneer je de rittenlijst opent.
- Filter en Nieuwe rit bedekken de rittenlijst niet meer.
- Verduidelijking van de rit tijd velden.

### Verwijderd
- De verouderde afhankelijkheid material-icons-core is vervangen door meegeleverde Material Symbols.

## [0.0.7] - 2026-12-27

### Toegevoegd
- Sla via Delen je ritten als CSV-bestand op in een map of stuur het bestand naar een andere app.
- Bekijk vóór het terugzetten hoeveel ritten worden vervangen en hoeveel er in de back-up staan.

### Gewijzigd
- Maak via Back-up een versleutelde kopie van je ritten of zet een back-up terug.
- Instellingen staat naast Doorgaan. Tik op het versienummer voor alle versienotities.
- Controleer op updates onder Back-up. Automatische controles via wifi blijven optioneel.

### Opgelost
- Zonder internetverbinding zie je nu hoe je opnieuw kunt controleren op updates.
- Bij een beschikbare update zie je nu opgemaakte versienotities in de taal van de app.
- Sluit je het updatevenster na het downloaden maar vóór de installatie, dan wordt het bestand verwijderd.

## [0.0.6] - 2026-12-24

### Toegevoegd
- Meer tests voor ritten, back-ups, statistieken en database-upgrades.

### Gewijzigd
- Code per functie ingedeeld voor eenvoudiger onderhoud.

### Opgelost
- Lange teksten op kleine schermen of bij grotere letters.
- Moeilijk bereikbare knoppen en overlappende inhoud.
- Krappe statistiektabellen en overlappende grafieklabels.

## [0.0.5] - 2026-12-24

### Toegevoegd
- Updates downloaden en installeren via Instellingen.
- Updatecontrole bij het opstarten via wifi.
- Automatische controle staat standaard aan en kan worden uitgezet.

### Opgelost
- Typefouten in de engelse changelog.
- Kortere changelogteksten voor betere leesbaarheid op telefoons.

### Overig
- Kotlin Toolchain: 0.13.0 naar 0.15.0.
- activity-compose: 1.13.0 naar 1.13.1.
- sqlcipher-android: 4.20.0 naar 4.22.0.
- room-testing: 2.6.1 naar 2.8.5.
- robolectric: 4.11.1 naar 4.18.1.
- androidx.test:core: 1.5.0 naar 1.7.0.
- junit 4.13.2 vervangen door junit-jupiter-api 6.1.3.

## [0.0.4] - 2026-11-29

### Toegevoegd
- Changelog op het startscherm.
- Nederlandse vertaling van de changelog.

### Gewijzigd
- Veiligere database-upgrades.
- Modulaire code voor toekomstige wijzigingen.

### Overig
- Kotlin Toolchain: 0.12.2 naar 0.13.0.
- sqlcipher-android: 4.19.1 naar 4.20.0.
- datastore-preferences: 1.2.1 naar 1.3.0.
- lifecycle-viewmodel-compose: 2.11.0 naar 2.11.1.
- lifecycle-runtime-compose: 2.11.0 naar 2.11.1.

## [0.0.3] - 2026-09-29

### Opgelost
- Automatisch invullen na het opslaan van een concept.

## [0.0.2] - 2026-09-27

### Opgelost
- Ontbrekende concepten in de rittenlijst.

## [0.0.1] - 2026-09-27

### Toegevoegd
- Ritten bijhouden met concepten en privé- of zakelijke categorieën.
- Datums, postcodes, kilometerstanden, kentekens en notities.
- Automatisch invullen vanuit voltooide ritten, met optionele retourrit.
- Kilometer- en reistijdstatistieken per jaar of datumbereik.
- Aparte statistieken voor privé- en zakelijke ritten.
- Instellingen voor thema, lay-out en automatisch invullen.
- SQLCipher-versleutelde opslag met sleutelbeheer via Android Keystore.