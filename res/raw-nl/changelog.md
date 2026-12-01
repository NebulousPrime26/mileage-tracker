## [0.0.5] - TBD

### Opgelost
- Typefouten in de engelse changelog.

## [0.0.4] - 2026-11-29

### Toegevoegd
- In-app changelog, toegankelijk vanaf het startscherm.
- Volledige Nederlandse localisatie voor de changelog.

### Gewijzigd
- Een database-migratiepatroon geïmplementeerd voor veilige schema-upgrades.
- Codebase gerefactord om features te modulariseren (voor toekomstige wijzigingen).

### Overig
- "Kotlin Toolchain" compiler bijgewerkt van 0.12.2 naar 0.13.0.
- "sqlcipher-android" dependency bijgewerkt van 4.19.1 naar 4.20.0.
- "datastore-preferences" dependency bijgewerkt van 1.2.1 naar 1.3.0.
- "lifecycle-viewmodel-compose" dependency bijgewerkt van 2.11.0 naar 2.11.1.
- "lifecycle-runtime-compose" dependency bijgewerkt van 2.11.0 naar 2.11.1.

## [0.0.3] - 2026-09-29

### Opgelost
- Het automatisch invullen hersteld na het opslaan van een rit als concept.

## [0.0.2] - 2026-09-27

### Opgelost
- Conceptritten niet zichtbaar in het rittenmenu.

## [0.0.1] - 2026-09-27

### Toegevoegd
- Ritconcepten, privé- en zakelijke rittypen, en ritdetails inclusief datums, postcodes, kilometerstanden, kenteken en notities.
- Automatisch standaardwaarden invullen op basis van de laatst voltooide rit, met de optie om een retourrit vooraf in te vullen.
- Jaarlijkse statistieken en statistieken per datumbereik voor kilometers en reistijd, uitgesplitst naar privé- en zakelijk gebruik.
- Instellingen voor thema, lay-out en automatisch invullen.
- Versleutelde lokale opslag van ritten met SQLCipher en sleutelbeheer via Android Keystore.