# Changelog

## [0.0.5] - TBD

### Added
- Tests.

### Fixed
- Typos in the English changelog.

### Removed
- Debug APK build when performing a PR.

### Other
- Bump "junit" from junit-4 to junit-5.

## [0.0.4] - 2026-11-29

### Added
- In-app changelog accessible from the landing screen.
- Complete Dutch localization for the changelog.

### Changed
- Implemented a database migration pattern to ensure safe schema upgrades.
- Refactored codebase to modularise features (for future changes).

### Other
- Bump "Kotlin Toolchain" compiler from 0.12.2 to 0.13.0.
- Bump "sqlcipher-android" dependency from 4.19.1 to 4.20.0.
- Bump "datastore-preferences" depedency from 1.2.1 to 1.3.0.
- Bump "lifecycle-viewmodel-compose" depedency from 2.11.0 to 2.11.1.
- Bump "lifecycle-runtime-compose" depedency from 2.11.0 to 2.11.1.

## [0.0.3]

### Fixed
- Restore auto-fill behavior after saving a trip as a draft. (#27)

## [0.0.2]

### Fixed
- Draft trips not visible in the trips menu. (#25)

## [0.0.1]

### Added
- Trip drafts, private/business trip types, and trip details including dates, postal codes, odometer readings, license plate, and notes.
- Auto-fill defaults from the last completed trip, with an option to pre-fill a return trip.
- Yearly and date-range statistics for mileage and travel time, split by private and business use.
- Theme, layout, and auto-fill settings.
- Encrypted local trip storage using SQLCipher and Android Keystore-backed key management.
